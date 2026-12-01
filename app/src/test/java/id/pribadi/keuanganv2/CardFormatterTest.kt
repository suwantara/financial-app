package id.pribadi.keuanganv2

import id.pribadi.keuanganv2.util.formatCardNumber
import id.pribadi.keuanganv2.util.formatExpiryInput
import id.pribadi.keuanganv2.util.isValidCardExpiry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Regresi mask kartu: nomor kelompok 4 digit dan masa berlaku MM/YY. */
class CardFormatterTest {

    @Test
    fun `nomor kartu dikelompokkan per empat digit`() {
        assertEquals("", formatCardNumber(""))
        assertEquals("1", formatCardNumber("1"))
        assertEquals("1234 5678", formatCardNumber("12345678"))
        assertEquals("1234 5678 1234 5678", formatCardNumber("1234567812345678"))
    }

    @Test
    fun `nomor kartu dibatasi 19 digit`() {
        assertEquals("1234 5678 1234 5678 901", formatCardNumber("12345678123456789012345"))
    }

    @Test
    fun `karakter non digit dibuang dari nomor kartu`() {
        assertEquals("1234 5678", formatCardNumber("12ab34-5678"))
    }

    @Test
    fun `masa berlaku memberi slash setelah dua digit`() {
        assertEquals("0", formatExpiryInput("0"))
        assertEquals("08", formatExpiryInput("08"))
        assertEquals("08/2", formatExpiryInput("082"))
        assertEquals("08/27", formatExpiryInput("0827"))
    }

    @Test
    fun `validasi masa berlaku menerima MM YY dan menolak sisanya`() {
        assertTrue(isValidCardExpiry("08/27"))
        assertTrue(isValidCardExpiry("12/30"))
        assertFalse(isValidCardExpiry("13/27"))
        assertFalse(isValidCardExpiry("00/27"))
        assertFalse(isValidCardExpiry("8/27"))
        assertFalse(isValidCardExpiry(""))
    }
}
