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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class WalletUiState(
    val isLoading: Boolean = true,
    val error: String? = null,
    val accounts: List<WalletAccountEntity> = emptyList(),
)

class WalletViewModel(private val repository: WalletRepository) : ViewModel() {

    val uiState: StateFlow<WalletUiState> = repository.observeWalletAccounts()
        .map { WalletUiState(isLoading = false, accounts = it) }
        .catch { emit(WalletUiState(isLoading = false, error = "Daftar rekening belum dapat dimuat.")) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = WalletUiState(isLoading = true),
        )

    fun delete(id: String) {
        viewModelScope.launch { repository.deleteWalletAccount(id) }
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
