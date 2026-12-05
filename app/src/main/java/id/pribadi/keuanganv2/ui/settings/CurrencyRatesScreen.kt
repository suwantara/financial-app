package id.pribadi.keuanganv2.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import id.pribadi.keuanganv2.KeuanganApplication
import id.pribadi.keuanganv2.data.local.entity.CurrencyRate
import id.pribadi.keuanganv2.data.local.entity.CurrencyRateHistory
import id.pribadi.keuanganv2.reminder.CurrencyRateWorker
import id.pribadi.keuanganv2.ui.components.SettingsSubHeader
import id.pribadi.keuanganv2.ui.theme.FinanceColors
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.util.Locale

@Composable
fun CurrencyRatesScreen(onBack: () -> Unit) {
    val app = LocalContext.current.applicationContext as KeuanganApplication
    val rates by app.walletRepository.observeRates().collectAsState(initial = emptyList())
    val history by app.walletRepository.observeRateHistory().collectAsState(initial = emptyList())
    val automaticCurrencies by app.walletRepository.observeAutomaticRateCurrencies().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    var refreshRequested by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            SettingsSubHeader("Kurs mata uang", onBack)
            Text(
                "Kurs terakhir tersimpan di perangkat dan tetap tersedia saat offline.",
                style = MaterialTheme.typography.bodyMedium,
                color = FinanceColors.Muted,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
        item {
            Button(
                onClick = {
                    CurrencyRateWorker.refreshWhenOnline(app, force = true)
                    refreshRequested = true
                },
                modifier = Modifier.fillMaxWidth(),
                colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                    containerColor = FinanceColors.AccentFill,
                    contentColor = FinanceColors.OnAccentFill,
                ),
            ) {
                Text("Perbarui kurs sekarang")
            }
            Text(
                if (refreshRequested) "Permintaan pembaruan dikirim. Jika perangkat offline, proses menunggu jaringan. Kurs ini referensi, bukan harga real-time."
                else "Pembaruan otomatis harian dari Frankfurter berjalan saat jaringan tersedia. Kurs ini referensi, bukan harga real-time.",
                style = MaterialTheme.typography.bodySmall,
                color = FinanceColors.Muted,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
            )
        }

        item { Text("Kurs aktif", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) }
        if (rates.isEmpty()) {
            item {
                Text(
                    "Kurs belum tersimpan. Hubungkan perangkat ke internet untuk mengambil kurs pertama.",
                    color = FinanceColors.Muted,
                    modifier = Modifier.padding(vertical = 12.dp),
                )
            }
        } else {
            items(rates.sortedBy { it.currency }, key = { it.currency }) { rate ->
                ActiveRateCard(
                    rate = rate,
                    canUseAutomatic = rate.currency in automaticCurrencies,
                    onUseAutomatic = { scope.launch { app.walletRepository.useAutomaticRate(rate.currency) } },
                )
            }
        }

        item {
            Text(
                "Riwayat kurs",
                Modifier.padding(top = 8.dp),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
        }
        if (history.isEmpty()) {
            item { Text("Riwayat akan muncul setelah kurs diperbarui.", color = FinanceColors.Muted) }
        } else {
            items(history, key = { "${it.currency}-${it.rateDate}-${it.source}" }) { snapshot ->
                RateHistoryRow(snapshot)
            }
        }
    }
}

@Composable
private fun ActiveRateCard(rate: CurrencyRate, canUseAutomatic: Boolean, onUseAutomatic: () -> Unit) {
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface) {
        Column(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(rate.currency, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(if (rate.isManual) "Manual" else "Otomatis", color = FinanceColors.Accent, style = MaterialTheme.typography.labelLarge)
            }
            Text("1 ${rate.currency} = Rp ${formatRate(rate.rate)}", style = MaterialTheme.typography.titleSmall)
            Text(
                "Tanggal kurs: ${if (rate.rateDate.isBlank()) "Belum diketahui" else id.pribadi.keuanganv2.util.formatDateDisplay(rate.rateDate)}",
                color = FinanceColors.Muted,
                style = MaterialTheme.typography.bodySmall,
            )
            if (rate.isManual && !canUseAutomatic) {
                Text("Kurs otomatis belum tersimpan; nilai manual ini tetap dipakai.", color = FinanceColors.Muted, style = MaterialTheme.typography.bodySmall)
            }
            if (rate.isManual && canUseAutomatic) {
                OutlinedButton(onClick = onUseAutomatic) { Text("Gunakan kurs otomatis") }
            }
        }
    }
}

@Composable
private fun RateHistoryRow(snapshot: CurrencyRateHistory) {
    Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surface) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("${snapshot.currency} · ${id.pribadi.keuanganv2.util.formatDateDisplay(snapshot.rateDate)}", fontWeight = FontWeight.SemiBold)
                Text(if (snapshot.source == "auto") "Kurs referensi otomatis" else "Koreksi manual", color = FinanceColors.Muted, style = MaterialTheme.typography.bodySmall)
            }
            Text("Rp ${formatRate(snapshot.rate)}", style = MaterialTheme.typography.labelLarge)
        }
    }
}

private fun formatRate(value: String): String = runCatching {
    NumberFormat.getNumberInstance(Locale.forLanguageTag("id-ID")).apply {
        maximumFractionDigits = 2
        minimumFractionDigits = 0
    }.format(BigDecimal(value).setScale(2, RoundingMode.HALF_UP))
}.getOrDefault(value)
