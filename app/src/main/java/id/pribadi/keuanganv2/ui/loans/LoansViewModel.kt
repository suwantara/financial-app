package id.pribadi.keuanganv2.ui.loans

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import id.pribadi.keuanganv2.KeuanganApplication
import id.pribadi.keuanganv2.data.LoanRepository
import id.pribadi.keuanganv2.data.LoanStatus
import id.pribadi.keuanganv2.data.LoanType
import id.pribadi.keuanganv2.data.local.entity.LoanEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class LoansUiState(
    val isLoading: Boolean = true,
    val loans: List<LoanEntity> = emptyList(),
    val filter: String = "all",
    /** Dana pokok yang sudah dipakai per pinjaman (pengeluaran bertag). */
    val spendingByLoan: Map<String, Long> = emptyMap(),
    val error: String? = null,
    val message: String? = null,
)

/** Sisa kewajiban satu pinjaman, tidak boleh negatif. */
fun LoanEntity.outstandingRupiah(): Long =
    ((totalRupiah - paidInstallments.toLong() * monthlyInstallmentRupiah)
        .coerceAtLeast(0L))

class LoansViewModel(private val repository: LoanRepository) : ViewModel() {

    private val _filter = MutableStateFlow("all")
    private val _refreshTick = MutableStateFlow(0L)
    private val _message = MutableStateFlow<String?>(null)

    val uiState: StateFlow<LoansUiState> = combine(
        repository.observeLoans(),
        _filter,
        _refreshTick,
        _message,
        repository.observeSpendingByLoan(),
    ) { loans, filter, _, message, spending ->
        LoansUiState(
            isLoading = false,
            loans = when (filter) {
                LoanType.HUTANG -> loans.filter { it.type == LoanType.HUTANG }
                LoanType.PIUTANG -> loans.filter { it.type == LoanType.PIUTANG }
                else -> loans
            },
            filter = filter,
            spendingByLoan = spending,
            error = null,
            message = message,
        )
    }.catch { emit(LoansUiState(isLoading = false, error = "Data pinjaman belum dapat dimuat.")) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = LoansUiState(),
        )

    fun setFilter(filter: String) {
        _filter.value = filter
    }

    fun payInstallment(loanId: String) {
        viewModelScope.launch {
            _message.value = repository.payInstallment(loanId) ?: "Cicilan direkam."
        }
    }

    fun setSettled(loanId: String, settled: Boolean) {
        viewModelScope.launch {
            _message.value = repository.setSettled(loanId, settled)
                ?: if (settled) "Ditandai lunas." else "Dibuka kembali."
        }
    }

    fun delete(loanId: String) {
        viewModelScope.launch {
            repository.deleteLoan(loanId)
            _message.value = "Pinjaman dihapus."
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY]
                    as KeuanganApplication
                LoansViewModel(app.loanRepository)
            }
        }
    }
}
