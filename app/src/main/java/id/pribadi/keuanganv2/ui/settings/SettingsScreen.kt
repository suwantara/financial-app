package id.pribadi.keuanganv2.ui.settings

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.toggleable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.CurrencyExchange
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.TextSnippet
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.pribadi.keuanganv2.BuildConfig
import id.pribadi.keuanganv2.update.AppUpdate
import id.pribadi.keuanganv2.update.AppUpdateChecker
import id.pribadi.keuanganv2.update.downloadAndPromptInstall
import id.pribadi.keuanganv2.ui.backup.BackupScreen
import id.pribadi.keuanganv2.ui.backup.BackupViewModel
import id.pribadi.keuanganv2.ui.theme.FinanceColors
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Layar Lainnya: menu pengaturan berkelompok per fungsi. Tiap baris
 * membuka layar submenu tersendiri.
 */
@Composable
fun SettingsScreen(
    isDarkTheme: Boolean,
    onThemeChange: (Boolean) -> Unit,
    onOpen: (String) -> Unit,
    onBack: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("settings", Context.MODE_PRIVATE) }
    var lockEnabled by remember { mutableStateOf(prefs.getBoolean("app_lock_enabled", false)) }
    var remindersEnabled by remember { mutableStateOf(prefs.getBoolean("reminders_enabled", false)) }
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    var updateMessage by remember { mutableStateOf<String?>(null) }
    var updateDialog by remember { mutableStateOf<id.pribadi.keuanganv2.update.AppUpdate?>(null) }

    LaunchedEffect(Unit) {
        lockEnabled = prefs.getBoolean("app_lock_enabled", false)
        remindersEnabled = prefs.getBoolean("reminders_enabled", false)
    }

    // Status cek update dirender di bawah footer versi yang letaknya di
    // dasar kolom; gulir otomatis agar pesan selalu terlihat.
    LaunchedEffect(updateMessage) {
        if (updateMessage != null) {
            delay(150)
            scrollState.animateScrollTo(scrollState.maxValue)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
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
                    text = "Pengaturan",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    letterSpacing = (-0.3).sp,
                )
            }
            Text(
                text = "Data tersimpan di perangkat ini, tanpa akun atau sinkronisasi cloud.",
                style = MaterialTheme.typography.bodySmall,
                color = FinanceColors.Muted,
            )
        }

        SettingsGroup("Tampilan") {
            SettingsSwitchRow(
                title = "Mode gelap",
                summary = if (isDarkTheme) "Tema gelap aktif" else "Tema terang aktif",
                checked = isDarkTheme,
                onCheckedChange = onThemeChange,
            )
        }

        SettingsGroup("Keamanan") {
            SettingsRow(
                icon = Icons.Outlined.Lock,
                title = "Kunci aplikasi",
                summary = if (lockEnabled) "Aktif" else "Nonaktif",
            ) { onOpen("settings/lock") }
        }

        SettingsGroup("Pengingat") {
            SettingsRow(
                icon = Icons.Outlined.Notifications,
                title = "Pengingat langganan",
                summary = if (remindersEnabled) "Aktif harian" else "Nonaktif",
            ) { onOpen("settings/reminders") }
        }

        SettingsGroup("Mata uang") {
            SettingsRow(
                icon = Icons.Outlined.CurrencyExchange,
                title = "Kurs mata uang",
                summary = "Kurs otomatis dan riwayat USD, SGD, EUR",
            ) { onOpen("settings/rates") }
        }

        SettingsGroup("Data & cadangan") {
            SettingsRow(
                icon = Icons.Outlined.Category,
                title = "Kategori",
                summary = "Kelola daftar kategori",
            ) { onOpen("settings/categories") }
            SettingsRowDivider()
            SettingsRow(
                icon = Icons.Outlined.Backup,
                title = "Backup & pemulihan",
                summary = "File .kfb terenkripsi",
            ) { onOpen("settings/backup") }
            SettingsRowDivider()
            SettingsRow(
                icon = Icons.Outlined.TextSnippet,
                title = "Ekspor laporan",
                summary = "Ekspor ke CSV atau Excel (.xlsx)",
            ) { onOpen("settings/csv") }
        }

        Text(
            text = "KENDALI · v${id.pribadi.keuanganv2.BuildConfig.VERSION_NAME}",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(vertical = 14.dp)
                .clickable {
                    scope.launch {
                        updateMessage = "Memeriksa update..."
                        val update = id.pribadi.keuanganv2.update.AppUpdateChecker.checkNow(context)
                        updateMessage = if (update == null) {
                            "Aplikasi sudah versi terbaru."
                        } else {
                            null
                        }
                        updateDialog = update
                    }
                },
        )

        updateMessage?.let { message ->
            Text(
                text = message,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
        }
        updateDialog?.let { update ->
            androidx.compose.material3.AlertDialog(
                onDismissRequest = { updateDialog = null },
                title = { Text("Update tersedia") },
                text = {
                    Column {
                        Text(
                            text = "Kendali ${update.latestVersion} tersedia " +
                                "(terpasang v${id.pribadi.keuanganv2.BuildConfig.VERSION_NAME}).",
                        )
                        Text(
                            text = "Unduhan berasal dari GitHub; data keuangan tidak dikirim ke mana pun.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                confirmButton = {
                    androidx.compose.material3.TextButton(onClick = {
                        updateDialog = null
                        val url = update.downloadUrl
                        if (url != null) {
                            id.pribadi.keuanganv2.update.downloadAndPromptInstall(context, url)
                        } else {
                            context.startActivity(
                                android.content.Intent(
                                    android.content.Intent.ACTION_VIEW,
                                    android.net.Uri.parse(update.releaseUrl),
                                ).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK),
                            )
                        }
                    }) {
                        Text("Unduh & pasang", fontWeight = FontWeight.Bold, color = FinanceColors.Accent)
                    }
                },
                dismissButton = {
                    androidx.compose.material3.TextButton(onClick = { updateDialog = null }) {
                        Text("Nanti")
                    }
                },
            )
        }
    }
}

@Composable
private fun SettingsGroup(
    label: String,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    Column {
        SectionLabel(label)
        Spacer(Modifier.height(2.dp))
        content()
    }
}

@Composable
private fun SettingsRowDivider() {
    HorizontalDivider(color = FinanceColors.Line)
}

/** Satu baris pengaturan: ikon kecil, judul, ringkasan status, chevron. */
@Composable
private fun SettingsRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    summary: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick, onClickLabel = title)
            .padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .background(FinanceColors.SurfaceRaised, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = FinanceColors.Muted,
                modifier = Modifier.size(19.dp),
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = FinanceColors.Ink,
            )
            Text(
                text = summary,
                style = MaterialTheme.typography.bodySmall,
                color = FinanceColors.Muted,
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = FinanceColors.Muted,
        )
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    summary: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = FinanceColors.Ink,
            )
            Text(
                text = summary,
                style = MaterialTheme.typography.bodySmall,
                color = FinanceColors.Muted,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = null,
            modifier = Modifier.semantics { contentDescription = title },
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        letterSpacing = 1.4.sp,
        color = FinanceColors.Muted,
    )
}
