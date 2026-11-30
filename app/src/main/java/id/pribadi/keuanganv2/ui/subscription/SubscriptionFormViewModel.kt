package id.pribadi.keuanganv2.ui.subscription

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import id.pribadi.keuanganv2.KeuanganApplication
import id.pribadi.keuanganv2.data.SubscriptionInput
import id.pribadi.keuanganv2.data.SubscriptionRepository
import id.pribadi.keuanganv2.data.local.entity.CategoryEntity
import id.pribadi.keuanganv2.data.local.entity.SubscriptionEntity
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
    val categoryId: String = "",
    val nextDueDate: String = formatDateTyping(todayIsoDate()),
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
                    amount = formatAmountInput(subscription.amountRupiah.toString()),
                    cycle = subscription.cycle,
                    categoryId = subscription.categoryId,
                    nextDueDate = formatDateTyping(subscription.nextDueDate),
                    loadedNextDueDate = subscription.nextDueDate,
                    note = subscription.note ?: "",
                )
            }
        }
    }

    fun onNameChange(value: String) {
        _uiState.value = _uiState.value.copy(name = value, error = null)
    }

    fun onAmountChange(value: String) {
        _uiState.value = _uiState.value.copy(amount = formatAmountInput(value), error = null)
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

    fun onNoteChange(value: String) {
        _uiState.value = _uiState.value.copy(note = value, error = null)
    }

    fun save() {
        val state = _uiState.value
        val amount = parseRupiahInput(state.amount)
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
