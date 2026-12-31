package it.locale.galleria.ui.viewer

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import it.locale.galleria.data.MediaDetails
import it.locale.galleria.data.MediaItem
import it.locale.galleria.data.readDetails
import it.locale.galleria.ui.LocalMediaActions
import it.locale.galleria.ui.common.Format
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

@Composable
fun InfoSheet(item: MediaItem, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val actions = LocalMediaActions.current
    val details by produceState<MediaDetails?>(null, item.id) {
        value = withContext(Dispatchers.IO) { runCatching { readDetails(context, item) }.getOrNull() }
            ?: MediaDetails(item.displayWidth, item.displayHeight, null, null, null, null, null, null, null, null)
    }
    // Il pannello si apre solo a metadati letti (pochi millisecondi): se le righe arrivassero
    // durante l'apertura, l'altezza cambierebbe a metà animazione e si vedrebbe uno scatto.
    val d = details ?: return
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            // Mai a metà: con molte voci la posizione resterebbe nascosta in fondo.
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        ),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Column {
                Text(Format.fullDate(item.dateTaken), style = MaterialTheme.typography.headlineSmallEmphasized)
                Text(
                    Format.time(item.dateTaken),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            val w = d.width.takeIf { it > 0 } ?: item.displayWidth
            val h = d.height.takeIf { it > 0 } ?: item.displayHeight
            val resolution = if (w > 0 && h > 0) {
                val mp = w.toLong() * h / 1_000_000.0
                "$w × $h" + if (!item.isVideo && mp >= 0.1) String.format(Locale.getDefault(), " · %.1f MP", mp) else ""
            } else {
                null
            }
            DetailRow(
                icon = if (item.isVideo) Icons.Rounded.Videocam else Icons.Rounded.Image,
                shape = MaterialShapes.Cookie9Sided.toShape(),
                title = item.name,
                lines = listOfNotNull(
                    resolution,
                    listOfNotNull(
                        Format.size(item.size).takeIf { item.size > 0 },
                        Format.duration(item.duration).takeIf { item.isVideo && item.duration > 0 },
                    ).joinToString(" · ").ifEmpty { null },
                ),
            )

            if (d.camera != null || d.aperture != null) {
                DetailRow(
                    icon = Icons.Rounded.CameraAlt,
                    shape = MaterialShapes.Clover4Leaf.toShape(),
                    title = d.camera ?: "Fotocamera",
                    lines = listOfNotNull(
                        d.lens,
                        listOfNotNull(d.aperture, d.exposure, d.focal, d.iso).joinToString(" · ").ifEmpty { null },
                    ),
                )
            }

            if (item.relativePath.isNotEmpty()) {
                DetailRow(
                    icon = Icons.Rounded.Folder,
                    shape = MaterialShapes.Sunny.toShape(),
                    title = item.bucketName,
                    lines = listOf(item.relativePath.trimEnd('/')),
                )
            }

            if (d.latitude != null && d.longitude != null) {
                DetailRow(
                    icon = Icons.Rounded.Place,
                    shape = MaterialShapes.Pentagon.toShape(),
                    title = "Posizione",
                    lines = listOf(String.format(Locale.US, "%.5f, %.5f", d.latitude, d.longitude)),
                ) {
                    Button(
                        onClick = { actions.openMap(d.latitude, d.longitude) },
                        shapes = ButtonDefaults.shapes(),
                    ) {
                        Icon(Icons.Rounded.Map, null, Modifier.size(ButtonDefaults.IconSize))
                        Spacer(Modifier.size(ButtonDefaults.IconSpacing))
                        Text("Mappa")
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun DetailRow(
    icon: ImageVector,
    shape: Shape,
    title: String,
    lines: List<String>,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(44.dp)
                .background(MaterialTheme.colorScheme.secondaryContainer, shape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(22.dp))
        }
        Column(
            Modifier
                .weight(1f)
                .padding(start = 16.dp),
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            lines.forEach {
                Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        trailing?.invoke()
    }
}
