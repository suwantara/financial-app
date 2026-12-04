package id.pribadi.keuanganv2.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Skema mengikuti NAMA TABEL dan KOLOM database aplikasi React Native
 * (keuangan-pribadi.db) supaya data lama mudah diimpor lewat file cadangan
 * di fase 6. CHECK constraint (amount > 0, enum tipe) divalidasi di
 * lapisan repository, bukan di tabel.
 */

const val HISTORY_WALLET_ID = "wallet-riwayat-idr"

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "name") val name: String,
    /** 'income' | 'expense' */
    @ColumnInfo(name = "type") val type: String,
    @ColumnInfo(name = "is_default") val isDefault: Boolean,
    @ColumnInfo(name = "created_at") val createdAt: String,
)

@Entity(
    tableName = "subscriptions",
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["category_id"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [Index("category_id"), Index("next_due_date")],
)
data class SubscriptionEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "name") val name: String,
    @ColumnInfo(name = "amount_rupiah") val amountRupiah: Long,
    @ColumnInfo(name = "category_id") val categoryId: String,
    /** 'monthly' | 'yearly' */
    @ColumnInfo(name = "cycle") val cycle: String,
    /** YYYY-MM-DD */
    @ColumnInfo(name = "next_due_date") val nextDueDate: String,
    @ColumnInfo(name = "note") val note: String?,
    @ColumnInfo(name = "is_active") val isActive: Boolean,
    @ColumnInfo(name = "payment_url") val paymentUrl: String? = null,
    @ColumnInfo(name = "currency_code", defaultValue = "IDR") val currencyCode: String = "IDR",
    @ColumnInfo(name = "created_at") val createdAt: String,
    @ColumnInfo(name = "updated_at") val updatedAt: String,
)

@Entity(
    tableName = "transactions",
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["category_id"],
            onDelete = ForeignKey.RESTRICT,
        ),
        ForeignKey(
            entity = WalletAccountEntity::class,
            parentColumns = ["id"],
            childColumns = ["wallet_id"],
            onDelete = ForeignKey.RESTRICT,
        ),
        ForeignKey(
            entity = WalletAccountEntity::class,
            parentColumns = ["id"],
            childColumns = ["target_wallet_id"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [
        Index("wallet_id"),
        Index("target_wallet_id"),
        Index("occurred_at"),
        Index("category_id"),
        Index("type"),
        // NULL diperlakukan berbeda oleh SQLite, jadi transaksi biasa
        // (subscription_id null) tidak bentrok dengan indeks unik ini.
        Index(value = ["subscription_id", "subscription_due_date"], unique = true),
        Index("loan_id"),
    ],
)
data class TransactionEntity(
    @PrimaryKey val id: String,
    /** 'income' | 'expense' */
    @ColumnInfo(name = "type") val type: String,
    @ColumnInfo(name = "amount_rupiah") val amountRupiah: Long,
    @ColumnInfo(name = "title") val title: String,
    @ColumnInfo(name = "category_id") val categoryId: String,
    /** YYYY-MM-DD */
    @ColumnInfo(name = "occurred_at") val occurredAt: String,
    @ColumnInfo(name = "note") val note: String?,
    @ColumnInfo(name = "subscription_id") val subscriptionId: String?,
    @ColumnInfo(name = "subscription_due_date") val subscriptionDueDate: String?,
    /** Pinjaman sumber dana (pengeluaran memakai dana hutang / cicilan). */
    @ColumnInfo(name = "loan_id") val loanId: String? = null,
    @ColumnInfo(name = "wallet_id") val walletId: String? = HISTORY_WALLET_ID,
    @ColumnInfo(name = "target_wallet_id") val targetWalletId: String? = null,
    @ColumnInfo(name = "admin_fee", defaultValue = "0") val adminFee: Long = 0,
    @ColumnInfo(name = "is_reconciliation", defaultValue = "0") val isReconciliation: Boolean = false,
    @ColumnInfo(name = "wallet_amount") val walletAmount: Long? = null,
    @ColumnInfo(name = "target_amount") val targetAmount: Long? = null,
    @ColumnInfo(name = "wallet_admin_fee") val walletAdminFee: Long? = null,
    @ColumnInfo(name = "exchange_rate") val exchangeRate: String? = null,
    @ColumnInfo(name = "created_at") val createdAt: String,
    @ColumnInfo(name = "updated_at") val updatedAt: String,
)

@Entity(
    tableName = "attachments",
    foreignKeys = [
        ForeignKey(
            entity = TransactionEntity::class,
            parentColumns = ["id"],
            childColumns = ["transaction_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("transaction_id"), Index(value = ["relative_path"], unique = true)],
)
data class AttachmentEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "transaction_id") val transactionId: String,
    @ColumnInfo(name = "file_name") val fileName: String,
    @ColumnInfo(name = "relative_path") val relativePath: String,
    @ColumnInfo(name = "mime_type") val mimeType: String,
    @ColumnInfo(name = "size_bytes") val sizeBytes: Long,
    @ColumnInfo(name = "created_at") val createdAt: String,
)

@Entity(tableName = "app_settings")
data class AppSettingEntity(
    @PrimaryKey val key: String,
    @ColumnInfo(name = "value") val value: String,
)

/**
 * Rekening bank/e-wallet untuk dompet. Skema mengikuti tabel
 * wallet_accounts aplikasi React Native (migrasi 003) supaya cadangan
 * antar versi tetap kompatibel.
 */
@Entity(
    tableName = "wallet_accounts",
    indices = [Index("created_at")],
)
data class WalletAccountEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "name") val name: String,
    /** 'bank' | 'ewallet' | 'card' */
    @ColumnInfo(name = "type") val type: String,
    /** Digit murni; spasi dan strip dibuang saat simpan. */
    @ColumnInfo(name = "account_number") val accountNumber: String,
    @ColumnInfo(name = "owner_name") val ownerName: String,
    @ColumnInfo(name = "note") val note: String?,
    @ColumnInfo(name = "created_at") val createdAt: String,
    @ColumnInfo(name = "updated_at") val updatedAt: String,
    /** 'visa' | 'mastercard' — hanya untuk type = 'card'. */
    @ColumnInfo(name = "card_network") val cardNetwork: String? = null,
    /** MM/YY masa berlaku kartu; hanya untuk type = 'card'. */
    @ColumnInfo(name = "card_expiry") val cardExpiry: String? = null,
    @ColumnInfo(name = "initial_balance", defaultValue = "0") val initialBalance: Long = 0,
    @ColumnInfo(name = "currency_code", defaultValue = "IDR") val currencyCode: String = "IDR",
)

