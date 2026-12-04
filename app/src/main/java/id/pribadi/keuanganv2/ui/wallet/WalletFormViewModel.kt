package id.pribadi.keuanganv2.ui.wallet

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import id.pribadi.keuanganv2.KeuanganApplication
import id.pribadi.keuanganv2.data.CardNetwork
import id.pribadi.keuanganv2.data.WalletAccountInput
import id.pribadi.keuanganv2.data.WalletAccountType
import id.pribadi.keuanganv2.data.WalletRepository
import id.pribadi.keuanganv2.util.formatExpiryInput
import id.pribadi.keuanganv2.domain.inputMoney
import id.pribadi.keuanganv2.domain.parseMinorUnits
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
    val cardNetwork: String = CardNetwork.VISA,
    val cardExpiry: String = "",
    val initialBalance: String = "",
    val currency: String = "IDR",
    val rate: String = "",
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
                    initialBalance = inputMoney(account.initialBalance, account.currencyCode),
                    currency = account.currencyCode,
                    rate = repository.getRate(account.currencyCode).orEmpty(),
                    cardNetwork = account.cardNetwork ?: CardNetwork.VISA,
                    cardExpiry = account.cardExpiry ?: "",
                )
            }
        }
    }

    fun onTypeChange(type: String) {
        _uiState.value = _uiState.value.copy(type = type, error = null)
    }

    fun onInitialBalanceChange(value: String) {
        if (value.length <= 24 && value.matches(Regex("-?[0-9]*([,.][0-9]*)?"))) {
            _uiState.value = _uiState.value.copy(initialBalance = value, error = null)
        }
    }

    fun selectCurrency(code: String) {
        if (walletId != null || _uiState.value.currency == code) return
        _uiState.value = _uiState.value.copy(currency = code, rate = "", initialBalance = "", error = null)
        viewModelScope.launch {
            val rate = repository.getRate(code).orEmpty()
            if (_uiState.value.currency == code && _uiState.value.rate.isEmpty()) {
                _uiState.value = _uiState.value.copy(rate = rate)
            }
        }
    }

    fun onRateChange(rate: String) {
        _uiState.value = _uiState.value.copy(rate = rate.take(24), error = null)
    }

    fun onNameChange(value: String) {
        _uiState.value = _uiState.value.copy(name = value, error = null)
    }

    fun onAccountNumberChange(value: String) {
        // Nomor kartu ditampilkan berkelompok 4 digit; simpan digit murni.
        _uiState.value = _uiState.value.copy(
            accountNumber = value.filter { it.isDigit() }.take(19),
            error = null,
        )
    }

    fun onOwnerNameChange(value: String) {
        _uiState.value = _uiState.value.copy(ownerName = value, error = null)
    }

    fun onNoteChange(value: String) {
        _uiState.value = _uiState.value.copy(note = value, error = null)
    }

    fun onCardNetworkChange(network: String) {
        _uiState.value = _uiState.value.copy(cardNetwork = network, error = null)
    }

    fun onCardExpiryChange(value: String) {
        _uiState.value = _uiState.value.copy(cardExpiry = value.filter { it.isDigit() }.take(4), error = null)
    }

    fun save() {
        val state = _uiState.value
        if (state.isBusy || (walletId != null && !state.isEditing)) return
        val initialBalance = if (state.initialBalance.isBlank()) 0L else parseMinorUnits(state.initialBalance, state.currency)
        if (initialBalance == null) {
            _uiState.value = state.copy(error = "Saldo awal tidak valid.")
            return
        }
        viewModelScope.launch {
            _uiState.value = state.copy(isBusy = true, error = null)
            // Data jaringan & masa berlaku hanya untuk kartu; tipe lain
            // dikirim null agar tidak ditolak validasi repository.
            val isCard = state.type == WalletAccountType.CARD
            val error = repository.saveWalletAccount(
                id = walletId,
                input = WalletAccountInput(
                    name = state.name,
                    initialBalance = initialBalance,
                    currency = state.currency,
                    rate = state.rate,
                    type = state.type,
                    accountNumber = state.accountNumber,
                    ownerName = state.ownerName,
                    note = state.note.trim().ifEmpty { null },
                    cardNetwork = if (isCard) state.cardNetwork else null,
                    // State menyimpan digit ("0829"); kirim sebagai MM/YY.
                    cardExpiry = if (isCard) formatExpiryInput(state.cardExpiry) else null,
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
