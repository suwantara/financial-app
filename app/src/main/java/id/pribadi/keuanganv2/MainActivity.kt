package id.pribadi.keuanganv2

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.compose.foundation.layout.Spacer
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.glance.appwidget.updateAll
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.IntentCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.lifecycleScope
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.core.view.WindowCompat
import kotlinx.coroutines.launch
import id.pribadi.keuanganv2.ui.navigation.FinanceApp
import id.pribadi.keuanganv2.ui.theme.FinanceColors
import id.pribadi.keuanganv2.ui.theme.KeuanganV2Theme

/**
 * FragmentActivity agar BiometricPrompt bisa dipakai untuk kunci app.
 * Saat kunci aktif, app terkunci kembali setiap kali ditutup (ON_STOP).
 */
class MainActivity : FragmentActivity() {

    private var isLocked by mutableStateOf(true)
    private var lockEnabled by mutableStateOf(false)
    private var darkThemeOverride by mutableStateOf<Boolean?>(null)

    private val prefs by lazy { getSharedPreferences("settings", Context.MODE_PRIVATE) }

    /** Deep link tertunda dari widget/intent, dikonsumsi oleh FinanceApp. */
    private var sharedInvoice by mutableStateOf<Pair<Uri, Boolean>?>(null)

    private val pendingDeepLink = androidx.compose.runtime.mutableStateOf<String?>(null)

    /** Rilis GitHub yang lebih baru; tampil sebagai dialog update. */
    private val updateAvailable = androidx.compose.runtime.mutableStateOf<id.pribadi.keuanganv2.update.AppUpdate?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Bar bawah aplikasi menggambar sampai tepi; cegah scrim sistem.
        if (android.os.Build.VERSION.SDK_INT >= 29) {
            window.isNavigationBarContrastEnforced = false
        }
        receiveIntent(intent)
        lockEnabled = prefs.getBoolean("app_lock_enabled", false)
        darkThemeOverride = if (prefs.contains("dark_theme")) prefs.getBoolean("dark_theme", false) else null
        lifecycleScope.launch { id.pribadi.keuanganv2.widget.BalanceWidget().updateAll(this@MainActivity) }
        lifecycleScope.launch {
            id.pribadi.keuanganv2.update.AppUpdateChecker.checkScheduled(this@MainActivity)?.let {
                updateAvailable.value = it
            }
        }
        lifecycle.addObserver(LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                lockEnabled = prefs.getBoolean("app_lock_enabled", false)
                if (lockEnabled) isLocked = true
            }
        })
        setContent {
            val darkTheme = darkThemeOverride ?: isSystemInDarkTheme()
            SideEffect {
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
            KeuanganV2Theme(darkTheme = darkTheme) {
                Box(modifier = Modifier.fillMaxSize()) {
                    if (lockEnabled && isLocked) {
                        LockGate(onUnlocked = { isLocked = false })
                    } else {
                        FinanceApp(
                            isDarkTheme = darkTheme,
                            onThemeChange = { enabled ->
                                prefs.edit().putBoolean("dark_theme", enabled).apply()
                                darkThemeOverride = enabled
                            },
                            deepLink = pendingDeepLink.value,
                            onDeepLinkConsumed = { pendingDeepLink.value = null },
                            sharedInvoice = sharedInvoice,
                            onSharedInvoiceConsumed = {
                                sharedInvoice = null
                                if (intent.action == Intent.ACTION_SEND) setIntent(Intent())
                            },
                        )
                    }
                    updateAvailable.value?.let { update ->
                        androidx.compose.material3.AlertDialog(
                            onDismissRequest = { updateAvailable.value = null },
                            title = { Text("Update tersedia") },
                            text = {
                                Column {
                                    Text(
                                        text = "Kendali ${update.latestVersion} tersedia " +
                                            "(terpasang v${BuildConfig.VERSION_NAME}).",
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "Unduhan berasal dari GitHub. Data keuangan tidak dikirim ke mana pun.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            },
                            confirmButton = {
                                androidx.compose.material3.TextButton(onClick = {
                                    updateAvailable.value = null
                                    val url = update.downloadUrl
                                    if (url != null) {
                                        id.pribadi.keuanganv2.update.downloadAndPromptInstall(
                                            this@MainActivity,
                                            url,
                                        )
                                    } else {
                                        startActivity(
                                            Intent(Intent.ACTION_VIEW, Uri.parse(update.releaseUrl))
                                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                        )
                                    }
                                }) {
                                    Text(
                                        "Unduh & pasang",
                                        fontWeight = FontWeight.Bold,
                                        color = FinanceColors.Accent,
                                    )
                                }
                            },
                            dismissButton = {
                                androidx.compose.material3.TextButton(onClick = { updateAvailable.value = null }) {
                                    Text("Nanti")
                                }
                            },
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        receiveIntent(intent)
    }

    private fun receiveIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_SEND) {
            val type = intent.type ?: return
            if (type != "application/pdf" && !type.startsWith("image/")) return
            val uri = IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java) ?: return
            if (uri.scheme == "content" && uri.authority != "${packageName}.files") {
                sharedInvoice = uri to (type == "application/pdf")
            }
        } else {
            pendingDeepLink.value = intent?.dataString
        }
    }
}

@Composable
private fun LockGate(onUnlocked: () -> Unit) {
    val activity = androidx.compose.ui.platform.LocalContext.current as FragmentActivity
    var error by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<String?>(null) }

    fun authenticate() {
        val authenticators = BiometricManager.Authenticators.BIOMETRIC_WEAK or
            BiometricManager.Authenticators.DEVICE_CREDENTIAL
        if (BiometricManager.from(activity).canAuthenticate(authenticators) !=
            BiometricManager.BIOMETRIC_SUCCESS
        ) {
            error = "Siapkan kunci layar atau biometrik melalui pengaturan Android."
            return
        }
        val prompt = BiometricPrompt(
            activity,
            ContextCompat.getMainExecutor(activity),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    onUnlocked()
                }

                override fun onAuthenticationError(code: Int, message: CharSequence) {
                    if (code != BiometricPrompt.ERROR_USER_CANCELED &&
                        code != BiometricPrompt.ERROR_NEGATIVE_BUTTON
                    ) {
                        error = message.toString()
                    }
                }
            },
        )
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Buka Kendali")
            .setSubtitle("Gunakan sidik jari atau kunci layar perangkat")
            .setAllowedAuthenticators(authenticators)
            .build()
        prompt.authenticate(info)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = Icons.Filled.Lock,
            contentDescription = null,
            tint = FinanceColors.Accent,
            modifier = Modifier.size(48.dp),
        )
        Text(
            text = "Kendali terkunci",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )
        androidx.compose.material3.Button(
            onClick = { authenticate() },
            colors = ButtonDefaults.buttonColors(
                containerColor = FinanceColors.Accent,
                contentColor = FinanceColors.OnAccent,
            ),
            modifier = Modifier.height(48.dp),
        ) {
            Text("Buka kunci", fontWeight = FontWeight.Bold)
        }
        error?.let { message ->
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}
