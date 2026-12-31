package it.locale.galleria.ui

import android.app.Activity
import android.app.PendingIntent
import android.app.SearchManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import it.locale.galleria.GalleryApp
import it.locale.galleria.ImportActivity
import it.locale.galleria.data.Albums
import it.locale.galleria.data.MediaItem
import it.locale.galleria.data.MediaSaver
import it.locale.galleria.data.SamsungTrash
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Tutte le modifiche passano dalle richieste ufficiali di MediaStore (cestino, eliminazione,
 * preferiti). Se l'app è "app di gestione dei contenuti multimediali" il sistema non chiede conferma.
 */
@Stable
class MediaActions(
    private val context: Context,
    private val haptics: Haptics,
    private val snackbar: SnackbarHostState,
    private val scope: CoroutineScope,
) {
    private val samsungTrash = (context.applicationContext as GalleryApp).samsungTrash
    private val repository = (context.applicationContext as GalleryApp).repository
    internal lateinit var launcher: ActivityResultLauncher<IntentSenderRequest>
    private var pending: ((Boolean) -> Unit)? = null

    internal fun onResult(ok: Boolean) {
        val cb = pending
        pending = null
        cb?.invoke(ok)
    }

    /** Lancia la richiesta di sistema sugli elementi; oltre [MAX_PER_REQUEST] la divide in più richieste. */
    private fun run(items: List<MediaItem>, request: (List<Uri>) -> PendingIntent, onResult: (Boolean) -> Unit) {
        val rest = items.drop(MAX_PER_REQUEST)
        pending = { ok -> if (ok && rest.isNotEmpty()) run(rest, request, onResult) else onResult(ok) }
        try {
            val intent = request(items.take(MAX_PER_REQUEST).map { it.uri })
            launcher.launch(IntentSenderRequest.Builder(intent.intentSender).build())
        } catch (_: Exception) {
            pending = null
            onResult(false)
        }
    }

    private fun message(text: String, action: String? = null, onAction: () -> Unit = {}) {
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            val r = snackbar.showSnackbar(text, actionLabel = action, duration = SnackbarDuration.Short)
            if (r == SnackbarResult.ActionPerformed) onAction()
        }
    }

    /** [onDone] riceve quanti elementi non è stato possibile spostare. */
    fun trash(items: List<MediaItem>, doneText: String? = null, onDone: (failed: Int) -> Unit = {}) {
        if (items.isEmpty()) return
        run(items, { MediaStore.createTrashRequest(context.contentResolver, it, true) }) { ok ->
            if (!ok) {
                haptics.reject()
                message(if (items.size == 1) "Non spostato nel cestino" else "Elementi non spostati nel cestino")
                return@run
            }
            scope.launch {
                val stuck = withContext(Dispatchers.IO) { runCatching { repository.finishTrash(items) }.getOrDefault(emptyList()) }
                val moved = items - stuck.toSet()
                onDone(stuck.size)
                if (stuck.isEmpty()) {
                    haptics.confirm()
                    val text = doneText
                        ?: if (items.size == 1) "Spostato nel cestino" else "${items.size} elementi spostati nel cestino"
                    message(text, "Annulla") { restore(items) }
                } else {
                    haptics.reject()
                    val failed = if (stuck.size == 1) "1 elemento non può andare nel cestino" else "${stuck.size} elementi non possono andare nel cestino"
                    message(if (moved.isEmpty()) failed else "${moved.size} nel cestino · $failed", "Elimina") {
                        deleteRequest = DeleteRequest(stuck, noTrash = true)
                    }
                }
            }
        }
    }

    fun restore(items: List<MediaItem>, onDone: () -> Unit = {}) {
        if (items.isEmpty()) return
        val request = { uris: List<Uri> -> MediaStore.createTrashRequest(context.contentResolver, uris, false) }
        fromTrash(items, request, samsungTrash::restore) { done, failed ->
            if (done > 0) onDone()
            // Dal cestino di Samsung non si può sapere la cartella d'origine: si dice dove cercarli.
            val where = if (items.any { it.inSamsungTrash }) " in «${SamsungTrash.RESTORED_ALBUM}»" else ""
            val text = when {
                items.all { it.inSamsungTrash } || where.isEmpty() ->
                    if (done == 1) "Elemento ripristinato$where" else "$done elementi ripristinati$where"
                else -> "$done elementi ripristinati · quelli di Samsung$where"
            }
            reportTrash(text, done, failed, "non ripristinati")
        }
    }

    /** Eliminazione definitiva in attesa di conferma: per i file di Samsung il sistema non la chiede. */
    var deleteRequest by mutableStateOf<DeleteRequest?>(null)
        private set

    fun deleteForever(items: List<MediaItem>, onDone: () -> Unit = {}) {
        if (items.isEmpty()) return
        confirmDelete(DeleteRequest(items, onDone = onDone))
    }

    /** File del cestino di Samsung che non si possono mostrare: "Svuota" elimina anche questi. */
    val hiddenTrash: StateFlow<List<File>> get() = samsungTrash.hidden

    /** Svuota tutto il cestino, riletto adesso: l'elenco a schermo può essere ancora incompleto. */
    fun emptyTrash() {
        scope.launch {
            val items = try {
                withContext(Dispatchers.IO) { repository.queryTrash() }
            } catch (_: SecurityException) {
                haptics.reject()
                return@launch
            }
            val hidden = samsungTrash.hidden.value
            if (items.isNotEmpty() || hidden.isNotEmpty()) confirmDelete(DeleteRequest(items, hidden, emptying = true))
        }
    }

    private fun confirmDelete(request: DeleteRequest) {
        val samsung = request.hidden.isNotEmpty() || request.items.any { it.inSamsungTrash }
        if (samsung) deleteRequest = request else deleteNow(request)
    }

    fun answerDelete(confirmed: Boolean) {
        val request = deleteRequest ?: return
        deleteRequest = null
        if (confirmed) deleteNow(request)
    }

    private fun deleteNow(delete: DeleteRequest) {
        scope.launch {
            val media = delete.items.filterNot { it.inSamsungTrash }
            val paths = withContext(Dispatchers.IO) { runCatching { repository.pathsOf(media) }.getOrDefault(emptyMap()) }
            fromTrash(
                items = delete.items,
                request = { uris -> MediaStore.createDeleteRequest(context.contentResolver, uris) },
                onFile = samsungTrash::delete,
                hidden = delete.hidden,
                onMedia = { repository.finishDelete(it, paths) },
            ) { done, failed ->
                if (done > 0) delete.onDone()
                // Senza permesso il cestino di Samsung resta pieno: va detto, altrimenti sembra tutto eliminato.
                val samsungLeft = delete.emptying && hasSamsungTrash && !canReadSamsungTrash()
                reportTrash(
                    if (done == 1) "Eliminato definitivamente" else "$done elementi eliminati", done, failed, "non eliminati",
                    note = if (samsungLeft) "resta il cestino di Samsung Gallery" else null,
                    action = if (samsungLeft) "Consenti" else null,
                    onAction = ::requestSamsungTrash,
                )
            }
        }
    }

    /**
     * Applica la richiesta di sistema agli elementi di MediaStore e [onFile] a quelli del cestino di Samsung;
     * [hidden] sono altri suoi file da eliminare. [onMedia] dice quanti elementi di MediaStore sono riusciti.
     */
    private fun fromTrash(
        items: List<MediaItem>,
        request: (List<Uri>) -> PendingIntent,
        onFile: (MediaItem) -> Boolean,
        hidden: List<File> = emptyList(),
        onMedia: (List<MediaItem>) -> Int = { it.size },
        onEnd: (done: Int, failed: Int) -> Unit,
    ) {
        val (files, media) = items.partition { it.inSamsungTrash }
        val finish: () -> Unit = {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    val mediaOk = if (media.isEmpty()) 0 else runCatching { onMedia(media) }.getOrDefault(0)
                    mediaOk + files.count(onFile) + hidden.count(samsungTrash::delete)
                }
                if (files.isNotEmpty() || hidden.isNotEmpty()) samsungTrash.changes.tryEmit(Unit)
                onEnd(ok, items.size + hidden.size - ok)
            }
        }
        if (media.isEmpty()) finish() else run(media, request) { ok -> if (ok) finish() else haptics.reject() }
    }

    private fun reportTrash(
        text: String,
        done: Int,
        failed: Int,
        failedLabel: String,
        note: String? = null,
        action: String? = null,
        onAction: () -> Unit = {},
    ) {
        if (failed == 0) haptics.confirm() else haptics.reject()
        val parts = listOfNotNull(text.takeIf { done > 0 }, "$failed $failedLabel".takeIf { failed > 0 }, note)
        message(parts.joinToString(" · "), action, onAction)
    }

    fun setFavorite(items: List<MediaItem>, favorite: Boolean, onDone: (Boolean) -> Unit = {}) {
        if (items.isEmpty()) return
        run(items, { MediaStore.createFavoriteRequest(context.contentResolver, it, favorite) }) { ok ->
            if (ok) {
                if (favorite) haptics.toggleOn() else haptics.toggleOff()
            } else {
                haptics.reject()
            }
            onDone(ok)
        }
    }

    /** Permesso di sovrascrivere i file (automatico se l'app gestisce i contenuti multimediali). */
    fun requestWrite(items: List<MediaItem>, onResult: (Boolean) -> Unit) {
        if (items.isEmpty()) return
        run(items, { MediaStore.createWriteRequest(context.contentResolver, it) }, onResult)
    }

    // ---------------------------------------------------------------- Area privata

    val privateArea = (context.applicationContext as GalleryApp).privateArea
    private val hideStore = (context.applicationContext as GalleryApp).hideStore
    private val settings = (context.applicationContext as GalleryApp).settings

    /** Cambia quando l'altra copia di Galleria conferma un elemento. */
    val hideConfirmed: StateFlow<Int> get() = hideStore.confirmed

    /** Finché non è null si vede la spiegazione di «Nascondi». */
    var hideRequest by mutableStateOf<HideRequest?>(null)
        private set

    /** Passaggio appena avviato: serve a capire, al ritorno, se è successo qualcosa. */
    private var sent: Pair<String, HideRequest>? = null
    private var removing = false

    /** Sposta gli elementi nell'area privata o, da dentro l'area, li riporta nella libreria. */
    fun hide(items: List<MediaItem>, onDone: () -> Unit = {}) {
        if (items.isEmpty()) return
        if (items.size > MAX_HIDE) {
            haptics.reject()
            message("Puoi spostare al massimo $MAX_HIDE elementi alla volta")
            return
        }
        val request = HideRequest(items, onDone)
        if (settings.hideLearned) sendToOtherArea(request) else hideRequest = request
    }

    fun closeHideHelp() {
        hideRequest = null
    }

    /** Apre il pannello di condivisione, dove l'utente sceglie la Galleria dell'altra area. */
    fun sendToOtherArea(request: HideRequest) {
        scope.launch {
            val (token, uris) = try {
                withContext(Dispatchers.IO) { hideStore.begin(request.items) }
            } catch (_: Exception) {
                haptics.reject()
                message("Memoria piena: impossibile iniziare")
                return@launch
            }
            sent = token to request
            // Il permesso di scrittura serve solo alla conferma: HideProvider non lascia modificare i file.
            startChooser(
                sendIntent(request.items, uris).addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION),
                if (privateArea.inside) "Riporta fuori" else "Nascondi",
                excludeSelf = false,
            )
        }
    }

    /** Elimina gli originali la cui copia è confermata; [returned] se l'app è appena tornata in primo piano. */
    suspend fun finishHiding(returned: Boolean) {
        if (removing || pending != null) return
        val verified = withContext(Dispatchers.IO) { hideStore.verified() }
        if (verified.isEmpty()) {
            val (token, request) = sent ?: return
            if (!returned) return
            // Tra il pannello e l'altra Galleria l'app può tornare davanti per un istante.
            delay(700)
            if (hideStore.wasOpened(token)) return
            sent = null
            message("Niente è stato spostato", "Aiuto") { hideRequest = request }
            return
        }
        val (ready, paths) = withContext(Dispatchers.IO) {
            val (ready, stale) = verified.partition(hideStore::unchanged)
            // Spariti o modificati dopo la copia: non si toccano.
            hideStore.forget(stale)
            ready to runCatching { repository.pathsOf(ready.map { it.toMediaItem() }) }.getOrDefault(emptyMap())
        }
        // Da qui in poi non ci sono più attese interrompibili: chi mette removing a vero lo rimette a falso.
        if (ready.isEmpty() || removing || pending != null) return
        removing = true
        settings.hideLearned = true
        val items = ready.map { it.toMediaItem() }
        run(items, { MediaStore.createDeleteRequest(context.contentResolver, it) }) { ok ->
            scope.launch {
                val gone = withContext(Dispatchers.IO) {
                    val n = if (ok) runCatching { repository.finishDelete(items, paths) }.getOrDefault(0) else 0
                    hideStore.forget(ready)
                    n
                }
                removing = false
                val where = if (privateArea.inside) "nella libreria" else "in «${privateArea.name}»"
                if (gone == items.size) {
                    haptics.confirm()
                    message(if (gone == 1) "Spostato $where" else "$gone elementi spostati $where")
                    sent?.second?.onDone?.invoke()
                    sent = null
                } else {
                    haptics.reject()
                    val left = items.size - gone
                    message("Copia salvata $where · " + if (left == 1) "l'originale è rimasto qui" else "$left originali rimasti qui")
                }
                // Altre conferme possono essere arrivate mentre si eliminavano questi.
                finishHiding(returned = false)
            }
        }
    }

    // ---------------------------------------------------------------- Album

    /** Elementi per cui l'utente sta scegliendo l'album: finché non è null si vede il pannello di scelta. */
    var albumRequest by mutableStateOf<AlbumRequest?>(null)
        private set

    /** Spostamento o copia in corso (per la finestra di avanzamento). */
    var transfer by mutableStateOf<Transfer?>(null)
        private set

    fun chooseAlbum(items: List<MediaItem>, onDone: () -> Unit = {}) {
        if (items.isNotEmpty()) albumRequest = AlbumRequest(items, onDone)
    }

    fun closeAlbumChooser() {
        albumRequest = null
    }

    /** Mette gli elementi nell'album: spostandoli (restano gli stessi file) oppure duplicandoli. */
    fun addToAlbum(items: List<MediaItem>, path: String, copy: Boolean, onDone: () -> Unit = {}) {
        val target = Albums.idFor(path)
        val wanted = items.filter { it.bucketId != target }
        val name = Albums.nameOf(path)
        if (wanted.isEmpty()) {
            haptics.reject()
            message(if (items.size == 1) "È già in «$name»" else "Sono già in «$name»")
            return
        }
        if (copy) {
            transfer(wanted, copy = true, work = { item, t ->
                MediaSaver.copyTo(context, item, path) { if (t.cancelled) throw CancellationException() }
            }) { done, failed ->
                report(done, failed, "Copiato in «$name»", "copiati in «$name»", "non copiati")
                if (done.isNotEmpty()) onDone()
            }
        } else {
            requestWrite(wanted) { ok ->
                if (!ok) {
                    haptics.reject()
                    return@requestWrite
                }
                transfer(wanted, copy = false, work = { item, _ -> relocate(item, path) }) { done, failed ->
                    // Si può tornare indietro solo se le cartelle d'origine accettano di nuovo i file.
                    val undoable = done.isNotEmpty() && done.all { Albums.accepts(it.relativePath, it.isVideo) }
                    report(
                        done, failed, "Spostato in «$name»", "spostati in «$name»", "non spostati",
                        undo = if (undoable) ({ moveBack(done) }) else null,
                    )
                    if (done.isNotEmpty()) onDone()
                }
            }
        }
    }

    /** Annulla uno spostamento: ogni elemento (con i dati di prima) torna nella sua cartella. */
    private fun moveBack(items: List<MediaItem>) = requestWrite(items) { ok ->
        if (!ok) {
            haptics.reject()
            return@requestWrite
        }
        // Anche il nome: se nell'album ce n'era uno uguale, Android aveva aggiunto " (1)".
        transfer(items, copy = false, work = { item, _ -> relocate(item, item.relativePath, item.name) }) { done, failed ->
            report(done, failed, "Spostamento annullato", "riportati dov'erano", "non spostati")
        }
    }

    private fun relocate(item: MediaItem, path: String, name: String? = null) {
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.RELATIVE_PATH, path)
            if (name != null) put(MediaStore.MediaColumns.DISPLAY_NAME, name)
        }
        check(context.contentResolver.update(item.uri, values, null, null) > 0) { "Elemento non spostato" }
    }

    /** Esegue [work] su ogni elemento in background; alla fine riporta quelli riusciti e quanti sono falliti. */
    private fun transfer(
        items: List<MediaItem>,
        copy: Boolean,
        work: (MediaItem, Transfer) -> Unit,
        onEnd: (done: List<MediaItem>, failed: Int) -> Unit,
    ) {
        if (transfer != null) return
        val state = Transfer(copy, items.size)
        transfer = state
        scope.launch {
            val done = ArrayList<MediaItem>()
            var failed = 0
            try {
                withContext(Dispatchers.IO) {
                    for (item in items) {
                        if (state.cancelled) break
                        try {
                            work(item, state)
                            done += item
                        } catch (_: CancellationException) {
                            break
                        } catch (_: Exception) {
                            failed++
                        }
                        state.done++
                    }
                }
            } finally {
                transfer = null
            }
            onEnd(done, failed)
        }
    }

    private fun report(
        done: List<MediaItem>,
        failed: Int,
        one: String,
        many: String,
        failedLabel: String,
        undo: (() -> Unit)? = null,
    ) {
        val parts = buildList {
            if (done.size == 1) add(one) else if (done.size > 1) add("${done.size} elementi $many")
            if (failed > 0) add("$failed $failedLabel")
        }
        if (failed == 0 && done.isNotEmpty()) haptics.confirm() else haptics.reject()
        message(parts.joinToString(" · ").ifEmpty { "Operazione annullata" }, undo?.let { "Annulla" }) { undo?.invoke() }
    }

    /** Messaggio breve dall'esterno (es. al termine di un salvataggio dell'editor). */
    fun notify(text: String) = message(text)

    fun share(items: List<MediaItem>) {
        if (items.isEmpty()) return
        startChooser(sendIntent(items, items.map { it.uri }), "Condividi")
    }

    private fun sendIntent(items: List<MediaItem>, uris: List<Uri>): Intent {
        val intent = if (items.size == 1) {
            Intent(Intent.ACTION_SEND).apply {
                type = items[0].mimeType
                putExtra(Intent.EXTRA_STREAM, uris[0])
                clipData = ClipData.newRawUri(null, uris[0])
            }
        } else {
            val mimes = items.map { it.mimeType.substringBefore('/') }.distinct()
            Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = if (mimes.size == 1) "${mimes[0]}/*" else "*/*"
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
                clipData = ClipData.newRawUri(null, uris[0]).also { clip ->
                    uris.drop(1).forEach { clip.addItem(ClipData.Item(it)) }
                }
            }
        }
        return intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }

    /** Condivide un file temporaneo dell'app (ritaglio o sticker). */
    fun shareFile(uri: Uri, mime: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newRawUri(null, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startChooser(intent, "Condividi")
    }

    fun copyFile(uri: Uri, label: String) {
        val clipboard = context.getSystemService(ClipboardManager::class.java)
        clipboard.setPrimaryClip(ClipData.newUri(context.contentResolver, label, uri))
        // Da Android 13 è il sistema a mostrare cosa è stato copiato.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) message("$label copiato")
    }

    fun copyText(text: String) {
        context.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("Testo", text))
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) message("Testo copiato")
    }

    fun shareText(text: String) =
        startChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), "Condividi")

    /** La ricerca la fa il browser: questa app non ha accesso alla rete. */
    fun searchText(text: String) {
        val intent = Intent(Intent.ACTION_WEB_SEARCH).putExtra(SearchManager.QUERY, text)
        runCatching { context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            .onFailure { message("Nessuna app per cercare sul web") }
    }

    fun edit(item: MediaItem) {
        val intent = Intent(Intent.ACTION_EDIT)
            .setDataAndType(item.uri, item.mimeType)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
        startChooser(intent, "Modifica con")
    }

    fun useAs(item: MediaItem) {
        val intent = Intent(Intent.ACTION_ATTACH_DATA)
            .setDataAndType(item.uri, item.mimeType)
            .putExtra("mimeType", item.mimeType)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        startChooser(intent, "Usa come")
    }

    fun openWith(item: MediaItem) {
        val intent = Intent(Intent.ACTION_VIEW)
            .setDataAndType(item.uri, item.mimeType)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        startChooser(intent, "Apri con")
    }

    fun openMap(lat: Double, lon: Double) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("geo:$lat,$lon?q=$lat,$lon"))
        startChooser(intent, "Apri posizione")
    }

    fun requestManageMedia() {
        val intent = Intent(Settings.ACTION_REQUEST_MANAGE_MEDIA, Uri.parse("package:${context.packageName}"))
        runCatching { context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }

    /** Il cestino di Samsung esiste su questo telefono? E lo si può leggere? */
    val hasSamsungTrash: Boolean get() = samsungTrash.isRelevant
    fun canReadSamsungTrash(): Boolean = samsungTrash.hasAccess()

    fun requestSamsungTrash() {
        val intent = Intent(
            Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
            Uri.parse("package:${context.packageName}"),
        )
        runCatching { context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }

    fun canManageMedia(): Boolean = MediaStore.canManageMedia(context)

    private fun startChooser(intent: Intent, title: String, excludeSelf: Boolean = true) {
        val chooser = Intent.createChooser(intent, title)
        // "Salva in Galleria" non ha senso condividendo da Galleria, tranne che verso l'altra area.
        if (excludeSelf) {
            chooser.putExtra(Intent.EXTRA_EXCLUDE_COMPONENTS, arrayOf(ComponentName(context, ImportActivity::class.java)))
        }
        if (context !is Activity) chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(chooser) }
            .onFailure { message("Nessuna app disponibile") }
    }

    private companion object {
        /** Limite prudente di elementi per singola richiesta di sistema. */
        const val MAX_PER_REQUEST = 2000

        /** Gli indirizzi viaggiano tutti insieme nel pannello di condivisione, che ha un limite di spazio. */
        const val MAX_HIDE = 500
    }
}

