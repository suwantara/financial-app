package id.pribadi.keuanganv2.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import id.pribadi.keuanganv2.R

@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
private val Inter = FontFamily(
    listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold, FontWeight.ExtraBold)
        .map { weight ->
            Font(
                resId = R.font.inter,
                weight = weight,
                variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
            )
        },
)

private fun TextStyle.finance() = copy(fontFamily = Inter, fontFeatureSettings = "tnum")

private val defaults = Typography()

val Typography = Typography(
    displayLarge = defaults.displayLarge.finance(),
    displayMedium = defaults.displayMedium.finance(),
    displaySmall = defaults.displaySmall.finance().copy(fontSize = 32.sp, lineHeight = 40.sp, fontWeight = FontWeight.Bold),
    headlineLarge = defaults.headlineLarge.finance(),
    headlineMedium = defaults.headlineMedium.finance(),
    headlineSmall = defaults.headlineSmall.finance().copy(fontSize = 20.sp, lineHeight = 28.sp, fontWeight = FontWeight.SemiBold),
    titleLarge = defaults.titleLarge.finance().copy(fontSize = 20.sp, lineHeight = 28.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = defaults.titleMedium.finance().copy(fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold),
    titleSmall = defaults.titleSmall.finance(),
    bodyLarge = defaults.bodyLarge.finance(),
    bodyMedium = defaults.bodyMedium.finance().copy(fontSize = 15.sp, lineHeight = 22.sp, fontWeight = FontWeight.Medium),
    bodySmall = defaults.bodySmall.finance(),
    labelLarge = defaults.labelLarge.finance(),
    labelMedium = defaults.labelMedium.finance(),
    labelSmall = defaults.labelSmall.finance().copy(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Normal),
)
