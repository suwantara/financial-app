package id.pribadi.keuanganv2.ui.backup

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import id.pribadi.keuanganv2.KeuanganApplication
import id.pribadi.keuanganv2.backup.BackupMetadata
import id.pribadi.keuanganv2.backup.BackupRepository
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class BackupUiState(
    val isExporting: Boolean = false,
    val exportMessage: String? = null,
    val exportError: String? = null,
    val pickedFileName: String? = null,
    val isInspecting: Boolean = false,
    val inspection: BackupMetadata? = null,
    val inspectError: String? = null,
    val isRestoring: Boolean = false,
    val restoreMessage: String? = null,
    val restoreError: String? = null,
)

class BackupViewModel(private val application: KeuanganApplication) : ViewModel() {

    private val repository = application.backupRepository

    private val _uiState = MutableStateFlow(BackupUiState())
    val uiState: StateFlow<BackupUiState> = _uiState.asStateFlow()

    fun export(passphrase: String, confirm: String) {
        if (_uiState.value.isExporting) return
        if (passphrase.trim().length < 12) {
            _uiState.value = _uiState.value.copy(exportError = "Kata sandi cadangan minimal 12 karakter.")
            return
        }
        if (passphrase != confirm) {
            _uiState.value = _uiState.value.copy(exportError = "Konfirmasi kata sandi belum cocok.")
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isExporting = true, exportError = null, exportMessage = null)
            try {
                val file = repository.exportBackup(passphrase)
                val location = withContext(Dispatchers.IO) { saveToDownloads(file) }
                _uiState.value = _uiState.value.copy(
                    isExporting = false,
                    exportMessage = "Cadangan tersimpan di Download/KeuanganPribadi/$location",
                )
            } catch (error: Exception) {
                _uiState.value = _uiState.value.copy(isExporting = false, exportError = error.message ?: "Cadangan gagal dibuat.")
            }
        }
    }

    /** API 29+: menulis ke Downloads tanpa izin storage. */
    private suspend fun saveToDownloads(file: File): String = withContext(Dispatchers.IO) {
        val displayName = "keuangan-pribadi-${System.currentTimeMillis()}.kfb"
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
            put(MediaStore.MediaColumns.MIME_TYPE, "application/octet-stream")
            put(MediaStore.MediaColumns.RELATIVE_PATH, "Download/KeuanganPribadi")
        }
        val outputUri = application.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            ?: throw Exception("Tidak dapat membuat file di Downloads.")
        application.contentResolver.openOutputStream(outputUri)?.use { output ->
            file.inputStream().use { input -> input.copyTo(output) }
        } ?: throw Exception("Tidak dapat menulis file cadangan.")
        displayName
    }

    fun onFilePicked(uri: Uri, displayName: String?) {
        _uiState.value = _uiState.value.copy(
            inspection = null,
            inspectError = null,
            restoreMessage = null,
            restoreError = null,
            pickedFileName = displayName ?: "cadangan terpilih",
        )
        pickedUri = uri
    }

    private var pickedUri: Uri? = null

    fun inspect(passphrase: String) {
        val uri = pickedUri
        if (_uiState.value.isInspecting) return
        if (uri == null) {
            _uiState.value = _uiState.value.copy(inspectError = "Pilih file cadangan terlebih dahulu.")
            return
        }
        if (passphrase.isEmpty()) {
            _uiState.value = _uiState.value.copy(inspectError = "Masukkan kata sandi cadangan.")
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isInspecting = true, inspectError = null)
            try {
                val metadata = repository.inspectBackup(uri, passphrase)
                _uiState.value = _uiState.value.copy(isInspecting = false, inspection = metadata)
            } catch (error: Exception) {
                _uiState.value = _uiState.value.copy(isInspecting = false, inspectError = error.message ?: "Cadangan tidak dapat diperiksa.")
            }
        }
    }

    fun restore(passphrase: String) {
        val uri = pickedUri
        if (_uiState.value.isRestoring) return
        if (uri == null) {
            _uiState.value = _uiState.value.copy(restoreError = "Pilih file cadangan terlebih dahulu.")
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isRestoring = true, restoreError = null, restoreMessage = null)
            try {
                val metadata = repository.restoreBackup(uri, passphrase)
                _uiState.value = _uiState.value.copy(
                    isRestoring = false,
                    restoreMessage = "Pemulihan selesai: ${metadata.transactionCount} transaksi, " +
                        "${metadata.subscriptionCount} langganan, ${metadata.attachmentCount} foto.",
                )
            } catch (error: Exception) {
                _uiState.value = _uiState.value.copy(isRestoring = false, restoreError = error.message ?: "Pemulihan gagal.")
            }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY]
                    as KeuanganApplication
                BackupViewModel(app)
            }
        }
    }
}
