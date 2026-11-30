package id.pribadi.keuanganv2

import id.pribadi.keuanganv2.util.formatAmountInput
import id.pribadi.keuanganv2.util.formatDateTyping
import id.pribadi.keuanganv2.util.parseRupiahInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Regresi untuk mask input: StringIndexOutOfBoundsException saat digit
 * ke-3 tanggal diketik (substring melebihi panjang string) pernah
 * memaksa tutup aplikasi. Kasus batas dijamin teruji di sini.
 */
class FormattersTest {

    @Test
    fun `formatDateTyping memasukkan slash sesuai panjang digit`() {
        assertEquals("", formatDateTyping(""))
        assertEquals("0", formatDateTyping("0"))
        assertEquals("01", formatDateTyping("01"))
        // Kasus yang dulu crash: digit ke-3.
        assertEquals("01/1", formatDateTyping("011"))
        assertEquals("01/12", formatDateTyping("0112"))
        assertEquals("01/12/2", formatDateTyping("01122"))
        assertEquals("01/12/2026", formatDateTyping("01122026"))
        // Mask hanya mengelompokkan ulang digit, bukan memvalidasi tanggal.
        assertEquals("01/01/2026", formatDateTyping("01012026"))
        // Input dengan pemisah maupun huruf dinormalisasi.
        assertEquals("01/12/2026", formatDateTyping("01/12/2026"))
        assertEquals("01/1", formatDateTyping("abc 01-1"))
    }

    @Test
    fun `formatAmountInput mengelompokkan ribuan gaya Indonesia`() {
        assertEquals("", formatAmountInput(""))
        assertEquals("0", formatAmountInput("0"))
        assertEquals("25.000", formatAmountInput("25000"))
        assertEquals("2.500.000", formatAmountInput("2500000"))
        assertEquals("2.500.000", formatAmountInput("Rp 2.500.000"))
    }

    @Test
    fun `parseRupiahInput menerima digit dan kelompok, menolak yang tidak valid`() {
        assertEquals(25000L, parseRupiahInput("25000"))
        assertEquals(2500000L, parseRupiahInput("2.500.000"))
        assertEquals(2500000L, parseRupiahInput("Rp 2.500.000"))
        assertEquals(2500000L, parseRupiahInput("2 500 000"))
        assertNull(parseRupiahInput(""))
        assertNull(parseRupiahInput("0"))
        assertNull(parseRupiahInput("12,5"))
        assertNull(parseRupiahInput("abc"))
    }
}
