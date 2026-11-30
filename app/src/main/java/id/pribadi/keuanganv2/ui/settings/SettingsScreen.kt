package id.pribadi.keuanganv2.ui.settings

import android.content.Context
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.pribadi.keuanganv2.KeuanganApplication
import id.pribadi.keuanganv2.data.local.entity.CategoryEntity
import id.pribadi.keuanganv2.data.local.entity.SubscriptionEntity
import id.pribadi.keuanganv2.data.local.entity.TransactionEntity
import id.pribadi.keuanganv2.data.local.entity.WalletAccountEntity
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first
import id.pribadi.keuanganv2.util.formatRupiah
import id.pribadi.keuanganv2.util.formatRupiahCompact
import id.pribadi.keuanganv2.reminder.ReminderScheduler
import id.pribadi.keuanganv2.ui.backup.BackupCard
import id.pribadi.keuanganv2.ui.backup.BackupScreen
import id.pribadi.keuanganv2.ui.backup.BackupViewModel
import id.pribadi.keuanganv2.ui.backup.BackupScreen
import id.pribadi.keuanganv2.ui.theme.FinanceColors

@Composable
fun SettingsScreen(viewModel: BackupViewModel = viewModel(factory = BackupViewModel.Factory)) {
    val state by viewModel.uiState.collectAsState()
    var remindersOn by rememberSaveable { mutableStateOf(false) }
    var reminderNote by rememberSaveable { mutableStateOf<String?>(null) }
    var lockOn by rememberSaveable { mutableStateOf(false) }
    var lockNote by rememberSaveable { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            ReminderScheduler.enable(context)
            remindersOn = true
            reminderNote = "Pengingat harian aktif. Cek pertama dijalankan sekarang."
        } else {
            reminderNote = "Izin notifikasi ditolak. Aktifkan izin untuk menerima pengingat."
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Text(
                text = "Keuanganmu, tetap dalam kendalimu.",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                letterSpacing = (-0.3).sp,
            )
            Text(
                text = "Data tersimpan di perangkat ini, tanpa akun atau sinkronisasi cloud.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(18.dp))
                .padding(15.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(FinanceColors.SurfaceRaised, RoundedCornerShape(13.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(19.dp),
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Data tersimpan di perangkat",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "Tanpa akun atau sinkronisasi cloud.",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        BackupCard(title = "Pengingat tagihan") {
            Text(
                text = "Notifikasi harian H-3 untuk langganan aktif yang jatuh tempo.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        val granted = Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(
                            context,
                            android.Manifest.permission.POST_NOTIFICATIONS,
                        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                        if (granted) {
                            ReminderScheduler.enable(context)
                            remindersOn = true
                            reminderNote = "Pengingat harian aktif. Cek pertama dijalankan sekarang."
                        } else {
                            permissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                        }
                    },
                    enabled = !remindersOn,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = FinanceColors.Accent,
                        contentColor = FinanceColors.OnAccent,
                    ),
                    modifier = Modifier.weight(1f).height(48.dp),
                ) {
                    Text("Aktifkan", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = {
                        ReminderScheduler.disable(context)
                        remindersOn = false
                        reminderNote = "Pengingat dinonaktifkan."
                    },
                    enabled = remindersOn,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(48.dp),
                ) {
                    Text("Nonaktifkan", fontWeight = FontWeight.Bold)
                }
            }
            if (Build.VERSION.SDK_INT >= 33) {
                Text(
                    text = "Izin notifikasi: ${if (remindersOn) "terpakai oleh pengingat" else "akan diminta saat mengaktifkan"}.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            reminderNote?.let { message ->
                Text(
                    text = message,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = FinanceColors.Accent,
                )
            }
        }

        CategoryManagerCard()
        BudgetCard()
        CsvCard()

        BackupScreen(viewModel = viewModel(factory = BackupViewModel.Factory))

        Text(
            text = "KEUANGAN PRIBADI · VERSI KOTLIN",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
    }
}

@Composable
private fun CategoryManagerCard() {
    val app = androidx.compose.ui.platform.LocalContext.current.applicationContext as KeuanganApplication
    val repository = app.repository
    val scope = androidx.compose.runtime.rememberCoroutineScope()

    var type by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf("expense") }
    var newName by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf("") }
    var editingId by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<String?>(null) }
    var editingName by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf("") }
    var categories by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<List<id.pribadi.keuanganv2.data.local.entity.CategoryEntity>>(emptyList()) }
    var message by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<String?>(null) }

    val load: () -> Unit = {
        scope.launch {
            categories = repository.observeCategories(type).first()
        }
    }

    androidx.compose.runtime.LaunchedEffect(type) { load() }

    BackupCard(title = "Kategori") {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TypeChip("Pengeluaran", type == "expense") { type = "expense" }
            TypeChip("Pemasukan", type == "income") { type = "income" }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            androidx.compose.material3.OutlinedTextField(
                value = newName,
                onValueChange = { newName = it },
                singleLine = true,
                placeholder = {
                    Text(
                        text = if (type == "expense") "Kategori pengeluaran baru" else "Kategori pemasukan baru",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f),
            )
            androidx.compose.material3.Button(
                onClick = {
                    scope.launch {
                        message = repository.createCategory(newName, type)
                        if (message == null) {
                            newName = ""
                            load()
                            message = "Kategori ditambahkan."
                        }
                    }
                },
                shape = RoundedCornerShape(14.dp),
                colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                    containerColor = FinanceColors.Accent,
                    contentColor = FinanceColors.OnAccent,
                ),
                modifier = Modifier.height(48.dp),
            ) {
                Text("Tambah", fontWeight = FontWeight.Bold)
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            categories.forEach { category ->
                if (editingId == category.id) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        androidx.compose.material3.OutlinedTextField(
                            value = editingName,
                            onValueChange = { editingName = it },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = {
                                editingId = null
                                editingName = ""
                            }) { Text("Batal") }
                            TextButton(onClick = {
                                scope.launch {
                                    message = repository.renameCategory(category.id, editingName)
                                    if (message == null) {
                                        editingId = null
                                        load()
                                    }
                                }
                            }) { Text("Simpan nama", fontWeight = FontWeight.Bold, color = FinanceColors.Accent) }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        id.pribadi.keuanganv2.ui.components.CategoryIcon(
                            categoryId = category.id,
                            categoryName = category.name,
                            type = category.type,
                            size = 32.dp,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = category.name,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            if (category.isDefault) {
                                Text(
                                    text = "Bawaan",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        TextButton(onClick = {
                            editingId = category.id
                            editingName = category.name
                        }) { Text("Ubah") }
                        TextButton(onClick = {
                            scope.launch {
                                message = repository.deleteCategory(category.id)
                                if (message == null) load()
                            }
                        }) { Text("Hapus", color = FinanceColors.Negative) }
                    }
                }
            }
        }

        message?.let { message ->
            Text(
                text = message,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (message.startsWith("Kategori") && message.contains("masih")) {
                    MaterialTheme.colorScheme.error
                } else {
                    FinanceColors.Accent
                },
            )
        }
    }
}

