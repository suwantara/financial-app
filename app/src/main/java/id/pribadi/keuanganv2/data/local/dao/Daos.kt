package id.pribadi.keuanganv2.data.local.dao

import androidx.room.Dao
import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import androidx.room.Upsert
import id.pribadi.keuanganv2.data.local.entity.AppSettingEntity
import id.pribadi.keuanganv2.data.local.entity.AttachmentEntity
import id.pribadi.keuanganv2.data.local.entity.CategoryEntity
import id.pribadi.keuanganv2.data.local.entity.CurrencyRate
import id.pribadi.keuanganv2.data.local.entity.CurrencyRateHistory
import id.pribadi.keuanganv2.data.local.entity.LoanEntity
import id.pribadi.keuanganv2.data.local.entity.SubscriptionEntity
import id.pribadi.keuanganv2.data.local.entity.TransactionEntity
import id.pribadi.keuanganv2.data.local.entity.WalletAccountEntity
import kotlinx.coroutines.flow.Flow

/** Total arus satu bulan; dipetakan berdasarkan nama kolom query. */
data class MonthlyTotals(
    val income_rupiah: Long,
    val expense_rupiah: Long,
)

/** Pengeluaran total satu hari (GROUP BY occurred_at). */
data class DailyTotal(
    val occurred_at: String,
    val total_rupiah: Long,
)

/** Pengeluaran total satu kategori dalam sebulan (GROUP BY category_id). */
data class CategoryExpenseTotal(
    val category_id: String,
    val total_rupiah: Long,
)

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY name COLLATE NOCASE")
    fun observeAll(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories WHERE type = :type ORDER BY name COLLATE NOCASE")
    fun observeByType(type: String): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories WHERE id = :id")
    suspend fun getById(id: String): CategoryEntity?

    @Query("SELECT * FROM categories ORDER BY name COLLATE NOCASE")
    suspend fun getAll(): List<CategoryEntity>

    @Query(
        "SELECT * FROM categories WHERE name = :name COLLATE NOCASE AND type = :type LIMIT 1",
    )
    suspend fun getByNameAndType(name: String, type: String): CategoryEntity?

    @Update
    suspend fun update(category: CategoryEntity)

    @Query("DELETE FROM categories WHERE id = :id")
    suspend fun deleteById(id: String)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(category: CategoryEntity)

    @Query("DELETE FROM categories")
    suspend fun deleteAll()

    @Query("SELECT COUNT(*) FROM categories")
    suspend fun count(): Int
}

@Dao
interface TransactionDao {
    /** Transaksi satu bulan, terbaru dulu, dengan nama kategorinya. */
    @Query(
        """
        SELECT t.*, c.name AS category_name, w.name AS wallet_name, w.currency_code AS wallet_currency, dest.name AS target_wallet_name,
            EXISTS(SELECT 1 FROM attachments a WHERE a.transaction_id = t.id) AS has_attachment,
            (SELECT GROUP_CONCAT(tags.name, ' · ') FROM tags JOIN transaction_tags tt ON tags.id = tt.tag_id
             WHERE tt.transaction_id = t.id) AS tag_names,
            EXISTS(SELECT 1 FROM transaction_splits s WHERE s.transaction_id = t.id) AS is_split
        FROM transactions t
        LEFT JOIN categories c ON c.id = t.category_id
        LEFT JOIN wallet_accounts w ON w.id = t.wallet_id
        LEFT JOIN wallet_accounts dest ON dest.id = t.target_wallet_id
        WHERE t.occurred_at >= :from AND t.occurred_at < :to
        ORDER BY t.occurred_at DESC, t.created_at DESC
        """,
    )
    fun observeMonthTransactions(from: String, to: String): Flow<List<TransactionWithCategory>>

