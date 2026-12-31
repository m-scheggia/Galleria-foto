package it.locale.galleria.ui.viewer

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsIgnoringVisibility
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.magnifier
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import it.locale.galleria.data.TextLine
import it.locale.galleria.data.TextPage
import it.locale.galleria.ui.Haptics
import it.locale.galleria.ui.LocalHaptics
import kotlinx.coroutines.CoroutineScope
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val HandleRadius = 11.dp
private val HandleTouch = 30.dp

/** Blu di media luminosità: si distingue sia sulla carta bianca sia sulle immagini scure, a differenza dei colori del tema. */
private val Marker = Color(0xFF3B82F6)

/** Porzione di riga da [from] a [to] come rettangolo arrotondato (anche inclinato), nelle misure dell'immagine a schermo. */
private fun TextLine.outline(from: Float, to: Float, k: Float, pad: Float, corner: Float): Path {
    val h = height
    val grow = h * pad
    val at = point(from, 0f)
    return Path().apply {
        addRoundRect(RoundRect(Rect(-grow, -grow, length * (to - from) + grow, h + grow), CornerRadius(h * corner)))
        transform(
            Matrix().apply {
                scale(k, k)
                translate(at.x, at.y)
                rotateZ(degrees)
            },
        )
    }
}

/** Foto attenuata con le righe di testo in luce ed evidenziazione. Va dentro il riquadro dell'immagine, così segue lo zoom. */
@Composable
internal fun TextLayer(text: TextController, modifier: Modifier = Modifier) {
    val page = text.page ?: return
    Box(
        modifier
            .drawWithCache {
                val k = size.width / page.width
                val holes = Path()
                page.lines.forEach { holes.addPath(it.outline(0f, 1f, k, pad = 0.14f, corner = 0.3f)) }
                onDrawBehind {
                    val alpha = 0.55f * text.reveal.value.coerceIn(0f, 1f)
                    clipPath(holes, ClipOp.Difference) { drawRect(Color.Black, alpha = alpha) }
                }
            }
            .drawWithCache {
                val k = size.width / page.width
                val marked = Path()
                text.selection?.let { range ->
                    page.spans(range).forEach { (line, a, b) -> marked.addPath(line.outline(a, b, k, pad = 0.06f, corner = 0.14f)) }
                }
                onDrawBehind { drawPath(marked, Marker, alpha = 0.45f) }
            },
    )
}

/** Una delle due maniglie: punto d'attacco alla base del carattere, inclinazione e centro del pallino, in pixel della pagina. */
private class Handle(val start: Boolean, val tip: Offset, val middle: Offset, val degrees: Float, val center: Offset)

private fun handles(text: TextController, page: TextPage, zoom: ZoomState, radius: Float): List<Handle> {
    val range = text.selection ?: return emptyList()
    fun build(start: Boolean): Handle? {
        val line = page.lineOf(if (start) range.min else range.max - 1) ?: return null
        val u = if (start) line.leftOf(range.min) else line.rightOf(range.max - 1)
        fun toPage(v: Float) = line.point(u, v).let { zoom.toPage(Offset(it.x / page.width, it.y / page.height)) }
        val tip = toPage(1.04f)
        val a = Math.toRadians(line.degrees.toDouble())
        val dx = if (start) -radius else radius
        val center = tip + Offset(
            (dx * cos(a) - radius * sin(a)).toFloat(),
            (dx * sin(a) + radius * cos(a)).toFloat(),
        )
        return Handle(start, tip, toPage(0.5f), line.degrees, center)
    }
    return listOfNotNull(build(true), build(false))
}

/**
 * Tutto ciò che sta sopra la pagina durante la selezione: maniglie, lente, azioni e barra in basso.
 * Riceve anche i gesti: sul testo si seleziona, fuori si sposta la foto, con due dita si ingrandisce.
 */
