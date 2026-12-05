package id.pribadi.keuanganv2.ui.subscription

import androidx.compose.foundation.background
import id.pribadi.keuanganv2.data.subscriptionCycles
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.FilterChip
import id.pribadi.keuanganv2.domain.walletCurrencies
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.pribadi.keuanganv2.data.TransactionType
import id.pribadi.keuanganv2.ui.components.rememberMaskedField
import id.pribadi.keuanganv2.ui.theme.FinanceColors
import id.pribadi.keuanganv2.util.formatAmountInput
import id.pribadi.keuanganv2.util.formatDateDisplay
import id.pribadi.keuanganv2.util.formatDateTyping

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SubscriptionFormScreen(
    subscriptionId: String?,
    onSaved: () -> Unit,
    viewModel: SubscriptionFormViewModel,
    onBack: (() -> Unit)? = null,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                onBack?.let { back ->
                    IconButton(onClick = back) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Kembali",
                            tint = FinanceColors.Ink,
                        )
                    }
                }
                Text(
                    text = if (state.isEditing) "Ubah langganan" else "Langganan baru",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    letterSpacing = (-0.3).sp,
                )
            }
            Text(
                text = "Nominal dan tanggal tagihan akan diingat aplikasi.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Nama layanan",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            OutlinedTextField(
                value = state.name,
                onValueChange = viewModel::onNameChange,
                singleLine = true,
                placeholder = {
                    Text("Contoh: Internet rumah", color = MaterialTheme.colorScheme.onSurfaceVariant)
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            walletCurrencies.forEach { code ->
                FilterChip(state.currency == code, { viewModel.onCurrencyChange(code) }, label = { Text(code) })
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Nominal per pembayaran",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            val (amountField, onAmountFieldChange) = rememberMaskedField(
                value = state.amount,
                onValueChange = viewModel::onAmountChange,
                mask = { if (state.currency == "IDR") formatAmountInput(it) else it },
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(16.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
            ) {
                Text(
                    text = if (state.currency == "IDR") "Rp" else state.currency,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = FinanceColors.Accent,
                )
                androidx.compose.foundation.text.BasicTextField(
                    value = amountField,
                    onValueChange = onAmountFieldChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    ),
                    keyboardOptions = KeyboardOptions(keyboardType = if (state.currency == "IDR") KeyboardType.Number else KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Siklus pembayaran",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            subscriptionCycles.entries.chunked(2).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { (cycle, label) ->
                        CycleButton(label, state.cycle == cycle, Modifier.weight(1f)) {
                            viewModel.onCycleChange(cycle)
                        }
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Kategori pengeluaran",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (state.categories.isEmpty()) {
                Text(
                    text = "Belum ada kategori pengeluaran.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.categories.forEach { category ->
                        val selected = category.id == state.categoryId
                        Text(
                            text = category.name,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                            color = if (selected) FinanceColors.Accent else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .clickable { viewModel.onCategoryChange(category.id) }
                                .background(
                                    if (selected) FinanceColors.AccentSoft else MaterialTheme.colorScheme.surface,
                                    RoundedCornerShape(16.dp),
                                )
                                .border(
                                    1.dp,
                                    if (selected) FinanceColors.Accent else MaterialTheme.colorScheme.outline,
                                    RoundedCornerShape(16.dp),
                                )
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                        )
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Tanggal tagihan berikutnya",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            val (dueDateField, onDueDateFieldChange) = rememberMaskedField(
                value = state.nextDueDate,
                onValueChange = viewModel::onNextDueDateChange,
                mask = { formatDateTyping(formatDateDisplay(it)) },
            )
            OutlinedTextField(
                value = dueDateField,
                onValueChange = onDueDateFieldChange,
                singleLine = true,
                placeholder = {
                    Text("DD/MM/YYYY", color = MaterialTheme.colorScheme.onSurfaceVariant)
                },
                shape = RoundedCornerShape(12.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                modifier = Modifier.fillMaxWidth(),
            )
            if (state.isEditing) {
                Text(
                    text = "Tanggal berjalan: ${formatDateDisplay(state.loadedNextDueDate ?: "")}.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Catatan (opsional)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            OutlinedTextField(
                value = state.note,
                onValueChange = viewModel::onNoteChange,
                placeholder = {
                    Text("Tambahkan detail jika diperlukan", color = MaterialTheme.colorScheme.onSurfaceVariant)
                },
                minLines = 3,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        OutlinedTextField(
            value = state.paymentUrl,
            onValueChange = viewModel::onPaymentUrlChange,
            label = { Text("Tautan pembayaran (opsional)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
            modifier = Modifier.fillMaxWidth(),
        )

        state.error?.let { message ->
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 12.dp)) {
            OutlinedButton(
                onClick = onSaved,
                enabled = !state.isBusy,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.height(48.dp),
            ) {
                Text("Batal", fontWeight = FontWeight.Bold)
            }
            Button(
                onClick = viewModel::save,
                enabled = !state.isBusy,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = FinanceColors.AccentFill,
                    contentColor = FinanceColors.OnAccentFill,
                ),
                modifier = Modifier.weight(1f).height(48.dp),
            ) {
                if (state.isBusy) {
                    CircularProgressIndicator(
                        color = FinanceColors.OnAccent,
                        modifier = Modifier.height(20.dp),
                    )
                } else {
                    Text("Simpan langganan", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun CycleButton(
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
