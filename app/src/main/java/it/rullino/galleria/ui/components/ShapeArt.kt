package it.rullino.galleria.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import it.rullino.galleria.core.motion.LocalReducedMotion
import kotlinx.coroutines.delay

/**
 * Composizione di forme disegnata su una tavola di [designWidth]×[designHeight] dp
 * (le misure del prototipo) e scalata alla larghezza disponibile.
 */
@Composable
fun ShapeArt(
    designWidth: Dp,
    designHeight: Dp,
    modifier: Modifier = Modifier,
    content: @Composable ShapeArtScope.() -> Unit,
) {
    // Prima prova a riempire l'altezza disponibile, poi la larghezza: entra anche su schermi bassi.
    BoxWithConstraints(modifier.aspectRatio(designWidth / designHeight, matchHeightConstraintsFirst = true)) {
        val scope = remember(maxWidth) { ShapeArtScope(this, maxWidth / designWidth) }
        scope.content()
    }
}

class ShapeArtScope internal constructor(box: BoxScope, val scale: Float) : BoxScope by box

/**
 * Una forma che entra «a scatti»: da scala 0 e rotazione -30° alla sua posizione,
 * con la molla *fast spatial* e un ritardo scalato per [index]. L'Animatable conserva
 * la velocità se l'animazione viene ripresa.
 */
@Composable
fun ShapeArtScope.PopInShape(
    index: Int,
    x: Dp,
    y: Dp,
    width: Dp,
    height: Dp,
    shape: Shape,
    brush: Brush,
    rotation: Float = 0f,
    content: @Composable BoxScope.() -> Unit = {},
) {
    val spec = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
    val reducedMotion = LocalReducedMotion.current
    val progress = remember { Animatable(if (reducedMotion) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (reducedMotion) return@LaunchedEffect
        // Ritardi del prototipo: 120 ms + 90 ms per ogni forma.
        delay(120L + index * 90L)
        progress.animateTo(1f, spec)
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .offset(x * scale, y * scale)
            .size(width * scale, height * scale)
            .graphicsLayer {
                val p = progress.value
                scaleX = p
                scaleY = p
                rotationZ = -30f + (rotation + 30f) * p
                alpha = p.coerceIn(0f, 1f)
            }
            .clip(shape)
            .background(brush),
        content = content,
    )
}

/** Variante per la tavola del prototipo larga 400 dp. */
val PrototypeWidth = 400.dp
