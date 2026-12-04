package id.pribadi.keuanganv2.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import id.pribadi.keuanganv2.data.local.entity.BudgetEntity
import id.pribadi.keuanganv2.data.local.entity.SavingsGoalEntity
import kotlinx.coroutines.flow.Flow

data class MonthlyCategoryExpense(val period: String, val category_id: String, val spent: Long)

@Dao
interface PlanningDao {
    @Query("SELECT * FROM budgets WHERE period <= :period ORDER BY period")
    fun observeBudgets(period: String): Flow<List<BudgetEntity>>

    @Query(
        """
        SELECT period, category_id, SUM(amount) AS spent FROM (
            SELECT substr(t.occurred_at, 1, 7) AS period, t.category_id,
                CASE WHEN t.type = 'transfer' THEN t.admin_fee ELSE t.amount_rupiah END AS amount
            FROM transactions t
            WHERE t.is_reconciliation = 0 AND (t.type = 'expense' OR t.admin_fee > 0) AND t.occurred_at < :to
                AND NOT EXISTS(SELECT 1 FROM transaction_splits s WHERE s.transaction_id = t.id)
            UNION ALL
            SELECT substr(t.occurred_at, 1, 7), s.category_id, s.amount
            FROM transaction_splits s JOIN transactions t ON t.id = s.transaction_id WHERE t.occurred_at < :to
        ) GROUP BY period, category_id
        """,
    )
    fun observeCategorySpending(to: String): Flow<List<MonthlyCategoryExpense>>

    @Upsert
    suspend fun saveBudget(budget: BudgetEntity)

    @Query("SELECT * FROM savings_goals ORDER BY name COLLATE NOCASE")
    fun observeGoals(): Flow<List<SavingsGoalEntity>>

    @Upsert
    suspend fun saveGoal(goal: SavingsGoalEntity)

    @Query("DELETE FROM savings_goals WHERE id = :id")
    suspend fun deleteGoal(id: String)

    @Query("DELETE FROM savings_goals")
    suspend fun deleteGoals()
}
