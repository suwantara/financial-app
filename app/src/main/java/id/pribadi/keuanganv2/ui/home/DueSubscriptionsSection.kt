package id.pribadi.keuanganv2.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.pribadi.keuanganv2.data.local.entity.SubscriptionEntity
import id.pribadi.keuanganv2.ui.theme.FinanceColors
import id.pribadi.keuanganv2.util.daysUntilDate
import id.pribadi.keuanganv2.util.formatDateDisplay
import id.pribadi.keuanganv2.domain.formatMoney
import id.pribadi.keuanganv2.domain.formatMoney

/** Alasan jatuh tempo singkat: hari ini, besok, terlewat, atau tanggalnya. */
private fun describeDueDate(isoDate: String): String {
    val days = daysUntilDate(isoDate)
    return when {
        days == 0L -> "Jatuh tempo hari ini"
        days == 1L -> "Jatuh tempo besok"
        days < 0 -> "Terlewat ${-days} hari"
        else -> formatDateDisplay(isoDate)
    }
}

/**
 * Kartu "Tagihan mendatang" di Beranda: langganan aktif dengan tagihan
 * dalam 30 hari. Garis tepi membawa status: koral = hari ini/terlewat.
 */
@Composable
fun DueSubscriptionsSection(
    dueSoon: List<SubscriptionEntity>,
    onPay: (String) -> Unit,
    modifier: Modifier = Modifier,
    hideAmounts: Boolean = false,
) {
    if (dueSoon.isEmpty()) return

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(FinanceColors.WarningContainer, RoundedCornerShape(20.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Schedule,
                    contentDescription = null,
                    tint = FinanceColors.OnWarningContainer,
                    modifier = Modifier.size(17.dp),
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = "Tagihan mendatang",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    letterSpacing = (-0.2).sp,
                )
                Text(
                    text = "Dalam 30 hari",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        dueSoon.forEach { subscription ->
            val urgent = daysUntilDate(subscription.nextDueDate) <= 0
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(16.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                    .padding(horizontal = 11.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Garis tepi membawa status, bukan dekorasi.
                Box(
                    modifier = Modifier
                        .size(width = 3.dp, height = 34.dp)
                        .background(
                            if (urgent) FinanceColors.ExpenseMark else FinanceColors.Warning,
                            RoundedCornerShape(4.dp),
                        ),
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = subscription.name,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                    )
                    Text(
                        text = describeDueDate(subscription.nextDueDate) +
                            if (hideAmounts) "" else " · " + formatMoney(subscription.amountRupiah, subscription.currencyCode),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (urgent) FontWeight.Bold else FontWeight.Normal,
                        color = if (urgent) FinanceColors.Negative else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Button(
                    onClick = { onPay(subscription.id) },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = FinanceColors.AccentSoft,
                        contentColor = FinanceColors.Accent,
                    ),
                    modifier = Modifier.height(48.dp),
                ) {
                    Text("Bayar", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold)
                    Spacer(modifier = Modifier.size(4.dp))
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
        }
    }
}
