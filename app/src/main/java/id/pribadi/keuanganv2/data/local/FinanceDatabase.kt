package id.pribadi.keuanganv2.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import id.pribadi.keuanganv2.data.local.dao.AppSettingDao
import id.pribadi.keuanganv2.data.local.dao.AttachmentDao
import id.pribadi.keuanganv2.data.local.dao.CategoryDao
import id.pribadi.keuanganv2.data.local.dao.LoanDao
import id.pribadi.keuanganv2.data.local.dao.SubscriptionDao
import id.pribadi.keuanganv2.data.local.dao.TransactionDao
import id.pribadi.keuanganv2.data.local.dao.WalletAccountDao
import id.pribadi.keuanganv2.data.local.entity.AppSettingEntity
import id.pribadi.keuanganv2.data.local.entity.AttachmentEntity
import id.pribadi.keuanganv2.data.local.entity.CategoryEntity
import id.pribadi.keuanganv2.data.local.entity.LoanEntity
import id.pribadi.keuanganv2.data.local.entity.SubscriptionEntity
import id.pribadi.keuanganv2.data.local.entity.TransactionEntity
import id.pribadi.keuanganv2.data.local.entity.WalletAccountEntity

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
        WalletAccountEntity::class,
        LoanEntity::class,
    ],
    version = 6,
    exportSchema = true,
)
abstract class FinanceDatabase : RoomDatabase() {
    abstract fun categoryDao(): CategoryDao
    abstract fun transactionDao(): TransactionDao
    abstract fun subscriptionDao(): SubscriptionDao
    abstract fun attachmentDao(): AttachmentDao
    abstract fun appSettingDao(): AppSettingDao
    abstract fun walletAccountDao(): WalletAccountDao
    abstract fun loanDao(): LoanDao

    companion object {
        const val NAME = "financialapp.db"

        /** Tabel wallet_accounts; nama indeks mengikuti konvensi Room. */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS wallet_accounts (
                      id TEXT PRIMARY KEY NOT NULL,
                      name TEXT NOT NULL CHECK (length(trim(name)) > 0),
                      type TEXT NOT NULL CHECK (type IN ('bank', 'ewallet')),
                      account_number TEXT NOT NULL CHECK (length(account_number) BETWEEN 4 AND 30),
                      owner_name TEXT NOT NULL CHECK (length(trim(owner_name)) > 0),
                      note TEXT,
                      created_at TEXT NOT NULL,
                      updated_at TEXT NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_wallet_accounts_created_idx ON wallet_accounts(created_at)",
                )
            }
        }

        /**
         * Perbaikan nama indeks untuk perangkat yang sudah menjalankan
         * migrasi 1->2 versi lama: Room memvalidasi indeks dengan nama
         * konvensinya sendiri (index_wallet_accounts_created_at).
         */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DROP INDEX IF EXISTS wallet_accounts_created_idx")
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_wallet_accounts_created_at ON wallet_accounts(created_at)",
                )
            }
        }

        /**
         * Versi 4: fitur hutang/piutang (tabel loans) dan kartu kredit/debit
         * di dompet. wallet_accounts dibangun ulang untuk melepas CHECK
         * (type IN ('bank','ewallet')) dari migrasi 1->2 agar 'card'
         * diterima, sekaligus menambah kolom kartu.
         */
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS loans (
                      id TEXT PRIMARY KEY NOT NULL,
                      type TEXT NOT NULL,
                      name TEXT NOT NULL,
                      counterparty TEXT NOT NULL,
                      principal_rupiah INTEGER NOT NULL,
                      interest_rate_percent REAL NOT NULL,
                      tenor_months INTEGER NOT NULL,
                      monthly_installment_rupiah INTEGER NOT NULL,
                      total_rupiah INTEGER NOT NULL,
                      started_at TEXT NOT NULL,
                      paid_installments INTEGER NOT NULL,
                      status TEXT NOT NULL,
                      note TEXT,
                      created_at TEXT NOT NULL,
                      updated_at TEXT NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_loans_type ON loans(type)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_loans_status ON loans(status)")
                db.execSQL("ALTER TABLE wallet_accounts ADD COLUMN card_network TEXT")
                db.execSQL("ALTER TABLE wallet_accounts ADD COLUMN card_expiry TEXT")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS wallet_accounts_new (
                      id TEXT PRIMARY KEY NOT NULL,
                      name TEXT NOT NULL CHECK (length(trim(name)) > 0),
                      type TEXT NOT NULL,
                      account_number TEXT NOT NULL CHECK (length(account_number) BETWEEN 4 AND 30),
                      owner_name TEXT NOT NULL CHECK (length(trim(owner_name)) > 0),
                      note TEXT,
                      created_at TEXT NOT NULL,
                      updated_at TEXT NOT NULL,
                      card_network TEXT,
                      card_expiry TEXT
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    INSERT INTO wallet_accounts_new
                      (id, name, type, account_number, owner_name, note, created_at, updated_at, card_network, card_expiry)
                    SELECT id, name, type, account_number, owner_name, note, created_at, updated_at, card_network, card_expiry
                    FROM wallet_accounts
                    """.trimIndent(),
                )
                db.execSQL("DROP TABLE wallet_accounts")
                db.execSQL("ALTER TABLE wallet_accounts_new RENAME TO wallet_accounts")
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_wallet_accounts_created_at ON wallet_accounts(created_at)",
                )
            }
        }

        /**
         * Versi 5: pinjaman dapat memilih dasar hitung bunga per tahun atau
         * per bulan (pinjaman online seperti cicilan Shopee memakai bulan).
         */
        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE loans ADD COLUMN interest_period TEXT NOT NULL DEFAULT 'tahun'",
                )
            }
        }

        /**
         * Versi 6: transaksi bisa bertag loan_id (mencatat pengeluaran yang
         * memakai dana pinjaman, cicilan, dan pencairan dana).
         */
        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE transactions ADD COLUMN loan_id TEXT")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_transactions_loan_id ON transactions(loan_id)")
            }
        }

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
