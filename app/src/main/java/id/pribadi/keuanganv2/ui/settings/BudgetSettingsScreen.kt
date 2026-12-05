package id.pribadi.keuanganv2.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.pribadi.keuanganv2.KeuanganApplication
import id.pribadi.keuanganv2.ui.components.SettingsSubHeader
import id.pribadi.keuanganv2.ui.components.rememberMaskedField
import id.pribadi.keuanganv2.ui.theme.FinanceColors
import id.pribadi.keuanganv2.util.formatAmountInput
import id.pribadi.keuanganv2.util.formatRupiah
import id.pribadi.keuanganv2.util.parseRupiahInput
import kotlinx.coroutines.launch

/**
 * Editor anggaran bulanan: batas pengeluaran yang ditampilkan sebagai meter
 * pemakaian di kartu saldo Beranda. Regresi: kartu anggaran lama hilang
 * saat restrukturisasi Lainnya; sub-layar ini mengembalikannya sesuai
 * arsitektur route yang sekarang.
 */
@Composable
fun BudgetSettingsScreen(onBack: () -> Unit) {
    val app = LocalContext.current.applicationContext as KeuanganApplication
    val repository = app.repository
    val scope = rememberCoroutineScope()

    var current by remember { mutableStateOf<Long?>(null) }
    var input by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        current = repository.getMonthlyBudget()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        SettingsSubHeader(title = "Anggaran bulanan", onBack = onBack)

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Batas pengeluaran tiap bulan. Setelah diset, meter pemakaian tampil di kartu saldo Beranda.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            current?.let { active ->
                Text(
                    text = "Anggaran aktif: ${formatRupiah(active)} / bulan",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = FinanceColors.Accent,
                )
            }
        }

        // Nominal dengan mask "12.000.000" dan kursor aman, gaya form transaksi.
        val (budgetField, onBudgetField) = rememberMaskedField(
            value = input,
            onValueChange = { input = it },
            mask = { formatAmountInput(it) },
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(16.dp))
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Rp",
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                color = FinanceColors.Accent,
            )
            androidx.compose.foundation.text.BasicTextField(
                value = budgetField,
                onValueChange = onBudgetField,
                singleLine = true,
                textStyle = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                ),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                modifier = Modifier.weight(1f),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    val parsed = parseRupiahInput(input)
                    if (parsed == null) {
                        error = "Masukkan nominal anggaran yang valid, minimal Rp 1."
                    } else {
                        scope.launch {
                            repository.setMonthlyBudget(parsed)
                            current = parsed
                            error = null
                            message = "Anggaran ${formatRupiah(parsed)} / bulan tersimpan."
                        }
                    }
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = FinanceColors.AccentFill,
                    contentColor = FinanceColors.OnAccentFill,
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
            ) {
                Text("Simpan anggaran", fontWeight = FontWeight.Bold)
            }
            if (current != null) {
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            repository.setMonthlyBudget(null)
                            current = null
                            input = ""
                            error = null
                            message = "Anggaran dinonaktifkan."
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .width(150.dp)
                        .height(48.dp),
                ) {
                    Text("Hapus", color = FinanceColors.Negative)
                }
            }
        }

        message?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        error?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}
