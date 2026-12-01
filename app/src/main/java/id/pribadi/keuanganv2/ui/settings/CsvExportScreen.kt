package id.pribadi.keuanganv2.ui.settings

import android.content.ContentValues
import android.provider.MediaStore
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.pribadi.keuanganv2.KeuanganApplication
import id.pribadi.keuanganv2.ui.components.SettingsSubHeader
import id.pribadi.keuanganv2.ui.theme.FinanceColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Export seluruh transaksi ke file CSV di Download/KeuanganPribadi.
 * Format kolom mengikuti FinanceRepository.exportCsv(): pemisah titik koma
 * agar langsung terbaca rapi di Google Sheets atau Excel berbahasa Indonesia.
 */
@Composable
fun CsvExportScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val app = context.applicationContext as KeuanganApplication
    val repository = app.repository
    val scope = rememberCoroutineScope()

    var isExporting by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        SettingsSubHeader(title = "Export CSV", onBack = onBack)

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Isi file",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "Semua transaksi diexport berikut kolom tanggal, jenis, kategori, judul, nominal, dan catatan. File disimpan tanpa akun atau koneksi internet.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Button(
            onClick = {
                if (isExporting) return@Button
                isExporting = true
                message = null
                error = null
                scope.launch {
                    try {
                        val csv = repository.exportCsv()
                        val fileName = saveCsvToDownloads(app, csv)
                        val rows = csv.count { it == '\n' } - 1
                        message = "$rows transaksi tersimpan di Download/KeuanganPribadi/$fileName"
                    } catch (e: Exception) {
                        error = e.message ?: "Export gagal dijalankan."
                    } finally {
                        isExporting = false
                    }
                }
            },
            enabled = !isExporting,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = FinanceColors.Accent,
                contentColor = FinanceColors.OnAccent,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
        ) {
            if (isExporting) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = FinanceColors.OnAccent,
                )
                Text(
                    text = "Menyiapkan file...",
                    modifier = Modifier.padding(start = 10.dp),
                    fontWeight = FontWeight.Bold,
                )
            } else {
                Text("Export ke CSV", fontWeight = FontWeight.Bold)
            }
        }

        message?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        error?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

/** API 29+: menulis ke Downloads tanpa izin storage. */
private suspend fun saveCsvToDownloads(
    application: KeuanganApplication,
    csv: String,
): String = withContext(Dispatchers.IO) {
    val displayName = "transaksi-keuangan-${System.currentTimeMillis()}.csv"
    val values = ContentValues().apply {
        put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
        put(MediaStore.MediaColumns.MIME_TYPE, "text/csv")
        put(MediaStore.MediaColumns.RELATIVE_PATH, "Download/KeuanganPribadi")
    }
    val outputUri = application.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
        ?: throw Exception("Tidak dapat membuat file di Downloads.")
    application.contentResolver.openOutputStream(outputUri)?.use { output ->
        output.write(csv.toByteArray(Charsets.UTF_8))
    } ?: throw Exception("Tidak dapat menulis file CSV.")
    displayName
}
