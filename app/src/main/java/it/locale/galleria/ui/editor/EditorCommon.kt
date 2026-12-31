package it.locale.galleria.ui.editor

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateDecay
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.toPath
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.Morph
import it.locale.galleria.GalleryApp
import it.locale.galleria.ui.LocalHaptics
import kotlinx.coroutines.launch
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

/** Gli editor sono sempre scuri, come ogni app di fotoritocco, ma con i colori dinamici dell'utente. */
@Composable
fun EditorTheme(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val settings = (context.applicationContext as GalleryApp).settings
    val scheme = if (settings.dynamicColor) {
        dynamicDarkColorScheme(context)
    } else {
        darkColorScheme(primary = Color(0xFFD0BCFF), secondary = Color(0xFFCCC2DC), tertiary = Color(0xFFEFB8C8))
    }.copy(background = Color.Black, surface = Color.Black)
    MaterialExpressiveTheme(
        colorScheme = scheme,
        motionScheme = MotionScheme.expressive(),
        shapes = MaterialTheme.shapes,
        typography = MaterialTheme.typography,
    ) {
        CompositionLocalProvider(LocalContentColor provides scheme.onSurface, content = content)
    }
}

/** Forma che si trasforma tra due poligoni Material (es. cerchio → biscotto) secondo [progress]. */
class MorphShape(private val morph: Morph, private val progress: Float, private val rotation: Float = 0f) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val path = Path()
        morph.toPath(progress, path)
        val m = Matrix()
        if (rotation != 0f) {
            m.translate(size.width / 2f, size.height / 2f)
            m.rotateZ(rotation)
            m.translate(-size.width / 2f, -size.height / 2f)
        }
        m.scale(size.width, size.height)
        path.transform(m)
        return Outline.Generic(path)
    }

    override fun equals(other: Any?) =
        other is MorphShape && other.morph === morph && other.progress == progress && other.rotation == rotation

    override fun hashCode() = 31 * (31 * morph.hashCode() + progress.hashCode()) + rotation.hashCode()
}

@Composable
fun EditorTopBar(
    title: String,
    canUndo: Boolean,
    canRedo: Boolean,
    onClose: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    actions: @Composable () -> Unit,
) {
    val haptics = LocalHaptics.current
    Row(
        Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(
            onClick = {
                haptics.click()
                onClose()
            },
            shapes = IconButtonDefaults.shapes(),
        ) { Icon(Icons.Rounded.Close, contentDescription = "Chiudi editor") }
        Text(
            title,
            style = MaterialTheme.typography.titleLargeEmphasized,
            modifier = Modifier
                .weight(1f)
                .padding(start = 4.dp),
            maxLines = 1,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
        )
        IconButton(
            onClick = {
                haptics.click()
                onUndo()
            },
            enabled = canUndo,
            shapes = IconButtonDefaults.shapes(),
        ) { Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Annulla") }
        IconButton(
            onClick = {
                haptics.click()
                onRedo()
            },
            enabled = canRedo,
            shapes = IconButtonDefaults.shapes(),
        ) { Icon(Icons.AutoMirrored.Rounded.Redo, contentDescription = "Ripeti") }
        Spacer(Modifier.width(4.dp))
        actions()
        Spacer(Modifier.width(8.dp))
    }
}

@Composable
fun DiscardDialog(onDiscard: () -> Unit, onDismiss: () -> Unit) {
    val haptics = LocalHaptics.current
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.Delete, null) },
        title = { Text("Annullare le modifiche?") },
        text = { Text("Le modifiche non salvate andranno perse.") },
        confirmButton = {
            TextButton(
                onClick = {
                    haptics.reject()
                    onDiscard()
                },
                shapes = androidx.compose.material3.ButtonDefaults.shapes(),
            ) { Text("Annulla modifiche") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, shapes = androidx.compose.material3.ButtonDefaults.shapes()) {
                Text("Continua")
            }
        },
    )
}

