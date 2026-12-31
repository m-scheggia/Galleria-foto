package it.locale.galleria.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ColorSpace
import android.graphics.ImageDecoder
import android.media.ThumbnailUtils
import android.net.Uri
import android.os.CancellationSignal
import android.os.OperationCanceledException
import android.system.Os
import android.system.OsConstants
import android.util.LruCache
import android.util.Size
import androidx.exifinterface.media.ExifInterface
import coil3.Image
import coil3.ImageLoader
import coil3.asImage
import coil3.decode.DataSource
import coil3.disk.DiskCache
import coil3.fetch.FetchResult
import coil3.fetch.Fetcher
import coil3.fetch.ImageFetchResult
import coil3.key.Keyer
import coil3.request.Options
import coil3.size.pxOrElse
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.roundToInt

/** Richiesta di miniatura servita dalla cache di sistema di MediaStore. */
data class Thumb(val uri: Uri, val id: Long, val modified: Long, val isVideo: Boolean)

fun MediaItem.thumb() = Thumb(uri, id, dateModified, isVideo)

/**
 * Versioni minuscole (circa 12 KB) delle miniature già viste. Nelle librerie grandi quelle vere non possono
 * restare tutte in memoria: tornando su una foto uscita dalla cache si vede subito questa, mai una cella vuota.
 */
object TinyThumbs {
    private const val SHORT_SIDE = 48f

    private val cache = object : LruCache<String, Bitmap>(24 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap) = value.allocationByteCount
    }

    private fun key(thumb: Thumb) = "${thumb.id}:${thumb.modified}"

    fun get(thumb: Thumb): Image? = cache.get(key(thumb))?.asImage()

    fun put(thumb: Thumb, bitmap: Bitmap) {
        val key = key(thumb)
        if (cache.get(key) != null) return
        runCatching {
            val scale = SHORT_SIDE / minOf(bitmap.width, bitmap.height)
            if (scale >= 1f) return
            val w = (bitmap.width * scale).roundToInt()
            val h = (bitmap.height * scale).roundToInt()
            // Le panoramiche lunghissime occuperebbero troppo.
            if (maxOf(w, h) <= SHORT_SIDE * 6) cache.put(key, Bitmap.createScaledBitmap(bitmap, w, h, true))
        }
    }
}

