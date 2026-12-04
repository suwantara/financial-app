package id.pribadi.keuanganv2.reminder

import android.content.Context
import androidx.room.withTransaction
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import id.pribadi.keuanganv2.KeuanganApplication
import id.pribadi.keuanganv2.data.FinanceRepository
import id.pribadi.keuanganv2.data.local.FinanceDatabase
import kotlinx.coroutines.CancellationException
import java.time.Duration
import java.time.LocalDate
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

internal val recurringFrequencies = linkedMapOf(
    "daily" to "Harian",
    "weekly" to "Mingguan",
    "monthly" to "Bulanan",
    "yearly" to "Tahunan",
)

internal fun nextOccurrence(date: LocalDate, frequency: String): LocalDate = when (frequency) {
    "daily" -> date.plusDays(1)
    "weekly" -> date.plusWeeks(1)
    "monthly" -> date.plusMonths(1)
    "yearly" -> date.plusYears(1)
    else -> error("Frekuensi transaksi tidak dikenal.")
}

class RecurringWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as KeuanganApplication
        val today = LocalDate.now().toString()
        return try {
            val dao = app.database.transactionDetailsDao()
            repeat(100) {
                val batch = dao.dueRecurring(today)
                if (batch.isEmpty()) return Result.success()
                batch.forEach { applyRecurring(app.database, app.repository, it.id, today) }
            }
            Result.retry()
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            Result.retry()
        }
    }

    companion object {
        fun schedule(context: Context) {
            val now = ZonedDateTime.now()
            val today = now.toLocalDate().atTime(0, 5).atZone(now.zone)
            val next = if (today.isAfter(now)) today else today.plusDays(1)
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                "kendali-recurring",
                ExistingPeriodicWorkPolicy.KEEP,
                PeriodicWorkRequestBuilder<RecurringWorker>(1, TimeUnit.DAYS)
                    .setInitialDelay(Duration.between(now, next).toMillis(), TimeUnit.MILLISECONDS)
                    .build(),
            )
        }
    }
}

private suspend fun applyRecurring(database: FinanceDatabase, repository: FinanceRepository, id: String, today: String) =
    database.withTransaction {
        val dao = database.transactionDetailsDao()
        val schedule = dao.recurring(id) ?: return@withTransaction
        if (!schedule.isActive || schedule.nextExecutionDate > today) return@withTransaction
        val category = database.categoryDao().getById(schedule.categoryId)
        val wallet = database.walletAccountDao().getById(schedule.walletId)
        if (category?.type != schedule.type || wallet == null) {
            dao.setRecurringActive(id, false)
            return@withTransaction
        }
        val transactionId = "recurring-$id-${schedule.nextExecutionDate}"
        if (repository.getTransaction(transactionId) == null) {
            repository.insertTransaction(
                transactionId = transactionId, type = schedule.type, amount = schedule.amount,
                title = schedule.title, categoryId = schedule.categoryId, occurredAt = schedule.nextExecutionDate,
                note = null, walletId = schedule.walletId,
            )
        }
        val next = nextOccurrence(LocalDate.parse(schedule.nextExecutionDate), schedule.frequency)
        dao.saveRecurring(schedule.copy(nextExecutionDate = next.toString()))
    }
