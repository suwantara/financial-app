package id.pribadi.keuanganv2.ui.transaction

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import id.pribadi.keuanganv2.KeuanganApplication
import id.pribadi.keuanganv2.data.FinanceRepository
import id.pribadi.keuanganv2.data.TransactionType
import id.pribadi.keuanganv2.data.local.entity.CategoryEntity
import id.pribadi.keuanganv2.util.formatAmountInput
import id.pribadi.keuanganv2.util.formatDateInput
import id.pribadi.keuanganv2.util.formatDateTyping
import id.pribadi.keuanganv2.util.parseDateInput
import id.pribadi.keuanganv2.util.parseRupiahInput
import id.pribadi.keuanganv2.util.todayIsoDate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

/**
 * State form transaksi; aturan validasi identik dengan
 * transaction-form.tsx agar perilaku kedua app konsisten.
 */
class TransactionFormViewModel(
    private val repository: FinanceRepository,
    private val onSaved: () -> Unit,
) : ViewModel() {

    private val _type = MutableStateFlow(TransactionType.EXPENSE)
    val type: StateFlow<String> = _type.asStateFlow()

    private val _amount = MutableStateFlow("")
    val amount: StateFlow<String> = _amount.asStateFlow()

    private val _title = MutableStateFlow("")
    val title: StateFlow<String> = _title.asStateFlow()

    private val _categoryId = MutableStateFlow("")
    val categoryId: StateFlow<String> = _categoryId.asStateFlow()

    private val _date = MutableStateFlow(formatDateInput(todayIsoDate()))
    val date: StateFlow<String> = _date.asStateFlow()

    private val _note = MutableStateFlow("")
    val note: StateFlow<String> = _note.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val categories: StateFlow<List<CategoryEntity>> = _type
        .flatMapLatest { repository.observeCategories(it) }
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Kategori terpilih ikut berpindah saat jenis berubah, seperti versi RN. */
    init {
        viewModelScope.launch {
            categories.collect { list ->
                if (list.isNotEmpty() && list.none { it.id == _categoryId.value }) {
                    _categoryId.value = list.first().id
                }
            }
        }
    }

    fun setType(type: String) {
        _type.value = type
    }

    fun onAmountChange(value: String) {
        _amount.value = formatAmountInput(value)
    }

    fun onTitleChange(value: String) {
        _title.value = value
    }

    fun onCategoryChange(id: String) {
        _categoryId.value = id
    }

    fun onDateChange(value: String) {
        _date.value = formatDateTyping(value)
    }

    fun onNoteChange(value: String) {
        _note.value = value
    }

    fun save() {
        // Urutan validasi sama dengan versi React Native; early return
        // memberi smart cast untuk amount/date di bawahnya.
        val amount = parseRupiahInput(_amount.value)
        if (amount == null) {
            _error.value = "Masukkan nominal rupiah yang lebih besar dari nol."
            return
        }
        val title = _title.value.trim()
        if (title.isEmpty()) {
            _error.value = "Nama transaksi wajib diisi."
            return
        }
        val categoryId = _categoryId.value
        if (categoryId.isEmpty()) {
            _error.value = "Pilih kategori transaksi."
            return
        }
        val date = parseDateInput(_date.value)
        if (date == null) {
            _error.value = "Tanggal harus valid dengan format DD/MM/YYYY."
            return
        }

        viewModelScope.launch {
            _error.value = null
            _isSaving.value = true
            val repositoryError = repository.insertTransaction(
                type = _type.value,
                amountRupiah = amount,
                title = title,
                categoryId = categoryId,
                occurredAt = date,
                note = _note.value.trim().ifEmpty { null },
            )
            _isSaving.value = false
            if (repositoryError != null) {
                _error.value = repositoryError
            } else {
                onSaved()
            }
        }
    }

    companion object {
        fun factory(
            application: KeuanganApplication,
            onSaved: () -> Unit,
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                TransactionFormViewModel(application.repository, onSaved)
            }
        }
    }
}
