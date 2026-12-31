package it.locale.galleria.ui.viewer

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsIgnoringVisibility
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.StickyNote2
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import it.locale.galleria.data.StickerMaker
import it.locale.galleria.data.StickerStyle
import it.locale.galleria.ui.LocalHaptics
import it.locale.galleria.ui.common.MorphingShape
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/** Colori del bagliore che scorre lungo il contorno del soggetto. */
private val Glow = listOf(
    Color.White, Color(0xFFFFD6F2), Color(0xFFB9C8FF), Color.White, Color(0xFFBFF6FF), Color(0xFFFFE9C2), Color.White,
)

/** Soggetto sollevato e foto attenuata. Va dentro il riquadro dell'immagine, così segue lo zoom. */
@Composable
internal fun CutoutLayer(cutout: CutoutController, modifier: Modifier = Modifier) {
    val frame = cutout.frame ?: return
    val piece = cutout.piece ?: return
    // Un'immagine animata continuerebbe a muoversi sotto il ritaglio: la si copre col fotogramma analizzato.
    val still = remember(frame) { frame.work.asImageBitmap() }
    val animated = cutout.item?.mimeType.let { it == "image/gif" || it == "image/webp" }
    val turn by rememberInfiniteTransition(label = "bagliore").animateFloat(
        0f, 360f, infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Restart), label = "giro",
    )

    fun DrawScope.lifted(block: DrawScope.() -> Unit) {
        val k = size.width / frame.work.width
        val s = 1f + 0.04f * cutout.lift.value + 0.03f * cutout.pulse
        withTransform({
            scale(k, k, Offset.Zero)
            scale(s, s, piece.rect.center)
        }) { block() }
    }

    Box(modifier) {
        Canvas(Modifier.fillMaxSize()) {
            val lift = cutout.lift.value.coerceIn(0f, 1f)
            if (animated) {
                val k = size.width / frame.work.width
                withTransform({ scale(k, k, Offset.Zero) }) { drawImage(still) }
            }
            drawRect(Color.Black, alpha = 0.62f * lift)
        }
        // Contorno luminoso: la sagoma allargata fa da maschera a una sfumatura che ruota.
        Canvas(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    compositingStrategy = CompositingStrategy.Offscreen
                    alpha = cutout.lift.value.coerceIn(0f, 1f)
                },
        ) {
            lifted {
                val px = piece.contourPx.toFloat()
                drawImage(
                    piece.contour,
                    topLeft = piece.rect.topLeft - Offset(px, px),
                    colorFilter = ColorFilter.tint(Color.White),
                )
                val c = piece.rect.center
                val reach = piece.rect.width + piece.rect.height
                rotate(turn, c) {
                    drawCircle(Brush.sweepGradient(Glow, c), radius = reach, center = c, blendMode = BlendMode.SrcIn)
                }
            }
        }
        Canvas(Modifier.fillMaxSize()) {
            lifted { drawImage(piece.image, topLeft = piece.rect.topLeft) }
        }
    }
}

/**
 * Comandi sopra la pagina: attesa vicino al dito, scaricamento del modello e barra delle azioni
 * accanto al soggetto. [toImage] converte un punto della pagina in frazioni dell'immagine,
 * [toPage] il contrario.
 */
@Composable
internal fun CutoutOverlay(cutout: CutoutController, toImage: (Offset) -> Offset, toPage: (Offset) -> Offset) {
    val convert by rememberUpdatedState(toImage)
    Box(
        Modifier
            .fillMaxSize()
            .pointerInput(cutout) { detectTapGestures { cutout.tap(convert(it)) } },
    ) {
        cutout.searchingAt?.let { at ->
            if (cutout.download == null) {
                ContainedLoadingIndicator(
                    Modifier.placeAround { size, _ -> IntOffset((at.x - size.width / 2f).roundToInt(), (at.y - size.height * 2.1f).roundToInt()) },
                )
            }
        }
        cutout.download?.let { DownloadCard(it, Modifier.align(Alignment.Center)) }

        val frame = cutout.frame
        val piece = cutout.piece
        if (frame != null && piece != null) {
            val w = frame.work.width.toFloat()
            val h = frame.work.height.toFloat()
            val a = toPage(Offset(piece.rect.left / w, piece.rect.top / h))
            val b = toPage(Offset(piece.rect.right / w, piece.rect.bottom / h))
            CutoutMenu(cutout, Rect(a, b))
        }
    }
    if (cutout.stickerOpen) StickerSheet(cutout)
}

