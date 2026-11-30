package id.pribadi.keuanganv2.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue

/**
 * State TextFieldValue untuk input ber-mask. Kursor dipetakan berdasarkan
 * jumlah digit sebelum kursor, sehingga mengetik di tengah teks atau
 * menghapus pemisah tidak membuat kursor melompat ke ujung.
 *
 * Pemakaian: pasangkan nilai string dari ViewModel dengan mask yang sama
 * yang dipakai ViewModel saat memformat.
 */
@Composable
fun rememberMaskedField(
    value: String,
    onValueChange: (String) -> Unit,
    mask: (String) -> String,
): Pair<TextFieldValue, (TextFieldValue) -> Unit> {
    var field by remember { mutableStateOf(TextFieldValue(mask(value), TextRange(mask(value).length))) }
    var lastEmitted by remember { mutableStateOf(mask(value)) }

    // Perubahan dari luar (prefill/edit): tulis ulang dengan kursor di akhir.
    LaunchedEffect(value) {
        if (value != lastEmitted) {
            val masked = mask(value)
            field = TextFieldValue(masked, TextRange(masked.length))
            lastEmitted = masked
        }
    }

    val onChange: (TextFieldValue) -> Unit = { input ->
        val cursorEnd = input.selection.end.coerceIn(0, input.text.length)
        val digitsBeforeCursor = input.text.take(cursorEnd).count { it.isDigit() }
        val masked = mask(input.text)
        var index = 0
        var seen = 0
        while (index < masked.length && seen < digitsBeforeCursor) {
            if (masked[index].isDigit()) seen += 1
            index += 1
        }
        field = TextFieldValue(masked, TextRange(index))
        if (masked != lastEmitted) {
            lastEmitted = masked
            onValueChange(masked)
        }
    }

    return field to onChange
}
