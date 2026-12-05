package id.pribadi.keuanganv2.ui.planning

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.pribadi.keuanganv2.ui.theme.FinanceColors

internal data class PlanningDestination(
    val title: String,
    val description: String,
    val icon: ImageVector,
    val tint: Color,
    val route: String,
)

/**
 * Menu perencanaan sebagai daftar bergrup: satu baris satu tujuan, tanpa
 * banner dan tanpa tombol per kartu. Peran warna tetap: limau tabungan,
 * lavender tagihan, koral pinjaman.
 */
@Composable
internal fun PlanningHomeScreen(onOpen: (String) -> Unit) {
    val plans = listOf(
        PlanningDestination(
            "Anggaran kategori", "Batas belanja dan sisa tiap kategori",
            Icons.Outlined.AccountBalanceWallet, FinanceColors.Accent, "budgets",
        ),
        PlanningDestination(
            "Target tabungan", "Progres menuju tujuan yang direncanakan",
            Icons.Outlined.Savings, FinanceColors.Income, "goals",
        ),
        PlanningDestination(
            "Langganan", "Tagihan rutin dan catatan pembayarannya",
            Icons.AutoMirrored.Outlined.ReceiptLong, FinanceColors.Lavender, "subscriptions",
        ),
    )
    val routines = listOf(
        PlanningDestination(
            "Transaksi berulang", "Jadwal pemasukan atau pengeluaran rutin",
            Icons.Outlined.Repeat, FinanceColors.Muted, "recurring",
        ),
        PlanningDestination(
            "Utang & piutang", "Saldo pinjaman dan tanggal pembayaran",
            Icons.Outlined.Payments, FinanceColors.Negative, "loans",
        ),
    )

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                "Anggaran & Tagihan",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                "Rencanakan pengeluaran, tabungan, dan pembayaran rutin.",
                style = MaterialTheme.typography.bodySmall,
                color = FinanceColors.Muted,
            )
        }

        PlanningGroup("RENCANA", plans, onOpen)
        PlanningGroup("RUTIN", routines, onOpen)
    }
}

@Composable
private fun PlanningGroup(
    label: String,
    destinations: List<PlanningDestination>,
    onOpen: (String) -> Unit,
) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            letterSpacing = 1.4.sp,
            color = FinanceColors.Muted,
            modifier = Modifier.padding(bottom = 2.dp),
        )
        destinations.forEachIndexed { index, destination ->
            if (index > 0) HorizontalDivider(color = FinanceColors.Line)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpen(destination.route) }
                    .padding(vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .size(36.dp)
                        .background(FinanceColors.SurfaceRaised, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = destination.icon,
                        contentDescription = null,
                        modifier = Modifier.size(19.dp),
                        tint = destination.tint,
                    )
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        destination.title,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = FinanceColors.Ink,
                    )
                    Text(
                        destination.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = FinanceColors.Muted,
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = FinanceColors.Muted,
                )
            }
        }
    }
}
