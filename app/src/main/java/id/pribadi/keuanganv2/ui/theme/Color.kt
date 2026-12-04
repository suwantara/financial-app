package id.pribadi.keuanganv2.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Palet Keuangan Pribadi. Sumber kebenaran: docs/DESIGN.md di proyek React
 * Native. Aturannya: warna selalu bermakna (limau = uang masuk & aksi utama,
 * koral = pengeluaran & bahaya, lavender = langganan & kartu bank), sisanya
 * netral supaya aksen tetap menjadi aksen.
 */
object FinanceColors {
    val Canvas = Color(0xFF0B0C0E)
    val Surface = Color(0xFF17181B)
    val SurfaceRaised = Color(0xFF212226)
    val SurfaceMuted = Color(0xFF292A2E)
    // Garis dekoratif (pemisah halus), bukan batas kontrol.
    val Line = Color(0xFF2A2B2F)
    // Batas kontrol dan kartu: 4.0:1 di Surface, 4.4:1 di Canvas, lolos
    // ambang non-teks WCAG 3:1. Line lama hanya 1.3:1 sehingga field dan
    // kartu nyaris tak terlihat.
    val LineStrong = Color(0xFF76787A)
    val Ink = Color(0xFFF6F7F2)
    val Muted = Color(0xFFA3A5A2)

    val Accent = Color(0xFFB9F55A)
    val AccentPressed = Color(0xFFA2DE42)
    val AccentSoft = Color(0xFF28341D)
    val AccentDeep = Color(0xFF354B20)
    val OnAccent = Color(0xFF15190E)
    val OnAccentMuted = Color(0xFF303A23)
    val OnAccentLine = Color(0xFF15190E35)

    val Negative = Color(0xFFFF9087)
    val NegativeSoft = Color(0xFF3D2527)
    val IncomeDark = Color(0xFF465F28)
    val ExpenseDark = Color(0xFF494379)

    val Lavender = Color(0xFFAAA2FF)
    val LavenderSoft = Color(0xFF27243E)
    val LavenderLine = Color(0xFF403C61)

    val Sheet = Color(0xFFF8F8F4)
    val Scrim = Color(0x9E050608)
}
