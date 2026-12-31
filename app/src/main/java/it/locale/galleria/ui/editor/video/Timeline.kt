package it.locale.galleria.ui.editor.video

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.animateDecay
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

/** Miniature del video sorgente a intervalli regolari, caricate in modo progressivo (prima rade, poi fitte). */
@Stable
class FrameStrip(val durationMs: Long) {
    val count: Int = (durationMs / 500L).toInt().coerceIn(8, 120)
    val stepMs: Float = durationMs.toFloat() / count
    val frames = mutableStateListOf<ImageBitmap?>().apply { repeat(count) { add(null) } }
    var aspect by mutableFloatStateOf(16f / 9f)

    /** Miniatura più vicina all'istante richiesto tra quelle già pronte. */
    fun frameAt(sourceMs: Float): ImageBitmap? {
        val i = (sourceMs / stepMs).toInt().coerceIn(0, count - 1)
        frames[i]?.let { return it }
        for (d in 1..12) {
            frames.getOrNull(i - d)?.let { return it }
            frames.getOrNull(i + d)?.let { return it }
        }
        return null
    }

    suspend fun load(context: Context, uri: Uri) = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            val order = buildList {
                var stride = 16
                val seen = HashSet<Int>()
                while (stride >= 1) {
                    for (i in 0 until count step stride) if (seen.add(i)) add(i)
                    stride /= 2
                }
            }
            for (i in order) {
                ensureActive()
                val us = ((i + 0.5f) * stepMs * 1000).toLong()
                val probe = retriever.getScaledFrameAtTime(us, MediaMetadataRetriever.OPTION_CLOSEST_SYNC, 256, 256) ?: continue
                val bmp = probe.asImageBitmap()
                withContext(Dispatchers.Main) {
                    if (probe.height > 0) aspect = probe.width.toFloat() / probe.height
                    frames[i] = bmp
                }
            }
        } catch (_: Exception) {
        } finally {
            retriever.release()
        }
    }
}

@Composable
fun rememberFrameStrip(uri: Uri, durationMs: Long): FrameStrip {
    val context = LocalContext.current
    val strip = remember(uri, durationMs) { FrameStrip(durationMs.coerceAtLeast(1L)) }
    LaunchedEffect(strip) { strip.load(context, uri) }
    return strip
}

private enum class TimelineMode { None, Scroll, Zoom, Trim }

/**
 * Timeline con testina fissa al centro: si scorre per spostarsi nel tempo, si pizzica per
 * ingrandire, si tocca una clip per selezionarla e se ne trascinano le maniglie per ritagliarla.
 */
