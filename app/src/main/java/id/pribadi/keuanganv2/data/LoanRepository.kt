package id.pribadi.keuanganv2.data

import id.pribadi.keuanganv2.data.local.FinanceDatabase
import id.pribadi.keuanganv2.data.local.entity.LoanEntity
import id.pribadi.keuanganv2.data.local.entity.TransactionEntity
import id.pribadi.keuanganv2.util.createId
import id.pribadi.keuanganv2.util.nowIso
import id.pribadi.keuanganv2.util.todayIsoDate
import kotlinx.coroutines.flow.Flow

/** 'hutang' (saya berutang) | 'piutang' (saya berpiutang) */
object LoanType {
    const val HUTANG = "hutang"
    const val PIUTANG = "piutang"
}

/** 'tahun' | 'bulan' — dasar hitung bunga. */
object InterestPeriod {
    const val YEAR = "tahun"
    const val MONTH = "bulan"
}

/** 'active' | 'settled' */
object LoanStatus {
    const val ACTIVE = "active"
    const val SETTLED = "settled"
}

/**
 * Hasil hitung bunga flat: dipakai form untuk saran cicilan dan
 * repository saat menyimpan total kewajiban.
 */
data class LoanCalculation(
    val totalInterestRupiah: Long,
    val totalRupiah: Long,
    val suggestedMonthlyInstallmentRupiah: Long,
)

/**
 * Bunga flat: pokok x persen x jumlah periode. Periode tahun mengalikan
 * tenor/12; periode bulan mengalikan tenor penuh (pinjaman online).
 */
fun calculateLoan(
    principalRupiah: Long,
    interestRatePercent: Double,
    tenorMonths: Int,
    interestPeriod: String = InterestPeriod.YEAR,
): LoanCalculation {
    if (principalRupiah <= 0 || tenorMonths <= 0) {
        return LoanCalculation(0, 0, 0)
    }
    val periods = if (interestPeriod == InterestPeriod.MONTH) {
        tenorMonths.toDouble()
    } else {
        tenorMonths / 12.0
    }
    val totalInterest = Math.round(
        principalRupiah * (interestRatePercent / 100.0) * periods,
    )
    val total = principalRupiah + totalInterest
    val installment = Math.ceil(total.toDouble() / tenorMonths).toLong()
    return LoanCalculation(totalInterest, total, installment)
}

/** Input pinjaman dari form. */
data class LoanInput(
    val type: String,
    val name: String,
    val counterparty: String,
    val principalRupiah: Long,
    val interestRatePercent: Double,
    val interestPeriod: String,
    val tenorMonths: Int,
    val monthlyInstallmentRupiah: Long,
    val startedAt: String,
    val note: String?,
)

class LoanRepository(private val database: FinanceDatabase) {

    private val loanDao = database.loanDao()
    private val transactionDao = database.transactionDao()

    fun observeLoans(): Flow<List<LoanEntity>> = loanDao.observeAll()

    suspend fun getLoan(id: String): LoanEntity? = loanDao.getById(id)