    /** Pola CASE + SUM sama dengan getMonthlySummary di repository React Native. */
    @Query(
        """
        SELECT
          CAST(COALESCE(SUM(CASE WHEN type = 'income' THEN amount_rupiah ELSE 0 END), 0) AS INTEGER) AS income_rupiah,
          CAST(COALESCE(SUM(CASE WHEN type = 'expense' THEN amount_rupiah ELSE admin_fee END), 0) AS INTEGER) AS expense_rupiah
        FROM transactions
        WHERE is_reconciliation = 0 AND occurred_at >= :from AND occurred_at < :to
        """,
    )
    fun observeMonthlyTotals(from: String, to: String): Flow<MonthlyTotals>

    /** Sekali baca untuk widget: saldo bulan berjalan tanpa mengikuti perubahan. */
    @Query(
        """
        SELECT
          CAST(COALESCE(SUM(CASE WHEN type = 'income' THEN amount_rupiah ELSE 0 END), 0) AS INTEGER) AS income_rupiah,
          CAST(COALESCE(SUM(CASE WHEN type = 'expense' THEN amount_rupiah ELSE admin_fee END), 0) AS INTEGER) AS expense_rupiah
        FROM transactions
        WHERE is_reconciliation = 0 AND occurred_at >= :from AND occurred_at < :to
        """,
    )
    suspend fun getMonthlyTotals(from: String, to: String): MonthlyTotals

    @Query(
        """
        SELECT occurred_at,
          CAST(COALESCE(SUM(CASE WHEN type = 'transfer' THEN admin_fee ELSE amount_rupiah END), 0) AS INTEGER) AS total_rupiah
        FROM transactions
        WHERE is_reconciliation = 0 AND (type = 'expense' OR admin_fee > 0) AND occurred_at >= :from AND occurred_at < :to
        GROUP BY occurred_at
        """,
    )
    fun observeDailyExpenseTotals(from: String, to: String): Flow<List<DailyTotal>>

    @Query(
        """
        SELECT category_id, SUM(amount) AS total_rupiah FROM (
            SELECT t.category_id, CASE WHEN t.type = 'transfer' THEN t.admin_fee ELSE t.amount_rupiah END AS amount
            FROM transactions t
            WHERE t.is_reconciliation = 0 AND (t.type = 'expense' OR t.admin_fee > 0) AND t.occurred_at >= :from AND t.occurred_at < :to
                AND NOT EXISTS(SELECT 1 FROM transaction_splits s WHERE s.transaction_id = t.id)
            UNION ALL
            SELECT s.category_id, s.amount FROM transaction_splits s
            JOIN transactions t ON t.id = s.transaction_id
            WHERE t.occurred_at >= :from AND t.occurred_at < :to
        ) GROUP BY category_id
        """,
    )
    fun observeCategoryExpenseTotals(from: String, to: String): Flow<List<CategoryExpenseTotal>>

    /** Semua transaksi yang bertag pinjaman (cicilan, pencairan, dana terpakai). */
    @Query("SELECT * FROM transactions WHERE loan_id IS NOT NULL ORDER BY occurred_at DESC")
    fun observeLoanTransactions(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE id = :id")
    suspend fun getById(id: String): TransactionEntity?

    @Query("SELECT * FROM transactions ORDER BY occurred_at ASC, created_at ASC")
    suspend fun getAll(): List<TransactionEntity>

    @Query(
        "SELECT * FROM transactions WHERE subscription_id = :subscriptionId AND subscription_due_date = :dueDate LIMIT 1",
    )
    suspend fun getBySubscriptionPeriod(subscriptionId: String, dueDate: String): TransactionEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(transaction: TransactionEntity)

    @Update
    suspend fun update(transaction: TransactionEntity)

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun delete(id: String)

    @Query("DELETE FROM transactions")
    suspend fun deleteAll()

    @Query("SELECT COUNT(*) FROM transactions")
    suspend fun count(): Int
}

/** Baris join transaksi + nama kategori untuk tampilan daftar. */
data class TransactionWithCategory(
    @Embedded val transaction: TransactionEntity,
    @ColumnInfo(name = "category_name") val categoryName: String?,
    @ColumnInfo(name = "wallet_name") val walletName: String? = null,
    @ColumnInfo(name = "wallet_currency") val walletCurrency: String? = null,
    @ColumnInfo(name = "target_wallet_name") val targetWalletName: String? = null,
    @ColumnInfo(name = "has_attachment") val hasAttachment: Boolean = false,
    @ColumnInfo(name = "tag_names") val tagNames: String? = null,
    @ColumnInfo(name = "is_split") val isSplit: Boolean = false,
)

@Dao
interface LoanDao {
    @Query("SELECT * FROM loans ORDER BY status ASC, type ASC, created_at DESC")
    fun observeAll(): Flow<List<LoanEntity>>

