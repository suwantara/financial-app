package id.pribadi.keuanganv2.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import id.pribadi.keuanganv2.ui.theme.FinanceColors
import id.pribadi.keuanganv2.util.formatMonth
import id.pribadi.keuanganv2.util.formatRupiah
import java.time.LocalDate
import java.time.YearMonth

private val MONTH_LABELS = listOf(
    "Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agu", "Sep", "Okt", "Nov", "Des",
)

/**
 * Tingkat intensitas 0..4 dari proporsi nominal terhadap puncak tahun.
 * Fungsi murni agar mudah diuji: <=0 selalu 0, lalu ambang 25/50/75%.
 */
internal fun heatmapLevel(amountRupiah: Long, maxRupiah: Long): Int {
    if (amountRupiah <= 0L || maxRupiah <= 0L) return 0
    val scaled = amountRupiah.toBigInteger() * 4.toBigInteger()
    val max = maxRupiah.toBigInteger()
    return when {
        scaled >= max * 3.toBigInteger() -> 4
        scaled >= max * 2.toBigInteger() -> 3
        scaled >= max -> 2
        else -> 1
    }
}

/**
 * Heatmap pengeluaran setahun, gaya grid kontribusi: 12 baris bulan x 31
 * kolom tanggal. Sel kosong netral; intensitas warna naik mengikuti nominal
 * hari itu dibanding hari terbesar setahun. Ketuk sel untuk membaca nominal.
 */
@Composable
fun YearHeatmap(
    expenses: Map<LocalDate, Long>,
    year: Int,
    modifier: Modifier = Modifier,
) {
    val emptyCellColor = FinanceColors.SurfaceRaised
    val selectionColor = FinanceColors.Lavender
    val labelColor = FinanceColors.Ink
    val levelColors = listOf(
        FinanceColors.AccentSoft,
        FinanceColors.AccentDeep,
        FinanceColors.TransferMark,
        FinanceColors.Accent,
    )
    val max = expenses.values.maxOrNull() ?: 0L

    if (max <= 0L) {
        Text(
            text = "Belum ada pengeluaran tercatat tahun ini.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = modifier,
        )
        return
    }

    var selected by remember(expenses) { mutableStateOf<LocalDate?>(null) }

    val daysPerMonth = remember(year) { (1..12).map { YearMonth.of(year, it).lengthOfMonth() } }
    val textMeasurer = rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.labelSmall.copy(
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    val labelLayouts = remember(textMeasurer, labelStyle) {
        MONTH_LABELS.map { textMeasurer.measure(text = it, style = labelStyle) }
    }

    val gap = 2.dp
    val labelWidth = 28.dp
    val today = LocalDate.now()

    BoxWithConstraints(modifier = modifier) {
        val cell = ((maxWidth - labelWidth - gap * 30) / 31).coerceAtLeast(5.dp)
        val gridHeight = cell * 12 + gap * 11

        val selectedDate = selected
        val caption = if (selectedDate != null) {
            "${selectedDate.dayOfMonth} ${formatMonth(selectedDate.year, selectedDate.monthValue)} · " +
                formatRupiah(expenses[selectedDate] ?: 0L)
        } else {
            "Puncak tahun ini ${formatRupiah(max)}. Ketuk sel untuk melihat hari lainnya."
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(gridHeight)
                    .semantics {
                        contentDescription = "Heatmap pengeluaran $year. $caption"
                    }
                    .pointerInput(expenses, year, cell, gap) {
                        detectTapGestures { pos ->
                            val cellPx = cell.toPx()
                            val gapPx = gap.toPx()
                            val labelPx = labelWidth.toPx()
                            val col = ((pos.x - labelPx) / (cellPx + gapPx)).toInt() + 1
                            val row = (pos.y / (cellPx + gapPx)).toInt()
                            selected = if (
                                pos.x >= labelPx && row in 0..11 && col in 1..daysPerMonth[row]
                            ) {
                                LocalDate.of(year, row + 1, col)
                            } else {
                                null
                            }
                        }
                    },
            ) {
                val cellPx = cell.toPx()
                val gapPx = gap.toPx()
                val labelPx = labelWidth.toPx()
                val corner = CornerRadius(cellPx * 0.22f)

                // Label bulan di kolom kiri, sejajar tengah tiap baris sel.
                labelLayouts.forEachIndexed { index, layout ->
                    drawText(
                        textLayoutResult = layout,
                        topLeft = Offset(
                            labelPx - layout.size.width,
                            index * (cellPx + gapPx) + (cellPx - layout.size.height) / 2f,
                        ),
                    )
                }

                daysPerMonth.forEachIndexed { monthIndex, daysInMonth ->
                    for (day in 1..daysInMonth) {
                        val level = heatmapLevel(
                            expenses[LocalDate.of(year, monthIndex + 1, day)] ?: 0L,
                            max,
                        )
                        drawRoundRect(
                            color = if (level == 0) emptyCellColor else levelColors[level - 1],
                            topLeft = Offset(
                                labelPx + (day - 1) * (cellPx + gapPx),
                                monthIndex * (cellPx + gapPx),
                            ),
                            size = Size(cellPx, cellPx),
                            cornerRadius = corner,
                        )
                    }
                }

                // Hari ini: garis tepi lavender tipis.
                if (today.year == year) {
                    drawRoundRect(
                        color = selectionColor,
                        topLeft = Offset(
                            labelPx + (today.dayOfMonth - 1) * (cellPx + gapPx),
                            (today.monthValue - 1) * (cellPx + gapPx),
                        ),
                        size = Size(cellPx, cellPx),
                        cornerRadius = corner,
                        style = Stroke(width = cellPx * 0.14f),
                    )
                }

                // Hari terpilih: garis tepi terang.
                selected?.let { date ->
                    drawRoundRect(
                        color = labelColor,
                        topLeft = Offset(
                            labelPx + (date.dayOfMonth - 1) * (cellPx + gapPx),
                            (date.monthValue - 1) * (cellPx + gapPx),
                        ),
                        size = Size(cellPx, cellPx),
                        cornerRadius = corner,
                        style = Stroke(width = cellPx * 0.14f),
                    )
                }
            }

            // Legenda intensitas: dari sel kosong ke level tertinggi.
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "Sedikit",
                    style = labelStyle,
                    modifier = Modifier.padding(end = 2.dp),
                )
                (listOf(emptyCellColor) + levelColors).forEach { color ->
                    Canvas(modifier = Modifier.size(9.dp)) {
                        drawRoundRect(
                            color = color,
                            cornerRadius = CornerRadius(size.width * 0.25f),
                        )
                    }
                }
                Text(
                    text = "Sering",
                    style = labelStyle,
                    modifier = Modifier.padding(start = 2.dp),
                )
            }

            Text(
                text = caption,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
