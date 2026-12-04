package id.pribadi.keuanganv2

import id.pribadi.keuanganv2.data.local.dao.MonthlyCategoryExpense
import id.pribadi.keuanganv2.data.local.entity.BudgetEntity
import id.pribadi.keuanganv2.domain.budgetProgress
import id.pribadi.keuanganv2.domain.calculateAmount
import id.pribadi.keuanganv2.domain.parseInvoice
import id.pribadi.keuanganv2.domain.parseMinorUnits
import id.pribadi.keuanganv2.domain.toRupiah
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class OfflineLedgerTest {
    @Test
    fun `calculator applies precedence without losing large rupiah amounts`() {
        assertEquals(16_777_219L, calculateAmount("16777217+1×2"))
        assertEquals(3L, calculateAmount("5÷2"))
        assertNull(calculateAmount("3÷0"))
        assertNull(calculateAmount("3+"))
    }

    @Test
    fun `invoice uses amount due and ignores cash or change`() {
        val fields = parseInvoice("Alfamart\n24/11/2026\nTotal Rp 45.000\nTunai 50.000\nKembali 5.000")
        assertEquals("Alfamart", fields.merchant)
        assertEquals(LocalDate.of(2026, 11, 24), fields.date)
        assertEquals("IDR", fields.currency)
        assertEquals("45000", fields.amount?.toPlainString())
    }

    @Test
    fun `foreign invoice and exact minor units preserve cents`() {
        val fields = parseInvoice("Invoice\nOpenAI\nAmount due USD 20.09\nVAT USD 2.00")
        assertEquals("USD", fields.currency)
        assertEquals("20.09", fields.amount?.toPlainString())
        val minor = parseMinorUnits("20,09", "USD") ?: error("Expected amount in cents")
        assertEquals(2_009L, minor)
        assertEquals(321_440L, toRupiah(minor, "USD", "16000".toBigDecimal()))
        assertNull(parseMinorUnits("20,099", "USD"))
    }

    @Test
    fun `rollover recomputes the available amount solely from monthly spend`() {
        val entries = listOf(BudgetEntity("food", "2026-09", 500_000, true))
        val spending = listOf(
            MonthlyCategoryExpense("2026-09", "food", 350_000),
            MonthlyCategoryExpense("2026-10", "food", 600_000),
            MonthlyCategoryExpense("2026-11", "food", 100_000),
        )
        val result = budgetProgress(YearMonth.of(2026, 11), entries, spending).getValue("food")
        assertEquals(50_000L, result.carried)
        assertEquals(550_000L, result.available)
        assertEquals(100_000L, result.spent)
    }
}