@Composable
internal fun TextOverlay(text: TextController, zoom: ZoomState) {
    val page = text.page ?: return
    val haptics = LocalHaptics.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val spatial = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    val radius = with(density) { HandleRadius.toPx() }
    // Punto ingrandito dalla lente mentre si trascina: il dito copre proprio il carattere che si sta scegliendo.
    var lens by remember { mutableStateOf(Offset.Unspecified) }

    Box(
        Modifier
            .fillMaxSize()
            .magnifier(sourceCenter = { lens }, zoom = 1.6f)
            .pointerInput(text, page) {
                textGestures(text, page, zoom, haptics, scope, spatial, radius, HandleTouch.toPx()) { lens = it }
            }
            .drawBehind {
                val grown = text.reveal.value.coerceIn(0f, 1.2f)
                for (h in handles(text, page, zoom, radius)) {
                    // Goccia: un cerchio con lo spigolo vivo rivolto verso il carattere.
                    val round = CornerRadius(radius)
                    val x = if (h.start) -radius * 2 else 0f
                    val drop = Path().apply {
                        addRoundRect(
                            RoundRect(
                                Rect(x, 0f, x + radius * 2, radius * 2),
                                topLeft = if (h.start) round else CornerRadius.Zero,
                                topRight = if (h.start) CornerRadius.Zero else round,
                                bottomLeft = round,
                                bottomRight = round,
                            ),
                        )
                    }
                    withTransform({
                        translate(h.tip.x, h.tip.y)
                        rotate(h.degrees, Offset.Zero)
                        scale(grown, grown, Offset.Zero)
                    }) { 
                        drawPath(drop, Marker)
                        drawPath(drop, Color.White, style = Stroke(1.5.dp.toPx()))
                    }
                }
            },
    ) {
        // Vicino ai bordi dello schermo il sistema scambierebbe il trascinamento di una maniglia per il gesto "indietro".
        if (text.selection != null) {
            repeat(2) { i ->
                Box(
                    Modifier
                        .offset {
                            val corner = handles(text, page, zoom, radius).getOrNull(i)?.center ?: Offset.Zero
                            IntOffset((corner.x - HandleTouch.toPx()).roundToInt(), (corner.y - HandleTouch.toPx()).roundToInt())
                        }
                        .size(HandleTouch * 2)
                        .systemGestureExclusion(),
                )
            }
        }

        TextMenu(text, page, zoom)

        AnimatedVisibility(
            visible = text.selection == null && text.reveal.targetValue > 0f,
            enter = fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()) +
                slideInVertically(MaterialTheme.motionScheme.defaultSpatialSpec()) { it / 2 },
            exit = fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()) +
                slideOutVertically(MaterialTheme.motionScheme.fastSpatialSpec()) { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBarsIgnoringVisibility)
                .padding(horizontal = 12.dp, vertical = 16.dp),
        ) {
            Surface(
                shape = MaterialTheme.shapes.extraLargeIncreased,
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                shadowElevation = 6.dp,
            ) {
                Row(Modifier.padding(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { text.close() }, shapes = IconButtonDefaults.shapes()) {
                        Icon(Icons.Rounded.Close, contentDescription = "Chiudi selezione testo")
                    }
                    Text(
                        "Tocca o trascina sul testo",
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .padding(start = 4.dp, end = 12.dp),
                    )
                    Button(onClick = { text.selectAll() }, shapes = ButtonDefaults.shapes()) { Text("Seleziona tutto", maxLines = 1) }
                }
            }
        }
    }
}

@Composable
private fun TextMenu(text: TextController, page: TextPage, zoom: ZoomState) {
    val density = LocalDensity.current
    val top = WindowInsets.statusBarsIgnoringVisibility.getTop(density)
    val bottom = WindowInsets.navigationBarsIgnoringVisibility.getBottom(density)
    val gap = with(density) { 14.dp.roundToPx() }
    val handle = with(density) { HandleRadius.roundToPx() * 2 }
    // Ultima posizione valida: serve all'animazione d'uscita, quando la selezione non c'è già più.
    val last = remember { arrayOf(Rect.Zero) }
    fun area(): Rect {
        val range = text.selection ?: return last[0]
        val corners = page.spans(range).flatMap { (line, a, b) ->
            listOf(line.point(a, 0f), line.point(b, 0f), line.point(a, 1f), line.point(b, 1f))
        }.map { zoom.toPage(Offset(it.x / page.width, it.y / page.height)) }
        if (corners.isEmpty()) return last[0]
        return Rect(corners.minOf { it.x }, corners.minOf { it.y }, corners.maxOf { it.x }, corners.maxOf { it.y })
            .also { last[0] = it }
    }
    AnimatedVisibility(
        visible = text.selection != null && !text.dragging,
        enter = fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()) +
            scaleIn(MaterialTheme.motionScheme.defaultSpatialSpec(), initialScale = 0.8f),
        exit = fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()) +
            scaleOut(MaterialTheme.motionScheme.fastSpatialSpec(), targetScale = 0.9f),
        modifier = Modifier.placeAround { size, c ->
            val r = area()
            val minY = top + gap
            val maxY = c.maxHeight - bottom - gap - size.height
            val above = r.top.roundToInt() - gap - size.height
            val below = r.bottom.roundToInt() + handle + gap
            // Sopra il testo se c'è posto, altrimenti sotto le maniglie, altrimenti in fondo allo schermo.
            val y = if (above >= minY) above.coerceAtMost(maxY) else if (below <= maxY) below.coerceAtLeast(minY) else maxY
            IntOffset((r.center.x - size.width / 2f).roundToInt(), y)
        },
    ) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            shadowElevation = 6.dp,
            modifier = Modifier.padding(horizontal = 12.dp),
        ) {
            Row(Modifier.padding(6.dp)) {
                MenuItem(Icons.Rounded.ContentCopy, "Copia", false) { text.copy() }
                if (!text.allSelected) MenuItem(Icons.Rounded.SelectAll, "Tutto", false) { text.selectAll() }
                MenuItem(Icons.Rounded.Search, "Cerca", false) { text.searchWeb() }
                MenuItem(Icons.Rounded.Share, "Condividi", false) { text.share() }
            }
        }
    }
}

