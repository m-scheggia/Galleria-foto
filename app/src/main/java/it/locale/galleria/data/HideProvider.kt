package it.locale.galleria.data

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.Binder
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import it.locale.galleria.GalleryApp
import java.io.FileNotFoundException

/**
 * Passa gli originali alla copia di Galleria nell'altra area. Non si condividono direttamente gli indirizzi
 * di MediaStore perché Android ne toglierebbe la posizione GPS, e perché serve una conferma: chi riceve
 * rilegge ciò che ha salvato e ne manda l'impronta con [update]; solo se coincide l'originale si può eliminare.
 *
 * Non è esportato: vi accede solo l'app scelta dall'utente nel pannello, e solo per quei file.
 */
class HideProvider : ContentProvider() {

    private val store get() = (context!!.applicationContext as GalleryApp).hideStore

    override fun onCreate() = true

    override fun getType(uri: Uri): String? = store.find(uri)?.mime

    override fun query(uri: Uri, projection: Array<out String>?, s: String?, a: Array<out String>?, o: String?): Cursor? {
        val item = store.find(uri) ?: return null
        // Anche il pannello di condivisione legge i file, per l'anteprima: conta solo l'altra Galleria.
        if (callingPackage == context!!.packageName) store.markOpened(uri)
        val values = mapOf<String, Any>(
            MediaStore.MediaColumns.DISPLAY_NAME to item.name,
            MediaStore.MediaColumns.SIZE to item.size,
            MediaStore.MediaColumns.MIME_TYPE to item.mime,
            MediaStore.MediaColumns.DATE_TAKEN to item.taken,
            MediaStore.MediaColumns.DATE_MODIFIED to item.modified,
            MediaStore.MediaColumns.RELATIVE_PATH to item.path,
        )
        val columns = projection?.filter { it in values } ?: values.keys.toList()
        return MatrixCursor(columns.toTypedArray(), 1).apply { addRow(columns.map { values[it] }) }
    }

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor {
        if (mode != "r") throw FileNotFoundException("Sola lettura")
        val item = store.find(uri) ?: throw FileNotFoundException("Passaggio scaduto")
        return asGallery { open(item) }
    }

    /** Conferma da chi ha ricevuto: 1 se l'impronta coincide con quella dell'originale, riletto adesso. */
    override fun update(uri: Uri, values: ContentValues?, selection: String?, args: Array<out String>?): Int {
        val item = store.find(uri) ?: return 0
        val received = values?.getAsString(SHA256) ?: return 0
        val original = asGallery { ParcelFileDescriptor.AutoCloseInputStream(open(item)).use(HideStore::sha256) }
        return if (original == received && store.confirm(uri)) 1 else 0
    }

    override fun insert(uri: Uri, values: ContentValues?): Uri? = null

    override fun delete(uri: Uri, selection: String?, args: Array<out String>?): Int = 0

    /** Byte originali o niente: una copia senza coordinate GPS farebbe perdere dati eliminando l'originale. */
    private fun open(item: HideItem): ParcelFileDescriptor =
        context!!.contentResolver.openFileDescriptor(MediaStore.setRequireOriginal(item.uri), "r")
            ?: throw FileNotFoundException(item.name)

    /** Legge con i permessi di Galleria e non con quelli di chi chiama. */
    private inline fun <T> asGallery(block: () -> T): T {
        val identity = Binder.clearCallingIdentity()
        try {
            return block()
        } catch (e: FileNotFoundException) {
            throw e
        } catch (e: Exception) {
            throw FileNotFoundException(e.message)
        } finally {
            Binder.restoreCallingIdentity(identity)
        }
    }

    companion object {
        const val SHA256 = "sha256"
    }
}