/** Posiziona l'elemento nel punto calcolato da [where] (sua dimensione, spazio disponibile), senza uscire dallo schermo. */
internal fun Modifier.placeAround(
    where: (androidx.compose.ui.unit.IntSize, Constraints) -> IntOffset,
): Modifier = layout { measurable, constraints ->
    val p = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
    val at = where(androidx.compose.ui.unit.IntSize(p.width, p.height), constraints)
    layout(constraints.maxWidth, constraints.maxHeight) {
        p.place(
            at.x.coerceIn(0, (constraints.maxWidth - p.width).coerceAtLeast(0)),
            at.y.coerceIn(0, (constraints.maxHeight - p.height).coerceAtLeast(0)),
        )
    }
}

@Composable
private fun DownloadCard(progress: Float, modifier: Modifier) {
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier
            .padding(32.dp)
            .widthIn(max = 360.dp),
    ) {
        Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Preparo lo scontorno", style = MaterialTheme.typography.titleLargeEmphasized)
            Text(
                "Google Play Services scarica il modello, solo questa volta. Le tue foto restano sul telefono.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (progress < 0f) {
                LinearWavyProgressIndicator(Modifier.fillMaxWidth())
            } else {
                LinearWavyProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun CutoutMenu(cutout: CutoutController, subject: Rect) {
    val density = LocalDensity.current
    val top = WindowInsets.statusBarsIgnoringVisibility.getTop(density)
    val bottom = WindowInsets.navigationBarsIgnoringVisibility.getBottom(density)
    val gap = with(density) { 20.dp.roundToPx() }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .placeAround { size, c ->
                val minY = top + gap
                val maxY = c.maxHeight - bottom - gap - size.height
                val above = subject.top.roundToInt() - gap - size.height
                val below = subject.bottom.roundToInt() + gap
                // Sopra il soggetto se c'è posto, altrimenti sotto, altrimenti in fondo allo schermo.
                val y = if (above >= minY) above else if (below <= maxY) below else maxY
                IntOffset((subject.center.x - size.width / 2f).roundToInt(), y)
            }
            .graphicsLayer {
                val v = cutout.lift.value
                alpha = v.coerceIn(0f, 1f)
                scaleX = 0.8f + 0.2f * v
                scaleY = 0.8f + 0.2f * v
                transformOrigin = TransformOrigin.Center
            }
            .padding(horizontal = 12.dp),
    ) {
        if (cutout.subjects.size > 1) {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = Color.Black.copy(alpha = 0.55f),
                contentColor = Color.White,
            ) {
                Text(
                    "${cutout.selected.size} di ${cutout.subjects.size} soggetti · tocca per aggiungere o togliere",
                    style = MaterialTheme.typography.labelMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                )
            }
        }
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            shadowElevation = 6.dp,
        ) {
            Row(Modifier.padding(6.dp)) {
                MenuItem(Icons.Rounded.ContentCopy, "Copia", cutout.running == CutoutAction.Copy) { cutout.run(CutoutAction.Copy) }
                MenuItem(Icons.Rounded.Download, "Salva PNG", cutout.running == CutoutAction.Save) { cutout.run(CutoutAction.Save) }
                MenuItem(Icons.Rounded.StickyNote2, "Sticker", false) {
                    if (cutout.running == null) cutout.stickerOpen = true
                }
                MenuItem(Icons.Rounded.Share, "Condividi", cutout.running == CutoutAction.Share) { cutout.run(CutoutAction.Share) }
                if (cutout.selected.size < cutout.subjects.size) {
                    MenuItem(Icons.Rounded.SelectAll, "Tutti", false) { cutout.selectAll() }
                }
            }
        }
    }
}

