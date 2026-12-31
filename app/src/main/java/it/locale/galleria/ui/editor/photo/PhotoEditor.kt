package it.locale.galleria.ui.editor.photo

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.Highlight
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke as DrawStroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.Morph
import it.locale.galleria.data.MediaItem
import it.locale.galleria.ui.Haptics
import it.locale.galleria.ui.LocalHaptics
import it.locale.galleria.ui.LocalMediaActions
import it.locale.galleria.ui.editor.DiscardDialog
import it.locale.galleria.ui.editor.EditorTopBar
import it.locale.galleria.ui.editor.MorphShape
import it.locale.galleria.ui.editor.SavingOverlay
import it.locale.galleria.ui.editor.TickRuler
import it.locale.galleria.ui.editor.ToolChip
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private enum class PhotoTool(val label: String, val icon: ImageVector) {
    Crop("Ritaglia", Icons.Rounded.Crop),
    Adjust("Regola", Icons.Rounded.Tune),
    Filters("Filtri", Icons.Rounded.AutoAwesome),
    Markup("Disegna", Icons.Rounded.Draw),
}

/** Stato dell'editor con cronologia annulla/ripeti. Le modifiche "dal vivo" non entrano in cronologia finché non si conferma il gesto. */
@Stable
internal class PhotoEditorState {
    var edit by mutableStateOf(PhotoEdit())
        private set
    private var committed = PhotoEdit()
    private val undoStack = mutableStateListOf<PhotoEdit>()
    private val redoStack = mutableStateListOf<PhotoEdit>()
    val canUndo get() = undoStack.isNotEmpty()
    val canRedo get() = redoStack.isNotEmpty()
    val dirty get() = !edit.isIdentity

    fun preview(e: PhotoEdit) {
        edit = e
    }

    fun commit() {
        if (edit != committed) {
            undoStack.add(committed)
            redoStack.clear()
            committed = edit
        }
    }

    fun set(e: PhotoEdit) {
        edit = e
        commit()
    }

    fun undo() {
        if (undoStack.isEmpty()) return
        redoStack.add(committed)
        committed = undoStack.removeAt(undoStack.lastIndex)
        edit = committed
    }

    fun redo() {
        if (redoStack.isEmpty()) return
        undoStack.add(committed)
        committed = redoStack.removeAt(redoStack.lastIndex)
        edit = committed
    }
}

/** Animazioni dello "stage": passaggio a ritaglio, rotazione e capovolgimento. */
@Stable
private class StageAnim {
    val crop = Animatable(0f)
    val rotation = Animatable(0f)
    val scale = Animatable(1f)
    val flip = Animatable(1f)
    var stage = Size(1f, 1f)
    var cropPadPx = 0f
}

@Stable
private class MarkupSettings {
    var tool by mutableStateOf(StrokeTool.Pen)
    var color by mutableIntStateOf(android.graphics.Color.WHITE)
    var size by mutableIntStateOf(1)
    val width: Float
        get() = listOf(0.006f, 0.012f, 0.024f)[size] * if (tool == StrokeTool.Highlighter) 2.6f else 1f
}

