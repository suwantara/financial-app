package id.pribadi.keuanganv2.ui.planning

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Autorenew
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import id.pribadi.keuanganv2.ui.theme.FinanceColors

internal data class PlanningDestination(
    val title: String,
    val description: String,
    val action: String,
    val icon: ImageVector,
    val route: String,
)

@Composable
internal fun PlanningHomeScreen(onOpen: (String) -> Unit) {
    val destinations = listOf(
        PlanningDestination(
            "Anggaran kategori", "Atur batas belanja dan pantau sisa tiap kategori.", "Atur",
            Icons.Outlined.AccountBalanceWallet, "budgets",
        ),
        PlanningDestination(
            "Target tabungan", "Lacak progres menuju tujuan yang kamu rencanakan.", "Lihat",
            Icons.Outlined.Savings, "goals",
        ),
        PlanningDestination(
            "Langganan", "Kelola tagihan rutin dan catat pembayarannya.", "Kelola",
            Icons.AutoMirrored.Outlined.ReceiptLong, "subscriptions",
        ),
        PlanningDestination(
            "Transaksi berulang", "Jadwalkan pemasukan atau pengeluaran rutin.", "Atur",
            Icons.Outlined.Repeat, "recurring",
        ),
        PlanningDestination(
            "Utang & Piutang", "Pantau saldo pinjaman dan tanggal pembayaran.", "Lihat",
            Icons.Outlined.Payments, "loans",
        ),
    )

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Anggaran & Tagihan", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text(
                "Rencanakan pengeluaran, tabungan, dan pembayaran rutin.",
                style = MaterialTheme.typography.bodyMedium,
                color = FinanceColors.Muted,
            )
        }

        Surface(
            shape = MaterialTheme.shapes.large,
            color = FinanceColors.BalanceSurface,
            contentColor = FinanceColors.BalanceInk,
        ) {
            Row(
                Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.size(48.dp).background(FinanceColors.BalanceChip, RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Outlined.Autorenew, contentDescription = null, tint = Color(0xFF151713))
                }
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("Atur langkah berikutnya", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "Pilih salah satu rencana untuk mulai.",
                        style = MaterialTheme.typography.bodySmall,
                        color = FinanceColors.BalanceMuted,
                    )
                }
            }
        }

        Text("Rencana keuangan", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        destinations.forEach { destination ->
            Surface(
                modifier = Modifier.border(1.dp, FinanceColors.Line, MaterialTheme.shapes.large),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(start = 12.dp, top = 12.dp, end = 12.dp, bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier.size(44.dp).background(FinanceColors.AccentDeep, RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(destination.icon, contentDescription = null, tint = Color(0xFF151713))
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(destination.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(destination.description, style = MaterialTheme.typography.bodySmall, color = FinanceColors.Muted)
                    }
                    Button(
                        onClick = { onOpen(destination.route) },
                        modifier = Modifier.padding(start = 2.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = FinanceColors.AccentDeep,
                            contentColor = Color(0xFF151713),
                        ),
                    ) {
                        Text(destination.action, fontWeight = FontWeight.Bold)
                        Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = null, modifier = Modifier.padding(start = 4.dp).size(16.dp))
                    }
                }
            }
        }
    }
}