@Composable
internal fun MenuItem(icon: ImageVector, label: String, busy: Boolean, onClick: () -> Unit) {
    val haptics = LocalHaptics.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(MaterialTheme.shapes.large)
            .clickable {
                haptics.click()
                onClick()
            }
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        Box(Modifier.size(28.dp), contentAlignment = Alignment.Center) {
            if (busy) LoadingIndicator(Modifier.size(28.dp), color = MaterialTheme.colorScheme.primary) else Icon(icon, null)
        }
        Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1)
    }
}

@Composable
private fun StickerSheet(cutout: CutoutController) {
    val haptics = LocalHaptics.current
    val source = cutout.piece?.bitmap ?: return
    var style by remember { mutableStateOf(StickerStyle.Outline) }
    val preview by produceState<Pair<StickerStyle, ImageBitmap>?>(null, source, style) {
        val wanted = style
        value = withContext(Dispatchers.Default) { wanted to StickerMaker.render(source, wanted).asImageBitmap() }
    }
    ModalBottomSheet(
        onDismissRequest = { cutout.stickerOpen = false },
        sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            // Mai a metà: i pulsanti per salvare e condividere resterebbero nascosti.
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        ),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("Crea sticker", style = MaterialTheme.typography.headlineSmallEmphasized)
            Spacer(Modifier.height(16.dp))
            Box(Modifier.size(260.dp), contentAlignment = Alignment.Center) {
                MorphingShape(
                    shapes = STICKER_SHAPES,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.fillMaxSize(),
                    segmentMillis = 2600,
                )
                AnimatedContent(
                    targetState = preview,
                    transitionSpec = {
                        (fadeIn() + scaleIn(SPRING_IN, initialScale = 0.7f)) togetherWith (fadeOut() + scaleOut(targetScale = 0.9f))
                    },
                    contentKey = { it?.first },
                    label = "sticker",
                ) { shown ->
                    if (shown != null) {
                        Image(shown.second, contentDescription = "Anteprima dello sticker", modifier = Modifier.size(210.dp))
                    } else {
                        Box(Modifier.size(210.dp), contentAlignment = Alignment.Center) { LoadingIndicator() }
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
            ) {
                StickerStyle.entries.forEachIndexed { i, option ->
                    ToggleButton(
                        checked = style == option,
                        onCheckedChange = {
                            if (style != option) haptics.toggleOn()
                            style = option
                        },
                        shapes = when (i) {
                            0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                            StickerStyle.entries.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                            else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                        },
                        modifier = Modifier.weight(1f),
                    ) { Text(option.label, maxLines = 1) }
                }
            }
            Spacer(Modifier.height(20.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { cutout.runSticker(CutoutAction.Save, style) },
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier.weight(1f),
                ) {
                    if (cutout.running == CutoutAction.Save) {
                        LoadingIndicator(Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary)
                    } else {
                        Icon(Icons.Rounded.Download, null, Modifier.size(20.dp))
                    }
                    Spacer(Modifier.width(8.dp))
                    Text("Salva sticker")
                }
                SheetIcon(Icons.Rounded.ContentCopy, "Copia sticker") { cutout.runSticker(CutoutAction.Copy, style) }
                SheetIcon(Icons.Rounded.Share, "Condividi sticker") { cutout.runSticker(CutoutAction.Share, style) }
            }
        }
    }
}

@Composable
private fun SheetIcon(icon: ImageVector, label: String, onClick: () -> Unit) {
    val haptics = LocalHaptics.current
    FilledTonalIconButton(
        onClick = {
            haptics.click()
            onClick()
        },
        shapes = IconButtonDefaults.shapes(),
        modifier = Modifier.semantics { contentDescription = label },
    ) { Icon(icon, null) }
}

private val SPRING_IN = androidx.compose.animation.core.spring<Float>(dampingRatio = 0.55f, stiffness = 420f)
private val STICKER_SHAPES = listOf(MaterialShapes.Cookie12Sided, MaterialShapes.Flower, MaterialShapes.Clover8Leaf)
