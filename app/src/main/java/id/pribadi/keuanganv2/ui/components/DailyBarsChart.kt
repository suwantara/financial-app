package id.pribadi.keuanganv2.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import id.pribadi.keuanganv2.ui.theme.FinanceColors
import id.pribadi.keuanganv2.util.formatMonth
import id.pribadi.keuanganv2.util.formatRupiah
import java.time.LocalDate

private const val CHART_HEIGHT_DP = 92

/**
 * Grafik pengeluaran harian satu bulan, versi Compose dari DailyBars:
 * kolom proporsional terhadap puncak bulan; hari terpilih terang, hari ini
 * diberi tick kecil di bawah kolom. Ketuk kolom untuk membaca nilainya.
 */
@Composable
fun DailyBarsChart(
    expenses: List<Long>,
    year: Int,
    month: Int,
    modifier: Modifier = Modifier,
) {
    var selectedDay by remember(expenses) { mutableStateOf<Int?>(null) }
    val max = expenses.maxOrNull() ?: 0L

    if (max <= 0L) {
        Text(
            text = "Belum ada pengeluaran tercatat bulan ini.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = modifier,
        )
        return
    }

    val peakDay = expenses.indexOf(max) + 1
    val today = LocalDate.now()
    val isCurrentMonth = year == today.year && month == today.monthValue
    val selected = selectedDay
    val caption = if (selected != null) {
        "$selected ${monthName(year, month)} · ${formatRupiah(expenses[selected - 1])}"
    } else {
        "Puncak $peakDay ${monthName(year, month)} · ${formatRupiah(max)}"
    }

    Column(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(CHART_HEIGHT_DP.dp)
                .semantics { contentDescription = caption },
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            expenses.forEachIndexed { index, value ->
                val day = index + 1
                val isSelected = selectedDay == day
                val fraction = value.toDouble() / max.toDouble()
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(
                            interactionSource = null,
                            indication = null,
                            onClickLabel = "$day ${monthName(year, month)}, ${formatRupiah(value)}",
                        ) {
                            selectedDay = if (isSelected) null else day
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(
                                if (value > 0) {
                                    (4 + (fraction * (CHART_HEIGHT_DP - 8))).dp
                                } else {
                                    3.dp
                                },
                            )
                            .background(
                                when {
                                    isSelected -> FinanceColors.Ink
                                    value > 0 -> FinanceColors.Negative
                                    else -> FinanceColors.SurfaceMuted
                                },
                                RoundedCornerShape(4.dp),
                            ),
                    )
                    if (isCurrentMonth && day == today.dayOfMonth && !isSelected) {
                        Box(
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .height(2.dp)
                                .fillMaxWidth(0.56f)
                                .background(FinanceColors.Muted, RoundedCornerShape(1.dp)),
                        )
                    }
                }
            }
        }
        Text(
            text = caption,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}

private fun monthName(year: Int, month: Int): String =
    formatMonth(year, month).substringBefore(" ")