@Composable
private fun TypeChip(label: String, selected: Boolean, onSelect: () -> Unit) {
    Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
        color = if (selected) FinanceColors.Accent else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .clickable(onClick = onSelect)
            .background(
                if (selected) FinanceColors.AccentSoft else MaterialTheme.colorScheme.surfaceContainerHighest,
                RoundedCornerShape(14.dp),
            )
            .padding(horizontal = 13.dp, vertical = 10.dp),
    )
}

@Composable
private fun BudgetCard() {
    val app = androidx.compose.ui.platform.LocalContext.current.applicationContext as KeuanganApplication
    val repository = app.repository
    val scope = androidx.compose.runtime.rememberCoroutineScope()

    var input by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf("") }
    var current: Long? by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<Long?>(null) }
    var note by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<String?>(null) }

    androidx.compose.runtime.LaunchedEffect(Unit) {
        current = repository.getMonthlyBudget()
    }

    BackupCard(title = "Anggaran bulanan") {
        Text(
            text = "Batas pengeluaran tiap bulan. Muncul sebagai meter di kartu saldo Beranda.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest, RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Rp",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = FinanceColors.Accent,
                )
                androidx.compose.foundation.text.BasicTextField(
                    value = input,
                    onValueChange = { value ->
                        val digits = value.filter { ch -> ch.isDigit() }
                        input = if (digits.isEmpty()) "" else digits.toLongOrNull()?.let { java.text.NumberFormat.getIntegerInstance(java.util.Locale("id", "ID")).format(it) } ?: value
                    },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    ),
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                        keyboardType = androidx.compose.ui.text.input.KeyboardType.NumberPassword,
                    ),
                    modifier = Modifier.weight(1f),
                )
            }
            androidx.compose.material3.Button(
                onClick = {
                    scope.launch {
                        val digits = input.filter { ch -> ch.isDigit() }
                        val amount = digits.toLongOrNull()
                        if (amount == null || amount <= 0) {
                            note = "Masukkan nominal rupiah yang lebih besar dari nol."
                        } else {
                            repository.setMonthlyBudget(amount)
                            current = amount
                            note = "Anggaran ${formatRupiahCompact(amount)} / bulan tersimpan."
                        }
                    }
                },
                shape = RoundedCornerShape(14.dp),
                colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                    containerColor = FinanceColors.Accent,
                    contentColor = FinanceColors.OnAccent,
                ),
                modifier = Modifier.height(48.dp),
            ) {
                Text("Simpan", fontWeight = FontWeight.Bold)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = if (current != null) "Aktif: ${formatRupiah(current ?: 0)} / bulan" else "Belum ada anggaran.",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (current != null) {
                TextButton(
                    onClick = {
                        scope.launch {
                            repository.setMonthlyBudget(null)
                            current = null
                            note = "Anggaran dinonaktifkan."
                        }
                    },
                ) {
                    Text("Hapus", color = FinanceColors.Negative)
                }
            }
        }
    }
}

