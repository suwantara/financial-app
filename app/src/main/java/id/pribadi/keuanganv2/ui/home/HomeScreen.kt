package id.pribadi.keuanganv2.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import id.pribadi.keuanganv2.data.HomeUiState
import id.pribadi.keuanganv2.data.TransactionType
import id.pribadi.keuanganv2.domain.formatMoney
import id.pribadi.keuanganv2.ui.components.MonthSelector
import id.pribadi.keuanganv2.ui.components.TransactionRow
import id.pribadi.keuanganv2.ui.theme.FinanceColors
import id.pribadi.keuanganv2.util.formatRupiah
import id.pribadi.keuanganv2.util.formatTodayLine
import java.math.RoundingMode
import java.text.NumberFormat
import java.time.LocalTime
import java.util.Locale

@Composable
fun HomeScreen(
    onAddTransaction: (String) -> Unit,
    onOpenTransaction: (String) -> Unit,
    onPaySubscription: (String) -> Unit,
    onSeeAllHistory: () -> Unit = {},
    onOpenWallets: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
) {
    val viewModel: HomeViewModel = viewModel(factory = HomeViewModel.Factory)
    val state by viewModel.uiState.collectAsState()
    val period by viewModel.monthSelection.collectAsState()
    var hideBalance by rememberSaveable { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(greeting(), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text(formatTodayLine(), style = MaterialTheme.typography.bodySmall, color = FinanceColors.Muted)
                }
                IconButton(onClick = onOpenSettings) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = "Pengaturan",
                        tint = FinanceColors.Muted,
                    )
                }
            }
        }

        val error = state.error
        if (error != null) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                    TextButton(onClick = viewModel::retry) { Text("Coba lagi") }
                }
            }
        } else if (state.isLoading) {
            item {
                Box(Modifier.fillMaxWidth().height(140.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
        } else {
            item { BalanceBlock(state, hideBalance) { hideBalance = !hideBalance } }
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    MonthSelector(period.first, period.second, viewModel::moveMonth)
                }
            }
            item { DashboardActions(onAddTransaction, onOpenWallets) }
            item { RecentSection(state, hideBalance, onOpenTransaction, onSeeAllHistory) }
            if (state.dueSoon.isNotEmpty()) {
                item { DueSubscriptionsSection(state.dueSoon, onPaySubscription, hideAmounts = hideBalance) }
            }
            if (!hideBalance) {
                item { CashFlowSummary(state) }
            }
        }
    }
}

/**
 * Saldo sebagai fokus tunggal layar: angka besar di atas kanvas, bukan blok
 * warna penuh. Limau hanya dipakai untuk chip perubahan dan angka dompet.
 */
