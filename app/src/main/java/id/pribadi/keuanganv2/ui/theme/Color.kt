package id.pribadi.keuanganv2.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

internal class FinancePalette(
    val Canvas: Color,
    val Surface: Color,
    val SurfaceRaised: Color,
    val SurfaceMuted: Color,
    val Line: Color,
    val Ink: Color,
    val Muted: Color,
    val Accent: Color,
    val AccentSoft: Color,
    val AccentDeep: Color,
    val OnAccent: Color,
    val Income: Color,
    val IncomeMark: Color,
    val IncomeContainer: Color,
    val Negative: Color,
    val ExpenseMark: Color,
    val NegativeSoft: Color,
    val OnNegative: Color,
    val OnNegativeSoft: Color,
    val Warning: Color,
    val WarningContainer: Color,
    val OnWarningContainer: Color,
    val Lavender: Color,
    val TransferMark: Color,
    val LavenderSoft: Color,
    val LavenderLine: Color,
    val BalanceSurface: Color,
    val BalanceInk: Color,
    val BalanceMuted: Color,
    val BalanceChip: Color,
)

internal val LightPalette = FinancePalette(
    Canvas = Color(0xFFF5F6F2),
    Surface = Color(0xFFFFFFFF),
    SurfaceRaised = Color(0xFFEEF0EA),
    SurfaceMuted = Color(0xFFE5E8E0),
    Line = Color(0xFFD9DDD4),
    Ink = Color(0xFF151713),
    Muted = Color(0xFF555B51),
    Accent = Color(0xFF4A6100),
    AccentSoft = Color(0xFFEAF5B8),
    AccentDeep = Color(0xFFC7F000),
    OnAccent = Color(0xFFFFFFFF),
    Income = Color(0xFF047857),
    IncomeMark = Color(0xFF10B981),
    IncomeContainer = Color(0xFFD1FAE5),
    Negative = Color(0xFFB91C1C),
    ExpenseMark = Color(0xFFEF4444),
    NegativeSoft = Color(0xFFFEE2E2),
    OnNegative = Color(0xFFFFFDF7),
    OnNegativeSoft = Color(0xFF991B1B),
    Warning = Color(0xFFF59E0B),
    WarningContainer = Color(0xFFFEF3C7),
    OnWarningContainer = Color(0xFF92400E),
    Lavender = Color(0xFF46533A),
    TransferMark = Color(0xFF64763B),
    LavenderSoft = Color(0xFFE9EDDF),
    LavenderLine = Color(0xFFD4DAC7),
    BalanceSurface = Color(0xFF151713),
    BalanceInk = Color(0xFFFFFFFF),
    BalanceMuted = Color(0xFFC7CBC1),
    BalanceChip = Color(0xFFC7F000),
)

internal val DarkPalette = FinancePalette(
    Canvas = Color(0xFF11120F),
    Surface = Color(0xFF1C1E19),
    SurfaceRaised = Color(0xFF282B24),
    SurfaceMuted = Color(0xFF35382F),
    Line = Color(0xFF3A3D34),
    Ink = Color(0xFFF4F5EF),
    Muted = Color(0xFFB0B4A9),
    Accent = Color(0xFFD2FF27),
    AccentSoft = Color(0xFF354318),
    AccentDeep = Color(0xFFD2FF27),
    OnAccent = Color(0xFF15170F),
    Income = Color(0xFF34D399),
    IncomeMark = Color(0xFF34D399),
    IncomeContainer = Color(0xFF064E3B),
    Negative = Color(0xFFF87171),
    ExpenseMark = Color(0xFFF87171),
    NegativeSoft = Color(0xFF7F1D1D),
    OnNegative = Color(0xFF17251E),
    OnNegativeSoft = Color(0xFFFECACA),
    Warning = Color(0xFFFBBF24),
    WarningContainer = Color(0xFF3B3D25),
    OnWarningContainer = Color(0xFFFEF3C7),
    Lavender = Color(0xFFC2C9AE),
    TransferMark = Color(0xFFA8BC68),
    LavenderSoft = Color(0xFF2C3024),
    LavenderLine = Color(0xFF424735),
    BalanceSurface = Color(0xFF22241E),
    BalanceInk = Color(0xFFF8F9F3),
    BalanceMuted = Color(0xFFBFC3B8),
    BalanceChip = Color(0xFFD2FF27),
)

internal val LocalFinancePalette = staticCompositionLocalOf { LightPalette }

object FinanceColors {
    val Canvas: Color @Composable get() = LocalFinancePalette.current.Canvas
    val Surface: Color @Composable get() = LocalFinancePalette.current.Surface
    val SurfaceRaised: Color @Composable get() = LocalFinancePalette.current.SurfaceRaised
    val SurfaceMuted: Color @Composable get() = LocalFinancePalette.current.SurfaceMuted
    val Line: Color @Composable get() = LocalFinancePalette.current.Line
    val Ink: Color @Composable get() = LocalFinancePalette.current.Ink
    val Muted: Color @Composable get() = LocalFinancePalette.current.Muted
    val Accent: Color @Composable get() = LocalFinancePalette.current.Accent
    val AccentSoft: Color @Composable get() = LocalFinancePalette.current.AccentSoft
    val AccentDeep: Color @Composable get() = LocalFinancePalette.current.AccentDeep
    val OnAccent: Color @Composable get() = LocalFinancePalette.current.OnAccent
    val Income: Color @Composable get() = LocalFinancePalette.current.Income
    val IncomeMark: Color @Composable get() = LocalFinancePalette.current.IncomeMark
    val IncomeContainer: Color @Composable get() = LocalFinancePalette.current.IncomeContainer
    val Negative: Color @Composable get() = LocalFinancePalette.current.Negative
    val ExpenseMark: Color @Composable get() = LocalFinancePalette.current.ExpenseMark
    val NegativeSoft: Color @Composable get() = LocalFinancePalette.current.NegativeSoft
    val OnNegative: Color @Composable get() = LocalFinancePalette.current.OnNegative
    val OnNegativeSoft: Color @Composable get() = LocalFinancePalette.current.OnNegativeSoft
    val Warning: Color @Composable get() = LocalFinancePalette.current.Warning
    val WarningContainer: Color @Composable get() = LocalFinancePalette.current.WarningContainer
    val OnWarningContainer: Color @Composable get() = LocalFinancePalette.current.OnWarningContainer
    val Lavender: Color @Composable get() = LocalFinancePalette.current.Lavender
    val TransferMark: Color @Composable get() = LocalFinancePalette.current.TransferMark
    val LavenderSoft: Color @Composable get() = LocalFinancePalette.current.LavenderSoft
    val LavenderLine: Color @Composable get() = LocalFinancePalette.current.LavenderLine
    val BalanceSurface: Color @Composable get() = LocalFinancePalette.current.BalanceSurface
    val BalanceInk: Color @Composable get() = LocalFinancePalette.current.BalanceInk
    val BalanceMuted: Color @Composable get() = LocalFinancePalette.current.BalanceMuted
    val BalanceChip: Color @Composable get() = LocalFinancePalette.current.BalanceChip
    val SpendingChart = listOf(
        Color(0xFF5C7400), Color(0xFF8DAA00), Color(0xFFC7F000),
        Color(0xFF7D8274), Color(0xFFA4A99B), Color(0xFFD1D4CC),
    )
    val Scrim = Color(0x990F172A)
}
