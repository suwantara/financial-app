package id.pribadi.keuanganv2.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import id.pribadi.keuanganv2.KeuanganApplication
import id.pribadi.keuanganv2.data.FinanceRepository
import id.pribadi.keuanganv2.data.HomeUiState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate

class HomeViewModel(private val repository: FinanceRepository) : ViewModel() {

    private val _year = MutableStateFlow(LocalDate.now().year)
    private val _month = MutableStateFlow(LocalDate.now().monthValue)
    private val _refreshTick = MutableStateFlow(0L)

    /** Navigasi bulan; geser +/- 1 dan clamp antara tahun yang sah. */
    fun moveMonth(delta: Long) {
        val next = LocalDate.of(_year.value, _month.value, 1).plusMonths(delta)
        _year.value = next.year
        _month.value = next.monthValue
    }

    fun retry() {
        _refreshTick.value += 1
    }

    /** Bulan yang sedang dilihat; tersedia sejak awal, tidak menunggu DB. */
    val monthSelection: StateFlow<Pair<Int, Int>> =
        combine(_year, _month) { year, month -> year to month }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = LocalDate.now().year to LocalDate.now().monthValue,
            )

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<HomeUiState> =
        combine(_year, _month, _refreshTick) { year, month, _ -> year to month }
            .flatMapLatest { (year, month) -> repository.observeHome(year, month) }
            .catch { emit(HomeUiState(isLoading = false, error = "Ringkasan belum dapat dimuat.")) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = HomeUiState(isLoading = true),
            )

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY]
                    as KeuanganApplication
                HomeViewModel(app.repository)
            }
        }
    }
}
