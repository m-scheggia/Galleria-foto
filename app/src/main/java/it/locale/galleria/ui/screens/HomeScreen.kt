package it.locale.galleria.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsIgnoringVisibility
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Photo
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.ImageSearch
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Photo
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarState
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import it.locale.galleria.data.AppSettings
import it.locale.galleria.data.Library
import it.locale.galleria.data.MediaItem
import it.locale.galleria.ui.LocalHaptics
import it.locale.galleria.ui.common.EmptyState
import it.locale.galleria.ui.common.Format
import it.locale.galleria.ui.common.LocalIsTopScreen
import it.locale.galleria.ui.common.PageMotion
import it.locale.galleria.ui.common.SelectionActions
import it.locale.galleria.ui.common.SelectionTopBar
import it.locale.galleria.ui.common.selectionTitleAlpha
import it.locale.galleria.ui.common.SelectionState
import it.locale.galleria.ui.common.rememberCollapsingBarBehavior
import it.locale.galleria.ui.common.scrollToTop
import it.locale.galleria.ui.grid.GridHost
import it.locale.galleria.ui.grid.MediaGrid
import it.locale.galleria.ui.grid.groupModeFor
import it.locale.galleria.ui.grid.rememberGridModel
import it.locale.galleria.ui.viewer.ViewerMode
import it.locale.galleria.ui.viewer.ViewerRequest

@Composable
fun HomeScreen(
    library: State<Library>,
    settings: AppSettings,
    partialAccess: Boolean,
    onManageAccess: () -> Unit,
    onOpenAlbum: (AlbumKind) -> Unit,
    onCreateAlbum: (String) -> Unit,
    onAddPhotos: (AlbumKind.Folder) -> Unit,
    onDeleteAlbum: (AlbumKind.Folder) -> Unit,
    onOpenSettings: () -> Unit,
    openViewer: (ViewerRequest) -> Unit,
) {
    val haptics = LocalHaptics.current
    val scope = rememberCoroutineScope()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val photosGrid = rememberLazyGridState()
    val host = remember(photosGrid) { GridHost(photosGrid) }
    val albumsGrid = rememberLazyGridState()
    val selection = remember { SelectionState() }
    val photos = remember { derivedStateOf { library.value.all } }
    // Lo stato delle barre vive qui, così resta allineato alle griglie anche cambiando tab.
    val photosBar = rememberTopAppBarState()
    val albumsBar = rememberTopAppBarState()
    val motionScheme = MaterialTheme.motionScheme
    // Ricerca intelligente: lo stato vive qui per sopravvivere al cambio di tab.
    var searchQuery by rememberSaveable { mutableStateOf("") }
    val searchGrid = rememberLazyGridState()
    val searchHost = remember(searchGrid) { GridHost(searchGrid) }
    val exploreGrid = rememberLazyGridState()
    val searchSelection = remember { SelectionState() }
    val searchBar = rememberTopAppBarState()
    var searchFocusRequests by remember { mutableIntStateOf(0) }

    LaunchedEffect(library.value) {
        if (selection.active) selection.retainOnly(library.value.all.mapTo(HashSet()) { it.id })
    }
    // Secondo tocco sulla tab: torna all'inizio. Altri tocchi durante il movimento non lo fanno ripartire.
    val topJob = remember { arrayOfNulls<Job>(1) }
    fun backToTop(grid: LazyGridState, bar: TopAppBarState) {
        if (topJob[0]?.isActive == true || (!grid.canScrollBackward && bar.collapsedFraction == 0f)) return
        haptics.step()
        topJob[0] = scope.launch { scrollToTop(grid, bar) }
    }
    // Cambiando tab la griglia esce dallo schermo: il movimento si interrompe.
    LaunchedEffect(tab) { topJob[0]?.cancel() }

    val isTop = LocalIsTopScreen.current
    BackHandler(isTop && selection.active) { selection.clear() }
    BackHandler(isTop && !selection.active && tab != 0) { tab = 0 }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        bottomBar = {
            ShortNavigationBar(windowInsets = WindowInsets.navigationBarsIgnoringVisibility) {
                ShortNavigationBarItem(
                    selected = tab == 0,
                    onClick = {
                        if (tab != 0) {
                            haptics.click()
                            searchSelection.clear()
                            tab = 0
                        } else {
                            backToTop(photosGrid, photosBar)
                        }
                    },
                    icon = { Icon(if (tab == 0) Icons.Rounded.Photo else Icons.Outlined.Photo, null) },
                    label = { Text("Foto") },
                )
                ShortNavigationBarItem(
                    selected = tab == 1,
                    onClick = {
                        if (tab != 1) {
                            haptics.click()
                            selection.clear()
                            searchSelection.clear()
                            tab = 1
                        } else {
                            backToTop(albumsGrid, albumsBar)
                        }
                    },
                    icon = { Icon(if (tab == 1) Icons.Rounded.PhotoLibrary else Icons.Outlined.PhotoLibrary, null) },
                    label = { Text("Album") },
                )
                ShortNavigationBarItem(
                    selected = tab == 2,
                    onClick = {
                        if (tab != 2) {
                            haptics.click()
                            selection.clear()
                            tab = 2
                        } else {
                            // Secondo tocco sulla tab: apre subito la tastiera.
                            haptics.step()
                            searchFocusRequests++
                        }
                    },
                    icon = {
                        // La lente "si accende" con una piccola rotazione a molla quando la tab è attiva.
                        val turn by animateFloatAsState(
                            if (tab == 2) 1f else 0f,
                            motionScheme.fastSpatialSpec(),
                            label = "searchIcon",
                        )
                        Icon(
                            if (tab == 2) Icons.Rounded.ImageSearch else Icons.Outlined.Search,
                            null,
                            Modifier.graphicsLayer { rotationZ = -12f * (1f - turn) },
                        )
                    },
                    label = { Text("Cerca") },
                )
            }
        },
    ) { inner ->
        val bottom = inner.calculateBottomPadding()
        AnimatedContent(
            targetState = tab,
            transitionSpec = { PageMotion.fadeThrough() },
            label = "tabs",
        ) { t ->
            if (t == 2) {
                SearchTab(
                    library = library.value,
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    host = searchHost,
                    exploreGrid = exploreGrid,
                    selection = searchSelection,
                    barState = searchBar,
                    focusRequests = searchFocusRequests,
                    columns = settings.gridColumns,
                    onColumns = { settings.gridColumns = it.coerceIn(AppSettings.MIN_COLUMNS, AppSettings.MAX_COLUMNS) },
                    openViewer = openViewer,
                    bottomPadding = bottom,
                )
            } else if (t == 0) {
                PhotosTab(
                    library = library.value,
                    host = host,
                    selection = selection,
                    columns = settings.gridColumns,
                    onColumns = { settings.gridColumns = it.coerceIn(AppSettings.MIN_COLUMNS, AppSettings.MAX_COLUMNS) },
                    onOpen = { item ->
                        val list = photos.value
                        val index = list.indexOfFirst { it.id == item.id }
                        if (index >= 0) openViewer(ViewerRequest(photos, index, host, ViewerMode.Library))
                    },
                    partialAccess = partialAccess,
                    onManageAccess = onManageAccess,
                    onOpenSettings = onOpenSettings,
                    bottomPadding = bottom,
                    barState = photosBar,
                )
            } else {
                AlbumsTab(
                    library = library.value,
                    gridState = albumsGrid,
                    barState = albumsBar,
                    partialAccess = partialAccess,
                    onManageAccess = onManageAccess,
                    onOpenAlbum = onOpenAlbum,
                    onCreateAlbum = onCreateAlbum,
                    onAddPhotos = onAddPhotos,
                    onDeleteAlbum = onDeleteAlbum,
                    onOpenSettings = onOpenSettings,
                    bottomPadding = bottom,
                )
            }
        }
    }
}

