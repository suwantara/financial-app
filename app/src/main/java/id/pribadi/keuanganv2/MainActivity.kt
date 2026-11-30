package id.pribadi.keuanganv2

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import id.pribadi.keuanganv2.ui.navigation.FinanceApp
import id.pribadi.keuanganv2.ui.theme.KeuanganV2Theme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            KeuanganV2Theme {
                FinanceApp()
            }
        }
    }
}
