package id.pribadi.keuanganv2.ui.wallet

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.FilterChip
import id.pribadi.keuanganv2.domain.walletCurrencies
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.pribadi.keuanganv2.data.CardNetwork
import id.pribadi.keuanganv2.data.WalletAccountType
import id.pribadi.keuanganv2.ui.components.rememberMaskedField
import id.pribadi.keuanganv2.ui.theme.FinanceColors
import id.pribadi.keuanganv2.util.formatCardNumber
import id.pribadi.keuanganv2.util.formatExpiryInput

private data class WalletProviderPreset(val name: String, val type: String)

private val providerPresets = listOf(
    WalletProviderPreset("BCA", WalletAccountType.BANK),
    WalletProviderPreset("BRI", WalletAccountType.BANK),
    WalletProviderPreset("Mandiri", WalletAccountType.BANK),
    WalletProviderPreset("BNI", WalletAccountType.BANK),
    WalletProviderPreset("BSI", WalletAccountType.BANK),
    WalletProviderPreset("Jenius", WalletAccountType.BANK),
    WalletProviderPreset("SeaBank", WalletAccountType.BANK),
    WalletProviderPreset("Bank Jago", WalletAccountType.BANK),
    WalletProviderPreset("GoPay", WalletAccountType.E_WALLET),
    WalletProviderPreset("OVO", WalletAccountType.E_WALLET),
    WalletProviderPreset("DANA", WalletAccountType.E_WALLET),
    WalletProviderPreset("ShopeePay", WalletAccountType.E_WALLET),
    WalletProviderPreset("LinkAja", WalletAccountType.E_WALLET),
)

