package id.pribadi.keuanganv2.ui.home

import android.content.res.Configuration
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import id.pribadi.keuanganv2.R
import id.pribadi.keuanganv2.ui.theme.FinanceColors
import id.pribadi.keuanganv2.ui.theme.KeuanganV2Theme

@Composable
internal fun WelcomeScreen(onStart: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = FinanceColors.BalanceSurface,
        contentColor = FinanceColors.BalanceInk,
    ) {
        Column(
            modifier = Modifier.safeDrawingPadding().verticalScroll(rememberScrollState()).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Text("Keuangan dalam kendali", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
            Text(
                "Catat transaksi, kelola dompet, dan pantau anggaran dalam satu aplikasi.",
                color = FinanceColors.BalanceMuted,
                style = MaterialTheme.typography.bodyLarge,
            )
            Image(
                painter = painterResource(R.drawable.kendali_welcome),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().height(292.dp).clip(MaterialTheme.shapes.extraLarge),
            )
            Button(
                onClick = onStart,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = FinanceColors.BalanceInk,
                    contentColor = FinanceColors.BalanceSurface,
                ),
                shape = MaterialTheme.shapes.medium,
            ) {
                Text("Mulai", Modifier.padding(vertical = 4.dp))
                Icon(Icons.AutoMirrored.Outlined.ArrowForward, null, Modifier.padding(start = 8.dp))
            }
        }
    }
}

@Preview(name = "Terang", widthDp = 360)
@Preview(name = "Gelap", uiMode = Configuration.UI_MODE_NIGHT_YES, widthDp = 360, fontScale = 1.3f)
@Composable
private fun WelcomePreview() {
    KeuanganV2Theme { WelcomeScreen {} }
}
