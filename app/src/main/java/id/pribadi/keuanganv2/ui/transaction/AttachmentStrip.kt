package id.pribadi.keuanganv2.ui.transaction

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import id.pribadi.keuanganv2.data.local.entity.AttachmentEntity
import id.pribadi.keuanganv2.ui.theme.FinanceColors

/**
 * Baris foto bukti: foto tersimpan + foto baru yang belum disimpan.
 * Tombol x menghapus dari form (tersimpan dihapus saat Simpan).
 */
@Composable
fun AttachmentStrip(
    existing: List<AttachmentEntity>,
    removedIds: Set<String>,
    stagedUris: List<String>,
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
                    label = "Foto tersimpan",
                    onRemove = { onRemoveExisting(attachment.id) },
                )
            }
        }
        stagedUris.forEach { uri ->
            item(key = "staged_$uri") {
                AttachmentThumb(
                    model = uri,
                    label = "Foto baru",
                    onRemove = { onRemoveStaged(uri) },
                )
            }
        }
    }
}

@Composable
private fun AttachmentThumb(
    model: Any,
    label: String,
    onRemove: () -> Unit,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(88.dp)
                .clip(RoundedCornerShape(14.dp)),
        ) {
            AsyncImage(
                model = model,
                contentDescription = label,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .size(24.dp)
                    .clickable(onClick = onRemove, onClickLabel = "Hapus $label")
                    .background(FinanceColors.Scrim, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
        Text(
            text = "Hapus",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