@Composable
fun PhotoEditor(item: MediaItem, onClose: () -> Unit, onSaved: (Uri?) -> Unit, onError: (String) -> Unit) {
    val context = LocalContext.current
    val haptics = LocalHaptics.current
    val actions = LocalMediaActions.current
    val scope = rememberCoroutineScope()
    val state = remember { PhotoEditorState() }
    val anim = remember { StageAnim() }
    val markup = remember { MarkupSettings() }
    var tool by rememberSaveable { mutableStateOf(PhotoTool.Adjust) }
    var preview by remember { mutableStateOf<Bitmap?>(null) }
    var thumb by remember { mutableStateOf<Bitmap?>(null) }
    var saving by remember { mutableStateOf(false) }
    var showDiscard by remember { mutableStateOf(false) }
    var comparing by remember { mutableStateOf(false) }
    val window = LocalWindowInfo.current.containerSize
    val maxSide = max(window.width, window.height).coerceIn(1280, 2560)
    val spatial = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()

    LaunchedEffect(item.uri) {
        runCatching { PhotoRenderer.loadPreview(context, item.uri, maxSide) }
            .onSuccess { bmp ->
                preview = bmp
                thumb = withContext(Dispatchers.Default) { PhotoRenderer.thumbnail(bmp) }
            }
            .onFailure {
                haptics.reject()
                onError("Impossibile aprire la foto")
                onClose()
            }
    }
    LaunchedEffect(tool) {
        anim.crop.animateTo(if (tool == PhotoTool.Crop) 1f else 0f, spatial)
    }

    val requestClose = { if (state.dirty) showDiscard = true else onClose() }
    BackHandler(enabled = !saving) { requestClose() }

    fun runSave(block: suspend () -> Uri?) {
        saving = true
        scope.launch {
            runCatching { block() }
                .onSuccess { uri ->
                    haptics.confirm()
                    onSaved(uri)
                }
                .onFailure {
                    saving = false
                    haptics.reject()
                    onError("Impossibile salvare la foto")
                }
        }
    }

    fun save(overwrite: Boolean) {
        if (saving) return
        val edit = state.edit
        if (overwrite) {
            actions.requestWrite(listOf(item)) { ok ->
                if (ok) runSave { PhotoRenderer.overwrite(context, item, edit); null } else haptics.reject()
            }
        } else {
            runSave { PhotoRenderer.saveCopy(context, item, edit) }
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        Column(Modifier.fillMaxSize()) {
            EditorTopBar(
                title = "Modifica",
                canUndo = state.canUndo,
                canRedo = state.canRedo,
                onClose = requestClose,
                onUndo = state::undo,
                onRedo = state::redo,
            ) {
                CompareButton(enabled = state.dirty) { comparing = it }
                SaveButton(
                    enabled = state.dirty && preview != null && !saving,
                    canOverwrite = PhotoRenderer.canOverwrite(item),
                    onSave = ::save,
                )
            }

            Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                val bmp = preview
                if (bmp == null) {
                    LoadingIndicator(Modifier.align(Alignment.Center))
                } else {
                    PhotoStage(
                        bmp = bmp,
                        state = state,
                        tool = tool,
                        comparing = comparing,
                        anim = anim,
                        markup = markup,
                        haptics = haptics,
                        onCompare = { comparing = it },
                    )
                }
            }

            val motion = MaterialTheme.motionScheme
            AnimatedContent(
                targetState = tool,
                transitionSpec = {
                    (fadeIn(motion.defaultEffectsSpec()) + slideInVertically(motion.defaultSpatialSpec()) { it / 4 }) togetherWith
                        fadeOut(motion.fastEffectsSpec()) using SizeTransform(clip = false) { _, _ -> motion.defaultSpatialSpec() }
                },
                label = "panel",
                modifier = Modifier.fillMaxWidth(),
            ) { t ->
                val bmp = preview
                when (t) {
                    PhotoTool.Crop -> CropPanel(state, anim, bmp, haptics)
                    PhotoTool.Adjust -> AdjustPanel(state, thumb, haptics)
                    PhotoTool.Filters -> FilterPanel(state, thumb, haptics)
                    PhotoTool.Markup -> MarkupPanel(markup, haptics)
                }
            }

            ToolSelector(tool, haptics) { tool = it }
        }

        SavingOverlay(visible = saving, label = "Salvataggio in corso…", progress = null)
        if (showDiscard) {
            DiscardDialog(
                onDiscard = {
                    showDiscard = false
                    onClose()
                },
                onDismiss = { showDiscard = false },
            )
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Barra superiore
// ---------------------------------------------------------------------------------------------

@Composable
private fun CompareButton(enabled: Boolean, onCompare: (Boolean) -> Unit) {
    val haptics = LocalHaptics.current
    val current by rememberUpdatedState(enabled)
    // Tieni premuto: mostra l'originale finché non si rilascia.
    Box(
        Modifier
            .size(48.dp)
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown()
                    if (!current) return@awaitEachGesture
                    haptics.click()
                    onCompare(true)
                    waitForUpOrCancellation()
                    onCompare(false)
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            Icons.Rounded.Compare,
            contentDescription = "Tieni premuto per confrontare con l'originale",
            tint = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
        )
    }
}

@Composable
private fun SaveButton(enabled: Boolean, canOverwrite: Boolean, onSave: (overwrite: Boolean) -> Unit) {
    val haptics = LocalHaptics.current
    var menu by remember { mutableStateOf(false) }
    Box {
        Button(
            onClick = {
                haptics.click()
                if (canOverwrite) menu = true else onSave(false)
            },
            enabled = enabled,
            shapes = ButtonDefaults.shapes(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
        ) { Text("Salva") }
        DropdownMenu(
            expanded = menu,
            onDismissRequest = { menu = false },
            shape = MaterialTheme.shapes.large,
        ) {
            DropdownMenuItem(
                text = {
                    Column {
                        Text("Salva come copia")
                        Text(
                            "L'originale resta invariato",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                leadingIcon = { Icon(Icons.Rounded.ContentCopy, null) },
                onClick = {
                    menu = false
                    onSave(false)
                },
            )
            DropdownMenuItem(
                text = {
                    Column {
                        Text("Sostituisci originale")
                        Text(
                            "La foto originale viene sovrascritta",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                leadingIcon = { Icon(Icons.Rounded.Save, null) },
                onClick = {
                    menu = false
                    onSave(true)
                },
            )
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Stage: anteprima con ritaglio e disegno
// ---------------------------------------------------------------------------------------------

private enum class Handle { TL, TR, BL, BR, L, T, R, B, Move }

private fun fitRect(aspect: Float, w: Float, h: Float, pad: Float): Rect {
    val aw = (w - pad * 2).coerceAtLeast(1f)
    val ah = (h - pad * 2).coerceAtLeast(1f)
    val (fw, fh) = if (aspect > aw / ah) aw to aw / aspect else ah * aspect to ah
    return Rect(Offset((w - fw) / 2f, (h - fh) / 2f), Size(fw, fh))
}

@Composable
private fun PhotoStage(
    bmp: Bitmap,
    state: PhotoEditorState,
    tool: PhotoTool,
    comparing: Boolean,
    anim: StageAnim,
    markup: MarkupSettings,
    haptics: Haptics,
    onCompare: (Boolean) -> Unit,
) {
    val density = LocalDensity.current
    val cropPad = with(density) { 28.dp.toPx() }
    val stagePad = with(density) { 12.dp.toPx() }
    var cropDragging by remember { mutableStateOf(false) }
    val gridAlpha by animateFloatAsState(if (cropDragging) 1f else 0f, label = "grid")
    val sw = bmp.width.toFloat()
    val sh = bmp.height.toFloat()

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val w = constraints.maxWidth.toFloat()
        val h = constraints.maxHeight.toFloat()
        anim.stage = Size(w, h)
        anim.cropPadPx = cropPad + stagePad
        val edit = state.edit
        val t = anim.crop.value.coerceIn(0f, 1f)
        val (bw, bh) = baseSize(sw, sh, edit.turns)
        val viewCrop = lerp(edit.crop, FullRect, t)
        val aspect = if (comparing) sw / sh else (viewCrop.width * bw) / (viewCrop.height * bh)
        val fit = fitRect(aspect, w, h, stagePad + cropPad * t)
        val fitState = rememberUpdatedState(fit)
        val viewCropState = rememberUpdatedState(viewCrop)

        val gestures = when (tool) {
            PhotoTool.Crop -> Modifier.pointerInput(tool) {
                val touch = 30.dp.toPx()
                val minPx = 56.dp.toPx()
                awaitEachGesture {
                    val down = awaitFirstDown()
                    if (anim.crop.value < 0.98f) return@awaitEachGesture
                    val f = fitState.value
                    val e0 = state.edit
                    val start = Rect(
                        e0.crop.left * f.width, e0.crop.top * f.height,
                        e0.crop.right * f.width, e0.crop.bottom * f.height,
                    )
                    val handle = hitTest(down.position - f.topLeft, start, touch) ?: return@awaitEachGesture
                    val (b0w, b0h) = baseSize(sw, sh, e0.turns)
                    val ratio = e0.aspect.ratio(b0w / b0h)
                    haptics.gestureStart()
                    cropDragging = true
                    var total = Offset.Zero
                    var touching = false
                    drag(down.id) { change ->
                        total += change.positionChange()
                        change.consume()
                        val r = dragCrop(start, handle, total, f.width, f.height, ratio, minPx)
                        val edge = r.left <= 0.5f || r.top <= 0.5f || r.right >= f.width - 0.5f || r.bottom >= f.height - 0.5f
                        if (edge && !touching) haptics.edge()
                        touching = edge
                        state.preview(
                            state.edit.copy(crop = Rect(r.left / f.width, r.top / f.height, r.right / f.width, r.bottom / f.height)),
                        )
                    }
                    cropDragging = false
                    haptics.gestureEnd()
                    state.commit()
                }
            }
            PhotoTool.Markup -> Modifier.pointerInput(tool) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    val f = fitState.value
                    val base = state.edit
                    val inv = android.graphics.Matrix()
                    geometryMatrix(sw, sh, base, viewCropState.value, f.width, f.height)
                        .apply { postTranslate(f.left, f.top) }
                        .invert(inv)
                    val buf = FloatArray(2)
                    fun toSource(p: Offset): Offset {
                        buf[0] = p.x
                        buf[1] = p.y
                        inv.mapPoints(buf)
                        return Offset(buf[0] / sw, buf[1] / sh)
                    }
                    val points = mutableListOf(toSource(down.position))
                    var last = down.position
                    fun stroke() = Stroke(points.toList(), markup.color, markup.width, markup.tool)
                    haptics.tick()
                    state.preview(base.copy(strokes = base.strokes + stroke()))
                    drag(down.id) { change ->
                        change.consume()
                        if ((change.position - last).getDistance() > 2f) {
                            last = change.position
                            points += toSource(change.position)
                            state.preview(base.copy(strokes = base.strokes + stroke()))
                        }
                    }
                    state.commit()
                }
            }
            else -> Modifier.pointerInput(tool) {
                // Pressione prolungata sulla foto: confronto con l'originale.
                awaitEachGesture {
                    awaitFirstDown()
                    val up = withTimeoutOrNull(280) { waitForUpOrCancellation() }
                    if (up == null && state.dirty) {
                        haptics.longPress()
                        onCompare(true)
                        waitForUpOrCancellation()
                        onCompare(false)
                    }
                }
            }
        }

        val primary = MaterialTheme.colorScheme.primary
        Canvas(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    rotationZ = anim.rotation.value
                    scaleX = anim.scale.value * anim.flip.value
                    scaleY = anim.scale.value
                }
                .then(gestures),
        ) {
            drawIntoCanvas { c ->
                if (comparing) {
                    drawEdited(c.nativeCanvas, bmp, PhotoEdit(), FullRect, fit.left, fit.top, fit.width, fit.height)
                } else {
                    drawEdited(c.nativeCanvas, bmp, edit, viewCrop, fit.left, fit.top, fit.width, fit.height)
                }
            }
            if (t > 0.01f && !comparing) {
                val cr = Rect(
                    fit.left + (edit.crop.left - viewCrop.left) / viewCrop.width * fit.width,
                    fit.top + (edit.crop.top - viewCrop.top) / viewCrop.height * fit.height,
                    fit.left + (edit.crop.right - viewCrop.left) / viewCrop.width * fit.width,
                    fit.top + (edit.crop.bottom - viewCrop.top) / viewCrop.height * fit.height,
                )
                drawCropOverlay(fit, cr, t, gridAlpha, primary)
            }
        }
    }
}

private fun hitTest(p: Offset, r: Rect, touch: Float): Handle? {
    fun near(a: Offset) = (p - a).getDistance() <= touch * 1.2f
    return when {
        near(r.topLeft) -> Handle.TL
        near(r.topRight) -> Handle.TR
        near(r.bottomLeft) -> Handle.BL
        near(r.bottomRight) -> Handle.BR
        abs(p.x - r.left) <= touch && p.y in r.top..r.bottom -> Handle.L
        abs(p.x - r.right) <= touch && p.y in r.top..r.bottom -> Handle.R
        abs(p.y - r.top) <= touch && p.x in r.left..r.right -> Handle.T
        abs(p.y - r.bottom) <= touch && p.x in r.left..r.right -> Handle.B
        r.contains(p) -> Handle.Move
        else -> null
    }
}

/** Nuovo riquadro di ritaglio (in pixel dello stage) dato lo spostamento totale del dito. */
private fun dragCrop(start: Rect, handle: Handle, d: Offset, w: Float, h: Float, ratio: Float, minPx: Float): Rect {
    val minW = min(minPx, w)
    val minH = min(minPx, h)
    when (handle) {
        Handle.Move -> {
            val dx = d.x.coerceIn(-start.left, w - start.right)
            val dy = d.y.coerceIn(-start.top, h - start.bottom)
            return start.translate(dx, dy)
        }
        Handle.TL, Handle.TR, Handle.BL, Handle.BR -> {
            val sx = if (handle == Handle.TR || handle == Handle.BR) 1f else -1f
            val sy = if (handle == Handle.BL || handle == Handle.BR) 1f else -1f
            val ax = if (sx > 0) start.left else start.right
            val ay = if (sy > 0) start.top else start.bottom
            val corner = Offset(if (sx > 0) start.right else start.left, if (sy > 0) start.bottom else start.top) + d
            val maxW = if (sx > 0) w - ax else ax
            val maxH = if (sy > 0) h - ay else ay
            var cw = ((corner.x - ax) * sx).coerceIn(minW, maxW)
            var ch = ((corner.y - ay) * sy).coerceIn(minH, maxH)
            if (ratio > 0f) {
                if (cw / ch > ratio) ch = cw / ratio else cw = ch * ratio
                if (cw > maxW) {
                    cw = maxW
                    ch = cw / ratio
                }
                if (ch > maxH) {
                    ch = maxH
                    cw = ch * ratio
                }
            }
            val l = if (sx > 0) ax else ax - cw
            val tp = if (sy > 0) ay else ay - ch
            return Rect(l, tp, l + cw, tp + ch)
        }
        Handle.L, Handle.R -> {
            val ax = if (handle == Handle.R) start.left else start.right
            val maxW = if (handle == Handle.R) w - ax else ax
            val moved = if (handle == Handle.R) start.right + d.x else start.left + d.x
            var cw = abs(moved - ax).coerceIn(minW, maxW)
            if (handle == Handle.R && moved < ax) cw = minW
            if (handle == Handle.L && moved > ax) cw = minW
            var top = start.top
            var ch = start.height
            if (ratio > 0f) {
                val cy = start.center.y
                val maxH = 2f * min(cy, h - cy)
                ch = cw / ratio
                if (ch > maxH) {
                    ch = maxH
                    cw = ch * ratio
                }
                top = cy - ch / 2f
            }
            val l = if (handle == Handle.R) ax else ax - cw
            return Rect(l, top, l + cw, top + ch)
        }
        Handle.T, Handle.B -> {
            val ay = if (handle == Handle.B) start.top else start.bottom
            val maxH = if (handle == Handle.B) h - ay else ay
            val moved = if (handle == Handle.B) start.bottom + d.y else start.top + d.y
            var ch = abs(moved - ay).coerceIn(minH, maxH)
            if (handle == Handle.B && moved < ay) ch = minH
            if (handle == Handle.T && moved > ay) ch = minH
            var left = start.left
            var cw = start.width
            if (ratio > 0f) {
                val cx = start.center.x
                val maxW = 2f * min(cx, w - cx)
                cw = ch * ratio
                if (cw > maxW) {
                    cw = maxW
                    ch = cw / ratio
                }
                left = cx - cw / 2f
            }
            val tp = if (handle == Handle.B) ay else ay - ch
            return Rect(left, tp, left + cw, tp + ch)
        }
    }
}

private fun DrawScope.drawCropOverlay(fit: Rect, cr: Rect, t: Float, gridAlpha: Float, accent: Color) {
    // Oscura tutto ciò che resta fuori dal ritaglio.
    val outside = Path().apply {
        fillType = PathFillType.EvenOdd
        addRect(fit)
        addRect(cr)
    }
    drawPath(outside, Color.Black.copy(alpha = 0.62f * t))
    val line = 1.dp.toPx()
    drawRect(Color.White.copy(alpha = 0.9f * t), cr.topLeft, cr.size, style = DrawStroke(line * 1.5f))
    // Regola dei terzi, più fitta durante il trascinamento.
    val thirds = 0.35f + 0.4f * gridAlpha
    for (i in 1..2) {
        val x = cr.left + cr.width * i / 3f
        val y = cr.top + cr.height * i / 3f
        drawLine(Color.White.copy(alpha = thirds * t), Offset(x, cr.top), Offset(x, cr.bottom), line)
        drawLine(Color.White.copy(alpha = thirds * t), Offset(cr.left, y), Offset(cr.right, y), line)
    }
    if (gridAlpha > 0.01f) {
        for (i in 1..8) {
            if (i % 3 == 0) continue
            val x = cr.left + cr.width * i / 9f
            val y = cr.top + cr.height * i / 9f
            drawLine(Color.White.copy(alpha = 0.18f * gridAlpha * t), Offset(x, cr.top), Offset(x, cr.bottom), line)
            drawLine(Color.White.copy(alpha = 0.18f * gridAlpha * t), Offset(cr.left, y), Offset(cr.right, y), line)
        }
    }
    // Maniglie: angoli a "L" spessi e tacche a metà dei lati.
    val k = 4.dp.toPx()
    val len = 22.dp.toPx()
    val color = Color.White.copy(alpha = t)
    val o = k / 2f
    fun corner(p: Offset, dx: Float, dy: Float) {
        drawLine(color, p + Offset(-o * dx, -o * dy), p + Offset(len * dx, -o * dy), k, StrokeCap.Round)
        drawLine(color, p + Offset(-o * dx, -o * dy), p + Offset(-o * dx, len * dy), k, StrokeCap.Round)
    }
    corner(cr.topLeft, 1f, 1f)
    corner(cr.topRight, -1f, 1f)
    corner(cr.bottomLeft, 1f, -1f)
    corner(cr.bottomRight, -1f, -1f)
    val half = 11.dp.toPx()
    drawLine(color, Offset(cr.center.x - half, cr.top - o), Offset(cr.center.x + half, cr.top - o), k, StrokeCap.Round)
    drawLine(color, Offset(cr.center.x - half, cr.bottom + o), Offset(cr.center.x + half, cr.bottom + o), k, StrokeCap.Round)
    drawLine(color, Offset(cr.left - o, cr.center.y - half), Offset(cr.left - o, cr.center.y + half), k, StrokeCap.Round)
    drawLine(color, Offset(cr.right + o, cr.center.y - half), Offset(cr.right + o, cr.center.y + half), k, StrokeCap.Round)
    if (gridAlpha > 0.01f) drawCircle(accent.copy(alpha = gridAlpha * t), 3.dp.toPx(), cr.center)
}

// ---------------------------------------------------------------------------------------------
// Pannelli degli strumenti
// ---------------------------------------------------------------------------------------------

@Composable
private fun ToolSelector(tool: PhotoTool, haptics: Haptics, onSelect: (PhotoTool) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
    ) {
        val tools = PhotoTool.entries
        val motion = MaterialTheme.motionScheme
        tools.forEachIndexed { index, t ->
            val selected = tool == t
            // Il pulsante attivo si allarga e mostra l'etichetta; gli altri restano icone.
            val weight by animateFloatAsState(if (selected) 1.9f else 1f, motion.defaultSpatialSpec(), label = "w")
            ToggleButton(
                checked = selected,
                onCheckedChange = {
                    if (tool != t) {
                        haptics.toggleOn()
                        onSelect(t)
                    }
                },
                shapes = when (index) {
                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                    tools.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                },
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 12.dp),
                modifier = Modifier
                    .weight(weight)
                    .semantics { contentDescription = t.label },
            ) {
                Icon(t.icon, null, Modifier.size(20.dp))
                AnimatedVisibility(
                    visible = selected,
                    enter = expandHorizontally(motion.defaultSpatialSpec()) + fadeIn(motion.defaultEffectsSpec()),
                    exit = shrinkHorizontally(motion.fastSpatialSpec()) + fadeOut(motion.fastEffectsSpec()),
                ) {
                    Row {
                        Spacer(Modifier.width(8.dp))
                        Text(t.label, maxLines = 1, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun PanelLabel(title: String, value: String?) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (value != null) {
            Spacer(Modifier.width(8.dp))
            Text(value, style = MaterialTheme.typography.titleMediumEmphasized, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun CropPanel(state: PhotoEditorState, anim: StageAnim, bmp: Bitmap?, haptics: Haptics) {
    val scope = rememberCoroutineScope()
    val spatial = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    val edit = state.edit
    val sw = bmp?.width?.toFloat() ?: 1f
    val sh = bmp?.height?.toFloat() ?: 1f
    var straightening by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        PanelLabel("Raddrizza", "${edit.straighten.roundToInt()}°")
        TickRuler(
            value = edit.straighten,
            onValueChange = {
                straightening = true
                state.preview(state.edit.copy(straighten = it))
            },
            range = -45f..45f,
            step = 1f,
            majorEvery = 5,
            spacing = 10.dp,
            onChangeFinished = {
                straightening = false
                state.preview(state.edit.copy(straighten = state.edit.straighten.roundToInt().toFloat()))
                state.commit()
            },
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(vertical = 8.dp),
        ) {
            item {
                FilledTonalIconButton(
                    onClick = {
                        val e = state.edit
                        val (bw, bh) = baseSize(sw, sh, e.turns)
                        val pad = anim.cropPadPx
                        val before = fitRect(bw / bh, anim.stage.width, anim.stage.height, pad)
                        val after = fitRect(bh / bw, anim.stage.width, anim.stage.height, pad)
                        state.set(e.copy(turns = (e.turns + 1) % 4, crop = e.crop.rotatedCw(), aspect = e.aspect.rotated()))
                        haptics.step()
                        scope.launch {
                            anim.rotation.snapTo(-90f)
                            anim.rotation.animateTo(0f, spatial)
                        }
                        scope.launch {
                            anim.scale.snapTo(before.width / after.height.coerceAtLeast(1f))
                            anim.scale.animateTo(1f, spatial)
                        }
                    },
                    shapes = IconButtonDefaults.shapes(),
                ) { Icon(Icons.AutoMirrored.Rounded.RotateRight, contentDescription = "Ruota") }
            }
            item {
                FilledTonalIconButton(
                    onClick = {
                        val e = state.edit
                        state.set(e.copy(flip = !e.flip, crop = e.crop.flippedH()))
                        haptics.step()
                        scope.launch {
                            anim.flip.snapTo(-1f)
                            anim.flip.animateTo(1f, spatial)
                        }
                    },
                    shapes = IconButtonDefaults.shapes(),
                ) { Icon(Icons.Rounded.Flip, contentDescription = "Capovolgi") }
            }
            items(AspectOption.all, key = { it.label }) { option ->
                val e = state.edit
                val selected = e.aspect == option
                ToggleButton(
                    checked = selected,
                    onCheckedChange = {
                        val (bw, bh) = baseSize(sw, sh, e.turns)
                        val crop = if (option.isFree) e.crop else centeredCrop(option.ratio(bw / bh), bw, bh, e.crop)
                        state.set(e.copy(aspect = option, crop = crop))
                        haptics.toggleOn()
                    },
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                ) { Text(option.label, style = MaterialTheme.typography.labelLarge) }
            }
            item {
                IconButton(
                    onClick = {
                        val e = state.edit
                        state.set(e.copy(turns = 0, flip = false, straighten = 0f, crop = FullRect, aspect = AspectOption.Free))
                        haptics.click()
                    },
                    shapes = IconButtonDefaults.shapes(),
                ) { Icon(Icons.Rounded.RestartAlt, contentDescription = "Ripristina ritaglio") }
            }
        }
    }
}

private val chipMorph by lazy { Morph(MaterialShapes.Circle, MaterialShapes.Cookie9Sided) }
private val filterMorph by lazy { Morph(MaterialShapes.Square, MaterialShapes.Cookie12Sided) }

@Composable
private fun chipProgress(selected: Boolean): Float {
    val p by animateFloatAsState(
        if (selected) 1f else 0f,
        spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMediumLow),
        label = "chip",
    )
    return p
}

/** Correzione automatica: esposizione, contrasto e saturazione calcolati dall'istogramma. */
private fun autoEnhance(thumb: Bitmap): Map<AdjustKind, Float> {
    val w = thumb.width
    val h = thumb.height
    val px = IntArray(w * h)
    thumb.getPixels(px, 0, w, 0, 0, w, h)
    var sum = 0.0
    var sum2 = 0.0
    var sat = 0.0
    for (p in px) {
        val r = (p shr 16) and 0xFF
        val g = (p shr 8) and 0xFF
        val b = p and 0xFF
        val l = (0.299 * r + 0.587 * g + 0.114 * b) / 255.0
        sum += l
        sum2 += l * l
        sat += (maxOf(r, g, b) - minOf(r, g, b)) / 255.0
    }
    val n = px.size.coerceAtLeast(1)
    val mean = sum / n
    val std = kotlin.math.sqrt((sum2 / n - mean * mean).coerceAtLeast(0.0))
    val s = sat / n
    fun r2(v: Double) = ((v * 100).roundToInt() / 100f)
    return mapOf(
        AdjustKind.Exposure to r2(((0.47 - mean) * 1.6).coerceIn(-0.5, 0.5)),
        AdjustKind.Contrast to r2(((0.23 - std) * 2.4).coerceIn(-0.15, 0.4)),
        AdjustKind.Saturation to r2(((0.3 - s) * 1.2).coerceIn(-0.1, 0.35)),
    )
}

@Composable
private fun AdjustPanel(state: PhotoEditorState, thumb: Bitmap?, haptics: Haptics) {
    var selected by rememberSaveable { mutableStateOf(AdjustKind.Brightness) }
    val edit = state.edit
    val value = edit.value(selected)
    Column(Modifier.fillMaxWidth().padding(top = 8.dp)) {
        val shown = (value * 100).roundToInt()
        PanelLabel(selected.label, if (shown > 0) "+$shown" else "$shown")
        TickRuler(
            value = value * 100f,
            onValueChange = { v -> state.preview(state.edit.let { it.copy(adjust = it.adjust + (selected to v / 100f)) }) },
            range = -100f..100f,
            step = 1f,
            majorEvery = 10,
            spacing = 6.dp,
            onChangeFinished = {
                state.preview(state.edit.let { it.copy(adjust = it.adjust + (selected to (it.value(selected) * 100).roundToInt() / 100f)) })
                state.commit()
            },
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.padding(vertical = 10.dp),
        ) {
            item {
                ToolChip(
                    icon = Icons.Rounded.AutoFixHigh,
                    label = "Auto",
                    selected = false,
                    morph = chipMorph,
                    progress = 0f,
                ) {
                    val t = thumb ?: return@ToolChip
                    haptics.confirm()
                    state.set(state.edit.let { it.copy(adjust = it.adjust + autoEnhance(t)) })
                }
            }
            items(AdjustKind.entries) { kind ->
                val v = edit.value(kind)
                ToolChip(
                    icon = kind.icon,
                    label = kind.label,
                    selected = kind == selected,
                    morph = chipMorph,
                    progress = chipProgress(kind == selected),
                    badge = if (v != 0f) {
                        { ValueRing(v) }
                    } else null,
                ) {
                    if (selected != kind) haptics.click()
                    selected = kind
                }
            }
        }
    }
}

@Composable
private fun ValueRing(v: Float) {
    val color = MaterialTheme.colorScheme.tertiary
    val sweep by animateFloatAsState(v * 360f, MaterialTheme.motionScheme.defaultSpatialSpec(), label = "ring")
    Canvas(Modifier.size(64.dp)) {
        drawArc(
            color,
            startAngle = -90f,
            sweepAngle = sweep,
            useCenter = false,
            style = DrawStroke(3.dp.toPx(), cap = StrokeCap.Round),
        )
    }
}

@Composable
private fun FilterPanel(state: PhotoEditorState, thumb: Bitmap?, haptics: Haptics) {
    val edit = state.edit
    val image = remember(thumb) { thumb?.asImageBitmap() }
    val filters = remember { PhotoFilter.entries.associateWith { ColorFilter.colorMatrix(ColorMatrix(it.matrix().array)) } }
    val motion = MaterialTheme.motionScheme
    Column(Modifier.fillMaxWidth().padding(top = 8.dp)) {
        AnimatedVisibility(
            visible = edit.filter != PhotoFilter.Original,
            enter = expandVertically(motion.defaultSpatialSpec()) + fadeIn(motion.defaultEffectsSpec()),
            exit = shrinkVertically(motion.fastSpatialSpec()) + fadeOut(motion.fastEffectsSpec()),
        ) {
            Column {
                PanelLabel("Intensità", "${(edit.filterAmount * 100).roundToInt()}")
                TickRuler(
                    value = edit.filterAmount * 100f,
                    onValueChange = { v -> state.preview(state.edit.copy(filterAmount = v / 100f)) },
                    range = 0f..100f,
                    default = 100f,
                    majorEvery = 10,
                    spacing = 6.dp,
                    onChangeFinished = state::commit,
                )
            }
        }
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(vertical = 10.dp),
        ) {
            items(PhotoFilter.entries) { filter ->
                val selected = edit.filter == filter
                val p = chipProgress(selected)
                Column(
                    Modifier
                        .width(72.dp)
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                            if (!selected) {
                                haptics.toggleOn()
                                state.set(state.edit.copy(filter = filter, filterAmount = 1f))
                            }
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    val shape = MorphShape(filterMorph, p, rotation = p * 20f)
                    Box(
                        Modifier
                            .size(64.dp)
                            .graphicsLayer {
                                val s = 1f + 0.06f * p
                                scaleX = s
                                scaleY = s
                            }
                            .clip(shape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                    ) {
                        if (image != null) {
                            Image(
                                image,
                                contentDescription = filter.label,
                                contentScale = ContentScale.Crop,
                                colorFilter = filters[filter],
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                    Text(
                        filter.label,
                        style = if (selected) MaterialTheme.typography.labelMediumEmphasized else MaterialTheme.typography.labelMedium,
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun MarkupPanel(markup: MarkupSettings, haptics: Haptics) {
    val primary = MaterialTheme.colorScheme.primary.toArgb()
    val palette = remember(primary) {
        listOf(
            android.graphics.Color.WHITE,
            android.graphics.Color.BLACK,
            0xFFF44336.toInt(),
            0xFFFF9800.toInt(),
            0xFFFFEB3B.toInt(),
            0xFF4CAF50.toInt(),
            0xFF2196F3.toInt(),
            primary,
        )
    }
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            Modifier.padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
        ) {
            val tools = listOf(StrokeTool.Pen to ("Penna" to Icons.Rounded.Edit), StrokeTool.Highlighter to ("Evidenziatore" to Icons.Rounded.Highlight))
            tools.forEachIndexed { index, (tool, meta) ->
                ToggleButton(
                    checked = markup.tool == tool,
                    onCheckedChange = {
                        if (markup.tool != tool) haptics.toggleOn()
                        markup.tool = tool
                    },
                    shapes = if (index == 0) ButtonGroupDefaults.connectedLeadingButtonShapes() else ButtonGroupDefaults.connectedTrailingButtonShapes(),
                ) {
                    Icon(meta.second, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(meta.first)
                }
            }
        }
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.height(52.dp),
        ) {
            items(listOf(0, 1, 2)) { s ->
                val sel = markup.size == s
                Box(
                    Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(if (sel) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent)
                        .clickable {
                            if (!sel) haptics.tick()
                            markup.size = s
                        }
                        .semantics { contentDescription = listOf("Tratto sottile", "Tratto medio", "Tratto spesso")[s] },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        Modifier
                            .size(listOf(6.dp, 10.dp, 16.dp)[s])
                            .background(MaterialTheme.colorScheme.onSurface, CircleShape),
                    )
                }
            }
            item {
                Box(
                    Modifier
                        .padding(horizontal = 4.dp)
                        .width(1.dp)
                        .height(28.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant),
                )
            }
            items(palette) { color ->
                val sel = markup.color == color
                val size by animateDpAsState(
                    if (sel) 44.dp else 34.dp,
                    spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium),
                    label = "swatch",
                )
                Box(
                    Modifier
                        .size(size)
                        .clip(if (sel) MorphShape(chipMorph, 1f) else CircleShape)
                        .background(Color(color))
                        .border(
                            if (sel) 3.dp else 1.dp,
                            if (sel) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outlineVariant,
                            if (sel) MorphShape(chipMorph, 1f) else CircleShape,
                        )
                        .clickable {
                            if (!sel) haptics.click()
                            markup.color = color
                        },
                )
            }
        }
    }
}
