package id.pribadi.keuanganv2.ui.wallet

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import id.pribadi.keuanganv2.KeuanganApplication
import id.pribadi.keuanganv2.data.WalletAccountInput
import id.pribadi.keuanganv2.data.WalletAccountType
import id.pribadi.keuanganv2.data.WalletRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class WalletFormUiState(
    val isEditing: Boolean = false,
    val type: String = WalletAccountType.BANK,
    val name: String = "",
    val accountNumber: String = "",
    val ownerName: String = "",
    val note: String = "",
    val error: String? = null,
    val isBusy: Boolean = false,
)

class WalletFormViewModel(
    private val repository: WalletRepository,
    private val walletId: String?,
    private val onSaved: () -> Unit,
) : ViewModel() {

    private val _uiState = MutableStateFlow(WalletFormUiState())
    val uiState: StateFlow<WalletFormUiState> = _uiState.asStateFlow()

    init {
        val id = walletId
        if (id != null) {
            viewModelScope.launch {
                val account = repository.getWalletAccount(id) ?: return@launch
                _uiState.value = _uiState.value.copy(
                    isEditing = true,
                    type = account.type,
                    name = account.name,
                    accountNumber = account.accountNumber,
                    ownerName = account.ownerName,
                    note = account.note ?: "",
                )
            }
        }
    }

    fun onTypeChange(type: String) {
        _uiState.value = _uiState.value.copy(type = type, error = null)
    }

    fun onNameChange(value: String) {
        _uiState.value = _uiState.value.copy(name = value, error = null)
    }

    fun onAccountNumberChange(value: String) {
        _uiState.value = _uiState.value.copy(accountNumber = value, error = null)
    }

    fun onOwnerNameChange(value: String) {
        _uiState.value = _uiState.value.copy(ownerName = value, error = null)
    }

    fun onNoteChange(value: String) {
        _uiState.value = _uiState.value.copy(note = value, error = null)
    }

    fun save() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isBusy = true, error = null)
            val error = repository.saveWalletAccount(
                id = walletId,
                input = WalletAccountInput(
                    name = _uiState.value.name,
                    type = _uiState.value.type,
                    accountNumber = _uiState.value.accountNumber,
                    ownerName = _uiState.value.ownerName,
                    note = _uiState.value.note.trim().ifEmpty { null },
                ),
            )
            _uiState.value = _uiState.value.copy(isBusy = false, error = error)
            if (error == null) onSaved()
        }
    }

    companion object {
        fun factory(
            application: KeuanganApplication,
            walletId: String?,
            onSaved: () -> Unit,
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                WalletFormViewModel(
                    repository = application.walletRepository,
                    walletId = walletId,
                    onSaved = onSaved,
                )
            }
        }
    }
}
