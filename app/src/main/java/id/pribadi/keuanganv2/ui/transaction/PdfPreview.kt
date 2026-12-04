package id.pribadi.keuanganv2.ui.transaction

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@Composable
internal fun PdfPreview(source: String, onClose: () -> Unit) {
    val context = LocalContext.current
    var index by remember(source) { mutableIntStateOf(0) }
    var page by remember(source) { mutableStateOf<PreviewPage?>(null) }
    var error by remember(source) { mutableStateOf(false) }
    LaunchedEffect(source, index) {
        page = null
        error = false
        page = withContext(Dispatchers.IO) {
            runCatching {
                val descriptor = if (source.startsWith("content://")) {
                    context.contentResolver.openFileDescriptor(Uri.parse(source), "r")
                } else {
                    ParcelFileDescriptor.open(File(source), ParcelFileDescriptor.MODE_READ_ONLY)
                } ?: error("Dokumen tidak dapat dibaca.")
                descriptor.use {
                    PdfRenderer(it).use { renderer ->
                        renderer.openPage(index).use { pdfPage ->
                            val maxDimension = maxOf(pdfPage.width, pdfPage.height).coerceAtLeast(1)
                            val width = (pdfPage.width.toLong() * 1400 / maxDimension).toInt().coerceAtLeast(1)
                            val height = (pdfPage.height.toLong() * 1400 / maxDimension).toInt().coerceAtLeast(1)
                            val image = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                            image.eraseColor(android.graphics.Color.WHITE)
                            pdfPage.render(image, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            PreviewPage(image, renderer.pageCount)
                        }
                    }
                }
            }.getOrNull()
        }
        error = page == null
    }

    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Pratinjau invoice") },
        text = {
            val current = page
            when {
                error -> Text("PDF belum dapat dibuka.")
                current == null -> CircularProgressIndicator()
                else -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Image(
                        bitmap = current.bitmap.asImageBitmap(),
                        contentDescription = "Halaman ${index + 1} dari ${current.count}",
                        modifier = Modifier.fillMaxWidth().heightIn(max = 440.dp),
                        contentScale = ContentScale.Fit,
                    )
                    Row {
                        TextButton(onClick = { index -= 1 }, enabled = index > 0) { Text("Sebelumnya") }
                        TextButton(onClick = { index += 1 }, enabled = index + 1 < current.count) { Text("Berikutnya") }
                    }
                    Text("${index + 1} / ${current.count}", modifier = Modifier.padding(horizontal = 8.dp))
                }
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text("Tutup") } },
    )
}

private data class PreviewPage(val bitmap: Bitmap, val count: Int)
