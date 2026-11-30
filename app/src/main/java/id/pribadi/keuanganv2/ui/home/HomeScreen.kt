package id.pribadi.keuanganv2.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import kotlin.math.roundToLong
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import id.pribadi.keuanganv2.ui.components.Entrance
import id.pribadi.keuanganv2.ui.components.pressFade
import id.pribadi.keuanganv2.ui.components.rememberReducedMotion
import id.pribadi.keuanganv2.data.HomeUiState
import id.pribadi.keuanganv2.data.TransactionType
import id.pribadi.keuanganv2.data.local.dao.TransactionWithCategory
import id.pribadi.keuanganv2.ui.components.CategoryIcon
import id.pribadi.keuanganv2.ui.components.MonthSelector
import id.pribadi.keuanganv2.ui.home.DueSubscriptionsSection
import id.pribadi.keuanganv2.ui.theme.FinanceColors
import id.pribadi.keuanganv2.util.formatDayGroupLabel
import id.pribadi.keuanganv2.util.formatMonth
import id.pribadi.keuanganv2.util.formatRupiah
import id.pribadi.keuanganv2.util.formatRupiahCompact
import id.pribadi.keuanganv2.util.formatTodayLine
import java.time.LocalTime

@Composable
fun HomeScreen(
    onAddTransaction: (String) -> Unit,
    onOpenTransaction: (String) -> Unit,
    onPaySubscription: (String) -> Unit,
) {
    val viewModel: HomeViewModel = androidx.lifecycle.viewmodel.compose.viewModel(factory = HomeViewModel.Factory)
    val state by viewModel.uiState.collectAsState()
    val monthSelection by viewModel.monthSelection.collectAsState()
    val reducedMotion = rememberReducedMotion()

    var pullRefreshing by remember { mutableStateOf(false) }
    LaunchedEffect(state.isLoading) {
        if (!state.isLoading) pullRefreshing = false
    }

    PullToRefreshBox(
        isRefreshing = pullRefreshing,
        onRefresh = {
            pullRefreshing = true
            viewModel.retry()
        },
        modifier = Modifier.fillMaxSize(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Entrance(index = 0, reducedMotion = reducedMotion) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = greeting(),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        letterSpacing = (-0.3).sp,
                    )
                    Text(
                        text = formatTodayLine(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Entrance(index = 1, reducedMotion = reducedMotion) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "PERIODE PENCATATAN",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.4.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    MonthSelector(
                        year = monthSelection.first,
                        month = monthSelection.second,
                        onMoveMonth = viewModel::moveMonth,
                    )
                }
            }

            state.error?.let { message ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                    androidx.compose.material3.TextButton(onClick = viewModel::retry) {
                        Text("Coba lagi")
                    }
                }
            }

            when {
                state.isLoading && state.recent.isEmpty() -> Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = FinanceColors.Accent)
                }

                else -> Entrance(index = 2, reducedMotion = reducedMotion) {
                    SummaryCard(state, reducedMotion)
                }
            }

            if (!state.isLoading) {
                Entrance(index = 3, reducedMotion = reducedMotion) {
                    QuickActions(onAddTransaction)
                }
            }

            if (!state.isLoading) {
                Entrance(index = 4, reducedMotion = reducedMotion) {
                    DueSubscriptionsSection(
                        dueSoon = state.dueSoon,
                        onPay = onPaySubscription,
                    )
                }
            }

            Entrance(index = 5, reducedMotion = reducedMotion) {
                RecentSection(
                    isLoading = state.isLoading,
                    recent = state.recent,
                    monthTitle = formatMonth(monthSelection.first, monthSelection.second),
                    onAddTransaction = onAddTransaction,
                    onOpenTransaction = onOpenTransaction,
                )
            }
        }
    }
}

private fun greeting(): String {
    val hour = LocalTime.now().hour
    return when {
        hour < 11 -> "Selamat pagi"
        hour < 15 -> "Selamat siang"
        hour < 18 -> "Selamat sore"
        else -> "Selamat malam"
    }
}

