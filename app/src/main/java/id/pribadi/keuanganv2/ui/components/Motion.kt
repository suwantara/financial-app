package id.pribadi.keuanganv2.ui.components

import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.delay

/** Menghormati pengaturan aksesibilitas: skala animator 0 = tanpa animasi. */
@Composable
fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember {
        android.provider.Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        ) == 0f
    }
}

/**
 * Bahasa tekan yang konsisten: elemen meredup saat ditekan (paritas gaya
 * pressed-opacity versi React Native). Terapkan pada kartu/tombol yang
 * memakai clickable dengan interactionSource yang sama.
 */
fun Modifier.pressFade(
    interactionSource: MutableInteractionSource,
    pressedAlpha: Float = 0.6f,
): Modifier = composed {
    val pressed by interactionSource.collectIsPressedAsState()
    val fade by animateFloatAsState(
        targetValue = if (pressed) pressedAlpha else 1f,
        label = "pressFade",
    )
    alpha(fade)
}

/**
 * Masuk sekali saat layar tampil (paritas "hero enters once on load"),
 * berjenjar antar bagian; langsung tampil bila animasi dikurangi.
 */
@Composable
fun Entrance(
    index: Int,
    reducedMotion: Boolean = false,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    var visible by remember { mutableStateOf(reducedMotion) }
    LaunchedEffect(reducedMotion) {
        if (!visible) {
            delay(index * 70L)
            visible = true
        }
    }
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = if (reducedMotion) {
            androidx.compose.animation.EnterTransition.None
        } else {
            fadeIn(tween(280)) + slideInVertically(tween(280, easing = EaseOut)) { it / 6 }
        },
    ) {
        content()
    }
}
