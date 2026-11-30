package id.pribadi.keuanganv2.ui.subscription

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
@Composable
fun SubscriptionPaymentScreen(
    subscriptionId: String,
    onFinished: () -> Unit,
) {
    val application = androidx.compose.ui.platform.LocalContext.current.applicationContext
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

        else -> Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(FinanceColors.LavenderSoft, RoundedCornerShape(20.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = "Catat pembayaran",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    letterSpacing = (-0.3).sp,
                )
                Text(
                    text = "Pembayaran ini akan dicatat sebagai pengeluaran dan jadwal langganan akan dimajukan setelah disimpan.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            val formViewModel: TransactionFormViewModel = viewModel(
                key = "pay_$subscriptionId",
                factory = TransactionFormViewModel.factory(
                    application = application,
                    transactionId = null,
                    fixedType = "expense",
                    onSaved = onFinished,
                    prefill = TransactionPrefill(
                        amountRupiah = loaded.amountRupiah,
                        title = loaded.name,
                        categoryId = loaded.categoryId,
                        occurredAt = null,
                        note = loaded.note,
                    ),
                    payment = SubscriptionPaymentContext(
                        subscriptionId = loaded.id,
                        billingDueDate = loaded.nextDueDate,
                    ),
                ),
            )
            TransactionFormScreen(
                fixedType = "expense",
                transactionId = null,
                onSaved = onFinished,
                viewModel = formViewModel,
            )
        }
    }
}
