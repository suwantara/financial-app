package id.pribadi.keuanganv2.ui.loans

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import id.pribadi.keuanganv2.KeuanganApplication
import id.pribadi.keuanganv2.data.InterestPeriod
import id.pribadi.keuanganv2.data.LoanCalculation
import id.pribadi.keuanganv2.data.LoanRepository
import id.pribadi.keuanganv2.data.LoanType
import id.pribadi.keuanganv2.data.calculateLoan
import id.pribadi.keuanganv2.util.formatAmountInput
import id.pribadi.keuanganv2.util.formatDateInput
import id.pribadi.keuanganv2.util.formatDateTyping
import id.pribadi.keuanganv2.util.parseDateInput
import id.pribadi.keuanganv2.util.parseRupiahInput
import id.pribadi.keuanganv2.util.todayIsoDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class LoanFormUiState(
    val isEditing: Boolean = false,
    val type: String = LoanType.HUTANG,
    val name: String = "",
    val counterparty: String = "",
    /** Ter-mask saat mengetik: "12000000" tampil "12.000.000". */
    val principal: String = "",
    val interestRate: String = "",
    val interestPeriod: String = InterestPeriod.YEAR,
    val tenor: String = "",
    val installment: String = "",
    /** Catat pencairan dana sebagai arus kas (hutang = masuk, piutang = keluar). */
    val recordDisbursement: Boolean = true,
    /** DD/MM/YYYY (ter-mask) seperti form transaksi. */
    val startedAt: String = formatDateInput(todayIsoDate()),
    val note: String = "",
    val error: String? = null,
    val isBusy: Boolean = false,
)

class LoanFormViewModel(
    private val repository: LoanRepository,
    private val loanId: String?,
    private val onSaved: () -> Unit,
) : ViewModel() {

    private val _uiState = MutableStateFlow(LoanFormUiState())
    val uiState: StateFlow<LoanFormUiState> = _uiState.asStateFlow()

    init {
        val id = loanId
        if (id != null) {
            viewModelScope.launch {
                val loan = repository.getLoan(id) ?: return@launch
                _uiState.value = LoanFormUiState(
                    isEditing = true,
                    type = loan.type,
                    name = loan.name,
                    counterparty = loan.counterparty,
                    principal = loan.principalRupiah.toString(),
                    interestRate = loan.interestRatePercent.toString(),
                    tenor = loan.tenorMonths.toString(),
                    installment = loan.monthlyInstallmentRupiah.toString(),
                    startedAt = formatDateInput(loan.startedAt),
                    note = loan.note ?: "",
                )
            }
        }
    }

    fun onTypeChange(value: String) = update { it.copy(type = value, error = null) }
    fun onNameChange(value: String) = update { it.copy(name = value, error = null) }
    fun onCounterpartyChange(value: String) = update { it.copy(counterparty = value, error = null) }

    /** Nominal datang sudah ter-mask ("12.000.000") dari MaskedField. */
    fun onPrincipalChange(value: String) = update { it.copy(principal = value, error = null) }

    fun onInterestRateChange(value: String) = update {
        it.copy(interestRate = value.replace(',', '.').filter { c -> c.isDigit() || c == '.' }, error = null)
    }

    fun onInterestPeriodChange(period: String) = update {
        it.copy(interestPeriod = period, error = null)
    }

    fun onRecordDisbursementChange(value: Boolean) = update {
        it.copy(recordDisbursement = value, error = null)
    }

    fun onTenorChange(value: String) = update { it.copy(tenor = value.filter { c -> c.isDigit() }.take(3), error = null) }

    fun onInstallmentChange(value: String) = update { it.copy(installment = value, error = null) }

    fun onStartedAtChange(value: String) = update { it.copy(startedAt = formatDateTyping(value), error = null) }

    fun onNoteChange(value: String) = update { it.copy(note = value, error = null) }

    /**
     * Saran cicilan dari bunga flat: pokok + bunga selama tenor dibagi
     * tenor. Nominal terakhir boleh lebih kecil karena pembulatan.
     */
    fun suggestInstallment() {
        val state = _uiState.value
        val calculation: LoanCalculation = calculateLoan(
            parseRupiahInput(state.principal) ?: 0L,
            state.interestRate.toDoubleOrNull() ?: 0.0,
            state.tenor.toIntOrNull() ?: 0,
            state.interestPeriod,
        )
        if (calculation.suggestedMonthlyInstallmentRupiah > 0) {
            update {
                it.copy(
                    installment = formatAmountInput(
                        calculation.suggestedMonthlyInstallmentRupiah.toString(),
                    ),
                    error = null,
                )
            }
        }
    }

    fun save() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isBusy = true, error = null)
            val state = _uiState.value
            val startedIso = parseDateInput(state.startedAt)
            if (startedIso == null) {
                _uiState.value = _uiState.value.copy(
                    isBusy = false,
                    error = "Tanggal mulai harus dalam format DD/MM/YYYY.",
                )
                return@launch
            }
            val error = repository.saveLoan(
                id = loanId,
                input = id.pribadi.keuanganv2.data.LoanInput(
                    type = state.type,
                    name = state.name,
                    counterparty = state.counterparty,
                    principalRupiah = parseRupiahInput(state.principal) ?: 0L,
                    interestRatePercent = state.interestRate.toDoubleOrNull() ?: 0.0,
                    interestPeriod = state.interestPeriod,
                    tenorMonths = state.tenor.toIntOrNull() ?: 0,
                    monthlyInstallmentRupiah = parseRupiahInput(state.installment) ?: 0L,
                    startedAt = startedIso,
                    note = state.note.trim().ifEmpty { null },
                ),
                recordDisbursement = state.recordDisbursement,
            )
            _uiState.value = _uiState.value.copy(isBusy = false, error = error)
            if (error == null) onSaved()
        }
    }

    /** Hapus pinjaman; transaksi cicilan yang terekam tetap jadi riwayat. */
    fun delete() {
        val id = loanId ?: return
        viewModelScope.launch {
            repository.deleteLoan(id)
            onSaved()
        }
    }

    private fun update(reducer: (LoanFormUiState) -> LoanFormUiState) {
        _uiState.value = reducer(_uiState.value)
    }

    companion object {
        fun factory(
            application: KeuanganApplication,
            loanId: String?,
            onSaved: () -> Unit,
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                LoanFormViewModel(
                    repository = application.loanRepository,
                    loanId = loanId,
                    onSaved = onSaved,
                )
            }
        }
    }
}
