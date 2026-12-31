package it.locale.galleria.data

import android.content.Context
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.storage.StorageManager
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * Il cestino privato di Samsung Gallery. Google Foto e quasi tutte le altre app usano il cestino di
 * Android (MediaStore); Samsung invece sposta i file in una sua cartella nascosta, che MediaStore non
 * mostra e che si può leggere solo con "Accesso a tutti i file".
 *
 * Nome e cartella d'origine stanno nel database interno di Samsung Gallery, irraggiungibile:
 * gli elementi ripristinati finiscono quindi in [RESTORED_FOLDER].
 */
class SamsungTrash(private val context: Context) {

    private class Cached(val size: Long, val modified: Long, val item: MediaItem?)

    /** Leggere i metadati costa: si fa una volta sola per file. */
    private val cache = ConcurrentHashMap<String, Cached>()

    /** Avvisa quando il cestino è cambiato da qui: MediaStore non può accorgersene. */
    val changes = MutableSharedFlow<Unit>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)

    /** Vero sui telefoni dove questo cestino può esistere: altrove non ha senso chiedere il permesso. */
    val isRelevant: Boolean by lazy {
        Build.MANUFACTURER.equals("samsung", ignoreCase = true) || folders().any { it.exists() }
    }

    fun hasAccess(): Boolean = Environment.isExternalStorageManager()

    /** Una cartella per ogni memoria (interna e scheda SD). */
    private fun folders(): List<File> =
        context.getSystemService(StorageManager::class.java).storageVolumes
            .mapNotNull { it.directory }
            .map { File(it, FOLDER) }

    private val _hidden = MutableStateFlow<List<File>>(emptyList())

    /** File del cestino che non si possono mostrare (formato sconosciuto o vuoti) ma che occupano spazio. */
    val hidden: StateFlow<List<File>> = _hidden.asStateFlow()

    fun query(): List<MediaItem> {
        if (!hasAccess()) {
            _hidden.value = emptyList()
            return emptyList()
        }
        val files = folders().flatMap { root ->
            root.walkTopDown().filter { it.isFile && it.name != ".nomedia" }.toList()
        }
        cache.keys.retainAll(files.mapTo(HashSet()) { it.path })
        val unknown = ArrayList<File>()
        val items = files.mapNotNull { file ->
            val size = file.length()
            val modified = file.lastModified()
            val known = cache[file.path]?.takeIf { it.size == size && it.modified == modified }
            val item = (known ?: Cached(size, modified, read(file, size, modified)).also { cache[file.path] = it }).item
            if (item == null) unknown += file
            item
        }
        _hidden.value = unknown
        return items
    }

    /** Riporta il file nella libreria. La data di modifica resta quella originale. */
    fun restore(item: MediaItem): Boolean = runCatching {
        val file = File(item.uri.path!!)
        val volume = File(file.path.substringBefore("/$FOLDER/"))
        val folder = File(volume, RESTORED_FOLDER).apply { mkdirs() }
        val name = restoredName(item)
        val base = name.substringBeforeLast('.')
        val ext = name.substringAfterLast('.')
        // renameTo sovrascriverebbe un file con lo stesso nome.
        val target = generateSequence(0) { it + 1 }
            .map { File(folder, if (it == 0) name else "$base ($it).$ext") }
            .first { !it.exists() }
        file.renameTo(target).also { ok ->
            if (ok) MediaScannerConnection.scanFile(context, arrayOf(target.path), arrayOf(item.mimeType), null)
        }
    }.getOrDefault(false)

    fun delete(item: MediaItem): Boolean = delete(File(item.uri.path!!))

    /** Conta come eliminato solo se il file non c'è più davvero. */
    fun delete(file: File): Boolean = runCatching { file.delete() || !file.exists() }.getOrDefault(false)

    private fun read(file: File, size: Long, modified: Long): MediaItem? {
        if (size <= 0) return null
        val mime = runCatching { sniff(file) }.getOrNull() ?: return null
        val video = mime.startsWith("video/")
        var width = 0
        var height = 0
        var orientation = 0
        var duration = 0L
        var taken = modified
        if (video) {
            val retriever = MediaMetadataRetriever()
            runCatching {
                retriever.setDataSource(file.path)
                fun number(key: Int) = retriever.extractMetadata(key)?.toLongOrNull() ?: 0L
                width = number(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH).toInt()
                height = number(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT).toInt()
                orientation = number(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION).toInt()
                duration = number(MediaMetadataRetriever.METADATA_KEY_DURATION)
            }
            runCatching { retriever.release() }
        } else {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.path, bounds)
            width = bounds.outWidth.coerceAtLeast(0)
            height = bounds.outHeight.coerceAtLeast(0)
            runCatching {
                val exif = ExifInterface(file)
                orientation = exif.rotationDegrees
                exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL)
                    ?.let { SimpleDateFormat("yyyy:MM:dd HH:mm:ss", Locale.US).parse(it) }
                    ?.let { taken = it.time }
            }
        }
        return MediaItem(
            id = idFor(file.path),
            uri = Uri.fromFile(file),
            isVideo = video,
            mimeType = mime,
            name = file.name,
            dateTaken = taken,
            dateModified = modified / 1000,
            width = width,
            height = height,
            orientation = orientation,
            size = size,
            duration = duration,
            bucketId = 0L,
            bucketName = "Samsung Gallery",
            relativePath = "",
            isFavorite = false,
        )
    }

    /** Il tipo si ricava dal contenuto: Samsung può togliere l'estensione ai file nel cestino. */
    private fun sniff(file: File): String? {
        val head = ByteArray(12)
        val read = file.inputStream().use { it.read(head) }
        if (read < head.size) return null
        val text = String(head, Charsets.ISO_8859_1)
        return when {
            text.startsWith("\u00FF\u00D8\u00FF") -> "image/jpeg"
            text.startsWith("\u0089PNG") -> "image/png"
            text.startsWith("GIF8") -> "image/gif"
            text.startsWith("RIFF") && text.endsWith("WEBP") -> "image/webp"
            text.startsWith("BM") -> "image/bmp"
            text.startsWith("II*\u0000") || text.startsWith("MM\u0000*") -> "image/x-adobe-dng"
            text.startsWith("\u001AE\u00DF\u00A3") -> "video/x-matroska"
            text.startsWith("ftyp", 4) -> when (text.substring(8)) {
                "heic", "heix", "heim", "heis", "hevc", "hevx", "mif1", "msf1" -> "image/heic"
                "avif", "avis" -> "image/avif"
                else -> if (text.startsWith("3g", 8)) "video/3gpp" else "video/mp4"
            }
            else -> null
        }
    }

    /** Tiene il nome se è leggibile; se è solo un codice interno ne crea uno dalla data. */
    private fun restoredName(item: MediaItem): String {
        val ext = item.name.substringAfterLast('.', "")
        val base = if (ext.isEmpty()) item.name else item.name.substringBeforeLast('.')
        val readable = base.isNotBlank() && !base.startsWith('.') && !INTERNAL_CODE.matches(base)
        val name = if (readable) base else SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date(item.dateTaken))
        return "$name.${ext.ifEmpty { EXTENSIONS[item.mimeType] ?: "jpg" }}"
    }

    /** Negativo, per non confondersi mai con gli id di MediaStore (e diverso da -1, usato per i file esterni). */
    private fun idFor(path: String): Long =
        (path.fold(1125899906842597L) { h, c -> 31 * h + c.code } or Long.MIN_VALUE).let { if (it == -1L) -2L else it }

    companion object {
        private const val FOLDER = "Android/.Trash/com.sec.android.gallery3d"
        private const val RESTORED_FOLDER = "Pictures/Ripristinate"
        const val RESTORED_ALBUM = "Ripristinate"
        private val INTERNAL_CODE = Regex("[0-9a-fA-F-]{10,}")
        private val EXTENSIONS = mapOf(
            "image/jpeg" to "jpg",
            "image/png" to "png",
            "image/gif" to "gif",
            "image/webp" to "webp",
            "image/bmp" to "bmp",
            "image/x-adobe-dng" to "dng",
            "image/heic" to "heic",
            "image/avif" to "avif",
            "video/x-matroska" to "mkv",
            "video/3gpp" to "3gp",
            "video/mp4" to "mp4",
        )
    }
}
