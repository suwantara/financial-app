package id.pribadi.keuanganv2.data

import id.pribadi.keuanganv2.data.local.FinanceDatabase
import id.pribadi.keuanganv2.data.local.dao.MonthlyTotals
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
import kotlinx.coroutines.flow.first
import java.time.LocalDate

/** Status satu jenis: 'income' | 'expense'. */
object TransactionType {
    const val INCOME = "income"
    const val EXPENSE = "expense"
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
)

class FinanceRepository(
    private val database: FinanceDatabase,
    private val attachmentRepository: AttachmentRepository,
) {

    private val categoryDao = database.categoryDao()
    private val transactionDao = database.transactionDao()
    private val subscriptionDao = database.subscriptionDao()
    private val loanDao = database.loanDao()

    /** Dipakai alur Bayar di TransactionFormViewModel. */
    val subscriptionRepository = SubscriptionRepository(database)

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
        return combine(moneyFlow, subscriptionsFlow, budgetFlow, loansFlow) { (totals, transactions), subscriptions, budget, loans ->
            val dueSoon = subscriptions
                .filter { it.isActive && daysUntilDate(it.nextDueDate) <= 30 }
                .sortedBy { it.nextDueDate }
                .take(3)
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

        return combine(monthlyFlow, transactionDao.observeDailyExpenseTotals(yearFrom, yearTo)) { part, yearDaily ->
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
        amountRupiah: Long,
        title: String,
        categoryId: String,
        occurredAt: String,
        note: String?,
        loanId: String? = null,
    ) {
        val category = categoryDao.getById(categoryId)
            ?: throw IllegalArgumentException("Kategori tidak ditemukan.")
        if (category.type != type) {
            throw IllegalArgumentException(
                if (type == TransactionType.INCOME) {
                    "Pilih kategori pemasukan untuk transaksi ini."
                } else {
                    "Pilih kategori pengeluaran untuk transaksi ini."
                },
            )
        }
        val timestamp = nowIso()
        transactionDao.insert(
            TransactionEntity(
                id = transactionId,
                type = type,
                amountRupiah = amountRupiah,
                title = title.trim(),
                categoryId = categoryId,
                occurredAt = occurredAt,
                note = note?.trim()?.ifEmpty { null },
                subscriptionId = null,
                subscriptionDueDate = null,
                loanId = loanId,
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
        amountRupiah: Long,
        title: String,
        categoryId: String,
        occurredAt: String,
        note: String?,
    ) {
        val existing = transactionDao.getById(id)
            ?: throw IllegalArgumentException("Transaksi tidak ditemukan.")
        if (existing.subscriptionId != null && type != TransactionType.EXPENSE) {
            throw IllegalArgumentException("Transaksi pembayaran langganan harus berupa pengeluaran.")
        }
        val category = categoryDao.getById(categoryId)
            ?: throw IllegalArgumentException("Kategori tidak ditemukan.")
        if (category.type != type) {
            throw IllegalArgumentException(
                if (type == TransactionType.INCOME) {
                    "Pilih kategori pemasukan untuk transaksi ini."
                } else {
                    "Pilih kategori pengeluaran untuk transaksi ini."
                },
            )
        }
        transactionDao.update(
            existing.copy(
                type = type,
                amountRupiah = amountRupiah,
                title = title.trim(),
                categoryId = categoryId,
                occurredAt = occurredAt,
                note = note?.trim()?.ifEmpty { null },
                updatedAt = nowIso(),
            ),
        )
    }

    suspend fun deleteTransaction(id: String) {
        // Foto dihapus dulu (butuh barisnya untuk lokasi file); baris
        // transaksi lalu meng-cascade baris attachment.
        attachmentRepository.deleteForTransaction(id)
        transactionDao.delete(id)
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

    // ===== Export CSV =====

    suspend fun exportCsv(): String {
        val categories = categoryDao.getAll().associateBy({ it.id }, { it.name })
        val lines = mutableListOf("Tanggal;Jenis;Kategori;Judul;Nominal;Catatan")
        transactionDao.getAll().forEach { transaction ->
            val type = if (transaction.type == TransactionType.INCOME) "pemasukan" else "pengeluaran"
            val category = categories[transaction.categoryId] ?: "Kategori"
            val note = transaction.note?.replace(";", ",") ?: ""
            lines.add(
                "${transaction.occurredAt};$type;${transaction.title.replace(";", ",")};$category;${transaction.amountRupiah};$note",
            )
        }
        return lines.joinToString("\n")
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
