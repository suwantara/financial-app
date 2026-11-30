package id.pribadi.keuanganv2.ui.settings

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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.pribadi.keuanganv2.ui.backup.BackupScreen
import id.pribadi.keuanganv2.ui.backup.BackupViewModel
import id.pribadi.keuanganv2.ui.theme.FinanceColors
import androidx.lifecycle.viewmodel.compose.viewModel
import android.content.Context

/**
 * Layar Lainnya: menu berkelompok per fungsi, tiap baris membuka layar
 * submenu tersendiri (pengingat, kunci, kategori, backup).
 */
@Composable
fun SettingsScreen(
    onOpen: (String) -> Unit,
    backupViewModel: BackupViewModel = viewModel(factory = BackupViewModel.Factory),
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("settings", Context.MODE_PRIVATE) }
    var lockEnabled by remember { mutableStateOf(prefs.getBoolean("app_lock_enabled", false)) }
    var remindersEnabled by remember { mutableStateOf(prefs.getBoolean("reminders_enabled", false)) }

    LaunchedEffect(Unit) {
        lockEnabled = prefs.getBoolean("app_lock_enabled", false)
        remindersEnabled = prefs.getBoolean("reminders_enabled", false)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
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

        SectionLabel("KEAMANAN")
        SettingsCard {
            MenuRow(
                icon = { Icon(Icons.Outlined.Lock, null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(19.dp)) },
                title = "Kunci aplikasi",
                summary = if (lockEnabled) "Aktif" else "Nonaktif",
                onClick = { onOpen("settings/lock") },
            )
        }

        SectionLabel("PENGINGAT")
        SettingsCard {
            MenuRow(
                icon = { Icon(Icons.Outlined.Notifications, null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(19.dp)) },
                title = "Pengingat tagihan",
                summary = if (remindersEnabled) "Aktif harian" else "Nonaktif",
                onClick = { onOpen("settings/reminders") },
            )
        }

        SectionLabel("DATA & CADANGAN")
        SettingsCard {
            MenuRow(
                icon = { Icon(Icons.Outlined.Category, null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(19.dp)) },
                title = "Kategori",
                summary = "Kelola daftar kategori",
                onClick = { onOpen("settings/categories") },
            )
            Spacer(modifier = Modifier.height(1.dp).background(MaterialTheme.colorScheme.outlineVariant).fillMaxWidth())
            MenuRow(
                icon = { Icon(Icons.Outlined.Backup, null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(19.dp)) },
                title = "Backup & pemulihan",
                summary = "File .kfb terenkripsi",
                onClick = { onOpen("settings/backup") },
            )
        }
        BackupScreen(backupViewModel)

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
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = 1.2.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun SettingsCard(content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(16.dp)),
    ) {
        content()
    }
}

@Composable
private fun MenuRow(
    icon: @Composable () -> Unit,
    title: String,
    summary: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick, onClickLabel = title)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center,
        ) {
            icon()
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
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
    }
}
