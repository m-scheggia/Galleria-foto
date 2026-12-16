package it.rullino.galleria.feature.albums

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import it.rullino.galleria.R
import it.rullino.galleria.ui.components.LargeTitle
import it.rullino.galleria.ui.components.TabPage
import it.rullino.galleria.ui.components.isScrolledPastTitle
import kotlinx.coroutines.launch

/** Tab Album — segnaposto (fase 05). */
@Composable
fun AlbumsScreen(onOpenAlbum: (Long) -> Unit) {
    val title = stringResource(R.string.tab_albums)
    val gridState = rememberLazyGridState()
    val scrolled by gridState.isScrolledPastTitle()
    val scope = rememberCoroutineScope()

    TabPage(
        title = title,
        showTitlePill = scrolled,
        onScrollToTop = { scope.launch { gridState.animateScrollToItem(0) } },
    ) { padding ->
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            state = gridState,
            contentPadding = padding,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.padding(horizontal = 16.dp),
        ) {
            item(key = "title", span = { GridItemSpan(maxLineSpan) }, contentType = "title") {
                LargeTitle(title, horizontalPadding = 4.dp)
            }
            items(count = 30, key = { it }, contentType = { "album" }) { index ->
                Column {
                    Surface(
                        onClick = { onOpenAlbum(index.toLong()) },
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                    ) {}
                    Text(
                        text = stringResource(R.string.placeholder_album, index + 1),
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(top = 8.dp, start = 4.dp),
                    )
                }
            }
        }
    }
}
