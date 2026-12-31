package it.locale.galleria.data

import android.os.Environment
import java.util.Locale

/**
 * Regole sugli album. Un album è una cartella del telefono: esiste per MediaStore solo finché
 * contiene qualcosa, quindi quelli creati e ancora vuoti sono ricordati in [AppSettings.emptyAlbums].
 */
object Albums {

    /** Cartelle principali in cui MediaStore accetta foto e video ("DCIM" va bene per entrambi). */
    private val imageRoots = setOf("dcim", "pictures")
    private val videoRoots = setOf("dcim", "movies")

    private const val MAX_NAME = 60
    private const val FORBIDDEN = "/\\:*?\"<>|"

    fun newPath(name: String): String = "DCIM/${name.trim()}/"

    fun nameOf(relativePath: String): String = relativePath.trimEnd('/').substringAfterLast('/')

    /** Stesso calcolo di MediaStore per BUCKET_ID, così un album vuoto ha già il suo id definitivo. */
    fun idFor(relativePath: String): Long {
        val root = Environment.getExternalStorageDirectory().path
        return "$root/${relativePath.trim('/')}".lowercase(Locale.ROOT).hashCode().toLong()
    }

    fun emptyAlbum(relativePath: String) = Album(
        id = idFor(relativePath),
        name = nameOf(relativePath),
        cover = null,
        count = 0,
        relativePath = relativePath,
    )

    /** Vero se nella cartella si può mettere una foto (o un video). */
    fun accepts(relativePath: String, video: Boolean): Boolean =
        relativePath.substringBefore('/').lowercase(Locale.ROOT) in (if (video) videoRoots else imageRoots)

    /** L'album è sulla memoria principale: su una scheda SD MediaStore non permette di spostare. */
    fun onPrimaryStorage(album: Album): Boolean = album.id == idFor(album.relativePath)

    /** Messaggio d'errore per il nome di un nuovo album, null se va bene. */
    fun nameError(name: String, existing: List<Album>): String? {
        val clean = name.trim()
        return when {
            clean.any { it in FORBIDDEN || it.isISOControl() } -> "Non puoi usare / \\ : * ? \" < > |"
            clean.startsWith(".") -> "Il nome non può iniziare con un punto"
            clean.length > MAX_NAME -> "Nome troppo lungo"
            clean.isNotEmpty() && existing.any {
                it.name.equals(clean, ignoreCase = true) || it.id == idFor(newPath(clean))
            } -> "Esiste già un album con questo nome"
            else -> null
        }
    }
}
