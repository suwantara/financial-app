package id.pribadi.keuanganv2.data

import androidx.room.withTransaction
import id.pribadi.keuanganv2.data.local.FinanceDatabase
import id.pribadi.keuanganv2.data.local.entity.HISTORY_WALLET_ID
import id.pribadi.keuanganv2.data.local.entity.SubscriptionEntity
import id.pribadi.keuanganv2.data.local.entity.TransactionEntity
import id.pribadi.keuanganv2.util.createId
import id.pribadi.keuanganv2.util.nowIso
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.net.URI
import id.pribadi.keuanganv2.domain.walletCurrencies

/** Input langganan; siklus 'monthly' | 'yearly'. */
data class SubscriptionInput(
    val name: String,
    val amountRupiah: Long,
    val categoryId: String,
    val cycle: String,
    val nextDueDate: String,
    val note: String?,
    val paymentUrl: String? = null,
    val currency: String = "IDR",
)

/** Alur Bayar gagal dengan alasan yang bisa ditampilkan ke pengguna. */
class SubscriptionPaymentException(message: String) : Exception(message)

class SubscriptionRepository(private val database: FinanceDatabase) {

    private val subscriptionDao = database.subscriptionDao()
    private val transactionDao = database.transactionDao()
    private val categoryDao = database.categoryDao()

    fun observeSubscriptions(): Flow<List<SubscriptionEntity>> = subscriptionDao.observeAll()

    suspend fun getSubscription(id: String): SubscriptionEntity? = subscriptionDao.getById(id)

    /**
     * Validasi + simpan; mengembalikan pesan error (null = sukses). Dipakai
     * create dan update sekaligus agar aturannya selalu sama.
     */
    suspend fun saveSubscription(
        id: String?,
        input: SubscriptionInput,
    ): String? {
        if (input.name.isBlank()) return "Nama langganan wajib diisi."
        if (input.amountRupiah <= 0) return "Masukkan nominal yang lebih besar dari nol."
        if (input.currency !in walletCurrencies) return "Mata uang tidak didukung."
        val category = categoryDao.getById(input.categoryId)
            ?: return "Kategori tidak ditemukan."
        if (category.type != TransactionType.EXPENSE) {
            return "Langganan harus memakai kategori pengeluaran."
        }
        val paymentUrl = input.paymentUrl?.trim()?.takeIf { it.isNotEmpty() }
        if (paymentUrl != null && !isValidPaymentUrl(paymentUrl)) return "Masukkan tautan HTTPS atau tautan aplikasi yang valid."
        if (input.cycle !in subscriptionCycles.keys) return "Pilih siklus tagihan yang valid."
        val timestamp = nowIso()
        val existing = id?.let { subscriptionDao.getById(it) }
        if (existing != null) {
            subscriptionDao.update(
                existing.copy(
                    name = input.name.trim(),
                    amountRupiah = input.amountRupiah,
                    categoryId = input.categoryId,
                    cycle = input.cycle,
                    paymentUrl = paymentUrl,
                    currencyCode = input.currency,
                    nextDueDate = input.nextDueDate,
                    note = input.note?.trim()?.ifEmpty { null },
                    updatedAt = timestamp,
                ),
            )
        } else {
            subscriptionDao.insert(
                SubscriptionEntity(
                    id = createId("subscription"),
                    name = input.name.trim(),
                    amountRupiah = input.amountRupiah,
                    categoryId = input.categoryId,
                    cycle = input.cycle,
                    paymentUrl = paymentUrl,
                    currencyCode = input.currency,
                    nextDueDate = input.nextDueDate,
                    note = input.note?.trim()?.ifEmpty { null },
                    isActive = true,
                    createdAt = timestamp,
                    updatedAt = timestamp,
                ),
            )
        }
        return null
    }

    suspend fun setSubscriptionActive(id: String, isActive: Boolean) {
        subscriptionDao.setActive(id, isActive, nowIso())
    }

