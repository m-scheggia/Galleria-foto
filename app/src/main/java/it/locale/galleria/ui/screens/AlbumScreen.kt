package it.locale.galleria.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsIgnoringVisibility
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Photo
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.locale.galleria.data.AppSettings
import it.locale.galleria.data.Library
import it.locale.galleria.data.MediaItem
import it.locale.galleria.ui.LocalHaptics
import it.locale.galleria.ui.LocalMediaActions
import it.locale.galleria.ui.common.CollapsingBarTitle
import it.locale.galleria.ui.common.EmptyState
import it.locale.galleria.ui.common.Format
import it.locale.galleria.ui.common.LocalIsTopScreen
import it.locale.galleria.ui.common.SelectionActions
import it.locale.galleria.ui.common.SelectionState
import it.locale.galleria.ui.common.SelectionTopBar
import it.locale.galleria.ui.common.rememberCollapsingBarBehavior
import it.locale.galleria.ui.common.selectionTitleAlpha
import it.locale.galleria.ui.grid.GridHost
import it.locale.galleria.ui.grid.MediaGrid
import it.locale.galleria.ui.grid.groupModeFor
import it.locale.galleria.ui.grid.rememberGridModel
import it.locale.galleria.ui.viewer.ViewerMode
import it.locale.galleria.ui.viewer.ViewerRequest

