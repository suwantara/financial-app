package id.pribadi.keuanganv2.data

import id.pribadi.keuanganv2.data.local.FinanceDatabase
import id.pribadi.keuanganv2.data.local.entity.WalletAccountEntity
import id.pribadi.keuanganv2.util.createId
import id.pribadi.keuanganv2.util.isValidCardExpiry
import id.pribadi.keuanganv2.util.nowIso
import kotlinx.coroutines.flow.Flow

/** 'bank' | 'ewallet' | 'card' */
object WalletAccountType {
    const val BANK = "bank"
    const val E_WALLET = "ewallet"
    const val CARD = "card"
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
)

/**
 * Validasi paritas dengan wallet.repository.ts; mengembalikan pesan
 * error (null = sukses). Fungsi murni tanpa DB agar bisa diuji langsung.
 * Untuk kartu, jaringan dan masa berlaku wajib; tipe lain tidak boleh
 * membawa data kartu.
 */
fun validateWalletAccountInput(input: WalletAccountInput): String? {
    if (input.name.isBlank()) return "Nama bank, e-wallet, atau kartu wajib diisi."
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

    fun observeWalletAccounts(): Flow<List<WalletAccountEntity>> = walletDao.observeAll()

    /**
     * Validasi paritas dengan wallet.repository.ts; mengembalikan pesan
     * error (null = sukses). Nomor disimpan sebagai digit murni agar
     * "Salin" selalu siap tempel. Untuk kartu, nomor 13-19 digit dengan
     * jaringan dan masa berlaku wajib; CVV tidak pernah disimpan.
     */
    suspend fun saveWalletAccount(id: String?, input: WalletAccountInput): String? {
        validateWalletAccountInput(input)?.let { return it }
        val digits = input.accountNumber.replace(Regex("[\\s-]"), "")
        val isCard = input.type == WalletAccountType.CARD

        val cardNetwork = if (isCard) input.cardNetwork else null
        val cardExpiry = if (isCard) input.cardExpiry else null

        val timestamp = nowIso()
        val existing = id?.let { walletDao.getById(it) }
        if (existing != null) {
            walletDao.update(
                existing.copy(
                    name = input.name.trim(),
                    type = input.type,
                    accountNumber = digits,
                    ownerName = input.ownerName.trim(),
                    note = input.note?.trim()?.ifEmpty { null },
                    cardNetwork = cardNetwork,
                    cardExpiry = cardExpiry,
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
                    ownerName = input.ownerName.trim(),
                    note = input.note?.trim()?.ifEmpty { null },
                    createdAt = timestamp,
                    updatedAt = timestamp,
                    cardNetwork = cardNetwork,
                    cardExpiry = cardExpiry,
                ),
            )
        }
        return null
    }

    suspend fun getWalletAccount(id: String): WalletAccountEntity? = walletDao.getById(id)

    suspend fun deleteWalletAccount(id: String) {
        walletDao.delete(id)
    }
}
