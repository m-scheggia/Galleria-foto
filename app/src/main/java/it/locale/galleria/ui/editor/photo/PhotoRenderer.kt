package it.locale.galleria.ui.editor.photo

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorSpace
import android.graphics.ImageDecoder
import android.net.Uri
import android.provider.MediaStore
import androidx.exifinterface.media.ExifInterface
import coil3.SingletonImageLoader
import it.locale.galleria.data.MediaItem
import it.locale.galleria.data.MediaSaver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

/** Decodifica, rendering a piena risoluzione e salvataggio delle foto modificate. */
object PhotoRenderer {

    /** Limite di pixel per l'esportazione: evita di esaurire la memoria con sensori da 50+ MP. */
    private const val MAX_EXPORT_PIXELS = 26_000_000L

    private val exifTags = listOf(
        ExifInterface.TAG_DATETIME_ORIGINAL,
        ExifInterface.TAG_DATETIME_DIGITIZED,
        ExifInterface.TAG_DATETIME,
        ExifInterface.TAG_OFFSET_TIME,
        ExifInterface.TAG_OFFSET_TIME_ORIGINAL,
        ExifInterface.TAG_SUBSEC_TIME_ORIGINAL,
        ExifInterface.TAG_MAKE,
        ExifInterface.TAG_MODEL,
        ExifInterface.TAG_F_NUMBER,
        ExifInterface.TAG_EXPOSURE_TIME,
        ExifInterface.TAG_PHOTOGRAPHIC_SENSITIVITY,
        ExifInterface.TAG_FOCAL_LENGTH,
        ExifInterface.TAG_FOCAL_LENGTH_IN_35MM_FILM,
        ExifInterface.TAG_FLASH,
        ExifInterface.TAG_GPS_LATITUDE,
        ExifInterface.TAG_GPS_LATITUDE_REF,
        ExifInterface.TAG_GPS_LONGITUDE,
        ExifInterface.TAG_GPS_LONGITUDE_REF,
        ExifInterface.TAG_GPS_ALTITUDE,
        ExifInterface.TAG_GPS_ALTITUDE_REF,
        ExifInterface.TAG_GPS_TIMESTAMP,
        ExifInterface.TAG_GPS_DATESTAMP,
    )

