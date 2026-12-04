package id.pribadi.keuanganv2.ui.transaction

import android.net.Uri
import androidx.glance.appwidget.updateAll
import id.pribadi.keuanganv2.data.InvoiceScanner
import id.pribadi.keuanganv2.domain.inputMoney
import id.pribadi.keuanganv2.domain.parseMinorUnits
import id.pribadi.keuanganv2.domain.parseRate
import id.pribadi.keuanganv2.domain.toRupiah
import id.pribadi.keuanganv2.data.local.entity.WalletAccountEntity
import kotlinx.coroutines.Dispatchers
import java.io.File
import androidx.room.withTransaction
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import id.pribadi.keuanganv2.KeuanganApplication
import id.pribadi.keuanganv2.data.AttachmentRepository
import id.pribadi.keuanganv2.data.FinanceRepository
import id.pribadi.keuanganv2.data.LoanType
import id.pribadi.keuanganv2.data.TransactionType
import id.pribadi.keuanganv2.data.SubscriptionInput
import id.pribadi.keuanganv2.data.local.entity.TransactionSplit
import id.pribadi.keuanganv2.data.local.entity.TagEntity
import id.pribadi.keuanganv2.data.local.entity.RecurringTemplate
import id.pribadi.keuanganv2.reminder.RecurringWorker
import id.pribadi.keuanganv2.reminder.nextOccurrence
import java.util.Locale
import id.pribadi.keuanganv2.data.local.entity.AttachmentEntity
import id.pribadi.keuanganv2.data.local.entity.CategoryEntity
import id.pribadi.keuanganv2.data.local.entity.HISTORY_WALLET_ID
import id.pribadi.keuanganv2.data.local.entity.LoanEntity
import id.pribadi.keuanganv2.data.local.entity.TransactionEntity
import id.pribadi.keuanganv2.util.createId
import id.pribadi.keuanganv2.util.formatAmountInput
import id.pribadi.keuanganv2.util.formatDateInput
import id.pribadi.keuanganv2.util.formatDateTyping
import id.pribadi.keuanganv2.util.parseDateInput
import id.pribadi.keuanganv2.util.parseRupiahInput
import id.pribadi.keuanganv2.util.todayIsoDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

