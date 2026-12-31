package it.locale.galleria.ui.viewer

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import it.locale.galleria.data.CutoutFile
import it.locale.galleria.data.CutoutFrame
import it.locale.galleria.data.CutoutSubject
import it.locale.galleria.data.CutoutUnavailable
import it.locale.galleria.data.MediaItem
import it.locale.galleria.data.StickerMaker
import it.locale.galleria.data.StickerStyle
import it.locale.galleria.data.SubjectCutter
import it.locale.galleria.ui.Haptics
import it.locale.galleria.ui.MediaActions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Ritaglio sollevato: immagine, contorno e posizione (in pixel di [CutoutFrame.work]). */
class CutoutPiece(val bitmap: Bitmap, val image: ImageBitmap, val contour: ImageBitmap, val contourPx: Int, val rect: Rect)

enum class CutoutAction { Copy, Save, Share }

/**
 * Scontorno dei soggetti nel visualizzatore: pressione prolungata → il soggetto si solleva e
 * si può copiare, salvare in PNG, condividere o trasformare in sticker. Vale per le foto e per
 * il fotogramma mostrato da un video.
 */
@Stable
class CutoutController(
    private val context: Context,
    private val cutter: SubjectCutter,
    private val player: VideoPlayerState,
    private val scope: CoroutineScope,
    private val haptics: Haptics,
    private val actions: MediaActions,
) {
    private class Analysis(val itemId: Long, val modified: Long, val frame: CutoutFrame, val subjects: List<CutoutSubject>)

    /** Elemento su cui si sta lavorando; null = scontorno non attivo. */
    var item by mutableStateOf<MediaItem?>(null)
        private set
    val active: Boolean get() = item != null

    /** Dove il dito ha premuto (coordinate della pagina), finché si cercano i soggetti. */
    var searchingAt by mutableStateOf<Offset?>(null)
        private set

    /** Scaricamento del modello al primo utilizzo: null se non serve, negativo se appena iniziato. */
    var download by mutableStateOf<Float?>(null)
        private set

    private var analysis by mutableStateOf<Analysis?>(null)
    val frame: CutoutFrame? get() = analysis?.frame
    val subjects: List<CutoutSubject> get() = analysis?.subjects.orEmpty()

    var selected by mutableStateOf<List<CutoutSubject>>(emptyList())
        private set
    var piece by mutableStateOf<CutoutPiece?>(null)
        private set

    /** Azione in corso (salvataggio, copia…): il suo pulsante mostra l'attesa. */
    var running by mutableStateOf<CutoutAction?>(null)
        private set
    var stickerOpen by mutableStateOf(false)

    /** 0 = appoggiato alla foto, 1 = sollevato. */
    val lift = Animatable(0f)
    /** Piccolo rimbalzo quando cambia la selezione. */
    var pulse by mutableFloatStateOf(0f)
        private set

    private var job: Job? = null
    private var closing = false
    /** L'ultima foto analizzata: ripremere sulla stessa è immediato. */
    private var cache: Analysis? = null

    /**
     * [point] è in frazioni dell'immagine (0..1); null = il soggetto più grande. [touch] è in pixel della pagina.
     * [claimed] viene chiesto prima di cercare i soggetti: se risponde sì (sotto il dito c'è del testo) lo scontorno si ritira.
     */
    fun start(target: MediaItem, point: Offset?, touch: Offset, claimed: suspend () -> Boolean = { false }) {
        if (active) return
        item = target
        searchingAt = touch
        closing = false
        haptics.gestureStart()
        val wasPlaying = target.isVideo && player.isPlaying
        if (wasPlaying) player.pause()
        job = scope.launch {
            // Dopo la pausa può arrivare ancora un fotogramma: si prende quello che resta a schermo.
            if (wasPlaying) delay(80)
            if (claimed()) {
                reset()
                return@launch
            }
            val error = try {
                val found = analyze(target)
                val hit = pick(found, point)
                if (hit == null) {
                    if (found.subjects.isEmpty()) {
                        "Nessun soggetto trovato in questa ${if (target.isVideo) "scena" else "foto"}"
                    } else {
                        "Nessun soggetto qui: tieni premuto su una persona, un animale o un oggetto"
                    }
                } else {
                    val first = render(found.frame, listOf(hit))
                    analysis = found
                    selected = listOf(hit)
                    piece = first
                    searchingAt = null
                    haptics.longPress()
                    null
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: CutoutUnavailable) {
                e.message
            } catch (_: Exception) {
                "Impossibile scontornare questa immagine"
            } catch (_: OutOfMemoryError) {
                "Memoria insufficiente per scontornare questa immagine"
            }
            download = null
            if (error == null) {
                lift.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 380f))
            } else {
                haptics.reject()
                actions.notify(error)
                reset()
                if (wasPlaying) player.play()
            }
        }
    }

    private suspend fun analyze(target: MediaItem): Analysis {
        if (!target.isVideo) {
            cache?.takeIf { it.itemId == target.id && it.modified == target.dateModified }?.let { return it }
        }
        val frame = if (target.isVideo) {
            cutter.videoFrame(player.captureFrame() ?: throw CutoutUnavailable("Il fotogramma non è ancora pronto"))
        } else {
            cutter.photoFrame(target)
        }
        val subjects = cutter.findSubjects(frame) { download = it }
        return Analysis(target.id, target.dateModified, frame, subjects).also { if (!target.isVideo) cache = it }
    }

    private fun pick(a: Analysis, point: Offset?): CutoutSubject? {
        if (point == null) return a.subjects.maxByOrNull { it.area }
        val w = a.frame.work.width
        val h = a.frame.work.height
        val radius = (minOf(w, h) * TOUCH_TOLERANCE).toInt()
        return a.subjects
            .mapNotNull { s -> s.distanceTo((point.x * w).toInt(), (point.y * h).toInt(), radius)?.let { s to it } }
            // A parità di distanza vince il più piccolo: di solito è quello in primo piano.
            .minWithOrNull(compareBy({ it.second }, { it.first.area }))?.first
    }

    private suspend fun render(frame: CutoutFrame, subjects: List<CutoutSubject>): CutoutPiece {
        val bitmap = cutter.preview(frame, subjects)
        return withContext(Dispatchers.Default) {
            val px = (maxOf(frame.work.width, frame.work.height) * 0.004f).toInt().coerceAtLeast(2)
            val b = SubjectCutter.bounds(subjects)
            CutoutPiece(
                bitmap = bitmap,
                image = bitmap.asImageBitmap(),
                contour = SubjectCutter.silhouette(bitmap, px).asImageBitmap(),
                contourPx = px,
                rect = Rect(b.left.toFloat(), b.top.toFloat(), b.right.toFloat(), b.bottom.toFloat()),
            )
        }
    }

    /** Tocco mentre un soggetto è sollevato: su un altro lo aggiunge o toglie, sullo sfondo chiude. */
    fun tap(point: Offset) {
        if (searchingAt != null) return close()
        val a = analysis ?: return
        if (closing || running != null) return
        val hit = pick(a, point) ?: return close()
        select(if (hit !in selected) selected + hit else (selected - hit).ifEmpty { return })
    }

    fun selectAll() = select(subjects)

    private fun select(next: List<CutoutSubject>) {
        val a = analysis ?: return
        if (next.size > selected.size) haptics.toggleOn() else haptics.toggleOff()
        selected = next
        job?.cancel()
        job = scope.launch {
            lift.snapTo(1f)
            piece = render(a.frame, next)
            Animatable(1f).animateTo(0f, spring(dampingRatio = 0.4f, stiffness = 500f)) { pulse = value }
        }
    }

    fun run(action: CutoutAction) {
        val a = analysis ?: return
        val name = item?.name.orEmpty()
        val chosen = selected
        perform(action, CutoutFile.Png, name) { cutter.full(a.frame, chosen) }
    }

    fun runSticker(action: CutoutAction, style: StickerStyle) {
        val source = piece?.bitmap ?: return
        perform(action, CutoutFile.Sticker, item?.name.orEmpty()) {
            withContext(Dispatchers.Default) { StickerMaker.render(source, style) }
        }
    }

    private fun perform(action: CutoutAction, file: CutoutFile, name: String, bitmap: suspend () -> Bitmap) {
        if (running != null || closing) return
        running = action
        scope.launch {
            val what = if (file == CutoutFile.Sticker) "Sticker" else "Ritaglio"
            try {
                val ready = bitmap()
                val uri = withContext(Dispatchers.IO) {
                    if (action == CutoutAction.Save) file.save(context, ready, name) else file.temporary(context, ready)
                }
                haptics.confirm()
                stickerOpen = false
                when (action) {
                    CutoutAction.Save -> actions.notify("$what salvato in «${file.folder.trimEnd('/').substringAfterLast('/')}»")
                    CutoutAction.Copy -> actions.copyFile(uri, what)
                    CutoutAction.Share -> actions.shareFile(uri, file.mime)
                }
                running = null
                if (action != CutoutAction.Share) close()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                stickerOpen = false
                haptics.reject()
                actions.notify("$what non riuscito")
            } catch (_: OutOfMemoryError) {
                stickerOpen = false
                haptics.reject()
                actions.notify("Memoria insufficiente")
            } finally {
                running = null
            }
        }
    }

    fun close() {
        if (!active || closing) return
        closing = true
        job?.cancel()
        job = scope.launch {
            if (piece != null) {
                haptics.gestureEnd()
                lift.animateTo(0f, spring(dampingRatio = 1f, stiffness = 900f))
            }
            reset()
        }
    }

    /** Chiusura immediata, senza animazione: la pagina sotto è cambiata. */
    fun cancel() {
        if (!active) return
        job?.cancel()
        scope.launch { reset() }
    }

    private suspend fun reset() {
        stickerOpen = false
        searchingAt = null
        download = null
        piece = null
        selected = emptyList()
        analysis = null
        item = null
        pulse = 0f
        closing = false
        lift.snapTo(0f)
    }

    private companion object {
        /** Quanto si può mancare il soggetto col dito, in frazione del lato corto. */
        const val TOUCH_TOLERANCE = 0.04f
    }
}