/**
 * Form dompet: jenis, penyedia (dengan preset cepat), nomor, nama pemilik,
 * dan catatan. Nomor disimpan sebagai digit murni di repository.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WalletFormScreen(
    walletId: String?,
    onSaved: () -> Unit,
    viewModel: WalletFormViewModel,
    onBack: (() -> Unit)? = null,
) {
    val state by viewModel.uiState.collectAsState()
    val needsAccountDetails = state.type != WalletAccountType.CASH && state.type != WalletAccountType.INVESTMENT

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                onBack?.let { back ->
                    IconButton(onClick = back) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Kembali",
                            tint = FinanceColors.Ink,
                        )
                    }
                }
                Text(
                    text = if (state.isEditing) "Ubah rekening" else "Rekening baru",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    letterSpacing = (-0.3).sp,
                )
            }
            Text(
                text = "Nomor disimpan sebagai digit agar siap ditempel saat transfer.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Jenis",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TypeSegment(
                    label = "Bank",
                    selected = state.type == WalletAccountType.BANK,
                    modifier = Modifier.weight(1f),
                ) { viewModel.onTypeChange(WalletAccountType.BANK) }
                TypeSegment(
                    label = "E-Wallet",
                    selected = state.type == WalletAccountType.E_WALLET,
                    modifier = Modifier.weight(1f),
                ) { viewModel.onTypeChange(WalletAccountType.E_WALLET) }
                TypeSegment(
                    label = "Kartu",
                    selected = state.type == WalletAccountType.CARD,
                    modifier = Modifier.weight(1f),
                ) { viewModel.onTypeChange(WalletAccountType.CARD) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TypeSegment("Tunai", state.type == WalletAccountType.CASH, Modifier.weight(1f)) {
                    viewModel.onTypeChange(WalletAccountType.CASH)
                }
                TypeSegment("Investasi", state.type == WalletAccountType.INVESTMENT, Modifier.weight(1f)) {
                    viewModel.onTypeChange(WalletAccountType.INVESTMENT)
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = when (state.type) {
                    WalletAccountType.CARD -> "Nama kartu / bank penerbit"
                    else -> "Nama bank / e-wallet"
                },
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            OutlinedTextField(
                value = state.name,
                onValueChange = viewModel::onNameChange,
                singleLine = true,
                placeholder = {
                    Text(
                        text = if (state.type == WalletAccountType.CARD) "Contoh: BCA Visa Gold" else "Contoh: BCA, GoPay",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            if (needsAccountDetails && state.type != WalletAccountType.CARD) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    providerPresets.filter { it.type == state.type }.forEach { preset ->
                        Text(
                            text = preset.name,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .clickable { viewModel.onNameChange(preset.name) }
                                .background(MaterialTheme.colorScheme.surfaceContainerHighest, RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                        )
                    }
                }
                Text(
                    text = "Ketuk chip untuk mengisi cepat; penyedia lain diketik manual.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        if (state.type == WalletAccountType.CARD) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Jaringan kartu",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TypeSegment(
                        label = "Visa",
                        selected = state.cardNetwork == CardNetwork.VISA,
                        modifier = Modifier.weight(1f),
                    ) { viewModel.onCardNetworkChange(CardNetwork.VISA) }
                    TypeSegment(
                        label = "Mastercard",
                        selected = state.cardNetwork == CardNetwork.MASTERCARD,
                        modifier = Modifier.weight(1f),
                    ) { viewModel.onCardNetworkChange(CardNetwork.MASTERCARD) }
                }
            }
        }

        if (needsAccountDetails) Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = when (state.type) {
                    WalletAccountType.CARD -> "Nomor kartu"
                    WalletAccountType.BANK -> "Nomor rekening"
                    else -> "Nomor HP / ID e-wallet"
                },
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            // MaskedField memetakan kursor per digit; tanpa ini mengetik
            // cepat nomor kartu bisa mengacak urutan digit.
            val (numberField, onNumberFieldChange) = rememberMaskedField(
                value = state.accountNumber,
                onValueChange = viewModel::onAccountNumberChange,
                mask = { text ->
                    if (state.type == WalletAccountType.CARD) {
                        formatCardNumber(text)
                    } else {
                        text.filter { it.isDigit() }.take(30)
                    }
                },
            )
            OutlinedTextField(
                value = numberField,
                onValueChange = onNumberFieldChange,
                singleLine = true,
                placeholder = {
                    Text(
                        text = if (state.type == WalletAccountType.CARD) "16 digit di depan kartu" else "Angka saja, 4 sampai 30 digit",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                shape = RoundedCornerShape(12.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (state.type == WalletAccountType.CARD) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Masa berlaku",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                val (expiryField, onExpiryFieldChange) = rememberMaskedField(
                    value = state.cardExpiry,
                    onValueChange = viewModel::onCardExpiryChange,
                    mask = ::formatExpiryInput,
                )
                OutlinedTextField(
                    value = expiryField,
                    onValueChange = onExpiryFieldChange,
                    singleLine = true,
                    placeholder = {
                        Text("MM/YY", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    },
                    shape = RoundedCornerShape(12.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = "CVV tidak diminta dan tidak disimpan. Kartu hanya disimpan nomor, jaringan, dan masa berlakunya.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        if (needsAccountDetails) Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Nama pemilik rekening",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            OutlinedTextField(
                value = state.ownerName,
                onValueChange = viewModel::onOwnerNameChange,
                singleLine = true,
                placeholder = {
                    Text("Sesuai tampilan di bank atau e-wallet", color = MaterialTheme.colorScheme.onSurfaceVariant)
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        Text("Mata uang dompet", style = MaterialTheme.typography.titleSmall)
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            walletCurrencies.forEach { currency ->
                FilterChip(
                    selected = state.currency == currency,
                    colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(
                        selectedContainerColor = FinanceColors.AccentSoft,
                        selectedLabelColor = FinanceColors.Accent,
                    ),
                    onClick = { viewModel.selectCurrency(currency) },
                    enabled = !state.isEditing || state.currency == currency,
                    label = { Text(currency) },
                )
            }
        }
        if (state.currency != "IDR") {
            OutlinedTextField(
                value = state.rate,
                onValueChange = viewModel::onRateChange,
                label = { Text("Kurs IDR per ${state.currency}") },
                supportingText = {
                    Text("Dipakai untuk semua dompet ${state.currency}. Koreksi manual tetap aktif sampai diganti ke kurs otomatis.")
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
        }
        OutlinedTextField(
            value = state.initialBalance,
            onValueChange = viewModel::onInitialBalanceChange,
            label = { Text("Saldo awal (${state.currency})") },
            keyboardOptions = KeyboardOptions(keyboardType = if (state.currency == "IDR") KeyboardType.Number else KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Catatan (opsional)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            OutlinedTextField(
                value = state.note,
                onValueChange = viewModel::onNoteChange,
                placeholder = {
                    Text("Contoh: rekening gaji, e-wallet untuk jualan", color = MaterialTheme.colorScheme.onSurfaceVariant)
                },
                minLines = 3,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        state.error?.let { message ->
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 12.dp)) {
            OutlinedButton(
                onClick = onSaved,
                enabled = !state.isBusy,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.height(48.dp),
            ) {
                Text("Batal", fontWeight = FontWeight.Bold)
            }
            Button(
                onClick = viewModel::save,
                enabled = !state.isBusy,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = FinanceColors.AccentFill,
                    contentColor = FinanceColors.OnAccentFill,
                ),
                modifier = Modifier.weight(1f).height(48.dp),
            ) {
                if (state.isBusy) {
                    CircularProgressIndicator(
                        color = FinanceColors.OnAccent,
                        modifier = Modifier.height(20.dp),
                    )
                } else {
                    Text("Simpan rekening", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun TypeSegment(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onSelect: () -> Unit,
) {
    Column(
        modifier = modifier
            .clickable(onClick = onSelect)
            .background(
                if (selected) FinanceColors.AccentSoft else MaterialTheme.colorScheme.surface,
                RoundedCornerShape(12.dp),
            )
            .border(
                1.dp,
                if (selected) FinanceColors.Accent else MaterialTheme.colorScheme.outline,
                RoundedCornerShape(12.dp),
            )
            .padding(vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            color = if (selected) FinanceColors.Accent else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
