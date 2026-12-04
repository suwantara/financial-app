package id.pribadi.keuanganv2.data.local.entity

import androidx.room.Entity
import androidx.room.ColumnInfo
import androidx.room.PrimaryKey

@Entity(tableName = "currency_rates")
data class CurrencyRate(
    @PrimaryKey val currency: String,
    val rate: String,
    @ColumnInfo(name = "is_manual", defaultValue = "1") val isManual: Boolean = true,
    @ColumnInfo(name = "rate_date", defaultValue = "") val rateDate: String = "",
    @ColumnInfo(name = "updated_at", defaultValue = "") val updatedAt: String = "",
)

@Entity(tableName = "currency_rate_history", primaryKeys = ["currency", "rate_date", "source"])
data class CurrencyRateHistory(
    val currency: String,
    @ColumnInfo(name = "rate_date") val rateDate: String,
    val rate: String,
    val source: String,
    @ColumnInfo(name = "fetched_at") val fetchedAt: String,
)