@Composable
private fun SummaryCard(state: HomeUiState, reducedMotion: Boolean) {
    // Angka berhitung naik saat data berubah; langsung tampil saat
    // animasi dikurangi (aksesibilitas). Animasi Float; nilai akhir eksak.
    val netAnim = remember { Animatable(0f) }
    val incomeAnim = remember { Animatable(0f) }
    val expenseAnim = remember { Animatable(0f) }
    LaunchedEffect(state.netRupiah, state.incomeRupiah, state.expenseRupiah, reducedMotion) {
        val spec = if (reducedMotion) snap<Float>() else tween<Float>(700, easing = EaseOut)
        netAnim.animateTo(state.netRupiah.toFloat(), spec)
        incomeAnim.animateTo(state.incomeRupiah.toFloat(), spec)
        expenseAnim.animateTo(state.expenseRupiah.toFloat(), spec)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(FinanceColors.Accent, RoundedCornerShape(27.dp))
            .padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "SALDO",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.2.sp,
                color = FinanceColors.OnAccentMuted,
            )
            Text(
                text = "Uang masuk dikurangi uang keluar",
                style = MaterialTheme.typography.bodyMedium,
                color = FinanceColors.OnAccentMuted,
            )
        }
        Text(
            text = formatRupiah(netAnim.value.toLong()),
            style = MaterialTheme.typography.displaySmall,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-0.8).sp,
            color = FinanceColors.OnAccent,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Metric("Masuk", incomeAnim.value.toLong(), FinanceColors.AccentDeep, Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(38.dp)
                    .background(FinanceColors.OnAccentLine),
            )
            Metric("Keluar", expenseAnim.value.toLong(), FinanceColors.ExpenseDark, Modifier.weight(1f))
        }

        state.budgetRupiah?.takeIf { it > 0 }?.let { budget ->
            BudgetMeter(limitRupiah = budget, spentRupiah = state.expenseRupiah)
        }
    }
}

/** Meter penggunaan anggaran di atas permukaan lime (tone on-accent gelap). */
@Composable
private fun BudgetMeter(limitRupiah: Long, spentRupiah: Long) {
    val fraction = if (limitRupiah > 0) spentRupiah.toFloat() / limitRupiah else 0f
    val over = spentRupiah > limitRupiah
    val percentLabel = (fraction.coerceIn(0f, 1f) * 100).toInt()
    val statusText = if (over) {
        "${formatRupiah(spentRupiah - limitRupiah)} melebihi anggaran"
    } else {
        "Sisa ${formatRupiahCompact(kotlin.math.max(0, limitRupiah - spentRupiah))}"
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .background(FinanceColors.OnAccentLine, RoundedCornerShape(4.dp)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction.coerceIn(0f, 1f))
                    .height(8.dp)
                    .background(FinanceColors.OnAccent, RoundedCornerShape(4.dp)),
            )
        }
        Text(
            text = "Terpakai $percentLabel% dari ${formatRupiahCompact(limitRupiah)} · $statusText",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = FinanceColors.OnAccentMuted,
        )
    }
}

@Composable
private fun Metric(label: String, amount: Long, chipColor: Color, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        Box(
            modifier = Modifier
                .size(29.dp)
                .background(chipColor, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (label == "Masuk") Icons.Filled.KeyboardArrowDown else Icons.Filled.KeyboardArrowUp,
                contentDescription = null,
                tint = FinanceColors.Ink,
                modifier = Modifier.size(16.dp),
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = FinanceColors.OnAccentMuted,
            )
            Text(
                text = formatRupiah(amount),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = FinanceColors.OnAccent,
            )
        }
    }
}

@Composable
private fun QuickActions(onAddTransaction: (String) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        QuickAction("Masuk", TransactionType.INCOME, FinanceColors.AccentSoft, FinanceColors.Accent, onAddTransaction, Modifier.weight(1f))
        QuickAction("Keluar", TransactionType.EXPENSE, FinanceColors.NegativeSoft, FinanceColors.Negative, onAddTransaction, Modifier.weight(1f))
    }
}

/**
 * Tombol aksi cepat gaya fintech: ikon dalam lingkaran, label di bawah.
 * Menyamai pola GoPay/OVO/Bibit untuk aksi utama.
 */