    @Query("SELECT * FROM loans WHERE id = :id")
    suspend fun getById(id: String): LoanEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(loan: LoanEntity)

    @Update
    suspend fun update(loan: LoanEntity)

    @Query("DELETE FROM loans")
    suspend fun deleteAll()

    @Query("DELETE FROM loans WHERE id = :id")
    suspend fun delete(id: String)
}

@Dao
interface SubscriptionDao {
    @Query(
        "SELECT * FROM subscriptions ORDER BY is_active DESC, next_due_date ASC, name COLLATE NOCASE",
    )
    fun observeAll(): Flow<List<SubscriptionEntity>>

    @Query("SELECT * FROM subscriptions")
    suspend fun getAll(): List<SubscriptionEntity>

    @Query("SELECT * FROM subscriptions WHERE id = :id")
    suspend fun getById(id: String): SubscriptionEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(subscription: SubscriptionEntity)

    @Update
    suspend fun update(subscription: SubscriptionEntity)

    @Query(
        "UPDATE subscriptions SET is_active = :isActive, updated_at = :updatedAt WHERE id = :id",
    )
    suspend fun setActive(id: String, isActive: Boolean, updatedAt: String)

    @Query("DELETE FROM subscriptions")
    suspend fun deleteAll()

    @Query("SELECT COUNT(*) FROM subscriptions")
    suspend fun count(): Int
}

@Dao
interface AttachmentDao {
    @Query("SELECT * FROM attachments WHERE transaction_id = :transactionId ORDER BY created_at ASC")
    fun observeForTransaction(transactionId: String): Flow<List<AttachmentEntity>>

    @Query("SELECT * FROM attachments WHERE transaction_id = :transactionId ORDER BY created_at ASC")
    suspend fun getByTransaction(transactionId: String): List<AttachmentEntity>

    @Query("SELECT * FROM attachments WHERE id = :id")
    suspend fun getById(id: String): AttachmentEntity?

    @Query("SELECT * FROM attachments ORDER BY relative_path")
    suspend fun getAll(): List<AttachmentEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(attachment: AttachmentEntity)

    @Query("DELETE FROM attachments WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM attachments WHERE transaction_id = :transactionId")
    suspend fun deleteForTransaction(transactionId: String)

    @Query("DELETE FROM attachments")
    suspend fun deleteAll()

    @Query("SELECT COUNT(*) FROM attachments")
    suspend fun count(): Int
}

@Dao
interface AppSettingDao {
    @Query("SELECT value FROM app_settings WHERE `key` = :key")
    suspend fun getValue(key: String): String?

    @Query("SELECT value FROM app_settings WHERE `key` = 'monthly_budget_rupiah'")
    fun observeMonthlyBudget(): Flow<String?>

    @Upsert
    suspend fun upsert(setting: AppSettingEntity)

    @Query("DELETE FROM app_settings WHERE `key` = :key")
    suspend fun delete(key: String)
}

data class WalletBalance(
    val id: String,
    val name: String,
    val balance: Long,
    val currency: String = "IDR",
    val exchange_rate: String? = null,
)

@Dao
interface WalletAccountDao {
    @Query(
        """
        SELECT w.id, w.name, w.currency_code AS currency, rate.rate AS exchange_rate, w.initial_balance + COALESCE(
            SUM(CASE
                WHEN t.target_wallet_id = w.id THEN COALESCE(t.target_amount, t.amount_rupiah)
                WHEN t.type = 'income' THEN COALESCE(t.wallet_amount, t.amount_rupiah)
                WHEN t.type = 'expense' THEN -COALESCE(t.wallet_amount, t.amount_rupiah)
                WHEN t.type = 'transfer' THEN -COALESCE(t.wallet_amount, t.amount_rupiah) - COALESCE(t.wallet_admin_fee, t.admin_fee)
                ELSE 0
            END), 0
        ) AS balance
        FROM wallet_accounts w LEFT JOIN transactions t
            ON (t.wallet_id = w.id OR t.target_wallet_id = w.id) AND t.occurred_at < :before
        LEFT JOIN currency_rates rate ON rate.currency = w.currency_code
        GROUP BY w.id ORDER BY w.created_at, w.name COLLATE NOCASE
        """,
    )
    fun observeBalances(before: String): Flow<List<WalletBalance>>

