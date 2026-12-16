package it.rullino.galleria.data.media

import android.net.Uri
import androidx.compose.runtime.Immutable
import java.time.LocalDate

enum class MediaType { Image, Video }

/** Una foto o un video di MediaStore. La chiave è l'id MediaStore. */
@Immutable
data class MediaItem(
    val id: Long,
    val uri: Uri,
    val type: MediaType,
    val mimeType: String?,
    /** Data di scatto in millisecondi (ripiego: data di aggiunta). */
    val dateTakenMs: Long,
    val durationMs: Long,
    val width: Int,
    val height: Int,
    val sizeBytes: Long,
    val bucketId: Long,
    val bucketName: String?,
    val isFavorite: Boolean,
    val orientation: Int,
) {
    val isVideo: Boolean get() = type == MediaType.Video
}

/** Coordinate lette dai metadati EXIF (solo sul telefono). */
data class GeoPoint(val latitude: Double, val longitude: Double)

/** Elemento della griglia: intestazione del giorno o media. */
sealed interface MediaListItem {
    val key: String

    data class DayHeader(val day: LocalDate) : MediaListItem {
        override val key: String get() = "day-${day.toEpochDay()}"
    }

    data class Media(val item: MediaItem) : MediaListItem {
        override val key: String get() = "m-${item.id}"
    }
}
