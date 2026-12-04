package id.pribadi.keuanganv2.ui.transaction

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import id.pribadi.keuanganv2.data.local.entity.SubscriptionEntity
import id.pribadi.keuanganv2.domain.InvoiceFields
import id.pribadi.keuanganv2.util.formatRupiah
import id.pribadi.keuanganv2.domain.parseRate
import java.math.RoundingMode

internal data class InvoiceReviewState(
    val source: Uri,
    val pdf: Boolean,
    val fields: InvoiceFields,
    val match: SubscriptionEntity?,
    val savedRate: String?,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun InvoiceReview(
    state: InvoiceReviewState,
    onDismiss: () -> Unit,
    onApply: (Long?, Boolean, String?) -> Unit,
) {
    val fields = state.fields
    var rate by rememberSaveable(state.source) { mutableStateOf(state.savedRate.orEmpty()) }
    val parsedRate = parseRate(rate)
    val converted = fields.amount?.let { amount ->
        val idr = if (fields.currency == "IDR") amount else
            parsedRate?.multiply(amount) ?: return@let null
        runCatching { idr.setScale(0, RoundingMode.HALF_UP).longValueExact() }.getOrNull()?.takeIf { it > 0 }
    }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Periksa hasil pindai", style = MaterialTheme.typography.titleLarge)
            Text("Hasil pindai otomatis. Periksa kembali sebelum menyimpan.")
            fields.merchant?.let { Text("Merchant · $it") }
            fields.date?.let { Text("Tanggal · $it") }
            fields.amount?.let { Text("Nominal asli · ${fields.currency} ${it.toPlainString()}") }
            fields.tax?.let { Text("Pajak · ${fields.currency} ${it.toPlainString()}") }
            if (fields.currency != "IDR" && fields.amount != null) {
                OutlinedTextField(
                    value = rate,
                    onValueChange = { if (it.length <= 18) rate = it },
                    label = { Text("Kurs IDR per ${fields.currency}") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
                converted?.let { Text("Hasil konversi · ${formatRupiah(it)}") }
            }
            state.match?.let { match ->
                Text("Cocok dengan langganan ${match.name}. Tandai periode ini lunas?")
                TextButton(onClick = { onApply(converted, true, parsedRate?.toPlainString()) }) {
                    Text("Periksa pelunasan")
                }
            }
            TextButton(onClick = { onApply(converted, false, parsedRate?.toPlainString()) }) {
                Text("Gunakan hasil pindai")
            }
        }
    }
}
