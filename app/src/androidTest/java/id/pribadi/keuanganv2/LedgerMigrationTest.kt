package id.pribadi.keuanganv2

import android.content.Context
import android.content.ContextWrapper
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import id.pribadi.keuanganv2.data.AttachmentRepository
import id.pribadi.keuanganv2.data.FinanceRepository
import id.pribadi.keuanganv2.data.TransactionType
import id.pribadi.keuanganv2.data.SubscriptionRepository
import id.pribadi.keuanganv2.data.local.EncryptedDatabaseStorage
import id.pribadi.keuanganv2.data.local.FinanceDatabase
import id.pribadi.keuanganv2.data.local.entity.HISTORY_WALLET_ID
import id.pribadi.keuanganv2.data.local.entity.CategoryEntity
import id.pribadi.keuanganv2.data.local.entity.CurrencyRate
import id.pribadi.keuanganv2.data.local.entity.WalletAccountEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class LedgerMigrationTest {
    @Test
    fun upgradesPlaintextHistoryAndExportsPortableSnapshot() = runBlocking {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val directory = kotlin.io.path.createTempDirectory(instrumentation.targetContext.cacheDir.toPath(), "ledger-migration-").toFile()
        val context = object : ContextWrapper(instrumentation.targetContext) {
            override fun getApplicationContext(): Context = this
            override fun getDatabasePath(name: String) = File(directory, File(name).name)
            override fun getNoBackupFilesDir() = directory
        }
        val legacy = context.getDatabasePath(FinanceDatabase.NAME)
        val schemaFile = "id.pribadi.keuanganv2.data.local.FinanceDatabase/6.json"
        try {
            val schema = instrumentation.context.assets.open(schemaFile).bufferedReader().use {
                JSONObject(it.readText()).getJSONObject("database").getJSONArray("entities")
            }
            SQLiteDatabase.openOrCreateDatabase(legacy, null).use { db ->
                for (index in 0 until schema.length()) {
                    val entity = schema.getJSONObject(index)
                    val table = entity.getString("tableName")
                    db.execSQL(entity.getString("createSql").replace("\${TABLE_NAME}", table))
                    val indices = entity.optJSONArray("indices") ?: continue
                    for (i in 0 until indices.length()) {
                        db.execSQL(indices.getJSONObject(i).getString("createSql").replace("\${TABLE_NAME}", table))
                    }
                }
                db.execSQL("INSERT INTO categories VALUES ('salary', 'Gaji', 'income', 1, '2026-01-01')")
                db.execSQL(
                    """
                    INSERT INTO transactions
                        (id, type, amount_rupiah, title, category_id, occurred_at, created_at, updated_at)
                    VALUES ('legacy', 'income', 100000, 'Gaji', 'salary', '2026-01-01', '2026-01-01', '2026-01-01')
                    """.trimIndent(),
                )
                db.version = 6
            }

            val storage = EncryptedDatabaseStorage(context)
            val database = Room.databaseBuilder(context, FinanceDatabase::class.java, FinanceDatabase.NAME)
                .addMigrations(FinanceDatabase.MIGRATION_6_7)
                .openHelperFactory(storage)
                .build()
            try {
                assertEquals(HISTORY_WALLET_ID, database.transactionDao().getById("legacy")?.walletId)
                val balance = database.walletAccountDao().observeBalances("2026-02-01").first().single()
                assertEquals("Riwayat IDR", balance.name)
                assertEquals(100_000L, balance.balance)
                assertNotEquals("SQLite format 3", legacy.inputStream().use { stream ->
                    ByteArray(15).also { bytes -> stream.read(bytes) }.toString(Charsets.US_ASCII)
                })
                val accounts = database.walletAccountDao()
                accounts.insert(WalletAccountEntity(
                    id = "usd", name = "Dompet USD", type = "cash", accountNumber = "", ownerName = "",
                    note = null, createdAt = "2026-01-01", updatedAt = "2026-01-01", currencyCode = "USD",
                ))
                accounts.saveRate(CurrencyRate("USD", "16000"))
                database.categoryDao().insert(CategoryEntity("fee", "Biaya", "expense", false, "2026-01-01"))
                val repository = FinanceRepository(database, AttachmentRepository(context, database), SubscriptionRepository(database))
                repository.insertTransaction(
                    transactionId = "transfer", type = TransactionType.TRANSFER,
                    amount = 50_000, title = "Pindah dana", categoryId = "fee", occurredAt = "2026-01-05",
                    note = null, walletId = HISTORY_WALLET_ID, targetWalletId = "usd", adminFee = 1_000,
                    receivedAmount = 310,
                )
                val balances = accounts.observeBalances("2026-02-01").first().associate { wallet -> wallet.id to wallet.balance }
                assertEquals(49_000L, balances[HISTORY_WALLET_ID])
                assertEquals(310L, balances["usd"])
                assertEquals(1_000L, database.transactionDao().getMonthlyTotals("2026-01-01", "2026-02-01").expense_rupiah)

                val snapshot = File(directory, "export.sqlite")
                storage.exportSnapshot(snapshot)
                SQLiteDatabase.openDatabase(snapshot.path, null, SQLiteDatabase.OPEN_READONLY).use { exported ->
                    assertEquals(FinanceDatabase.VERSION, exported.version)
                    exported.rawQuery("SELECT wallet_id FROM transactions WHERE id = 'legacy'", null).use { row ->
                        check(row.moveToFirst())
                        assertEquals(HISTORY_WALLET_ID, row.getString(0))
                    }
                }
            } finally {
                database.close()
            }
        } finally {
            directory.deleteRecursively()
        }
        Unit
    }
}
