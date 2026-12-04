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
    val LineStrong: Color,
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

/**
 * Mode terang: turunan palet Kendali yang sama (limau uang masuk, koral
 * pengeluaran, lavender langganan) dengan varian yang lolos kontras di atas
 * permukaan terang. Kartu saldo tetap limau agar identitasnya sama di kedua
 * tema. Batas kontrol memakai LineStrong (minimal 3:1).
 */
internal val LightPalette = FinancePalette(
    Canvas = Color(0xFFF5F6F2),
    Surface = Color(0xFFFFFFFF),
    SurfaceRaised = Color(0xFFEEF0EA),
    SurfaceMuted = Color(0xFFE5E8E0),
    Line = Color(0xFFD9DDD4),
    LineStrong = Color(0xFF7E8178),
    Ink = Color(0xFF151713),
    Muted = Color(0xFF555B51),
    Accent = Color(0xFF5A7A00),
    AccentSoft = Color(0xFFEAF5B8),
    AccentDeep = Color(0xFFB9F55A),
    OnAccent = Color(0xFF15190E),
    Income = Color(0xFF4C6B00),
    IncomeMark = Color(0xFF7FA300),
    IncomeContainer = Color(0xFFECF6CB),
    Negative = Color(0xFFB3261E),
    ExpenseMark = Color(0xFFFF9087),
    NegativeSoft = Color(0xFFFBE9E7),
    OnNegative = Color(0xFFFFFFFF),
    OnNegativeSoft = Color(0xFF8C1D18),
    Warning = Color(0xFF8A6100),
    WarningContainer = Color(0xFFFFF1D0),
    OnWarningContainer = Color(0xFF6B4A00),
    Lavender = Color(0xFF5B55C4),
    TransferMark = Color(0xFFAAA2FF),
    LavenderSoft = Color(0xFFEDEBFF),
    LavenderLine = Color(0xFFD8D4F5),
    BalanceSurface = Color(0xFFB9F55A),
    BalanceInk = Color(0xFF15190E),
    BalanceMuted = Color(0xFF303A23),
    BalanceChip = Color(0xFFDCEFBC),
)

/** Mode gelap: palet Kendali saat ini, tidak berubah dari rilis 0.15.0. */
internal val DarkPalette = FinancePalette(
    Canvas = Color(0xFF0B0C0E),
    Surface = Color(0xFF17181B),
    SurfaceRaised = Color(0xFF212226),
    SurfaceMuted = Color(0xFF292A2E),
    Line = Color(0xFF2A2B2F),
    LineStrong = Color(0xFF76787A),
    Ink = Color(0xFFF6F7F2),
    Muted = Color(0xFFA3A5A2),
    Accent = Color(0xFFB9F55A),
    AccentSoft = Color(0xFF28341D),
    AccentDeep = Color(0xFF354B20),
    OnAccent = Color(0xFF15190E),
    Income = Color(0xFFB9F55A),
    IncomeMark = Color(0xFFB9F55A),
    IncomeContainer = Color(0xFF28341D),
    Negative = Color(0xFFFF9087),
    ExpenseMark = Color(0xFFFF9087),
    NegativeSoft = Color(0xFF3D2527),
    OnNegative = Color(0xFF15190E),
    OnNegativeSoft = Color(0xFFFF9087),
    Warning = Color(0xFFF5B74E),
    WarningContainer = Color(0xFF3A2E1A),
    OnWarningContainer = Color(0xFFFDE68A),
    Lavender = Color(0xFFAAA2FF),
    TransferMark = Color(0xFFAAA2FF),
    LavenderSoft = Color(0xFF27243E),
    LavenderLine = Color(0xFF403C61),
    BalanceSurface = Color(0xFFB9F55A),
    BalanceInk = Color(0xFF15190E),
    BalanceMuted = Color(0xFF303A23),
    BalanceChip = Color(0xFF354B20),
)

internal val LocalFinancePalette = staticCompositionLocalOf { LightPalette }

object FinanceColors {
    val Canvas: Color @Composable get() = LocalFinancePalette.current.Canvas
    val Surface: Color @Composable get() = LocalFinancePalette.current.Surface
    val SurfaceRaised: Color @Composable get() = LocalFinancePalette.current.SurfaceRaised
    val SurfaceMuted: Color @Composable get() = LocalFinancePalette.current.SurfaceMuted
    val Line: Color @Composable get() = LocalFinancePalette.current.Line
    val LineStrong: Color @Composable get() = LocalFinancePalette.current.LineStrong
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

    /** Warna seri grafik belanja, dalam keluarga limau dan netral. */
    val SpendingChart = listOf(
        Color(0xFF5C7400), Color(0xFF8DAA00), Color(0xFFB9F55A),
        Color(0xFF7D8274), Color(0xFFA4A99B), Color(0xFFD1D4CC),
    )
    val Scrim = Color(0x990F172A)
}
