package id.pribadi.keuanganv2.data

import androidx.room.withTransaction
import id.pribadi.keuanganv2.data.local.FinanceDatabase
import id.pribadi.keuanganv2.data.local.entity.HISTORY_WALLET_ID
import id.pribadi.keuanganv2.data.local.entity.CurrencyRate
import id.pribadi.keuanganv2.data.local.entity.CurrencyRateHistory
import id.pribadi.keuanganv2.domain.parseRate
import id.pribadi.keuanganv2.domain.toRupiah
import id.pribadi.keuanganv2.domain.walletCurrencies
import java.math.BigDecimal
import id.pribadi.keuanganv2.data.local.entity.WalletAccountEntity
import id.pribadi.keuanganv2.util.createId
import id.pribadi.keuanganv2.util.isValidCardExpiry
import id.pribadi.keuanganv2.util.nowIso
import id.pribadi.keuanganv2.util.todayIsoDate
import id.pribadi.keuanganv2.data.local.entity.TransactionEntity
import kotlinx.coroutines.flow.Flow

/** 'bank' | 'ewallet' | 'card' */
object WalletAccountType {
    const val BANK = "bank"
    const val E_WALLET = "ewallet"
    const val CARD = "card"
    const val CASH = "cash"
    const val INVESTMENT = "investment"
}

/** 'visa' | 'mastercard' — jaringan kartu debit/kredit. */
object CardNetwork {
    const val VISA = "visa"
    const val MASTERCARD = "mastercard"
}

/** Input rekening; nomor dinormalisasi menjadi digit murni saat simpan. */
data class WalletAccountInput(
    val name: String,
    val type: String,
    val accountNumber: String,
    val ownerName: String,
    val note: String?,
    val cardNetwork: String? = null,
    val cardExpiry: String? = null,
    val initialBalance: Long = 0,
    val currency: String = "IDR",
    val rate: String? = null,
)

/**
 * Validasi paritas dengan wallet.repository.ts; mengembalikan pesan
 * error (null = sukses). Fungsi murni tanpa DB agar bisa diuji langsung.
 * Untuk kartu, jaringan dan masa berlaku wajib; tipe lain tidak boleh
 * membawa data kartu.
 */
fun validateWalletAccountInput(input: WalletAccountInput): String? {
    if (input.name.isBlank()) return "Nama bank, e-wallet, atau kartu wajib diisi."
    if (input.type == WalletAccountType.CASH || input.type == WalletAccountType.INVESTMENT) return null
    val digits = input.accountNumber.replace(Regex("[\\s-]"), "")
    val isCard = input.type == WalletAccountType.CARD
    if (isCard) {
        if (!Regex("^\\d{13,19}$").matches(digits)) {
            return "Nomor kartu harus 13 sampai 19 digit angka."
        }
    } else if (!Regex("^\\d{4,30}$").matches(digits)) {
        return "Nomor harus 4 sampai 30 digit angka."
    }
    if (input.ownerName.isBlank()) return "Nama pemilik rekening wajib diisi."
    if (isCard) {
        if (input.cardNetwork != CardNetwork.VISA && input.cardNetwork != CardNetwork.MASTERCARD) {
            return "Pilih jaringan kartu (Visa atau Mastercard)."
        }
        if (!isValidCardExpiry(input.cardExpiry ?: "")) {
            return "Masa berlaku kartu harus dalam format MM/YY."
        }
    } else if (input.cardNetwork != null || input.cardExpiry != null) {
        return "Data jaringan/masa berlaku hanya berlaku untuk jenis kartu."
    }
    return null
}

class WalletRepository(private val database: FinanceDatabase) {

    private val walletDao = database.walletAccountDao()

    fun observeBalances() = walletDao.observeBalances("9999-12-31")

    fun observeRates() = walletDao.observeRates()

    fun observeRateHistory() = walletDao.observeRateHistory()

    fun observeAutomaticRateCurrencies() = walletDao.observeAutomaticRateCurrencies()

    suspend fun getRate(currency: String): String? = if (currency == "IDR") "1" else walletDao.getRate(currency)

    suspend fun rememberRate(currency: String, rate: String) {
        val parsed = parseRate(rate) ?: return
        if (currency in walletCurrencies && currency != "IDR") {
            database.withTransaction { saveManualRate(currency, parsed.toPlainString()) }
        }
    }

    suspend fun useAutomaticRate(currency: String) {
        if (currency !in walletCurrencies || currency == "IDR") return
        database.withTransaction {
            val latest = walletDao.latestAutomaticRate(currency)
            if (latest != null) {
                walletDao.saveRate(CurrencyRate(currency, latest.rate, isManual = false, rateDate = latest.rateDate, updatedAt = latest.fetchedAt))
            }
        }
    }

    private suspend fun saveManualRate(currency: String, rate: String) {
        val date = todayIsoDate()
        val timestamp = nowIso()
        walletDao.saveRate(CurrencyRate(currency, rate, isManual = true, rateDate = date, updatedAt = timestamp))
        walletDao.saveRateHistory(CurrencyRateHistory(currency, date, rate, "manual", timestamp))
    }