@Composable
private fun PhotosTab(
    library: Library,
    host: GridHost,
    selection: SelectionState,
    columns: Int,
    onColumns: (Int) -> Unit,
    onOpen: (MediaItem) -> Unit,
    partialAccess: Boolean,
    onManageAccess: () -> Unit,
    onOpenSettings: () -> Unit,
    bottomPadding: Dp,
    barState: TopAppBarState,
) {
    val haptics = LocalHaptics.current
    // Stesso comportamento degli album: titolo grande che si riduce scorrendo e barra sempre visibile.
    val behavior = rememberCollapsingBarBehavior(host.gridState, barState)
    host.bar = barState
    val model = rememberGridModel(library.all, groupModeFor(columns))

    Scaffold(
        modifier = Modifier.nestedScroll(behavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets(0),
        topBar = {
            Box {
                val titleAlpha = selectionTitleAlpha(selection)
                LargeFlexibleTopAppBar(
                    title = {
                        Text("Galleria", Modifier.graphicsLayer { alpha = titleAlpha })
                    },
                    subtitle = {
                        if (library.loaded && library.all.isNotEmpty()) {
                            Text(
                                Format.count(library.all.size, "elemento", "elementi"),
                                Modifier.graphicsLayer { alpha = titleAlpha },
                            )
                        }
                    },
                    actions = {
                        if (partialAccess) {
                            IconButton(
                                onClick = {
                                    haptics.click()
                                    onManageAccess()
                                },
                                shapes = IconButtonDefaults.shapes(),
                            ) {
                                Icon(Icons.Rounded.Lock, contentDescription = "Accesso limitato: scegli altre foto")
                            }
                        }
                        IconButton(
                            onClick = {
                                haptics.click()
                                onOpenSettings()
                            },
                            shapes = IconButtonDefaults.shapes(),
                        ) {
                            Icon(Icons.Rounded.Settings, contentDescription = "Impostazioni")
                        }
                    },
                    scrollBehavior = behavior,
                    windowInsets = WindowInsets.statusBarsIgnoringVisibility,
                )
                // Come prima: in selezione compare in dissolvenza la barra compatta colorata.
                SelectionTopBar(selection)
            }
        },
    ) { inner ->
        Box(Modifier.fillMaxSize()) {
            when {
                !library.loaded || (model == null && library.all.isNotEmpty()) -> LoadingIndicator(
                    Modifier
                        .align(Alignment.Center)
                        .padding(bottom = bottomPadding),
                )
                library.all.isEmpty() -> EmptyState(
                    title = "Nessuna foto",
                    body = "Le foto e i video che scatti o salvi sul telefono compariranno qui.",
                    icon = Icons.Outlined.Photo,
                    shapes = listOf(MaterialShapes.Cookie9Sided, MaterialShapes.Flower, MaterialShapes.Clover4Leaf),
                    modifier = Modifier.padding(top = inner.calculateTopPadding()),
                )
                model != null -> MediaGrid(
                    model = model,
                    host = host,
                    selection = selection,
                    baseColumns = columns,
                    onColumnsChange = onColumns,
                    onOpen = onOpen,
                    contentPadding = PaddingValues(
                        top = inner.calculateTopPadding(),
                        bottom = bottomPadding + 12.dp,
                    ),
                )
            }

            SelectionActions(
                selection = selection,
                trash = false,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = bottomPadding + 16.dp),
            )
        }
    }
}
