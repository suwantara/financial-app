package id.pribadi.keuanganv2.ui.settings

import android.content.Context
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.core.content.ContextCompat
import id.pribadi.keuanganv2.reminder.ReminderScheduler
import id.pribadi.keuanganv2.ui.components.SettingsSubHeader
import id.pribadi.keuanganv2.ui.theme.FinanceColors

/**
 * Pengingat tagihan: notifikasi harian H-3 untuk langganan aktif yang
 * jatuh tempo. Kontrol biner memakai Switch, konsisten dengan Kunci app.
 */
@Composable
fun ReminderSettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("settings", Context.MODE_PRIVATE) }
    var enabled by remember { mutableStateOf(prefs.getBoolean("reminders_enabled", false)) }
    var note by remember { mutableStateOf<String?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            ReminderScheduler.enable(context)
            prefs.edit().putBoolean("reminders_enabled", true).apply()
            enabled = true
            note = "Pengingat harian aktif. Cek pertama dijalankan sekarang."
        } else {
            note = "Izin notifikasi ditolak. Aktifkan izin untuk menerima pengingat."
        }
    }

    fun enable() {
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS,
            ) != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            permissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        } else {
            ReminderScheduler.enable(context)
            prefs.edit().putBoolean("reminders_enabled", true).apply()
            enabled = true
            note = "Pengingat harian aktif. Cek pertama dijalankan sekarang."
        }
    }

    fun disable() {
        ReminderScheduler.disable(context)
        prefs.edit().putBoolean("reminders_enabled", false).apply()
        enabled = false
        note = "Pengingat dinonaktifkan."
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        SettingsSubHeader(title = "Pengingat tagihan", onBack = onBack)

        Text(
            text = "Notifikasi harian H-3 untuk langganan aktif yang jatuh tempo. Cek berjalan otomatis setiap hari.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        // Kontrol biner: Switch, konsisten dengan Kunci aplikasi.
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = if (enabled) "Aktif" else "Nonaktif",
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Switch(
                checked = enabled,
                onCheckedChange = { on ->
                    if (on) {
                        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(
                                context,
                                android.Manifest.permission.POST_NOTIFICATIONS,
                            ) != android.content.pm.PackageManager.PERMISSION_GRANTED
                        ) {
                            permissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            ReminderScheduler.enable(context)
                            prefs.edit().putBoolean("reminders_enabled", true).apply()
                            enabled = true
                            note = "Pengingat harian aktif. Cek pertama dijalankan sekarang."
                        }
                    } else {
                        ReminderScheduler.disable(context)
                        prefs.edit().putBoolean("reminders_enabled", false).apply()
                        enabled = false
                        note = "Pengingat dinonaktifkan."
                    }
                },
            )
        }

        note?.let { message ->
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = FinanceColors.Accent,
            )
        }
    }
}
