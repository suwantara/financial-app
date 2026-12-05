package id.pribadi.keuanganv2.ui.wallet

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Wallet
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import id.pribadi.keuanganv2.data.WalletAccountType
import id.pribadi.keuanganv2.data.local.entity.HISTORY_WALLET_ID
import id.pribadi.keuanganv2.domain.formatMoney
import id.pribadi.keuanganv2.domain.parseMinorUnits
import id.pribadi.keuanganv2.data.local.entity.WalletAccountEntity
import id.pribadi.keuanganv2.ui.theme.FinanceColors
import id.pribadi.keuanganv2.util.formatAccountNumberDisplay
import id.pribadi.keuanganv2.util.maskAccountNumber
import kotlinx.coroutines.delay

private data class CopiedKey(val accountId: String, val field: String)

@Composable
fun WalletScreen(
    onCreate: () -> Unit,
    onEdit: (String) -> Unit,
    viewModel: WalletViewModel,
    onBack: (() -> Unit)? = null,
) {
    val state by viewModel.uiState.collectAsState()
    val deleteError by viewModel.deleteError.collectAsState()
    var numbersVisible by rememberSaveable { mutableStateOf(false) }
    var expandedId by rememberSaveable { mutableStateOf<String?>(null) }
    var adjusting by rememberSaveable { mutableStateOf<String?>(null) }
    var actualBalance by rememberSaveable { mutableStateOf("") }
    var deleting by rememberSaveable { mutableStateOf<String?>(null) }
    var copiedKey by remember { mutableStateOf<CopiedKey?>(null) }

    LaunchedEffect(copiedKey) {
        if (copiedKey != null) {
            delay(2_000)
            copiedKey = null
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                    text = "Dompet",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    letterSpacing = (-0.3).sp,
                )
            }
            Text(
                text = "Rekening dan e-wallet untuk transfer. Ketuk kartu, salin nomor atau nama pemiliknya.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Button(
            onClick = onCreate,
            enabled = !state.isLoading,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = FinanceColors.AccentFill,
                contentColor = FinanceColors.OnAccentFill,
            ),
            modifier = Modifier.height(56.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.Wallet,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.size(10.dp))
            Text("Tambah rekening", fontWeight = FontWeight.ExtraBold)
        }

        state.error?.let { message ->
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
        }

        when {
            state.isLoading && state.accounts.isEmpty() -> Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = FinanceColors.Accent)
            }

            state.accounts.isEmpty() -> Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(20.dp))
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Dompet masih kosong",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "Simpan nomor rekening bank atau e-wallet untuk menyalinnya cepat saat diminta transfer.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }

            else -> {
                val clipboard = LocalClipboardManager.current
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier
                            .clickable { numbersVisible = !numbersVisible }
                            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp))
                            .padding(horizontal = 10.dp)
                            .heightIn(min = 48.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = if (numbersVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = if (numbersVisible) "Sembunyikan nomor rekening" else "Lihat nomor rekening",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = "${state.accounts.size} dompet",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                deleteError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    state.accounts.forEach { account ->
                        WalletCard(
                            account = account,
                            balance = state.balances[account.id] ?: 0,
                            numbersVisible = numbersVisible,
                            expanded = expandedId == account.id,
                            copied = copiedKey,
                            onToggleExpand = {
                                expandedId = if (expandedId == account.id) null else account.id
                            },
                            onCopy = { value, field ->
                                clipboard.setText(AnnotatedString(value))
                                copiedKey = CopiedKey(account.id, field)
                            },
                            onEdit = { onEdit(account.id) },
                            onAdjust = {
                                actualBalance = state.balances[account.id]?.toString().orEmpty()
                                adjusting = account.id
                            },
                            onDelete = { deleting = account.id },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }

    adjusting?.let { id ->
        val currency = state.accounts.firstOrNull { it.id == id }?.currencyCode ?: "IDR"
        val amount = parseMinorUnits(actualBalance, currency)
        AlertDialog(
            onDismissRequest = { adjusting = null },
            title = { Text("Penyesuaian saldo") },
            text = {
                OutlinedTextField(
                    value = actualBalance,
                    onValueChange = { if (it.length <= 24 && it.matches(Regex("-?[0-9]*([,.][0-9]*)?"))) actualBalance = it },
                    label = { Text("Saldo sebenarnya ($currency)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    supportingText = { Text("Selisih dicatat sebagai penyesuaian saldo.") },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (amount != null) viewModel.reconcile(id, amount) { adjusting = null }
                }, enabled = amount != null) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { adjusting = null }) { Text("Batal") } },
        )
    }

    deleting?.let { id ->
        val account = state.accounts.firstOrNull { it.id == id }
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Hapus ${account?.name ?: "rekening"}?") },
            text = { Text("Kartu rekening akan dihapus dari dompet.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.delete(id)
                    deleting = null
                }) {
                    Text("Hapus", color = FinanceColors.Negative, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleting = null }) {
                    Text("Batal")
                }
            },
        )
    }
}

