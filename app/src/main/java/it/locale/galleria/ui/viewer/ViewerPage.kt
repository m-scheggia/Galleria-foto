package it.locale.galleria.ui.viewer

import android.view.TextureView
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.viewinterop.AndroidView
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import coil3.size.Precision
import it.locale.galleria.data.MediaItem
import it.locale.galleria.ui.Haptics
import it.locale.galleria.ui.LocalHaptics
import it.locale.galleria.ui.grid.MediaThumbnail
import kotlinx.coroutines.CoroutineScope
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
internal fun ViewerPage(
    item: MediaItem,
    isCurrent: Boolean,
    canGesture: () -> Boolean,
    controller: ViewerController,
    player: VideoPlayerState,
    thumbPx: Int,
) {
    val zoom = remember(item.id) { ZoomState() }
    val haptics = LocalHaptics.current
    val scope = rememberCoroutineScope()
    val spatial = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    val current by rememberUpdatedState(isCurrent)
    val cutout = controller.cutout
    val text = controller.text

    LaunchedEffect(isCurrent) { if (!isCurrent) zoom.reset() }
    if (isCurrent) SideEffect { controller.currentZoom = zoom }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val w = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val h = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        var loadedAspect by remember(item.id) { mutableFloatStateOf(0f) }
        val hasVideo = isCurrent && item.isVideo && player.currentId == item.id
        val videoAspect = if (hasVideo) player.videoAspect else 0f
        val known = item.aspectRatio
        val aspect = when {
            // Come per le foto: differenze di arrotondamento non devono ridimensionare il riquadro in corsa.
            videoAspect > 0f && (known <= 0f || abs(videoAspect - known) / known > 0.01f) -> videoAspect
            loadedAspect > 0f -> loadedAspect
            known > 0f -> known
            else -> w / h
        }
        // Il video sta sotto la miniatura, che svanisce quando c'è davvero qualcosa da vedere e ricompare
        // chiudendo: la miniatura è un fotogramma a metà filmato, il cambio secco si notava sempre.
        val cover by animateFloatAsState(
            if (hasVideo && player.visible && !controller.closing) 0f else 1f,
            tween(if (controller.closing) 160 else 280, easing = LinearEasing),
            label = "cover",
        )
        val fit = if (aspect > w / h) Size(w, w / aspect) else Size(h * aspect, h)
        val fitRect = Rect(Offset((w - fit.width) / 2f, (h - fit.height) / 2f), fit)
        SideEffect {
            zoom.fitSize = fit
            zoom.viewSize = Size(w, h)
        }
        val fitDp = with(LocalDensity.current) { DpSize(fit.width.toDp(), fit.height.toDp()) }

        Box(
            Modifier
                .fillMaxSize()
                .pointerInput(item.id) {
                    detectTapGestures(
                        onTap = { if (current && controller.gesturesEnabled) controller.toggleChrome() },
                        onLongPress = { pos ->
                            if (current && !controller.gestureRunning && canGesture() && (!item.isVideo || player.currentId == item.id)) {
                                val q = zoom.toContent(pos)
                                if (q.x in 0f..1f && q.y in 0f..1f) controller.longPress(item, q, pos)
                            }
                        },
                        onDoubleTap = { pos ->
                            if (current && canGesture()) {
                                haptics.click()
                                zoom.toggle(scope, pos - Offset(size.width / 2f, size.height / 2f), spatial)
                            }
                        },
                    )
                }
                .pointerInput(item.id) {
                    viewerGestures(
                        enabled = { current && canGesture() },
                        zoom = zoom,
                        controller = controller,
                        haptics = haptics,
                        scope = scope,
                        settleSpec = spatial,
                    )
                },
        ) {
            Box(
                Modifier
                    .align(Alignment.Center)
                    .size(fitDp)
                    .graphicsLayer { controller.applyTransform(this, isCurrent, fitRect, zoom) },
            ) {
                if (hasVideo) {
                    AndroidView(
                        factory = { ctx ->
                            TextureView(ctx).also {
                                player.player.setVideoTextureView(it)
                                player.surface = it
                            }
                        },
                        onRelease = {
                            player.player.clearVideoTextureView(it)
                            if (player.surface === it) player.surface = null
                        },
                        // Trasparente finché non c'è un fotogramma: vuota si vedrebbe nera sotto la miniatura.
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer { alpha = if (player.firstFrameRendered) 1f else 0f },
                    )
                }
                // La miniatura è già in cache: appare all'istante, poi l'immagine piena la "mette a fuoco".
                MediaThumbnail(
                    item,
                    thumbPx,
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = if (hasVideo) cover else 1f },
                    crossfade = false,
                )
                if (!item.isVideo) {
                    // Aggiorna le proporzioni solo se diverse davvero: un ricalcolo del riquadro a metà
                    // rimbalzo (per differenze di arrotondamento) produceva un piccolo scatto.
                    FullImage(item, w.roundToInt(), h.roundToInt()) { a ->
                        if (abs(a - aspect) / aspect > 0.01f) loadedAspect = a
                    }
                    if (isCurrent && zoom.scale > 1.6f) HiResImage(item)
                }
                if (text?.item?.id == item.id) TextLayer(text, Modifier.fillMaxSize())
                if (cutout?.item?.id == item.id) CutoutLayer(cutout, Modifier.fillMaxSize())
            }
        }
        if (text?.item?.id == item.id) TextOverlay(text, zoom)
        if (cutout?.item?.id == item.id) CutoutOverlay(cutout, toImage = zoom::toContent, toPage = zoom::toPage)
    }
}

