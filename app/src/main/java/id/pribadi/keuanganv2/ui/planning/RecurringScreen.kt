package id.pribadi.keuanganv2.ui.planning

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import id.pribadi.keuanganv2.ui.theme.FinanceColors
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import id.pribadi.keuanganv2.KeuanganApplication
import id.pribadi.keuanganv2.data.local.entity.RecurringTemplate
import id.pribadi.keuanganv2.reminder.recurringFrequencies
import id.pribadi.keuanganv2.ui.components.SettingsSubHeader
import id.pribadi.keuanganv2.util.formatDateInput
import id.pribadi.keuanganv2.util.formatRupiah
import kotlinx.coroutines.launch

@Composable
internal fun RecurringScreen(onBack: () -> Unit, onAdd: () -> Unit = {}) {
    val app = LocalContext.current.applicationContext as KeuanganApplication
    val dao = app.database.transactionDetailsDao()
    val entries by remember(dao) { dao.observeRecurring() }.collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    var deleting by remember { mutableStateOf<RecurringTemplate?>(null) }
    LazyColumn(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { SettingsSubHeader("Transaksi berulang", onBack) }
        if (entries.isEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Belum ada jadwal berulang. Buat transaksi lalu pilih Opsi lanjutan untuk menjadwalkannya, atau mulai dari sini.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = FinanceColors.Muted,
                    )
                    Button(
                        onClick = onAdd,
                        shape = RoundedCornerShape(12.dp),
                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                            containerColor = FinanceColors.AccentFill,
                            contentColor = FinanceColors.OnAccentFill,
                        ),
                    ) { Text("Buat transaksi berulang", fontWeight = FontWeight.Bold) }
                }
            }
        }
        items(entries, key = { it.id }) { entry ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(entry.title, style = MaterialTheme.typography.titleMedium)
                    Text("${formatRupiah(entry.amount)} · ${recurringFrequencies[entry.frequency].orEmpty()}")
                    Text("Berikutnya ${formatDateInput(entry.nextExecutionDate)}", style = MaterialTheme.typography.labelMedium)
                    TextButton(onClick = { deleting = entry }) { Text("Hapus jadwal") }
                }
                Switch(entry.isActive, { active -> scope.launch { dao.setRecurringActive(entry.id, active) } })
            }
        }
    }
    deleting?.let { entry ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Hapus jadwal ${entry.title}?") },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        dao.deleteRecurring(entry.id)
                        deleting = null
                    }
                }) { Text("Hapus") }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Batal") } },
        )
    }
}
