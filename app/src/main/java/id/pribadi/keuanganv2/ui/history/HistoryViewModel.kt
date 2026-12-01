package id.pribadi.keuanganv2.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import id.pribadi.keuanganv2.KeuanganApplication
import id.pribadi.keuanganv2.data.local.dao.TransactionWithCategory
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate

data class HistoryUiState(
    val isLoading: Boolean = true,
    val error: String? = null,
    val year: Int = LocalDate.now().year,
    val month: Int = LocalDate.now().monthValue,
    val transactions: List<TransactionWithCategory> = emptyList(),
)

class HistoryViewModel(private val application: KeuanganApplication) : ViewModel() {

    private val _year = MutableStateFlow(LocalDate.now().year)
    private val _month = MutableStateFlow(LocalDate.now().monthValue)
    val monthSelection: StateFlow<Pair<Int, Int>> =
        combine(_year, _month) { year, month -> year to month }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = LocalDate.now().year to LocalDate.now().monthValue,
            )

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<HistoryUiState> =
        combine(_year, _month) { year, month -> year to month }
            .flatMapLatest { (year, month) ->
                application.repository.observeMonthTransactions(year, month)
            }
            .catch { emit(emptyList()) }
            .combine(combine(_year, _month) { y, m -> y to m }) { transactions, period ->
                HistoryUiState(
                    isLoading = false,
                    year = period.first,
                    month = period.second,
                    transactions = transactions,
                )
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = HistoryUiState(),
            )

    fun moveMonth(delta: Long) {
        val next = LocalDate.of(_year.value, _month.value, 1).plusMonths(delta)
        _year.value = next.year
        _month.value = next.monthValue
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY]
                    as KeuanganApplication
                HistoryViewModel(app)
            }
        }
    }
}
