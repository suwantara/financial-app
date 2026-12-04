package id.pribadi.keuanganv2.ui.analytics

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.IconButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import java.math.RoundingMode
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
import id.pribadi.keuanganv2.ui.components.WalletBalanceChart
import id.pribadi.keuanganv2.util.formatMonth
import id.pribadi.keuanganv2.util.formatRupiah
import id.pribadi.keuanganv2.util.formatRupiahCompact
import id.pribadi.keuanganv2.util.percentChange

@Composable
fun AnalyticsScreen(viewModel: AnalyticsViewModel, onOpenSettings: () -> Unit = {}) {
    val state by viewModel.uiState.collectAsState()
    val monthSelection by viewModel.monthSelection.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Analitik", Modifier.weight(1f), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            IconButton(onClick = onOpenSettings) {
                Icon(Icons.Outlined.Settings, contentDescription = "Pengaturan")
            }
        }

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

        ChartCard(title = "Pengeluaran per kategori", period = null) {
            CategoryBreakdown(shares = state.categoryShares)
        }

        ChartCard(title = "Pengeluaran harian", period = formatMonth(state.year, state.month)) {
            DailyBarsChart(expenses = state.dailyExpenses, year = state.year, month = state.month)
        }

        NetCard(state)

        if (state.walletTrend.isNotEmpty()) {
            ChartCard(title = "Saldo dompet enam bulan", period = null) {
                WalletBalanceChart(state.walletTrend)
            }
        }

        ChartCard(title = "Ritme setahun", period = state.year.toString()) {
            YearHeatmap(expenses = state.yearlyExpenses, year = state.year)
        }
        listOf("Pengeluaran per tag" to state.tags, "Pengeluaran per merchant" to state.merchants)
            .filter { it.second.isNotEmpty() }
            .forEach { (label, rows) ->
                ChartCard(title = label, period = null) {
                    rows.take(8).forEach { row ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(row.label, Modifier.weight(1f))
                            Text(formatRupiah(row.amount), style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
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
    val positive = shares.filter { it.totalRupiah > 0 }
    val total = positive.sumOf { it.totalRupiah.toBigDecimal() }
    if (total.signum() == 0) {
        Text("Belum ada pengeluaran pada periode ini.", color = FinanceColors.Muted)
        return
    }

    var expanded by rememberSaveable { mutableStateOf(false) }
    val remaining = positive.drop(5)
    val segments = positive.take(5).map { it.categoryName to it.totalRupiah.toBigDecimal() } +
        if (remaining.isEmpty()) emptyList() else listOf("Lainnya" to remaining.sumOf { it.totalRupiah.toBigDecimal() })
    val colors = FinanceColors.SpendingChart
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(
            modifier = Modifier.align(Alignment.CenterHorizontally).widthIn(max = 224.dp)
                .fillMaxWidth().aspectRatio(1f),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val stroke = 18.dp.toPx()
                val diameter = size.minDimension - stroke
                var startAngle = -90f
                segments.forEachIndexed { index, (_, amount) ->
                    val sweep = amount.multiply(360.toBigDecimal()).divide(total, 7, RoundingMode.HALF_UP).toFloat()
                    val gap = if (segments.size == 1) 0f else minOf(4f, sweep * 0.25f)
                    drawArc(
                        color = colors[index], startAngle = startAngle + gap / 2, sweepAngle = sweep - gap,
                        useCenter = false, topLeft = Offset(stroke / 2, stroke / 2),
                        size = Size(diameter, diameter), style = Stroke(stroke),
                    )
                    startAngle += sweep
                }
            }
            Column(
                Modifier.fillMaxWidth(0.72f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                val formatted = formatRupiah(total.longValueExact())
                Text(
                    formatted, textAlign = TextAlign.Center,
                    style = if (formatted.length > 16) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                )
                Text("Total pengeluaran", style = MaterialTheme.typography.labelSmall, color = FinanceColors.Muted, textAlign = TextAlign.Center)
            }
        }
        segments.forEachIndexed { index, (label, amount) ->
            val percent = amount.movePointRight(2).divide(total, 0, RoundingMode.HALF_UP)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.size(8.dp).background(colors[index], CircleShape))
                Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                Text("$percent%", style = MaterialTheme.typography.labelMedium)
                Text(formatRupiah(amount.longValueExact()), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
            }
        }
        if (remaining.isNotEmpty()) {
            TextButton(onClick = { expanded = !expanded }) {
                Text(if (expanded) "Tutup kategori lainnya" else "Rinci kategori lainnya")
            }
            if (expanded) {
                remaining.forEach { share ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(share.categoryName, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                        Text(formatRupiah(share.totalRupiah), style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}
