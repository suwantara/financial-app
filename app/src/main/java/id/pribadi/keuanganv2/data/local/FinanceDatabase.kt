package id.pribadi.keuanganv2.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import id.pribadi.keuanganv2.data.local.dao.AppSettingDao
import id.pribadi.keuanganv2.data.local.dao.AttachmentDao
import id.pribadi.keuanganv2.data.local.dao.CategoryDao
import id.pribadi.keuanganv2.data.local.dao.LoanDao
import id.pribadi.keuanganv2.data.local.dao.PlanningDao
import id.pribadi.keuanganv2.data.local.dao.TransactionDetailsDao
import id.pribadi.keuanganv2.data.local.dao.SubscriptionDao
import id.pribadi.keuanganv2.data.local.dao.TransactionDao
import id.pribadi.keuanganv2.data.local.dao.WalletAccountDao
import id.pribadi.keuanganv2.data.local.entity.AppSettingEntity
import id.pribadi.keuanganv2.data.local.entity.AttachmentEntity
import id.pribadi.keuanganv2.data.local.entity.CategoryEntity
import id.pribadi.keuanganv2.data.local.entity.HISTORY_WALLET_ID
import id.pribadi.keuanganv2.data.local.entity.LoanEntity
import id.pribadi.keuanganv2.data.local.entity.BudgetEntity
import id.pribadi.keuanganv2.data.local.entity.CurrencyRate
import id.pribadi.keuanganv2.data.local.entity.CurrencyRateHistory
import id.pribadi.keuanganv2.data.local.entity.SavingsGoalEntity
import id.pribadi.keuanganv2.data.local.entity.RecurringTemplate
import id.pribadi.keuanganv2.data.local.entity.TagEntity
import id.pribadi.keuanganv2.data.local.entity.TransactionSplit
import id.pribadi.keuanganv2.data.local.entity.TransactionTag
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
        BudgetEntity::class,
        SavingsGoalEntity::class,
        CurrencyRate::class,
        CurrencyRateHistory::class,
        RecurringTemplate::class,
        TagEntity::class,
        TransactionSplit::class,
        TransactionTag::class,
    ],
    version = FinanceDatabase.VERSION,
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
    abstract fun planningDao(): PlanningDao
    abstract fun transactionDetailsDao(): TransactionDetailsDao

    companion object {
        const val VERSION = 8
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

        private fun seedHistoryWallet(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                INSERT INTO wallet_accounts
                    (id, name, type, account_number, owner_name, created_at, updated_at)
                VALUES (?, 'Riwayat IDR', 'cash', '', '', '1970-01-01', '1970-01-01')
                """.trimIndent(),
                arrayOf(HISTORY_WALLET_ID),
            )
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Permudah penyimpanan dompet tunai tanpa nomor rekening.
                db.execSQL(
                    """
                    CREATE TABLE wallet_accounts_new (
                        id TEXT PRIMARY KEY NOT NULL, name TEXT NOT NULL, type TEXT NOT NULL,
                        account_number TEXT NOT NULL, owner_name TEXT NOT NULL, note TEXT,
                        created_at TEXT NOT NULL, updated_at TEXT NOT NULL,
                        card_network TEXT, card_expiry TEXT, initial_balance INTEGER NOT NULL DEFAULT 0,
                        currency_code TEXT NOT NULL DEFAULT 'IDR'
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
                db.execSQL("CREATE INDEX index_wallet_accounts_created_at ON wallet_accounts(created_at)")
                seedHistoryWallet(db)
                db.execSQL("ALTER TABLE transactions ADD COLUMN wallet_id TEXT REFERENCES wallet_accounts(id) ON DELETE RESTRICT")
                db.execSQL("CREATE INDEX index_transactions_wallet_id ON transactions(wallet_id)")
                db.execSQL("ALTER TABLE transactions ADD COLUMN target_wallet_id TEXT REFERENCES wallet_accounts(id) ON DELETE RESTRICT")
                db.execSQL("CREATE INDEX index_transactions_target_wallet_id ON transactions(target_wallet_id)")
                db.execSQL("ALTER TABLE transactions ADD COLUMN admin_fee INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE transactions ADD COLUMN is_reconciliation INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE transactions ADD COLUMN wallet_amount INTEGER")
                db.execSQL("ALTER TABLE transactions ADD COLUMN target_amount INTEGER")
                db.execSQL("ALTER TABLE transactions ADD COLUMN wallet_admin_fee INTEGER")
                db.execSQL("ALTER TABLE transactions ADD COLUMN exchange_rate TEXT")
                db.execSQL("CREATE TABLE currency_rates (currency TEXT PRIMARY KEY NOT NULL, rate TEXT NOT NULL)")
                db.execSQL("ALTER TABLE subscriptions ADD COLUMN payment_url TEXT")
                db.execSQL("ALTER TABLE subscriptions ADD COLUMN currency_code TEXT NOT NULL DEFAULT 'IDR'")
                db.execSQL(
                    """
                    CREATE TABLE budgets (
                        category_id TEXT NOT NULL, period TEXT NOT NULL, amount_limit INTEGER NOT NULL,
                        is_rollover INTEGER NOT NULL, PRIMARY KEY(category_id, period),
                        FOREIGN KEY(category_id) REFERENCES categories(id) ON DELETE CASCADE
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    CREATE TABLE savings_goals (
                        id TEXT PRIMARY KEY NOT NULL, name TEXT NOT NULL,
                        target_amount INTEGER NOT NULL, current_amount INTEGER NOT NULL, target_date TEXT
                    )
                    """.trimIndent(),
                )
                db.execSQL("CREATE TABLE tags (id TEXT PRIMARY KEY NOT NULL, name TEXT NOT NULL)")
                db.execSQL(
                    """
                    CREATE TABLE transaction_tags (
                        transaction_id TEXT NOT NULL, tag_id TEXT NOT NULL,
                        PRIMARY KEY(transaction_id, tag_id),
                        FOREIGN KEY(transaction_id) REFERENCES transactions(id) ON DELETE CASCADE,
                        FOREIGN KEY(tag_id) REFERENCES tags(id) ON DELETE CASCADE
                    )
                    """.trimIndent(),
                )
                db.execSQL("CREATE INDEX index_transaction_tags_tag_id ON transaction_tags(tag_id)")
                db.execSQL(
                    """
                    CREATE TABLE transaction_splits (
                        transaction_id TEXT NOT NULL, category_id TEXT NOT NULL, amount INTEGER NOT NULL,
                        PRIMARY KEY(transaction_id, category_id),
                        FOREIGN KEY(transaction_id) REFERENCES transactions(id) ON DELETE CASCADE,
                        FOREIGN KEY(category_id) REFERENCES categories(id) ON DELETE RESTRICT
                    )
                    """.trimIndent(),
                )
                db.execSQL("CREATE INDEX index_transaction_splits_category_id ON transaction_splits(category_id)")
                db.execSQL(
                    """
                    CREATE TABLE recurring_templates (
                        id TEXT PRIMARY KEY NOT NULL, title TEXT NOT NULL, type TEXT NOT NULL,
                        amount INTEGER NOT NULL, category_id TEXT NOT NULL, wallet_id TEXT NOT NULL,
                        frequency TEXT NOT NULL, next_execution_date TEXT NOT NULL, is_active INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL("UPDATE transactions SET wallet_id = ?", arrayOf(HISTORY_WALLET_ID))
            }
        }

        /**
         * Kategori bawaan, daftar dan id-nya identik dengan aplikasi React
         * Native (001-initial.ts) supaya ikon dan impor data cocok.
         */
        val SeedCallback = object : RoomDatabase.Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                seedHistoryWallet(db)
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

        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE currency_rates ADD COLUMN is_manual INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE currency_rates ADD COLUMN rate_date TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE currency_rates ADD COLUMN updated_at TEXT NOT NULL DEFAULT ''")
                db.execSQL(
                    """CREATE TABLE currency_rate_history (
                        currency TEXT NOT NULL,
                        rate_date TEXT NOT NULL,
                        rate TEXT NOT NULL,
                        source TEXT NOT NULL,
                        fetched_at TEXT NOT NULL,
                        PRIMARY KEY(currency, rate_date, source)
                    )""".trimIndent(),
                )
                db.execSQL(
                    """INSERT OR IGNORE INTO currency_rate_history (currency, rate_date, rate, source, fetched_at)
                        SELECT currency, 'unknown', rate, 'manual', '' FROM currency_rates""".trimIndent(),
                )
            }
        }
    }
}
