package id.pribadi.keuanganv2

import id.pribadi.keuanganv2.data.CardNetwork
import id.pribadi.keuanganv2.data.WalletAccountInput
import id.pribadi.keuanganv2.data.WalletAccountType
import id.pribadi.keuanganv2.data.validateWalletAccountInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Kontrak validasi form dompet. Regresi: ViewModel dulu selalu mengirim
 * data kartu (jaringan default Visa), sehingga menambah Bank/E-Wallet
 * selalu gagal dengan "Data jaringan/masa berlaku hanya berlaku untuk
 * jenis kartu" meski formnya tidak menampilkan field kartu.
 */
class WalletAccountValidationTest {

    private fun input(
        type: String,
        name: String = "BCA",
        number: String = "1234567890",
        cardNetwork: String? = null,
        cardExpiry: String? = null,
    ) = WalletAccountInput(
        name = name,
        type = type,
        accountNumber = number,
        ownerName = "Budi",
        note = null,
        cardNetwork = cardNetwork,
        cardExpiry = cardExpiry,
    )

    @Test
    fun `bank tanpa data kartu diterima`() {
        assertNull(validateWalletAccountInput(input(WalletAccountType.BANK)))
    }

    @Test
    fun `e-wallet tanpa data kartu diterima`() {
        assertNull(
            validateWalletAccountInput(
                input(WalletAccountType.E_WALLET, name = "GoPay", number = "08129900"),
            ),
        )
    }

    @Test
    fun `bank yang membawa jaringan kartu ditolak`() {
        val error = validateWalletAccountInput(
            input(WalletAccountType.BANK, cardNetwork = CardNetwork.VISA),
        )
        assertEquals("Data jaringan/masa berlaku hanya berlaku untuk jenis kartu.", error)
    }

    @Test
    fun `kartu valid diterima`() {
        assertNull(
            validateWalletAccountInput(
                input(
                    WalletAccountType.CARD,
                    number = "4571100012345678",
                    cardNetwork = CardNetwork.VISA,
                    cardExpiry = "12/29",
                ),
            ),
        )
    }

    @Test
    fun `kartu dengan nomor terlalu pendek ditolak`() {
        val error = validateWalletAccountInput(
            input(WalletAccountType.CARD, number = "4571", cardNetwork = CardNetwork.VISA, cardExpiry = "12/29"),
        )
        assertEquals("Nomor kartu harus 13 sampai 19 digit angka.", error)
    }

    @Test
    fun `kartu tanpa masa berlaku ditolak`() {
        val error = validateWalletAccountInput(
            input(WalletAccountType.CARD, number = "4571100012345678", cardNetwork = CardNetwork.MASTERCARD),
        )
        assertEquals("Masa berlaku kartu harus dalam format MM/YY.", error)
    }

    @Test
    fun `kartu dengan jaringan asing ditolak`() {
        val error = validateWalletAccountInput(
            input(WalletAccountType.CARD, number = "4571100012345678", cardNetwork = "amex", cardExpiry = "12/29"),
        )
        assertEquals("Pilih jaringan kartu (Visa atau Mastercard).", error)
    }

    @Test
    fun `nomor dengan spasi dan strip tetap diterima`() {
        assertNull(
            validateWalletAccountInput(
                input(WalletAccountType.BANK, number = "1234 5678-90"),
            ),
        )
    }
}