@Composable
private fun WalletCard(
    account: WalletAccountEntity,
    balance: Long,
    numbersVisible: Boolean,
    expanded: Boolean,
    copied: CopiedKey?,
    onToggleExpand: () -> Unit,
    onCopy: (String, String) -> Unit,
    onEdit: () -> Unit,
    onAdjust: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isCard = account.type == WalletAccountType.CARD
    val isBank = account.type == WalletAccountType.BANK
    val container = when {
        isCard -> FinanceColors.NegativeSoft
        isBank -> FinanceColors.AccentSoft
        account.type == WalletAccountType.CASH -> FinanceColors.SurfaceRaised
        account.type == WalletAccountType.INVESTMENT -> FinanceColors.WarningContainer
        else -> FinanceColors.LavenderSoft
    }
    val accent = when {
        isCard -> FinanceColors.Negative
        isBank -> FinanceColors.Accent
        account.type == WalletAccountType.CASH -> FinanceColors.Muted
        account.type == WalletAccountType.INVESTMENT -> FinanceColors.Warning
        else -> FinanceColors.Lavender
    }
    val badge = when {
        isCard -> account.cardNetwork?.uppercase() ?: "KARTU"
        isBank -> "BANK"
        account.type == WalletAccountType.CASH -> "TUNAI"
        account.type == WalletAccountType.INVESTMENT -> "INVESTASI"
        else -> "E-WALLET"
    }
    val icon = when {
        isCard -> Icons.Filled.CreditCard
        isBank -> Icons.Filled.Business
        account.type == WalletAccountType.CASH -> Icons.Outlined.Payments
        account.type == WalletAccountType.INVESTMENT -> Icons.Outlined.TrendingUp
        else -> Icons.Filled.Wallet
    }
    val radius = if (isCard || isBank) 20.dp else 16.dp
    val numberShown = if (numbersVisible) {
        formatAccountNumberDisplay(account.accountNumber)
    } else {
        maskAccountNumber(account.accountNumber)
    }

    Column(
        modifier = modifier
            .clickable(onClick = onToggleExpand, onClickLabel = "Buka kartu ${account.name}")
            .background(container, RoundedCornerShape(radius))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .border(1.5.dp, accent, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(20.dp),
                )
            }
            Text(
                text = account.name,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = FinanceColors.Ink,
                letterSpacing = (-0.2).sp,
                maxLines = 1,
            )
            Text(
                text = badge,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
                color = accent,
                modifier = Modifier
                    .background(FinanceColors.Surface.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            )
            Icon(
                imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                contentDescription = null,
                tint = FinanceColors.Muted,
            )
        }

        Text(
            text = formatMoney(balance, account.currencyCode),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = FinanceColors.Ink,
        )
        if (account.accountNumber.isNotBlank()) {
            Text(
                text = numberShown,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.5.sp,
                color = FinanceColors.Ink,
            )
        }

        if (expanded) {
            HorizontalDivider(color = FinanceColors.Line)
            if (account.ownerName.isNotBlank()) CopyRow(
                label = "Nama pemilik",
                value = account.ownerName,
                copied = copied?.field == "owner",
                copyLabel = "Salin nama pemilik ${account.name}",
                onCopy = { onCopy(account.ownerName, "owner") },
            )
            if (account.accountNumber.isNotBlank()) CopyRow(
                label = "Nomor",
                value = numberShown,
                copied = copied?.field == "number",
                copyLabel = "Salin nomor ${account.name}",
                onCopy = { onCopy(account.accountNumber, "number") },
            )
            if (isCard) {
                CopyRow(
                    label = "Berlaku sampai",
                    value = account.cardExpiry ?: "-",
                    copied = copied?.field == "expiry",
                    copyLabel = "Salin masa berlaku ${account.name}",
                    onCopy = { onCopy(account.cardExpiry ?: "", "expiry") },
                )
            }
            account.note?.let { note ->
                Text(
                    text = note,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            TextButton(onClick = onAdjust) { Text("Sesuaikan saldo") }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onEdit,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.height(48.dp).weight(1f),
                ) {
                    Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(15.dp), tint = MaterialTheme.colorScheme.onSurface)
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("Ubah", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                }
                if (account.id != HISTORY_WALLET_ID) OutlinedButton(
                    onClick = onDelete,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, FinanceColors.Negative.copy(alpha = 0.5f)),
                    modifier = Modifier.height(48.dp).weight(1f),
                ) {
                    Icon(Icons.Outlined.Delete, contentDescription = null, modifier = Modifier.size(15.dp), tint = FinanceColors.Negative)
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("Hapus", fontWeight = FontWeight.Bold, color = FinanceColors.Negative)
                }
            }
        }
    }
}

@Composable
private fun CopyRow(
    label: String,
    value: String,
    copied: Boolean,
    copyLabel: String,
    onCopy: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        Row(
            modifier = Modifier
                .clickable(onClick = onCopy, onClickLabel = copyLabel)
                .background(FinanceColors.Surface.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = if (copied) Icons.Filled.Check else Icons.Outlined.ContentCopy,
                contentDescription = null,
                tint = if (copied) FinanceColors.Accent else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(15.dp),
            )
            Text(
                text = if (copied) "Tersalin" else "Salin",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = if (copied) FinanceColors.Accent else MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}
