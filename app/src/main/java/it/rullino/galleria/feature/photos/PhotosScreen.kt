package it.rullino.galleria.feature.photos

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import it.rullino.galleria.R
import it.rullino.galleria.ui.components.LargeTitle
import it.rullino.galleria.ui.components.TabPage
import it.rullino.galleria.ui.components.TopPillButton
import it.rullino.galleria.ui.components.isScrolledPastTitle
import it.rullino.galleria.ui.theme.RullinoDimens
import kotlinx.coroutines.launch

private const val PlaceholderCount = 240

/** Tab Foto — segnaposto: griglia finta per provare titolo, pillola e barra (fase 02 la riempie). */
@Composable
fun PhotosScreen(
    onOpenItem: (Long) -> Unit,
    onOpenSettings: () -> Unit,
) {
    val title = stringResource(R.string.tab_photos)
    val gridState = rememberLazyGridState()
    val scrolled by gridState.isScrolledPastTitle()
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme

    TabPage(
        title = title,
        showTitlePill = scrolled,
        onScrollToTop = { scope.launch { gridState.animateScrollToItem(0) } },
        actions = {
            TopPillButton(R.drawable.ic_more_vert, stringResource(R.string.action_settings), onOpenSettings)
        },
    ) { padding ->
        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            state = gridState,
            contentPadding = padding,
            horizontalArrangement = Arrangement.spacedBy(RullinoDimens.GridSpacing),
            verticalArrangement = Arrangement.spacedBy(RullinoDimens.GridSpacing),
            modifier = Modifier
                .padding(horizontal = 8.dp)
                .clip(RoundedCornerShape(RullinoDimens.GridContainerCorner)),
        ) {
            item(key = "title", span = { GridItemSpan(maxLineSpan) }, contentType = "title") {
                LargeTitle(title, horizontalPadding = 12.dp)
            }
            items(count = PlaceholderCount, key = { it }, contentType = { "cell" }) { index ->
                val shade = (index % 7) / 7f
                Box(
                    Modifier
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(RullinoDimens.GridCellCorner))
                        .background(lerp(colors.surfaceContainerHigh, colors.primaryContainer, shade * 0.35f))
                        .clickable { onOpenItem(index.toLong()) },
                )
            }
        }
    }
}
