package id.pribadi.keuanganv2

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.ui.Modifier
import id.pribadi.keuanganv2.ui.navigation.FinanceApp
import id.pribadi.keuanganv2.ui.theme.KeuanganV2Theme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            KeuanganV2Theme {
                // imePadding: dengan edge-to-edge, keyboard tidak lagi
                // mengecilkan jendela; inset IME harus dipadding manual
                // supaya kolom input tidak tertutup.
                Box(modifier = Modifier.fillMaxSize().imePadding()) {
                    FinanceApp()
                }
            }
        }
    }
}
