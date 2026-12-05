package id.pribadi.keuanganv2.ui.settings

import android.content.Context
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.core.content.ContextCompat
import id.pribadi.keuanganv2.ui.components.SettingsSubHeader
import id.pribadi.keuanganv2.ui.theme.FinanceColors

@Composable
fun AppLockSettingsScreen(onBack: () -> Unit) {
    val activity = LocalContext.current as? FragmentActivity
    val prefs = activity?.getSharedPreferences("settings", Context.MODE_PRIVATE)
    var enabled by remember { mutableStateOf(prefs?.getBoolean("app_lock_enabled", false) ?: false) }
    var note by remember { mutableStateOf<String?>(null) }

    val supported = if (activity != null) {
        BiometricManager.from(activity).canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_WEAK or
                BiometricManager.Authenticators.DEVICE_CREDENTIAL,
        ) == BiometricManager.BIOMETRIC_SUCCESS
    } else {
        false
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        SettingsSubHeader(title = "Kunci aplikasi", onBack = onBack)

        Text(
            text = "Saat aktif, aplikasi terkunci setiap kali ditutup dan dibuka dengan sidik jari atau kunci layar perangkat.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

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
                enabled = supported,
                onCheckedChange = { on ->
                    prefs?.edit()?.putBoolean("app_lock_enabled", on)?.apply()
                    enabled = on
                    note = if (on) "Kunci aktif. Berlaku saat aplikasi dibuka berikutnya." else "Kunci dinonaktifkan."
                },
            )
        }

        if (!supported) {
            Text(
                text = "Kunci layar perangkat belum diatur. Siapkan PIN, pola, atau sidik jari di Pengaturan Android untuk memakai fitur ini.",
                style = MaterialTheme.typography.bodySmall,
                color = FinanceColors.Warning,
            )
        } else if (enabled) {
            Text(
                text = "Butuh kunci layar perangkat (PIN/pola/sidik jari) agar berfungsi.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        note?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
