package id.pribadi.keuanganv2.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.room.withTransaction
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
        File(File(attachmentDir, attachment.transactionId), attachment.fileName)

    /**
     * Menyalin foto dari picker ke ruang privat: resize + kompres JPEG.
     * Mengembalikan true bila berhasil disimpan lengkap dengan barisnya.
     */
    suspend fun addFromUri(transactionId: String, sourceUri: String): Boolean =
        withContext(Dispatchers.IO) {
            try {
                val resolver = context.contentResolver
                val uri = Uri.parse(sourceUri)

                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                resolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, bounds)
                } ?: return@withContext false
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext false

                var sampleSize = 1
                while (maxOf(bounds.outWidth, bounds.outHeight) / sampleSize > MAX_DIMENSION) {
                    sampleSize *= 2
                }
                val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                val bitmap = resolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, options)
                } ?: return@withContext false

                val directory = File(attachmentDir, transactionId).apply { mkdirs() }
                val attachmentId = createId("attachment")
                val target = File(directory, "$attachmentId.jpg")
                target.outputStream().use { output ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, output)
                }
                bitmap.recycle()

                attachmentDao.insert(
                    AttachmentEntity(
                        id = attachmentId,
                        transactionId = transactionId,
                        fileName = "$attachmentId.jpg",
                        relativePath = "$transactionId/$attachmentId.jpg",
                        mimeType = "image/jpeg",
                        sizeBytes = target.length(),
                        createdAt = nowIso(),
                    ),
                )
                true
            } catch (_: Exception) {
                false
            }
        }

    /** Hapus satu lampiran (baris + file); dipakai saat edit. */
    suspend fun deleteAttachment(id: String) {
        val attachment = attachmentDao.getById(id) ?: return
        attachmentDao.deleteById(id)
        fileFor(attachment).delete()
    }

    /**
     * Bersih-bersih saat transaksi dihapus: file dihapus dulu, barisnya
     * mengikuti (cascade juga menangani baris).
     */
    suspend fun deleteForTransaction(transactionId: String) {
        attachmentDao.getByTransaction(transactionId).forEach { attachment ->
            fileFor(attachment).delete()
        }
        attachmentDao.deleteForTransaction(transactionId)
        File(attachmentDir, transactionId).delete()
    }

    suspend fun deleteAllForTransactions(transactionIds: List<String>) {
        transactionIds.forEach { deleteForTransaction(it) }
    }

    /** Hapus transaksi + foto-fotonya dalam satu transaksi database + file. */
    suspend fun deleteTransactionWithPhotos(
        transactionId: String,
        deleteTransaction: suspend () -> Unit,
    ) {
        database.withTransaction {
            deleteForTransaction(transactionId)
            deleteTransaction()
        }
    }

    companion object {
        private const val ATTACHMENT_DIRECTORY = "attachments"
        const val MAX_DIMENSION = 1600
        const val JPEG_QUALITY = 78
    }
}
