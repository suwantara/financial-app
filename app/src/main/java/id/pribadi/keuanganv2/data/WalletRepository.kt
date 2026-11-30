package id.pribadi.keuanganv2.data

import id.pribadi.keuanganv2.data.local.FinanceDatabase
import id.pribadi.keuanganv2.data.local.entity.WalletAccountEntity
import id.pribadi.keuanganv2.util.createId
import id.pribadi.keuanganv2.util.nowIso
import kotlinx.coroutines.flow.Flow

/** 'bank' | 'ewallet' */
object WalletAccountType {
    const val BANK = "bank"
    const val E_WALLET = "ewallet"
}

/** Input rekening; nomor dinormalisasi menjadi digit murni saat simpan. */
data class WalletAccountInput(
    val name: String,
    val type: String,
    val accountNumber: String,
    val ownerName: String,
    val note: String?,
)

class WalletRepository(private val database: FinanceDatabase) {

    private val walletDao = database.walletAccountDao()

    fun observeWalletAccounts(): Flow<List<WalletAccountEntity>> = walletDao.observeAll()

    /**
     * Validasi paritas dengan wallet.repository.ts; mengembalikan pesan
     * error (null = sukses). Nomor disimpan sebagai digit murni agar
     * "Salin" selalu siap tempel.
     */
    suspend fun saveWalletAccount(id: String?, input: WalletAccountInput): String? {
        if (input.name.isBlank()) return "Nama bank atau e-wallet wajib diisi."
        val digits = input.accountNumber.replace(Regex("[\\s-]"), "")
        if (!Regex("^\\d{4,30}$").matches(digits)) {
            return "Nomor harus 4 sampai 30 digit angka."
        }
        if (input.ownerName.isBlank()) return "Nama pemilik rekening wajib diisi."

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
