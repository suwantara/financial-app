package id.pribadi.keuanganv2.util

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import java.math.RoundingMode
import java.text.NumberFormat
import java.util.Currency

private val idLocale = Locale.forLanguageTag("id-ID")
private val rupiah = Currency.getInstance("IDR").getSymbol(idLocale)
private fun integerFormat() = NumberFormat.getIntegerInstance(idLocale)
private val dayGroupFormatter = DateTimeFormatter.ofPattern("EEEE, d MMM", idLocale)
private val dateDisplayFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", idLocale)
private val monthFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", idLocale)
private val todayLineFormatter = DateTimeFormatter.ofPattern("EEEE, d MMMM", idLocale)

/** "Rp 25.000" */
fun formatRupiah(amountRupiah: Long): String = "$rupiah " + integerFormat().format(amountRupiah)

/** Versi ringkas untuk ruang sempit: Rp2,5 jt / Rp850 rb. */
fun formatRupiahCompact(amountRupiah: Long): String {
    val sign = if (amountRupiah < 0) "-" else ""
    val value = amountRupiah.toBigDecimal().abs()
    fun scaled(power: Int): String = value.movePointLeft(power).setScale(1, RoundingMode.HALF_UP)
        .stripTrailingZeros().toPlainString().replace('.', ',')
    return when {
        value >= 1_000_000_000L.toBigDecimal() -> "$sign$rupiah${scaled(9)} M"
        value >= 1_000_000L.toBigDecimal() -> "$sign$rupiah${scaled(6)} jt"
        value >= 10_000L.toBigDecimal() -> "$sign$rupiah${scaled(3)} rb"
        else -> formatRupiah(amountRupiah)
    }
}

/**
 * Mem-parsing input nominal: terima digit polos atau kelompok bertitik,
 * koma, atau spasi. Null kalau bukan angka positif.
 */
fun parseRupiahInput(value: String): Long? {
    val normalized = value.trim()
        .replace(Regex("^rp\\.?\\s*", RegexOption.IGNORE_CASE), "")
        .replace(Regex("\\s+"), " ")
    if (normalized.isEmpty()) return null

    val digits: String
    if (Regex("^\\d+$").matches(normalized)) {
        digits = normalized
    } else {
        if (!Regex("^(\\d{1,3})([., ])(\\d{3})(?:\\2\\d{3})*$").matches(normalized)) return null
        digits = normalized.replace(Regex("[., ]"), "")
    }

    val amount = digits.toLongOrNull() ?: return null
    return if (amount > 0) amount else null
}

/** Mask nominal saat mengetik: "2500000" menjadi "2.500.000". */
fun formatAmountInput(value: String): String {
    val digits = value.filter { it.isDigit() }
    if (digits.isEmpty()) return ""
    val amount = digits.toLongOrNull() ?: return value
    return integerFormat().format(amount)
}

/** Persen perubahan dua periode, dibulatkan; null saat pembandingnya nol. */
fun percentChange(current: Long, previous: Long): Int? {
    if (previous == 0L) return null
    return runCatching {
        (current.toBigDecimal() - previous.toBigDecimal()).movePointRight(2)
            .divide(previous.toBigDecimal().abs(), 0, RoundingMode.HALF_UP).intValueExact()
    }.getOrNull()
}

/** Mask nomor kartu saat mengetik: "1234567812345678" menjadi "1234 5678 1234 5678". */
fun formatCardNumber(value: String): String =
    value.filter { it.isDigit() }.take(19).chunked(4).joinToString(" ")

/** Mask masa berlaku kartu saat mengetik: "0827" menjadi "08/27". */
fun formatExpiryInput(value: String): String {
    val digits = value.filter { it.isDigit() }.take(4)
    return if (digits.length <= 2) digits else "${digits.take(2)}/${digits.substring(2)}"
}

/** "MM/YY" valid bila bulan 01-12 dan tahun dua digit. */
fun isValidCardExpiry(value: String): Boolean =
    Regex("^(0[1-9]|1[0-2])/\\d{2}$").matches(value.trim())

/** Kelompokkan nomor rekening per empat digit untuk tampilan: "1234 5678 90". */
fun formatAccountNumberDisplay(value: String): String =
    value.replace(Regex("(\\d{4})(?=\\d)"), "$1 ")

/** Mask privasi: hanya empat digit terakhir yang tampil. */
fun maskAccountNumber(value: String): String = "•••• •••• ${value.takeLast(4)}"

/** Mask tanggal saat mengetik: "01012026" menjadi "01/01/2026". */
fun formatDateTyping(value: String): String {
    val digits = value.filter { it.isDigit() }.take(8)
    val parts = mutableListOf<String>()
    if (digits.isNotEmpty()) parts.add(digits.take(2))
    if (digits.length >= 3) parts.add(digits.substring(2, 4.coerceAtMost(digits.length)))
    if (digits.length >= 5) parts.add(digits.substring(4))
    return parts.joinToString("/")
}

/** "01/01/2026" (atau "1/1/2026") menjadi "2026-01-01"; null jika tidak valid. */
fun parseDateInput(value: String): String? {
    val match = Regex("^(\\d{1,2})/(\\d{1,2})/(\\d{4})$").find(value.trim()) ?: return null
    return try {
        LocalDate.of(match.groupValues[3].toInt(), match.groupValues[2].toInt(), match.groupValues[1].toInt())
            .toString()
    } catch (_: Exception) {
        null
    }
}

/** "2026-01-01" menjadi "01/01/2026" untuk mengisi form. */
fun formatDateInput(isoDate: String): String {
    val date = runCatching { LocalDate.parse(isoDate) }.getOrNull() ?: return ""
    return String.format(idLocale, "%02d/%02d/%04d", date.dayOfMonth, date.monthValue, date.year)
}

fun todayIsoDate(): String = LocalDate.now().toString()

/** Header kelompok daftar: "Hari ini", "Kemarin", atau "Senin, 24 Nov". */
fun formatDayGroupLabel(isoDate: String): String {
    val date = runCatching { LocalDate.parse(isoDate) }.getOrNull() ?: return isoDate
    val today = LocalDate.now()
    return when (date) {
        today -> "Hari ini"
        today.minusDays(1) -> "Kemarin"
        else -> date.format(dayGroupFormatter)
    }
}

fun formatDateDisplay(isoDate: String): String {
    val date = runCatching { LocalDate.parse(isoDate) }.getOrNull() ?: return isoDate
    return date.format(dateDisplayFormatter)
}

fun formatMonth(year: Int, month: Int): String {
    return LocalDate.of(year, month, 1).format(monthFormatter)
}

fun formatTodayLine(): String = LocalDate.now().format(todayLineFormatter)

/** Selisih hari sampai tanggal; positif berarti masih di depan. */
fun daysUntilDate(isoDate: String): Long {
    val target = runCatching { LocalDate.parse(isoDate) }.getOrNull() ?: return Long.MAX_VALUE
    return ChronoUnit.DAYS.between(LocalDate.now(), target)
}

/** "Desember 2026" dari (tahun, bulan). */
fun monthLabel(year: Int, month: Int): String = formatMonth(year, month)

/** nowIso(): waktu ISO UTC untuk kolom created_at/updated_at. */
fun nowIso(): String = LocalDateTime.now().toInstant(ZoneOffset.UTC).toString()

/** createId("transaction"): unik, pola sama dengan aplikasi React Native. */
fun createId(prefix: String): String {
    val random = java.util.UUID.randomUUID().toString().replace("-", "").take(8)
    return "${prefix}_${System.currentTimeMillis().toString(36)}_$random"
}
