package id.pribadi.keuanganv2.ui.transaction

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.IconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import id.pribadi.keuanganv2.data.local.entity.AttachmentEntity

/**
 * Baris foto bukti: foto tersimpan + foto baru yang belum disimpan.
 * Tombol x menghapus dari form (tersimpan dihapus saat Simpan).
 */
@Composable
fun AttachmentStrip(
    existing: List<AttachmentEntity>,
    removedIds: Set<String>,
    stagedUris: List<String>,
    stagedPdfs: Set<String>,
    pathFor: (AttachmentEntity) -> String,
    onRemoveExisting: (String) -> Unit,
    onRemoveStaged: (String) -> Unit,
) {
    val visibleExisting = existing.filter { it.id !in removedIds }
    if (visibleExisting.isEmpty() && stagedUris.isEmpty()) return

    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        visibleExisting.forEach { attachment ->
            item(key = "saved_${attachment.id}") {
                AttachmentThumb(
                    model = pathFor(attachment),
                    pdf = attachment.mimeType == "application/pdf",
                    label = if (attachment.mimeType == "application/pdf") "PDF tersimpan" else "Foto tersimpan",
                    onRemove = { onRemoveExisting(attachment.id) },
                )
            }
        }
        stagedUris.forEach { uri ->
            item(key = "staged_$uri") {
                AttachmentThumb(
                    model = uri,
                    pdf = uri in stagedPdfs,
                    label = if (uri in stagedPdfs) "PDF baru" else "Foto baru",
                    onRemove = { onRemoveStaged(uri) },
                )
            }
        }
    }
}

@Composable
private fun AttachmentThumb(
    model: String,
    label: String,
    pdf: Boolean,
    onRemove: () -> Unit,
) {
    var preview by remember(model) { mutableStateOf(false) }
    if (preview) PdfPreview(model, onClose = { preview = false })

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(88.dp)
                .clip(RoundedCornerShape(12.dp)),
        ) {
            if (pdf) {
                IconButton(
                    onClick = { preview = true },
                    modifier = Modifier.align(Alignment.Center).size(48.dp),
                ) {
                    Icon(
                        Icons.Filled.PictureAsPdf, contentDescription = "Lihat $label",
                        modifier = Modifier.size(32.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            } else AsyncImage(
                model = model,
                contentDescription = label,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            IconButton(
                onClick = onRemove,
                modifier = Modifier.align(Alignment.TopEnd).size(48.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Hapus $label",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
