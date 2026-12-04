package id.pribadi.keuanganv2.ui.transaction

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import id.pribadi.keuanganv2.domain.calculateAmount

private val keys = listOf(
    listOf("7", "8", "9", "÷"),
    listOf("4", "5", "6", "×"),
    listOf("1", "2", "3", "−"),
    listOf("←", "0", "=", "+"),
)

@Composable
internal fun AmountKeypad(amount: String, enabled: Boolean, onAmountChange: (String) -> Unit) {
    var expression by rememberSaveable { mutableStateOf(amount.replace(".", "")) }
    var error by rememberSaveable { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            expression.ifEmpty { "0" },
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.fillMaxWidth(),
        )
        if (error) {
            Text("Periksa perhitungan atau nominal.", color = MaterialTheme.colorScheme.error)
        }
        keys.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                row.forEach { key ->
                    val label = when (key) {
                        "←" -> "Hapus digit terakhir"
                        "=" -> "Hitung nominal"
                        "+" -> "Tambah"
                        "−" -> "Kurang"
                        "×" -> "Kali"
                        "÷" -> "Bagi"
                        else -> key
                    }
                    FilledTonalButton(
                        onClick = {
                            error = false
                            when {
                                key == "=" -> {
                                    val amountResult = calculateAmount(expression)
                                    error = amountResult == null
                                    if (amountResult != null) {
                                        expression = amountResult.toString()
                                        onAmountChange(expression)
                                    } else {
                                        onAmountChange("")
                                    }
                                }
                                key == "←" -> expression = expression.dropLast(1)
                                expression.length < 100 -> expression += key
                            }
                            if (key != "=") {
                                onAmountChange(expression.takeIf { it.all(Char::isDigit) }.orEmpty())
                            }
                        },
                        enabled = enabled,
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            .semantics { contentDescription = label },
                    ) {
                        Text(key, style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }
    }
}
