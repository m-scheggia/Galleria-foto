package it.locale.galleria.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.graphics.shapes.RoundedPolygon
import androidx.lifecycle.compose.LifecycleResumeEffect
import it.locale.galleria.GalleryApp
import it.locale.galleria.data.Album
import it.locale.galleria.data.Library
import it.locale.galleria.ui.LocalHaptics
import it.locale.galleria.ui.LocalMediaActions
import it.locale.galleria.ui.common.AlbumCover
import it.locale.galleria.ui.common.AlbumNameDialog
import it.locale.galleria.ui.common.Format
import it.locale.galleria.ui.common.albumCount
import it.locale.galleria.ui.common.rememberCollapsingBarBehavior

@Composable
fun AlbumsTab(
    library: Library,
    gridState: LazyGridState,
    barState: TopAppBarState,
    partialAccess: Boolean,
    onManageAccess: () -> Unit,
    onOpenAlbum: (AlbumKind) -> Unit,
    onCreateAlbum: (String) -> Unit,
    onAddPhotos: (AlbumKind.Folder) -> Unit,
    onDeleteAlbum: (AlbumKind.Folder) -> Unit,
    onOpenSettings: () -> Unit,
    bottomPadding: Dp,
) {
    val haptics = LocalHaptics.current
    val actions = LocalMediaActions.current
    val settings = (androidx.compose.ui.platform.LocalContext.current.applicationContext as GalleryApp).settings
    val behavior = rememberCollapsingBarBehavior(gridState, barState)
    var canManage by remember { mutableStateOf(actions.canManageMedia()) }
    LifecycleResumeEffect(Unit) {
        canManage = actions.canManageMedia()
        onPauseOrDispose { }
    }
    var naming by rememberSaveable { mutableStateOf(false) }
    if (naming) {
        AlbumNameDialog(
            albums = library.albums,
            confirm = "Crea",
            onDismiss = { naming = false },
            onConfirm = {
                naming = false
                onCreateAlbum(it)
            },
        )
    }

    Scaffold(
        modifier = Modifier.nestedScroll(behavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets(0),
        topBar = {
            LargeFlexibleTopAppBar(
                title = { Text("Album") },
                subtitle = {
                    if (library.loaded) Text(Format.count(library.albums.size, "cartella", "cartelle"))
                },
                actions = {
                    if (library.loaded) {
                        FilledTonalIconButton(
                            onClick = {
                                haptics.click()
                                naming = true
                            },
                            shapes = IconButtonDefaults.shapes(),
                        ) { Icon(Icons.Rounded.Add, contentDescription = "Nuovo album") }
                    }
                    IconButton(
                        onClick = {
                            haptics.click()
                            onOpenSettings()
                        },
                        shapes = IconButtonDefaults.shapes(),
                    ) { Icon(Icons.Rounded.Settings, contentDescription = "Impostazioni") }
                },
                scrollBehavior = behavior,
                windowInsets = WindowInsets.statusBarsIgnoringVisibility,
            )
        },
    ) { inner ->
        if (!library.loaded) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { LoadingIndicator() }
            return@Scaffold
        }
        LazyVerticalGrid(
            columns = GridCells.Adaptive(150.dp),
            state = gridState,
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = inner.calculateTopPadding() + 4.dp,
                bottom = bottomPadding + 24.dp,
            ),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            item(key = "collections", span = { GridItemSpan(maxLineSpan) }) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    CollectionTile(
                        label = "Preferiti",
                        count = library.favorites.size.toString(),
                        icon = Icons.Rounded.Favorite,
                        polygon = MaterialShapes.Heart,
                        container = MaterialTheme.colorScheme.tertiaryContainer,
                        content = MaterialTheme.colorScheme.onTertiaryContainer,
                    ) { onOpenAlbum(AlbumKind.Favorites) }
                    CollectionTile(
                        label = "Video",
                        count = library.videos.size.toString(),
                        icon = Icons.Rounded.PlayCircle,
                        polygon = MaterialShapes.Cookie9Sided,
                        container = MaterialTheme.colorScheme.primaryContainer,
                        content = MaterialTheme.colorScheme.onPrimaryContainer,
                    ) { onOpenAlbum(AlbumKind.Videos) }
                    CollectionTile(
                        label = "Cestino",
                        count = "",
                        icon = Icons.Rounded.Delete,
                        polygon = MaterialShapes.Clover4Leaf,
                        container = MaterialTheme.colorScheme.secondaryContainer,
                        content = MaterialTheme.colorScheme.onSecondaryContainer,
                    ) { onOpenAlbum(AlbumKind.Trash) }
                }
            }
            if (partialAccess) {
                item(key = "partial", span = { GridItemSpan(maxLineSpan) }) {
                    HintCard(
                        icon = Icons.Rounded.Lock,
                        title = "Accesso a foto selezionate",
                        body = "Vedi solo le foto che hai scelto. Puoi aggiungerne altre o consentire l'accesso a tutte.",
                        action = "Gestisci",
                        onAction = onManageAccess,
                    )
                }
            }
            if (!canManage && !settings.manageMediaHintDismissed) {
                item(key = "manage", span = { GridItemSpan(maxLineSpan) }) {
                    HintCard(
                        icon = Icons.Rounded.AdminPanelSettings,
                        title = "Meno conferme",
                        body = "Consenti a Galleria di gestire i contenuti multimediali: cestino e preferiti senza la conferma di sistema ogni volta.",
                        action = "Consenti",
                        onAction = { actions.requestManageMedia() },
                        onDismiss = { settings.manageMediaHintDismissed = true },
                    )
                }
            }
            item(key = "folders", span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    "Cartelle sul dispositivo",
                    style = MaterialTheme.typography.titleMediumEmphasized,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
            items(library.albums, key = { it.id }) { album ->
                val folder = AlbumKind.Folder(album)
                AlbumCard(
                    album = album,
                    onClick = {
                        haptics.click()
                        onOpenAlbum(folder)
                    },
                    onAddPhotos = if (folder.canReceive) ({ onAddPhotos(folder) }) else null,
                    onDelete = { onDeleteAlbum(folder) },
                    modifier = Modifier.animateItem(),
                )
            }
        }
    }
}

