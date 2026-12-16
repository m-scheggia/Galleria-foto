package it.rullino.galleria.feature.memories

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import it.rullino.galleria.R
import it.rullino.galleria.ui.components.LargeTitle
import it.rullino.galleria.ui.components.TabPage
import it.rullino.galleria.ui.components.isScrolledPastTitle
import kotlinx.coroutines.launch

/** Tab Ricordi — segnaposto (fase 07). */
@Composable
fun MemoriesScreen(onOpenMemory: (Long) -> Unit) {
    val title = stringResource(R.string.tab_memories)
    val listState = rememberLazyListState()
    val scrolled by listState.isScrolledPastTitle()
    val scope = rememberCoroutineScope()

    TabPage(
        title = title,
        showTitlePill = scrolled,
        onScrollToTop = { scope.launch { listState.animateScrollToItem(0) } },
    ) { padding ->
        LazyColumn(
            state = listState,
            contentPadding = padding,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "title", contentType = "title") { LargeTitle(title) }
            items(count = 20, key = { it }, contentType = { "memory" }) { index ->
                Surface(
                    onClick = { onOpenMemory(index.toLong()) },
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .fillMaxWidth()
                        .height(200.dp),
                ) {
                    Box(contentAlignment = Alignment.BottomStart) {
                        Text(
                            text = stringResource(R.string.placeholder_memory, index + 1),
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.padding(20.dp),
                        )
                    }
                }
            }
        }
    }
}