@Composable
private fun CsvCard() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val app = context.applicationContext as KeuanganApplication
    val repository = app.repository
    val scope = androidx.compose.runtime.rememberCoroutineScope()

    var busy by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    var note by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<String?>(null) }

    BackupCard(title = "Export CSV") {
        Text(
            text = "Semua transaksi dalam CSV, siap dibuka di spreadsheet.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        androidx.compose.material3.OutlinedButton(
            onClick = {
                scope.launch {
                    busy = true
                    try {
                        val content = repository.exportCsv()
                        val displayName = "keuangan-${java.time.LocalDate.now()}.csv"
                        val values = android.content.ContentValues().apply {
                            put(android.provider.MediaStore.MediaColumns.DISPLAY_NAME, displayName)
                            put(android.provider.MediaStore.MediaColumns.MIME_TYPE, "text/csv")
                            put(android.provider.MediaStore.MediaColumns.RELATIVE_PATH, "Download/KeuanganPribadi")
                        }
                        val outputUri = context.contentResolver.insert(
                            android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                            values,
                        )
                        if (outputUri == null) {
                            note = "Tidak dapat membuat file di Downloads."
                        } else {
                            context.contentResolver.openOutputStream(outputUri)?.use { output ->
                                output.write(content.toByteArray(Charsets.UTF_8))
                            }
                            note = "CSV tersimpan di Download/KeuanganPribadi/$displayName"
                        }
                    } catch (error: Exception) {
                        note = "Export gagal: " + (error.message ?: "coba lagi.")
                    } finally {
                        busy = false
                    }
                }
            },
            enabled = !busy,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(48.dp),
        ) {
            if (busy) {
                CircularProgressIndicator(modifier = Modifier.height(18.dp), color = FinanceColors.Accent)
            } else {
                Text("Export semua transaksi", fontWeight = FontWeight.Bold)
            }
        }
        note?.let { message ->
            Text(
                text = message,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
