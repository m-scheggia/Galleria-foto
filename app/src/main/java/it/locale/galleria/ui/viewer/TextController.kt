package it.locale.galleria.ui.viewer

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.TextRange
import it.locale.galleria.data.MediaItem
import it.locale.galleria.data.TextPage
import it.locale.galleria.data.TextReader
import it.locale.galleria.ui.Haptics
import it.locale.galleria.ui.MediaActions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Selezione del testo nel visualizzatore, per le foto e per il fotogramma mostrato da un video.
 * Il testo viene cercato in anticipo quando la pagina è ferma ([scan]); poi si entra con una
 * pressione prolungata su una parola, col pulsante «Testo» o dal menu.
 * I punti ricevuti sono sempre in frazioni dell'immagine (0..1).
 */
@Stable
class TextController(
    private val reader: TextReader,
    private val player: VideoPlayerState,
    private val scope: CoroutineScope,
    private val haptics: Haptics,
    private val actions: MediaActions,
) {
    private class Found(val itemId: Long, val modified: Long, val page: TextPage)

    private var found by mutableStateOf<Found?>(null)

    /** Elemento su cui si sta selezionando; null = selezione non attiva. */
    var item by mutableStateOf<MediaItem?>(null)
        private set
    val active: Boolean get() = item != null

    /** Il testo mostrato mentre la selezione è attiva. */
    var page by mutableStateOf<TextPage?>(null)
        private set
    var selection by mutableStateOf<TextRange?>(null)
        private set

    /** Il dito sta cambiando la selezione: le azioni si nascondono per non coprire il testo. */
    var dragging by mutableStateOf(false)
        private set

    /** Lettura chiesta dal menu, ancora in corso. */
    var searching by mutableStateOf(false)
        private set

    /** 0 = foto normale, 1 = righe di testo in evidenza. */
    val reveal = Animatable(0f)

    private var job: Job? = null
    private var closing = false
    /** Aperto apposta (pulsante o menu): toccare fuori dal testo la prima volta toglie solo la selezione. */
    private var pinned = false
    /** Parola da cui è partita la pressione prolungata. */
    private var anchorWord: TextRange? = null
    /** Estremo che resta fermo mentre si trascina l'altro. */
    private var fixed = 0

    // ---------------------------------------------------------------- Lettura

    private fun known(target: MediaItem): TextPage? = found
        ?.takeIf { it.itemId == target.id && it.modified == target.dateModified && !(target.isVideo && player.isPlaying) }
        ?.page

    fun available(target: MediaItem): Boolean = known(target)?.isNotable == true

    /** Il fotogramma è cambiato: il testo trovato prima non vale più. */
    fun forget() {
        found = null
    }

    /** Ricerca silenziosa: se non trova nulla o fallisce, semplicemente il pulsante non compare. */
    suspend fun scan(target: MediaItem) {
        read(target)
    }

    private suspend fun read(target: MediaItem): TextPage? {
        known(target)?.let { return it }
        return try {
            val result = if (target.isVideo) reader.frame(player.captureFrame() ?: return null) else reader.photo(target)
            found = Found(target.id, target.dateModified, result)
            result
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        } catch (_: OutOfMemoryError) {
            null
        }
    }

    // ---------------------------------------------------------------- Ingresso e uscita

    /** Pressione prolungata: se sotto il dito c'è del testo già letto seleziona la parola. */
    fun selectAt(target: MediaItem, point: Offset): Boolean {
        if (active) return false
        val known = known(target) ?: return false
        val at = known.toPixels(point)
        if (known.lineAt(at) == null) return false
        enter(target, known, pinned = false)
        selectWord(point)
        return true
    }

    /** Come [selectAt], ma se serve prima legge il testo. */
    suspend fun readAndSelectAt(target: MediaItem, point: Offset): Boolean {
        read(target)
        return selectAt(target, point)
    }

    /** Dal pulsante o dal menu: mostra tutto il testo, senza selezionare nulla. */
    fun open(target: MediaItem) {
        if (active || searching) return
        val wasPlaying = target.isVideo && player.isPlaying
        if (wasPlaying) player.pause()
        job?.cancel()
        job = scope.launch {
            searching = true
            val read = try {
                // Dopo la pausa può arrivare ancora un fotogramma: si legge quello che resta a schermo.
                if (wasPlaying) {
                    delay(80)
                    forget()
                }
                read(target)
            } finally {
                searching = false
            }
            if (read == null || read.lines.isEmpty()) {
                haptics.reject()
                actions.notify("Nessun testo trovato in questa ${if (target.isVideo) "scena" else "foto"}")
                if (wasPlaying) player.play()
            } else {
                haptics.confirm()
                enter(target, read, pinned = true)
            }
        }
    }

    private fun enter(target: MediaItem, text: TextPage, pinned: Boolean) {
        item = target
        page = text
        selection = null
        closing = false
        this.pinned = pinned
        scope.launch { reveal.animateTo(1f, spring(dampingRatio = 0.8f, stiffness = 420f)) }
    }

    fun close() {
        if (!active || closing) return
        closing = true
        selection = null
        haptics.gestureEnd()
        scope.launch {
            reveal.animateTo(0f, spring(dampingRatio = 1f, stiffness = 900f))
            reset()
        }
    }

    /** Chiusura immediata, senza animazione: la pagina sotto è cambiata. */
    fun cancel() {
        job?.cancel()
        if (active) scope.launch {
            reveal.snapTo(0f)
            reset()
        }
    }

    private fun reset() {
        item = null
        page = null
        selection = null
        dragging = false
        anchorWord = null
        closing = false
    }

    // ---------------------------------------------------------------- Selezione

    private fun TextPage.toPixels(point: Offset) = Offset(point.x * width, point.y * height)

    fun isOnText(point: Offset): Boolean = page?.let { it.lineAt(it.toPixels(point)) } != null

    fun tap(point: Offset) {
        if (closing) return
        when {
            isOnText(point) -> selectWord(point)
            selection != null && pinned -> {
                haptics.toggleOff()
                selection = null
            }
            else -> close()
        }
    }

    fun selectWord(point: Offset) {
        val p = page ?: return
        val word = p.wordAt(p.toPixels(point)) ?: return
        anchorWord = word
        selection = word
        haptics.longPress()
    }

    /** Dopo la pressione prolungata, senza staccare il dito: allarga la selezione una parola alla volta. */
    fun extendWords(point: Offset) {
        val p = page ?: return
        val anchor = anchorWord ?: return
        val word = p.wordAt(p.toPixels(point)) ?: return
        update(TextRange(minOf(anchor.min, word.min), maxOf(anchor.max, word.max)))
    }

    /** Trascinamento libero cominciato sul testo. */
    fun beginAt(point: Offset) {
        val p = page ?: return
        fixed = p.caretAt(p.toPixels(point))
        haptics.gestureStart()
    }

    /** Trascinamento di una maniglia: l'altro estremo resta fermo. */
    fun beginHandle(start: Boolean) {
        val s = selection ?: return
        fixed = if (start) s.max else s.min
        dragging = true
        haptics.gestureStart()
    }

    fun dragTo(point: Offset) {
        val p = page ?: return
        val caret = p.caretAt(p.toPixels(point))
        update(TextRange(minOf(fixed, caret), maxOf(fixed, caret)))
    }

    private fun update(next: TextRange) {
        val p = page ?: return
        if (closing || next == selection || p.text.substring(next.min, next.max).isBlank()) return
        dragging = true
        selection = next
        haptics.textMove()
    }

    fun endDrag() {
        dragging = false
    }

    val allSelected: Boolean get() = page?.let { selection == TextRange(0, it.text.length) } == true

    fun selectAll() {
        val p = page ?: return
        if (closing) return
        haptics.toggleOn()
        selection = TextRange(0, p.text.length)
    }

    // ---------------------------------------------------------------- Azioni

    private fun selectedText(): String? {
        val s = selection ?: return null
        return page?.text?.substring(s.min, s.max)?.trim()?.takeIf { it.isNotEmpty() }
    }

    fun copy() {
        actions.copyText(selectedText() ?: return)
        haptics.confirm()
        close()
    }

    fun share() {
        actions.shareText(selectedText() ?: return)
    }

    fun searchWeb() {
        actions.searchText(selectedText() ?: return)
    }
}
