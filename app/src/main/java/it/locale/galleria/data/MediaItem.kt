package it.locale.galleria.data

import android.net.Uri
import androidx.compose.runtime.Immutable

@Immutable
data class MediaItem(
    val id: Long,
    val uri: Uri,
    val isVideo: Boolean,
    val mimeType: String,
    val name: String,
    /** Data effettiva in millisecondi (data di scatto, altrimenti modifica). */
    val dateTaken: Long,
    /** Data di modifica in secondi: usata per invalidare le miniature. */
    val dateModified: Long,
    val width: Int,
    val height: Int,
    val orientation: Int,
    val size: Long,
    val duration: Long,
    val bucketId: Long,
    val bucketName: String,
    val relativePath: String,
    val isFavorite: Boolean,
    /** Per gli elementi nel cestino: quando verranno eliminati (secondi). */
    val dateExpires: Long = 0L,
) {
    /** Sta nel cestino privato di Samsung Gallery: è un file semplice, sconosciuto a MediaStore. */
    val inSamsungTrash: Boolean get() = uri.scheme == "file"

    private val rotated: Boolean get() = orientation == 90 || orientation == 270
    val displayWidth: Int get() = if (rotated) height else width
    val displayHeight: Int get() = if (rotated) width else height

    /** Rapporto larghezza/altezza così come viene mostrato; 0 se sconosciuto. */
    val aspectRatio: Float
        get() = if (displayWidth > 0 && displayHeight > 0) displayWidth.toFloat() / displayHeight else 0f
}

@Immutable
data class Album(
    val id: Long,
    val name: String,
    /** Null solo per un album appena creato e ancora vuoto. */
    val cover: MediaItem?,
    val count: Int,
    val relativePath: String,
)

@Immutable
data class Library(
    val loaded: Boolean = false,
    val all: List<MediaItem> = emptyList(),
    val albums: List<Album> = emptyList(),
    val favorites: List<MediaItem> = emptyList(),
    val videos: List<MediaItem> = emptyList(),
)