    @Query(
        """
        SELECT w.initial_balance + COALESCE(SUM(CASE
            WHEN t.target_wallet_id = w.id THEN COALESCE(t.target_amount, t.amount_rupiah)
            WHEN t.type = 'income' THEN COALESCE(t.wallet_amount, t.amount_rupiah)
            WHEN t.type = 'expense' THEN -COALESCE(t.wallet_amount, t.amount_rupiah)
            WHEN t.type = 'transfer' THEN -COALESCE(t.wallet_amount, t.amount_rupiah) - COALESCE(t.wallet_admin_fee, t.admin_fee)
            ELSE 0
        END), 0)
        FROM wallet_accounts w LEFT JOIN transactions t
            ON (t.wallet_id = w.id OR t.target_wallet_id = w.id) AND t.occurred_at <= :day
        WHERE w.id = :id GROUP BY w.id
        """,
    )
    suspend fun balanceOnDate(id: String, day: String): Long?

    @Query("SELECT wallet_id FROM transactions WHERE wallet_id IS NOT NULL GROUP BY wallet_id ORDER BY COUNT(*) DESC, MAX(occurred_at) DESC, wallet_id LIMIT 1")
    suspend fun mostUsedWallet(): String?

    @Query("SELECT * FROM wallet_accounts ORDER BY created_at ASC, name COLLATE NOCASE")
    fun observeAll(): Flow<List<WalletAccountEntity>>

    @Query("SELECT rate FROM currency_rates WHERE currency = :currency")
    suspend fun getRate(currency: String): String?

    @Query("SELECT * FROM currency_rates")
    fun observeRates(): Flow<List<CurrencyRate>>

    @Query("SELECT * FROM currency_rates WHERE currency = :currency")
    suspend fun getRateRecord(currency: String): CurrencyRate?

    @Upsert
    suspend fun saveRate(value: CurrencyRate)

    @Upsert
    suspend fun saveRateHistory(value: CurrencyRateHistory)

    @Query("SELECT * FROM currency_rate_history ORDER BY rate_date DESC, fetched_at DESC LIMIT 120")
    fun observeRateHistory(): Flow<List<CurrencyRateHistory>>

    @Query("SELECT DISTINCT currency FROM currency_rate_history WHERE source = 'auto'")
    fun observeAutomaticRateCurrencies(): Flow<List<String>>

    @Query("SELECT * FROM currency_rate_history WHERE currency = :currency AND source = 'auto' ORDER BY rate_date DESC, fetched_at DESC LIMIT 1")
    suspend fun latestAutomaticRate(currency: String): CurrencyRateHistory?

    @Query("SELECT fetched_at FROM currency_rate_history WHERE source = 'auto' ORDER BY fetched_at DESC LIMIT 1")
    suspend fun latestAutomaticFetch(): String?

    @Query("SELECT * FROM wallet_accounts")
    suspend fun getAll(): List<WalletAccountEntity>

    @Query("SELECT * FROM wallet_accounts WHERE id = :id")
    suspend fun getById(id: String): WalletAccountEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(account: WalletAccountEntity)

    @Update
    suspend fun update(account: WalletAccountEntity)

    @Query("DELETE FROM wallet_accounts WHERE id = :id")
    suspend fun delete(id: String)

    @Query("DELETE FROM wallet_accounts")
    suspend fun deleteAll()
}
