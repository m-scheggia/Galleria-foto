package it.rullino.galleria.data.media

import android.content.ContentResolver
import android.content.ContentUris
import android.database.Cursor
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.provider.MediaStore.Files.FileColumns

/**
 * Query MediaStore su foto e video insieme (tabella Files filtrata per tipo),
 * dalla più recente. Con accesso parziale MediaStore restituisce solo la selezione.
 */
internal object MediaStoreQueries {

    val collection: Uri = MediaStore.Files.getContentUri(MediaStore.VOLUME_EXTERNAL)

    private val projection = arrayOf(
        FileColumns._ID,
        FileColumns.MEDIA_TYPE,
        FileColumns.MIME_TYPE,
        FileColumns.DATE_TAKEN,
        FileColumns.DATE_ADDED,
        FileColumns.DURATION,
        FileColumns.WIDTH,
        FileColumns.HEIGHT,
        FileColumns.SIZE,
        FileColumns.BUCKET_ID,
        FileColumns.BUCKET_DISPLAY_NAME,
        FileColumns.IS_FAVORITE,
        FileColumns.ORIENTATION,
    )

    private const val SELECTION =
        "${FileColumns.MEDIA_TYPE} IN (${FileColumns.MEDIA_TYPE_IMAGE}, ${FileColumns.MEDIA_TYPE_VIDEO})"

    // Stessa data usata per i giorni (scatto, o aggiunta se manca): l'ordine deve coincidere
    // con il raggruppamento, altrimenti un giorno può comparire due volte.
    private const val SORT =
        "COALESCE(${FileColumns.DATE_TAKEN}, ${FileColumns.DATE_ADDED} * 1000) DESC, ${FileColumns._ID} DESC"

    private fun args(limit: Int? = null, offset: Int? = null) = Bundle().apply {
        putString(ContentResolver.QUERY_ARG_SQL_SELECTION, SELECTION)
        putString(ContentResolver.QUERY_ARG_SQL_SORT_ORDER, SORT)
        if (limit != null) putInt(ContentResolver.QUERY_ARG_LIMIT, limit)
        if (offset != null) putInt(ContentResolver.QUERY_ARG_OFFSET, offset)
    }

    fun count(resolver: ContentResolver): Int =
        resolver.query(collection, arrayOf(FileColumns._ID), args(), null)?.use { it.count } ?: 0

    fun page(resolver: ContentResolver, offset: Int, limit: Int): List<MediaItem> =
        resolver.query(collection, projection, args(limit, offset), null)?.use { it.readAll() }
            ?: emptyList()

    /** Scorre tutti gli elementi senza tenerli in memoria; [onRow] riceve l'indice e l'elemento. */
    fun forEach(resolver: ContentResolver, onRow: (index: Int, item: MediaItem) -> Unit) {
        resolver.query(collection, projection, args(), null)?.use { c ->
            val cols = Columns(c)
            var i = 0
            while (c.moveToNext()) onRow(i++, cols.read(c))
        }
    }

    private fun Cursor.readAll(): List<MediaItem> {
        val cols = Columns(this)
        val out = ArrayList<MediaItem>(count)
        while (moveToNext()) out += cols.read(this)
        return out
    }

    class Columns(c: Cursor) {
        private val id = c.getColumnIndexOrThrow(FileColumns._ID)
        private val mediaType = c.getColumnIndexOrThrow(FileColumns.MEDIA_TYPE)
        private val mime = c.getColumnIndexOrThrow(FileColumns.MIME_TYPE)
        private val dateTaken = c.getColumnIndexOrThrow(FileColumns.DATE_TAKEN)
        private val dateAdded = c.getColumnIndexOrThrow(FileColumns.DATE_ADDED)
        private val duration = c.getColumnIndexOrThrow(FileColumns.DURATION)
        private val width = c.getColumnIndexOrThrow(FileColumns.WIDTH)
        private val height = c.getColumnIndexOrThrow(FileColumns.HEIGHT)
        private val size = c.getColumnIndexOrThrow(FileColumns.SIZE)
        private val bucketId = c.getColumnIndexOrThrow(FileColumns.BUCKET_ID)
        private val bucketName = c.getColumnIndexOrThrow(FileColumns.BUCKET_DISPLAY_NAME)
        private val favorite = c.getColumnIndexOrThrow(FileColumns.IS_FAVORITE)
        private val orientation = c.getColumnIndexOrThrow(FileColumns.ORIENTATION)

        fun read(c: Cursor): MediaItem {
            val mediaId = c.getLong(id)
            val isVideo = c.getInt(mediaType) == FileColumns.MEDIA_TYPE_VIDEO
            val base = if (isVideo) MediaStore.Video.Media.EXTERNAL_CONTENT_URI
            else MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            val taken = if (c.isNull(dateTaken)) 0L else c.getLong(dateTaken)
            return MediaItem(
                id = mediaId,
                uri = ContentUris.withAppendedId(base, mediaId),
                type = if (isVideo) MediaType.Video else MediaType.Image,
                mimeType = c.getString(mime),
                dateTakenMs = if (taken > 0) taken else c.getLong(dateAdded) * 1000,
                durationMs = c.getLong(duration),
                width = c.getInt(width),
                height = c.getInt(height),
                sizeBytes = c.getLong(size),
                bucketId = c.getLong(bucketId),
                bucketName = c.getString(bucketName),
                isFavorite = c.getInt(favorite) == 1,
                orientation = c.getInt(orientation),
            )
        }
    }
}
