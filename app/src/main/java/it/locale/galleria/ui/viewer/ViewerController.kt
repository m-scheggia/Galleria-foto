package it.locale.galleria.ui.viewer

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.util.lerp
import it.locale.galleria.data.MediaItem
import it.locale.galleria.ui.Haptics
import it.locale.galleria.ui.common.CropShape
import it.locale.galleria.ui.grid.GridHost
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.max

enum class ViewerMode { Library, Trash, External }

@Immutable
class ViewerRequest(
    val items: State<List<MediaItem>>,
    val startIndex: Int,
    val host: GridHost?,
    val mode: ViewerMode = ViewerMode.Library,
)

/**
 * Coordina transizione d'apertura/chiusura (container transform dalla miniatura),
 * trascina-per-chiudere, swipe verso l'alto per i dettagli e interfaccia.
 */
@Stable
class ViewerController(
    val request: ViewerRequest,
    private val scope: CoroutineScope,
    private val haptics: Haptics,
    private val onClosed: () -> Unit,
) {
    /**
     * 0 = sulla miniatura nella griglia, 1 = a schermo intero.
     * Soglia fine: con quella predefinita (0.01) la molla si fermava a ~1% dall'arrivo e poi
     * saltava di colpo al valore finale, ben visibile su un'immagine a tutto schermo.
     */
    val progress = Animatable(0f, visibilityThreshold = 0.0005f)

    /** Vero quando la transizione d'apertura è del tutto ferma (rimbalzo compreso). */
    val fullyOpen: Boolean get() = !closing && !progress.isRunning && progress.value >= 0.999f
    var fromRect by mutableStateOf<Rect?>(null)
        private set
    var dismissOffset by mutableStateOf(Offset.Zero)
        private set
    var backProgress by mutableFloatStateOf(0f)
    var chromeVisible by mutableStateOf(true)
    var closing by mutableStateOf(false)
        private set
    var showInfo by mutableStateOf(false)
    var dragging by mutableStateOf(false)
        private set
    var currentIndex by mutableIntStateOf(request.startIndex)
    var currentZoom by mutableStateOf<ZoomState?>(null)
    var viewHeight = 1f
    var viewWidth = 1f
    var thumbCornerPx = 0f

    private var dismissJob: Job? = null
    private var overThreshold = false

    private val threshold: Float get() = viewHeight * 0.11f

    val dismissFraction: Float get() = (dismissOffset.y / (viewHeight * 0.5f)).coerceIn(0f, 1f)

    private val dismissScale: Float
        get() = (1f - dismissFraction * 0.45f) * (1f - backProgress * 0.12f)

    val backgroundAlpha: Float
        get() = progress.value.coerceIn(0f, 1f) *
            (1f - dismissFraction * 1.5f).coerceIn(0f, 1f) *
            (1f - backProgress * 0.35f)

    /** Comparsa dei comandi durante l'apertura: 0 finché l'immagine è piccola, 1 poco prima dell'arrivo. */
    val chromeReveal: Float get() = ((progress.value - 0.4f) / 0.55f).coerceIn(0f, 1f)

    val gesturesEnabled: Boolean get() = !closing && progress.value >= 0.999f && cutout?.active != true && text?.active != true

    /** Scontorno del soggetto: finché è attivo la pagina non risponde ai propri gesti. */
    var cutout: CutoutController? = null

    /** Selezione del testo: come lo scontorno, mentre è attiva gestisce lei i gesti. */
    var text: TextController? = null

    /** Pressione prolungata: sul testo lo seleziona, altrove solleva il soggetto. [point] è in frazioni dell'immagine. */
    fun longPress(item: MediaItem, point: Offset, touch: Offset) {
        if (text?.selectAt(item, point) == true) return
        cutout?.start(item, point, touch) { text?.readAndSelectAt(item, point) == true }
    }

    /** Un gesto (zoom, trascinamento) è in corso: la pressione prolungata non deve intromettersi. */
    var gestureRunning = false

    fun currentItem(): MediaItem? = request.items.value.getOrNull(currentIndex)

    fun toggleChrome() {
        chromeVisible = !chromeVisible
    }

    fun open(spec: AnimationSpec<Float>) {
        scope.launch {
            val first = request.items.value.getOrNull(request.startIndex)
            val host = request.host
            fromRect = first?.let { host?.boundsOf(it.id) }
            thumbCornerPx = host?.cornerPx ?: 0f
            if (fromRect != null) host?.hiddenId = first?.id
            // Il primo fotogramma costruisce tutta la schermata (comandi e lettore compresi) ed è il più
            // lento: il movimento parte da quello dopo, così non ne salta l'inizio.
            withFrameNanos { }
            progress.animateTo(1f, spec)
        }
    }

    fun close() {
        if (closing) return
        closing = true
        chromeVisible = false
        showInfo = false
        dismissJob?.cancel()
        scope.launch {
            val item = currentItem()
            val host = request.host
            if (item != null && host != null) {
                runCatching { host.ensureVisible(item.id) }
                withFrameNanos { }
                withFrameNanos { }
                fromRect = host.boundsOf(item.id)
                host.hiddenId = if (fromRect != null) item.id else null
            } else {
                fromRect = null
            }
            progress.animateTo(0f, spring(dampingRatio = 0.92f, stiffness = 520f))
            host?.hiddenId = null
            onClosed()
        }
    }

    fun cancelBack() {
        scope.launch {
            animate(backProgress, 0f, animationSpec = spring(stiffness = 700f)) { v, _ -> backProgress = v }
        }
    }

    // ----- Trascina in basso per chiudere -----

    fun onDismissDrag(pan: Offset) {
        dismissJob?.cancel()
        dragging = true
        dismissOffset += pan
        val over = dismissOffset.y > threshold
        if (over != overThreshold) {
            overThreshold = over
            if (over) haptics.thresholdActivate() else haptics.thresholdDeactivate()
        }
    }

    fun onDismissEnd(velocityY: Float) {
        dragging = false
        val shouldClose = (dismissOffset.y > threshold && velocityY > -400f) || velocityY > 2400f
        overThreshold = false
        if (shouldClose) close() else springBack()
    }

    // ----- Trascina in alto per i dettagli -----

    fun onInfoDrag(pan: Offset) {
        dismissJob?.cancel()
        dragging = true
        dismissOffset = Offset(dismissOffset.x + pan.x * 0.15f, dismissOffset.y + pan.y * 0.4f)
    }

    fun onInfoEnd(velocityY: Float) {
        dragging = false
        if (dismissOffset.y < -viewHeight * 0.035f || velocityY < -1600f) {
            haptics.click()
            showInfo = true
        }
        springBack()
    }

    private fun springBack() {
        dismissJob = scope.launch {
            animate(
                typeConverter = Offset.VectorConverter,
                initialValue = dismissOffset,
                targetValue = Offset.Zero,
                animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
            ) { v, _ -> dismissOffset = v }
        }
    }

    /**
     * Applica al layer dell'immagine (dimensionato al "fit" e centrato) la trasformazione combinata:
     * zoom dell'utente, trascinamento e, durante la transizione, il ritaglio che interpola tra
     * il riquadro quadrato della miniatura e l'immagine intera.
     */
    fun applyTransform(scope: GraphicsLayerScope, isCurrent: Boolean, fitRect: Rect, zoom: ZoomState) = with(scope) {
        val p = if (isCurrent) progress.value else 1f
        val zs = if (isCurrent) lerp(1f, zoom.scale, p.coerceIn(0f, 1f)) else zoom.scale
        val zo = if (isCurrent) zoom.offset * p.coerceIn(0f, 1f) else zoom.offset
        val ds = if (isCurrent) dismissScale else 1f
        val doff = if (isCurrent) dismissOffset else Offset.Zero

        val targetCenter = fitRect.center + zo + doff
        val tw = fitRect.width * zs * ds
        val th = fitRect.height * zs * ds
        val target = Rect(targetCenter.x - tw / 2f, targetCenter.y - th / 2f, targetCenter.x + tw / 2f, targetCenter.y + th / 2f)
        val from = if (isCurrent) fromRect else null

        if (from == null) {
            val s = lerp(0.88f, 1f, p)
            val k = zs * ds * s
            scaleX = k
            scaleY = k
            translationX = targetCenter.x - fitRect.center.x
            translationY = targetCenter.y - fitRect.center.y
            alpha = p.coerceIn(0f, 1f)
            clip = false
        } else {
            val r = lerp(from, target, p)
            // Scala interpolata direttamente e non ricavata da r: oltre l'arrivo (p > 1, il rimbalzo) il lato
            // che comanda si scambiava e la velocità cambiava di colpo, con uno scatto ben visibile.
            val fromScale = max(from.width / fitRect.width, from.height / fitRect.height)
            val imgScale = lerp(fromScale, zs * ds, p).coerceAtLeast(0.0001f)
            scaleX = imgScale
            scaleY = imgScale
            translationX = r.center.x - fitRect.center.x
            translationY = r.center.y - fitRect.center.y
            alpha = 1f
            if (p < 1f) {
                val lw = r.width / imgScale
                val lh = r.height / imgScale
                val corner = lerp(thumbCornerPx, 0f, p.coerceIn(0f, 1f)) / imgScale
                shape = CropShape(
                    Rect(
                        Offset((fitRect.width - lw) / 2f, (fitRect.height - lh) / 2f),
                        androidx.compose.ui.geometry.Size(lw, lh),
                    ),
                    corner,
                )
                clip = true
            } else {
                clip = false
            }
        }
    }
}