    suspend fun mostUsedWallet() = walletDao.mostUsedWallet() ?: HISTORY_WALLET_ID

    fun observeWalletAccounts(): Flow<List<WalletAccountEntity>> = walletDao.observeAll()

    /**
     * Validasi paritas dengan wallet.repository.ts; mengembalikan pesan
     * error (null = sukses). Nomor disimpan sebagai digit murni agar
     * "Salin" selalu siap tempel. Untuk kartu, nomor 13-19 digit dengan
     * jaringan dan masa berlaku wajib; CVV tidak pernah disimpan.
     */
    suspend fun saveWalletAccount(id: String?, input: WalletAccountInput): String? = database.withTransaction {
        validateWalletAccountInput(input)?.let { return@withTransaction it }
        if (input.currency !in walletCurrencies) return@withTransaction "Mata uang tidak didukung."
        val rate = if (input.currency == "IDR") BigDecimal.ONE else {
            input.rate?.let(::parseRate) ?: return@withTransaction "Masukkan kurs IDR untuk dompet ini."
        }
        if (runCatching { toRupiah(input.initialBalance, input.currency, rate) }.isFailure) {
            return@withTransaction "Saldo awal atau kurs terlalu besar."
        }
        val hasNumber = input.type != WalletAccountType.CASH && input.type != WalletAccountType.INVESTMENT
        val digits = if (hasNumber) input.accountNumber.replace(Regex("[\\s-]"), "") else ""
        val isCard = input.type == WalletAccountType.CARD

        val cardNetwork = if (isCard) input.cardNetwork else null
        val cardExpiry = if (isCard) input.cardExpiry else null

        val timestamp = nowIso()
        val existing = id?.let { walletDao.getById(it) }
        if (existing != null && existing.currencyCode != input.currency) {
            return@withTransaction "Mata uang hanya dapat dipilih saat membuat dompet."
        }
        if (existing != null) {
            walletDao.update(
                existing.copy(
                    name = input.name.trim(),
                    type = input.type,
                    accountNumber = digits,
                    ownerName = if (hasNumber) input.ownerName.trim() else "",
                    note = input.note?.trim()?.ifEmpty { null },
                    cardNetwork = cardNetwork,
                    cardExpiry = cardExpiry,
                    initialBalance = input.initialBalance,
                    currencyCode = input.currency,
                    updatedAt = timestamp,
                ),
            )
        } else {
            walletDao.insert(
                WalletAccountEntity(
                    id = createId("wallet"),
                    name = input.name.trim(),
                    type = input.type,
                    accountNumber = digits,
                    ownerName = if (hasNumber) input.ownerName.trim() else "",
                    note = input.note?.trim()?.ifEmpty { null },
                    createdAt = timestamp,
                    updatedAt = timestamp,
                    cardNetwork = cardNetwork,
                    cardExpiry = cardExpiry,
                    initialBalance = input.initialBalance,
                    currencyCode = input.currency,
                ),
            )
        }
        if (input.currency != "IDR") {
            val current = walletDao.getRateRecord(input.currency)
            if (current == null || parseRate(current.rate) != rate) {
                saveManualRate(input.currency, rate.toPlainString())
            }
        }
        null
    }

    suspend fun getWalletAccount(id: String): WalletAccountEntity? = walletDao.getById(id)

    suspend fun reconcile(id: String, actual: Long): Boolean = database.withTransaction {
        val day = todayIsoDate()
        val current = walletDao.balanceOnDate(id, day) ?: error("Dompet tidak ditemukan.")
        val delta = Math.subtractExact(actual, current)
        if (delta == 0L) return@withTransaction false
        val wallet = walletDao.getById(id) ?: error("Dompet tidak ditemukan.")
        val rate = getRate(wallet.currencyCode)?.let(::parseRate) ?: error("Atur kurs dompet terlebih dahulu.")
        val original = delta.toBigInteger().abs().longValueExact()
        val type = if (delta > 0) TransactionType.INCOME else TransactionType.EXPENSE
        val category = database.categoryDao().getAll().filter { it.type == type }
            .minByOrNull { if (it.id == "$type-other") 0 else 1 }
            ?: error("Buat kategori sebelum mencatat penyesuaian.")
        val timestamp = nowIso()
        database.transactionDao().insert(
            TransactionEntity(
                id = createId("adjustment"), type = type,
                amountRupiah = if (delta >= 0) delta else Math.negateExact(delta),
                title = "Penyesuaian saldo", categoryId = category.id, occurredAt = day,
                note = null, subscriptionId = null, subscriptionDueDate = null,
                walletId = id, isReconciliation = true,
                createdAt = timestamp, updatedAt = timestamp,
            ),
        )
        true
    }

    suspend fun deleteWalletAccount(id: String): String? {
        if (id == HISTORY_WALLET_ID) return "Dompet Riwayat IDR digunakan untuk transaksi lama."
        return try {
            walletDao.delete(id)
            null
        } catch (_: android.database.sqlite.SQLiteConstraintException) {
            "Dompet masih dipakai oleh transaksi."
        }
    }
}
