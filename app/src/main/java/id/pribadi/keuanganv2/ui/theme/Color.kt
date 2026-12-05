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
    val AccentFill: Color,
    val OnAccentFill: Color,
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
    val SpendingChart: List<Color>,
    val HeatmapLevels: List<Color>,
)

/**
 * Mode terang: turunan palet Kendali yang sama (limau uang masuk, koral
 * pengeluaran, lavender langganan) dengan varian yang lolos kontras di atas
 * permukaan terang. Kartu saldo tetap limau agar identitasnya sama di kedua
 * tema. Batas kontrol memakai LineStrong (minimal 3:1).
 */
internal val LightPalette = FinancePalette(
    Canvas = Color(0xFFF3F4EE),
    Surface = Color(0xFFFFFFFF),
    SurfaceRaised = Color(0xFFEBEDE4),
    SurfaceMuted = Color(0xFFE2E5DA),
    Line = Color(0xFFD9DCD1),
    LineStrong = Color(0xFF7C8073),
    Ink = Color(0xFF14160E),
    Muted = Color(0xFF585E50),
    Accent = Color(0xFF4A6100),
    AccentSoft = Color(0xFFEAF5B8),
    AccentDeep = Color(0xFFB9F55A),
    OnAccent = Color(0xFF14170C),
    AccentFill = Color(0xFFB9F55A),
    OnAccentFill = Color(0xFF14170C),
    Income = Color(0xFF4C6B00),
    IncomeMark = Color(0xFF6F8F00),
    IncomeContainer = Color(0xFFECF6CB),
    Negative = Color(0xFFA83A30),
    ExpenseMark = Color(0xFFFF9087),
    NegativeSoft = Color(0xFFFBE9E7),
    OnNegative = Color(0xFFFFFFFF),
    OnNegativeSoft = Color(0xFF8C1D18),
    Warning = Color(0xFF8A6100),
    WarningContainer = Color(0xFFFFF1D0),
    OnWarningContainer = Color(0xFF6B4A00),
    Lavender = Color(0xFF564FC0),
    TransferMark = Color(0xFFAAA2FF),
    LavenderSoft = Color(0xFFECEAFB),
    LavenderLine = Color(0xFFD7D3F2),
    BalanceSurface = Color(0xFFB9F55A),
    BalanceInk = Color(0xFF15190E),
    BalanceMuted = Color(0xFF303A23),
    BalanceChip = Color(0xFFDCEFBC),
    SpendingChart = listOf(
        Color(0xFF4A6100), Color(0xFF6F8F00), Color(0xFFA2C845),
        Color(0xFF6F7466), Color(0xFF8E9385), Color(0xFFB9BDB0),
    ),
    HeatmapLevels = listOf(
        Color(0xFFEAF5B8), Color(0xFFCDE98A), Color(0xFF9DBF52), Color(0xFF4A6100),
    ),
)

/** Mode gelap: palet Kendali saat ini, tidak berubah dari rilis 0.15.0. */
internal val DarkPalette = FinancePalette(
    Canvas = Color(0xFF0D0E0B),
    Surface = Color(0xFF151611),
    SurfaceRaised = Color(0xFF1D1F18),
    SurfaceMuted = Color(0xFF262920),
    Line = Color(0xFF2A2E24),
    LineStrong = Color(0xFF757A6C),
    Ink = Color(0xFFF4F6EC),
    Muted = Color(0xFFA9AFA0),
    Accent = Color(0xFFB9F55A),
    AccentSoft = Color(0xFF26311A),
    AccentDeep = Color(0xFF35451F),
    OnAccent = Color(0xFF14170C),
    AccentFill = Color(0xFFB9F55A),
    OnAccentFill = Color(0xFF14170C),
    Income = Color(0xFFB9F55A),
    IncomeMark = Color(0xFFB9F55A),
    IncomeContainer = Color(0xFF26311A),
    Negative = Color(0xFFFF9A8F),
    ExpenseMark = Color(0xFFFF9A8F),
    NegativeSoft = Color(0xFF3A2320),
    OnNegative = Color(0xFF1A100E),
    OnNegativeSoft = Color(0xFFFFB7AE),
    Warning = Color(0xFFF3BE59),
    WarningContainer = Color(0xFF3A2F18),
    OnWarningContainer = Color(0xFFFBE3A6),
    Lavender = Color(0xFFB2AAFF),
    TransferMark = Color(0xFFB2AAFF),
    LavenderSoft = Color(0xFF262240),
    LavenderLine = Color(0xFF3D3860),
    BalanceSurface = Color(0xFFB9F55A),
    BalanceInk = Color(0xFF15190E),
    BalanceMuted = Color(0xFF303A23),
    BalanceChip = Color(0xFF35451F),
    SpendingChart = listOf(
        Color(0xFF5C7400), Color(0xFF8DAA00), Color(0xFFB9F55A),
        Color(0xFF7D8274), Color(0xFFA4A99B), Color(0xFFD1D4CC),
    ),
    HeatmapLevels = listOf(
        Color(0xFF26311A), Color(0xFF3F5424), Color(0xFF7FA33B), Color(0xFFB9F55A),
    ),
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
    val AccentFill: Color @Composable get() = LocalFinancePalette.current.AccentFill
    val OnAccentFill: Color @Composable get() = LocalFinancePalette.current.OnAccentFill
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
    val SpendingChart: List<Color> @Composable get() = LocalFinancePalette.current.SpendingChart
    val HeatmapLevels: List<Color> @Composable get() = LocalFinancePalette.current.HeatmapLevels
    val Scrim = Color(0x990F172A)
}
