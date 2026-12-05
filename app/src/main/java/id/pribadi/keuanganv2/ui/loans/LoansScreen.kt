package id.pribadi.keuanganv2.ui.loans

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.AlertDialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.pribadi.keuanganv2.data.LoanStatus
import id.pribadi.keuanganv2.data.LoanType
import id.pribadi.keuanganv2.data.local.entity.LoanEntity
import id.pribadi.keuanganv2.ui.theme.FinanceColors
import id.pribadi.keuanganv2.util.formatRupiah
import id.pribadi.keuanganv2.util.formatRupiahCompact

/**
 * Daftar hutang & piutang: ringkasan sisa kewajiban per jenis, filter,
 * dan kartu pinjaman dengan progres cicilan serta tombol bayar.
 */
@Composable
fun LoansScreen(
    onCreate: () -> Unit,
    onEdit: (String) -> Unit,
    viewModel: LoansViewModel,
    onBack: (() -> Unit)? = null,
) {
    val state by viewModel.uiState.collectAsState()

    val activeLoans = state.loans.filter { it.status == LoanStatus.ACTIVE }
    val hutangSisa = activeLoans
        .filter { it.type == LoanType.HUTANG }
        .sumOf { it.outstandingRupiah() }
    val piutangSisa = activeLoans
        .filter { it.type == LoanType.PIUTANG }
        .sumOf { it.outstandingRupiah() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                    text = "Utang & piutang",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    letterSpacing = (-0.3).sp,
                )
            }
            Text(
                text = "Catat pinjaman dengan tenor dan bunga. Cicilan yang direkam ikut masuk ke arus kas bulan berjalan.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SummaryCard(
                label = "Utang",
                hint = "Saya harus membayar",
                amountRupiah = hutangSisa,
                amountColor = FinanceColors.Negative,
                modifier = Modifier.weight(1f),
            )
            SummaryCard(
                label = "Piutang",
                hint = "Yang harus dibayar ke saya",
                amountRupiah = piutangSisa,
                amountColor = FinanceColors.Accent,
                modifier = Modifier.weight(1f),
            )
        }

        Button(
            onClick = onCreate,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = FinanceColors.AccentFill,
                contentColor = FinanceColors.OnAccentFill,
            ),
            modifier = Modifier.height(52.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Box(modifier = Modifier.size(8.dp))
            Text("Tambah pinjaman", fontWeight = FontWeight.ExtraBold)
        }

        state.error?.let { message ->
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                "all" to "Semua",
                LoanType.HUTANG to "Utang",
                LoanType.PIUTANG to "Piutang",
            ).forEach { (value, label) ->
                FilterChipSmall(
                    label = label,
                    selected = state.filter == value,
                    modifier = Modifier.weight(1f),
                ) { viewModel.setFilter(value) }
            }
        }

        state.message?.let { message ->
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.primary,
            )
        }

        when {
            state.isLoading -> Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = FinanceColors.Accent)
            }

            state.loans.isEmpty() -> Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(20.dp))
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Belum ada pinjaman",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "Catat hutang atau piutang di sini agar tenor, bunga, dan sisa cicilannya selalu terlihat.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }

            else -> state.loans.forEach { loan ->
                LoanCard(
                    loan = loan,
                    spentFromLoan = state.spendingByLoan[loan.id] ?: 0L,
                    onPay = { viewModel.payInstallment(loan.id) },
                    onEdit = { onEdit(loan.id) },
                    onSetSettled = { settled -> viewModel.setSettled(loan.id, settled) },
                )
            }
        }
    }
}

@Composable
private fun SummaryCard(
    label: String,
    hint: String,
    amountRupiah: Long,
    amountColor: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(20.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 1.2.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = formatRupiah(amountRupiah),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.ExtraBold,
            color = amountColor,
        )
        Text(
            text = hint,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun FilterChipSmall(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onSelect: () -> Unit,
) {
    Box(
        modifier = modifier
            .clickable(onClick = onSelect)
            .background(
                if (selected) FinanceColors.AccentSoft else MaterialTheme.colorScheme.surface,
                RoundedCornerShape(12.dp),
            )
            .heightIn(min = 48.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = if (selected) FinanceColors.Accent else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun LoanCard(
    loan: LoanEntity,
    spentFromLoan: Long,
    onPay: () -> Unit,
    onEdit: () -> Unit,
    onSetSettled: (Boolean) -> Unit,
) {
    var confirmPay by remember { mutableStateOf(false) }
    val isHutang = loan.type == LoanType.HUTANG
    val isSettled = loan.status == LoanStatus.SETTLED
    // Lunas penuh: semua cicilan terekam, apa pun statusnya.
    val done = isSettled || loan.paidInstallments >= loan.tenorMonths
    val outstanding = loan.outstandingRupiah()
    val progress = if (loan.tenorMonths > 0) {
        (loan.paidInstallments.toFloat() / loan.tenorMonths).coerceIn(0f, 1f)
    } else {
        0f
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(20.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = loan.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "${if (isHutang) "UTANG" else "PIUTANG"} · ${loan.counterparty}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    color = if (isHutang) FinanceColors.Negative else FinanceColors.Accent,
                )
            }
            Text(
                text = if (isSettled) "LUNAS" else "AKTIF",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = if (isSettled) FinanceColors.Accent else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Text(
            text = "${formatRupiah(loan.monthlyInstallmentRupiah)} / bulan × ${loan.tenorMonths} bulan",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = if (loan.interestRatePercent > 0) {
                "Bunga ${loan.interestRatePercent}% / ${loan.interestPeriod} · total ${formatRupiahCompact(loan.totalRupiah)}"
            } else {
                "Tanpa bunga · total ${formatRupiahCompact(loan.totalRupiah)}"
            },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .background(FinanceColors.Line, RoundedCornerShape(4.dp)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress)
                    .height(7.dp)
                    .background(FinanceColors.Accent, RoundedCornerShape(4.dp)),
            )
        }

        Text(
            text = "Terbayar ${loan.paidInstallments.coerceAtMost(loan.tenorMonths)}/${loan.tenorMonths} cicilan" +
                if (done) " · lunas" else " · sisa ${formatRupiahCompact(outstanding)}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        if (spentFromLoan > 0) {
            Text(
                text = "Dana pinjaman terpakai: ${formatRupiahCompact(spentFromLoan)} dari ${formatRupiahCompact(loan.principalRupiah)}",
                style = MaterialTheme.typography.labelSmall,
                color = FinanceColors.Accent,
            )
        }

        when {
            done -> {
                OutlinedButton(
                    onClick = onEdit,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                ) {
                    Text("Lihat / ubah", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                }
            }
            else -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { confirmPay = true },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = FinanceColors.AccentFill,
                        contentColor = FinanceColors.OnAccentFill,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                ) {
                    Text("Rekam cicilan", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onEdit,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                ) {
                    Text("Ubah", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }
    }

    if (confirmPay) {
        AlertDialog(
            onDismissRequest = { confirmPay = false },
            title = { Text("Rekam cicilan ${formatRupiah(loan.monthlyInstallmentRupiah)}?") },
            text = {
                Text(
                    "Cicilan dicatat sebagai pengeluaran bulan ini dan sisa pinjaman berkurang satu cicilan.",
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmPay = false
                    onPay()
                }) {
                    Text("Rekam", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmPay = false }) { Text("Batal") }
            },
        )
    }
}