    fun decode(context: Context, uri: Uri, maxSide: Int? = null, maxPixels: Long? = null): Bitmap {
        val source = ImageDecoder.createSource(context.contentResolver, uri)
        return ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val w = info.size.width.coerceAtLeast(1)
            val h = info.size.height.coerceAtLeast(1)
            var s = 1f
            if (maxSide != null) s = min(s, maxSide.toFloat() / max(w, h))
            if (maxPixels != null) s = min(s, sqrt(maxPixels.toDouble() / (w.toLong() * h)).toFloat())
            if (s < 1f) decoder.setTargetSize((w * s).roundToInt().coerceAtLeast(1), (h * s).roundToInt().coerceAtLeast(1))
        }
    }

    suspend fun loadPreview(context: Context, uri: Uri, maxSide: Int): Bitmap = withContext(Dispatchers.IO) {
        decode(context, uri, maxSide = maxSide)
    }

    /** Versione piccola e quadrata per le anteprime dei filtri. */
    fun thumbnail(src: Bitmap, side: Int = 200): Bitmap {
        val s = min(src.width, src.height)
        val x = (src.width - s) / 2
        val y = (src.height - s) / 2
        val square = Bitmap.createBitmap(src, x, y, s, s)
        return Bitmap.createScaledBitmap(square, side, side, true)
    }

    fun canOverwrite(item: MediaItem): Boolean =
        item.id >= 0 && item.mimeType in setOf("image/jpeg", "image/png", "image/webp")

    /** Disegna la modifica sulla foto a piena risoluzione. */
    private fun render(context: Context, item: MediaItem, edit: PhotoEdit): Bitmap {
        val src = decode(context, item.uri, maxPixels = MAX_EXPORT_PIXELS)
        val (bw, bh) = baseSize(src.width.toFloat(), src.height.toFloat(), edit.turns)
        val outW = (edit.crop.width * bw).roundToInt().coerceAtLeast(1)
        val outH = (edit.crop.height * bh).roundToInt().coerceAtLeast(1)
        val space = src.colorSpace?.takeIf { it.model == ColorSpace.Model.RGB && !isExtended(it) }
            ?: ColorSpace.get(ColorSpace.Named.SRGB)
        val out = runCatching { Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888, true, space) }
            .getOrElse { Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888) }
        val canvas = Canvas(out)
        if (!src.hasAlpha() || item.mimeType == "image/jpeg") canvas.drawColor(android.graphics.Color.BLACK)
        drawEdited(canvas, src, edit, edit.crop, 0f, 0f, outW.toFloat(), outH.toFloat())
        src.recycle()
        return out
    }

    private fun isExtended(space: ColorSpace) = space == ColorSpace.get(ColorSpace.Named.EXTENDED_SRGB) ||
        space == ColorSpace.get(ColorSpace.Named.LINEAR_EXTENDED_SRGB)

    private fun readExif(context: Context, item: MediaItem): Map<String, String> = runCatching {
        val uri = if (item.id >= 0) runCatching { MediaStore.setRequireOriginal(item.uri) }.getOrDefault(item.uri) else item.uri
        val stream = runCatching { context.contentResolver.openInputStream(uri) }.getOrNull()
            ?: context.contentResolver.openInputStream(item.uri)
        stream?.use { s ->
            val exif = ExifInterface(s)
            exifTags.mapNotNull { tag -> exif.getAttribute(tag)?.let { tag to it } }.toMap()
        } ?: emptyMap()
    }.getOrDefault(emptyMap())

    /** Codifica su file temporaneo (così si possono riscrivere i metadati EXIF), poi restituisce il file. */
    private fun encode(context: Context, bitmap: Bitmap, format: Bitmap.CompressFormat, exif: Map<String, String>): File {
        val file = File.createTempFile("modifica", ".tmp", context.cacheDir)
        file.outputStream().use { bitmap.compress(format, 95, it) }
        if (format != Bitmap.CompressFormat.PNG) {
            runCatching {
                val e = ExifInterface(file)
                exif.forEach { (k, v) -> e.setAttribute(k, v) }
                e.setAttribute(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL.toString())
                e.setAttribute(ExifInterface.TAG_SOFTWARE, "Galleria")
                e.saveAttributes()
            }
        }
        return file
    }

    /** Salva il risultato come nuovo file accanto all'originale. */
    suspend fun saveCopy(context: Context, item: MediaItem, edit: PhotoEdit): Uri = withContext(Dispatchers.IO) {
        val png = item.mimeType == "image/png"
        val format = if (png) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
        val bitmap = render(context, item, edit)
        val file = try {
            encode(context, bitmap, format, readExif(context, item))
        } finally {
            bitmap.recycle()
        }
        try {
            MediaSaver.save(
                context = context,
                video = false,
                name = MediaSaver.editedName(item.name, if (png) "png" else "jpg"),
                mime = if (png) "image/png" else "image/jpeg",
                originalPath = item.relativePath,
                dateTaken = if (item.id >= 0) item.dateTaken else System.currentTimeMillis(),
            ) { out -> file.inputStream().use { it.copyTo(out) } }
        } finally {
            file.delete()
        }
    }

    /** Sovrascrive l'originale (il permesso di scrittura va già ottenuto). */
    suspend fun overwrite(context: Context, item: MediaItem, edit: PhotoEdit) = withContext(Dispatchers.IO) {
        val format = when (item.mimeType) {
            "image/png" -> Bitmap.CompressFormat.PNG
            "image/webp" -> Bitmap.CompressFormat.WEBP_LOSSY
            else -> Bitmap.CompressFormat.JPEG
        }
        val exif = readExif(context, item)
        val bitmap = render(context, item, edit)
        val file = try {
            encode(context, bitmap, format, exif)
        } finally {
            bitmap.recycle()
        }
        try {
            context.contentResolver.openOutputStream(item.uri, "wt")?.use { out ->
                file.inputStream().use { it.copyTo(out) }
            } ?: error("Impossibile scrivere il file")
        } finally {
            file.delete()
        }
        forgetCached(context, item)
    }

    /** Toglie dalla cache in memoria ogni versione già decodificata della foto sovrascritta. */
    private fun forgetCached(context: Context, item: MediaItem) {
        val cache = SingletonImageLoader.get(context).memoryCache ?: return
        val uri = item.uri.toString()
        cache.keys
            .filter { it.key == uri || it.key.startsWith("thumb:${item.id}:") || it.key.startsWith("hires:${item.id}:") }
            .forEach { cache.remove(it) }
    }
}
