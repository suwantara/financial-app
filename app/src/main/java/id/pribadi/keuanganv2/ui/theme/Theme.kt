package id.pribadi.keuanganv2.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.dp

private fun FinancePalette.toColorScheme(dark: Boolean) =
    (if (dark) darkColorScheme() else lightColorScheme()).copy(
        primary = AccentFill,
        onPrimary = OnAccentFill,
        primaryContainer = AccentSoft,
        onPrimaryContainer = if (dark) Accent else Ink,
        secondary = Lavender,
        onSecondary = if (dark) OnAccent else Surface,
        secondaryContainer = LavenderSoft,
        onSecondaryContainer = Lavender,
        tertiary = Income,
        onTertiary = if (dark) OnAccent else Surface,
        tertiaryContainer = IncomeContainer,
        onTertiaryContainer = if (dark) Ink else Income,
        background = Canvas,
        onBackground = Ink,
        surface = Surface,
        onSurface = Ink,
        surfaceVariant = SurfaceRaised,
        onSurfaceVariant = Muted,
        surfaceContainerLowest = Canvas,
        surfaceContainerLow = Surface,
        surfaceContainer = Surface,
        surfaceContainerHigh = SurfaceRaised,
        surfaceContainerHighest = SurfaceMuted,
        surfaceTint = Accent,
        outline = LineStrong,
        outlineVariant = Line,
        error = Negative,
        onError = OnNegative,
        errorContainer = NegativeSoft,
        onErrorContainer = OnNegativeSoft,
    )

private val LightScheme = LightPalette.toColorScheme(dark = false)
private val DarkScheme = DarkPalette.toColorScheme(dark = true)

private val FinanceShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun KeuanganV2Theme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalFinancePalette provides if (darkTheme) DarkPalette else LightPalette) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkScheme else LightScheme,
            typography = Typography,
            shapes = FinanceShapes,
            content = content,
        )
    }
}
