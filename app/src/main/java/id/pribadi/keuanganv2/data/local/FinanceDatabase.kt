package id.pribadi.keuanganv2.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import id.pribadi.keuanganv2.data.local.dao.AppSettingDao
import id.pribadi.keuanganv2.data.local.dao.AttachmentDao
import id.pribadi.keuanganv2.data.local.dao.CategoryDao
import id.pribadi.keuanganv2.data.local.dao.SubscriptionDao
import id.pribadi.keuanganv2.data.local.dao.TransactionDao
import id.pribadi.keuanganv2.data.local.entity.AppSettingEntity
import id.pribadi.keuanganv2.data.local.entity.AttachmentEntity
import id.pribadi.keuanganv2.data.local.entity.CategoryEntity
import id.pribadi.keuanganv2.data.local.entity.SubscriptionEntity
import id.pribadi.keuanganv2.data.local.entity.TransactionEntity

/**
 * Versi 1 dengan skema identik dengan database aplikasi React Native, jadi
 * data lama nantinya diimpor lewat file cadangan .kfb (fase 6), bukan
 * lewat pembukaan file database langsung.
 */
@Database(
    entities = [
        CategoryEntity::class,
        SubscriptionEntity::class,
        TransactionEntity::class,
        AttachmentEntity::class,
        AppSettingEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class FinanceDatabase : RoomDatabase() {
    abstract fun categoryDao(): CategoryDao
    abstract fun transactionDao(): TransactionDao
    abstract fun subscriptionDao(): SubscriptionDao
    abstract fun attachmentDao(): AttachmentDao
    abstract fun appSettingDao(): AppSettingDao

    companion object {
        const val NAME = "financialapp.db"
    }
}
