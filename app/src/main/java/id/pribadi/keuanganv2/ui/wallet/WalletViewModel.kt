package id.pribadi.keuanganv2.ui.wallet

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import id.pribadi.keuanganv2.KeuanganApplication
import id.pribadi.keuanganv2.data.WalletRepository
import id.pribadi.keuanganv2.data.local.entity.WalletAccountEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException

data class WalletUiState(
    val isLoading: Boolean = true,
    val error: String? = null,
    val accounts: List<WalletAccountEntity> = emptyList(),
    val balances: Map<String, Long> = emptyMap(),
)

class WalletViewModel(private val repository: WalletRepository) : ViewModel() {

    private val _deleteError = MutableStateFlow<String?>(null)
    val deleteError = _deleteError.asStateFlow()

    val uiState: StateFlow<WalletUiState> = combine(
        repository.observeWalletAccounts(),
        repository.observeBalances(),
    ) { accounts, balances ->
        WalletUiState(isLoading = false, accounts = accounts, balances = balances.associate { it.id to it.balance })
    }
        .catch { emit(WalletUiState(isLoading = false, error = "Daftar rekening belum dapat dimuat.")) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = WalletUiState(isLoading = true),
        )

    fun reconcile(id: String, amount: Long, onSuccess: () -> Unit) {
        viewModelScope.launch {
            try {
                repository.reconcile(id, amount)
                _deleteError.value = null
                onSuccess()
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                _deleteError.value = "Saldo belum dapat disesuaikan."
                onSuccess()
            }
        }
    }

    fun delete(id: String) {
        viewModelScope.launch { _deleteError.value = repository.deleteWalletAccount(id) }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY]
                    as KeuanganApplication
                WalletViewModel(app.walletRepository)
            }
        }
    }
}
