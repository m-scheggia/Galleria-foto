package it.rullino.galleria.feature.indexing

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import it.rullino.galleria.data.media.MediaItem
import it.rullino.galleria.ui.components.MediaThumbnail
import it.rullino.galleria.ui.theme.RullinoDimens

private const val Columns = 4

/**
 * Griglia scheletro: tante celle quanti sono gli elementi reali (fino a [cells]);
 * la cella i mostra la miniatura quando [revealed] supera i. Le righe in basso sfumano.
 */
@Composable
fun SkeletonGrid(
    cells: Int,
    revealed: () -> Int,
    preview: List<MediaItem>,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(Columns),
        contentPadding = contentPadding,
        userScrollEnabled = false,
        horizontalArrangement = Arrangement.spacedBy(RullinoDimens.GridSpacing),
        verticalArrangement = Arrangement.spacedBy(RullinoDimens.GridSpacing),
        modifier = modifier
            .padding(horizontal = 8.dp)
            .clip(RoundedCornerShape(RullinoDimens.GridContainerCorner)),
    ) {
        items(count = cells, key = { it }, contentType = { "skeleton" }) { index ->
            val row = index / Columns
            val skeletonAlpha = when {
                row < 2 -> 1f
                row < 3 -> 0.6f
                else -> 0.3f
            }
            SkeletonCell(
                item = preview.getOrNull(index),
                isRevealed = { revealed() > index },
                skeletonAlpha = skeletonAlpha,
            )
        }
    }
}

@Composable
private fun SkeletonCell(item: MediaItem?, isRevealed: () -> Boolean, skeletonAlpha: Float) {
    val shape = RoundedCornerShape(RullinoDimens.GridCellCorner)
    val spec = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
    val appear = remember { Animatable(0f) }
    // Ricompone solo quando la cella passa da scheletro a miniatura, non a ogni passo del contatore.
    val show by remember(item) { derivedStateOf { item != null && isRevealed() } }
    LaunchedEffect(show) { if (show) appear.animateTo(1f, spec) }

    Box(
        Modifier
            .aspectRatio(1f)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = skeletonAlpha)),
    ) {
        if (item != null && show) {
            // Entra da scala 0,6 con la molla fast spatial, come nel prototipo.
            MediaThumbnail(
                item = item,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val p = appear.value
                        val s = 0.6f + 0.4f * p
                        scaleX = s
                        scaleY = s
                        alpha = p.coerceIn(0f, 1f)
                    },
            )
        }
    }
}
