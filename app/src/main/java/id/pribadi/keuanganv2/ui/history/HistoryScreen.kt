package id.pribadi.keuanganv2.ui.history

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import id.pribadi.keuanganv2.data.TransactionType
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import id.pribadi.keuanganv2.ui.components.MonthSelector
import id.pribadi.keuanganv2.ui.components.SettingsSubHeader
import id.pribadi.keuanganv2.ui.components.TransactionGroups
import id.pribadi.keuanganv2.ui.theme.FinanceColors
import id.pribadi.keuanganv2.util.formatMonth

/**
 * Riwayat transaksi bulan terpilih: daftar penuh tanpa batas jumlah,
 * navigasi bulan dengan tombol panah seperti Beranda.
 */
@Composable
fun HistoryScreen(
    viewModel: HistoryViewModel,
    onBack: (() -> Unit)?,
    onOpenTransaction: (String) -> Unit,
) {
    val state by viewModel.uiState.collectAsState()
    val monthSelection by viewModel.monthSelection.collectAsState()
    var query by rememberSaveable { mutableStateOf("") }
    var typeFilter by rememberSaveable { mutableStateOf<String?>(null) }
    val search = query.trim().removePrefix("#")
    val matches = state.transactions.filter {
        (typeFilter == null || it.transaction.type == typeFilter) && (search.isEmpty() || listOfNotNull(
            it.transaction.title, it.categoryName, it.walletName, it.targetWalletName, it.tagNames,
            when (it.transaction.type) {
                TransactionType.INCOME -> "Pemasukan"
                TransactionType.TRANSFER -> "Transfer"
                else -> "Pengeluaran"
            },
        ).any { label -> label.contains(search, ignoreCase = true) })
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (onBack == null) {
            Text("Transaksi", style = MaterialTheme.typography.titleLarge)
        } else {
            SettingsSubHeader(title = "Riwayat transaksi", onBack = onBack)
        }

        MonthSelector(
            year = monthSelection.first,
            month = monthSelection.second,
            onMoveMonth = viewModel::moveMonth,
        )

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text("Cari transaksi, dompet, atau tag") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Hapus pencarian",
                            tint = FinanceColors.Muted,
                        )
                    }
                }
            },
        )

        androidx.compose.foundation.layout.FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf(
                null to "Semua",
                TransactionType.EXPENSE to "Pengeluaran",
                TransactionType.INCOME to "Pemasukan",
                TransactionType.TRANSFER to "Transfer",
            ).forEach { (value, label) ->
                val selected = typeFilter == value
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) FinanceColors.Accent else FinanceColors.Muted,
                    modifier = Modifier
                        .clickable { typeFilter = value }
                        .background(
                            if (selected) FinanceColors.AccentSoft else MaterialTheme.colorScheme.surface,
                            RoundedCornerShape(12.dp),
                        )
                        .heightIn(min = 48.dp)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                )
            }
        }

        when {
            state.isLoading -> Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = FinanceColors.Accent)
            }

            matches.isEmpty() -> Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(20.dp))
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Tidak ada transaksi",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = if (search.isEmpty() && typeFilter == null) {
                        "Belum ada transaksi pada ${formatMonth(state.year, state.month)}."
                    } else {
                        "Tidak ada transaksi yang cocok dengan pencarian atau filter."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }

            else -> TransactionGroups(
                recent = matches,
                onOpenTransaction = onOpenTransaction,
            )
        }
    }
}
