package id.pribadi.keuanganv2.domain

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.util.Currency
import java.util.Locale

internal val walletCurrencies = listOf("IDR", "USD", "SGD", "EUR")
private val moneyLocale = Locale.forLanguageTag("id-ID")

internal fun minorDigits(currency: String): Int = if (currency == "IDR") 0 else
    Currency.getInstance(currency).defaultFractionDigits

internal fun minorToMajor(minor: Long, currency: String): BigDecimal =
    BigDecimal.valueOf(minor, minorDigits(currency))

internal fun parseMinorUnits(value: String, currency: String): Long? =
    runCatching {
        require(value.length <= 30 && value.matches(Regex("-?[0-9.,]+")))
        val decimal = if (currency == "IDR") value.replace(".", "").trim().toBigDecimal()
        else value.trim().replace(',', '.').toBigDecimal()
        decimal.movePointRight(minorDigits(currency)).longValueExact()
    }.getOrNull()

internal fun inputMoney(minor: Long, currency: String): String =
    minorToMajor(minor, currency).toPlainString().replace('.', ',')

internal fun formatMoney(minor: Long, currency: String): String {
    if (currency == "IDR") return id.pribadi.keuanganv2.util.formatRupiah(minor)
    val format = NumberFormat.getCurrencyInstance(moneyLocale).apply {
        this.currency = Currency.getInstance(currency)
        minimumFractionDigits = 0
        maximumFractionDigits = minorDigits(currency)
    }
    return format.format(minorToMajor(minor, currency)).replace('\u00A0', ' ')
}

internal fun parseRate(rate: String): BigDecimal? = rate.trim().replace(',', '.')
    .takeIf { it.length <= 24 && it.matches(Regex("[0-9]+(\\.[0-9]+)?")) }
    ?.toBigDecimalOrNull()?.takeIf { it.signum() > 0 && it.precision() <= 20 && it.scale() in 0..10 }

internal fun toRupiah(minor: Long, currency: String, rate: BigDecimal): Long =
    minorToMajor(minor, currency).multiply(rate).setScale(0, RoundingMode.HALF_UP).longValueExact()
