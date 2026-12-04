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

// Angka uang selalu tabular agar kolom nominal tidak bergoyang.
private fun TextStyle.finance() = copy(fontFamily = Inter, fontFeatureSettings = "tnum")

private val defaults = Typography()

/**
 * Skala tipografi jurnal: satu angka besar sebagai fokus layar, judul bagian
 * tenang, label kecil berjarak untuk pemisah. Uang memakai letterSpacing
 * negatif tipis agar terasa seperti cetakan laporan, bukan teks biasa.
 */
val Typography = Typography(
    displayLarge = defaults.displayLarge.finance().copy(
        fontSize = 52.sp, lineHeight = 56.sp, fontWeight = FontWeight.Bold, letterSpacing = (-1).sp,
    ),
    displayMedium = defaults.displayMedium.finance().copy(
        fontSize = 44.sp, lineHeight = 48.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp,
    ),
    displaySmall = defaults.displaySmall.finance().copy(
        fontSize = 36.sp, lineHeight = 42.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp,
    ),
    headlineLarge = defaults.headlineLarge.finance().copy(
        fontSize = 32.sp, lineHeight = 38.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp,
    ),
    headlineMedium = defaults.headlineMedium.finance().copy(
        fontSize = 28.sp, lineHeight = 34.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.4).sp,
    ),
    headlineSmall = defaults.headlineSmall.finance().copy(
        fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.2).sp,
    ),
    titleLarge = defaults.titleLarge.finance().copy(
        fontSize = 18.sp, lineHeight = 26.sp, fontWeight = FontWeight.SemiBold,
    ),
    titleMedium = defaults.titleMedium.finance().copy(
        fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold,
    ),
    titleSmall = defaults.titleSmall.finance().copy(
        fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold,
    ),
    bodyLarge = defaults.bodyLarge.finance().copy(fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = defaults.bodyMedium.finance().copy(fontSize = 15.sp, lineHeight = 22.sp),
    bodySmall = defaults.bodySmall.finance().copy(fontSize = 13.sp, lineHeight = 18.sp),
    labelLarge = defaults.labelLarge.finance().copy(
        fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium,
    ),
    labelMedium = defaults.labelMedium.finance().copy(
        fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.2.sp,
    ),
    labelSmall = defaults.labelSmall.finance().copy(
        fontSize = 11.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.4.sp,
    ),
)