    /** Validasi paritas dengan form; mengembalikan pesan error (null = sukses). */
    suspend fun saveLoan(id: String?, input: LoanInput): String? {
        if (input.type != LoanType.HUTANG && input.type != LoanType.PIUTANG) {
            return "Jenis pinjaman tidak dikenal."
        }
        if (input.name.isBlank()) return "Nama pinjaman wajib diisi."
        if (input.counterparty.isBlank()) return "Pihak pinjaman wajib diisi."
        if (input.principalRupiah <= 0) return "Pokok pinjaman harus lebih dari Rp 0."
        if (input.interestRatePercent < 0 || input.interestRatePercent > 100) {
            return "Bunga harus di antara 0 dan 100 persen."
        }
        if (input.interestPeriod != InterestPeriod.YEAR && input.interestPeriod != InterestPeriod.MONTH) {
            return "Periode bunga tidak dikenal."
        }
        if (input.tenorMonths < 1 || input.tenorMonths > 360) {
            return "Tenor harus 1 sampai 360 bulan."
        }
        if (input.monthlyInstallmentRupiah <= 0) {
            return "Cicilan per bulan harus lebih dari Rp 0."
        }
        val existing = id?.let { loanDao.getById(it) }
        if (existing != null && existing.paidInstallments > input.tenorMonths) {
            return "Tenor tidak boleh kurang dari jumlah cicilan yang sudah dibayar."
        }
        val calculation = calculateLoan(
            input.principalRupiah,
            input.interestRatePercent,
            input.tenorMonths,
            input.interestPeriod,
        )

        val timestamp = nowIso()
        if (existing != null) {
            loanDao.update(
                existing.copy(
                    type = input.type,
                    name = input.name.trim(),
                    counterparty = input.counterparty.trim(),
                    principalRupiah = input.principalRupiah,
                    interestRatePercent = input.interestRatePercent,
                    interestPeriod = input.interestPeriod,
                    tenorMonths = input.tenorMonths,
                    monthlyInstallmentRupiah = input.monthlyInstallmentRupiah,
                    totalRupiah = calculation.totalRupiah,
                    startedAt = input.startedAt,
                    status = if (existing.paidInstallments >= input.tenorMonths) {
                        LoanStatus.SETTLED
                    } else {
                        LoanStatus.ACTIVE
                    },
                    note = input.note?.trim()?.ifEmpty { null },
                    updatedAt = timestamp,
                ),
            )
        } else {
            loanDao.insert(
                LoanEntity(
                    id = createId("loan"),
                    type = input.type,
                    name = input.name.trim(),
                    counterparty = input.counterparty.trim(),
                    principalRupiah = input.principalRupiah,
                    interestRatePercent = input.interestRatePercent,
                    interestPeriod = input.interestPeriod,
                    tenorMonths = input.tenorMonths,
                    monthlyInstallmentRupiah = input.monthlyInstallmentRupiah,
                    totalRupiah = calculation.totalRupiah,
                    startedAt = input.startedAt,
                    paidInstallments = 0,
                    status = LoanStatus.ACTIVE,
                    note = input.note?.trim()?.ifEmpty { null },
                    createdAt = timestamp,
                    updatedAt = timestamp,
                ),
            )
        }
        return null
    }

    /**
     * Rekam satu cicilan: membuat transaksi (pengeluaran untuk hutang,
     * pemasukan untuk piutang) dan menambah penghitung cicilan. Lunas
     * otomatis saat penghitung mencapai tenor.
     */
    suspend fun payInstallment(loanId: String): String? {
        val loan = loanDao.getById(loanId) ?: return "Pinjaman tidak ditemukan."
        if (loan.status == LoanStatus.SETTLED) return "Pinjaman sudah lunas."
        if (loan.paidInstallments >= loan.tenorMonths) return "Semua cicilan sudah direkam."

        val isHutang = loan.type == LoanType.HUTANG
        try {
            transactionDao.insert(
                TransactionEntity(
                    id = createId("trx"),
                    type = if (isHutang) TransactionType.EXPENSE else TransactionType.INCOME,
                    amountRupiah = loan.monthlyInstallmentRupiah,
                    title = "Cicilan ${loan.name}",
                    categoryId = if (isHutang) "expense-other" else "income-other",
                    occurredAt = todayIsoDate(),
                    note = "Cicilan ke-${loan.paidInstallments + 1} dari ${loan.tenorMonths} bulan",
                    subscriptionId = null,
                    subscriptionDueDate = null,
                    createdAt = nowIso(),
                    updatedAt = nowIso(),
                ),
            )
        } catch (_: Exception) {
            return "Kategori bawaan cicilan tidak ditemukan. Pulihkan kategori Lainnya terlebih dahulu."
        }

        val paid = loan.paidInstallments + 1
        loanDao.update(
            loan.copy(
                paidInstallments = paid,
                status = if (paid >= loan.tenorMonths) LoanStatus.SETTLED else LoanStatus.ACTIVE,
                updatedAt = nowIso(),
            ),
        )
        return null
    }

    /** Tandai lunas manual (misalnya piutang dibayar sekaligus) atau buka lagi. */
    suspend fun setSettled(loanId: String, settled: Boolean): String? {
        val loan = loanDao.getById(loanId) ?: return "Pinjaman tidak ditemukan."
        if (settled && loan.paidInstallments < loan.tenorMonths) {
            return "Masih ada cicilan yang belum direkam. Rekam dulu atau hapus pinjamannya."
        }
        if (!settled && loan.paidInstallments >= loan.tenorMonths) {
            return "Pinjaman sudah lunas penuh."
        }
        loanDao.update(
            loan.copy(
                status = if (settled) LoanStatus.SETTLED else LoanStatus.ACTIVE,
                updatedAt = nowIso(),
            ),
        )
        return null
    }

    suspend fun deleteLoan(id: String) {
        loanDao.delete(id)
    }
}
