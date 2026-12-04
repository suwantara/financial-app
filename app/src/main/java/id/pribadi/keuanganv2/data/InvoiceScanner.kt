package id.pribadi.keuanganv2.data

import android.content.Context
import android.graphics.Color
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.TextRecognizer
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import id.pribadi.keuanganv2.domain.parseInvoice
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.roundToInt

internal class InvoiceScanner(private val context: Context) {

    suspend fun scan(uri: Uri, pdf: Boolean) = withContext(Dispatchers.IO) {
        require(uri.scheme == "content") { "Sumber pindai tidak didukung." }
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        try {
            val text = if (pdf) scanPdf(uri, recognizer) else
                recognize(recognizer, InputImage.fromFilePath(context, uri))
            parseInvoice(text)
        } finally {
            recognizer.close()
        }
    }

    private suspend fun scanPdf(uri: Uri, recognizer: TextRecognizer): String {
        val descriptor = context.contentResolver.openFileDescriptor(uri, "r")
            ?: error("PDF tidak dapat dibuka.")
        return descriptor.use {
            PdfRenderer(it).use { renderer ->
                buildString {
                    for (index in 0 until minOf(renderer.pageCount, PDF_PAGE_LIMIT)) {
                        renderer.openPage(index).use { page ->
                            val scale = 1800.0 / maxOf(page.width, page.height)
                            val bitmap = Bitmap.createBitmap(
                                (page.width * scale).roundToInt().coerceAtLeast(1),
                                (page.height * scale).roundToInt().coerceAtLeast(1),
                                Bitmap.Config.ARGB_8888,
                            )
                            bitmap.eraseColor(Color.WHITE)
                            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            appendLine(recognize(recognizer, InputImage.fromBitmap(bitmap, 0)))
                        }
                    }
                }
            }
        }
    }

    private suspend fun recognize(recognizer: TextRecognizer, image: InputImage): String =
        suspendCancellableCoroutine { continuation ->
            recognizer.process(image)
                .addOnSuccessListener { continuation.resume(it.text) }
                .addOnFailureListener { continuation.resumeWithException(it) }
                .addOnCanceledListener { continuation.cancel() }
        }

    companion object {
        const val PDF_PAGE_LIMIT = 3
    }
}
