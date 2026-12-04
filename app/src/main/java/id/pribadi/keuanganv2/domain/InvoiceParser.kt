package id.pribadi.keuanganv2.domain

import java.math.BigDecimal
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle

internal data class InvoiceFields(
    val merchant: String?,
    val date: LocalDate?,
    val amount: BigDecimal?,
    val currency: String,
    val tax: BigDecimal?,
)

private val totalLabel = Regex("^(?:grand\\s+total|total\\s+(?:bayar|due|amount)|amount\\s+due|jumlah\\s+tagihan|total)\\b", RegexOption.IGNORE_CASE)
private val taxLabel = Regex("^(?:ppn|vat|tax)\\b", RegexOption.IGNORE_CASE)
private val number = Regex("(?<![\\d.,])\\d+(?:[.,]\\d+)*(?![\\d.,%])")
private val currencyCode = Regex("\\b(?:IDR|USD|EUR|SGD)\\b", RegexOption.IGNORE_CASE)
private val dateToken = Regex("\\b(?:\\d{4}-\\d{2}-\\d{2}|\\d{1,2}[/\\-]\\d{1,2}[/\\-]\\d{4})\\b")
private val dates = listOf("uuuu-MM-dd", "d/M/uuuu", "d-M-uuuu").map {
    DateTimeFormatter.ofPattern(it).withResolverStyle(ResolverStyle.STRICT)
}

internal fun parseInvoice(text: String): InvoiceFields {
    val lines = text.lineSequence().map(String::trim).filter(String::isNotEmpty).toList()
    val totals = lines.mapIndexedNotNull { index, line ->
        val label = totalLabel.find(line) ?: return@mapIndexedNotNull null
        if (line.contains(Regex("(?i)kembali|tunai|cash|change|diskon|discount|ppn|vat|tax"))) {
            return@mapIndexedNotNull null
        }
        val details = line.substring(label.range.last + 1).trim()
        // A lone "TOTAL" may be followed by the amount on the next OCR line.
        val candidate = details.ifBlank { lines.getOrNull(index + 1).orEmpty() }
        val score = if (label.value.equals("total", ignoreCase = true)) 0 else 1
        candidate.takeIf { number.containsMatchIn(it) }?.let { score to it }
    }
    val total = totals.maxByOrNull { it.first }?.second.orEmpty()
    val currency = detectCurrency(total) ?: detectCurrency(text) ?: "IDR"
    val date = dateToken.findAll(text).firstNotNullOfOrNull { token ->
        dates.firstNotNullOfOrNull { pattern -> runCatching { LocalDate.parse(token.value, pattern) }.getOrNull() }
    }
    val tax = lines.firstOrNull { taxLabel.containsMatchIn(it) }?.let { readAmount(it, currency) }
    val merchant = lines.firstOrNull { line ->
        line.any(Char::isLetter) && !totalLabel.containsMatchIn(line) &&
            !taxLabel.containsMatchIn(line) && !line.matches(Regex("(?i)(invoice|struk|receipt|faktur)(\\s.*)?"))
    }
    return InvoiceFields(merchant, date, readAmount(total, currency), currency, tax)
}

private fun detectCurrency(value: String): String? =
    currencyCode.find(value)?.value?.uppercase(java.util.Locale.ROOT) ?: when {
        value.contains("S$", ignoreCase = true) -> "SGD"
        value.contains('€') -> "EUR"
        value.contains(Regex("(?i)\\bRp\\.?\\s*\\d")) -> "IDR"
        value.contains('$') -> "USD"
        else -> null
    }

private fun readAmount(value: String, currency: String): BigDecimal? {
    val token = number.findAll(value).lastOrNull()?.value ?: return null
    val lastSeparator = token.indexOfLast { it == '.' || it == ',' }
    val hasDecimals = lastSeparator >= 0 && token.length - lastSeparator - 1 in 1..2
    val normalized = if (hasDecimals) {
        token.take(lastSeparator).filter(Char::isDigit) + "." + token.drop(lastSeparator + 1)
    } else {
        token.filter(Char::isDigit)
    }
    // IDR invoices can print ",00". Keep decimals for review and round only when saving.
    return normalized.toBigDecimalOrNull()?.takeIf { it.signum() >= 0 && (currency != "IDR" || it.precision() <= 19) }
}
