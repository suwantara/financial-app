package id.pribadi.keuanganv2.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material3.Icon
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.pribadi.keuanganv2.data.TransactionType
import id.pribadi.keuanganv2.data.local.dao.TransactionWithCategory
import id.pribadi.keuanganv2.ui.theme.FinanceColors
import id.pribadi.keuanganv2.domain.formatMoney
import id.pribadi.keuanganv2.util.formatDayGroupLabel
import id.pribadi.keuanganv2.util.formatRupiah

data class DayGroup(
    val date: String,
    val label: String,
    var incomeRupiah: Long,
    var expenseRupiah: Long,
    val items: MutableList<TransactionWithCategory>,
)

/** Daftar terurut tanggal terbaru dulu; kelompokkan dengan menjaga urutan. */
fun groupByDay(transactions: List<TransactionWithCategory>): List<DayGroup> {
    val groups = mutableListOf<DayGroup>()
    for (item in transactions) {
        val transaction = item.transaction
        val income = if (!transaction.isReconciliation && transaction.type == TransactionType.INCOME) transaction.amountRupiah else 0L
        val expense = if (!transaction.isReconciliation && transaction.type == TransactionType.EXPENSE) transaction.amountRupiah else transaction.adminFee
        val last = groups.lastOrNull()
        if (last != null && last.date == item.transaction.occurredAt) {
            last.items.add(item)
            last.incomeRupiah += income
            last.expenseRupiah += expense
            continue
        }
        groups.add(
            DayGroup(
                date = item.transaction.occurredAt,
                label = formatDayGroupLabel(item.transaction.occurredAt),
                incomeRupiah = income,
                expenseRupiah = expense,
                items = mutableListOf(item),
            ),
        )
    }
    return groups
}

/** Daftar transaksi terkelompok per tanggal, dipakai Beranda dan Riwayat. */
@Composable
fun TransactionGroups(
    recent: List<TransactionWithCategory>,
    onOpenTransaction: (String) -> Unit,
    hideAmounts: Boolean = false,
) {
    val groups = remember(recent) { groupByDay(recent) }
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        groups.forEach { group ->
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = group.label.lowercase().replaceFirstChar { it.uppercase() },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (!hideAmounts && group.incomeRupiah > 0) {
                            Text(
                                text = "+${formatRupiah(group.incomeRupiah)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = FinanceColors.Income,
                            )
                        }
                        if (!hideAmounts && group.expenseRupiah > 0) {
                            Text(
                                text = "−${formatRupiah(group.expenseRupiah)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = FinanceColors.Negative,
                            )
                        }
                    }
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest, RoundedCornerShape(20.dp))
                        .padding(vertical = 8.dp),
                ) {
                    group.items.forEachIndexed { index, item ->
                        TransactionRow(
                            item = item,
                            onClick = { onOpenTransaction(item.transaction.id) },
                            hideAmounts = hideAmounts,
                        )
                        if (index < group.items.lastIndex) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(1.dp)
                                    .background(MaterialTheme.colorScheme.outlineVariant),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun TransactionRow(
    item: TransactionWithCategory,
    hideAmounts: Boolean,
    onClick: () -> Unit,
) {
    val income = item.transaction.type == TransactionType.INCOME
    val transfer = item.transaction.type == TransactionType.TRANSFER
    val adjustment = item.transaction.isReconciliation
    val prefix = if (transfer) "↔ " else if (income) "+" else "−"
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                onClick = onClick,
                onClickLabel = "Buka ${item.transaction.title}",
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(11.dp),
    ) {
        Box {
            CategoryIcon(
                categoryId = item.transaction.categoryId,
                categoryName = item.categoryName ?: "Kategori",
                type = item.transaction.type,
                size = 44.dp,
            )
            if (item.hasAttachment) {
                Icon(
                    Icons.Filled.AttachFile,
                    contentDescription = "Memiliki lampiran",
                    modifier = Modifier.align(Alignment.BottomEnd).size(16.dp),
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = item.transaction.title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = FinanceColors.Ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = if (transfer) listOfNotNull(item.walletName, item.targetWalletName).joinToString(" → ")
                else listOfNotNull(
                    if (item.isSplit) "Beberapa kategori" else item.categoryName, item.walletName,
                ).joinToString(" · "),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
            val fee = item.transaction.walletAdminFee ?: item.transaction.adminFee
            if (transfer && fee > 0L && !hideAmounts) {
                Text(
                    "Biaya admin ${formatMoney(fee, item.walletCurrency ?: "IDR")}",
                    style = MaterialTheme.typography.labelSmall,
                    color = FinanceColors.Negative,
                )
            }
            item.tagNames?.let {
                Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
        }
        Text(
            text = if (hideAmounts) "••••••" else prefix + formatMoney(item.transaction.walletAmount ?: item.transaction.amountRupiah, item.walletCurrency ?: "IDR"),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.ExtraBold,
            color = if (transfer || adjustment) FinanceColors.Lavender else if (income) FinanceColors.Income else FinanceColors.Negative,
        )
    }
}
