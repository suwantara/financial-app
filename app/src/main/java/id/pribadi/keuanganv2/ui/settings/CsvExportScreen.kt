package id.pribadi.keuanganv2.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import id.pribadi.keuanganv2.KeuanganApplication
import id.pribadi.keuanganv2.ui.theme.FinanceColors
import id.pribadi.keuanganv2.report.ReportFormat
import id.pribadi.keuanganv2.report.writeReport
import id.pribadi.keuanganv2.ui.components.SettingsSubHeader
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

@Composable
fun CsvExportScreen(onBack: () -> Unit) {
    val app = LocalContext.current.applicationContext as KeuanganApplication
    val scope = rememberCoroutineScope()
    var exporting by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    var failed by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SettingsSubHeader("Ekspor laporan", onBack)
        Text("Pilih format laporan untuk disimpan ke perangkatmu.")
        ReportFormat.entries.forEach { format ->
            val picker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(format.mime)) { uri ->
                if (uri != null) {
                    exporting = true
                    failed = false
                    message = "Menyiapkan laporan…"
                    scope.launch {
                        try {
                            val rows = app.repository.reportRows()
                            withContext(Dispatchers.IO) {
                                val stream = app.contentResolver.openOutputStream(uri, "wt")
                                    ?: error("File tujuan tidak dapat dibuka.")
                                stream.use { writeReport(format, it, rows) }
                            }
                            message = "${rows.size - 1} transaksi berhasil diekspor."
                        } catch (error: CancellationException) {
                            throw error
                        } catch (_: Exception) {
                            failed = true
                            message = "Laporan belum dapat diekspor."
                        } finally {
                            exporting = false
                        }
                    }
                }
            }
            Button(
                onClick = { picker.launch("kendali-${LocalDate.now()}.${format.extension}") },
                colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                    containerColor = FinanceColors.AccentFill,
                    contentColor = FinanceColors.OnAccentFill,
                ),
                enabled = !exporting,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    when (format) {
                        ReportFormat.CSV -> "CSV (.csv)"
                        ReportFormat.EXCEL -> "Excel (.xlsx)"
                        ReportFormat.PDF -> "PDF (.pdf)"
                    },
                )
            }
        }
        if (message.isNotEmpty()) {
            Text(message, color = if (failed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface)
        }
    }
}
