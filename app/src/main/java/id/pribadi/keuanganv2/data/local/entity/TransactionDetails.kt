package id.pribadi.keuanganv2.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "transaction_splits",
    primaryKeys = ["transaction_id", "category_id"],
    foreignKeys = [
        ForeignKey(entity = TransactionEntity::class, parentColumns = ["id"], childColumns = ["transaction_id"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = CategoryEntity::class, parentColumns = ["id"], childColumns = ["category_id"], onDelete = ForeignKey.RESTRICT),
    ],
    indices = [Index("category_id")],
)
data class TransactionSplit(
    @ColumnInfo(name = "transaction_id") val transactionId: String,
    @ColumnInfo(name = "category_id") val categoryId: String,
    val amount: Long,
)

@Entity(tableName = "tags")
data class TagEntity(@PrimaryKey val id: String, val name: String)

@Entity(
    tableName = "transaction_tags",
    primaryKeys = ["transaction_id", "tag_id"],
    foreignKeys = [
        ForeignKey(entity = TransactionEntity::class, parentColumns = ["id"], childColumns = ["transaction_id"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = TagEntity::class, parentColumns = ["id"], childColumns = ["tag_id"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index("tag_id")],
)
data class TransactionTag(
    @ColumnInfo(name = "transaction_id") val transactionId: String,
    @ColumnInfo(name = "tag_id") val tagId: String,
)

@Entity(tableName = "recurring_templates")
data class RecurringTemplate(
    @PrimaryKey val id: String,
    val title: String,
    val type: String,
    val amount: Long,
    @ColumnInfo(name = "category_id") val categoryId: String,
    @ColumnInfo(name = "wallet_id") val walletId: String,
    val frequency: String,
    @ColumnInfo(name = "next_execution_date") val nextExecutionDate: String,
    @ColumnInfo(name = "is_active") val isActive: Boolean,
)
