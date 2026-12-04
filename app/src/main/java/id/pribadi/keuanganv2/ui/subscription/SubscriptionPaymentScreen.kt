package id.pribadi.keuanganv2.ui.subscription

import android.content.Intent
import android.net.Uri
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import id.pribadi.keuanganv2.domain.formatMoney
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.platform.LocalContext
import id.pribadi.keuanganv2.data.isValidPaymentUrl
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import id.pribadi.keuanganv2.KeuanganApplication
import id.pribadi.keuanganv2.data.local.entity.SubscriptionEntity
import id.pribadi.keuanganv2.ui.theme.FinanceColors
import id.pribadi.keuanganv2.ui.transaction.SubscriptionPaymentContext
import id.pribadi.keuanganv2.ui.transaction.TransactionFormScreen
import id.pribadi.keuanganv2.ui.transaction.TransactionFormViewModel
import id.pribadi.keuanganv2.ui.transaction.TransactionPrefill

/**
 * Alur Bayar langganan: form transaksi terisi otomatis dari langganan,
 * jenis terkunci pengeluaran, dan Simpan menjalankan recordSubscriptionPayment
 * (anti-duplikat + tanggal tagihan maju dalam satu transaksi database).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubscriptionPaymentScreen(
    subscriptionId: String,
    onFinished: () -> Unit,
) {
    val context = LocalContext.current
    val application = context.applicationContext
            as KeuanganApplication

    var subscription by remember { mutableStateOf<SubscriptionEntity?>(null) }
    var loadError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(subscriptionId) {
        subscription = application.subscriptionRepository.getSubscription(subscriptionId)
        if (subscription == null) {
            loadError = "Langganan tidak ditemukan."
        }
    }

    val loaded = subscription
    when {
        loaded == null && loadError == null -> Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            CircularProgressIndicator(color = FinanceColors.Accent)
        }

        loaded == null -> Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = loadError ?: "Langganan tidak ditemukan.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
            TextButton(onClick = onFinished) {
                Text("Kembali")
            }
        }

        else -> {
            val formViewModel: TransactionFormViewModel = viewModel(
                key = "pay_$subscriptionId",
                factory = TransactionFormViewModel.factory(
                    application = application,
                    transactionId = null,
                    fixedType = "expense",
                    onSaved = onFinished,
                    prefill = TransactionPrefill(
                        amountRupiah = loaded.amountRupiah,
                        currency = loaded.currencyCode,
                        title = loaded.name,
                        categoryId = loaded.categoryId,
                        note = loaded.note,
                    ),
                    payment = SubscriptionPaymentContext(loaded.id, loaded.nextDueDate),
                ),
            )
            val busy by formViewModel.isBusy.collectAsState()
            val walletCurrency by formViewModel.currency.collectAsState()
            var rate by remember(subscriptionId) { mutableStateOf("") }
            var linkError by remember { mutableStateOf(false) }
            ModalBottomSheet(onDismissRequest = { if (!busy) onFinished() }) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                    if (loaded.currencyCode != "IDR") {
                        Text("Tagihan · ${formatMoney(loaded.amountRupiah, loaded.currencyCode)}")
                        if (walletCurrency == "IDR") {
                            OutlinedTextField(
                                value = rate,
                                onValueChange = { value ->
                                    rate = value.take(24)
                                    formViewModel.applyBillingRate(rate)
                                },
                                enabled = !busy,
                                singleLine = true,
                                label = { Text("Koreksi kurs IDR per ${loaded.currencyCode}") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                    loaded.paymentUrl?.takeIf(::isValidPaymentUrl)?.let { url ->
                        TextButton(onClick = {
                            linkError = runCatching {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                                    .addCategory(Intent.CATEGORY_BROWSABLE)
                                context.startActivity(intent)
                            }.isFailure
                        }) { Text("Buka Aplikasi/Web") }
                    }
                    if (linkError) Text("Tautan tidak dapat dibuka.", color = MaterialTheme.colorScheme.error)
                }
                TransactionFormScreen(
                    fixedType = "expense",
                    transactionId = null,
                    onSaved = onFinished,
                    viewModel = formViewModel,
                )
            }
        }
    }
}
