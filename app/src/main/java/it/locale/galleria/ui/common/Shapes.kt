package it.locale.galleria.ui.common

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.toPath
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import kotlin.math.PI
import kotlin.math.cos

/** Ritaglio rettangolare (con angoli) espresso nelle coordinate locali del layer. */
data class CropShape(val rect: Rect, val radius: Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        Outline.Rounded(RoundRect(rect, CornerRadius(radius)))
}

/**
 * Illustrazione espressiva: una forma Material che si trasforma (morph) ciclicamente
 * tra le forme indicate, ruotando lentamente.
 */
@Composable
fun MorphingShape(
    shapes: List<RoundedPolygon>,
    color: Color,
    modifier: Modifier = Modifier,
    segmentMillis: Int = 1800,
) {
    val morphs = remember(shapes) {
        shapes.indices.map { Morph(shapes[it], shapes[(it + 1) % shapes.size]) }
    }
    val transition = rememberInfiniteTransition(label = "morph")
    val t by transition.animateFloat(
        initialValue = 0f,
        targetValue = shapes.size.toFloat(),
        animationSpec = infiniteRepeatable(tween(segmentMillis * shapes.size, easing = LinearEasing), RepeatMode.Restart),
        label = "t",
    )
    val path = remember { Path() }
    val matrix = remember { Matrix() }
    Canvas(modifier) {
        val index = t.toInt().coerceIn(0, morphs.lastIndex)
        val local = t - t.toInt()
        // Morph rapido con piccolo rimbalzo, poi pausa: ritmo "espressivo".
        val p = (local / 0.45f).coerceIn(0f, 1f)
        val eased = 1f - (cos(p * PI).toFloat() + 1f) / 2f
        val bounce = if (p in 0f..1f) eased + 0.06f * kotlin.math.sin(p * PI.toFloat()) else eased
        path.rewind()
        morphs[index].toPath(bounce.coerceIn(0f, 1.05f), path)
        matrix.reset()
        matrix.scale(size.width, size.height)
        path.transform(matrix)
        rotate(t * 40f) { drawPath(path, color) }
    }
}

@Composable
fun EmptyState(
    title: String,
    body: String,
    icon: ImageVector,
    shapes: List<RoundedPolygon>,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(contentAlignment = Alignment.Center) {
            MorphingShape(
                shapes = shapes,
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.size(160.dp),
            )
            Icon(
                icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(56.dp),
            )
        }
        Spacer(Modifier.height(28.dp))
        Text(
            title,
            style = MaterialTheme.typography.headlineSmallEmphasized,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            body,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (action != null) {
            Spacer(Modifier.height(24.dp))
            action()
        }
    }
}
