package id.pribadi.keuanganv2.ui.analytics

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.pribadi.keuanganv2.data.AnalyticsUiState
import id.pribadi.keuanganv2.data.CategoryShare
import id.pribadi.keuanganv2.data.TransactionType
import id.pribadi.keuanganv2.ui.components.CategoryIcon
import id.pribadi.keuanganv2.ui.components.DailyBarsChart
import id.pribadi.keuanganv2.ui.components.MonthSelector
import id.pribadi.keuanganv2.ui.components.ShareBar
import id.pribadi.keuanganv2.ui.components.YearHeatmap
import id.pribadi.keuanganv2.ui.theme.FinanceColors
import id.pribadi.keuanganv2.util.formatMonth
import id.pribadi.keuanganv2.util.formatRupiah
import id.pribadi.keuanganv2.util.formatRupiahCompact
import id.pribadi.keuanganv2.util.percentChange

@Composable
fun AnalyticsScreen(viewModel: AnalyticsViewModel) {
    val state by viewModel.uiState.collectAsState()
    val monthSelection by viewModel.monthSelection.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Text(
            text = "Lihat ke mana arus uangmu bergerak.",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            letterSpacing = (-0.3).sp,
        )

        MonthSelector(
            year = monthSelection.first,
            month = monthSelection.second,
            onMoveMonth = viewModel::moveMonth,
        )

        state.error?.let { message ->
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
                TextButton(onClick = viewModel::retry) {
                    Text("Coba lagi")
                }
            }
        }

        if (state.isLoading && state.year == 0) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = FinanceColors.Accent)
            }
            return
        }

        NetCard(state)

        ChartCard(title = "PENGELUARAN HARIAN", period = formatMonth(state.year, state.month)) {
            DailyBarsChart(expenses = state.dailyExpenses, year = state.year, month = state.month)
        }

        ChartCard(title = "RITME SETAHUN", period = state.year.toString()) {
            YearHeatmap(expenses = state.yearlyExpenses, year = state.year)
        }

        ChartCard(title = "PENGELUARAN PER KATEGORI", period = null) {
            CategoryBreakdown(shares = state.categoryShares)
        }
    }
}

@Composable
private fun NetCard(state: AnalyticsUiState) {
    val totalFlow = state.incomeRupiah + state.expenseRupiah

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(20.dp))
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "ARUS BERSIH",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.3.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = formatMonth(state.year, state.month),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = FinanceColors.Lavender,
            )
        }

        Text(
            text = formatRupiah(state.netRupiah),
            style = MaterialTheme.typography.displaySmall,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-0.6).sp,
            color = MaterialTheme.colorScheme.onSurface,
        )

        if (totalFlow > 0) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp),
            ) {
                Box(
                    modifier = Modifier
                        .weight(state.incomeRupiah.toFloat().coerceAtLeast(1f))
                        .height(7.dp)
                        .background(FinanceColors.Accent),
                )
                Box(
                    modifier = Modifier
                        .weight(state.expenseRupiah.toFloat().coerceAtLeast(1f))
                        .height(7.dp)
                        .background(FinanceColors.Negative),
                )
            }
        } else {
            Text(
                text = "Belum ada arus uang di periode ini.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        MetricRow(
            label = "Pemasukan",
            amount = state.incomeRupiah,
            icon = Icons.Filled.KeyboardArrowDown,
            iconTint = FinanceColors.Accent,
            chipColor = FinanceColors.AccentSoft,
        )
        MetricRow(
            label = "Pengeluaran",
            amount = state.expenseRupiah,
            icon = Icons.Filled.KeyboardArrowUp,
            iconTint = FinanceColors.Negative,
            chipColor = FinanceColors.NegativeSoft,
        )

        val incomeChange = state.previousIncomeRupiah?.let { previous ->
            percentChange(state.incomeRupiah, previous)
        }
        val expenseChange = state.previousExpenseRupiah?.let { previous ->
            percentChange(state.expenseRupiah, previous)
        }
        if (incomeChange != null || expenseChange != null) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (incomeChange != null) {
                    TrendRow(
                        icon = Icons.Filled.KeyboardArrowDown,
                        tint = FinanceColors.Accent,
                        chipColor = FinanceColors.AccentSoft,
                        label = "Pemasukan",
                        change = incomeChange,
                        previousAmount = state.previousIncomeRupiah ?: 0,
                    )
                }
                if (expenseChange != null) {
                    TrendRow(
                        icon = Icons.Filled.KeyboardArrowUp,
                        tint = FinanceColors.Negative,
                        chipColor = FinanceColors.NegativeSoft,
                        label = "Pengeluaran",
                        change = expenseChange,
                        previousAmount = state.previousExpenseRupiah ?: 0,
                    )
                }
            }
        }
    }
}

@Composable
private fun MetricRow(
    label: String,
    amount: Long,
    icon: ImageVector,
    iconTint: Color,
    chipColor: Color,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .background(chipColor, RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(15.dp))
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = formatRupiah(amount),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun TrendRow(
    icon: ImageVector,
    tint: Color,
    chipColor: Color,
    label: String,
    change: Int,
    previousAmount: Long,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .background(chipColor, RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(13.dp))
        }
        Text(
            text = when {
                change == 0 -> "$label setara bulan lalu (${formatRupiah(previousAmount)})."
                change > 0 -> "$label naik $change% dari ${formatRupiah(previousAmount)} bulan lalu."
                else -> "$label turun ${-change}% dari ${formatRupiah(previousAmount)} bulan lalu."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun ChartCard(
    title: String,
    period: String?,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(20.dp))
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.3.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (period != null) {
                Text(
                    text = period,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = FinanceColors.Lavender,
                )
            }
        }
        content()
    }
}

@Composable
private fun CategoryBreakdown(shares: List<CategoryShare>) {
    val total = shares.sumOf { it.totalRupiah }

    if (total <= 0L) {
        Text(
            text = "Belum ada pengeluaran per kategori bulan ini. Catat transaksi untuk melihat rinciannya.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Start,
        )
        return
    }

    val visible = shares.take(8)
    val rest = shares.drop(8)

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        visible.forEach { share ->
            val fraction = share.totalRupiah.toFloat() / total.toFloat()
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CategoryIcon(
                        categoryId = share.categoryId,
                        categoryName = share.categoryName,
                        type = TransactionType.EXPENSE,
                        size = 36.dp,
                    )
                    Text(
                        text = share.categoryName,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = formatRupiah(share.totalRupiah),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 48.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ShareBar(
                        fraction = fraction,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = "${Math.round(fraction * 100)}%",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(end = 4.dp),
                    )
                }
            }
        }

        if (rest.isNotEmpty()) {
            val restTotal = rest.sumOf { it.totalRupiah }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Spacer(modifier = Modifier.size(36.dp))
                    Text(
                        text = "Lainnya (${rest.size} kategori)",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = formatRupiah(restTotal),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 48.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ShareBar(fraction = restTotal.toFloat() / total.toFloat(), modifier = Modifier.weight(1f))
                    Text(
                        text = "${Math.round(restTotal.toFloat() / total.toFloat() * 100)}%",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(end = 4.dp),
                    )
                }
            }
        }

        Text(
            text = "Total pengeluaran ${formatRupiahCompact(total)} bulan ini.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
