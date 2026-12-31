package it.locale.galleria.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import it.locale.galleria.GalleryApp
import it.locale.galleria.data.Album
import it.locale.galleria.data.Albums
import it.locale.galleria.data.Library
import it.locale.galleria.data.MediaItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class GalleryViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = (app as GalleryApp).repository
    private val smartIndex = (app as GalleryApp).smartIndex
    private val settings = (app as GalleryApp).settings

    private val _library = MutableStateFlow(Library())
    val library: StateFlow<Library> = _library.asStateFlow()

    private val _trash = MutableStateFlow<List<MediaItem>?>(null)
    val trash: StateFlow<List<MediaItem>?> = _trash.asStateFlow()

    private val reloadRequests = MutableSharedFlow<Unit>(
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    private var started = false
    private var trashWanted = false

    fun start() {
        if (started) {
            reload()
            return
        }
        started = true
        viewModelScope.launch {
            loadNow()
            merge(repo.changes(), reloadRequests)
                // Raggruppa le notifiche ravvicinate, ma senza aspettare che finiscano: con "debounce", mentre
                // WhatsApp o altre app scrivevano file di continuo, gli elementi eliminati restavano a schermo.
                .conflate()
                .collect {
                    delay(250)
                    loadNow()
                }
        }
    }

    fun reload() {
        reloadRequests.tryEmit(Unit)
    }

    fun requestTrash() {
        trashWanted = true
        viewModelScope.launch {
            // La prima lettura del cestino di Samsung può richiedere qualche secondo: intanto si mostra quello di Android.
            if (_trash.value == null) {
                val system = withContext(Dispatchers.IO) { safeQuery { repo.querySystemTrash() } }
                if (system.isNotEmpty()) _trash.compareAndSet(null, system)
            }
            _trash.value = withContext(Dispatchers.IO) { safeQuery { repo.queryTrash() } }
        }
    }

    /** Crea un album vuoto: la cartella vera nasce con la prima foto. Restituisce l'album. */
    fun createAlbum(name: String): Album {
        val path = Albums.newPath(name)
        val album = Albums.emptyAlbum(path)
        settings.emptyAlbums += path
        _library.update { lib ->
            if (lib.albums.any { it.id == album.id }) lib else lib.copy(albums = listOf(album) + lib.albums)
        }
        return album
    }

    /** Dimentica un album vuoto (quelli con foto spariscono da soli quando si svuotano). */
    fun forgetEmptyAlbum(path: String) {
        val id = Albums.idFor(path)
        settings.emptyAlbums = settings.emptyAlbums.filterTo(HashSet()) { Albums.idFor(it) != id }
        _library.update { lib -> lib.copy(albums = lib.albums.filterNot { it.id == id && it.cover == null }) }
    }

    private suspend fun loadNow() {
        val loaded = withContext(Dispatchers.IO) {
            val all = safeQuery { repo.queryLibrary() }
            Library(
                loaded = true,
                all = all,
                albums = repo.buildAlbums(all),
                favorites = all.filter { it.isFavorite },
                videos = all.filter { it.isVideo },
            )
        }
        // Gli album vuoti si leggono adesso, sul thread principale: durante il caricamento
        // l'utente può averne creato o eliminato uno. Quelli che hanno ricevuto foto escono dall'elenco.
        val real = loaded.albums.mapTo(HashSet()) { it.id }
        settings.emptyAlbums = settings.emptyAlbums.filterTo(HashSet()) { Albums.idFor(it) !in real }
        val empty = settings.emptyAlbums.map(Albums::emptyAlbum).sortedBy { it.name.lowercase() }
        val lib = loaded.copy(albums = empty + loaded.albums)
        // Molte notifiche non riguardano foto o video: non si interrompe l'analisi in corso per niente.
        val changed = lib.all != _library.value.all || !_library.value.loaded
        _library.value = lib
        // Ricerca intelligente: analizza in background solo ciò che è nuovo o modificato.
        if (changed) smartIndex.sync(lib.all)
        if (trashWanted) {
            _trash.value = withContext(Dispatchers.IO) { safeQuery { repo.queryTrash() } }
        }
    }

    private inline fun safeQuery(block: () -> List<MediaItem>): List<MediaItem> =
        try {
            block()
        } catch (_: SecurityException) {
            emptyList()
        }
}