@Composable
private fun FullImage(item: MediaItem, w: Int, h: Int, onAspect: (Float) -> Unit) {
    val context = LocalContext.current
    val request = remember(item.id, item.dateModified, w, h) {
        ImageRequest.Builder(context)
            .data(item.uri)
            .size(w, h)
            .precision(Precision.INEXACT)
            // Senza questa versione la cache restituirebbe l'immagine prima di una modifica.
            .memoryCacheKeyExtra("v", item.dateModified.toString())
            .crossfade(160)
            .build()
    }
    AsyncImage(
        model = request,
        contentDescription = item.name,
        contentScale = ContentScale.Fit,
        modifier = Modifier.fillMaxSize(),
        onSuccess = { s ->
            val img = s.result.image
            if (img.width > 0 && img.height > 0) onAspect(img.width.toFloat() / img.height)
        },
    )
}

/** Versione ad alta risoluzione caricata solo quando si ingrandisce davvero. */
@Composable
private fun HiResImage(item: MediaItem) {
    val context = LocalContext.current
    val request = remember(item.id, item.dateModified) {
        val dw = item.displayWidth.takeIf { it > 0 } ?: 4096
        val dh = item.displayHeight.takeIf { it > 0 } ?: 4096
        val s = min(1f, 4096f / max(dw, dh))
        ImageRequest.Builder(context)
            .data(item.uri)
            .size((dw * s).roundToInt(), (dh * s).roundToInt())
            .precision(Precision.INEXACT)
            .memoryCacheKey("hires:${item.id}:${item.dateModified}")
            .crossfade(200)
            .build()
    }
    AsyncImage(
        model = request,
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = Modifier.fillMaxSize(),
    )
}

private enum class GestureMode { None, Zoom, Pan, Dismiss, Info, Pager }

/**
 * Riconoscimento gesti della pagina:
 * - due dita: zoom attorno al baricentro (con scatto aptico allo zoom massimo);
 * - un dito con immagine ingrandita: spostamento con inerzia;
 * - un dito verticale a 1x: giù chiude, su apre i dettagli;
 * - un dito orizzontale a 1x: lasciato al pager.
 */
private suspend fun PointerInputScope.viewerGestures(
    enabled: () -> Boolean,
    zoom: ZoomState,
    controller: ViewerController,
    haptics: Haptics,
    scope: CoroutineScope,
    settleSpec: AnimationSpec<Float>,
) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        if (!enabled()) return@awaitEachGesture
        zoom.stop()
        controller.gestureRunning = false
        val tracker = VelocityTracker()
        tracker.addPosition(down.uptimeMillis, down.position)
        var mode = GestureMode.None
        var accumulated = Offset.Zero
        var held = false
        val slop = viewConfiguration.touchSlop
        val center = Offset(size.width / 2f, size.height / 2f)

        while (true) {
            val event = awaitPointerEvent()
            val pressed = event.changes.count { it.pressed }
            if (pressed == 0) break
            // La pressione prolungata ha avviato lo scontorno o la selezione del testo: il dito ancora
            // giù non trascina più la pagina, ma può allargare la selezione.
            val text = controller.text?.takeIf { it.active }
            if (text != null || controller.cutout?.active == true) held = true
            if (held) {
                event.changes.firstOrNull { it.pressed }?.let { text?.extendWords(zoom.toContent(it.position)) }
                continue
            }
            if (mode == GestureMode.None && event.changes.any { it.isConsumed }) {
                mode = GestureMode.Pager
                break
            }
            val zoomChange = event.calculateZoom()
            val pan = event.calculatePan()
            event.changes.firstOrNull { it.pressed }?.let { tracker.addPosition(it.uptimeMillis, it.position) }

            if (mode == GestureMode.None) {
                if (pressed >= 2) {
                    mode = GestureMode.Zoom
                } else {
                    accumulated += pan
                    if (accumulated.getDistance() > slop) {
                        mode = when {
                            zoom.isZoomed -> GestureMode.Pan
                            abs(accumulated.y) > abs(accumulated.x) * 1.2f ->
                                if (accumulated.y > 0) GestureMode.Dismiss else GestureMode.Info
                            else -> GestureMode.Pager
                        }
                        if (mode == GestureMode.Pager) break
                    }
                }
            }

            controller.gestureRunning = mode != GestureMode.None
            when (mode) {
                GestureMode.Pan -> {
                    if (pressed >= 2) mode = GestureMode.Zoom else zoom.onPan(pan)
                    if (mode == GestureMode.Zoom) {
                        val c = event.calculateCentroid(useCurrent = true) - center
                        if (zoom.onTransform(c, zoomChange, pan)) haptics.edge()
                    }
                    event.changes.forEach { it.consume() }
                }
                GestureMode.Zoom -> {
                    if (pressed >= 2) {
                        val c = event.calculateCentroid(useCurrent = true) - center
                        if (zoom.onTransform(c, zoomChange, pan)) haptics.edge()
                    } else if (zoom.isZoomed) {
                        zoom.onPan(pan)
                    }
                    event.changes.forEach { it.consume() }
                }
                GestureMode.Dismiss -> {
                    controller.onDismissDrag(pan)
                    event.changes.forEach { it.consume() }
                }
                GestureMode.Info -> {
                    controller.onInfoDrag(pan)
                    event.changes.forEach { it.consume() }
                }
                else -> Unit
            }
        }

        if (held) {
            controller.text?.endDrag()
            return@awaitEachGesture
        }

        val velocity = runCatching { tracker.calculateVelocity() }.getOrDefault(Velocity.Zero)
        when (mode) {
            GestureMode.Pan -> zoom.settle(scope, velocity, settleSpec)
            GestureMode.Zoom -> zoom.settle(scope, Velocity.Zero, settleSpec)
            GestureMode.Dismiss -> controller.onDismissEnd(velocity.y)
            GestureMode.Info -> controller.onInfoEnd(velocity.y)
            else -> Unit
        }
    }
}
