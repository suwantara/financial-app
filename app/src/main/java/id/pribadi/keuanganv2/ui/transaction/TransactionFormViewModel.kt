package id.pribadi.keuanganv2.ui.transaction

import androidx.glance.appwidget.updateAll
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.glance.appwidget.updateAll
import id.pribadi.keuanganv2.KeuanganApplication
import id.pribadi.keuanganv2.data.AttachmentRepository
import id.pribadi.keuanganv2.data.FinanceRepository
import id.pribadi.keuanganv2.data.LoanType
import id.pribadi.keuanganv2.data.TransactionType
import id.pribadi.keuanganv2.data.local.entity.AttachmentEntity
import id.pribadi.keuanganv2.data.local.entity.CategoryEntity
import id.pribadi.keuanganv2.data.local.entity.LoanEntity
import id.pribadi.keuanganv2.data.local.entity.TransactionEntity
import id.pribadi.keuanganv2.util.createId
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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

/** Prefill untuk transaksi baru (misalnya alur Bayar langganan). */
data class TransactionPrefill(
    val amountRupiah: Long? = null,
    val title: String? = null,
    val categoryId: String? = null,
    val occurredAt: String? = null,
    val note: String? = null,
)

/** Saat diisi, Simpan menjalankan alur Bayar langganan, bukan insert biasa. */
data class SubscriptionPaymentContext(
    val subscriptionId: String,
    val billingDueDate: String,
)

/**
 * Form transaksi untuk membuat DAN mengubah. Saat transactionId != null
 * form terisi dari database dan Simpan menjalankan update; Hapus tersedia
 * hanya di mode edit. Aturan validasi identik dengan transaction-form.tsx.
 */
