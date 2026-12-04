package id.pribadi.keuanganv2.ui.home

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import id.pribadi.keuanganv2.domain.formatMoney
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Remove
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import id.pribadi.keuanganv2.data.HomeUiState
import id.pribadi.keuanganv2.data.TransactionType
import id.pribadi.keuanganv2.ui.components.MonthSelector
import id.pribadi.keuanganv2.ui.components.TransactionRow
import id.pribadi.keuanganv2.ui.theme.FinanceColors
import id.pribadi.keuanganv2.ui.theme.KeuanganV2Theme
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
) {
    val viewModel: HomeViewModel = viewModel(factory = HomeViewModel.Factory)
    val state by viewModel.uiState.collectAsState()
    val period by viewModel.monthSelection.collectAsState()
    var hideBalance by rememberSaveable { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(greeting(), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text(formatTodayLine(), style = MaterialTheme.typography.bodyMedium, color = FinanceColors.Muted)
            }
        }
        item { MonthSelector(period.first, period.second, viewModel::moveMonth) }
        val error = state.error
        if (error != null) {
            item {
                Text(error, color = MaterialTheme.colorScheme.error)
                TextButton(onClick = viewModel::retry) { Text("Coba lagi") }
            }
        } else if (state.isLoading) {
            item {
                Box(Modifier.fillMaxWidth().height(152.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
        } else {
            item { BalanceCard(state, hideBalance) { hideBalance = !hideBalance } }
            item { DashboardActions(onAddTransaction, onOpenWallets) }
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Transaksi terbaru", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                    if (state.recent.isNotEmpty()) {
                        TextButton(onClick = onSeeAllHistory) {
                            Text("Lihat semua")
                            Icon(
                                Icons.AutoMirrored.Outlined.ArrowForward, null,
                                Modifier.padding(start = 4.dp).size(16.dp),
                            )
                        }
                    }
                }
                if (state.recent.isEmpty()) {
                    Text("Belum ada transaksi untuk periode ini.", color = FinanceColors.Muted)
                }
            }
            if (state.recent.isNotEmpty()) {
                item {
                    Column {
                        state.recent.take(4).forEachIndexed { index, item ->
                            if (index > 0) HorizontalDivider(color = FinanceColors.Line)
                            TransactionRow(item, hideBalance, onClick = { onOpenTransaction(item.transaction.id) })
                        }
                    }
                }
            }
            if (state.dueSoon.isNotEmpty()) {
                item { DueSubscriptionsSection(state.dueSoon, onPaySubscription, hideAmounts = hideBalance) }
            }
            if (!hideBalance) {
                item { CashFlowSummary(state) }
            }
        }
    }
}