@Composable
fun Timeline(state: VideoEditorState, strip: FrameStrip, modifier: Modifier = Modifier) {
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme
    val measurer = rememberTextMeasurer()
    val labelStyle = TextStyle(color = colors.onSurfaceVariant, fontSize = 11.sp)
    val flingRef = remember { java.util.concurrent.atomic.AtomicReference<Job?>(null) }

    Canvas(
        modifier
            .fillMaxWidth()
            .height(116.dp)
            .onSizeChanged { state.setViewport(it.width.toFloat()) }
            .pointerInput(Unit) {
                val handleTouch = 26.dp.toPx()
                val stripTop = 30.dp.toPx()
                val stripBottom = stripTop + 64.dp.toPx()
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    flingRef.getAndSet(null)?.let {
                        it.cancel()
                        state.endScrub()
                    }
                    val cx = size.width / 2f
                    val px = state.pxPerMs.coerceAtLeast(1e-6f)
                    val e = state.edit
                    // Maniglie della clip selezionata (stanno appena fuori dai suoi bordi).
                    var trimStart: Boolean? = null
                    state.selectedIndex?.let { i ->
                        val x0 = cx + (e.outStart(i) - state.positionMs) * px
                        val x1 = x0 + e.clips[i].length * px
                        val inBand = down.position.y in (stripTop - 12.dp.toPx())..(stripBottom + 12.dp.toPx())
                        if (inBand) {
                            when {
                                abs(down.position.x - (x0 - 8.dp.toPx())) < handleTouch -> trimStart = true
                                abs(down.position.x - (x1 + 8.dp.toPx())) < handleTouch -> trimStart = false
                            }
                        }
                        if (trimStart != null) state.beginTrim(e.clips[i].id, trimStart)
                    }
                    var mode = if (trimStart != null) TimelineMode.Trim else TimelineMode.None
                    var moved = 0f
                    val tracker = VelocityTracker()
                    tracker.addPosition(down.uptimeMillis, down.position)
                    while (true) {
                        val event = awaitPointerEvent()
                        val pressed = event.changes.count { it.pressed }
                        if (pressed == 0) break
                        event.changes.firstOrNull { it.pressed }?.let { tracker.addPosition(it.uptimeMillis, it.position) }
                        val pan = event.calculatePan()
                        if (pressed >= 2 && mode != TimelineMode.Trim) {
                            if (mode == TimelineMode.Scroll) state.endScrub()
                            mode = TimelineMode.Zoom
                        }
                        when (mode) {
                            TimelineMode.None -> {
                                moved += pan.x
                                if (abs(moved) > viewConfiguration.touchSlop) {
                                    mode = TimelineMode.Scroll
                                    state.beginScrub()
                                }
                            }
                            TimelineMode.Scroll -> state.scrubTo(state.positionMs - pan.x / state.pxPerMs)
                            TimelineMode.Zoom -> {
                                val z = event.calculateZoom()
                                if (z != 1f) state.zoomBy(z)
                            }
                            TimelineMode.Trim -> state.trimBy(pan.x / state.pxPerMs)
                        }
                        if (mode != TimelineMode.None) event.changes.forEach { it.consume() }
                    }
                    when (mode) {
                        TimelineMode.None -> {
                            // Tocco: seleziona la clip sotto il dito (o deseleziona).
                            val t = state.positionMs + (down.position.x - cx) / px
                            val inStrip = down.position.y in stripTop..stripBottom
                            val hit = if (inStrip && t >= 0 && t <= e.duration) e.clips[e.locate(t.toLong()).first].id else null
                            state.select(if (hit == state.selectedId) null else hit)
                        }
                        TimelineMode.Scroll -> {
                            val v = runCatching { tracker.calculateVelocity().x }.getOrDefault(0f)
                            flingRef.set(scope.launch {
                                try {
                                    var stop = false
                                    AnimationState(state.positionMs, -v / state.pxPerMs)
                                        .animateDecay(exponentialDecay(frictionMultiplier = 1.6f)) {
                                            if (!stop) {
                                                state.scrubTo(value)
                                                if (value <= 0f || value >= state.edit.duration) {
                                                    stop = true
                                                    cancelAnimation()
                                                }
                                            }
                                        }
                                } finally {
                                    // Se un nuovo tocco ha interrotto il lancio, ci ha già pensato lui.
                                    if (flingRef.compareAndSet(coroutineContext[Job], null)) state.endScrub()
                                }
                            })
                        }
                        TimelineMode.Trim -> state.endTrim()
                        TimelineMode.Zoom -> Unit
                    }
                }
            },
    ) {
        val e = state.edit
        val px = state.pxPerMs.coerceAtLeast(1e-6f)
        val cx = size.width / 2f
        val pos = state.positionMs
        val stripTop = 30.dp.toPx()
        val stripH = 64.dp.toPx()
        val radius = 12.dp.toPx()
        val gap = 1.5.dp.toPx()
        val handleW = 16.dp.toPx()

        // Righello del tempo con etichette adattive allo zoom.
        val minLabelPx = 72.dp.toPx()
        val interval = listOf(500L, 1000L, 2000L, 5000L, 10_000L, 15_000L, 30_000L, 60_000L, 120_000L, 300_000L, 600_000L)
            .firstOrNull { it * px >= minLabelPx } ?: 600_000L
        val firstTick = floor((pos - cx / px) / interval).toLong().coerceAtLeast(0L)
        val lastTick = ceil((pos + cx / px) / interval).toLong()
        for (k in firstTick..lastTick) {
            val t = k * interval
            if (t > e.duration) break
            val x = cx + (t - pos) * px
            drawCircle(colors.onSurfaceVariant.copy(alpha = 0.6f), 1.5.dp.toPx(), Offset(x, 22.dp.toPx()))
            val half = x + interval / 2f * px
            if (t + interval / 2 <= e.duration) {
                drawCircle(colors.onSurfaceVariant.copy(alpha = 0.3f), 1.dp.toPx(), Offset(half, 22.dp.toPx()))
            }
            val label = formatShort(t)
            val layout = measurer.measure(label, labelStyle)
            drawText(layout, topLeft = Offset(x - layout.size.width / 2f, 2.dp.toPx()))
        }

        // Clip con le miniature, ancorate al tempo sorgente (non "scivolano" mentre si ritaglia).
        val selected = state.selectedIndex
        val tileW = stripH * strip.aspect
        var outT = 0L
        e.clips.forEachIndexed { i, clip ->
            val x0 = cx + (outT - pos) * px
            val x1 = x0 + clip.length * px
            outT += clip.length
            if (x1 < -handleW || x0 > size.width + handleW) return@forEachIndexed
            val rect = RoundRect(x0 + gap, stripTop, x1 - gap, stripTop + stripH, CornerRadius(radius))
            val path = Path().apply { addRoundRect(rect) }
            val dim = selected != null && selected != i
            clipPath(path) {
                drawRect(colors.surfaceContainerHighest, Offset(x0, stripTop), Size(x1 - x0, stripH))
                val tileMs = tileW / px
                val visStart = clip.start + ((maxOf(x0, 0f) - x0) / px)
                val visEnd = clip.start + ((minOf(x1, size.width) - x0) / px)
                val kStart = floor(visStart / tileMs).toLong()
                val kEnd = ceil(visEnd / tileMs).toLong()
                for (k in kStart..kEnd) {
                    val tx = x0 + (k * tileMs - clip.start) * px
                    val frame = strip.frameAt((k + 0.5f) * tileMs) ?: continue
                    drawImage(
                        frame,
                        dstOffset = IntOffset(tx.roundToInt(), stripTop.roundToInt()),
                        dstSize = IntSize(ceil(tileW).toInt() + 1, stripH.roundToInt()),
                        alpha = if (dim) 0.45f else 1f,
                    )
                }
            }
            if (selected == i) {
                val accent = colors.primary
                drawRoundRect(
                    accent,
                    topLeft = Offset(x0 + gap, stripTop),
                    size = Size(x1 - x0 - gap * 2, stripH),
                    cornerRadius = CornerRadius(radius),
                    style = Stroke(3.dp.toPx()),
                )
                // Maniglie a pillola, con "grip" centrale.
                for (left in listOf(true, false)) {
                    val hx = if (left) x0 + gap - handleW else x1 - gap
                    drawRoundRect(
                        accent,
                        topLeft = Offset(hx, stripTop - 4.dp.toPx()),
                        size = Size(handleW, stripH + 8.dp.toPx()),
                        cornerRadius = CornerRadius(handleW / 2f),
                    )
                    val gx = hx + handleW / 2f
                    drawLine(
                        colors.onPrimary,
                        Offset(gx, stripTop + stripH * 0.3f),
                        Offset(gx, stripTop + stripH * 0.7f),
                        strokeWidth = 2.5.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
            }
        }

        // Impulso nel punto dell'ultimo taglio.
        val pulse = state.cutPulse.value
        if (pulse > 0f) {
            val x = cx + (state.cutPulseAt - pos) * px
            drawCircle(
                colors.tertiary.copy(alpha = pulse * 0.6f),
                radius = 10.dp.toPx() + (1f - pulse) * 28.dp.toPx(),
                center = Offset(x, stripTop + stripH / 2f),
            )
        }

        // Testina.
        val headTop = 24.dp.toPx()
        val headBottom = stripTop + stripH + 10.dp.toPx()
        drawLine(Color.White, Offset(cx, headTop), Offset(cx, headBottom), strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
        drawCircle(Color.White, 5.dp.toPx(), Offset(cx, headTop))
    }
}

fun formatShort(ms: Long): String {
    val s = ms / 1000
    return if (ms % 1000 != 0L && s < 60) "%d:%02d.%d".format(s / 60, s % 60, (ms % 1000) / 100) else "%d:%02d".format(s / 60, s % 60)
}

/** Tempo con i decimi: "1:05.3". */
fun formatPrecise(ms: Long): String {
    val v = ms.coerceAtLeast(0)
    val s = v / 1000
    return "%d:%02d.%d".format(s / 60, s % 60, (v % 1000) / 100)
}
