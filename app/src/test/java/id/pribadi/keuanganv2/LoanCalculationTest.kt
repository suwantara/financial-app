package id.pribadi.keuanganv2

import id.pribadi.keuanganv2.data.calculateLoan
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Regresi hitung pinjaman bunga flat: total kewajiban dan saran cicilan
 * menentukan angka yang direkam ke tabel loans, jadi pembulatannya
 * diuji eksplisit termasuk kasus tanpa bunga dan input nol.
 */
class LoanCalculationTest {

    @Test
    fun `tanpa bunga berarti total sama pokok`() {
        val result = calculateLoan(12_000_000L, 0.0, 12)
        assertEquals(0L, result.totalInterestRupiah)
        assertEquals(12_000_000L, result.totalRupiah)
        assertEquals(1_000_000L, result.suggestedMonthlyInstallmentRupiah)
    }

    @Test
    fun `bunga flat 12 persen tenor 12 bulan menghasilkan bunga setahun`() {
        // 10 juta x 12% x 1 tahun = 1,2 juta bunga; total 11,2 juta.
        val result = calculateLoan(10_000_000L, 12.0, 12)
        assertEquals(1_200_000L, result.totalInterestRupiah)
        assertEquals(11_200_000L, result.totalRupiah)
        // 11,2 juta / 12 = 933.333,34 -> dibulatkan ke atas 933.334.
        assertEquals(933_334L, result.suggestedMonthlyInstallmentRupiah)
    }

    @Test
    fun `tenor di bawah satu tahun dihitung proporsional`() {
        // 6 juta x 10% x (6/12) = 300 ribu bunga.
        val result = calculateLoan(6_000_000L, 10.0, 6)
        assertEquals(300_000L, result.totalInterestRupiah)
        assertEquals(6_300_000L, result.totalRupiah)
        assertEquals(1_050_000L, result.suggestedMonthlyInstallmentRupiah)
    }

    @Test
    fun `input pokok nol atau tenor nol menghasilkan nol`() {
        assertEquals(0L, calculateLoan(0L, 12.0, 12).totalRupiah)
        assertEquals(0L, calculateLoan(5_000_000L, 12.0, 0).totalRupiah)
    }
}
