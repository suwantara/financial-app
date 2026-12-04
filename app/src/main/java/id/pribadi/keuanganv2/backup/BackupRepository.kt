package id.pribadi.keuanganv2.backup

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import android.database.Cursor
import androidx.room.withTransaction
import id.pribadi.keuanganv2.data.local.FinanceDatabase
import id.pribadi.keuanganv2.data.local.entity.AppSettingEntity
import id.pribadi.keuanganv2.data.local.entity.AttachmentEntity
import id.pribadi.keuanganv2.data.local.entity.CategoryEntity
import id.pribadi.keuanganv2.data.local.entity.BudgetEntity
import id.pribadi.keuanganv2.data.local.entity.CurrencyRate
import id.pribadi.keuanganv2.data.local.entity.CurrencyRateHistory
import id.pribadi.keuanganv2.data.local.entity.SavingsGoalEntity
import id.pribadi.keuanganv2.data.local.entity.RecurringTemplate
import id.pribadi.keuanganv2.data.local.entity.TagEntity
import id.pribadi.keuanganv2.data.local.entity.TransactionSplit
import id.pribadi.keuanganv2.data.local.entity.TransactionTag
import id.pribadi.keuanganv2.data.local.entity.HISTORY_WALLET_ID
import id.pribadi.keuanganv2.data.local.entity.LoanEntity
import id.pribadi.keuanganv2.data.local.entity.SubscriptionEntity
import id.pribadi.keuanganv2.data.local.entity.TransactionEntity
import id.pribadi.keuanganv2.data.local.entity.WalletAccountEntity
import id.pribadi.keuanganv2.util.nowIso
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

class BackupException(message: String) : Exception(message)

data class BackupMetadata(
    val createdAt: String,
    val databaseVersion: Int,
    val transactionCount: Int,
    val subscriptionCount: Int,
    val attachmentCount: Int,
    val walletCount: Int,
    val totalBytes: Long,
)

/**
 * Backup/restore versi Kotlin: kontainer .kfb sama (enkripsi paritas dengan
 * versi React Native), payload berisi manifest.json + database.sqlite +
 * media/.
 *
 * Import menerima cadangan Kendali dan cadangan lama React Native.
 */