@Composable
fun AlbumScreen(
    kind: AlbumKind,
    library: State<Library>,
    trash: State<List<MediaItem>?>,
    settings: AppSettings,
    onRequestTrash: () -> Unit,
    onAddPhotos: (AlbumKind.Folder) -> Unit,
    onDeleteAlbum: (AlbumKind.Folder) -> Unit,
    onBack: () -> Unit,
    openViewer: (ViewerRequest) -> Unit,
) {
    val haptics = LocalHaptics.current
    val actions = LocalMediaActions.current
    val isTrash = kind is AlbumKind.Trash
    LaunchedEffect(isTrash) { if (isTrash) onRequestTrash() }

    // Le foto eliminate da Samsung Gallery stanno in un cestino a parte, leggibile solo con un permesso.
    var canReadSamsung by remember { mutableStateOf(actions.canReadSamsungTrash()) }
    LifecycleResumeEffect(Unit) {
        canReadSamsung = actions.canReadSamsungTrash()
        onPauseOrDispose { }
    }
    val hiddenTrash by actions.hiddenTrash.collectAsStateWithLifecycle()
    val samsungHint = isTrash &&!canReadSamsung && !settings.samsungTrashHintDismissed && actions.hasSamsungTrash
    var hintHeight by remember { mutableIntStateOf(0) }

    val itemsState = remember(kind) {
        derivedStateOf {
            val lib = library.value
            when (kind) {
                is AlbumKind.Folder -> lib.all.filter { it.bucketId == kind.id }
                AlbumKind.Favorites -> lib.favorites
                AlbumKind.Videos -> lib.videos
                AlbumKind.Trash -> trash.value.orEmpty()
            }
        }
    }
    val items = itemsState.value
    val loaded = if (isTrash) trash.value != null else library.value.loaded

    val gridState = rememberLazyGridState()
    val host = remember(gridState) { GridHost(gridState) }
    val selection = remember { SelectionState() }
    BackHandler(LocalIsTopScreen.current && selection.active) { selection.clear() }
    LaunchedEffect(items) {
        if (selection.active) selection.retainOnly(items.mapTo(HashSet()) { it.id })
    }

    val columns = settings.gridColumns
    val model = rememberGridModel(items, groupModeFor(columns))
    val behavior = rememberCollapsingBarBehavior(gridState)
    host.bar = behavior.state

    val title = when (kind) {
        is AlbumKind.Folder -> kind.name
        AlbumKind.Favorites -> "Preferiti"
        AlbumKind.Videos -> "Video"
        AlbumKind.Trash -> "Cestino"
    }
    val subtitle = when {
        !loaded -> ""
        isTrash -> "Eliminati definitivamente dopo 30 giorni"
        else -> Format.count(items.size, "elemento", "elementi")
    }

    Scaffold(
        modifier = Modifier.nestedScroll(behavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets(0),
        topBar = {
            Box {
                val titleAlpha = selectionTitleAlpha(selection)
                LargeFlexibleTopAppBar(
                    title = { CollapsingBarTitle(title, Modifier.graphicsLayer { alpha = titleAlpha }) },
                    subtitle = {
                        if (subtitle.isNotEmpty()) Text(subtitle, Modifier.graphicsLayer { alpha = titleAlpha })
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = {
                                haptics.click()
                                onBack()
                            },
                            shapes = IconButtonDefaults.shapes(),
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Indietro")
                        }
                    },
                    actions = {
                        if (isTrash && (items.isNotEmpty() || hiddenTrash.isNotEmpty())) {
                            TextButton(
                                onClick = {
                                    haptics.click()
                                    actions.emptyTrash()
                                },
                                shapes = ButtonDefaults.shapes(),
                            ) { Text("Svuota") }
                        }
                        // Il menu sparisce se l'album non esiste più (svuotato: le cartelle vuote non sono album).
                        if (kind is AlbumKind.Folder && library.value.albums.any { it.id == kind.id }) {
                            var menu by remember { mutableStateOf(false) }
                            Box {
                                IconButton(
                                    onClick = {
                                        haptics.click()
                                        menu = true
                                    },
                                    shapes = IconButtonDefaults.shapes(),
                                ) { Icon(Icons.Rounded.MoreVert, contentDescription = "Opzioni album") }
                                AlbumMenu(
                                    expanded = menu,
                                    onDismiss = { menu = false },
                                    onAddPhotos = if (kind.canReceive) ({ onAddPhotos(kind) }) else null,
                                    onDelete = { onDeleteAlbum(kind) },
                                )
                            }
                        }
                    },
                    scrollBehavior = behavior,
                    windowInsets = WindowInsets.statusBarsIgnoringVisibility,
                )
                // In selezione compare in dissolvenza la barra compatta colorata, come nella home.
                SelectionTopBar(selection)
            }
        },
    ) { inner ->
        val navBottom = WindowInsets.navigationBarsIgnoringVisibility.asPaddingValues().calculateBottomPadding()
        Box(Modifier.fillMaxSize()) {
            when {
                !loaded || (model == null && items.isNotEmpty()) -> LoadingIndicator(Modifier.align(Alignment.Center))
                items.isEmpty() -> EmptyState(
                    title = when (kind) {
                        AlbumKind.Favorites -> "Nessun preferito"
                        AlbumKind.Videos -> "Nessun video"
                        AlbumKind.Trash -> if (hiddenTrash.isEmpty()) "Il cestino è vuoto" else "Nessuna foto da mostrare"
                        else -> "Album vuoto"
                    },
                    body = when (kind) {
                        AlbumKind.Favorites -> "Tocca il cuore mentre guardi una foto per ritrovarla qui."
                        AlbumKind.Trash ->
                            if (hiddenTrash.isEmpty()) "Gli elementi eliminati restano qui per 30 giorni prima di sparire."
                            else "Nel cestino di Samsung Gallery ci sono ancora file che Galleria non può mostrare. " +
                                "Tocca Svuota per eliminarli."
                        is AlbumKind.Folder -> "Aggiungi le prime foto: puoi anche selezionarle dalla pagina Foto."
                        else -> "Non ci sono elementi da mostrare."
                    },
                    icon = when (kind) {
                        AlbumKind.Favorites -> Icons.Outlined.FavoriteBorder
                        AlbumKind.Videos -> Icons.Outlined.PlayCircle
                        AlbumKind.Trash -> Icons.Outlined.Delete
                        else -> Icons.Outlined.Photo
                    },
                    shapes = when (kind) {
                        AlbumKind.Favorites -> listOf(MaterialShapes.Heart, MaterialShapes.Puffy, MaterialShapes.Cookie6Sided)
                        AlbumKind.Trash -> listOf(MaterialShapes.Clover4Leaf, MaterialShapes.SoftBurst, MaterialShapes.Pill)
                        else -> listOf(MaterialShapes.Cookie9Sided, MaterialShapes.Flower, MaterialShapes.Gem)
                    },
                    modifier = Modifier.padding(top = inner.calculateTopPadding()),
                    action = if (kind is AlbumKind.Folder && kind.canReceive) {
                        {
                            Button(
                                onClick = {
                                    haptics.click()
                                    onAddPhotos(kind)
                                },
                                shapes = ButtonDefaults.shapes(),
                            ) {
                                Icon(Icons.Rounded.AddPhotoAlternate, null, Modifier.size(ButtonDefaults.IconSize))
                                Spacer(Modifier.size(ButtonDefaults.IconSpacing))
                                Text("Aggiungi foto")
                            }
                        }
                    } else {
                        null
                    },
                )
                model != null -> MediaGrid(
                    model = model,
                    host = host,
                    selection = selection,
                    baseColumns = columns,
                    onColumnsChange = { settings.gridColumns = it.coerceIn(AppSettings.MIN_COLUMNS, AppSettings.MAX_COLUMNS) },
                    onOpen = { item ->
                        val index = itemsState.value.indexOfFirst { it.id == item.id }
                        if (index >= 0) {
                            openViewer(
                                ViewerRequest(
                                    items = itemsState,
                                    startIndex = index,
                                    host = host,
                                    mode = if (isTrash) ViewerMode.Trash else ViewerMode.Library,
                                ),
                            )
                        }
                    },
                    contentPadding = PaddingValues(
                        top = inner.calculateTopPadding(),
                        bottom = navBottom + 12.dp +
                            if (samsungHint) with(LocalDensity.current) { hintHeight.toDp() } + 16.dp else 0.dp,
                    ),
                )
            }
            if (samsungHint && !selection.active) {
                Box(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .padding(start = 16.dp, end = 16.dp, bottom = navBottom + 16.dp)
                        .onSizeChanged { hintHeight = it.height },
                ) {
                    HintCard(
                        icon = Icons.Rounded.Delete,
                        title = "Mancano delle foto?",
                        body = "Samsung Gallery tiene le foto eliminate in un cestino separato. " +
                            "Per vederle anche qui serve l'accesso a tutti i file.",
                        action = "Consenti",
                        onAction = { actions.requestSamsungTrash() },
                        onDismiss = { settings.samsungTrashHintDismissed = true },
                    )
                }
            }
            SelectionActions(
                selection = selection,
                trash = isTrash,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = navBottom + 16.dp),
            )
        }
    }
}
