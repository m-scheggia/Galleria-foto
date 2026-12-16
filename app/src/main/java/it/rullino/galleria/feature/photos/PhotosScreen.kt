package it.rullino.galleria.feature.photos

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemContentType
import androidx.paging.compose.itemKey
import it.rullino.galleria.R
import it.rullino.galleria.data.media.MediaAccess
import it.rullino.galleria.data.media.MediaListItem
import it.rullino.galleria.feature.access.AccessDeniedContent
import it.rullino.galleria.ui.components.BottomBarSpace
import it.rullino.galleria.ui.components.MediaThumbnail
import it.rullino.galleria.ui.components.TabPage
import it.rullino.galleria.ui.components.OverflowItem
import it.rullino.galleria.ui.components.OverflowMenu
import it.rullino.galleria.ui.components.rememberMediaAccessRequest
import it.rullino.galleria.ui.theme.RullinoDimens

/** Tab Foto: foto e video reali dal più recente, raggruppati per giorno (la fase 02 completa la griglia). */
@Composable
fun PhotosScreen(
    onOpenItem: (Long) -> Unit,
    onOpenSettings: () -> Unit,
    viewModel: PhotosViewModel = hiltViewModel(),
) {
    val access by viewModel.access.collectAsStateWithLifecycle()
    val request = rememberMediaAccessRequest { viewModel.onPermissionResult() }

    if (access == MediaAccess.Denied) {
        // Accesso tolto dopo il primo avvio: stessa schermata, sopra la barra flottante.
        val nav = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        AccessDeniedContent(
            onAllowFull = request::askAgain,
            onChooseSome = request::askAgain,
            modifier = Modifier
                .statusBarsPadding()
                .padding(bottom = nav + BottomBarSpace),
        )
        return
    }

    val items = viewModel.media.collectAsLazyPagingItems()
    PhotosGrid(
        items = items,
        partial = access == MediaAccess.Partial,
        // Con accesso parziale la richiesta di sistema riapre la scelta delle foto.
        onChangeSelection = request::launch,
        onOpenItem = onOpenItem,
        onOpenSettings = onOpenSettings,
    )
}

@Composable
private fun PhotosGrid(
    items: LazyPagingItems<MediaListItem>,
    partial: Boolean,
    onChangeSelection: () -> Unit,
    onOpenItem: (Long) -> Unit,
    onOpenSettings: () -> Unit,
) {
    val cellShape = RoundedCornerShape(RullinoDimens.GridCellCorner)
    val placeholder = MaterialTheme.colorScheme.surfaceContainer

    TabPage(
        title = stringResource(R.string.tab_photos),
        actions = {
            OverflowMenu(listOf(OverflowItem(R.string.action_settings, R.drawable.ic_settings, onOpenSettings)))
        },
    ) { padding ->
        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            contentPadding = padding,
            horizontalArrangement = Arrangement.spacedBy(RullinoDimens.GridSpacing),
            verticalArrangement = Arrangement.spacedBy(RullinoDimens.GridSpacing),
            modifier = Modifier
                .padding(horizontal = 8.dp)
                .clip(RoundedCornerShape(RullinoDimens.GridContainerCorner)),
        ) {
            if (partial) {
                item(key = "partial", span = { GridItemSpan(maxLineSpan) }, contentType = "banner") {
                    PartialAccessBanner(onChange = onChangeSelection)
                }
            }
            if (items.itemCount == 0 && items.loadState.refresh is LoadState.NotLoading) {
                item(key = "empty", span = { GridItemSpan(maxLineSpan) }, contentType = "empty") {
                    Text(
                        stringResource(R.string.photos_empty),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }
            items(
                count = items.itemCount,
                key = items.itemKey { it.key },
                contentType = items.itemContentType { if (it is MediaListItem.DayHeader) "day" else "cell" },
                span = { index ->
                    GridItemSpan(if (items.peek(index) is MediaListItem.DayHeader) maxLineSpan else 1)
                },
            ) { index ->
                when (val entry = items[index]) {
                    is MediaListItem.DayHeader -> DayHeader(entry.day)
                    is MediaListItem.Media -> MediaThumbnail(
                        item = entry.item,
                        modifier = Modifier
                            .aspectRatio(1f)
                            .clip(cellShape)
                            .clickable { onOpenItem(entry.item.id) },
                    )
                    // Segnaposto finché la pagina non è caricata.
                    null -> Box(Modifier.aspectRatio(1f).clip(cellShape).background(placeholder))
                }
            }
        }
    }
}
