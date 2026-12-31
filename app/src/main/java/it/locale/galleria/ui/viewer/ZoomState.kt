package it.locale.galleria.ui.viewer

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.util.lerp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.max

/**
 * Stato di zoom di una pagina. L'offset è espresso rispetto al centro della vista:
 * un punto del contenuto q appare sullo schermo in  centro + q * scale + offset.
 */
@Stable
class ZoomState {
    var scale by mutableFloatStateOf(1f)
        private set
    var offset by mutableStateOf(Offset.Zero)
        private set

    var fitSize: Size = Size.Zero
    var viewSize: Size = Size.Zero

    private var job: Job? = null

    val isZoomed: Boolean get() = scale > 1.02f

    private val fillScale: Float
        get() = if (fitSize.width > 0f && fitSize.height > 0f) {
            max(viewSize.width / fitSize.width, viewSize.height / fitSize.height)
        } else {
            1f
        }

    val maxScale: Float get() = max(5f, fillScale * 2.5f)

    /** Punto della pagina → frazioni (0..1) dell'immagine. */
    fun toContent(page: Offset): Offset {
        val q = (page - Offset(viewSize.width / 2f, viewSize.height / 2f) - offset) / scale
        return Offset(q.x / fitSize.width + 0.5f, q.y / fitSize.height + 0.5f)
    }

    /** Frazioni (0..1) dell'immagine → punto della pagina. */
    fun toPage(content: Offset): Offset = Offset(
        viewSize.width / 2f + offset.x + (content.x - 0.5f) * fitSize.width * scale,
        viewSize.height / 2f + offset.y + (content.y - 0.5f) * fitSize.height * scale,
    )

    fun stop() {
        job?.cancel()
        job = null
    }

    fun reset() {
        stop()
        scale = 1f
        offset = Offset.Zero
    }

    private fun clamp(o: Offset, s: Float, slack: Float = 0f): Offset {
        val mx = max(0f, (fitSize.width * s - viewSize.width) / 2f) + slack
        val my = max(0f, (fitSize.height * s - viewSize.height) / 2f) + slack
        return Offset(o.x.coerceIn(-mx, mx), o.y.coerceIn(-my, my))
    }

    /** Pinch: mantiene fermo il punto sotto il baricentro delle dita. Ritorna true se ha appena toccato lo zoom massimo. */
    fun onTransform(centroidFromCenter: Offset, zoom: Float, pan: Offset): Boolean {
        val old = scale
        val new = (old * zoom).coerceIn(0.6f, maxScale * 1.25f)
        val k = new / old
        offset = clamp(centroidFromCenter - (centroidFromCenter - offset) * k + pan, new, slack = viewSize.minDimension * 0.25f)
        scale = new
        return old < maxScale && new >= maxScale
    }

    fun onPan(pan: Offset) {
        offset = clamp(offset + pan, scale)
    }

    /** Al rilascio: rientra nei limiti con una molla, oppure prosegue con l'inerzia (fling). */
    fun settle(scope: CoroutineScope, velocity: Velocity, spec: AnimationSpec<Float>) {
        stop()
        val targetScale = scale.coerceIn(1f, maxScale)
        val needsFix = targetScale != scale || clamp(offset, scale) != offset
        job = scope.launch {
            if (needsFix) {
                val s0 = scale
                val o0 = offset
                val o1 = if (targetScale <= 1f) Offset.Zero else clamp(o0 * (targetScale / s0), targetScale)
                animate(0f, 1f, animationSpec = spec) { t, _ ->
                    scale = lerp(s0, targetScale, t)
                    offset = lerp(o0, o1, t)
                }
                if (targetScale <= 1f) offset = Offset.Zero
            } else if (scale > 1f && (abs(velocity.x) > 60f || abs(velocity.y) > 60f)) {
                val mx = max(0f, (fitSize.width * scale - viewSize.width) / 2f)
                val my = max(0f, (fitSize.height * scale - viewSize.height) / 2f)
                val ax = Animatable(offset.x).apply { updateBounds(-mx, mx) }
                val ay = Animatable(offset.y).apply { updateBounds(-my, my) }
                val decay = exponentialDecay<Float>(frictionMultiplier = 1.6f)
                coroutineScope {
                    launch { ax.animateDecay(velocity.x, decay) { offset = Offset(value, offset.y) } }
                    launch { ay.animateDecay(velocity.y, decay) { offset = Offset(offset.x, value) } }
                }
            }
        }
    }

    /** Doppio tocco: ingrandisce verso il punto toccato (riempiendo lo schermo) oppure torna a 1x. */
    fun toggle(scope: CoroutineScope, tapFromCenter: Offset, spec: AnimationSpec<Float>) {
        stop()
        val s0 = scale
        val o0 = offset
        val s1: Float
        val o1: Offset
        if (s0 > 1.05f) {
            s1 = 1f
            o1 = Offset.Zero
        } else {
            s1 = (if (fillScale > 1.3f) fillScale else 2.5f).coerceAtMost(maxScale)
            o1 = clamp(tapFromCenter - (tapFromCenter - o0) * (s1 / s0), s1)
        }
        job = scope.launch {
            animate(0f, 1f, animationSpec = spec) { t, _ ->
                scale = lerp(s0, s1, t)
                offset = lerp(o0, o1, t)
            }
        }
    }
}
