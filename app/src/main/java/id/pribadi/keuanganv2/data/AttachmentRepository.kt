package id.pribadi.keuanganv2.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import id.pribadi.keuanganv2.data.local.FinanceDatabase
import id.pribadi.keuanganv2.data.local.entity.AttachmentEntity
import id.pribadi.keuanganv2.util.createId
import id.pribadi.keuanganv2.util.nowIso
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Penyimpanan foto struk di ruang privat app (filesDir/attachments),
 * di-resize maksimal 1600 px dan disimpan JPEG kualitas 78, paritas
 * dengan AttachmentService di React Native.
 */
class AttachmentRepository(
    private val context: Context,
    private val database: FinanceDatabase,
) {

    private val attachmentDao = database.attachmentDao()
    private val attachmentDir: File get() = File(context.filesDir, ATTACHMENT_DIRECTORY)

    fun observeForTransaction(transactionId: String): Flow<List<AttachmentEntity>> =
        attachmentDao.observeForTransaction(transactionId)

    suspend fun listForTransaction(transactionId: String): List<AttachmentEntity> =
        attachmentDao.getByTransaction(transactionId)

    fun fileFor(attachment: AttachmentEntity): File =
        File(attachmentDir, attachment.relativePath)

    /** Salin lampiran sebelum perubahan database. Pemanggil memasukkan baris dalam transaksi Room. */
    suspend fun prepareFromUri(transactionId: String, sourceUri: String, isPdf: Boolean): AttachmentEntity =
        withContext(Dispatchers.IO) {
            val resolver = context.contentResolver
            val uri = Uri.parse(sourceUri)
            require(uri.scheme == "content") { "Sumber lampiran tidak didukung." }
            val attachmentId = createId("attachment")
            val fileName = attachmentId + if (isPdf) ".pdf" else ".jpg"
            val relativePath = "$transactionId/$fileName"
            val target = File(attachmentDir, relativePath)
            target.parentFile?.mkdirs()
            try {
                if (isPdf) {
                    resolver.openInputStream(uri)?.use { input ->
                        target.outputStream().use { output ->
                            val buffer = ByteArray(8192)
                            var bytes = 0L
                            while (true) {
                                val count = input.read(buffer)
                                if (count < 0) break
                                bytes += count
                                require(bytes <= MAX_PDF_SIZE) { "Ukuran PDF melebihi 25 MB." }
                                output.write(buffer, 0, count)
                            }
                        }
                    } ?: error("PDF tidak dapat dibaca.")
                    require(target.length() > 0) { "PDF kosong." }
                } else {
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    resolver.openInputStream(uri)?.use {
                        BitmapFactory.decodeStream(it, null, bounds)
                    }
                    require(bounds.outWidth > 0 && bounds.outHeight > 0) { "Gambar tidak dapat dibaca." }
                    var sampleSize = 1
                    while (maxOf(bounds.outWidth, bounds.outHeight) / sampleSize > MAX_DIMENSION) sampleSize *= 2
                    val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                    val bitmap = resolver.openInputStream(uri)?.use {
                        BitmapFactory.decodeStream(it, null, options)
                    } ?: error("Gambar tidak dapat dibaca.")
                    try {
                        target.outputStream().use {
                            check(bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, it))
                        }
                    } finally {
                        bitmap.recycle()
                    }
                }
                AttachmentEntity(
                    id = attachmentId,
                    transactionId = transactionId,
                    fileName = fileName,
                    relativePath = relativePath,
                    mimeType = if (isPdf) "application/pdf" else "image/jpeg",
                    sizeBytes = target.length(),
                    createdAt = nowIso(),
                )
            } catch (error: Exception) {
                target.delete()
                throw error
            }
        }

    suspend fun savePrepared(attachment: AttachmentEntity) = attachmentDao.insert(attachment)

    suspend fun discardFiles(attachments: List<AttachmentEntity>) = withContext(Dispatchers.IO) {
        attachments.forEach { fileFor(it).delete() }
    }

    companion object {
        private const val ATTACHMENT_DIRECTORY = "attachments"
        private const val MAX_PDF_SIZE = 25L * 1024 * 1024
        const val MAX_DIMENSION = 1600
        const val JPEG_QUALITY = 78
    }
}