@Composable
private fun BalanceCard(state: HomeUiState, hidden: Boolean, onToggle: () -> Unit) {
    val amount = if (hidden) "Rp •••••••" else formatRupiah(state.totalBalance)
    val previous = state.previousBalance
    val change = if (previous == 0L || hidden) null else {
        (state.totalBalance.toBigDecimal() - previous.toBigDecimal()).movePointRight(2)
            .divide(previous.toBigDecimal().abs(), 1, RoundingMode.HALF_UP)
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = FinanceColors.BalanceSurface,
        contentColor = FinanceColors.BalanceInk,
    ) {
            Column(
                Modifier.padding(horizontal = 20.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Total saldo dompet",
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.labelLarge,
                    color = FinanceColors.BalanceMuted,
                )
                IconButton(onClick = onToggle) {
                    Icon(
                        if (hidden) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                        if (hidden) "Tampilkan saldo" else "Sembunyikan saldo",
                        tint = FinanceColors.BalanceInk,
                    )
                }
            }
            Text(amount, style = MaterialTheme.typography.displaySmall)
            if (change != null) {
                val prefix = if (change.signum() > 0) "+" else ""
                val percent = NumberFormat.getNumberInstance(Locale.forLanguageTag("id-ID")).format(change)
                Text(
                    "$prefix$percent% dari bulan lalu",
                    modifier = Modifier.padding(top = 8.dp)
                        .background(FinanceColors.BalanceChip, MaterialTheme.shapes.extraSmall)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelMedium,
                    color = FinanceColors.Ink,
                )
            }
            if (state.wallets.isNotEmpty()) {
                Row(
                    Modifier.fillMaxWidth().padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "Saldo dompet",
                        Modifier.weight(1f),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        "${state.wallets.size} dompet",
                        style = MaterialTheme.typography.labelMedium,
                        color = FinanceColors.BalanceMuted,
                    )
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(state.wallets, key = { it.id }) { wallet ->
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = FinanceColors.BalanceInk.copy(alpha = 0.09f),
                        ) {
                            Column(
                                Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    wallet.name,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = FinanceColors.BalanceMuted,
                                    maxLines = 1,
                                )
                                Text(
                                    if (hidden) "${wallet.currency} ••••••" else formatMoney(wallet.balance, wallet.currency),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = FinanceColors.BalanceInk,
                                    maxLines = 1,
                                )
                            }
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
        DashboardAction("Masuk", Icons.Outlined.Add, Modifier.weight(1f)) { onAdd(TransactionType.INCOME) }
        DashboardAction("Keluar", Icons.Outlined.Remove, Modifier.weight(1f)) { onAdd(TransactionType.EXPENSE) }
        DashboardAction("Transfer", Icons.Outlined.SwapHoriz, Modifier.weight(1f)) { onAdd(TransactionType.TRANSFER) }
        DashboardAction("Dompet", Icons.Outlined.MoreHoriz, Modifier.weight(1f), onWallet)
    }
}

@Composable
private fun DashboardAction(label: String, icon: ImageVector, modifier: Modifier, onClick: () -> Unit) {
    Surface(onClick = onClick, modifier = modifier, shape = MaterialTheme.shapes.large, color = FinanceColors.SurfaceRaised) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 2.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(icon, null, Modifier.size(23.dp), tint = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun CashFlowSummary(state: HomeUiState) {
    val total = state.totalBalance.toBigInteger()
    val netWorth = total - state.hutangSisaRupiah.toBigInteger() + state.piutangSisaRupiah.toBigInteger()
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Ringkasan keuangan", style = MaterialTheme.typography.titleMedium)
            SummaryLine("Pemasukan", state.incomeRupiah)
            SummaryLine("Pengeluaran", state.expenseRupiah)
            state.budgetRupiah?.let { SummaryLine("Sisa anggaran", it - state.expenseRupiah) }
            if (state.hutangSisaRupiah > 0 || state.piutangSisaRupiah > 0) {
                SummaryLine("Sisa utang", state.hutangSisaRupiah)
                SummaryLine("Sisa piutang", state.piutangSisaRupiah)
                val today = java.time.LocalDate.now()
                if (state.year == today.year && state.month == today.monthValue) {
                    SummaryLine("Kekayaan bersih", netWorth.coerceIn(Long.MIN_VALUE.toBigInteger(), Long.MAX_VALUE.toBigInteger()).toLong())
                }
            }
        }
    }
}

@Composable
private fun SummaryLine(label: String, amount: Long) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, Modifier.weight(1f), color = FinanceColors.Muted)
        Text(formatRupiah(amount), style = MaterialTheme.typography.labelLarge)
    }
}

private fun greeting(): String = when (LocalTime.now().hour) {
    in 4..10 -> "Selamat pagi"
    in 11..14 -> "Selamat siang"
    in 15..18 -> "Selamat sore"
    else -> "Selamat malam"
}

@Preview(name = "Terang", widthDp = 360, fontScale = 1.3f)
@Preview(name = "Gelap", uiMode = Configuration.UI_MODE_NIGHT_YES, widthDp = 360)
@Composable
private fun BalancePreview() {
    KeuanganV2Theme {
        BalanceCard(HomeUiState(totalBalance = 9_500_000, previousBalance = 8_000_000), false) {}
    }
}
