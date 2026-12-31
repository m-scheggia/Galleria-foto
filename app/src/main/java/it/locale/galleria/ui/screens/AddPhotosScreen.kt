package it.locale.galleria.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.outlined.Photo
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import it.locale.galleria.data.Albums
import it.locale.galleria.data.AppSettings
import it.locale.galleria.data.Library
import it.locale.galleria.ui.LocalHaptics
import it.locale.galleria.ui.LocalMediaActions
import it.locale.galleria.ui.common.EmptyState
import it.locale.galleria.ui.common.LocalIsTopScreen
import it.locale.galleria.ui.common.SelectionState
import it.locale.galleria.ui.common.SelectionTopBar
import it.locale.galleria.ui.common.rememberCollapsingBarBehavior
import it.locale.galleria.ui.common.selectionTitleAlpha
import it.locale.galleria.ui.grid.GridHost
import it.locale.galleria.ui.grid.MediaGrid
import it.locale.galleria.ui.grid.groupModeFor
import it.locale.galleria.ui.grid.rememberGridModel

/** Scelta delle foto da mettere in [album]: qui il tocco seleziona, invece di aprire. */
@Composable
fun AddPhotosScreen(
    album: AlbumKind.Folder,
    library: State<Library>,
    settings: AppSettings,
    onBack: () -> Unit,
) {
    val haptics = LocalHaptics.current
    val actions = LocalMediaActions.current
    val items by remember(album) {
        derivedStateOf {
            library.value.all.filter { it.bucketId != album.id && Albums.accepts(album.path, it.isVideo) }
        }
    }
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
    val motion = MaterialTheme.motionScheme

    Scaffold(
        modifier = Modifier.nestedScroll(behavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets(0),
        topBar = {
            Box {
                val titleAlpha = selectionTitleAlpha(selection)
                LargeFlexibleTopAppBar(
                    title = {
                        Text(
                            "Aggiungi a «${album.name}»",
                            Modifier.graphicsLayer { alpha = titleAlpha },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    subtitle = {
                        Text("Tocca le foto e i video da aggiungere", Modifier.graphicsLayer { alpha = titleAlpha })
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = {
                                haptics.click()
                                onBack()
                            },
                            shapes = IconButtonDefaults.shapes(),
                        ) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Indietro") }
                    },
                    scrollBehavior = behavior,
                    windowInsets = WindowInsets.statusBarsIgnoringVisibility,
                )
                SelectionTopBar(selection)
            }
        },
    ) { inner ->
        val navBottom = WindowInsets.navigationBarsIgnoringVisibility.asPaddingValues().calculateBottomPadding()
        Box(Modifier.fillMaxSize()) {
            when {
                !library.value.loaded || (model == null && items.isNotEmpty()) ->
                    LoadingIndicator(Modifier.align(Alignment.Center))
                items.isEmpty() -> EmptyState(
                    title = "Niente da aggiungere",
                    body = "Tutte le foto e i video disponibili sono già in questo album.",
                    icon = Icons.Outlined.Photo,
                    shapes = listOf(MaterialShapes.Cookie9Sided, MaterialShapes.Flower, MaterialShapes.Gem),
                    modifier = Modifier.padding(top = inner.calculateTopPadding()),
                )
                model != null -> MediaGrid(
                    model = model,
                    host = host,
                    selection = selection,
                    baseColumns = columns,
                    onColumnsChange = {
                        settings.gridColumns = it.coerceIn(AppSettings.MIN_COLUMNS, AppSettings.MAX_COLUMNS)
                    },
                    onOpen = { item ->
                        haptics.toggleOn()
                        selection.toggle(item)
                    },
                    contentPadding = PaddingValues(
                        top = inner.calculateTopPadding(),
                        // Spazio per la barra flottante: anche l'ultima riga resta toccabile.
                        bottom = navBottom + 96.dp,
                    ),
                )
            }
            AnimatedVisibility(
                visible = selection.active,
                enter = slideInVertically(motion.defaultSpatialSpec()) { it * 2 } + fadeIn(motion.defaultEffectsSpec()),
                exit = slideOutVertically(motion.fastSpatialSpec()) { it * 2 } + fadeOut(motion.fastEffectsSpec()),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = navBottom + 16.dp),
            ) {
                fun add(copy: Boolean) {
                    haptics.click()
                    actions.addToAlbum(selection.items, album.path, copy) {
                        selection.clear()
                        onBack()
                    }
                }
                HorizontalFloatingToolbar(
                    expanded = true,
                    colors = FloatingToolbarDefaults.vibrantFloatingToolbarColors(),
                ) {
                    TextButton(
                        onClick = { add(copy = true) },
                        shapes = ButtonDefaults.shapes(),
                        colors = ButtonDefaults.textButtonColors(contentColor = LocalContentColor.current),
                    ) {
                        Icon(Icons.Rounded.ContentCopy, null, Modifier.size(ButtonDefaults.IconSize))
                        Spacer(Modifier.size(ButtonDefaults.IconSpacing))
                        Text("Copia qui")
                    }
                    Button(onClick = { add(copy = false) }, shapes = ButtonDefaults.shapes()) {
                        Icon(Icons.AutoMirrored.Rounded.DriveFileMove, null, Modifier.size(ButtonDefaults.IconSize))
                        Spacer(Modifier.size(ButtonDefaults.IconSpacing))
                        Text("Sposta qui")
                    }
                }
            }
        }
    }
}