    /**
     * Alur Bayar: catat pengeluaran + majukan tanggal tagihan dalam SATU
     * transaksi database, dengan penjaga anti-duplikat (indeks unik +
     * pengecekan periode), paritas dengan subscription-payment-service.ts.
     */
    suspend fun recordSubscriptionPayment(
        subscriptionId: String,
        amount: Long,
        paidAt: String,
        billingDueDate: String,
        title: String,
        categoryId: String,
        note: String?,
        walletId: String = HISTORY_WALLET_ID,
        transactionId: String = createId("transaction"),
    ): String {
        if (amount <= 0) {
            throw SubscriptionPaymentException("Nominal pembayaran harus berupa angka positif.")
        }
        val timestamp = nowIso()
        try {
            database.withTransaction {
                val subscription = subscriptionDao.getById(subscriptionId)
                    ?: throw SubscriptionPaymentException("Langganan tidak ditemukan atau sedang dijeda.")
                if (!subscription.isActive) {
                    throw SubscriptionPaymentException("Langganan tidak ditemukan atau sedang dijeda.")
                }
                if (subscription.nextDueDate != billingDueDate) {
                    throw SubscriptionPaymentException(
                        "Tanggal tagihan sudah berubah. Tutup lalu buka kembali alur Bayar.",
                    )
                }
                val duplicate = transactionDao.getBySubscriptionPeriod(subscriptionId, billingDueDate)
                if (duplicate != null) {
                    throw SubscriptionPaymentException(
                        "Pembayaran untuk periode tagihan ini sudah tercatat.",
                    )
                }

                val ledger = database.walletAccountDao().ledgerAmounts(walletId, amount)
                transactionDao.insert(
                    TransactionEntity(
                        id = transactionId,
                        type = TransactionType.EXPENSE,
                        amountRupiah = ledger.amountRupiah,
                        walletAmount = amount,
                        exchangeRate = ledger.exchangeRate,
                        title = title.trim(),
                        categoryId = subscription.categoryId,
                        occurredAt = paidAt,
                        note = note?.trim()?.ifEmpty { null },
                        subscriptionId = subscriptionId,
                        walletId = walletId,
                        subscriptionDueDate = billingDueDate,
                        createdAt = timestamp,
                        updatedAt = timestamp,
                    ),
                )

                subscriptionDao.update(
                    subscription.copy(
                        nextDueDate = advanceDueDate(subscription.nextDueDate, subscription.cycle),
                        updatedAt = timestamp,
                    ),
                )
            }
            return transactionId
        } catch (error: android.database.sqlite.SQLiteConstraintException) {
            // Indeks unik (subscription_id, subscription_due_date) sebagai
            // pertahanan kedua bila dua proses balapan.
            throw SubscriptionPaymentException(
                "Pembayaran untuk periode tagihan ini sudah tercatat.",
            )
        }
    }

    companion object {
        /** Geser tanggal tagihan; java.time menjepit otomatis (31 Jan + 1 bulan = 28/29 Feb). */
        fun advanceDueDate(currentDueDate: String, cycle: String): String {
            val date = LocalDate.parse(currentDueDate)
            val next = when (cycle) {
                "weekly" -> date.plusWeeks(1)
                "quarterly" -> date.plusMonths(3)
                "yearly" -> date.plusYears(1)
                else -> date.plusMonths(1)
            }
            return next.toString()
        }
    }
}


internal val subscriptionCycles = linkedMapOf(
    "weekly" to "Mingguan",
    "monthly" to "Bulanan",
    "quarterly" to "Kuartalan",
    "yearly" to "Tahunan",
)

internal fun annualOccurrences(cycle: String): Int = when (cycle) {
    "weekly" -> 52
    "quarterly" -> 4
    "yearly" -> 1
    else -> 12
}

internal fun isValidPaymentUrl(value: String): Boolean = runCatching {
    val uri = URI(value)
    val scheme = uri.scheme?.lowercase() ?: return false
    val restricted = setOf("http", "file", "content", "intent", "javascript", "data", "android.resource", "kendali")
    if (scheme == "https") !uri.host.isNullOrBlank() && uri.userInfo == null
    else scheme !in restricted && !uri.rawAuthority.isNullOrBlank() && uri.userInfo == null
}.getOrDefault(false)
