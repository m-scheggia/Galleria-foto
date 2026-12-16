package it.rullino.galleria.data.media

import android.content.Context
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import androidx.exifinterface.media.ExifInterface
import androidx.paging.InvalidatingPagingSourceFactory
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.insertSeparators
import androidx.paging.map
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

/** Foto e video del telefono da MediaStore: pagine raggruppate per giorno, conteggio, cambiamenti. */
@Singleton
class MediaRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    private val resolver = context.contentResolver
    private val sourceFactory = InvalidatingPagingSourceFactory { MediaPagingSource(resolver) }

    init {
        // Ogni modifica a MediaStore (nuova foto, eliminazione, preferito) ricarica le pagine.
        resolver.registerContentObserver(
            MediaStoreQueries.collection,
            true,
            object : ContentObserver(Handler(Looper.getMainLooper())) {
                override fun onChange(selfChange: Boolean) = sourceFactory.invalidate()
            },
        )
    }

    /** Media dal più recente, con un'intestazione per ogni giorno. */
    fun pagedByDay(): Flow<PagingData<MediaListItem>> =
        Pager(
            config = PagingConfig(pageSize = PageSize, initialLoadSize = PageSize * 2, enablePlaceholders = true),
            pagingSourceFactory = sourceFactory,
        ).flow.map { paging ->
            paging
                .map { MediaListItem.Media(it) }
                .insertSeparators { before: MediaListItem.Media?, after: MediaListItem.Media? ->
                    val day = after?.item?.day() ?: return@insertSeparators null
                    if (before == null || before.item.day() != day) MediaListItem.DayHeader(day) else null
                }
        }

    /** Si emette a ogni cambiamento di MediaStore (e subito all'inizio). */
    fun changes(): Flow<Unit> = callbackFlow {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                trySend(Unit)
            }
        }
        resolver.registerContentObserver(MediaStoreQueries.collection, true, observer)
        awaitClose { resolver.unregisterContentObserver(observer) }
    }.onStart { emit(Unit) }.conflate()

    /** Numero di foto e video visibili all'app, aggiornato a ogni cambiamento. */
    fun count(): Flow<Int> = changes().map { safeCount() }.flowOn(Dispatchers.IO)

    /** Ricarica le pagine: da chiamare quando cambia l'accesso (es. nuova selezione parziale). */
    fun invalidate() = sourceFactory.invalidate()

    internal fun safeCount(): Int =
        try { MediaStoreQueries.count(resolver) } catch (_: SecurityException) { 0 }

    internal fun forEachItem(onRow: (Int, MediaItem) -> Unit) =
        try { MediaStoreQueries.forEach(resolver, onRow) } catch (_: SecurityException) { }

    /** Posizione dai metadati EXIF della foto originale, se presente. */
    suspend fun location(item: MediaItem): GeoPoint? = withContext(Dispatchers.IO) {
        if (item.isVideo) return@withContext null
        runCatching {
            resolver.openInputStream(MediaStore.setRequireOriginal(item.uri))?.use { input ->
                ExifInterface(input).latLong?.let { GeoPoint(it[0], it[1]) }
            }
        }.getOrNull()
    }

    private companion object {
        const val PageSize = 120
    }
}

/** Giorno di scatto nel fuso orario del telefono. */
fun MediaItem.day(): LocalDate =
    Instant.ofEpochMilli(dateTakenMs).atZone(ZoneId.systemDefault()).toLocalDate()