/** Compare da solo quando nella foto (o nel video in pausa) c'è del testo. */
@Composable
internal fun TextButtonChip(onClick: () -> Unit) {
    val haptics = LocalHaptics.current
    FilledTonalButton(
        onClick = {
            haptics.click()
            onClick()
        },
        shapes = ButtonDefaults.shapes(),
        elevation = ButtonDefaults.filledTonalButtonElevation(defaultElevation = 3.dp),
    ) {
        Icon(Icons.Rounded.TextFields, null, Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text("Testo")
    }
}

private enum class TextGesture { Undecided, Handle, Select, Words, Pan, Zoom, Ignore }

private suspend fun PointerInputScope.textGestures(
    text: TextController,
    page: TextPage,
    zoom: ZoomState,
    haptics: Haptics,
    scope: CoroutineScope,
    settleSpec: AnimationSpec<Float>,
    handleRadius: Float,
    handleTouch: Float,
    onLens: (Offset) -> Unit,
) = awaitEachGesture {
    val down = awaitFirstDown()
    zoom.stop()
    val center = Offset(size.width / 2f, size.height / 2f)
    val slop = viewConfiguration.touchSlop
    val startPoint = zoom.toContent(down.position)
    val handle = handles(text, page, zoom, handleRadius)
        .minByOrNull { (it.center - down.position).getDistance() }
        ?.takeIf { (it.center - down.position).getDistance() <= handleTouch }
    // Il dito sta sotto la riga: si tiene la distanza iniziale dal carattere, così la selezione non salta.
    val shift = handle?.let { it.middle - down.position } ?: Offset.Zero
    val tracker = VelocityTracker().apply { addPosition(down.uptimeMillis, down.position) }
    var mode = TextGesture.Undecided
    var time = down.uptimeMillis
    val longPressAt = down.uptimeMillis + viewConfiguration.longPressTimeoutMillis
    var position = down.position

    try {
        while (true) {
            val event = if (mode == TextGesture.Undecided && handle == null) {
                withTimeoutOrNull((longPressAt - time).coerceAtLeast(1L)) { awaitPointerEvent() }
            } else {
                awaitPointerEvent()
            }
            if (event == null) {
                mode = if (text.isOnText(startPoint)) TextGesture.Words else TextGesture.Ignore
                if (mode == TextGesture.Words) text.selectWord(startPoint)
                continue
            }
            val pressed = event.changes.count { it.pressed }
            val finger = event.changes.firstOrNull { it.pressed }
            val pan = event.calculatePan()
            finger?.let {
                time = it.uptimeMillis
                position = it.position
                tracker.addPosition(it.uptimeMillis, it.position)
            }
            event.changes.forEach { it.consume() }
            if (pressed == 0) break

            if (pressed >= 2 && (mode == TextGesture.Undecided || mode == TextGesture.Pan)) mode = TextGesture.Zoom
            if (mode == TextGesture.Undecided && (position - down.position).getDistance() > slop) {
                mode = when {
                    handle != null -> TextGesture.Handle.also { text.beginHandle(handle.start) }
                    text.isOnText(startPoint) -> TextGesture.Select.also { text.beginAt(startPoint) }
                    zoom.isZoomed -> TextGesture.Pan
                    else -> TextGesture.Ignore
                }
            }
            when (mode) {
                TextGesture.Handle, TextGesture.Select -> {
                    val target = position + shift
                    text.dragTo(zoom.toContent(target))
                    onLens(target)
                }
                TextGesture.Words -> text.extendWords(zoom.toContent(position))
                TextGesture.Pan -> zoom.onPan(pan)
                TextGesture.Zoom -> if (pressed >= 2) {
                    val c = event.calculateCentroid(useCurrent = true) - center
                    if (zoom.onTransform(c, event.calculateZoom(), pan)) haptics.edge()
                } else {
                    zoom.onPan(pan)
                }
                else -> Unit
            }
        }
        when (mode) {
            TextGesture.Undecided -> if (handle == null) text.tap(startPoint)
            TextGesture.Pan ->
                zoom.settle(scope, runCatching { tracker.calculateVelocity() }.getOrDefault(Velocity.Zero), settleSpec)
            TextGesture.Zoom -> zoom.settle(scope, Velocity.Zero, settleSpec)
            else -> Unit
        }
    } finally {
        // Anche se il gesto viene interrotto, lente e azioni tornano al loro posto.
        onLens(Offset.Unspecified)
        text.endDrag()
    }
}
