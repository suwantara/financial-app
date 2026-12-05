package id.pribadi.keuanganv2.ui.subscription

import androidx.compose.foundation.background
import id.pribadi.keuanganv2.data.subscriptionCycles
import id.pribadi.keuanganv2.domain.formatMoney
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.pribadi.keuanganv2.data.local.entity.SubscriptionEntity
import id.pribadi.keuanganv2.ui.theme.FinanceColors
import id.pribadi.keuanganv2.util.formatDateDisplay
import id.pribadi.keuanganv2.util.formatRupiah
import id.pribadi.keuanganv2.util.daysUntilDate

@Composable
fun SubscriptionsScreen(
    onCreate: () -> Unit,
    onEdit: (String) -> Unit,
    onPay: (String) -> Unit,
    viewModel: SubscriptionsViewModel,
    onBack: (() -> Unit)? = null,
) {
    val state by viewModel.uiState.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                onBack?.let { back ->
                    IconButton(onClick = back) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Kembali",
                            tint = FinanceColors.Ink,
                        )
                    }
                }
                Text(
                    text = "Langganan",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    letterSpacing = (-0.3).sp,
                )
            }
            Text(
                text = "Pantau nominal dan tanggal tagihan berikutnya di satu tempat.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Button(
            onClick = onCreate,
            enabled = !state.isLoading,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = FinanceColors.AccentFill,
                contentColor = FinanceColors.OnAccentFill,
            ),
            modifier = Modifier.height(56.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.Repeat,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.size(10.dp))
            Text("Tambah langganan", fontWeight = FontWeight.ExtraBold)
        }

        state.error?.let { message ->
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
        }

        when {
            state.isLoading && state.subscriptions.isEmpty() -> Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = FinanceColors.Accent)
            }

            state.subscriptions.isEmpty() -> Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(20.dp))
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Belum ada langganan",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "Simpan layanan bulanan atau tahunan untuk mengingat nominal dan tanggal tagihan berikutnya.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }

            else -> {
                if (state.activeCount > 0) {
                    TotalCard(state.activeCount, state.annualProjectedRupiah, state.missingRates)
                }
                state.subscriptions.forEach { subscription ->
                    SubscriptionCard(
                        subscription = subscription,
                        categoryName = state.categoriesById[subscription.categoryId] ?: "Kategori",
                        onEdit = { onEdit(subscription.id) },
                        onPay = { onPay(subscription.id) },
                        onToggleActive = { active ->
                            viewModel.setActive(subscription.id, active)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun TotalCard(activeCount: Int, annualProjectedRupiah: Long, missingRates: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(FinanceColors.LavenderSoft, RoundedCornerShape(16.dp))
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.Repeat,
                contentDescription = null,
                tint = FinanceColors.Lavender,
                modifier = Modifier.size(18.dp),
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "Total tagihan aktif",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "${formatRupiah(annualProjectedRupiah / 12)} / bulan",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "${formatRupiah(annualProjectedRupiah)} / tahun · $activeCount aktif",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (missingRates) Text("Tambahkan kurs agar proyeksi mencakup semua langganan.")
        }
    }
}

@Composable
private fun SubscriptionCard(
    subscription: SubscriptionEntity,
    categoryName: String,
    onEdit: () -> Unit,
    onPay: () -> Unit,
    onToggleActive: (Boolean) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(20.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(FinanceColors.AccentSoft, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Repeat,
                    contentDescription = null,
                    tint = FinanceColors.Accent,
                    modifier = Modifier.size(20.dp),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = subscription.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    letterSpacing = (-0.2).sp,
                    maxLines = 1,
                )
                Text(
                    text = "$categoryName · ${subscriptionCycles[subscription.cycle] ?: "Bulanan"}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = if (subscription.isActive) "Aktif" else "Dijeda",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.ExtraBold,
                color = if (subscription.isActive) FinanceColors.Accent else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .background(
                        if (subscription.isActive) FinanceColors.AccentSoft else FinanceColors.SurfaceMuted,
                        RoundedCornerShape(12.dp),
                    )
                    .padding(horizontal = 8.dp, vertical = 6.dp),
            )
        }

        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = formatMoney(subscription.amountRupiah, subscription.currencyCode),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface,
                letterSpacing = (-0.4).sp,
            )
            Text(
                text = when (subscription.cycle) {
                    "weekly" -> "/ minggu"
                    "quarterly" -> "/ kuartal"
                    "yearly" -> "/ tahun"
                    else -> "/ bulan"
                },
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(
                imageVector = Icons.Filled.CalendarMonth,
                contentDescription = null,
                tint = FinanceColors.Lavender,
                modifier = Modifier.size(15.dp),
            )
            Text(
                text = "Tagihan berikutnya · ${formatDateDisplay(subscription.nextDueDate)}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        val remainingDays = daysUntilDate(subscription.nextDueDate)
        if (subscription.isActive && remainingDays <= 3L) {
            val overdue = remainingDays < 0
            val label = when {
                overdue -> "Terlambat"
                remainingDays == 0L -> "Hari ini"
                else -> "Dalam $remainingDays hari"
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (overdue) FinanceColors.OnNegativeSoft else FinanceColors.OnWarningContainer,
                modifier = Modifier
                    .background(if (overdue) FinanceColors.NegativeSoft else FinanceColors.WarningContainer, RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }

        subscription.note?.let { note ->
            Text(
                text = note,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
            if (subscription.isActive) {
                Button(
                    onClick = onPay,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = FinanceColors.AccentFill,
                        contentColor = FinanceColors.OnAccentFill,
                    ),
                    modifier = Modifier.height(48.dp).weight(1f),
                ) {
                    Text("Bayar", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                }
            }
            OutlinedButton(
                onClick = onEdit,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.height(48.dp).weight(1f),
            ) {
                Text("Ubah", fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
                onClick = { onToggleActive(!subscription.isActive) },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.height(48.dp).weight(1f),
            ) {
                Text(
                    text = if (subscription.isActive) "Jeda" else "Aktifkan",
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}
