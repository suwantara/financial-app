package id.pribadi.keuanganv2.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.patrykandpatrick.vico.compose.cartesian.CartesianChartHost
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberBottom
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberStart
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLine
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.rememberCartesianChart
import com.patrykandpatrick.vico.compose.common.fill
import com.patrykandpatrick.vico.core.cartesian.axis.HorizontalAxis
import com.patrykandpatrick.vico.core.cartesian.axis.VerticalAxis
import com.patrykandpatrick.vico.core.cartesian.data.CartesianChartModelProducer
import com.patrykandpatrick.vico.core.cartesian.data.CartesianValueFormatter
import com.patrykandpatrick.vico.core.cartesian.data.lineSeries
import com.patrykandpatrick.vico.core.cartesian.layer.LineCartesianLayer
import id.pribadi.keuanganv2.data.MonthlyWalletBalance
import id.pribadi.keuanganv2.util.formatRupiah
import id.pribadi.keuanganv2.util.formatRupiahCompact
import java.time.format.TextStyle
import java.util.Locale

@Composable
internal fun WalletBalanceChart(points: List<MonthlyWalletBalance>) {
    val model = remember { CartesianChartModelProducer() }
    LaunchedEffect(points) {
        model.runTransaction { lineSeries { series(points.map { it.rupiah }) } }
    }
    val locale = Locale.forLanguageTag("id-ID")
    val months = remember(points) { points.map { it.month.month.getDisplayName(TextStyle.SHORT, locale) } }
    val line = LineCartesianLayer.rememberLine(
        fill = LineCartesianLayer.LineFill.single(fill(MaterialTheme.colorScheme.primary)),
    )
    val description = points.zip(months).joinToString(", ") { (point, month) ->
        "$month ${formatRupiah(point.rupiah)}"
    }
    CartesianChartHost(
        chart = rememberCartesianChart(
            rememberLineCartesianLayer(lineProvider = LineCartesianLayer.LineProvider.series(line)),
            startAxis = VerticalAxis.rememberStart(
                valueFormatter = CartesianValueFormatter { _, value, _ -> formatRupiahCompact(value.toLong()) },
            ),
            bottomAxis = HorizontalAxis.rememberBottom(
                valueFormatter = CartesianValueFormatter { _, value, _ -> months.getOrNull(value.toInt()).orEmpty() },
            ),
        ),
        modelProducer = model,
        modifier = Modifier.fillMaxWidth().height(192.dp).semantics { contentDescription = description },
    )
}
