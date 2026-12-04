package id.pribadi.keuanganv2.data

import androidx.room.withTransaction
import id.pribadi.keuanganv2.data.local.FinanceDatabase
import id.pribadi.keuanganv2.data.local.dao.MonthlyTotals
import id.pribadi.keuanganv2.data.local.dao.NamedExpense
import id.pribadi.keuanganv2.data.local.dao.WalletBalance
import id.pribadi.keuanganv2.data.local.entity.HISTORY_WALLET_ID
import id.pribadi.keuanganv2.data.local.dao.TransactionWithCategory
import id.pribadi.keuanganv2.data.local.entity.CategoryEntity
import id.pribadi.keuanganv2.data.local.entity.SubscriptionEntity
import id.pribadi.keuanganv2.data.local.entity.TransactionEntity
import id.pribadi.keuanganv2.util.createId
import id.pribadi.keuanganv2.util.daysUntilDate
import id.pribadi.keuanganv2.util.nowIso
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.YearMonth

/** Status satu jenis: 'income' | 'expense'. */
object TransactionType {
    const val INCOME = "income"
    const val EXPENSE = "expense"
    const val TRANSFER = "transfer"
}

data class HomeUiState(
    val isLoading: Boolean = true,
    val error: String? = null,
    val year: Int = 0,
    val month: Int = 0,
    val incomeRupiah: Long = 0,
    val expenseRupiah: Long = 0,
    val netRupiah: Long = 0,
    val budgetRupiah: Long? = null,
    val wallets: List<WalletBalance> = emptyList(),
    val previousBalance: Long = 0,
    val totalBalance: Long = 0,
    /** Hutang & piutang aktif, TIDAK dihitung ke dalam saldo tunai. */
    val hutangSisaRupiah: Long = 0,
    val piutangSisaRupiah: Long = 0,
    val recent: List<TransactionWithCategory> = emptyList(),
    /** Langganan aktif dengan tagihan ≤ 30 hari, terurut paling dekat. */
    val dueSoon: List<SubscriptionEntity> = emptyList(),
)

/** Satu baris breakdown pengeluaran per kategori. */
data class CategoryShare(
    val categoryId: String,
    val categoryName: String,
    val totalRupiah: Long,
)

data class MonthlyWalletBalance(val month: YearMonth, val rupiah: Long)

data class AnalyticsUiState(
    val isLoading: Boolean = true,
    val error: String? = null,
    val year: Int = 0,
    val month: Int = 0,
    val incomeRupiah: Long = 0,
    val expenseRupiah: Long = 0,
    val netRupiah: Long = 0,
    /** Total bulan lalu; null saat belum ter-emit, 0 berarti memang kosong. */
    val previousIncomeRupiah: Long? = null,
    val previousExpenseRupiah: Long? = null,
    /** Pengeluaran per hari; index 0 = tanggal 1. */
    val dailyExpenses: List<Long> = emptyList(),
    /** Pengeluaran per hari selama setahun (heatmap); hanya hari bernilai. */
    val yearlyExpenses: Map<LocalDate, Long> = emptyMap(),
    val categoryShares: List<CategoryShare> = emptyList(),
    val tags: List<NamedExpense> = emptyList(),
    val merchants: List<NamedExpense> = emptyList(),
    val walletTrend: List<MonthlyWalletBalance> = emptyList(),
)

