package id.pribadi.keuanganv2.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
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

        /**
         * Kategori bawaan, daftar dan id-nya identik dengan aplikasi React
         * Native (001-initial.ts) supaya ikon dan impor data cocok.
         */
        val SeedCallback = object : RoomDatabase.Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                db.execSQL(
                    """
                    INSERT INTO categories (id, name, type, is_default, created_at) VALUES
                      ('income-salary', 'Gaji', 'income', 1, strftime('%Y-%m-%dT%H:%M:%fZ', 'now')),
                      ('income-business', 'Usaha', 'income', 1, strftime('%Y-%m-%dT%H:%M:%fZ', 'now')),
                      ('income-gift', 'Hadiah', 'income', 1, strftime('%Y-%m-%dT%H:%M:%fZ', 'now')),
                      ('income-other', 'Lainnya', 'income', 1, strftime('%Y-%m-%dT%H:%M:%fZ', 'now')),
                      ('expense-food', 'Makanan', 'expense', 1, strftime('%Y-%m-%dT%H:%M:%fZ', 'now')),
                      ('expense-transport', 'Transportasi', 'expense', 1, strftime('%Y-%m-%dT%H:%M:%fZ', 'now')),
                      ('expense-shopping', 'Belanja', 'expense', 1, strftime('%Y-%m-%dT%H:%M:%fZ', 'now')),
                      ('expense-bills', 'Tagihan', 'expense', 1, strftime('%Y-%m-%dT%H:%M:%fZ', 'now')),
                      ('expense-health', 'Kesehatan', 'expense', 1, strftime('%Y-%m-%dT%H:%M:%fZ', 'now')),
                      ('expense-home', 'Rumah', 'expense', 1, strftime('%Y-%m-%dT%H:%M:%fZ', 'now')),
                      ('expense-entertainment', 'Hiburan', 'expense', 1, strftime('%Y-%m-%dT%H:%M:%fZ', 'now')),
                      ('expense-subscriptions', 'Langganan', 'expense', 1, strftime('%Y-%m-%dT%H:%M:%fZ', 'now')),
                      ('expense-other', 'Lainnya', 'expense', 1, strftime('%Y-%m-%dT%H:%M:%fZ', 'now'))
                    """.trimIndent(),
                )
            }
        }
    }
}
