package id.pribadi.keuanganv2.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import id.pribadi.keuanganv2.ui.theme.FinanceColors
import id.pribadi.keuanganv2.util.formatMonth

/**
 * Pemilih bulan tipis: panah kecil tanpa kotak latar. Target sentuh tetap
 * 48 dp lewat IconButton; hanya ikon yang diperkecil agar tenang.
 */
@Composable
fun MonthSelector(
    year: Int,
    month: Int,
    onMoveMonth: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.offset(x = (-8).dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        IconButton(onClick = { onMoveMonth(-1) }) {
            Icon(
                imageVector = Icons.Filled.KeyboardArrowLeft,
                contentDescription = "Bulan sebelumnya",
                modifier = Modifier.size(18.dp),
                tint = FinanceColors.Muted,
            )
        }
        Text(
            text = formatMonth(year, month),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = FinanceColors.Ink,
        )
        IconButton(onClick = { onMoveMonth(1) }) {
            Icon(
                imageVector = Icons.Filled.KeyboardArrowRight,
                contentDescription = "Bulan berikutnya",
                modifier = Modifier.size(18.dp),
                tint = FinanceColors.Muted,
            )
        }
    }
}
