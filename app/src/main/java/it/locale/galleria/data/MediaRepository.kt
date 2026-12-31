package it.locale.galleria.data

import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.content.ContentValues
import android.database.ContentObserver
import android.media.MediaScannerConnection
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.provider.MediaStore.Files.FileColumns
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.merge
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

class MediaRepository(private val context: Context, private val samsungTrash: SamsungTrash) {

    private val resolver: ContentResolver = context.contentResolver

    private val imagesUri = MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
    private val videosUri = MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)

    fun queryLibrary(): List<MediaItem> = query(trashed = false)

    /** Cestino di Android, condiviso da Google Foto e dalle altre app che passano da MediaStore. */
    fun querySystemTrash(): List<MediaItem> = query(trashed = true)

    /** Tutto il cestino: quello di Android più quello privato di Samsung Gallery. */
    fun queryTrash(): List<MediaItem> = (querySystemTrash() + samsungTrash.query()).sortedWith(newestFirst)

    /** Percorso su disco degli elementi ancora presenti in MediaStore; [trashed] dice se contare anche il cestino. */
    fun pathsOf(items: List<MediaItem>, trashed: Boolean = true): Map<Long, String> {
        val out = HashMap<Long, String>()
        for (chunk in items.chunked(500)) {
            val args = Bundle().apply {
                putString(
                    ContentResolver.QUERY_ARG_SQL_SELECTION,
                    "${FileColumns._ID} IN (${chunk.joinToString(",") { it.id.toString() }})",
                )
                putInt(MediaStore.QUERY_ARG_MATCH_TRASHED, if (trashed) MediaStore.MATCH_INCLUDE else MediaStore.MATCH_EXCLUDE)
            }
            resolver.query(
                MediaStore.Files.getContentUri(MediaStore.VOLUME_EXTERNAL),
                arrayOf(FileColumns._ID, FileColumns.DATA),
                args,
                null,
            )?.use { c -> while (c.moveToNext()) out[c.getLong(0)] = c.getString(1).orEmpty() }
        }
        return out
    }

    /**
     * Dopo una richiesta di eliminazione controlla che i file siano spariti davvero: il sistema risponde
     * "fatto" anche se qualcuno è rimasto. Ritenta su quelli rimasti e restituisce quanti sono stati eliminati.
     * [paths] sono i percorsi letti prima della richiesta.
     */
    fun finishDelete(items: List<MediaItem>, paths: Map<Long, String>): Int {
        fun left(): List<MediaItem> {
            val rows = pathsOf(items)
            return items.filter { it.id in rows || paths[it.id]?.let { path -> File(path).exists() } == true }
        }
        val survivors = left()
        if (survivors.isEmpty()) return items.size
        val include = Bundle().apply { putInt(MediaStore.QUERY_ARG_MATCH_TRASHED, MediaStore.MATCH_INCLUDE) }
        for (item in survivors) {
            runCatching { resolver.delete(item.uri, include) }
            runCatching { paths[item.id]?.let { File(it).delete() } }
        }
        return items.size - left().size
    }

    /**
     * Dopo una richiesta di spostamento nel cestino controlla che gli elementi ci siano davvero: anche qui il
     * sistema risponde "fatto" comunque. Ritenta sui rimasti e restituisce quelli che non si riesce a spostare.
     */
    fun finishTrash(items: List<MediaItem>): List<MediaItem> {
        var left = pathsOf(items, trashed = false)
        if (left.isEmpty()) return emptyList()
        val trash = ContentValues().apply { put(MediaStore.MediaColumns.IS_TRASHED, 1) }
        for (item in items) if (item.id in left) runCatching { resolver.update(item.uri, trash, null) }
        left = pathsOf(items, trashed = false)
        // Se il file non esiste più, rileggerlo fa togliere al sistema la voce rimasta nella libreria.
        val paths = left.values.filter { it.isNotEmpty() }
        if (paths.isNotEmpty()) {
            val scanned = CountDownLatch(paths.size)
            MediaScannerConnection.scanFile(context, paths.toTypedArray(), null) { _, _ -> scanned.countDown() }
            scanned.await(3, TimeUnit.SECONDS)
            left = pathsOf(items, trashed = false)
        }
        return items.filter { it.id in left }
    }

    private fun query(trashed: Boolean): List<MediaItem> {
        val collection = MediaStore.Files.getContentUri(MediaStore.VOLUME_EXTERNAL)
        val projection = arrayOf(
            FileColumns._ID,
            FileColumns.MEDIA_TYPE,
            FileColumns.MIME_TYPE,
            FileColumns.DISPLAY_NAME,
            FileColumns.DATE_TAKEN,
            FileColumns.DATE_MODIFIED,
            FileColumns.DATE_ADDED,
            FileColumns.WIDTH,
            FileColumns.HEIGHT,
            FileColumns.ORIENTATION,
            FileColumns.SIZE,
            FileColumns.DURATION,
            FileColumns.BUCKET_ID,
            FileColumns.BUCKET_DISPLAY_NAME,
            FileColumns.RELATIVE_PATH,
            FileColumns.IS_FAVORITE,
            FileColumns.DATE_EXPIRES,
        )
        val args = Bundle().apply {
            putString(
                ContentResolver.QUERY_ARG_SQL_SELECTION,
                "${FileColumns.MEDIA_TYPE} IN (?, ?) AND ${FileColumns.SIZE} > 0",
            )
            putStringArray(
                ContentResolver.QUERY_ARG_SQL_SELECTION_ARGS,
                arrayOf(
                    FileColumns.MEDIA_TYPE_IMAGE.toString(),
                    FileColumns.MEDIA_TYPE_VIDEO.toString(),
                ),
            )
            putInt(
                MediaStore.QUERY_ARG_MATCH_TRASHED,
                if (trashed) MediaStore.MATCH_ONLY else MediaStore.MATCH_EXCLUDE,
            )
            putInt(MediaStore.QUERY_ARG_MATCH_PENDING, MediaStore.MATCH_EXCLUDE)
        }

        val out = ArrayList<MediaItem>()
        resolver.query(collection, projection, args, null)?.use { c ->
            val iId = c.getColumnIndexOrThrow(FileColumns._ID)
            val iType = c.getColumnIndexOrThrow(FileColumns.MEDIA_TYPE)
            val iMime = c.getColumnIndexOrThrow(FileColumns.MIME_TYPE)
            val iName = c.getColumnIndexOrThrow(FileColumns.DISPLAY_NAME)
            val iTaken = c.getColumnIndexOrThrow(FileColumns.DATE_TAKEN)
            val iModified = c.getColumnIndexOrThrow(FileColumns.DATE_MODIFIED)
            val iAdded = c.getColumnIndexOrThrow(FileColumns.DATE_ADDED)
            val iWidth = c.getColumnIndexOrThrow(FileColumns.WIDTH)
            val iHeight = c.getColumnIndexOrThrow(FileColumns.HEIGHT)
            val iOrientation = c.getColumnIndexOrThrow(FileColumns.ORIENTATION)
            val iSize = c.getColumnIndexOrThrow(FileColumns.SIZE)
            val iDuration = c.getColumnIndexOrThrow(FileColumns.DURATION)
            val iBucket = c.getColumnIndexOrThrow(FileColumns.BUCKET_ID)
            val iBucketName = c.getColumnIndexOrThrow(FileColumns.BUCKET_DISPLAY_NAME)
            val iPath = c.getColumnIndexOrThrow(FileColumns.RELATIVE_PATH)
            val iFav = c.getColumnIndexOrThrow(FileColumns.IS_FAVORITE)
            val iExpires = c.getColumnIndexOrThrow(FileColumns.DATE_EXPIRES)

            out.ensureCapacity(c.count)
            while (c.moveToNext()) {
                val id = c.getLong(iId)
                val isVideo = c.getInt(iType) == FileColumns.MEDIA_TYPE_VIDEO
                val taken = c.getLong(iTaken)
                val modified = c.getLong(iModified)
                val added = c.getLong(iAdded)
                val effective = when {
                    taken > 0 -> taken
                    modified > 0 -> modified * 1000
                    else -> added * 1000
                }
                out += MediaItem(
                    id = id,
                    uri = ContentUris.withAppendedId(if (isVideo) videosUri else imagesUri, id),
                    isVideo = isVideo,
                    mimeType = c.getString(iMime) ?: if (isVideo) "video/*" else "image/*",
                    name = c.getString(iName) ?: "",
                    dateTaken = effective,
                    dateModified = modified,
                    width = c.getInt(iWidth),
                    height = c.getInt(iHeight),
                    orientation = c.getInt(iOrientation),
                    size = c.getLong(iSize),
                    duration = c.getLong(iDuration),
                    bucketId = c.getLong(iBucket),
                    bucketName = c.getString(iBucketName) ?: "Senza nome",
                    relativePath = c.getString(iPath) ?: "",
                    isFavorite = c.getInt(iFav) == 1,
                    dateExpires = c.getLong(iExpires),
                )
            }
        }
        out.sortWith(newestFirst)
        return out
    }

    private val newestFirst = compareByDescending<MediaItem> { it.dateTaken }.thenByDescending { it.id }

    /** Raggruppa per cartella: l'ordine segue l'elemento più recente di ogni album. */
    fun buildAlbums(items: List<MediaItem>): List<Album> {
        val groups = LinkedHashMap<Long, MutableList<MediaItem>>()
        for (item in items) groups.getOrPut(item.bucketId) { ArrayList() }.add(item)
        return groups.map { (id, list) ->
            val cover = list.first()
            Album(
                id = id,
                name = cover.bucketName,
                cover = cover,
                count = list.size,
                relativePath = cover.relativePath,
            )
        }
    }

    /** Emette ogni volta che la libreria multimediale cambia (nuove foto, eliminazioni, preferiti). */
    fun changes(): Flow<Unit> = merge(mediaStoreChanges(), samsungTrash.changes)

    private fun mediaStoreChanges(): Flow<Unit> = callbackFlow {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                trySend(Unit)
            }
        }
        resolver.registerContentObserver(MediaStore.AUTHORITY_URI, true, observer)
        awaitClose { resolver.unregisterContentObserver(observer) }
    }
}
