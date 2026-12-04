package id.pribadi.keuanganv2.data

import id.pribadi.keuanganv2.data.local.dao.WalletAccountDao
import id.pribadi.keuanganv2.data.local.dao.WalletBalance
import id.pribadi.keuanganv2.domain.parseRate
import id.pribadi.keuanganv2.domain.toRupiah
import java.math.BigDecimal

internal data class LedgerAmounts(
    val amountRupiah: Long,
    val feeRupiah: Long,
    val targetAmount: Long?,
    val exchangeRate: String,
)

internal suspend fun WalletAccountDao.ledgerAmounts(
    sourceId: String,
    amount: Long,
    fee: Long = 0,
    targetId: String? = null,
    received: Long? = null,
    historicalRate: String? = null,
): LedgerAmounts {
    val source = getById(sourceId) ?: error("Dompet sumber tidak ditemukan.")
    val rate = if (source.currencyCode == "IDR") BigDecimal.ONE else
        (historicalRate ?: getRate(source.currencyCode))?.let(::parseRate) ?: error("Atur kurs dompet sumber terlebih dahulu.")
    val targetAmount = targetId?.let { id ->
        val target = getById(id) ?: error("Dompet tujuan tidak ditemukan.")
        if (source.currencyCode == target.currencyCode) amount else
            received?.takeIf { it > 0 } ?: error("Masukkan nominal yang diterima di dompet tujuan.")
    }
    val rupiah = toRupiah(amount, source.currencyCode, rate)
    require(rupiah > 0L) { "Nilai transaksi setelah konversi harus minimal Rp 1." }
    val feeRupiah = toRupiah(fee, source.currencyCode, rate)
    return LedgerAmounts(rupiah, feeRupiah, targetAmount, rate.toPlainString())
}

internal fun WalletBalance.asRupiah(): Long =
    if (currency == "IDR") balance
    else toRupiah(balance, currency, exchange_rate?.let(::parseRate) ?: error("Kurs $currency belum tersedia."))
