package id.pribadi.keuanganv2.update

import android.app.DownloadManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.database.Cursor
import android.net.Uri
import androidx.core.content.ContextCompat
import id.pribadi.keuanganv2.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Update dalam aplikasi lewat GitHub Releases: aplikasi mengecek rilis
 * terakhir, menawarkan unduhan bila lebih baru, lalu membuka installer
 * sistem. Satu-satunya tujuan jaringan aplikasi ini adalah cek dan unduh
 * update — data keuangan tidak pernah dikirim ke mana pun.
 */
data class AppUpdate(
    val latestVersion: String,
    val downloadUrl: String?,
    val releaseUrl: String,
)

object AppUpdateChecker {

    private const val LATEST_URL =
        "https://api.github.com/repos/suwantara/financial-app/releases/latest"
    const val PREF_LAST_CHECK_MS = "update_last_check_ms"

    /** Throttle pemeriksaan otomatis: cukup tiap 4 jam, manual tetap bisa. */
    const val THROTTLE_MS: Long = 4 * 60 * 60 * 1000

    /**
     * Bandingkan versi per segmen angka ("0.13.1" vs "v0.14.0" — prefiks v
     * diabaikan). Benar bila latest lebih baru dari versi terpasang.
     */
    fun isNewer(current: String, latest: String): Boolean {
        val currentSegments = normalize(current)
        val latestSegments = normalize(latest)
        for (index in 0 until maxOf(currentSegments.size, latestSegments.size)) {
            val left = currentSegments.getOrElse(index) { 0 }
            val right = latestSegments.getOrElse(index) { 0 }
            if (right != left) return right > left
        }
        return false
    }

    private fun normalize(version: String): List<Int> =
        version.trim().removePrefix("v").split(".").map { it.toIntOrNull() ?: 0 }

    /**
     * Ambil rilis terakhir dari GitHub. Gagal (offline, rate limit) kembali
     * null tanpa suara — pemeriksaan tidak boleh mengganggu pemakaian.
     */
    suspend fun fetchLatest(): AppUpdate? = withContext(Dispatchers.IO) {
        try {
            val connection = URL(LATEST_URL).openConnection() as HttpURLConnection
            connection.connectTimeout = 10_000
            connection.readTimeout = 10_000
            connection.requestMethod = "GET"
            connection.setRequestProperty("Accept", "application/vnd.github+json")
            if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                connection.disconnect()
                return@withContext null
            }
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            connection.disconnect()

            val json = JSONObject(body)
            val tag = json.optString("tag_name").ifEmpty { return@withContext null }
            var apkUrl: String? = null
            json.optJSONArray("assets")?.let { assets ->
                for (index in 0 until assets.length()) {
                    val asset = assets.optJSONObject(index) ?: continue
                    val url = asset.optString("browser_download_url")
                    if (url.endsWith(".apk")) {
                        apkUrl = url
                        break
                    }
                }
            }
            AppUpdate(
                latestVersion = tag,
                downloadUrl = apkUrl,
                releaseUrl = json.optString("html_url"),
            )
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Cek terjadwal untuk saat aplikasi dibuka: dibatasi tiap 4 jam lewat
     * prefs agar tidak memanggil API tiap kali user mencatat transaksi.
     * Bila ada versi lebih baru, kembalikan update untuk ditampilkan.
     */
    suspend fun checkScheduled(context: Context): AppUpdate? = withContext(Dispatchers.IO) {
        val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        if (now - prefs.getLong(PREF_LAST_CHECK_MS, 0L) < THROTTLE_MS) {
            return@withContext null
        }
        prefs.edit().putLong(PREF_LAST_CHECK_MS, now).apply()
        val update = fetchLatest() ?: return@withContext null
        if (isNewer(BuildConfig.VERSION_NAME, update.latestVersion)) update else null
    }

    /** Cek langsung (tombol footer); mengabaikan throttle. */
    suspend fun checkNow(context: Context): AppUpdate? {
        val update = fetchLatest() ?: return null
        return if (isNewer(BuildConfig.VERSION_NAME, update.latestVersion)) update else null
    }
}

/**
 * Unduh APK lewat DownloadManager sistem (notifikasi progres bawaan),
 * lalu setelah selesai buka installer sistem. User menekan "Pasang" —
 * sesuai model keamanan Android untuk APK di luar Play Store.
 */
fun downloadAndPromptInstall(context: Context, downloadUrl: String) {
    val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
    val request = DownloadManager.Request(Uri.parse(downloadUrl))
        .setTitle("Kendali — pembaruan aplikasi")
        .setDescription("Setelah selesai, ketuk untuk memasang versi baru.")
        .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
        .setMimeType("application/vnd.android.package-archive")
    val downloadId = manager.enqueue(request)

    val receiver = object : BroadcastReceiver() {
        override fun onReceive(receiverContext: Context, intent: Intent) {
            if (intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1) != downloadId) return
            receiverContext.unregisterReceiver(this)
            val query = DownloadManager.Query().setFilterById(downloadId)
            val cursor: Cursor? = manager.query(query)
            cursor?.use {
                if (it.moveToFirst() &&
                    it.getInt(it.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS)) ==
                    DownloadManager.STATUS_SUCCESSFUL
                ) {
                    val uri: Uri = manager.getUriForDownloadedFile(downloadId) ?: return
                    val install = Intent(Intent.ACTION_VIEW)
                        .setDataAndType(uri, "application/vnd.android.package-archive")
                        .addFlags(
                            Intent.FLAG_GRANT_READ_URI_PERMISSION or
                                Intent.FLAG_ACTIVITY_NEW_TASK,
                        )
                    receiverContext.startActivity(install)
                }
            }
        }
    }
    // RECEIVER_EXPORTED memang diperlukan: ACTION_DOWNLOAD_COMPLETE dikirim
    // oleh com.android.providers.downloads (UID tersendiri, bukan system
    // UID), sehingga receiver NOT_EXPORTED tidak pernah menerimanya. Aman
    // karena action ini protected broadcast — aplikasi lain tidak dapat
    // memalsukannya.
    ContextCompat.registerReceiver(
        context,
        receiver,
        IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE),
        ContextCompat.RECEIVER_EXPORTED,
    )
}
