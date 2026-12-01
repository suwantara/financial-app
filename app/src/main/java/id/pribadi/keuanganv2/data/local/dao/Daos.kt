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
        SELECT t.*, c.name AS category_name
        FROM transactions t
        LEFT JOIN categories c ON c.id = t.category_id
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
          CAST(COALESCE(SUM(CASE WHEN type = 'expense' THEN amount_rupiah ELSE 0 END), 0) AS INTEGER) AS expense_rupiah
        FROM transactions
        WHERE occurred_at >= :from AND occurred_at < :to
        """,
    )
    fun observeMonthlyTotals(from: String, to: String): Flow<MonthlyTotals>

    /** Sekali baca untuk widget: saldo bulan berjalan tanpa mengikuti perubahan. */
    @Query(
        """
        SELECT
          CAST(COALESCE(SUM(CASE WHEN type = 'income' THEN amount_rupiah ELSE 0 END), 0) AS INTEGER) AS income_rupiah,
          CAST(COALESCE(SUM(CASE WHEN type = 'expense' THEN amount_rupiah ELSE 0 END), 0) AS INTEGER) AS expense_rupiah
        FROM transactions
        WHERE occurred_at >= :from AND occurred_at < :to
        """,
    )
    suspend fun getMonthlyTotals(from: String, to: String): MonthlyTotals

    @Query(
        """
        SELECT occurred_at,
          CAST(COALESCE(SUM(amount_rupiah), 0) AS INTEGER) AS total_rupiah
        FROM transactions
        WHERE type = 'expense' AND occurred_at >= :from AND occurred_at < :to
        GROUP BY occurred_at
        """,
    )
    fun observeDailyExpenseTotals(from: String, to: String): Flow<List<DailyTotal>>

    @Query(
        """
        SELECT category_id,
          CAST(COALESCE(SUM(amount_rupiah), 0) AS INTEGER) AS total_rupiah
        FROM transactions
        WHERE type = 'expense' AND occurred_at >= :from AND occurred_at < :to
        GROUP BY category_id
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

@Dao
interface WalletAccountDao {
    @Query("SELECT * FROM wallet_accounts ORDER BY created_at ASC, name COLLATE NOCASE")
    fun observeAll(): Flow<List<WalletAccountEntity>>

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
