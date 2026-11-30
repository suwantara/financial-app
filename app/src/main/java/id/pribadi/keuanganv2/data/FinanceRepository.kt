package id.pribadi.keuanganv2.data

import id.pribadi.keuanganv2.data.local.FinanceDatabase
import id.pribadi.keuanganv2.data.local.dao.MonthlyTotals
import id.pribadi.keuanganv2.data.local.dao.TransactionWithCategory
import id.pribadi.keuanganv2.data.local.entity.CategoryEntity
import id.pribadi.keuanganv2.data.local.entity.TransactionEntity
import id.pribadi.keuanganv2.util.createId
import id.pribadi.keuanganv2.util.nowIso
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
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
    val recent: List<TransactionWithCategory> = emptyList(),
)

class FinanceRepository(private val database: FinanceDatabase) {

    private val categoryDao = database.categoryDao()
    private val transactionDao = database.transactionDao()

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
        return combine(
            transactionDao.observeMonthlyTotals(from, to),
            transactionDao.observeMonthTransactions(from, to),
        ) { totals, transactions ->
            HomeUiState(
                isLoading = false,
                year = year,
                month = month,
                incomeRupiah = totals.income_rupiah,
                expenseRupiah = totals.expense_rupiah,
                netRupiah = totals.income_rupiah - totals.expense_rupiah,
                recent = transactions,
            )
        }
    }

    /**
     * Validasi tingkat repository, paritas dengan React Native: nominal > 0
     * sudah divalidasi form; kategori wajib cocok dengan jenis transaksi.
     * Mengembalikan pesan error, atau null kalau sukses.
     */
    suspend fun insertTransaction(
        type: String,
        amountRupiah: Long,
        title: String,
        categoryId: String,
        occurredAt: String,
        note: String?,
    ): String? {
        val category = categoryDao.getById(categoryId)
            ?: return "Kategori tidak ditemukan."
        if (category.type != type) {
            return if (type == TransactionType.INCOME) {
                "Pilih kategori pemasukan untuk transaksi ini."
            } else {
                "Pilih kategori pengeluaran untuk transaksi ini."
            }
        }
        val timestamp = nowIso()
        transactionDao.insert(
            TransactionEntity(
                id = createId("transaction"),
                type = type,
                amountRupiah = amountRupiah,
                title = title.trim(),
                categoryId = categoryId,
                occurredAt = occurredAt,
                note = note?.trim()?.ifEmpty { null },
                subscriptionId = null,
                subscriptionDueDate = null,
                createdAt = timestamp,
                updatedAt = timestamp,
            ),
        )
        return null
    }

    suspend fun getTransaction(id: String): TransactionEntity? = transactionDao.getById(id)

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
    ): String? {
        val existing = transactionDao.getById(id)
            ?: return "Transaksi tidak ditemukan."
        if (existing.subscriptionId != null && type != TransactionType.EXPENSE) {
            return "Transaksi pembayaran langganan harus berupa pengeluaran."
        }
        val category = categoryDao.getById(categoryId)
            ?: return "Kategori tidak ditemukan."
        if (category.type != type) {
            return if (type == TransactionType.INCOME) {
                "Pilih kategori pemasukan untuk transaksi ini."
            } else {
                "Pilih kategori pengeluaran untuk transaksi ini."
            }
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
        return null
    }

    suspend fun deleteTransaction(id: String) {
        transactionDao.delete(id)
    }

    companion object {
        /** (awal bulan terinklusif, akhir bulan eksklusif) dalam ISO date. */
        fun monthRange(year: Int, month: Int): Pair<String, String> {
            val from = LocalDate.of(year, month, 1)
            return from.toString() to from.plusMonths(1).toString()
        }
    }
}