/**
 * Pinjaman: hutang (saya berutang) atau piutang (saya berpiutang) dengan
 * tenor dan bunga flat per tahun. Cicilan direkam sebagai transaksi biasa
 * (pengeluaran untuk hutang, pemasukan untuk piutang) oleh repository.
 */
@Entity(tableName = "loans", indices = [Index("type"), Index("status")])
data class LoanEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "type") val type: String,
    @ColumnInfo(name = "name") val name: String,
    /** Pihak lain: bank, koperasi, teman, kerabat. */
    @ColumnInfo(name = "counterparty") val counterparty: String,
    @ColumnInfo(name = "principal_rupiah") val principalRupiah: Long,
    /** Bunga flat per tahun dalam persen; 0 = tanpa bunga. */
    @ColumnInfo(name = "interest_rate_percent") val interestRatePercent: Double,
    @ColumnInfo(name = "tenor_months") val tenorMonths: Int,
    @ColumnInfo(name = "monthly_installment_rupiah") val monthlyInstallmentRupiah: Long,
    /** Total kewajiban = pokok + estimasi bunga flat selama tenor. */
    @ColumnInfo(name = "total_rupiah") val totalRupiah: Long,
    /** 'tahun' | 'bulan' — dasar hitung bunga. */
    @ColumnInfo(name = "interest_period", defaultValue = "tahun") val interestPeriod: String = "tahun",
    /** YYYY-MM-DD pencairan/jatuh tempo cicilan pertama. */
    @ColumnInfo(name = "started_at") val startedAt: String,
    @ColumnInfo(name = "paid_installments") val paidInstallments: Int,
    /** 'active' | 'settled' */
    @ColumnInfo(name = "status") val status: String,
    @ColumnInfo(name = "note") val note: String?,
    @ColumnInfo(name = "created_at") val createdAt: String,
    @ColumnInfo(name = "updated_at") val updatedAt: String,
)
