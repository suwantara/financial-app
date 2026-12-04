package id.pribadi.keuanganv2.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import id.pribadi.keuanganv2.data.local.entity.RecurringTemplate
import id.pribadi.keuanganv2.data.local.entity.TagEntity
import id.pribadi.keuanganv2.data.local.entity.TransactionSplit
import id.pribadi.keuanganv2.data.local.entity.TransactionTag
import kotlinx.coroutines.flow.Flow

data class TaggedTransaction(val transaction_id: String, val name: String)

data class NamedExpense(val label: String, val amount: Long)

@Dao
interface TransactionDetailsDao {
    @Query("SELECT tt.transaction_id, tags.name FROM transaction_tags tt JOIN tags ON tags.id = tt.tag_id ORDER BY tags.name")
    suspend fun allTaggedTransactions(): List<TaggedTransaction>

    @Query("SELECT * FROM transaction_splits WHERE transaction_id = :id ORDER BY category_id")
    suspend fun splits(id: String): List<TransactionSplit>

    @Query("SELECT tags.* FROM tags JOIN transaction_tags tt ON tags.id = tt.tag_id WHERE tt.transaction_id = :id ORDER BY tags.name")
    suspend fun tags(id: String): List<TagEntity>

    @Query("DELETE FROM transaction_splits WHERE transaction_id = :id")
    suspend fun deleteSplits(id: String)

    @Query("DELETE FROM transaction_tags WHERE transaction_id = :id")
    suspend fun deleteTags(id: String)

    @Insert
    suspend fun saveSplits(splits: List<TransactionSplit>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun saveTags(tags: List<TagEntity>)

    @Insert
    suspend fun linkTags(links: List<TransactionTag>)

    @Transaction
    suspend fun replaceDetails(transactionId: String, splits: List<TransactionSplit>, tags: List<TagEntity>) {
        deleteSplits(transactionId)
        deleteTags(transactionId)
        saveSplits(splits)
        saveTags(tags)
        linkTags(tags.map { TransactionTag(transactionId, it.id) })
    }

    @Query(
        """
        SELECT tags.name AS label, SUM(t.amount_rupiah) AS amount
        FROM transactions t JOIN transaction_tags tt ON tt.transaction_id = t.id
        JOIN tags ON tags.id = tt.tag_id
        WHERE t.is_reconciliation = 0 AND t.type = 'expense' AND t.occurred_at >= :from AND t.occurred_at < :to
        GROUP BY tags.id ORDER BY amount DESC
        """,
    )
    fun expensesByTag(from: String, to: String): Flow<List<NamedExpense>>

    @Query(
        """
        SELECT title AS label, SUM(amount_rupiah) AS amount
        FROM transactions
        WHERE is_reconciliation = 0 AND type = 'expense' AND occurred_at >= :from AND occurred_at < :to
        GROUP BY title COLLATE NOCASE ORDER BY amount DESC
        """,
    )
    fun expensesByMerchant(from: String, to: String): Flow<List<NamedExpense>>

    @Query("SELECT * FROM recurring_templates ORDER BY next_execution_date, title")
    fun observeRecurring(): Flow<List<RecurringTemplate>>

    @Query("SELECT * FROM recurring_templates WHERE is_active = 1 AND next_execution_date <= :today ORDER BY next_execution_date LIMIT 100")
    suspend fun dueRecurring(today: String): List<RecurringTemplate>

    @Query("SELECT * FROM recurring_templates WHERE id = :id")
    suspend fun recurring(id: String): RecurringTemplate?

    @Upsert
    suspend fun saveRecurring(template: RecurringTemplate)

    @Query("UPDATE recurring_templates SET is_active = :active WHERE id = :id")
    suspend fun setRecurringActive(id: String, active: Boolean)

    @Query("DELETE FROM recurring_templates WHERE id = :id")
    suspend fun deleteRecurring(id: String)

    @Query("DELETE FROM recurring_templates")
    suspend fun deleteAllRecurring()

    @Query("DELETE FROM tags")
    suspend fun deleteAllTags()
}
