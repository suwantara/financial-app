package id.pribadi.keuanganv2.ui.loans

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.pribadi.keuanganv2.data.InterestPeriod
import id.pribadi.keuanganv2.data.LoanType
import id.pribadi.keuanganv2.data.calculateLoan
import id.pribadi.keuanganv2.ui.components.SettingsSubHeader
import id.pribadi.keuanganv2.ui.components.rememberMaskedField
import id.pribadi.keuanganv2.ui.theme.FinanceColors
import id.pribadi.keuanganv2.util.formatAmountInput
import id.pribadi.keuanganv2.util.formatRupiah
import id.pribadi.keuanganv2.util.formatRupiahCompact
import id.pribadi.keuanganv2.util.parseRupiahInput

/**
 * Form pinjaman: jenis (hutang/piutang), pihak, pokok, bunga flat, tenor,
 * dan cicilan per bulan dengan saran otomatis dari bunga.
 */
@Composable
fun LoanFormScreen(
    loanId: String?,
    onBack: () -> Unit,
    viewModel: LoanFormViewModel,
) {
    val state by viewModel.uiState.collectAsState()
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val calculation = calculateLoan(
        parseRupiahInput(state.principal) ?: 0L,
        state.interestRate.toDoubleOrNull() ?: 0.0,
        state.tenor.toIntOrNull() ?: 0,
        state.interestPeriod,
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        SettingsSubHeader(
            title = if (state.isEditing) "Ubah pinjaman" else "Pinjaman baru",
            onBack = onBack,
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Jenis",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TypeSegment(
                    label = "Utang",
                    hint = "Saya berutang",
                    selected = state.type == LoanType.HUTANG,
                    modifier = Modifier.weight(1f),
                ) { viewModel.onTypeChange(LoanType.HUTANG) }
                TypeSegment(
                    label = "Piutang",
                    hint = "Diberikan ke orang lain",
                    selected = state.type == LoanType.PIUTANG,
                    modifier = Modifier.weight(1f),
                ) { viewModel.onTypeChange(LoanType.PIUTANG) }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Nama pinjaman",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            OutlinedTextField(
                value = state.name,
                onValueChange = viewModel::onNameChange,
                singleLine = true,
                placeholder = {
                    Text(
                        "Contoh: Kredit motor, Pinjaman renovasi",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Pihak",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            OutlinedTextField(
                value = state.counterparty,
                onValueChange = viewModel::onCounterpartyChange,
                singleLine = true,
                placeholder = {
                    Text("Contoh: Bank Andalan, Andi", color = MaterialTheme.colorScheme.onSurfaceVariant)
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Pokok pinjaman",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            val (principalField, onPrincipalField) = rememberMaskedField(
                value = state.principal,
                onValueChange = viewModel::onPrincipalChange,
                mask = { formatAmountInput(it) },
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(16.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Rp",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = FinanceColors.Accent,
                )
                androidx.compose.foundation.text.BasicTextField(
                    value = principalField,
                    onValueChange = onPrincipalField,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    ),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.weight(1f),
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Bunga per periode",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TypeSegment(
                    label = "Per tahun",
                    hint = "Pinjaman bank",
                    selected = state.interestPeriod == InterestPeriod.YEAR,
                    modifier = Modifier.weight(1f),
                ) { viewModel.onInterestPeriodChange(InterestPeriod.YEAR) }
                TypeSegment(
                    label = "Per bulan",
                    hint = "Pinjaman online",
                    selected = state.interestPeriod == InterestPeriod.MONTH,
                    modifier = Modifier.weight(1f),
                ) { viewModel.onInterestPeriodChange(InterestPeriod.MONTH) }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = if (state.interestPeriod == InterestPeriod.MONTH) "Bunga / bulan" else "Bunga / tahun",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                OutlinedTextField(
                    value = state.interestRate,
                    onValueChange = viewModel::onInterestRateChange,
                    singleLine = true,
                    suffix = { Text("%") },
                    placeholder = {
                        Text("0 = tanpa bunga", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    },
                    shape = RoundedCornerShape(12.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = "Tenor",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                OutlinedTextField(
                    value = state.tenor,
                    onValueChange = viewModel::onTenorChange,
                    singleLine = true,
                    suffix = { Text("bln") },
                    placeholder = {
                        Text("mis. 24", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    },
                    shape = RoundedCornerShape(12.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        if (calculation.totalRupiah > 0) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "Estimasi bunga flat: ${formatRupiah(calculation.totalInterestRupiah)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "Total kewajiban: ${formatRupiahCompact(calculation.totalRupiah)}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Cicilan per bulan",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "Hitung dari bunga",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = FinanceColors.Accent,
                    modifier = Modifier.clickable { viewModel.suggestInstallment() },
                )
            }
            val (installmentField, onInstallmentField) = rememberMaskedField(
                value = state.installment,
                onValueChange = viewModel::onInstallmentChange,
                mask = { formatAmountInput(it) },
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(16.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Rp",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = FinanceColors.Accent,
                )
                androidx.compose.foundation.text.BasicTextField(
                    value = installmentField,
                    onValueChange = onInstallmentField,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    ),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.weight(1f),
                )
            }
            Text(
                text = "Ketuk \"Hitung dari bunga\" untuk mengisi otomatis dari pokok, bunga, dan tenor.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Tanggal mulai",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            OutlinedTextField(
                value = state.startedAt,
                onValueChange = viewModel::onStartedAtChange,
                singleLine = true,
                placeholder = {
                    Text("DD/MM/YYYY", color = MaterialTheme.colorScheme.onSurfaceVariant)
                },
                shape = RoundedCornerShape(12.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (!state.isEditing) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Catat pencairan dana",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = if (state.type == LoanType.HUTANG) {
                            "Uang masuk ${formatRupiah(parseRupiahInput(state.principal) ?: 0L)} menambah saldo dompet"
                        } else {
                            "Uang keluar ${formatRupiah(parseRupiahInput(state.principal) ?: 0L)} mengurangi saldo dompet"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                androidx.compose.material3.Switch(
                    checked = state.recordDisbursement,
                    onCheckedChange = viewModel::onRecordDisbursementChange,
                    colors = androidx.compose.material3.SwitchDefaults.colors(
                        checkedTrackColor = FinanceColors.AccentFill,
                        checkedThumbColor = FinanceColors.OnAccentFill,
                    ),
                )
            }
        }

        state.error?.let { message ->
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
        }

        if (state.isEditing) {
            OutlinedButton(
                onClick = { showDeleteConfirm = true },
                shape = RoundedCornerShape(12.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, FinanceColors.Negative.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
            ) {
                Text("Hapus pinjaman", fontWeight = FontWeight.Bold, color = FinanceColors.Negative)
            }
        }

        Button(
            onClick = viewModel::save,
            enabled = !state.isBusy,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = FinanceColors.AccentFill,
                contentColor = FinanceColors.OnAccentFill,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
        ) {
            if (state.isBusy) {
                CircularProgressIndicator(
                    color = FinanceColors.OnAccent,
                    modifier = Modifier.height(20.dp),
                )
            } else {
                Text("Simpan pinjaman", fontWeight = FontWeight.Bold)
            }
        }

        if (showDeleteConfirm) {
            androidx.compose.material3.AlertDialog(
                onDismissRequest = { showDeleteConfirm = false },
                title = { Text("Hapus ${state.name.ifEmpty { "pinjaman" }}?") },
                text = {
                    Text("Pinjaman dihapus dari daftar. Transaksi cicilan yang sudah direkam tetap menjadi riwayat arus kas.")
                },
                confirmButton = {
                    androidx.compose.material3.TextButton(onClick = {
                        showDeleteConfirm = false
                        viewModel.delete()
                    }) {
                        Text("Hapus", color = FinanceColors.Negative, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    androidx.compose.material3.TextButton(onClick = { showDeleteConfirm = false }) {
                        Text("Batal")
                    }
                },
            )
        }
    }
}

@Composable
private fun TypeSegment(
    label: String,
    hint: String,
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
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            color = if (selected) FinanceColors.Accent else MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = hint,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