@Composable
private fun BalanceBlock(state: HomeUiState, hidden: Boolean, onToggle: () -> Unit) {
    val amount = if (hidden) "Rp •••••••" else formatMoney(state.totalBalance, "IDR")
    val previous = state.previousBalance
    val change = if (previous == 0L || hidden) {
        null
    } else {
        (state.totalBalance.toBigDecimal() - previous.toBigDecimal()).movePointRight(2)
            .divide(previous.toBigDecimal().abs(), 1, RoundingMode.HALF_UP)
    }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "SALDO",
                style = MaterialTheme.typography.labelSmall,
                letterSpacing = 1.4.sp,
                color = FinanceColors.Muted,
            )
            Spacer(Modifier.weight(1f))
            IconButton(onClick = onToggle) {
                Icon(
                    if (hidden) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                    if (hidden) "Tampilkan saldo" else "Sembunyikan saldo",
                    modifier = Modifier.size(20.dp),
                    tint = FinanceColors.Muted,
                )
            }
        }
        Text(amount, style = MaterialTheme.typography.displaySmall, color = FinanceColors.Ink)
        if (change != null) {
            val positive = change.signum() >= 0
            val prefix = if (positive) "+" else ""
            val percent = NumberFormat.getNumberInstance(Locale.forLanguageTag("id-ID")).format(change)
            Text(
                text = "$prefix$percent% dari bulan lalu",
                style = MaterialTheme.typography.labelSmall,
                color = if (positive) FinanceColors.Income else FinanceColors.Negative,
                modifier = Modifier
                    .padding(top = 4.dp)
                    .background(
                        if (positive) FinanceColors.IncomeContainer else FinanceColors.NegativeSoft,
                        RoundedCornerShape(8.dp),
                    )
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }
        if (state.wallets.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(state.wallets, key = { it.id }) { wallet ->
                    Surface(shape = RoundedCornerShape(10.dp), color = FinanceColors.SurfaceRaised) {
                        Column(
                            Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                wallet.name,
                                style = MaterialTheme.typography.labelSmall,
                                color = FinanceColors.Muted,
                                maxLines = 1,
                            )
                            Text(
                                if (hidden) "${wallet.currency} ••••" else formatMoney(wallet.balance, wallet.currency),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = FinanceColors.Ink,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardActions(onAdd: (String) -> Unit, onWallet: () -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        DashboardAction("Masuk", Icons.Outlined.Add, FinanceColors.Income, Modifier.weight(1f)) {
            onAdd(TransactionType.INCOME)
        }
        DashboardAction("Keluar", Icons.Outlined.Remove, FinanceColors.Negative, Modifier.weight(1f)) {
            onAdd(TransactionType.EXPENSE)
        }
        DashboardAction("Transfer", Icons.Outlined.SwapHoriz, FinanceColors.Lavender, Modifier.weight(1f)) {
            onAdd(TransactionType.TRANSFER)
        }
        DashboardAction("Dompet", Icons.Outlined.AccountBalanceWallet, FinanceColors.Muted, Modifier.weight(1f), onWallet)
    }
}

@Composable
private fun DashboardAction(
    label: String,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = FinanceColors.SurfaceRaised,
    ) {
        Column(
            Modifier.fillMaxWidth().padding(vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(icon, null, Modifier.size(20.dp), tint = tint)
            Text(label, style = MaterialTheme.typography.labelSmall, color = FinanceColors.Ink)
        }
    }
}

@Composable
private fun RecentSection(
    state: HomeUiState,
    hideBalance: Boolean,
    onOpenTransaction: (String) -> Unit,
    onSeeAllHistory: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Transaksi terbaru", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.weight(1f))
            if (state.recent.isNotEmpty()) {
                TextButton(onClick = onSeeAllHistory) {
                    Text("Lihat semua", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
        if (state.recent.isEmpty()) {
            Text(
                text = "Belum ada transaksi untuk periode ini.",
                style = MaterialTheme.typography.bodySmall,
                color = FinanceColors.Muted,
            )
        } else {
            Column {
                state.recent.take(5).forEachIndexed { index, item ->
                    if (index > 0) HorizontalDivider(color = FinanceColors.Line)
                    TransactionRow(item, hideBalance, onClick = { onOpenTransaction(item.transaction.id) })
                }
            }
        }
    }
}

@Composable
private fun CashFlowSummary(state: HomeUiState) {
    val total = state.totalBalance.toBigInteger()
    val netWorth = total - state.hutangSisaRupiah.toBigInteger() + state.piutangSisaRupiah.toBigInteger()
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "RINGKASAN BULAN INI",
            style = MaterialTheme.typography.labelSmall,
            letterSpacing = 1.4.sp,
            color = FinanceColors.Muted,
        )
        Column {
            SummaryLine("Pemasukan", state.incomeRupiah)
            HorizontalDivider(color = FinanceColors.Line)
            SummaryLine("Pengeluaran", state.expenseRupiah)
            state.budgetRupiah?.let {
                HorizontalDivider(color = FinanceColors.Line)
                SummaryLine("Sisa anggaran", it - state.expenseRupiah)
            }
            if (state.hutangSisaRupiah > 0 || state.piutangSisaRupiah > 0) {
                HorizontalDivider(color = FinanceColors.Line)
                SummaryLine("Sisa utang", state.hutangSisaRupiah)
                HorizontalDivider(color = FinanceColors.Line)
                SummaryLine("Sisa piutang", state.piutangSisaRupiah)
                val today = java.time.LocalDate.now()
                if (state.year == today.year && state.month == today.monthValue) {
                    HorizontalDivider(color = FinanceColors.Line)
                    SummaryLine(
                        "Kekayaan bersih",
                        netWorth.coerceIn(Long.MIN_VALUE.toBigInteger(), Long.MAX_VALUE.toBigInteger()).toLong(),
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryLine(label: String, amount: Long, emphasized: Boolean = false) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            color = FinanceColors.Muted,
        )
        Text(
            formatRupiah(amount),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (emphasized) FontWeight.Bold else FontWeight.SemiBold,
            color = FinanceColors.Ink,
        )
    }
}

private fun greeting(): String = when (LocalTime.now().hour) {
    in 4..10 -> "Selamat pagi"
    in 11..14 -> "Selamat siang"
    in 15..18 -> "Selamat sore"
    else -> "Selamat malam"
}