class ThumbFetcher(
    private val data: Thumb,
    private val options: Options,
    private val diskCache: DiskCache?,
) : Fetcher {

    override suspend fun fetch(): FetchResult = coroutineScope {
        val w = options.size.width.pxOrElse { 512 }.coerceAtLeast(64)
        val h = options.size.height.pxOrElse { w }.coerceAtLeast(64)
        val signal = CancellationSignal()
        val finished = AtomicBoolean(false)
        // Appena la cella esce dallo schermo si ferma anche il lavoro del sistema: altrimenti, scorrendo
        // veloce, le foto visibili aspettano in coda dietro a quelle già passate.
        val watcher = launch(Dispatchers.Default, CoroutineStart.UNDISPATCHED) {
            try {
                awaitCancellation()
            } finally {
                if (!finished.get()) signal.cancel()
            }
        }
        try {
            val bitmap = if (data.uri.scheme == "file") {
                fileThumbnail(File(data.uri.path!!), Size(w, h), signal)
            } else {
                mediaThumbnail(Size(w, h), signal)
            }
            TinyThumbs.put(data, bitmap)
            ImageFetchResult(
                image = bitmap.asImage(),
                // "Non ridotta": la miniatura del sistema può essere più piccola della misura chiesta e, se
                // dichiarata ridotta, Coil la scarterebbe dalla memoria ricaricandola a ogni passaggio.
                // La misura fa già parte della chiave (vedi ThumbKeyer), quindi non si confondono.
                isSampled = false,
                dataSource = DataSource.DISK,
            )
        } catch (e: OperationCanceledException) {
            ensureActive()
            throw e
        } finally {
            finished.set(true)
            watcher.cancel()
        }
    }

    private suspend fun mediaThumbnail(size: Size, signal: CancellationSignal): Bitmap {
        val resolver = options.context.contentResolver
        if (data.isVideo) return resolver.loadThumbnail(data.uri, size, signal)
        val key = thumbKey(data, options)
        readCorrected(key)?.let { return it }
        return withOriginalColors(resolver.loadThumbnail(data.uri, size, signal), size, key)
    }

    /**
     * Le foto dei telefoni recenti usano colori ampi (Display P3), ma la miniatura che la fotocamera mette
     * nell'EXIF, usata dal sistema al posto della foto, non lo dichiara: letta come sRGB appare sbiadita.
     */
    private suspend fun withOriginalColors(thumb: Bitmap, size: Size, key: String): Bitmap {
        if (thumb.colorSpace?.isWideGamut == true) return thumb
        val resolver = options.context.contentResolver
        return try {
            var original: ColorSpace? = null
            var embedded = false
            resolver.openFileDescriptor(data.uri, "r")?.use { file ->
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFileDescriptor(file.fileDescriptor, null, bounds)
                original = bounds.outColorSpace?.takeIf { it.isWideGamut }
                if (original != null && bounds.outMimeType == "image/jpeg") {
                    Os.lseek(file.fileDescriptor, 0, OsConstants.SEEK_SET)
                    embedded = ExifInterface(file.fileDescriptor).hasThumbnail()
                }
            }
            val space = original ?: return thumb
            // I pixel della miniatura incorporata sono già giusti: basta dire in che colori sono scritti.
            if (embedded && retag(thumb, space)) return thumb
            // Altrimenti va riletta la foto intera, lavoro lento: il risultato si conserva su disco.
            decode(ImageDecoder.createSource(resolver, data.uri), size).also { writeCorrected(key, it) }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            thumb
        }
    }

    private fun retag(bitmap: Bitmap, space: ColorSpace): Boolean =
        runCatching { bitmap.setColorSpace(space) }.isSuccess

    private fun readCorrected(key: String): Bitmap? = runCatching {
        diskCache?.openSnapshot(key)?.use { ImageDecoder.decodeBitmap(ImageDecoder.createSource(it.data.toFile())) }
    }.getOrNull()

    private fun writeCorrected(key: String, bitmap: Bitmap) {
        val editor = runCatching { diskCache?.openEditor(key) }.getOrNull() ?: return
        runCatching {
            // Il JPEG conserva anche lo spazio colore; con la trasparenza serve un altro formato.
            val format = if (bitmap.hasAlpha()) Bitmap.CompressFormat.WEBP_LOSSY else Bitmap.CompressFormat.JPEG
            check(editor.data.toFile().outputStream().use { bitmap.compress(format, 90, it) })
            editor.commit()
        }.onFailure { runCatching { editor.abort() } }
    }

    /** Decodifica dal file originale: poche alla volta, per non togliere il processore allo scorrimento. */
    private suspend fun decode(source: ImageDecoder.Source, size: Size): Bitmap = fullDecodes.withPermit {
        ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            val scale = maxOf(size.width / info.size.width.toFloat(), size.height / info.size.height.toFloat())
            if (scale < 1f) {
                decoder.setTargetSize(
                    (info.size.width * scale).roundToInt().coerceAtLeast(1),
                    (info.size.height * scale).roundToInt().coerceAtLeast(1),
                )
            }
        }
    }

    /** Per i file che MediaStore non conosce (cestino di Samsung Gallery). */
    private suspend fun fileThumbnail(file: File, size: Size, signal: CancellationSignal): Bitmap =
        if (data.isVideo) {
            ThumbnailUtils.createVideoThumbnail(file, size, signal)
        } else {
            decode(ImageDecoder.createSource(file), size)
        }

    class Factory : Fetcher.Factory<Thumb> {
        override fun create(data: Thumb, options: Options, imageLoader: ImageLoader): Fetcher =
            ThumbFetcher(data, options, imageLoader.diskCache)
    }

    private companion object {
        val fullDecodes = Semaphore((Runtime.getRuntime().availableProcessors() / 2).coerceIn(2, 4))
    }
}

/** La misura è nella chiave: ogni dimensione della griglia ha la sua miniatura. */
private fun thumbKey(data: Thumb, options: Options) =
    "thumb:${data.id}:${data.modified}:${options.size.width}x${options.size.height}"

class ThumbKeyer : Keyer<Thumb> {
    override fun key(data: Thumb, options: Options): String = thumbKey(data, options)
}