class BackupRepository(
    private val context: Context,
    private val database: FinanceDatabase,
    private val exportSnapshot: (File) -> Unit,
) {

    private val attachmentDao = database.attachmentDao()
    private val transactionDao = database.transactionDao()
    private val subscriptionDao = database.subscriptionDao()
    private val categoryDao = database.categoryDao()

    private suspend fun mediaFiles(): List<Triple<String, File, Long>> {
        val dir = File(context.filesDir, "attachments")
        val rows = database.attachmentDao().getAll()
        return rows.mapNotNull { attachment ->
            val file = File(dir, attachment.relativePath)
            if (file.exists()) Triple(attachment.relativePath, file, file.length()) else null
        }
    }

    suspend fun exportBackup(passphrase: String): File = withContext(Dispatchers.IO) {
        if (passphrase.trim().length < 12) {
            throw BackupException("Kata sandi cadangan minimal 12 karakter.")
        }
        val workDir = kotlin.io.path.createTempDirectory(context.cacheDir.toPath(), "backup-export-").toFile()
        val dbFile = File(workDir, "database.sqlite")
        val zipFile = File(workDir, "archive.zip")
        val destination = File(context.cacheDir, "kendali-${System.currentTimeMillis()}.kfb")

        try {
            database.openHelper.writableDatabase
            exportSnapshot(dbFile)
            val media = mediaFiles()

            ZipOutputStream(BufferedOutputStream(FileOutputStream(zipFile))).use { zip ->
                val manifest = JSONObject().apply {
                    put("format", "keuangan-pribadi-backup")
                    put("version", 1)
                    put("databaseVersion", FinanceDatabase.VERSION)
                    put("createdAt", nowIso())
                    put("generator", "keuangan-pribadi-v2")
                    val mediaArray = JSONArray()
                    media.forEach { (relativePath, _, sizeBytes) ->
                        mediaArray.put(JSONObject().put("relativePath", relativePath).put("sizeBytes", sizeBytes))
                    }
                    put("media", mediaArray)
                }
                zip.putNextEntry(ZipEntry("manifest.json"))
                zip.write(manifest.toString(2).toByteArray(Charsets.UTF_8))
                zip.closeEntry()

                zip.putNextEntry(ZipEntry("database.sqlite"))
                FileInputStream(dbFile).use { it.copyTo(zip) }
                zip.closeEntry()

                media.forEach { (relativePath, file, _) ->
                    zip.putNextEntry(ZipEntry("media/$relativePath"))
                    FileInputStream(file).use { it.copyTo(zip) }
                    zip.closeEntry()
                }
            }

            KfbCrypto.encryptArchive(zipFile, destination, passphrase)
            destination
        } finally {
            dbFile.delete()
            zipFile.delete()
            workDir.delete()
        }
    }

    /** Pemeriksaan tanpa mengubah data: metadata + validasi isi cadangan. */
    suspend fun inspectBackup(archiveUri: Uri, passphrase: String): BackupMetadata =
        withContext(Dispatchers.IO) {
            val stage = kotlin.io.path.createTempDirectory(context.cacheDir.toPath(), "backup-inspect-").toFile()
            val inputCopy = File(stage, "source.kfb")
            val plaintextZip = File(stage, "source.zip")
            val payload = File(stage, "payload").apply { mkdirs() }
            try {
                copyUriToFile(archiveUri, inputCopy)
                KfbCrypto.decryptArchive(inputCopy, plaintextZip, passphrase)
                unzipTo(plaintextZip, payload)
                openAndMigrateStaged(payload)
            } finally {
                inputCopy.delete()
                plaintextZip.delete()
                stage.deleteRecursively()
            }
        }

    /**
     * Pulihkan transaksi, langganan, kategori dan lampiran, serta data dompet
     * dan pinjaman sesuai versi cadangan.
     */
    suspend fun restoreBackup(archiveUri: Uri, passphrase: String): BackupMetadata =
        withContext(Dispatchers.IO) {
            val stage = kotlin.io.path.createTempDirectory(context.cacheDir.toPath(), "backup-import-").toFile()
            val inputCopy = File(stage, "source.kfb")
            val plaintextZip = File(stage, "source.zip")
            val payload = File(stage, "payload").apply { mkdirs() }
            try {
                copyUriToFile(archiveUri, inputCopy)
                KfbCrypto.decryptArchive(inputCopy, plaintextZip, passphrase)
                unzipTo(plaintextZip, payload)
                val metadata = openAndMigrateStaged(payload)
                val stagedDbFile = File(payload, "database.sqlite")
                restoreRows(stagedDbFile, payload)
                metadata
            } finally {
                inputCopy.delete()
                plaintextZip.delete()
                stage.deleteRecursively()
            }
        }

    private fun copyUriToFile(uri: Uri, target: File) {
        context.contentResolver.openInputStream(uri)?.use { input ->
            BufferedOutputStream(FileOutputStream(target)).use { output ->
                input.copyTo(output)
            }
        } ?: throw BackupException("File cadangan tidak dapat dibaca.")
    }

    private fun unzipTo(zipFile: File, stageDir: File) {
        ZipInputStream(BufferedInputStream(FileInputStream(zipFile))).use { zip ->
            var entry: ZipEntry? = zip.nextEntry
            while (entry != null) {
                val name = entry.name
                require(name.isNotEmpty() && !name.contains("..") && !name.startsWith("/")) {
                    "Lokasi file di dalam cadangan tidak aman."
                }
                val target = File(stageDir, name)
                if (entry.isDirectory) {
                    target.mkdirs()
                } else {
                    target.parentFile?.mkdirs()
                    BufferedOutputStream(FileOutputStream(target)).use { output -> zip.copyTo(output) }
                }
                entry = zip.nextEntry
            }
        }
    }

    /**
     * Validasi isi cadangan dan bawa database staged ke versi 3 (SQL mentah,
     * memakai nama indeks konvensi Room). Mengembalikan metadata.
     */
    private fun openAndMigrateStaged(stage: File): BackupMetadata {
        val manifestFile = File(stage, "manifest.json")
            .takeIf { it.exists() } ?: throw BackupException("Cadangan tidak memuat manifest.")
        val manifest = JSONObject(manifestFile.readText())
        if (manifest.optString("format") != "keuangan-pribadi-backup") {
            throw BackupException("Format file cadangan tidak dikenali.")
        }
        val databaseVersion = manifest.optInt("databaseVersion", 1)
        if (databaseVersion < 1 || databaseVersion > FinanceDatabase.VERSION) {
            throw BackupException("Versi database cadangan tidak didukung.")
        }

        val stagedDbFile = File(stage, "database.sqlite")
        if (!stagedDbFile.exists()) throw BackupException("Cadangan tidak memuat database.")
        SQLiteDatabase.openDatabase(
            stagedDbFile.absolutePath,
            null,
            SQLiteDatabase.OPEN_READWRITE,
        ).use { db ->
            val integrity = db.rawQuery("PRAGMA integrity_check", null).use { cursor ->
                cursor.moveToFirst()
                cursor.getString(0)
            }
            if (integrity != "ok") throw BackupException("Database cadangan gagal pemeriksaan integritas.")

            val version = db.version
            if (version < 2) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS app_settings (
                      key TEXT PRIMARY KEY NOT NULL,
                      value TEXT NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL("PRAGMA user_version = 2")
            }
            if (version < 3) {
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
                db.execSQL("PRAGMA user_version = 3")
            }
            val tables = db.rawQuery(
                "SELECT name FROM sqlite_master WHERE type = 'table' AND name NOT LIKE 'sqlite_%' ORDER BY name",
                null,
            ).use { cursor ->
                buildList { while (cursor.moveToNext()) add(cursor.getString(0)) }
            }
            val requiredTables = setOf("app_settings", "attachments", "categories", "subscriptions", "transactions", "wallet_accounts")
            if (!tables.containsAll(requiredTables) || version > FinanceDatabase.VERSION) {
                throw BackupException("Struktur database cadangan tidak sesuai.")
            }

            return BackupMetadata(
                createdAt = manifest.optString("createdAt"),
                databaseVersion = databaseVersion,
                transactionCount = db.count("transactions"),
                subscriptionCount = db.count("subscriptions"),
                attachmentCount = db.count("attachments"),
                walletCount = db.count("wallet_accounts"),
                totalBytes = 0,
            )
        }
    }

    /** Hitung baris tabel staged database (helper SQL mentah). */
    private fun SQLiteDatabase.count(table: String): Int =
        rawQuery("SELECT COUNT(*) FROM $table", null).use { cursor ->
            cursor.moveToFirst()
            cursor.getInt(0)
        }

    private data class BackupRows(
        val categories: List<CategoryEntity>,
        val subscriptions: List<SubscriptionEntity>,
        val transactions: List<TransactionEntity>,
        val wallets: List<WalletAccountEntity>,
        val loans: List<LoanEntity>?,
        val attachments: List<AttachmentEntity>,
        val settings: List<AppSettingEntity>,
        val budgets: List<BudgetEntity>,
        val rates: List<CurrencyRate>,
        val rateHistory: List<CurrencyRateHistory>,
        val goals: List<SavingsGoalEntity>?,
        val splits: List<TransactionSplit>,
        val tags: List<TagEntity>,
        val links: List<TransactionTag>,
        val recurring: List<RecurringTemplate>?,
    )

    private suspend fun restoreRows(stagedDbFile: File, stage: File) {
        val rows = readRows(stagedDbFile)
        val attachmentRoot = File(context.filesDir, "attachments")
        val mediaRoot = File(stage, "media").canonicalFile
        val namespace = "restored-${UUID.randomUUID()}"
        val output = File(attachmentRoot, namespace)
        val restoredAttachments = try {
            rows.attachments.mapNotNull { attachment ->
                val source = File(mediaRoot, attachment.relativePath).canonicalFile
                require(source.toPath().startsWith(mediaRoot.toPath())) { "Lokasi lampiran tidak aman." }
                if (!source.isFile) return@mapNotNull null
                val fileName = UUID.randomUUID().toString() + if (attachment.mimeType == "application/pdf") ".pdf" else ".jpg"
                val target = File(output, fileName)
                source.copyTo(target)
                attachment.copy(
                    fileName = fileName,
                    relativePath = "$namespace/$fileName",
                    sizeBytes = target.length(),
                )
            }
        } catch (error: Exception) {
            output.deleteRecursively()
            throw error
        }

        // File baru sudah lengkap sebelum SQLite mengganti referensi.
        // Jika terjadi pembatalan atau crash, file tanpa referensi dapat dibersihkan kemudian.
        val previousPaths = database.withTransaction {
            val paths = attachmentDao.getAll().map { it.relativePath }
            transactionDao.deleteAll()
            subscriptionDao.deleteAll()
            categoryDao.deleteAll()

            val walletDao = database.walletAccountDao()
            if (rows.wallets.any { it.id == HISTORY_WALLET_ID }) walletDao.deleteAll()
            rows.wallets.forEach { wallet ->
                if (walletDao.getById(wallet.id) == null) walletDao.insert(wallet)
                else walletDao.update(wallet)
            }
            rows.loans?.let { loans ->
                database.loanDao().deleteAll()
                loans.forEach { database.loanDao().insert(it) }
            }
            rows.categories.forEach { categoryDao.insert(it) }
            rows.subscriptions.forEach { subscriptionDao.insert(it) }
            rows.transactions.forEach { transactionDao.insert(it) }
            restoredAttachments.forEach { attachmentDao.insert(it) }
            val details = database.transactionDetailsDao()
            details.deleteAllTags()
            details.saveTags(rows.tags)
            details.linkTags(rows.links)
            details.saveSplits(rows.splits)
            rows.recurring?.let { schedules ->
                details.deleteAllRecurring()
                schedules.forEach { details.saveRecurring(it) }
            }
            rows.rates.forEach { database.walletAccountDao().saveRate(it) }
            rows.rateHistory.forEach { database.walletAccountDao().saveRateHistory(it) }
            rows.budgets.forEach { database.planningDao().saveBudget(it) }
            rows.goals?.let { goals ->
                database.planningDao().deleteGoals()
                goals.forEach { database.planningDao().saveGoal(it) }
            }
            rows.settings.forEach { database.appSettingDao().upsert(it) }
            paths
        }

        val base = attachmentRoot.canonicalFile
        previousPaths.forEach { path ->
            val file = File(base, path).canonicalFile
            if (file.toPath().startsWith(base.toPath()) && file.isFile) file.delete()
        }
    }

    private fun readRows(stagedDbFile: File): BackupRows =
        SQLiteDatabase.openDatabase(stagedDbFile.absolutePath, null, SQLiteDatabase.OPEN_READONLY).use { db ->
            BackupRows(
                categories = db.rows("categories") {
                    CategoryEntity(string("id"), string("name"), string("type"), long("is_default") != 0L, string("created_at"))
                },
                subscriptions = db.rows("subscriptions") {
                    SubscriptionEntity(
                        id = string("id"), name = string("name"), amountRupiah = long("amount_rupiah"),
                        categoryId = string("category_id"), cycle = string("cycle"), nextDueDate = string("next_due_date"),
                        note = optional("note"), isActive = long("is_active") != 0L, paymentUrl = optional("payment_url"),
                        createdAt = string("created_at"), updatedAt = string("updated_at"),
                        currencyCode = optional("currency_code") ?: "IDR",
                    )
                },
                transactions = db.rows("transactions") {
                    TransactionEntity(
                        id = string("id"), type = string("type"), amountRupiah = long("amount_rupiah"), title = string("title"),
                        categoryId = string("category_id"), occurredAt = string("occurred_at"), note = optional("note"),
                        subscriptionId = optional("subscription_id"), subscriptionDueDate = optional("subscription_due_date"),
                        createdAt = string("created_at"), updatedAt = string("updated_at"), loanId = optional("loan_id"),
                        walletId = optional("wallet_id") ?: HISTORY_WALLET_ID,
                        targetWalletId = optional("target_wallet_id"), adminFee = optionalLong("admin_fee"),
                        isReconciliation = optionalLong("is_reconciliation") != 0L,
                        walletAmount = optional("wallet_amount")?.toLong(),
                        targetAmount = optional("target_amount")?.toLong(),
                        walletAdminFee = optional("wallet_admin_fee")?.toLong(),
                        exchangeRate = optional("exchange_rate"),
                    )
                },
                wallets = db.rows("wallet_accounts") {
                    WalletAccountEntity(
                        id = string("id"), name = string("name"), type = string("type"), accountNumber = string("account_number"),
                        ownerName = string("owner_name"), note = optional("note"), createdAt = string("created_at"),
                        updatedAt = string("updated_at"), cardNetwork = optional("card_network"),
                        cardExpiry = optional("card_expiry"), initialBalance = optionalLong("initial_balance"),
                        currencyCode = optional("currency_code") ?: "IDR",
                    )
                },
                loans = if (db.hasTable("loans")) db.rows("loans") {
                    LoanEntity(
                        id = string("id"), type = string("type"), name = string("name"), counterparty = string("counterparty"),
                        principalRupiah = long("principal_rupiah"),
                        interestRatePercent = getDouble(getColumnIndexOrThrow("interest_rate_percent")),
                        tenorMonths = long("tenor_months").toInt(), monthlyInstallmentRupiah = long("monthly_installment_rupiah"),
                        totalRupiah = long("total_rupiah"), interestPeriod = optional("interest_period") ?: "tahun",
                        startedAt = string("started_at"), paidInstallments = long("paid_installments").toInt(),
                        status = string("status"), note = optional("note"),
                        createdAt = string("created_at"), updatedAt = string("updated_at"),
                    )
                } else null,
                attachments = db.rows("attachments") {
                    AttachmentEntity(
                        id = string("id"), transactionId = string("transaction_id"), fileName = string("file_name"),
                        relativePath = string("relative_path"), mimeType = string("mime_type"), sizeBytes = long("size_bytes"),
                        createdAt = string("created_at"),
                    )
                },
                rates = if (db.hasTable("currency_rates")) db.rows("currency_rates") {
                    CurrencyRate(
                        string("currency"), string("rate"),
                        isManual = optionalLong("is_manual", default = 1L) != 0L,
                        rateDate = optional("rate_date") ?: "",
                        updatedAt = optional("updated_at") ?: "",
                    )
                } else emptyList(),
                rateHistory = if (db.hasTable("currency_rate_history")) db.rows("currency_rate_history") {
                    CurrencyRateHistory(string("currency"), string("rate_date"), string("rate"), string("source"), string("fetched_at"))
                } else emptyList(),
                budgets = if (db.hasTable("budgets")) db.rows("budgets") {
                    BudgetEntity(string("category_id"), string("period"), long("amount_limit"), long("is_rollover") != 0L)
                } else emptyList(),
                goals = if (db.hasTable("savings_goals")) db.rows("savings_goals") {
                    SavingsGoalEntity(string("id"), string("name"), long("target_amount"), long("current_amount"), optional("target_date"))
                } else null,
                splits = if (db.hasTable("transaction_splits")) db.rows("transaction_splits") {
                    TransactionSplit(string("transaction_id"), string("category_id"), long("amount"))
                } else emptyList(),
                tags = if (db.hasTable("tags")) db.rows("tags") {
                    TagEntity(string("id"), string("name"))
                } else emptyList(),
                links = if (db.hasTable("transaction_tags")) db.rows("transaction_tags") {
                    TransactionTag(string("transaction_id"), string("tag_id"))
                } else emptyList(),
                recurring = if (db.hasTable("recurring_templates")) db.rows("recurring_templates") {
                    RecurringTemplate(
                        string("id"), string("title"), string("type"), long("amount"), string("category_id"),
                        string("wallet_id"), string("frequency"), string("next_execution_date"), long("is_active") != 0L,
                    )
                } else null,
                settings = db.rows("app_settings") { AppSettingEntity(string("key"), string("value")) },
            )
        }

    private fun SQLiteDatabase.hasTable(name: String): Boolean =
        rawQuery("SELECT 1 FROM sqlite_master WHERE type = 'table' AND name = ?", arrayOf(name))
            .use { it.moveToFirst() }

    private fun <T> SQLiteDatabase.rows(table: String, read: Cursor.() -> T): List<T> =
        query(table, null, null, null, null, null, null).use { cursor ->
            buildList { while (cursor.moveToNext()) add(cursor.read()) }
        }

    private fun Cursor.string(name: String): String = getString(getColumnIndexOrThrow(name))
    private fun Cursor.long(name: String): Long = getLong(getColumnIndexOrThrow(name))
    private fun Cursor.optional(name: String): String? =
        getColumnIndex(name).takeIf { it >= 0 }?.let { getString(it) }
    private fun Cursor.optionalLong(name: String, default: Long = 0): Long =
        getColumnIndex(name).takeIf { it >= 0 }?.let { getLong(it) } ?: default
}
