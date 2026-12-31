package it.locale.galleria.ui.grid

import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import it.locale.galleria.data.MediaItem
import it.locale.galleria.data.TinyThumbs
import it.locale.galleria.data.thumb

/** Miniatura dalla cache di sistema, con dimensione "a gradini" per massimizzare i colpi in cache. */
@Composable
fun MediaThumbnail(
    item: MediaItem,
    sizePx: Int,
    modifier: Modifier = Modifier,
    placeholder: Color = Color.Transparent,
    contentScale: ContentScale = ContentScale.Crop,
    crossfade: Boolean = true,
) {
    val context = LocalContext.current
    val request = remember(item.id, item.dateModified, sizePx, crossfade) {
        val thumb = item.thumb()
        val tiny = TinyThumbs.get(thumb)
        ImageRequest.Builder(context)
            .data(thumb)
            .placeholder(tiny)
            .size(sizePx)
            // Se c'è già la versione minuscola si passa subito a quella nitida: la dissolvenza la schiarirebbe.
            .crossfade(if (crossfade && tiny == null) 140 else 0)
            .build()
    }
    AsyncImage(
        model = request,
        contentDescription = null,
        contentScale = contentScale,
        modifier = if (placeholder != Color.Transparent) modifier.background(placeholder) else modifier,
    )
}

fun thumbBucket(cellPx: Float): Int = when {
    cellPx <= 300f -> 256
    cellPx <= 560f -> 512
    else -> 768
}
