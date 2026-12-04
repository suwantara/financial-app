package id.pribadi.keuanganv2.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

/**
 * Dark-only: app dibuka malam hari setelah belanja atau saat mengecek
 * tagihan, dan identitasnya jurnal keuangan pribadi (lihat docs/DESIGN.md).
 * Dynamic color dari sistem sengaja dimatikan supaya identitas tetap satu.
 */
private val FinanceDarkColors = darkColorScheme(
    primary = FinanceColors.Accent,
    onPrimary = FinanceColors.OnAccent,
    primaryContainer = FinanceColors.AccentSoft,
    onPrimaryContainer = FinanceColors.Accent,
    secondary = FinanceColors.Lavender,
    onSecondary = FinanceColors.OnAccent,
    secondaryContainer = FinanceColors.LavenderSoft,
    onSecondaryContainer = FinanceColors.Lavender,
    tertiary = FinanceColors.Negative,
    onTertiary = FinanceColors.OnAccent,
    tertiaryContainer = FinanceColors.NegativeSoft,
    onTertiaryContainer = FinanceColors.Negative,
    background = FinanceColors.Canvas,
    onBackground = FinanceColors.Ink,
    surface = FinanceColors.Surface,
    onSurface = FinanceColors.Ink,
    surfaceVariant = FinanceColors.SurfaceRaised,
    onSurfaceVariant = FinanceColors.Muted,
    surfaceContainer = FinanceColors.Surface,
    surfaceContainerHigh = FinanceColors.SurfaceRaised,
    surfaceContainerHighest = FinanceColors.SurfaceMuted,
    // Batas kontrol memakai LineStrong (>=3:1); Line hanya untuk pemisah.
    outline = FinanceColors.LineStrong,
    outlineVariant = FinanceColors.Line,
    error = FinanceColors.Negative,
    onError = FinanceColors.OnAccent,
    errorContainer = FinanceColors.NegativeSoft,
    onErrorContainer = FinanceColors.Negative,
)

@Composable
fun KeuanganV2Theme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = FinanceDarkColors,
        typography = Typography,
        content = content,
    )
}
