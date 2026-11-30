package id.pribadi.keuanganv2.backup

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import androidx.room.withTransaction
import id.pribadi.keuanganv2.data.local.FinanceDatabase
import id.pribadi.keuanganv2.data.local.entity.CategoryEntity
import id.pribadi.keuanganv2.data.local.entity.SubscriptionEntity
import id.pribadi.keuanganv2.data.local.entity.TransactionEntity
import id.pribadi.keuanganv2.data.local.entity.WalletAccountEntity
import id.pribadi.keuanganv2.util.nowIso
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

class BackupException(message: String) : Exception(message)

data class BackupMetadata(
    val createdAt: String,
    val databaseVersion: Int,
    val transactionCount: Int,
    val subscriptionCount: Int,
    val attachmentCount: Int,
    val walletCount: Int,
    val totalBytes: Long,
)

/**
 * Backup/restore versi Kotlin: kontainer .kfb sama (enkripsi paritas dengan
 * versi React Native), payload berisi manifest.json + database.sqlite +
 * media/.
 *
 * Import menerima cadangan React Native (database v1/v2/v3): database
 * staged dimigrasi sebagai SQL mentah sebelum dibaca; wallet_accounts
 * diganti hanya bila ada di cadangan; anggaran tetap milik perangkat.
 */