class TransactionFormViewModel(
    private val application: KeuanganApplication,
    private val repository: FinanceRepository,
    private val attachmentRepository: AttachmentRepository,
    private val transactionId: String?,
    private val fixedType: String?,
    private val onSaved: () -> Unit,
    private val prefill: TransactionPrefill? = null,
    private val payment: SubscriptionPaymentContext? = null,
) : ViewModel() {

    private val _type = MutableStateFlow(fixedType ?: TransactionType.EXPENSE)
    val type: StateFlow<String> = _type.asStateFlow()

    /** Pinjaman aktif sebagai opsi sumber dana pengeluaran. */
    val activeHutangLoans: StateFlow<List<LoanEntity>> =
        application.loanRepository.observeLoans()
            .map { loans ->
                loans.filter {
                    it.type == LoanType.HUTANG && it.status == "active" && it.paidInstallments < it.tenorMonths
                }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = emptyList(),
            )

    /** Null = pakai saldo sendiri; selain itu = pakai dana pinjaman ini. */
    private val _sourceLoanId = MutableStateFlow<String?>(null)
    val sourceLoanId: StateFlow<String?> = _sourceLoanId.asStateFlow()

    fun onSourceLoanChange(loanId: String?) {
        _sourceLoanId.value = loanId
    }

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

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    /** Transaksi yang sedang diedit; null saat mode buat. */
    private val _editing = MutableStateFlow<TransactionEntity?>(null)
    val editing: StateFlow<TransactionEntity?> = _editing.asStateFlow()

    /** Foto yang sudah tersimpan; yang dihapus masuk removedIds. */
    private val _existing = MutableStateFlow<List<AttachmentEntity>>(emptyList())
    val existing: StateFlow<List<AttachmentEntity>> = _existing.asStateFlow()

    private val _stagedUris = MutableStateFlow<List<String>>(emptyList())
    val stagedUris: StateFlow<List<String>> = _stagedUris.asStateFlow()

    private val _removedIds = MutableStateFlow<Set<String>>(emptySet())
    val removedIds: StateFlow<Set<String>> = _removedIds.asStateFlow()

    val categories: StateFlow<List<CategoryEntity>> = _type
        .flatMapLatest { repository.observeCategories(it) }
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        // Kategori terpilih mengikuti jenis, kecuali yang sudah terpilih
        // masih tersedia (misalnya hasil prefill mode edit).
        viewModelScope.launch {
            categories.collect { list ->
                if (list.isNotEmpty() && list.none { it.id == _categoryId.value }) {
                    _categoryId.value = list.first().id
                }
            }
        }

        val id = transactionId
        if (id != null) {
            viewModelScope.launch {
                val transaction = repository.getTransaction(id) ?: return@launch
                _editing.value = transaction
                _type.value = transaction.type
                _amount.value = formatAmountInput(transaction.amountRupiah.toString())
                _title.value = transaction.title
                _categoryId.value = transaction.categoryId
                _date.value = formatDateInput(transaction.occurredAt)
                _note.value = transaction.note ?: ""
                _existing.value = attachmentRepository.listForTransaction(id)
            }
        } else {
            prefill?.let { p ->
                p.amountRupiah?.let { _amount.value = formatAmountInput(it.toString()) }
                p.title?.let { _title.value = it }
                p.categoryId?.let { _categoryId.value = it }
                _date.value = formatDateInput(p.occurredAt ?: todayIsoDate())
                p.note?.let { _note.value = it }
            }
        }
    }

    /** Jenis terkunci untuk transaksi langganan (harus pengeluaran). */
    val isTypeLocked: Boolean
        get() = fixedType != null || _editing.value?.subscriptionId != null

    fun setType(type: String) {
        if (!isTypeLocked) _type.value = type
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

    fun addStagedPhotos(uris: List<String>) {
        _stagedUris.value = (_stagedUris.value + uris).distinct()
    }

    fun removeStagedPhoto(uri: String) {
        _stagedUris.value = _stagedUris.value - uri
    }

    fun removeExistingPhoto(id: String) {
        _removedIds.value = _removedIds.value + id
    }

    /** Lokasi file foto tersimpan; dipakai strip thumbnail (Coil). */
    fun photoFile(attachment: AttachmentEntity) = attachmentRepository.fileFor(attachment)

    /** Path absolut untuk thumbnail (Coil). */
    fun photoPathFor(attachment: AttachmentEntity): String =
        attachmentRepository.fileFor(attachment).absolutePath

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

        val editing = _editing.value
        val newTransactionId = createId("transaction")
        viewModelScope.launch {
            _error.value = null
            _isBusy.value = true
            try {
                // Transaksi tersimpan dulu; foto diterapkan setelahnya —
                // kegagalan foto tidak membatalkan transaksi.
                val targetId: String = if (editing != null) {
                    repository.updateTransaction(
                        id = editing.id,
                        type = _type.value,
                        amountRupiah = amount,
                        title = title,
                        categoryId = categoryId,
                        occurredAt = date,
                        note = _note.value.trim().ifEmpty { null },
                    )
                    editing.id
                } else if (payment != null) {
                    repository.subscriptionRepository.recordSubscriptionPayment(
                        subscriptionId = payment.subscriptionId,
                        amountRupiah = amount,
                        paidAt = date,
                        billingDueDate = payment.billingDueDate,
                        title = title,
                        categoryId = categoryId,
                        note = _note.value.trim().ifEmpty { null },
                    )
                } else {
                    repository.insertTransaction(
                        transactionId = newTransactionId,
                        type = _type.value,
                        amountRupiah = amount,
                        title = title,
                        categoryId = categoryId,
                        occurredAt = date,
                        note = _note.value.trim().ifEmpty { null },
                        loanId = if (_type.value == TransactionType.EXPENSE) {
                            _sourceLoanId.value
                        } else {
                            null
                        },
                    )
                    newTransactionId
                }

                _removedIds.value.forEach { attachmentRepository.deleteAttachment(it) }
                var failedPhotos = 0
                _stagedUris.value.forEach { uri ->
                    if (!attachmentRepository.addFromUri(targetId, uri)) failedPhotos += 1
                }
                _isBusy.value = false
                if (failedPhotos > 0) {
                    _error.value = "$failedPhotos foto tidak dapat disimpan."
                } else {
                    refreshBalanceWidget()
                    onSaved()
                }
            } catch (error: Exception) {
                _isBusy.value = false
                _error.value = error.message ?: "Transaksi belum tersimpan."
            }
        }
    }

    fun delete() {
        val editing = _editing.value ?: return
        viewModelScope.launch {
            _isBusy.value = true
            repository.deleteTransaction(editing.id)
            _isBusy.value = false
            refreshBalanceWidget()
            onSaved()
        }
    }

    /** Saldo berubah: segarkan widget layar utama agar angkanya tetap akurat. */
    private fun refreshBalanceWidget() {
        viewModelScope.launch {
            id.pribadi.keuanganv2.widget.BalanceWidget().updateAll(application)
        }
    }

    companion object {
        fun factory(
            application: KeuanganApplication,
            transactionId: String?,
            fixedType: String?,
            onSaved: () -> Unit,
            prefill: TransactionPrefill? = null,
            payment: SubscriptionPaymentContext? = null,
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                TransactionFormViewModel(
                    application = application,
                    repository = application.repository,
                    attachmentRepository = application.attachmentRepository,
                    transactionId = transactionId,
                    fixedType = fixedType,
                    onSaved = onSaved,
                    prefill = prefill,
                    payment = payment,
                )
            }
        }
    }
}
