package id.pribadi.keuanganv2.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import androidx.lifecycle.viewmodel.compose.viewModel
import id.pribadi.keuanganv2.KeuanganApplication
import id.pribadi.keuanganv2.data.local.entity.CategoryEntity
import id.pribadi.keuanganv2.ui.components.SettingsSubHeader
import id.pribadi.keuanganv2.ui.theme.FinanceColors
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import androidx.compose.foundation.border

/**
 * Manajer kategori: tambah/ubah/hapus per jenis (pengeluaran/pemasukan),
 * dengan proteksi duplikat nama dan kategori yang dipakai transaksi.
 */
@Composable
fun CategorySettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val app = context.applicationContext as KeuanganApplication
    val repository = app.repository
    val scope = rememberCoroutineScope()

    var type by remember { mutableStateOf("expense") }
    var newName by remember { mutableStateOf("") }
    var editingId by remember { mutableStateOf<String?>(null) }
    var editingName by remember { mutableStateOf("") }
    var categories by remember { mutableStateOf<List<CategoryEntity>>(emptyList()) }
    var message by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(type, message) {
        categories = repository.observeCategories(type).first()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        SettingsSubHeader(title = "Kategori", onBack = onBack)

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Jenis",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TypeSegment(
                    label = "Pengeluaran",
                    selected = type == "expense",
                    modifier = Modifier.weight(1f),
                ) { type = "expense" }
                TypeSegment(
                    label = "Pemasukan",
                    selected = type == "income",
                    modifier = Modifier.weight(1f),
                ) { type = "income" }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Tambah kategori",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    singleLine = true,
                    placeholder = {
                        Text(
                            text = "Kategori pengeluaran baru",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f),
                )
                Button(
                    onClick = {
                        scope.launch {
                            message = repository.createCategory(newName, type)
                            if (message == null) {
                                newName = ""
                                message = "Kategori ditambahkan."
                            }
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = FinanceColors.AccentFill,
                        contentColor = FinanceColors.OnAccentFill,
                    ),
                    modifier = Modifier.height(48.dp),
                ) {
                    Text("Tambah", fontWeight = FontWeight.Bold)
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "DAFTAR KATEGORI",
                style = MaterialTheme.typography.labelSmall,
                letterSpacing = 1.4.sp,
                color = FinanceColors.Muted,
                modifier = Modifier.padding(top = 8.dp),
            )
            categories.forEach { category ->
                val editing = editingId == category.id
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (editing) {
                            OutlinedTextField(
                                value = editingName,
                                onValueChange = { editingName = it },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(onClick = {
                                scope.launch {
                                    message = repository.renameCategory(category.id, editingName)
                                    if (message == null) editingId = null
                                }
                            }) {
                                Text("Simpan", fontWeight = FontWeight.Bold, color = FinanceColors.Accent)
                            }
                            TextButton(onClick = { editingId = null }) {
                                Text("Batal")
                            }
                        } else {
                            Text(
                                text = category.name,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(onClick = {
                                editingId = category.id
                                editingName = category.name
                            }) {
                                Text("Ubah", fontWeight = FontWeight.Bold, color = FinanceColors.Accent)
                            }
                            TextButton(onClick = {
                                scope.launch { message = repository.deleteCategory(category.id) }
                            }) {
                                Text("Hapus", fontWeight = FontWeight.Bold, color = FinanceColors.Negative)
                            }
                        }
                    }
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant,
                        modifier = Modifier,
                    )
                }
            }

            message?.let { message ->
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = FinanceColors.Accent,
                )
            }
        }
    }
}

@Composable
private fun TypeSegment(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onSelect: () -> Unit,
) {
    Column(
        modifier = modifier
            .clickable(onClick = onSelect)
            .background(
                if (selected) FinanceColors.AccentSoft else MaterialTheme.colorScheme.surface,
                RoundedCornerShape(12.dp),
            )
            .border(
                1.dp,
                if (selected) FinanceColors.Accent else MaterialTheme.colorScheme.outline,
                RoundedCornerShape(12.dp),
            )
            .padding(vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            color = if (selected) FinanceColors.Accent else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
