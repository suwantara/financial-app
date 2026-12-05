package id.pribadi.keuanganv2.ui.backup

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import id.pribadi.keuanganv2.ui.theme.FinanceColors

@Composable
fun BackupScreen(viewModel: BackupViewModel, onBack: () -> Unit = {}) {
    val state by viewModel.uiState.collectAsState()
    var exportPassphrase by remember { mutableStateOf("") }
    var exportConfirm by remember { mutableStateOf("") }
    var restorePassphrase by remember { mutableStateOf("") }
    var showRestoreDialog by remember { mutableStateOf(false) }

    // Tidak memakai verticalScroll sendiri: layar ini tertanam di Pengaturan
    // yang sudah scrollable: nested scroll sama arah = crash constraint.
    Column(
        modifier = Modifier
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Cadangan & pemulihan.",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                letterSpacing = (-0.3).sp,
            )
            Text(
                text = "File cadangan terenkripsi mencakup transaksi, kategori, langganan, dan foto.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        BackupCard(title = "Buat cadangan") {
            Text(
                text = "Simpan kata sandi secara terpisah. Aplikasi tidak menyimpan atau bisa memulihkannya.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            PassphraseField(
                value = exportPassphrase,
                onValueChange = { exportPassphrase = it },
                label = "Kata sandi, minimal 12 karakter",
                enabled = !state.isExporting,
            )
            PassphraseField(
                value = exportConfirm,
                onValueChange = { exportConfirm = it },
                label = "Ulangi kata sandi",
                enabled = !state.isExporting,
            )
            Button(
                onClick = { viewModel.export(exportPassphrase, exportConfirm) },
                enabled = !state.isExporting,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = FinanceColors.AccentFill,
                    contentColor = FinanceColors.OnAccentFill,
                ),
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
                if (state.isExporting) {
                    CircularProgressIndicator(
                        color = FinanceColors.OnAccent,
                        modifier = Modifier.height(20.dp),
                    )
                } else {
                    Text("Buat & simpan cadangan", fontWeight = FontWeight.Bold)
                }
            }
            state.exportMessage?.let { message ->
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = FinanceColors.Accent,
                )
            }
            state.exportError?.let { message ->
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }

        BackupCard(title = "Pulihkan cadangan") {
            Text(
                text = "Pilih file .kfb, masukkan kata sandinya, lalu periksa isinya sebelum data diganti.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FilePickerRow(
                pickedName = state.pickedFileName,
                onPicked = viewModel::onFilePicked,
            )
            PassphraseField(
                value = restorePassphrase,
                onValueChange = { restorePassphrase = it },
                label = "Kata sandi cadangan",
                enabled = !state.isRestoring,
            )
            OutlinedButton(
                onClick = { viewModel.inspect(restorePassphrase) },
                enabled = !state.isInspecting && !state.isRestoring && state.pickedFileName != null,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
                if (state.isInspecting) {
                    CircularProgressIndicator(modifier = Modifier.height(20.dp))
                } else {
                    Text("Periksa isi cadangan", fontWeight = FontWeight.Bold)
                }
            }

            state.inspection?.let { metadata ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(FinanceColors.AccentSoft, RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "Cadangan valid",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = FinanceColors.Accent,
                    )
                    Text(
                        text = "Dibuat ${metadata.createdAt}.",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "${metadata.transactionCount} transaksi · ${metadata.subscriptionCount} langganan · " +
                            "${metadata.attachmentCount} foto · ${metadata.walletCount} rekening.",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Button(
                    onClick = { showRestoreDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = FinanceColors.Negative,
                        contentColor = FinanceColors.OnAccentFill,
                    ),
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) {
                    Text("Pulihkan dan ganti data", fontWeight = FontWeight.Bold)
                }
            }
            state.inspectError?.let { message ->
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            state.restoreMessage?.let { message ->
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = FinanceColors.Accent,
                )
            }
            state.restoreError?.let { message ->
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }

        if (state.isRestoring) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = androidx.compose.material3.CardDefaults.cardColors(containerColor = FinanceColors.Surface),
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    CircularProgressIndicator(color = FinanceColors.Accent)
                    Text(
                        text = "Memulihkan data",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Jangan tutup aplikasi sampai proses selesai.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }

    if (showRestoreDialog) {
        AlertDialog(
            onDismissRequest = { showRestoreDialog = false },
            title = { Text("Ganti data di perangkat ini?") },
            text = {
                Text(
                    text = "Seluruh transaksi, kategori, langganan, dan foto akan diganti dengan isi " +
                        "cadangan${state.pickedFileName?.let { " \"$it\"" } ?: ""}. " +
                        "Rekening dompet dan anggaran tidak ikut berubah. Tindakan ini tidak dapat dibatalkan.",
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showRestoreDialog = false
                    viewModel.restore(restorePassphrase)
                }) {
                    Text("Pulihkan", color = FinanceColors.Negative, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRestoreDialog = false }) {
                    Text("Batal")
                }
            },
        )
    }
}

@Composable
fun BackupCard(title: String, content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(20.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        content()
    }
}

@Composable
private fun PassphraseField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    enabled: Boolean,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        enabled = enabled,
        label = { Text(label) },
        visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun FilePickerRow(pickedName: String?, onPicked: (android.net.Uri, String?) -> Unit) {
    val launcher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.GetContent(),
    ) { uri ->
        if (uri != null) onPicked(uri, null)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                launcher.launch("*/*")
            }
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp))
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = Icons.Filled.FolderOpen,
            contentDescription = null,
            tint = FinanceColors.Accent,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = pickedName ?: "Pilih file cadangan (.kfb)",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
            maxLines = 1,
        )
    }
}