class FinanceRepository(
    private val database: FinanceDatabase,
    private val attachmentRepository: AttachmentRepository,
    val subscriptionRepository: SubscriptionRepository,
) {

    private val categoryDao = database.categoryDao()
    private val transactionDao = database.transactionDao()
    private val subscriptionDao = database.subscriptionDao()
    private val loanDao = database.loanDao()

    /** Category pertama yang cocok tipe, dipakai default form saat belum memilih. */
    fun observeCategories(type: String): Flow<List<CategoryEntity>> =
        categoryDao.observeByType(type)

    fun observeMonthlyTotals(year: Int, month: Int): Flow<MonthlyTotals> {
        val (from, to) = monthRange(year, month)
        return transactionDao.observeMonthlyTotals(from, to)
    }

    fun observeMonthTransactions(year: Int, month: Int): Flow<List<TransactionWithCategory>> {
        val (from, to) = monthRange(year, month)
        return transactionDao.observeMonthTransactions(from, to)
    }

    /** Gabungan ringkasan + daftar bulan berjalan untuk layar Beranda. */
    fun observeHome(year: Int, month: Int): Flow<HomeUiState> {
        val (from, to) = monthRange(year, month)
        val moneyFlow = combine(
            transactionDao.observeMonthlyTotals(from, to),
            transactionDao.observeMonthTransactions(from, to),
        ) { totals, transactions -> totals to transactions }
        val subscriptionsFlow = subscriptionDao.observeAll()
        val budgetFlow = database.appSettingDao().observeMonthlyBudget()
            .map { text -> text?.toLongOrNull() }
        val loansFlow = loanDao.observeAll()
        val walletsFlow = combine(
            database.walletAccountDao().observeBalances(to),
            database.walletAccountDao().observeBalances(from),
        ) { current, previous -> current to previous }
        return combine(moneyFlow, subscriptionsFlow, budgetFlow, loansFlow, walletsFlow) {
                (totals, transactions), subscriptions, budget, loans, (wallets, previous) ->
            val dueSoon = subscriptions
                .filter { it.isActive && daysUntilDate(it.nextDueDate) <= 30 }
                .sortedBy { it.nextDueDate }
                .take(2)
            val active = loans.filter { it.status == "active" }
            val hutangSisa = active
                .filter { it.type == "hutang" }
                .sumOf { loan ->
                    (loan.totalRupiah - loan.paidInstallments.toLong() * loan.monthlyInstallmentRupiah)
                        .coerceAtLeast(0L)
                }
            val piutangSisa = active
                .filter { it.type == "piutang" }
                .sumOf { loan ->
                    (loan.totalRupiah - loan.paidInstallments.toLong() * loan.monthlyInstallmentRupiah)
                        .coerceAtLeast(0L)
                }
            HomeUiState(
                isLoading = false,
                year = year,
                month = month,
                incomeRupiah = totals.income_rupiah,
                expenseRupiah = totals.expense_rupiah,
                netRupiah = totals.income_rupiah - totals.expense_rupiah,
                budgetRupiah = budget,
                wallets = wallets,
                previousBalance = previous.sumOf { it.asRupiah() },
                totalBalance = wallets.sumOf { it.asRupiah() },
                hutangSisaRupiah = hutangSisa,
                piutangSisaRupiah = piutangSisa,
                recent = transactions,
                dueSoon = dueSoon,
            )
        }
    }

    /** Analitik bulan berjalan: ringkasan, tren bulan lalu, grafik harian, heatmap setahun, breakdown. */
    fun observeAnalytics(year: Int, month: Int): Flow<AnalyticsUiState> {
        val (from, to) = monthRange(year, month)
        val previousMonthDate = LocalDate.of(year, month, 1).minusMonths(1)
        val (prevFrom, prevTo) = monthRange(previousMonthDate.year, previousMonthDate.monthValue)
        val daysInMonth = LocalDate.of(year, month, 1).lengthOfMonth()
        val (yearFrom, yearTo) = yearRange(year)

        // combine bawaan hanya sampai 5 flow bertipe: bagian bulanan digabung
        // dulu, lalu digabung lagi dengan arus harian setahun untuk heatmap.
        val monthlyFlow = combine(
            transactionDao.observeMonthlyTotals(from, to),
            transactionDao.observeMonthlyTotals(prevFrom, prevTo),
            transactionDao.observeDailyExpenseTotals(from, to),
            transactionDao.observeCategoryExpenseTotals(from, to),
            categoryDao.observeAll(),
        ) { current, previous, daily, categoryTotals, categories ->
            val namesById = categories.associateBy({ it.id }, { it.name })
            val shares = categoryTotals
                .filter { it.total_rupiah > 0 }
                .sortedByDescending { it.total_rupiah }
                .map { total ->
                    CategoryShare(
                        categoryId = total.category_id,
                        categoryName = namesById[total.category_id] ?: "Kategori",
                        totalRupiah = total.total_rupiah,
                    )
                }
            val expenses = MutableList(daysInMonth) { 0L }
            daily.forEach { day ->
                val dayNumber = day.occurred_at.takeLast(2).toIntOrNull() ?: 0
                if (dayNumber in 1..daysInMonth) expenses[dayNumber - 1] = day.total_rupiah
            }
            MonthlyAnalyticsPart(
                incomeRupiah = current.income_rupiah,
                expenseRupiah = current.expense_rupiah,
                previousIncomeRupiah = previous.income_rupiah,
                previousExpenseRupiah = previous.expense_rupiah,
                dailyExpenses = expenses,
                categoryShares = shares,
            )
        }

        val monthEnd = YearMonth.of(year, month)
        val periods = (5L downTo 0L).map { monthEnd.minusMonths(it) }
        val walletTrend = combine(periods.map { period ->
            database.walletAccountDao().observeBalances(period.plusMonths(1).atDay(1).toString())
                .map { balances -> MonthlyWalletBalance(period, balances.sumOf { it.asRupiah() }) }
        }) { it.toList() }
        return combine(
            monthlyFlow,
            transactionDao.observeDailyExpenseTotals(yearFrom, yearTo),
            database.transactionDetailsDao().expensesByTag(from, to),
            database.transactionDetailsDao().expensesByMerchant(from, to),
            walletTrend,
        ) { part, yearDaily, tags, merchants, trend ->
            val yearly = yearDaily.mapNotNull { row ->
                runCatching { LocalDate.parse(row.occurred_at) }.getOrNull()?.to(row.total_rupiah)
            }.toMap()
            AnalyticsUiState(
                isLoading = false,
                year = year,
                month = month,
                incomeRupiah = part.incomeRupiah,
                expenseRupiah = part.expenseRupiah,
                netRupiah = part.incomeRupiah - part.expenseRupiah,
                previousIncomeRupiah = part.previousIncomeRupiah,
                previousExpenseRupiah = part.previousExpenseRupiah,
                dailyExpenses = part.dailyExpenses,
                yearlyExpenses = yearly,
                categoryShares = part.categoryShares,
                tags = tags,
                merchants = merchants,
                walletTrend = trend,
            )
        }
    }

    /**
     * Validasi tingkat repository, paritas dengan React Native: nominal > 0
     * sudah divalidasi form; kategori wajib cocok dengan jenis transaksi.
     * Mengembalikan pesan error, atau null kalau sukses.
     */
    suspend fun insertTransaction(
        transactionId: String,
        type: String,
        amount: Long,
        title: String,
        categoryId: String,
        occurredAt: String,
        note: String?,
        loanId: String? = null,
        walletId: String = HISTORY_WALLET_ID,
        targetWalletId: String? = null,
        adminFee: Long = 0,
        receivedAmount: Long? = null,
    ) {
        val category = categoryDao.getById(categoryId)
            ?: throw IllegalArgumentException("Kategori tidak ditemukan.")
        if (category.type != (if (type == TransactionType.TRANSFER) TransactionType.EXPENSE else type)) {
            throw IllegalArgumentException(
                if (type == TransactionType.INCOME) {
                    "Pilih kategori pemasukan untuk transaksi ini."
                } else {
                    "Pilih kategori pengeluaran untuk transaksi ini."
                },
            )
        }
        validateTransaction(type, amount, walletId, targetWalletId, adminFee)
        val ledger = database.walletAccountDao().ledgerAmounts(
            walletId, amount, adminFee, targetWalletId, receivedAmount,
        )
        val timestamp = nowIso()
        transactionDao.insert(
            TransactionEntity(
                id = transactionId,
                type = type,
                amountRupiah = ledger.amountRupiah,
                walletAmount = amount,
                targetAmount = ledger.targetAmount,
                walletAdminFee = adminFee,
                exchangeRate = ledger.exchangeRate,
                title = title.trim(),
                categoryId = categoryId,
                occurredAt = occurredAt,
                note = note?.trim()?.ifEmpty { null },
                subscriptionId = null,
                subscriptionDueDate = null,
                loanId = loanId,
                walletId = walletId,
                targetWalletId = targetWalletId,
                adminFee = ledger.feeRupiah,
                createdAt = timestamp,
                updatedAt = timestamp,
            ),
        )
    }

    suspend fun getTransaction(id: String): TransactionEntity? = transactionDao.getById(id)

    suspend fun getAllTransactions(): List<TransactionEntity> = transactionDao.getAll()

    /**
     * Validasi update, paritas dengan updateTransaction di React Native:
     * pembayaran langganan tetap harus pengeluaran, kategori wajib cocok.
     * Mengembalikan pesan error, atau null kalau sukses.
     */
    suspend fun updateTransaction(
        id: String,
        type: String,
        amount: Long,
        title: String,
        categoryId: String,
        occurredAt: String,
        note: String?,
        walletId: String? = null,
        targetWalletId: String? = null,
        adminFee: Long = 0,
        receivedAmount: Long? = null,
    ) {
        val existing = transactionDao.getById(id)
            ?: throw IllegalArgumentException("Transaksi tidak ditemukan.")
        if (existing.subscriptionId != null && type != TransactionType.EXPENSE) {
            throw IllegalArgumentException("Transaksi pembayaran langganan harus berupa pengeluaran.")
        }
        val category = categoryDao.getById(categoryId)
            ?: throw IllegalArgumentException("Kategori tidak ditemukan.")
        if (category.type != (if (type == TransactionType.TRANSFER) TransactionType.EXPENSE else type)) {
            throw IllegalArgumentException(
                if (type == TransactionType.INCOME) {
                    "Pilih kategori pemasukan untuk transaksi ini."
                } else {
                    "Pilih kategori pengeluaran untuk transaksi ini."
                },
            )
        }
        val sourceId = walletId ?: existing.walletId ?: HISTORY_WALLET_ID
        validateTransaction(type, amount, sourceId, targetWalletId, adminFee)
        val ledger = database.walletAccountDao().ledgerAmounts(
            sourceId, amount, adminFee, targetWalletId, receivedAmount,
            historicalRate = existing.exchangeRate.takeIf { existing.walletId == sourceId },
        )
        transactionDao.update(
            existing.copy(
                type = type,
                amountRupiah = ledger.amountRupiah,
                walletAmount = amount,
                targetAmount = ledger.targetAmount,
                walletAdminFee = adminFee,
                exchangeRate = ledger.exchangeRate,
                title = title.trim(),
                categoryId = categoryId,
                occurredAt = occurredAt,
                note = note?.trim()?.ifEmpty { null },
                walletId = sourceId,
                targetWalletId = targetWalletId,
                adminFee = ledger.feeRupiah,
                updatedAt = nowIso(),
            ),
        )
    }

    private fun validateTransaction(type: String, amount: Long, source: String, target: String?, fee: Long) {
        require(amount > 0) { "Nominal harus lebih besar dari nol." }
        if (type == TransactionType.TRANSFER) {
            require(target != null && target != source) { "Pilih dompet tujuan yang berbeda." }
            require(fee >= 0 && fee <= Long.MAX_VALUE - amount) { "Biaya admin terlalu besar atau tidak valid." }
        } else {
            require(target == null && fee == 0L)
        }
    }

    suspend fun deleteTransaction(id: String) {
        val attachments = database.withTransaction {
            val items = attachmentRepository.listForTransaction(id)
            transactionDao.delete(id) // CASCADE menghapus baris lampiran.
            items
        }
        attachmentRepository.discardFiles(attachments)
    }

    // ===== Kategori =====

    suspend fun createCategory(name: String, type: String): String? {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return "Nama kategori wajib diisi."
        if (categoryDao.getByNameAndType(trimmed, type) != null) {
            return "Kategori dengan nama itu sudah ada."
        }
        categoryDao.insert(
            CategoryEntity(
                id = createId("category"),
                name = trimmed,
                type = type,
                isDefault = false,
                createdAt = nowIso(),
            ),
        )
        return null
    }

    suspend fun renameCategory(id: String, name: String): String? {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return "Nama kategori wajib diisi."
        val category = categoryDao.getById(id) ?: return "Kategori tidak ditemukan."
        categoryDao.update(category.copy(name = trimmed))
        return null
    }

    /** Kategori yang dipakai transaksi/langganan dilindungi FK RESTRICT. */
    suspend fun deleteCategory(id: String): String? {
        return try {
            categoryDao.deleteById(id)
            null
        } catch (_: android.database.sqlite.SQLiteConstraintException) {
            "Kategori masih dipakai transaksi atau langganan."
        }
    }

    // ===== Anggaran =====

    suspend fun getMonthlyBudget(): Long? =
        database.appSettingDao().getValue(BUDGET_KEY)?.toLongOrNull()

    suspend fun setMonthlyBudget(amountRupiah: Long?) {
        if (amountRupiah == null) {
            database.appSettingDao().delete(BUDGET_KEY)
        } else {
            database.appSettingDao().upsert(
                id.pribadi.keuanganv2.data.local.entity.AppSettingEntity(BUDGET_KEY, amountRupiah.toString()),
            )
        }
    }

    suspend fun reportRows(): List<List<String>> = database.withTransaction {
        val categories = categoryDao.getAll().associate { it.id to it.name }
        val wallets = database.walletAccountDao().getAll().associate { it.id to it.name }
        val transactions = transactionDao.getAll()
        val tags = database.transactionDetailsDao().allTaggedTransactions().groupBy({ it.transaction_id }, { it.name })
        buildList {
            add(listOf("Tanggal", "Jenis", "Kategori", "Judul", "Nominal IDR", "Catatan", "Dompet", "Dompet tujuan", "Biaya admin", "Tag"))
            transactions.forEach { transaction ->
                val type = if (transaction.isReconciliation) "Penyesuaian saldo" else when (transaction.type) {
                    TransactionType.INCOME -> "Pemasukan"
                    TransactionType.TRANSFER -> "Transfer"
                    else -> "Pengeluaran"
                }
                add(listOf(
                    transaction.occurredAt, type, categories[transaction.categoryId].orEmpty(),
                    transaction.title, transaction.amountRupiah.toString(), transaction.note.orEmpty(),
                    wallets[transaction.walletId].orEmpty(), wallets[transaction.targetWalletId].orEmpty(),
                    transaction.adminFee.toString(), tags[transaction.id].orEmpty().joinToString(", "),
                ))
            }
        }
    }

    companion object {
        private const val BUDGET_KEY = "monthly_budget_rupiah"

        /** (1 Januari tahun ini, 1 Januari tahun berikut) dalam ISO date. */
        fun yearRange(year: Int): Pair<String, String> =
            LocalDate.of(year, 1, 1).toString() to LocalDate.of(year + 1, 1, 1).toString()

        /** (awal bulan terinklusif, akhir bulan eksklusif) dalam ISO date. */
        fun monthRange(year: Int, month: Int): Pair<String, String> {
            val from = LocalDate.of(year, month, 1)
            return from.toString() to from.plusMonths(1).toString()
        }
    }
}

/** Pembawa hasil gabungan flow bulanan sebelum dipasangkan dengan data setahun. */
private data class MonthlyAnalyticsPart(
    val incomeRupiah: Long,
    val expenseRupiah: Long,
    val previousIncomeRupiah: Long,
    val previousExpenseRupiah: Long,
    val dailyExpenses: List<Long>,
    val categoryShares: List<CategoryShare>,
)
