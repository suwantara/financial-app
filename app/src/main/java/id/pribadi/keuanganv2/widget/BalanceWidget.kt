package id.pribadi.keuanganv2.widget

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import id.pribadi.keuanganv2.KeuanganApplication
import id.pribadi.keuanganv2.data.FinanceRepository
import id.pribadi.keuanganv2.ui.theme.FinanceColors
import id.pribadi.keuanganv2.util.formatRupiah
import java.time.LocalDate

/** Nama bulan pendek untuk label widget. */
private val SHORT_MONTHS = listOf(
    "Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agu", "Sep", "Okt", "Nov", "Des",
)

/**
 * Widget layar utama: saldo bersih bulan berjalan plus dua tombol catat
 * cepat. Tujuan utamanya menurunkan gesekan pencatatan harian: satu ketuk
 * dari home screen langsung membuka form pemasukan/pengeluaran.
 *
 * Pembaruan: saat app dibuka (MainActivity.onCreate) dan setiap kali
 * transaksi tersimpan/dihapus; appwidget-provider juga menyegarkan
 * tiap 30 menit sebagai jaring pengaman.
 */
class BalanceWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as KeuanganApplication
        val now = LocalDate.now()
        val (from, to) = FinanceRepository.monthRange(now.year, now.monthValue)
        val totals = app.database.transactionDao().getMonthlyTotals(from, to)
        val net = totals.income_rupiah - totals.expense_rupiah

        provideContent {
            GlanceTheme {
                // Susunan horizontal: muat di slot widget pendek (1 kolom)
                // tanpa memotong tombol; info di kiri, aksi di kanan.
                Row(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .background(ColorProvider(FinanceColors.Canvas))
                        .cornerRadius(16.dp)
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.Start,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = GlanceModifier.defaultWeight()) {
                        Text(
                            text = "KENDALI · ${SHORT_MONTHS[now.monthValue - 1].uppercase()}",
                            style = TextStyle(
                                color = ColorProvider(FinanceColors.Muted),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                        )
                        Spacer(modifier = GlanceModifier.height(2.dp))
                        Text(
                            text = formatRupiah(net),
                            style = TextStyle(
                                color = ColorProvider(FinanceColors.Ink),
                                fontSize = 21.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                        )
                    }
                    Row {
                        QuickButton(
                            label = "+ Masuk",
                            container = FinanceColors.Accent,
                            content = FinanceColors.OnAccent,
                            deepLink = "kendali://transaction/new?type=income",
                            context = context,
                        )
                        Spacer(modifier = GlanceModifier.width(6.dp))
                        QuickButton(
                            label = "− Keluar",
                            container = FinanceColors.Negative,
                            content = FinanceColors.OnAccent,
                            deepLink = "kendali://transaction/new?type=expense",
                            context = context,
                        )
                    }
                }
            }
        }
    }

    @Composable
    private fun QuickButton(
        label: String,
        container: Color,
        content: Color,
        deepLink: String,
        context: Context,
        modifier: GlanceModifier = GlanceModifier,
    ) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(deepLink))
            .setPackage(context.packageName)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        Box(
            modifier = modifier
                .height(32.dp)
                .background(ColorProvider(container))
                .cornerRadius(9.dp)
                .padding(horizontal = 8.dp)
                .clickable(
                    onClick = actionStartActivity(intent, actionParametersOf()),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = TextStyle(
                    color = ColorProvider(content),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                ),
            )
        }
    }
}

class BalanceWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget = BalanceWidget()
}