/** Elementi da passare all'altra area; [onDone] scatta quando gli originali sono stati tolti. */
class HideRequest(val items: List<MediaItem>, val onDone: () -> Unit)

/** Richiesta di scelta dell'album; [onDone] scatta quando almeno un elemento è stato aggiunto. */
class AlbumRequest(val items: List<MediaItem>, val onDone: () -> Unit)

/** Richiesta di eliminazione definitiva; [hidden] sono file del cestino di Samsung che non si possono mostrare. */
class DeleteRequest(
    val items: List<MediaItem>,
    val hidden: List<File> = emptyList(),
    val emptying: Boolean = false,
    /** Elementi della libreria che il sistema non riesce a mettere nel cestino. */
    val noTrash: Boolean = false,
    val onDone: () -> Unit = {},
)

/** Avanzamento di uno spostamento o di una copia in un album. */
@Stable
class Transfer(val copy: Boolean, val total: Int) {
    var done by mutableIntStateOf(0)

    @Volatile
    var cancelled = false
        private set

    fun cancel() {
        cancelled = true
    }
}

val LocalMediaActions = staticCompositionLocalOf<MediaActions> { error("MediaActions non fornito") }
val LocalSnackbar = staticCompositionLocalOf<SnackbarHostState> { error("Snackbar non fornito") }

/** Spazio extra sotto lo snackbar, quando una schermata ha controlli in basso (es. i comandi del video). */
@Stable
class SnackbarLift {
    var extra by mutableStateOf(0.dp)
}

val LocalSnackbarLift = staticCompositionLocalOf { SnackbarLift() }

@Composable
fun rememberMediaActions(haptics: Haptics, snackbar: SnackbarHostState): MediaActions {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val actions = remember(context, haptics, snackbar) { MediaActions(context, haptics, snackbar, scope) }
    actions.launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult(),
    ) { result -> actions.onResult(result.resultCode == Activity.RESULT_OK) }
    return actions
}
