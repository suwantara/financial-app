package id.pribadi.keuanganv2.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Fastfood
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.Work
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.times
import id.pribadi.keuanganv2.ui.theme.FinanceColors

/**
 * Ikon per kategori bawaan; kategori buatan memakai huruf awal. Warna tile
 * mengikuti jenis (limau = pemasukan, koral = pengeluaran), persis seperti
 * aturan di docs/DESIGN.md.
 */
private val categoryIcons: Map<String, ImageVector> = mapOf(
    "income-salary" to Icons.Outlined.Payments,
    "income-business" to Icons.Outlined.Work,
    "income-gift" to Icons.Outlined.CardGiftcard,
    "income-other" to Icons.Outlined.Category,
    "expense-food" to Icons.Outlined.Fastfood,
    "expense-transport" to Icons.Outlined.DirectionsCar,
    "expense-shopping" to Icons.Outlined.ShoppingBag,
    "expense-bills" to Icons.Outlined.ReceiptLong,
    "expense-health" to Icons.Outlined.MedicalServices,
    "expense-home" to Icons.Outlined.Home,
    "expense-entertainment" to Icons.Outlined.SportsEsports,
    "expense-subscriptions" to Icons.Outlined.Repeat,
    "expense-other" to Icons.Outlined.Circle,
)

@Composable
fun CategoryIcon(
    categoryId: String,
    categoryName: String,
    type: String,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
) {
    val income = type == "income"
    val background = if (income) FinanceColors.IncomeContainer else FinanceColors.NegativeSoft
    val foreground = if (income) FinanceColors.Income else FinanceColors.Negative
    val icon = categoryIcons[categoryId]

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(size / 3))
            .background(background),
        contentAlignment = Alignment.Center,
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = foreground,
                modifier = Modifier.size(size * 0.48f),
            )
        } else {
            Text(
                text = categoryName.trim().take(1).uppercase(),
                color = foreground,
                fontWeight = FontWeight.Bold,
                fontSize = (size.value * 0.4f).sp,
            )
        }
    }
}
