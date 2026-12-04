package id.pribadi.keuanganv2.reminder

import android.content.Context
import androidx.room.withTransaction
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import id.pribadi.keuanganv2.KeuanganApplication
import id.pribadi.keuanganv2.data.local.entity.CurrencyRate
import id.pribadi.keuanganv2.data.local.entity.CurrencyRateHistory
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.net.HttpURLConnection
import java.net.URL
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.util.concurrent.TimeUnit

class CurrencyRateWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as KeuanganApplication
        return try {
            val dao = app.database.walletAccountDao()
            val forced = inputData.getBoolean(FORCE_REFRESH, false)
            val lastFetch = dao.latestAutomaticFetch()?.let { runCatching { Instant.parse(it) }.getOrNull() }
            val timeSinceFetch = lastFetch?.let { Duration.between(it, Instant.now()) }
            if (!forced && timeSinceFetch != null && !timeSinceFetch.isNegative && timeSinceFetch < Duration.ofHours(MIN_REFRESH_HOURS.toLong())) {
                return Result.success()
            }
            val rates = fetchRates()
            val fetchedAt = Instant.now().toString()
            app.database.withTransaction {
                rates.forEach { (currency, rateDate, rate) ->
                    dao.saveRateHistory(CurrencyRateHistory(currency, rateDate, rate, AUTO_SOURCE, fetchedAt))
                    if (dao.getRateRecord(currency)?.isManual != true) {
                        dao.saveRate(CurrencyRate(currency, rate, isManual = false, rateDate = rateDate, updatedAt = fetchedAt))
                    }
                }
            }
            Result.success()
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            Result.retry()
        }
    }

    private fun fetchRates(): List<RateSnapshot> {
        val connection = URL(RATES_URL).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "GET"
            connection.connectTimeout = 15_000
            connection.readTimeout = 15_000
            connection.setRequestProperty("Accept", "application/json")
            connection.setRequestProperty("User-Agent", "Kendali-Android/0.14")
            if (connection.responseCode !in 200..299) error("Rate service returned ${connection.responseCode}")

            val body = connection.inputStream.bufferedReader().use { it.readText() }
            val rows = JSONArray(body)
            val snapshots = buildList {
                for (index in 0 until rows.length()) {
                    val row = rows.getJSONObject(index)
                    val currency = row.getString("quote").uppercase()
                    if (currency !in SUPPORTED_CURRENCIES) continue
                    val date = LocalDate.parse(row.getString("date")).toString()
                    val idrPerCurrency = BigDecimal.ONE.divide(
                        row.getString("rate").toBigDecimal(),
                        MathContext(18, RoundingMode.HALF_UP),
                    ).setScale(RATE_SCALE, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
                    require(idrPerCurrency.length <= 24)
                    add(RateSnapshot(currency, date, idrPerCurrency))
                }
            }
            check(snapshots.map { it.currency }.toSet() == SUPPORTED_CURRENCIES) { "Rate service returned incomplete currency data." }
            return snapshots
        } finally {
            connection.disconnect()
        }
    }

    companion object {
        private const val PERIODIC_WORK = "kendali-currency-rate-periodic"
        private const val REFRESH_WORK = "kendali-currency-rate-refresh"
        private const val RATES_URL = "https://api.frankfurter.dev/v2/rates?base=IDR&quotes=USD,SGD,EUR"
        private const val AUTO_SOURCE = "auto"
        private const val RATE_SCALE = 8
        private const val FORCE_REFRESH = "force_refresh"
        private const val MIN_REFRESH_HOURS = 6
        private val SUPPORTED_CURRENCIES = setOf("USD", "SGD", "EUR")
        private data class RateSnapshot(val currency: String, val date: String, val rate: String)

        private val networkRequired = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        /** Refresh at launch; WorkManager waits until a connection is available. */
        fun refreshWhenOnline(context: Context, force: Boolean = false) {
            WorkManager.getInstance(context).enqueueUniqueWork(
                REFRESH_WORK,
                ExistingWorkPolicy.KEEP,
                OneTimeWorkRequestBuilder<CurrencyRateWorker>()
                    .setConstraints(networkRequired)
                    .setInputData(workDataOf(FORCE_REFRESH to force))
                    .build(),
            )
        }

        /** Reference rates are daily, so poll daily when connected. */
        fun schedule(context: Context) {
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                PERIODIC_WORK,
                ExistingPeriodicWorkPolicy.KEEP,
                PeriodicWorkRequestBuilder<CurrencyRateWorker>(1, TimeUnit.DAYS)
                    .setConstraints(networkRequired)
                    .setInitialDelay(1, TimeUnit.DAYS)
                    .build(),
            )
        }
    }
}