/** Collezione con contenitore a forma Material espressiva che ruota e si comprime alla pressione. */
@Composable
private fun CollectionTile(
    label: String,
    count: String,
    icon: ImageVector,
    polygon: RoundedPolygon,
    container: Color,
    content: Color,
    onClick: () -> Unit,
) {
    val haptics = LocalHaptics.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val press by animateFloatAsState(
        if (pressed) 1f else 0f,
        MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "press",
    )
    val shape = polygon.toShape()
    Column(
        Modifier.clickable(interaction, indication = null, role = Role.Button) {
            haptics.click()
            onClick()
        },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .size(88.dp)
                .graphicsLayer {
                    rotationZ = 25f * press
                    val s = lerp(1f, 0.88f, press)
                    scaleX = s
                    scaleY = s
                }
                .background(container, shape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = content,
                modifier = Modifier
                    .size(34.dp)
                    .graphicsLayer { rotationZ = -25f * press },
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(label, style = MaterialTheme.typography.titleSmallEmphasized)
        if (count.isNotEmpty()) {
            Text(count, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/**
 * Copertina album: gli angoli si stringono alla pressione (shape morph espressivo).
 * Con la pressione prolungata si apre il menu dell'album.
 */
@Composable
private fun AlbumCard(
    album: Album,
    onClick: () -> Unit,
    onAddPhotos: (() -> Unit)?,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHaptics.current
    var menu by remember { mutableStateOf(false) }
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val press by animateFloatAsState(
        if (pressed) 1f else 0f,
        MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "press",
    )
    Column(
        modifier.combinedClickable(
            interactionSource = interaction,
            indication = null,
            role = Role.Button,
            onLongClickLabel = "Opzioni album",
            onLongClick = {
                haptics.longPress()
                menu = true
            },
            hapticFeedbackEnabled = false, // la vibrazione segue l'impostazione dell'app
            onClick = onClick,
        ),
    ) {
        AlbumMenu(menu, onDismiss = { menu = false }, onAddPhotos = onAddPhotos, onDelete = onDelete)
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .graphicsLayer {
                    val r = lerp(28.dp.toPx(), 12.dp.toPx(), press)
                    shape = RoundedCornerShape(r)
                    clip = true
                    val s = lerp(1f, 0.96f, press)
                    scaleX = s
                    scaleY = s
                },
        ) {
            AlbumCover(album, 512, Modifier.fillMaxSize())
        }
        Text(
            album.name,
            style = MaterialTheme.typography.titleSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 8.dp, start = 4.dp),
        )
        Text(
            albumCount(album),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp),
        )
    }
}

/** Azioni su un album, usate sia dalla griglia degli album sia dalla schermata dell'album. */
@Composable
fun AlbumMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    onAddPhotos: (() -> Unit)?,
    onDelete: () -> Unit,
) {
    val haptics = LocalHaptics.current
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss, shape = MaterialTheme.shapes.large) {
        if (onAddPhotos != null) {
            DropdownMenuItem(
                text = { Text("Aggiungi foto") },
                leadingIcon = { Icon(Icons.Rounded.AddPhotoAlternate, null) },
                onClick = {
                    haptics.click()
                    onDismiss()
                    onAddPhotos()
                },
            )
        }
        DropdownMenuItem(
            text = { Text("Elimina album") },
            leadingIcon = { Icon(Icons.Rounded.Delete, null) },
            onClick = {
                haptics.click()
                onDismiss()
                onDelete()
            },
        )
    }
}

@Composable
internal fun HintCard(
    icon: ImageVector,
    title: String,
    body: String,
    action: String,
    onAction: () -> Unit,
    onDismiss: (() -> Unit)? = null,
) {
    val haptics = LocalHaptics.current
    Card(
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(40.dp)
                        .background(MaterialTheme.colorScheme.secondaryContainer, MaterialShapes.Sunny.toShape()),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(icon, null, tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(20.dp))
                }
                Text(
                    title,
                    style = MaterialTheme.typography.titleMediumEmphasized,
                    modifier = Modifier.padding(start = 14.dp),
                )
            }
            Text(
                body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 10.dp),
            )
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                horizontalArrangement = Arrangement.End,
            ) {
                if (onDismiss != null) {
                    TextButton(
                        onClick = {
                            haptics.click()
                            onDismiss()
                        },
                        shapes = ButtonDefaults.shapes(),
                    ) { Text("Non ora") }
                }
                FilledTonalButton(
                    onClick = {
                        haptics.click()
                        onAction()
                    },
                    shapes = ButtonDefaults.shapes(),
                ) { Text(action) }
            }
        }
    }
}
