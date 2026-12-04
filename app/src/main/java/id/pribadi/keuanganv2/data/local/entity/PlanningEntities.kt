package id.pribadi.keuanganv2.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey

@Entity(
    tableName = "budgets",
    primaryKeys = ["category_id", "period"],
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["category_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class BudgetEntity(
    @ColumnInfo(name = "category_id") val categoryId: String,
    val period: String,
    @ColumnInfo(name = "amount_limit") val amountLimit: Long,
    @ColumnInfo(name = "is_rollover") val isRollover: Boolean,
)

@Entity(tableName = "savings_goals")
data class SavingsGoalEntity(
    @PrimaryKey val id: String,
    val name: String,
    @ColumnInfo(name = "target_amount") val targetAmount: Long,
    @ColumnInfo(name = "current_amount") val currentAmount: Long,
    @ColumnInfo(name = "target_date") val targetDate: String?,
)