@Composable
private fun QuickAction(
    label: String,
    type: String,
    chipColor: Color,
    chipTint: Color,
    onAddTransaction: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Column(
        modifier = modifier
            .pressFade(interactionSource, pressedAlpha = 0.5f)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
            ) { onAddTransaction(type) }
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .background(chipColor, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (type == TransactionType.INCOME) Icons.Filled.KeyboardArrowDown else Icons.Filled.KeyboardArrowUp,
                contentDescription = label,
                tint = chipTint,
                modifier = Modifier.size(26.dp),
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun RecentSection(
    isLoading: Boolean,
    recent: List<TransactionWithCategory>,
    monthTitle: String,
    onAddTransaction: (String) -> Unit,
    onOpenTransaction: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = "Transaksi bulan ini",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                letterSpacing = (-0.2).sp,
            )
            Text(
                text = "Kelompok per tanggal",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (isLoading && recent.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = FinanceColors.Accent)
            }
            return
        }

        if (recent.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(20.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Belum ada transaksi bulan ini",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "Catat pemasukan atau pengeluaran pertamamu untuk $monthTitle.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Button(
                    onClick = { onAddTransaction(TransactionType.EXPENSE) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = FinanceColors.Accent,
                        contentColor = FinanceColors.OnAccent,
                    ),
                    shape = RoundedCornerShape(15.dp),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("Catat transaksi")
                }
            }
            return
        }

        TransactionGroups(
            recent = recent,
            onOpenTransaction = onOpenTransaction,
        )
    }
}
private data class DayGroup(
    val date: String,
    val label: String,
    var incomeRupiah: Long,
    var expenseRupiah: Long,
    val items: MutableList<TransactionWithCategory>,
)

/** Daftar terurut tanggal terbaru dulu; kelompokkan dengan menjaga urutan. */
private fun groupByDay(transactions: List<TransactionWithCategory>): List<DayGroup> {
    val groups = mutableListOf<DayGroup>()
    for (item in transactions) {
        val last = groups.lastOrNull()
        if (last != null && last.date == item.transaction.occurredAt) {
            last.items.add(item)
            if (item.transaction.type == TransactionType.INCOME) {
                last.incomeRupiah += item.transaction.amountRupiah
            } else {
                last.expenseRupiah += item.transaction.amountRupiah
            }
            continue
        }
        groups.add(
            DayGroup(
                date = item.transaction.occurredAt,
                label = formatDayGroupLabel(item.transaction.occurredAt),
                incomeRupiah = if (item.transaction.type == TransactionType.INCOME) item.transaction.amountRupiah else 0,
                expenseRupiah = if (item.transaction.type == TransactionType.EXPENSE) item.transaction.amountRupiah else 0,
                items = mutableListOf(item),
            ),
        )
    }
    return groups
}

@Composable
private fun TransactionGroups(
    recent: List<TransactionWithCategory>,
    onOpenTransaction: (String) -> Unit,
) {
    val groups = remember(recent) { groupByDay(recent) }
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        groups.forEach { group ->
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = group.label.lowercase().replaceFirstChar { it.uppercase() },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (group.incomeRupiah > 0) {
                            Text(
                                text = "+${formatRupiahCompact(group.incomeRupiah)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = FinanceColors.Accent,
                            )
                        }
                        if (group.expenseRupiah > 0) {
                            Text(
                                text = "−${formatRupiahCompact(group.expenseRupiah)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = FinanceColors.Negative,
                            )
                        }
                    }
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest, RoundedCornerShape(20.dp))
                        .padding(vertical = 8.dp),
                ) {
                    group.items.forEachIndexed { index, item ->
                        TransactionRow(
                            item = item,
                            onClick = { onOpenTransaction(item.transaction.id) },
                        )
                        if (index < group.items.lastIndex) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(1.dp)
                                    .background(MaterialTheme.colorScheme.outlineVariant),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TransactionRow(
    item: TransactionWithCategory,
    onClick: () -> Unit,
) {
    val income = item.transaction.type == TransactionType.INCOME
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                onClick = onClick,
                onClickLabel = "Buka ${item.transaction.title}",
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(11.dp),
    ) {
        CategoryIcon(
            categoryId = item.transaction.categoryId,
            categoryName = item.categoryName ?: "Kategori",
            type = item.transaction.type,
            size = 44.dp,
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = item.transaction.title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = FinanceColors.Ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${item.categoryName ?: "Kategori"} · ${formatRupiahCompact(item.transaction.amountRupiah)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
        Text(
            text = (if (income) "+" else "−") + formatRupiah(item.transaction.amountRupiah),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.ExtraBold,
            color = if (income) FinanceColors.Accent else FinanceColors.Negative,
        )
    }
}
