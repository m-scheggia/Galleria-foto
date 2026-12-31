package it.locale.galleria.data

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import java.io.File
import java.io.InputStream
import java.io.OutputStream

/**
 * Salvataggio di nuovi file nella libreria (copie modificate, fotogrammi, video esportati, copie negli album).
 * Le copie modificate finiscono accanto all'originale (stessa cartella e stessa data) quando possibile.
 */
object MediaSaver {

    fun targetFolder(originalPath: String, video: Boolean): String =
        if (Albums.accepts(originalPath, video)) originalPath
        else if (video) "Movies/Galleria/" else "Pictures/Galleria/"

    fun editedName(original: String, ext: String, suffix: String = "modificata"): String {
        val base = original.substringBeforeLast('.').ifBlank { "IMG" }
            .removeSuffix("-$suffix")
        // In caso di nome già presente MediaStore aggiunge da sé " (1)", " (2)"…
        return "$base-$suffix.$ext"
    }

    /**
     * Crea un nuovo elemento "in attesa", vi scrive [write] e lo rende visibile.
     * Se la cartella dell'originale non è ammessa si ripiega su quella dell'app.
     */
    fun save(
        context: Context,
        video: Boolean,
        name: String,
        mime: String,
        originalPath: String,
        dateTaken: Long,
        write: (OutputStream) -> Unit,
    ): Uri = create(
        context, video, name, mime, dateTaken,
        folders = listOf(targetFolder(originalPath, video), if (video) "Movies/Galleria/" else "Pictures/Galleria/"),
        write = write,
    )

    /**
     * Copia identica di [item] nell'album [folder], senza ripieghi: se la cartella non va bene fallisce.
     * [onChunk] viene chiamato a ogni blocco: lanciando un'eccezione si interrompe e il file parziale sparisce.
     */
    fun copyTo(context: Context, item: MediaItem, folder: String, onChunk: () -> Unit): Uri =
        create(
            context, item.isVideo, item.name, item.mimeType, item.dateTaken, listOf(folder),
            modified = item.dateModified,
        ) { out ->
            openOriginal(context, item).use { input ->
                val buffer = ByteArray(256 * 1024)
                while (true) {
                    onChunk()
                    val n = input.read(buffer)
                    if (n < 0) break
                    out.write(buffer, 0, n)
                }
            }
        }

    /** File in arrivo da un'altra app o dall'altra area del telefono: stesso album e stesse date, se note. */
    fun receive(
        context: Context,
        video: Boolean,
        name: String,
        mime: String,
        path: String,
        dateTaken: Long,
        modified: Long,
        write: (OutputStream) -> Unit,
    ): Uri = create(
        context, video, name, mime, dateTaken,
        folders = listOf(targetFolder(path, video), if (video) "Movies/Galleria/" else "Pictures/Galleria/"),
        modified = modified,
        write = write,
    )

    /** Con il permesso sulla posizione legge i byte originali, altrimenti Android oscura le coordinate GPS. */
    private fun openOriginal(context: Context, item: MediaItem): InputStream {
        val resolver = context.contentResolver
        return runCatching { resolver.openInputStream(MediaStore.setRequireOriginal(item.uri)) }.getOrNull()
            ?: resolver.openInputStream(item.uri)
            ?: error("Impossibile leggere il file")
    }

    /**
     * MediaStore ricalcola le date dal file: senza data di scatto nei metadati vale quella di modifica.
     * Riportandola uguale all'originale, la copia resta al suo posto nella griglia invece di finire a "Oggi".
     */
    @Suppress("DEPRECATION") // DATA: il file è nostro, serve solo il percorso per cambiarne la data.
    private fun setModified(context: Context, uri: Uri, seconds: Long) {
        context.contentResolver.query(uri, arrayOf(MediaStore.MediaColumns.DATA), null, null, null)?.use { c ->
            if (c.moveToFirst()) File(c.getString(0)).setLastModified(seconds * 1000)
        }
    }

    private fun create(
        context: Context,
        video: Boolean,
        name: String,
        mime: String,
        dateTaken: Long,
        folders: List<String>,
        modified: Long = 0L,
        write: (OutputStream) -> Unit,
    ): Uri {
        val resolver = context.contentResolver
        val collection = if (video) {
            MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        } else {
            MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        }
        fun values(path: String) = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, name)
            put(MediaStore.MediaColumns.MIME_TYPE, mime)
            put(MediaStore.MediaColumns.RELATIVE_PATH, path)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
            if (dateTaken > 0) put(MediaStore.MediaColumns.DATE_TAKEN, dateTaken)
        }
        val uri = folders.firstNotNullOfOrNull { runCatching { resolver.insert(collection, values(it)) }.getOrNull() }
            ?: error("Impossibile creare il file")
        try {
            resolver.openOutputStream(uri, "w")?.use(write) ?: error("Impossibile scrivere il file")
            if (modified > 0) runCatching { setModified(context, uri, modified) }
            resolver.update(uri, ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null)
            return uri
        } catch (e: Throwable) {
            runCatching { resolver.delete(uri, null, null) }
            throw e
        }
    }
}
