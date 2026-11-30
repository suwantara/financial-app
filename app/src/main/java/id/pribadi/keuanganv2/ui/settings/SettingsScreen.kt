package id.pribadi.keuanganv2.ui.settings

import android.content.Context
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
import androidx.compose.foundation.background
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
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import id.pribadi.keuanganv2.reminder.ReminderScheduler
import id.pribadi.keuanganv2.ui.backup.BackupCard
import id.pribadi.keuanganv2.ui.backup.BackupScreen
import id.pribadi.keuanganv2.ui.backup.BackupViewModel
import id.pribadi.keuanganv2.ui.theme.FinanceColors

/** Label seksi kapital kecil; pemisah kelompok fungsi di Lainnya. */
@Composable
private fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = 1.2.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
    )
}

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

        // ===== KEAMANAN =====
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionLabel("Keamanan")
            LockCard()
        }

        // ===== PENGINGAT =====
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionLabel("Pengingat")
            ReminderCard(
                enabled = remindersOn,
                note = reminderNote,
                onEnable = {
                    val needsPermission = Build.VERSION.SDK_INT >= 33 &&
                        ContextCompat.checkSelfPermission(
                            context,
                            android.Manifest.permission.POST_NOTIFICATIONS,
                        ) != android.content.pm.PackageManager.PERMISSION_GRANTED
                    if (needsPermission) {
                        permissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        ReminderScheduler.enable(context)
                        remindersOn = true
                        reminderNote = "Pengingat harian aktif. Cek pertama dijalankan sekarang."
                    }
                },
                onDisable = {
                    ReminderScheduler.disable(context)
                    remindersOn = false
                    reminderNote = "Pengingat dinonaktifkan."
                },
            )
        }

        // ===== DATA & CADANGAN =====
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionLabel("Data & cadangan")
            InfoCard()
            BackupScreen(viewModel = viewModel(factory = BackupViewModel.Factory))
        }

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
private fun ReminderCard(
    enabled: Boolean,
    note: String?,
    onEnable: () -> Unit,
    onDisable: () -> Unit,
) {
    BackupCard(title = "Pengingat tagihan") {
        Text(
            text = "Notifikasi harian H-3 untuk langganan aktif yang jatuh tempo.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onEnable,
                enabled = !enabled,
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
                onClick = onDisable,
                enabled = enabled,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).height(48.dp),
            ) {
                Text("Nonaktifkan", fontWeight = FontWeight.Bold)
            }
        }
        note?.let { message ->
            Text(
                text = message,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = FinanceColors.Accent,
            )
        }
    }
}

@Composable
private fun LockCard() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("settings", Context.MODE_PRIVATE) }
    var enabled by remember { mutableStateOf(prefs.getBoolean("app_lock_enabled", false)) }
    var note by remember { mutableStateOf<String?>(null) }

    val supported = BiometricManager.from(context).canAuthenticate(
        BiometricManager.Authenticators.BIOMETRIC_WEAK or
            BiometricManager.Authenticators.DEVICE_CREDENTIAL,
    ) == BiometricManager.BIOMETRIC_SUCCESS

    BackupCard(title = "Kunci aplikasi") {
        Text(
            text = "Buka app dengan sidik jari atau kunci layar perangkat.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = if (enabled) "Aktif" else "Nonaktif",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Switch(
                checked = enabled,
                onCheckedChange = { on ->
                    if (on) {
                        if (supported) {
                            prefs.edit().putBoolean("app_lock_enabled", true).apply()
                            enabled = true
                            note = "Kunci aktif. Berlaku saat app dibuka berikutnya."
                        } else {
                            note = "Perangkat tidak memiliki biometrik/kunci layar."
                        }
                    } else {
                        prefs.edit().putBoolean("app_lock_enabled", false).apply()
                        enabled = false
                        note = "Kunci dinonaktifkan."
                    }
                },
            )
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

@Composable
private fun InfoCard() {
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
}
