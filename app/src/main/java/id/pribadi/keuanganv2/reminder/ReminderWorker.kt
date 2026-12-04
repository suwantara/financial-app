package id.pribadi.keuanganv2.reminder

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkManager
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkerParameters
import id.pribadi.keuanganv2.KeuanganApplication
import id.pribadi.keuanganv2.MainActivity
import id.pribadi.keuanganv2.R
import id.pribadi.keuanganv2.util.daysUntilDate
import id.pribadi.keuanganv2.domain.formatMoney
import java.time.Duration
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

/**
 * Pekerja harian: memeriksa langganan aktif yang jatuh tempo dalam 3 hari
 * dan menampilkan satu notifikasi ringkasan.
 */
class ReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as KeuanganApplication
        val due = app.database.subscriptionDao().getAll()
            .filter { it.isActive && daysUntilDate(it.nextDueDate) in setOf(0L, 3L) }
            .sortedBy { it.nextDueDate }
        if (due.isEmpty()) return Result.success()

        val manager = NotificationManagerCompat.from(applicationContext)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "Tagihan langganan", NotificationManager.IMPORTANCE_DEFAULT),
        )
        if (!manager.areNotificationsEnabled()) return Result.success()

        val openIntent = Intent(applicationContext, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            0,
            openIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val detail = due.joinToString("\n") { "${it.name} · ${formatMoney(it.amountRupiah, it.currencyCode)}" }
        val title = if (due.size == 1) {
            "Tagihan: ${due.first().name}"
        } else {
            "${due.size} tagihan dalam 3 hari"
        }
        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(due.first().let { formatMoney(it.amountRupiah, it.currencyCode) })
            .setStyle(NotificationCompat.BigTextStyle().bigText(detail))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .build()
        try {
            manager.notify(NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {
            // Izin notifikasi ditolak pengguna; coba lagi saatWorker berikutnya.
        }
        return Result.success()
    }

    companion object {
        const val CHANNEL_ID = "tagihan_langganan"
        const val NOTIFICATION_ID = 2001
    }
}

/** Aktif/nonaktifkan pengingat harian; WorkManager bertahan antar reboot. */
object ReminderScheduler {
    private const val PERIODIC_WORK = "tagihan_reminder_periodic"
    private const val ONCE_WORK = "tagihan_reminder_now"

    /** Jadwal harian + cek sekali sekarang supaya hasilnya langsung terlihat. */
    fun enable(context: Context) {
        val wm = WorkManager.getInstance(context)
        val now = ZonedDateTime.now()
        val today = now.toLocalDate().atTime(0, 5).atZone(now.zone)
        val next = if (today.isAfter(now)) today else today.plusDays(1)
        wm.enqueueUniquePeriodicWork(
            PERIODIC_WORK,
            ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<ReminderWorker>(1, TimeUnit.DAYS)
                .setInitialDelay(Duration.between(now, next).toMillis(), TimeUnit.MILLISECONDS)
                .build(),
        )
        wm.enqueueUniqueWork(
            ONCE_WORK,
            ExistingWorkPolicy.REPLACE,
            OneTimeWorkRequestBuilder<ReminderWorker>().build(),
        )
    }

    fun disable(context: Context) {
        val wm = WorkManager.getInstance(context)
        wm.cancelUniqueWork(PERIODIC_WORK)
        wm.cancelUniqueWork(ONCE_WORK)
    }
}
