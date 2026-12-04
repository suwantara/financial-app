package id.pribadi.keuanganv2.ui.subscription

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import id.pribadi.keuanganv2.KeuanganApplication
import id.pribadi.keuanganv2.data.SubscriptionInput
import id.pribadi.keuanganv2.domain.inputMoney
import id.pribadi.keuanganv2.domain.parseMinorUnits
import id.pribadi.keuanganv2.data.SubscriptionRepository
import id.pribadi.keuanganv2.data.local.entity.CategoryEntity
import id.pribadi.keuanganv2.data.local.entity.SubscriptionEntity
import id.pribadi.keuanganv2.util.formatDateInput
import id.pribadi.keuanganv2.util.formatDateTyping
import id.pribadi.keuanganv2.util.formatAmountInput
import id.pribadi.keuanganv2.util.parseDateInput
import id.pribadi.keuanganv2.util.parseRupiahInput
import id.pribadi.keuanganv2.util.todayIsoDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Status form langganan; disatukan agar layar membaca satu objek. */
data class SubscriptionFormUiState(
    val isEditing: Boolean = false,
    val name: String = "",
    val amount: String = "",
    val cycle: String = "monthly",
    val paymentUrl: String = "",
    val currency: String = "IDR",
    val categoryId: String = "",
    val nextDueDate: String = formatDateInput(todayIsoDate()),
    val loadedNextDueDate: String? = null,
    val note: String = "",
    val categories: List<CategoryEntity> = emptyList(),
    val error: String? = null,
    val isBusy: Boolean = false,
)

class SubscriptionFormViewModel(
    private val repository: SubscriptionRepository,
    private val expenseCategoriesProvider: suspend () -> List<CategoryEntity>,
    private val subscriptionId: String?,
    private val onSaved: () -> Unit,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SubscriptionFormUiState())
    val uiState: StateFlow<SubscriptionFormUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val categories = expenseCategoriesProvider()
            _uiState.value = _uiState.value.copy(categories = categories)

            val id = subscriptionId
            if (id != null) {
                val subscription = repository.getSubscription(id) ?: return@launch
                _uiState.value = _uiState.value.copy(
                    isEditing = true,
                    name = subscription.name,
                    amount = if (subscription.currencyCode == "IDR") formatAmountInput(subscription.amountRupiah.toString()) else inputMoney(subscription.amountRupiah, subscription.currencyCode),
                    cycle = subscription.cycle,
                    paymentUrl = subscription.paymentUrl.orEmpty(),
                    currency = subscription.currencyCode,
                    categoryId = subscription.categoryId,
                    nextDueDate = formatDateInput(subscription.nextDueDate),
                    loadedNextDueDate = subscription.nextDueDate,
                    note = subscription.note ?: "",
                )
            }
        }
    }

    fun onNameChange(value: String) {
        _uiState.value = _uiState.value.copy(name = value, error = null)
    }

    fun onCurrencyChange(currency: String) {
        if (currency != _uiState.value.currency) {
            _uiState.value = _uiState.value.copy(currency = currency, amount = "", error = null)
        }
    }

    fun onAmountChange(value: String) {
        _uiState.value = _uiState.value.copy(amount = if (_uiState.value.currency == "IDR") formatAmountInput(value) else value.take(24), error = null)
    }

    fun onCycleChange(cycle: String) {
        _uiState.value = _uiState.value.copy(cycle = cycle, error = null)
    }

    fun onCategoryChange(id: String) {
        _uiState.value = _uiState.value.copy(categoryId = id, error = null)
    }

    fun onNextDueDateChange(value: String) {
        _uiState.value = _uiState.value.copy(nextDueDate = formatDateTyping(value), error = null)
    }

    fun onPaymentUrlChange(value: String) {
        _uiState.value = _uiState.value.copy(paymentUrl = value, error = null)
    }

    fun onNoteChange(value: String) {
        _uiState.value = _uiState.value.copy(note = value, error = null)
    }

    fun save() {
        val state = _uiState.value
        val amount = parseMinorUnits(state.amount, state.currency)?.takeIf { it > 0 }
        if (amount == null) {
            _uiState.value = state.copy(error = "Masukkan nominal rupiah yang lebih besar dari nol.")
            return
        }
        val name = state.name.trim()
        if (name.isEmpty()) {
            _uiState.value = state.copy(error = "Nama langganan wajib diisi.")
            return
        }
        val categoryId = state.categoryId
        if (categoryId.isEmpty()) {
            _uiState.value = state.copy(error = "Pilih kategori pengeluaran.")
            return
        }
        val dueDate = parseDateInput(state.nextDueDate)
        if (dueDate == null) {
            _uiState.value = state.copy(error = "Tanggal harus valid dengan format DD/MM/YYYY.")
            return
        }

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isBusy = true, error = null)
            val error = repository.saveSubscription(
                id = subscriptionId,
                input = SubscriptionInput(
                    name = name,
                    amountRupiah = amount,
                    categoryId = categoryId,
                    cycle = state.cycle,
                    paymentUrl = state.paymentUrl,
                    currency = state.currency,
                    nextDueDate = dueDate,
                    note = state.note.trim().ifEmpty { null },
                ),
            )
            _uiState.value = _uiState.value.copy(isBusy = false, error = error)
            if (error == null) onSaved()
        }
    }

    companion object {
        fun factory(
            application: KeuanganApplication,
            subscriptionId: String?,
            onSaved: () -> Unit,
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                SubscriptionFormViewModel(
                    repository = application.subscriptionRepository,
                    expenseCategoriesProvider = {
                        application.repository.observeCategories("expense").first()
                    },
                    subscriptionId = subscriptionId,
                    onSaved = onSaved,
                )
            }
        }
    }
}