/** Velo con indicatore espressivo durante il salvataggio. progress = null → indeterminato. */
@Composable
fun SavingOverlay(visible: Boolean, label: String, progress: Float?, onCancel: (() -> Unit)? = null) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()),
        exit = fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()),
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.6f))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { },
            contentAlignment = Alignment.Center,
        ) {
            AnimatedVisibility(
                visible = true,
                enter = scaleIn(MaterialTheme.motionScheme.defaultSpatialSpec(), initialScale = 0.8f),
                exit = scaleOut(MaterialTheme.motionScheme.fastSpatialSpec()),
            ) {
                Surface(
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                ) {
                    Column(
                        Modifier.padding(horizontal = 32.dp, vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        if (progress == null) {
                            LoadingIndicator(Modifier.size(64.dp))
                        } else {
                            Box(contentAlignment = Alignment.Center) {
                                CircularWavyProgressIndicator(progress = { progress }, modifier = Modifier.size(72.dp))
                                Text("${(progress * 100).roundToInt()}%", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                        Text(label, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                        if (onCancel != null) {
                            Spacer(Modifier.height(8.dp))
                            TextButton(onClick = onCancel, shapes = androidx.compose.material3.ButtonDefaults.shapes()) {
                                Text("Annulla")
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Righello orizzontale a scatti (stile "ghiera"): si trascina e lancia, ogni tacca dà un
 * piccolo scatto aptico, lo zero "aggancia" con uno scatto più deciso. Doppio tocco = azzera.
 */
@Composable
fun TickRuler(
    value: Float,
    onValueChange: (Float) -> Unit,
    range: ClosedFloatingPointRange<Float>,
    modifier: Modifier = Modifier,
    step: Float = 1f,
    majorEvery: Int = 10,
    spacing: Dp = 7.dp,
    default: Float = 0f,
    onChangeFinished: () -> Unit = {},
) {
    val haptics = LocalHaptics.current
    val scope = rememberCoroutineScope()
    val spacingPx = with(LocalDensity.current) { spacing.toPx() }
    val primary = MaterialTheme.colorScheme.primary
    val tickColor = MaterialTheme.colorScheme.onSurfaceVariant
    var current by remember { mutableFloatStateOf(value) }
    var interacting by remember { mutableStateOf(false) }
    var lastIndex by remember { mutableIntStateOf((value / step).roundToInt()) }
    var atEdge by remember { mutableStateOf(false) }
    val onChange by rememberUpdatedState(onValueChange)
    val onFinished by rememberUpdatedState(onChangeFinished)
    LaunchedEffect(value) {
        if (!interacting) {
            current = value
            lastIndex = (value / step).roundToInt()
        }
    }

    fun update(raw: Float) {
        val c = raw.coerceIn(range.start, range.endInclusive)
        val edge = raw <= range.start || raw >= range.endInclusive
        if (edge && !atEdge) haptics.edge()
        atEdge = edge
        val idx = (c / step).roundToInt()
        if (idx != lastIndex && !edge) {
            if (idx == (default / step).roundToInt()) haptics.step() else haptics.tick()
        }
        lastIndex = idx
        current = c
        onChange(c)
    }

    val dragState = rememberDraggableState { delta -> update(current - delta / spacingPx * step) }
    Canvas(
        modifier
            .fillMaxWidth()
            .height(52.dp)
            .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
            .drawWithContent {
                drawContent()
                drawRect(
                    Brush.horizontalGradient(
                        0f to Color.Transparent,
                        0.18f to Color.Black,
                        0.82f to Color.Black,
                        1f to Color.Transparent,
                    ),
                    blendMode = BlendMode.DstIn,
                )
            }
            .pointerInputDoubleTap {
                scope.launch {
                    interacting = true
                    haptics.step()
                    animate(current, default, animationSpec = spring(dampingRatio = 0.7f, stiffness = 600f)) { v, _ ->
                        current = v
                        onChange(v)
                    }
                    lastIndex = (default / step).roundToInt()
                    interacting = false
                    onFinished()
                }
            }
            .draggable(
                state = dragState,
                orientation = Orientation.Horizontal,
                onDragStarted = { interacting = true },
                onDragStopped = { velocity ->
                    var stop = false
                    AnimationState(current, -velocity / spacingPx * step).animateDecay(exponentialDecay(frictionMultiplier = 2.2f)) {
                        if (!stop) {
                            update(value)
                            if (value <= range.start || value >= range.endInclusive) {
                                stop = true
                                cancelAnimation()
                            }
                        }
                    }
                    val target = ((current / step).roundToInt() * step).coerceIn(range.start, range.endInclusive)
                    animate(current, target, animationSpec = spring(stiffness = 900f)) { v, _ ->
                        current = v
                        onChange(v)
                    }
                    interacting = false
                    atEdge = false
                    onFinished()
                },
            ),
    ) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val halfSteps = cx / spacingPx
        val firstIdx = ceil(maxOf(range.start, current - halfSteps * step) / step).toInt()
        val lastIdx = floor(minOf(range.endInclusive, current + halfSteps * step) / step).toInt()
        val minorH = 12.dp.toPx()
        val majorH = 24.dp.toPx()
        val stroke = 2.dp.toPx()
        // Barra "riempita" tra il valore predefinito e quello attuale.
        val dx = cx + (default - current) / step * spacingPx
        if (current != default) {
            drawLine(
                primary.copy(alpha = 0.55f),
                Offset(minOf(dx, cx), cy + majorH / 2f + 8.dp.toPx()),
                Offset(maxOf(dx, cx), cy + majorH / 2f + 8.dp.toPx()),
                strokeWidth = 4.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }
        for (i in firstIdx..lastIdx) {
            val x = cx + (i * step - current) / step * spacingPx
            val major = i % majorEvery == 0
            val h = if (major) majorH else minorH
            drawLine(
                tickColor.copy(alpha = if (major) 0.95f else 0.45f),
                Offset(x, cy - h / 2f),
                Offset(x, cy + h / 2f),
                strokeWidth = stroke,
                cap = StrokeCap.Round,
            )
        }
        if (dx in 0f..size.width) drawCircle(primary, radius = 3.dp.toPx(), center = Offset(dx, cy - majorH / 2f - 8.dp.toPx()))
        // Indicatore centrale.
        val iw = 4.dp.toPx()
        val ih = 34.dp.toPx()
        drawRoundRect(
            primary,
            topLeft = Offset(cx - iw / 2f, cy - ih / 2f),
            size = Size(iw, ih),
            cornerRadius = CornerRadius(iw / 2f),
        )
    }
}

private fun Modifier.pointerInputDoubleTap(onDoubleTap: () -> Unit): Modifier =
    pointerInput(Unit) { detectTapGestures(onDoubleTap = { onDoubleTap() }) }

/** Pulsante circolare con icona ed etichetta, che si trasforma quando selezionato. */
@Composable
fun ToolChip(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    morph: Morph,
    progress: Float,
    modifier: Modifier = Modifier,
    badge: (@Composable () -> Unit)? = null,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier
            .width(72.dp)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        // Contenitore fisso: l'anello del valore non sposta il pulsante.
        Box(Modifier.size(64.dp), contentAlignment = Alignment.Center) {
            Box(
                Modifier
                    .size(56.dp)
                    .background(
                        if (selected) colors.primary else colors.surfaceContainerHighest,
                        MorphShape(morph, progress, rotation = progress * 30f),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, null, tint = if (selected) colors.onPrimary else colors.onSurface)
            }
            badge?.invoke()
        }
        Text(
            label,
            style = if (selected) MaterialTheme.typography.labelMediumEmphasized else MaterialTheme.typography.labelMedium,
            color = if (selected) colors.primary else colors.onSurfaceVariant,
            maxLines = 1,
        )
    }
}
