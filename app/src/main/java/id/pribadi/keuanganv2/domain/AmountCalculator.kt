package id.pribadi.keuanganv2.domain

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

private val expressionFormat = Regex("[0-9]+(?:[+−×÷][0-9]+)*")
private val partsFormat = Regex("[+−×÷]|[0-9]+")

/** Hitung nominal IDR dengan prioritas kali/bagi dan pembulatan sekali di akhir. */
internal fun calculateAmount(expression: String): Long? {
    if (expression.length > 100 || !expressionFormat.matches(expression)) return null
    return try {
        val tokens = partsFormat.findAll(expression).map { it.value }.iterator()
        var term = tokens.next().toBigDecimal()
        var total = BigDecimal.ZERO
        while (tokens.hasNext()) {
            val operator = tokens.next()
            val operand = tokens.next().toBigDecimal()
            when (operator) {
                "×" -> term *= operand
                "÷" -> term = term.divide(operand, MathContext.DECIMAL128)
                "+" -> {
                    total += term
                    term = operand
                }
                "−" -> {
                    total += term
                    term = -operand
                }
            }
        }
        (total + term).setScale(0, RoundingMode.HALF_UP).longValueExact().takeIf { it >= 0 }
    } catch (_: ArithmeticException) {
        null
    }
}