class BackupRepository(
    private val context: Context,
    private val database: FinanceDatabase,
) {

    private val attachmentDao = database.attachmentDao()
    private val transactionDao = database.transactionDao()
    private val subscriptionDao = database.subscriptionDao()
    private val categoryDao = database.categoryDao()

    /** Salin database terkini (WAL di-checkpoint dulu) ke file tunggal. */
    private fun snapshotDatabaseTo(target: File) {
        val db = database.openHelper.writableDatabase
        db.query("PRAGMA wal_checkpoint(FULL)").use { it.moveToFirst() }
        db.query("VACUUM INTO ?", arrayOf(target.absolutePath)).use { it.moveToFirst() }
    }

    private suspend fun mediaFiles(): List<Triple<String, File, Long>> {
        val dir = File(context.filesDir, "attachments")
        val rows = database.attachmentDao().getAll()
        return rows.mapNotNull { attachment ->
            val file = File(dir, attachment.relativePath)
            if (file.exists()) Triple(attachment.relativePath, file, file.length()) else null
        }
    }

    suspend fun exportBackup(passphrase: String): File = withContext(Dispatchers.IO) {
        if (passphrase.trim().length < 12) {
            throw BackupException("Kata sandi cadangan minimal 12 karakter.")
        }
        val workDir = File(context.cacheDir, "backup-export").apply { mkdirs() }
        val dbFile = File(workDir, "database.sqlite")
        val zipFile = File(workDir, "archive.zip")
        val destination = File(context.cacheDir, "keuangan-pribadi-${'$'}{System.currentTimeMillis()}.kfb")

        try {
            snapshotDatabaseTo(dbFile)
            val media = mediaFiles()

            ZipOutputStream(BufferedOutputStream(FileOutputStream(zipFile))).use { zip ->
                val manifest = JSONObject().apply {
                    put("format", "keuangan-pribadi-backup")
                    put("version", 1)
                    put("databaseVersion", 3)
                    put("createdAt", nowIso())
                    put("generator", "keuangan-pribadi-v2")
                    val mediaArray = JSONArray()
                    media.forEach { (relativePath, _, sizeBytes) ->
                        mediaArray.put(JSONObject().put("relativePath", relativePath).put("sizeBytes", sizeBytes))
                    }
                    put("media", mediaArray)
                }
                zip.putNextEntry(ZipEntry("manifest.json"))
                zip.write(manifest.toString(2).toByteArray(Charsets.UTF_8))
                zip.closeEntry()

                zip.putNextEntry(ZipEntry("database.sqlite"))
                FileInputStream(dbFile).use { it.copyTo(zip) }
                zip.closeEntry()

                media.forEach { (relativePath, file, _) ->
                    zip.putNextEntry(ZipEntry("media/$relativePath"))
                    FileInputStream(file).use { it.copyTo(zip) }
                    zip.closeEntry()
                }
            }

            KfbCrypto.encryptArchive(zipFile, destination, passphrase)
            destination
        } finally {
            dbFile.delete()
            zipFile.delete()
            workDir.delete()
        }
    }

    /** Pemeriksaan tanpa mengubah data: metadata + validasi isi cadangan. */
    suspend fun inspectBackup(archiveUri: Uri, passphrase: String): BackupMetadata =
        withContext(Dispatchers.IO) {
            val inputCopy = File(context.cacheDir, "backup-inspect.kfb")
            val plaintextZip = File(context.cacheDir, "backup-inspect.zip")
            val stage = File(context.cacheDir, "backup-inspect-stage").apply { mkdirs() }
            try {
                copyUriToFile(archiveUri, inputCopy)
                KfbCrypto.decryptArchive(inputCopy, plaintextZip, passphrase)
                unzipTo(plaintextZip, stage)
                openAndMigrateStaged(stage)
            } finally {
                inputCopy.delete()
                plaintextZip.delete()
                stage.deleteRecursively()
            }
        }

    /**
     * Pulihkan: ganti seluruh data inti dengan isi cadangan, termasuk foto;
     * wallet_accounts diganti bila ada di cadangan, anggaran tetap.
     */
    suspend fun restoreBackup(archiveUri: Uri, passphrase: String): BackupMetadata =
        withContext(Dispatchers.IO) {
            val inputCopy = File(context.cacheDir, "backup-import.kfb")
            val plaintextZip = File(context.cacheDir, "backup-import.zip")
            val stage = File(context.cacheDir, "backup-import-stage").apply { mkdirs() }
            try {
                copyUriToFile(archiveUri, inputCopy)
                KfbCrypto.decryptArchive(inputCopy, plaintextZip, passphrase)
                unzipTo(plaintextZip, stage)
                val metadata = openAndMigrateStaged(stage)
                val stagedDbFile = File(stage, "database.sqlite")
                val (categories, subscriptions, transactions) = readRows(stagedDbFile)

                database.withTransaction {
                    attachmentDao.deleteAll()
                    File(context.filesDir, "attachments").deleteRecursively()
                    transactionDao.deleteAll()
                    subscriptionDao.deleteAll()
                    categoryDao.deleteAll()

                    insertRows(categories, subscriptions, transactions)
                }

                // Media disalin setelah baris ter-insert, sesuai relative_path.
                copyMediaFrom(stage)
                metadata
            } finally {
                inputCopy.delete()
                plaintextZip.delete()
                stage.deleteRecursively()
            }
        }

    private fun copyUriToFile(uri: Uri, target: File) {
        context.contentResolver.openInputStream(uri)?.use { input ->
            BufferedOutputStream(FileOutputStream(target)).use { output ->
                input.copyTo(output)
            }
        } ?: throw BackupException("File cadangan tidak dapat dibaca.")
    }

    private fun unzipTo(zipFile: File, stageDir: File) {
        ZipInputStream(BufferedInputStream(FileInputStream(zipFile))).use { zip ->
            var entry: ZipEntry? = zip.nextEntry
            while (entry != null) {
                val name = entry.name
                require(name.isNotEmpty() && !name.contains("..") && !name.startsWith("/")) {
                    "Lokasi file di dalam cadangan tidak aman."
                }
                val target = File(stageDir, name)
                if (entry.isDirectory) {
                    target.mkdirs()
                } else {
                    target.parentFile?.mkdirs()
                    BufferedOutputStream(FileOutputStream(target)).use { output -> zip.copyTo(output) }
                }
                entry = zip.nextEntry
            }
        }
    }

    /**
     * Validasi isi cadangan dan bawa database staged ke versi 3 (SQL mentah,
     * memakai nama indeks konvensi Room). Mengembalikan metadata.
     */
    private fun openAndMigrateStaged(stage: File): BackupMetadata {
        val manifestFile = File(stage, "manifest.json")
            .takeIf { it.exists() } ?: throw BackupException("Cadangan tidak memuat manifest.")
        val manifest = JSONObject(manifestFile.readText())
        if (manifest.optString("format") != "keuangan-pribadi-backup") {
            throw BackupException("Format file cadangan tidak dikenali.")
        }
        val databaseVersion = manifest.optInt("databaseVersion", 1)
        if (databaseVersion < 1 || databaseVersion > 3) {
            throw BackupException("Versi database cadangan tidak didukung.")
        }

        val stagedDbFile = File(stage, "database.sqlite")
        if (!stagedDbFile.exists()) throw BackupException("Cadangan tidak memuat database.")
        SQLiteDatabase.openDatabase(
            stagedDbFile.absolutePath,
            null,
            SQLiteDatabase.OPEN_READWRITE,
        ).use { db ->
            val integrity = db.rawQuery("PRAGMA integrity_check", null).use { cursor ->
                cursor.moveToFirst()
                cursor.getString(0)
            }
            if (integrity != "ok") throw BackupException("Database cadangan gagal pemeriksaan integritas.")

            val version = db.version
            if (version < 2) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS app_settings (
                      key TEXT PRIMARY KEY NOT NULL,
                      value TEXT NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL("PRAGMA user_version = 2")
            }
            if (version < 3) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS wallet_accounts (
                      id TEXT PRIMARY KEY NOT NULL,
                      name TEXT NOT NULL CHECK (length(trim(name)) > 0),
                      type TEXT NOT NULL CHECK (type IN ('bank', 'ewallet')),
                      account_number TEXT NOT NULL CHECK (length(account_number) BETWEEN 4 AND 30),
                      owner_name TEXT NOT NULL CHECK (length(trim(owner_name)) > 0),
                      note TEXT,
                      created_at TEXT NOT NULL,
                      updated_at TEXT NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_wallet_accounts_created_idx ON wallet_accounts(created_at)",
                )
                db.execSQL("PRAGMA user_version = 3")
            }
            val tables = db.rawQuery(
                "SELECT name FROM sqlite_master WHERE type = 'table' AND name NOT LIKE 'sqlite_%' ORDER BY name",
                null,
            ).use { cursor ->
                buildList { while (cursor.moveToNext()) add(cursor.getString(0)) }
            }
            if (tables != listOf("app_settings", "attachments", "categories", "subscriptions", "transactions", "wallet_accounts")) {
                throw BackupException("Struktur database cadangan tidak sesuai.")
            }

            return BackupMetadata(
                createdAt = manifest.optString("createdAt"),
                databaseVersion = databaseVersion,
                transactionCount = db.count("transactions"),
                subscriptionCount = db.count("subscriptions"),
                attachmentCount = db.count("attachments"),
                walletCount = db.count("wallet_accounts"),
                totalBytes = 0,
            )
        }
    }

    /** Hitung baris tabel staged database (helper SQL mentah). */
    private fun SQLiteDatabase.count(table: String): Int =
        rawQuery("SELECT COUNT(*) FROM $table", null).use { cursor ->
            cursor.moveToFirst()
            cursor.getInt(0)
        }

    /** Baca seluruh baris inti dari database cadangan yang sudah dimigrasi. */
    private fun readRows(stagedDbFile: File): Triple<
        MutableList<CategoryEntity>,
        MutableList<SubscriptionEntity>,
        MutableList<TransactionEntity>,
        > {
        val categories = mutableListOf<CategoryEntity>()
        val subscriptions = mutableListOf<SubscriptionEntity>()
        val transactions = mutableListOf<TransactionEntity>()

        SQLiteDatabase.openDatabase(stagedDbFile.absolutePath, null, SQLiteDatabase.OPEN_READONLY).use { db ->
            db.query("categories", null, null, null, null, null, "rowid ASC").use { cursor ->
                while (cursor.moveToNext()) {
                    categories.add(
                        CategoryEntity(
                            id = cursor.getString(0),
                            name = cursor.getString(1),
                            type = cursor.getString(2),
                            isDefault = cursor.getInt(3) == 1,
                            createdAt = cursor.getString(4),
                        ),
                    )
                }
            }
            db.query(
                "subscriptions",
                null,
                null,
                null,
                null,
                null,
                "rowid ASC",
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    subscriptions.add(
                        SubscriptionEntity(
                            id = cursor.getString(0),
                            name = cursor.getString(1),
                            amountRupiah = cursor.getLong(2),
                            categoryId = cursor.getString(3),
                            cycle = cursor.getString(4),
                            nextDueDate = cursor.getString(5),
                            note = cursor.getString(6),
                            isActive = cursor.getInt(7) == 1,
                            createdAt = cursor.getString(8),
                            updatedAt = cursor.getString(9),
                        ),
                    )
                }
            }
            db.query(
                "transactions",
                null,
                null,
                null,
                null,
                null,
                "rowid ASC",
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    transactions.add(
                        TransactionEntity(
                            id = cursor.getString(0),
                            type = cursor.getString(1),
                            amountRupiah = cursor.getLong(2),
                            title = cursor.getString(3),
                            categoryId = cursor.getString(4),
                            occurredAt = cursor.getString(5),
                            note = cursor.getString(6),
                            subscriptionId = cursor.getString(7),
                            subscriptionDueDate = cursor.getString(8),
                            createdAt = cursor.getString(9),
                            updatedAt = cursor.getString(10),
                        ),
                    )
                }
            }
        }
        return Triple(categories, subscriptions, transactions)
    }

    /** Insert baris inti ke database live dalam urutan yang aman untuk FK. */
    private suspend fun insertRows(
        categories: List<CategoryEntity>,
        subscriptions: List<SubscriptionEntity>,
        transactions: List<TransactionEntity>,
    ) {
        categories.forEach { database.categoryDao().insert(it) }
        subscriptions.forEach { database.subscriptionDao().insert(it) }
        transactions.forEach { database.transactionDao().insert(it) }
    }

    private fun copyMediaFrom(stage: File) {
        val mediaDir = File(stage, "media")
        if (!mediaDir.exists()) return
        val attachmentsDir = File(context.filesDir, "attachments")
        mediaDir.walkTopDown().filter { it.isFile }.forEach { sourceFile ->
            val relativePath = sourceFile.relativeTo(mediaDir).invariantSeparatorsPath
            val target = File(attachmentsDir, relativePath)
            target.parentFile?.mkdirs()
            sourceFile.copyTo(target, overwrite = true)
        }
    }
}
