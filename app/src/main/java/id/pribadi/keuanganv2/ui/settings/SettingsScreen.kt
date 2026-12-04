package id.pribadi.keuanganv2.ui.settings

import android.content.Context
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.CurrencyExchange
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Handshake
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Savings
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

        SectionLabel("Tampilan")
        SettingsCard {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Mode gelap", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        if (isDarkTheme) "Tema gelap aktif" else "Tema terang aktif",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = isDarkTheme,
                    onCheckedChange = onThemeChange,
                    modifier = Modifier.semantics { contentDescription = "Mode gelap" },
                )
            }
        }

        // ===== KEAMANAN =====
        SectionLabel("Keamanan")
        SettingsCard {
            MenuRow(
                icon = Icons.Outlined.Lock,
                title = "Kunci aplikasi",
                summary = if (lockEnabled) "Aktif" else "Nonaktif",
                onClick = { onOpen("settings/lock") },
            )
        }

        // ===== PENGINGAT =====
        SectionLabel("Pengingat")
        SettingsCard {
            MenuRow(
                icon = Icons.Outlined.Notifications,
                title = "Pengingat tagihan",
                summary = if (remindersEnabled) "Aktif harian" else "Nonaktif",
                onClick = { onOpen("settings/reminders") },
            )
        }

        // ===== PERENCANAAN =====
        SectionLabel("Perencanaan")
        SettingsCard {
            MenuRow(
                icon = Icons.Outlined.Savings,
                title = "Anggaran bulanan",
                summary = "Batas pengeluaran tiap bulan",
                onClick = { onOpen("settings/budget") },
            )
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 4.dp),
                color = MaterialTheme.colorScheme.outlineVariant,
            )
            MenuRow(
                icon = Icons.Outlined.Handshake,
                title = "Hutang & piutang",
                summary = "Pinjaman dengan tenor dan bunga",
                onClick = { onOpen("loans") },
            )
        }

        SectionLabel("Mata uang")
        SettingsCard {
            MenuRow(
                icon = Icons.Outlined.CurrencyExchange,
                title = "Kurs mata uang",
                summary = "Kurs otomatis dan riwayat USD, SGD, EUR",
                onClick = { onOpen("settings/rates") },
            )
        }

        // ===== DATA & CADANGAN =====
        SectionLabel("Data & cadangan")
        SettingsCard {
            MenuRow(
                icon = Icons.Outlined.Category,
                title = "Kategori",
                summary = "Kelola daftar kategori",
                onClick = { onOpen("settings/categories") },
            )
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 4.dp),
                color = MaterialTheme.colorScheme.outlineVariant,
            )
            MenuRow(
                icon = Icons.Outlined.Backup,
                title = "Backup & pemulihan",
                summary = "File .kfb terenkripsi",
                onClick = { onOpen("settings/backup") },
            )
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 4.dp),
                color = MaterialTheme.colorScheme.outlineVariant,
            )
            MenuRow(
                icon = Icons.Outlined.TextSnippet,
                title = "Ekspor laporan",
                summary = "Semua transaksi ke spreadsheet",
                onClick = { onOpen("settings/csv") },
            )
        }

        Text(
            text = "KENDALI · v${id.pribadi.keuanganv2.BuildConfig.VERSION_NAME}",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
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

/** Baris menu dengan ikon, judul, ringkasan status, dan chevron kanan. */
@Composable
private fun MenuRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    summary: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick, onClickLabel = title)
            .padding(horizontal = 4.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest, RoundedCornerShape(13.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(19.dp),
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = summary,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Kartu pembungkus satu kelompok baris menu. */
@Composable
private fun SettingsCard(content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(18.dp)),
    ) {
        content()
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = 1.2.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
