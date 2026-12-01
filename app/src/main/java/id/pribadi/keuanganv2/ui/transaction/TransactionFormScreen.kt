package id.pribadi.keuanganv2.ui.transaction

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.pribadi.keuanganv2.data.TransactionType
import id.pribadi.keuanganv2.ui.components.rememberMaskedField
import id.pribadi.keuanganv2.ui.theme.FinanceColors
import id.pribadi.keuanganv2.util.formatAmountInput
import id.pribadi.keuanganv2.util.formatDateTyping

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TransactionFormScreen(
    fixedType: String?,
    transactionId: String?,
    onSaved: () -> Unit,
    viewModel: TransactionFormViewModel,
) {
    val type by viewModel.type.collectAsState()
    val amount by viewModel.amount.collectAsState()
    val title by viewModel.title.collectAsState()
    val categoryId by viewModel.categoryId.collectAsState()
    val date by viewModel.date.collectAsState()
    val note by viewModel.note.collectAsState()
    val error by viewModel.error.collectAsState()
    val isBusy by viewModel.isBusy.collectAsState()
    val editing by viewModel.editing.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val existingPhotos by viewModel.existing.collectAsState()
    val stagedUris by viewModel.stagedUris.collectAsState()
    val removedPhotoIds by viewModel.removedIds.collectAsState()
    val isEditing = editing != null

    val pickPhotos = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.PickMultipleVisualMedia(maxItems = 4),
    ) { uris ->
        if (uris.isNotEmpty()) viewModel.addStagedPhotos(uris.map { it.toString() })
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = if (isEditing) "Detail transaksi" else when (type) {
                    TransactionType.INCOME -> "Catat pemasukan"
                    TransactionType.EXPENSE -> "Catat pengeluaran"
                    else -> "Catat dengan cepat"
                },
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                letterSpacing = (-0.3).sp,
            )
            Text(
                text = if (isEditing) {
                    "Ubah informasi atau hapus transaksi ini."
                } else {
                    "Transaksi tersimpan di perangkat ini."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (!viewModel.isTypeLocked) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest, RoundedCornerShape(16.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                TypeButton("Pengeluaran", TransactionType.EXPENSE, type == TransactionType.EXPENSE, Modifier.weight(1f)) {
                    viewModel.setType(TransactionType.EXPENSE)
                }
                TypeButton("Pemasukan", TransactionType.INCOME, type == TransactionType.INCOME, Modifier.weight(1f)) {
                    viewModel.setType(TransactionType.INCOME)
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Nominal",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            val (amountField, onAmountFieldChange) = rememberMaskedField(
                value = amount,
                onValueChange = viewModel::onAmountChange,
                mask = { formatAmountInput(it) },
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(16.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
            ) {
                Text(
                    text = "Rp",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = FinanceColors.Accent,
                )
                androidx.compose.foundation.text.BasicTextField(
                    value = amountField,
                    onValueChange = onAmountFieldChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    ),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.weight(1f),
                )
            }
            Text(
                text = "Gunakan angka bulat, misalnya 25.000.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Nama transaksi",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            OutlinedTextField(
                value = title,
                onValueChange = viewModel::onTitleChange,
                singleLine = true,
                placeholder = {
                    Text(
                        text = if (type == TransactionType.INCOME) "Contoh: Gaji bulanan" else "Contoh: Belanja makan",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        // Sumber dana: hanya untuk pengeluaran, dan hanya bila ada pinjaman
        // aktif. Default Saldo; memilih pinjaman menandai transaksi dengan
        // dana hutang sehingga kartu pinjaman bisa menunjukkan terpakainya.
        val activeHutangLoans by viewModel.activeHutangLoans.collectAsState()
        val sourceLoanId by viewModel.sourceLoanId.collectAsState()
        if (type == TransactionType.EXPENSE && activeHutangLoans.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Sumber dana",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SourceChip(
                        label = "Saldo",
                        selected = sourceLoanId == null,
                        onClick = { viewModel.onSourceLoanChange(null) },
                    )
                    activeHutangLoans.forEach { loan ->
                        SourceChip(
                            label = loan.name,
                            selected = sourceLoanId == loan.id,
                            onClick = { viewModel.onSourceLoanChange(loan.id) },
                        )
                    }
                }
                Text(
                    text = "Pilih pinjaman bila pengeluaran ini memakai dananya; saldo sendiri tidak terpotong pencatatannya.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Kategori",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (categories.isEmpty()) {
                Text(
                    text = "Belum ada kategori untuk jenis transaksi ini.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    categories.forEach { category ->
                        val selected = category.id == categoryId
                        Text(
                            text = category.name,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                            color = if (selected) FinanceColors.Accent else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .clickable { viewModel.onCategoryChange(category.id) }
                                .background(
                                    if (selected) FinanceColors.AccentSoft else MaterialTheme.colorScheme.surface,
                                    RoundedCornerShape(16.dp),
                                )
                                .border(
                                    1.dp,
                                    if (selected) FinanceColors.Accent else MaterialTheme.colorScheme.outline,
                                    RoundedCornerShape(16.dp),
                                )
                                .padding(horizontal = 13.dp, vertical = 12.dp),
                        )
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Tanggal",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            val (dateField, onDateFieldChange) = rememberMaskedField(
                value = date,
                onValueChange = viewModel::onDateChange,
                mask = { formatDateTyping(it) },
            )
            OutlinedTextField(
                value = dateField,
                onValueChange = onDateFieldChange,
                singleLine = true,
                placeholder = {
                    Text(
                        text = "DD/MM/YYYY",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                shape = RoundedCornerShape(12.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Catatan (opsional)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            OutlinedTextField(
                value = note,
                onValueChange = viewModel::onNoteChange,
                placeholder = {
                    Text(
                        text = "Tambahkan detail jika diperlukan",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                minLines = 3,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Foto bukti (opsional)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                OutlinedButton(
                    onClick = {
                        pickPhotos.launch(
                            androidx.activity.result.PickVisualMediaRequest(
                                androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly,
                            ),
                        )
                    },
                    enabled = !isBusy,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(40.dp),
                ) {
                    Text("Pilih foto", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
            }
            id.pribadi.keuanganv2.ui.transaction.AttachmentStrip(
                existing = existingPhotos,
                removedIds = removedPhotoIds,
                stagedUris = stagedUris,
                pathFor = viewModel::photoPathFor,
                onRemoveExisting = viewModel::removeExistingPhoto,
                onRemoveStaged = viewModel::removeStagedPhoto,
            )
        }

        error?.let { message ->
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(bottom = 12.dp)) {
            OutlinedButton(
                onClick = onSaved,
                enabled = !isBusy,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.height(48.dp),
            ) {
                Text("Batal", fontWeight = FontWeight.Bold)
            }
            Button(
                onClick = viewModel::save,
                enabled = !isBusy,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = FinanceColors.Accent,
                    contentColor = FinanceColors.OnAccent,
                ),
                modifier = Modifier.weight(1f).height(48.dp),
            ) {
                if (isBusy && !isEditing) {
                    CircularProgressIndicator(
                        color = FinanceColors.OnAccent,
                        modifier = Modifier.height(20.dp),
                    )
                } else {
                    Text("Simpan transaksi", fontWeight = FontWeight.Bold)
                }
            }
        }

        if (isEditing) {
            var showDeleteDialog by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
            androidx.compose.material3.OutlinedButton(
                onClick = { showDeleteDialog = true },
                enabled = !isBusy,
                shape = RoundedCornerShape(12.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, FinanceColors.NegativeSoft),
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
                Text(
                    text = "Hapus transaksi",
                    fontWeight = FontWeight.Bold,
                    color = FinanceColors.Negative,
                )
            }

            if (showDeleteDialog) {
                androidx.compose.material3.AlertDialog(
                    onDismissRequest = { showDeleteDialog = false },
                    title = { Text("Hapus transaksi?") },
                    text = {
                        Text("\u201C${editing?.title}\u201D akan dihapus dari riwayat.")
                    },
                    confirmButton = {
                        TextButton(onClick = {
                            showDeleteDialog = false
                            viewModel.delete()
                        }) {
                            Text("Hapus", color = FinanceColors.Negative, fontWeight = FontWeight.Bold)
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showDeleteDialog = false }) {
                            Text("Batal")
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun SourceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
        color = if (selected) FinanceColors.Accent else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .clickable(onClick = onClick)
            .background(
                if (selected) FinanceColors.AccentSoft else MaterialTheme.colorScheme.surfaceContainerHighest,
                RoundedCornerShape(12.dp),
            )
            .border(
                1.dp,
                if (selected) FinanceColors.Accent else MaterialTheme.colorScheme.outline,
                RoundedCornerShape(12.dp),
            )
            .padding(horizontal = 13.dp, vertical = 10.dp),
    )
}

@Composable
private fun TypeButton(
    label: String,
    type: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onSelect: () -> Unit,
) {
    Column(
        modifier = modifier
            .clickable(onClick = onSelect)
            .background(
                if (selected) MaterialTheme.colorScheme.surface else androidx.compose.ui.graphics.Color.Transparent,
                RoundedCornerShape(12.dp),
            )
            .padding(vertical = 14.dp),
        horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = if (selected) FinanceColors.Accent else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
