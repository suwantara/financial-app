package id.pribadi.keuanganv2.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * Placeholder Fase 0: kerangka navigasi jalan dulu, isi layar menyusul
 * per fase. Setiap placeholder menyebut isi fase berikutnya supaya jelas.
 */
@Composable
private fun PlaceholderScreen(title: String, caption: String) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            text = caption,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
fun HomeScreen() {
    PlaceholderScreen(
        title = "Beranda",
        caption = "Fase 1: kartu saldo, meter anggaran, aksi cepat, transaksi terbaru.",
    )
}

@Composable
fun AnalyticsScreen() {
    PlaceholderScreen(
        title = "Analitik",
        caption = "Fase 3: grafik pengeluaran harian, breakdown kategori, tren bulan lalu.",
    )
}

@Composable
fun SubscriptionsScreen() {
    PlaceholderScreen(
        title = "Langganan",
        caption = "Fase 4: siklus tagihan, total aktif, alur Bayar.",
    )
}

@Composable
fun WalletScreen() {
    PlaceholderScreen(
        title = "Dompet",
        caption = "Fase 5: tumpukan kartu rekening dengan salin nomor.",
    )
}