/** Prefill untuk transaksi baru (misalnya alur Bayar langganan). */
data class TransactionPrefill(
    val amountRupiah: Long? = null,
    val currency: String = "IDR",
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

    private val detailsDao = application.database.transactionDetailsDao()
    private val _tags = MutableStateFlow("")
    val tags = _tags.asStateFlow()
    private val _splits = MutableStateFlow<Map<String, String>>(emptyMap())
    val splits = _splits.asStateFlow()
    private val _frequency = MutableStateFlow<String?>(null)
    val frequency = _frequency.asStateFlow()
    private val _makeSubscription = MutableStateFlow(false)
    val makeSubscription = _makeSubscription.asStateFlow()

    fun changeTags(value: String) {
        _tags.value = value.take(300)
    }

    fun changeSplit(category: String, value: String) {
        _splits.value = _splits.value + (category to formatAmountInput(value))
    }

    fun clearSplits() { _splits.value = emptyMap() }

    fun changeFrequency(value: String?) {
        _frequency.value = value
        if (value != null) _makeSubscription.value = false
    }

    fun changeMakeSubscription(value: Boolean) {
        _makeSubscription.value = value
        if (value) _frequency.value = null
    }

    private val _type = MutableStateFlow(fixedType ?: TransactionType.EXPENSE)
    val type: StateFlow<String> = _type.asStateFlow()

    val wallets = application.walletRepository.observeWalletAccounts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    private val _walletId = MutableStateFlow<String?>(null)
    val walletId = _walletId.asStateFlow()
    private val _currency = MutableStateFlow("IDR")
    val currency = _currency.asStateFlow()
    private val _received = MutableStateFlow("")
    val received = _received.asStateFlow()

    fun onReceivedChange(value: String) {
        _received.value = value.take(24)
    }
    private val _targetWalletId = MutableStateFlow<String?>(null)
    val targetWalletId = _targetWalletId.asStateFlow()
    private val _adminFee = MutableStateFlow("")
    val adminFee = _adminFee.asStateFlow()

    fun selectTargetWallet(id: String) {
        if (_targetWalletId.value != id) _received.value = ""
        _targetWalletId.value = id
    }

    fun onAdminFeeChange(value: String) {
        _adminFee.value = if (_currency.value == "IDR") formatAmountInput(value) else value.take(24)
    }

    fun selectWallet(wallet: WalletAccountEntity) {
        if (_currency.value != wallet.currencyCode) {
            _amount.value = ""
            _adminFee.value = ""
            clearSplits()
            _amountRevision.value += 1
        }
        _walletId.value = wallet.id
        _currency.value = wallet.currencyCode
    }

    private val _payment = MutableStateFlow(payment)
    val subscriptionPayment = _payment.asStateFlow()
    private val scanner = InvoiceScanner(application)
    private var invoiceRate: Pair<String, String>? = null
    private val _scanning = MutableStateFlow(false)
    val scanning = _scanning.asStateFlow()
    private val _review = MutableStateFlow<InvoiceReviewState?>(null)
    internal val review = _review.asStateFlow()
    private val _amountRevision = MutableStateFlow(0)
    internal val amountRevision = _amountRevision.asStateFlow()
    private val capturedFiles = mutableListOf<File>()

    internal fun scanInvoice(uri: Uri, pdf: Boolean, capture: File? = null) {
        if (_scanning.value || _isBusy.value) return
        capture?.let { capturedFiles += it }
        viewModelScope.launch {
            _scanning.value = true
            _error.value = null
            try {
                val fields = scanner.scan(uri, pdf)
                val merchant = fields.merchant.orEmpty().trim()
                val match = if (merchant.length >= 3 && transactionId == null && _payment.value == null) {
                    repository.subscriptionRepository.observeSubscriptions().first().firstOrNull {
                        it.isActive && (it.name.contains(merchant, ignoreCase = true) ||
                            merchant.contains(it.name, ignoreCase = true) ||
                            (merchant.contains("OpenAI", ignoreCase = true) && it.name.contains("ChatGPT", ignoreCase = true)) ||
                            (merchant.contains("Anthropic", ignoreCase = true) && it.name.contains("Claude", ignoreCase = true)))
                    }
                } else null
                val savedRate = application.walletRepository.getRate(fields.currency)
                _review.value = InvoiceReviewState(uri, pdf, fields, match, savedRate)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                _error.value = "Dokumen belum dapat dipindai. Anda dapat mengisi transaksi secara manual."
            } finally {
                _scanning.value = false
            }
        }
    }

    internal fun applyBillingRate(input: String) {
        val billing = prefill ?: return
        if (_currency.value != "IDR" || billing.currency == "IDR") return
        val rate = parseRate(input) ?: return
        val original = billing.amountRupiah ?: return
        val converted = runCatching { toRupiah(original, billing.currency, rate) }.getOrNull()
            ?.takeIf { it > 0 } ?: return
        invoiceRate = billing.currency to rate.toPlainString()
        onAmountChange(converted.toString())
        _amountRevision.value += 1
    }

    internal fun scanSharedInvoice(uri: Uri, pdf: Boolean) = scanInvoice(uri, pdf)

    internal fun dismissInvoice() {
        _review.value = null
    }

    internal fun applyInvoice(amount: Long?, markPaid: Boolean, rate: String?) {
        val review = _review.value ?: return
        val fields = review.fields
        val match = review.match.takeIf { markPaid }
        if (match != null) {
            _payment.value = SubscriptionPaymentContext(match.id, match.nextDueDate)
            _type.value = TransactionType.EXPENSE
            _categoryId.value = match.categoryId
        }
        (match?.name ?: fields.merchant)?.let(::onTitleChange)
        if (!rate.isNullOrBlank() && fields.currency != "IDR") invoiceRate = fields.currency to rate
        val wallet = wallets.value.firstOrNull { it.currencyCode == fields.currency && it.id == _walletId.value }
            ?: wallets.value.firstOrNull { it.currencyCode == fields.currency }
        val original = fields.amount?.takeIf { wallet != null && fields.currency != "IDR" }?.let {
            parseMinorUnits(it.toPlainString(), fields.currency)
        }
        if (original != null && wallet != null) {
            selectWallet(wallet)
            onAmountChange(inputMoney(original, wallet.currencyCode))
            _amountRevision.value += 1
        } else if (amount != null && _currency.value != "IDR") {
            wallets.value.firstOrNull { it.currencyCode == "IDR" }?.let(::selectWallet)
            onAmountChange(amount.toString())
            _amountRevision.value += 1
        } else if (amount != null) {
            onAmountChange(amount.toString())
            _amountRevision.value += 1
        }
        fields.date?.let { _date.value = formatDateInput(it.toString()) }
        if (fields.currency != "IDR" && fields.amount != null) {
            val original = "${fields.currency} ${fields.amount.toPlainString()}"
            val details = if (rate.isNullOrBlank()) original else "$original · kurs $rate"
            _note.value = listOf(_note.value, details).filter(String::isNotBlank).joinToString("\n")
        }
        if (review.pdf) addStagedPdf(review.source.toString()) else addStagedPhotos(listOf(review.source.toString()))
        dismissInvoice()
    }

    override fun onCleared() {
        val files = capturedFiles.toList()
        // This cleanup outlives the cancelled ViewModel jobs.
        kotlinx.coroutines.CoroutineScope(Dispatchers.IO).launch { files.forEach { it.delete() } }
    }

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

    private val _stagedPdfs = MutableStateFlow<Set<String>>(emptySet())
    val stagedPdfs = _stagedPdfs.asStateFlow()

    fun addStagedPdf(uri: String) {
        _stagedPdfs.value = _stagedPdfs.value + uri
        addStagedPhotos(listOf(uri))
    }

    private val _removedIds = MutableStateFlow<Set<String>>(emptySet())
    val removedIds: StateFlow<Set<String>> = _removedIds.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val categories: StateFlow<List<CategoryEntity>> = _type
        .flatMapLatest { repository.observeCategories(if (it == TransactionType.TRANSFER) TransactionType.EXPENSE else it) }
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
                _walletId.value = transaction.walletId ?: HISTORY_WALLET_ID
                _currency.value = transaction.walletId?.let {
                    application.walletRepository.getWalletAccount(it)?.currencyCode
                } ?: "IDR"
                _targetWalletId.value = transaction.targetWalletId
                transaction.targetWalletId?.let { target ->
                    val targetCurrency = application.walletRepository.getWalletAccount(target)?.currencyCode ?: "IDR"
                    transaction.targetAmount?.let { _received.value = inputMoney(it, targetCurrency) }
                }
                val fee = transaction.walletAdminFee ?: transaction.adminFee
                if (fee > 0) onAdminFeeChange(inputMoney(fee, _currency.value))
                _editing.value = transaction
                _type.value = transaction.type
                onAmountChange(inputMoney(transaction.walletAmount ?: transaction.amountRupiah, _currency.value))
                _title.value = transaction.title
                _categoryId.value = transaction.categoryId
                _date.value = formatDateInput(transaction.occurredAt)
                _note.value = transaction.note ?: ""
                _existing.value = attachmentRepository.listForTransaction(id)
                _tags.value = detailsDao.tags(id).joinToString(" ") { "#${it.name}" }
                _splits.value = detailsDao.splits(id).associate { it.categoryId to formatAmountInput(it.amount.toString()) }
            }
        } else {
            viewModelScope.launch {
                val walletRepository = application.walletRepository
                val preferred = walletRepository.mostUsedWallet()
                val wallets = walletRepository.observeWalletAccounts().first()
                val selected = if (prefill?.amountRupiah != null) {
                    wallets.firstOrNull { it.currencyCode == prefill.currency && it.id == preferred }
                        ?: wallets.firstOrNull { it.currencyCode == prefill.currency }
                        ?: wallets.firstOrNull { it.currencyCode == "IDR" }
                } else wallets.firstOrNull { it.id == preferred }
                if (_walletId.value == null) selected?.let(::selectWallet)
                prefill?.amountRupiah?.let { original ->
                    val amount = if (prefill.currency == _currency.value) inputMoney(original, prefill.currency)
                    else if (_currency.value == "IDR") {
                        walletRepository.getRate(prefill.currency)?.let(::parseRate)?.let { rate ->
                            runCatching { toRupiah(original, prefill.currency, rate) }.getOrNull()?.toString()
                        }
                    } else null
                    amount?.let(::onAmountChange)
                    _amountRevision.value += 1
                }
            }
            prefill?.let { p ->
                p.title?.let { _title.value = it }
                p.categoryId?.let { _categoryId.value = it }
                _date.value = formatDateInput(p.occurredAt ?: todayIsoDate())
                p.note?.let { _note.value = it }
            }
        }
    }

    /** Jenis terkunci untuk transaksi langganan (harus pengeluaran). */
    val isTypeLocked: Boolean
        get() = fixedType != null || _editing.value?.subscriptionId != null || _editing.value?.isReconciliation == true || _payment.value != null

    fun setType(type: String) {
        if (!isTypeLocked) _type.value = type
    }

    fun onAmountChange(value: String) {
        _amount.value = if (_currency.value == "IDR") formatAmountInput(value) else value.take(24)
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
        _stagedPdfs.value = _stagedPdfs.value - uri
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
        if (_isBusy.value) return
        val walletId = _walletId.value ?: return
        if (transactionId != null && _editing.value == null) return
        // Urutan validasi sama dengan versi React Native; early return
        // memberi smart cast untuk amount/date di bawahnya.
        val currency = _currency.value
        val amount = parseMinorUnits(_amount.value, currency)
        if (amount == null || amount <= 0) {
            _error.value = "Masukkan nominal yang lebih besar dari nol."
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
        val transferring = _type.value == TransactionType.TRANSFER
        val targetWalletId = _targetWalletId.value.takeIf { transferring }
        if (transferring && (targetWalletId == null || targetWalletId == walletId)) {
            _error.value = "Pilih dompet tujuan yang berbeda."
            return
        }
        val targetCurrency = wallets.value.firstOrNull { it.id == targetWalletId }?.currencyCode
        val receivedAmount = if (transferring && targetCurrency != null && targetCurrency != currency) {
            parseMinorUnits(_received.value, targetCurrency)?.takeIf { it > 0 } ?: run {
                _error.value = "Masukkan nominal yang diterima di dompet tujuan."
                return
            }
        } else null
        val fee = if (transferring && _adminFee.value.isNotBlank()) {
            parseMinorUnits(_adminFee.value, currency)?.takeIf { it >= 0 } ?: run {
                _error.value = "Biaya admin tidak valid."
                return
            }
        } else 0L
        val date = parseDateInput(_date.value)
        if (date == null) {
            _error.value = "Tanggal harus valid dengan format DD/MM/YYYY."
            return
        }

        val editing = _editing.value
        val targetId = editing?.id ?: createId("transaction")
        val type = _type.value
        val note = _note.value.trim().ifEmpty { null }
        val tagEntities = _tags.value.split(Regex("[\\s,]+"))
            .map { it.trimStart('#') }
            .filter(String::isNotBlank)
            .map { it.take(30) }
            .distinctBy { it.lowercase(Locale.ROOT) }
            .map { TagEntity(it.lowercase(Locale.ROOT), it) }
        val splitValues = _splits.value.filterValues(String::isNotBlank).takeIf { type == TransactionType.EXPENSE && currency == "IDR" }.orEmpty()
        val splitEntries = splitValues.mapNotNull { (category, value) ->
            parseRupiahInput(value)?.let { TransactionSplit(targetId, category, it) }
        }
        if (splitValues.isNotEmpty() && (splitEntries.size != splitValues.size || splitEntries.size < 2 ||
                splitEntries.sumOf { it.amount.toBigInteger() } != amount.toBigInteger())) {
            _error.value = "Isi minimal dua kategori dan samakan total pembagian dengan nominal transaksi."
            return
        }
        val recurrence = _frequency.value.takeIf { editing == null && payment == null && type != TransactionType.TRANSFER }
        val enabledSubscription = _makeSubscription.value && type == TransactionType.EXPENSE && editing == null && payment == null
        val appliedRate = invoiceRate
        val sourceLoan = _sourceLoanId.value.takeIf { type == TransactionType.EXPENSE }
        val payment = _payment.value
        val pendingFiles = _stagedUris.value
        val pdfFiles = _stagedPdfs.value
        val removed = _existing.value.filter { it.id in _removedIds.value }
        viewModelScope.launch {
            _error.value = null
            _isBusy.value = true
            val prepared = mutableListOf<AttachmentEntity>()
            try {
                pendingFiles.forEach { uri -> prepared += attachmentRepository.prepareFromUri(targetId, uri, isPdf = uri in pdfFiles) }
                application.database.withTransaction {
                    invoiceRate?.let { (code, rate) -> application.walletRepository.rememberRate(code, rate) }
                    when {
                        editing != null -> repository.updateTransaction(
                            id = targetId, type = type, amount = amount, title = title, categoryId = categoryId,
                            occurredAt = date, note = note, walletId = walletId, targetWalletId = targetWalletId,
                            adminFee = fee, receivedAmount = receivedAmount,
                        )

                        payment != null -> repository.subscriptionRepository.recordSubscriptionPayment(
                            subscriptionId = payment.subscriptionId, amount = amount, paidAt = date,
                            billingDueDate = payment.billingDueDate, title = title, categoryId = categoryId,
                            note = note, walletId = walletId, transactionId = targetId,
                        )

                        else -> repository.insertTransaction(
                            transactionId = targetId, type = type, amount = amount, title = title,
                            categoryId = categoryId, occurredAt = date, note = note, loanId = sourceLoan,
                            walletId = walletId, targetWalletId = targetWalletId, adminFee = fee, receivedAmount = receivedAmount,
                        )
                    }
                    detailsDao.replaceDetails(targetId, splitEntries, tagEntities)
                    recurrence?.let { frequency ->
                        detailsDao.saveRecurring(
                            RecurringTemplate(
                                id = createId("schedule"), title = title, type = type, amount = amount,
                                categoryId = categoryId, walletId = walletId, frequency = frequency,
                                nextExecutionDate = nextOccurrence(LocalDate.parse(date), frequency).toString(),
                                isActive = true,
                            ),
                        )
                    }
                    if (enabledSubscription) {
                        val subscriptionError = repository.subscriptionRepository.saveSubscription(
                            null,
                            SubscriptionInput(
                                name = title, amountRupiah = amount, categoryId = categoryId, cycle = "monthly",
                                nextDueDate = LocalDate.parse(date).plusMonths(1).toString(), note = note,
                            ),
                        )
                        require(subscriptionError == null) { subscriptionError.orEmpty() }
                    }
                    prepared.forEach { attachmentRepository.savePrepared(it) }
                    removed.forEach { application.database.attachmentDao().deleteById(it.id) }
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                attachmentRepository.discardFiles(prepared)
                _error.value = error.message ?: "Transaksi belum tersimpan."
                _isBusy.value = false
                return@launch
            }
            attachmentRepository.discardFiles(removed)
            if (recurrence != null) RecurringWorker.schedule(application)
            refreshBalanceWidget()
            _isBusy.value = false
            onSaved()
        }
    }

    fun delete() {
        val editing = _editing.value ?: return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                repository.deleteTransaction(editing.id)
                refreshBalanceWidget()
                onSaved()
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                _error.value = "Transaksi belum dapat dihapus."
            } finally {
                _isBusy.value = false
            }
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
