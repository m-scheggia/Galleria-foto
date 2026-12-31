package it.locale.galleria.ui.common

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.LibraryAdd
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import it.locale.galleria.ui.LocalHaptics
import it.locale.galleria.ui.LocalMediaActions

/** Numero che "rotola" in alto o in basso quando cambia. */
@Composable
fun SelectionCount(count: Int, modifier: Modifier = Modifier) {
    val shown = count.coerceAtLeast(1)
    val motion = MaterialTheme.motionScheme
    AnimatedContent(
        targetState = shown,
        transitionSpec = {
            val up = targetState > initialState
            (slideInVertically(motion.fastSpatialSpec()) { if (up) it else -it } + fadeIn()) togetherWith
                (slideOutVertically(motion.fastSpatialSpec()) { if (up) -it else it } + fadeOut())
        },
        modifier = modifier,
        label = "count",
    ) { n ->
        Text(
            if (n == 1) "1 selezionato" else "$n selezionati",
            style = MaterialTheme.typography.titleLargeEmphasized,
        )
    }
}

/**
 * Barra compatta della modalità selezione (contatore animato + annulla), che appare in dissolvenza
 * sopra la barra grande dello schermo. Sta sopra e non al suo posto, così l'altezza della barra
 * grande, e quindi la posizione della griglia, non cambia mentre si seleziona.
 */
@Composable
fun SelectionTopBar(selection: SelectionState, modifier: Modifier = Modifier) {
    val haptics = LocalHaptics.current
    val motion = MaterialTheme.motionScheme
    AnimatedVisibility(
        visible = selection.active,
        enter = fadeIn(motion.fastEffectsSpec()),
        exit = fadeOut(motion.fastEffectsSpec()),
        modifier = modifier,
    ) {
        TopAppBar(
            title = { SelectionCount(selection.count) },
            navigationIcon = {
                IconButton(
                    onClick = {
                        haptics.click()
                        selection.clear()
                    },
                    shapes = IconButtonDefaults.shapes(),
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Annulla selezione")
                }
            },
            windowInsets = WindowInsets.statusBarsIgnoringVisibility,
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            ),
        )
    }
}

/** Opacità del titolo grande: sparisce mentre la barra di selezione è visibile. */
@Composable
fun selectionTitleAlpha(selection: SelectionState): Float {
    val alpha by animateFloatAsState(
        targetValue = if (selection.active) 0f else 1f,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "titleAlpha",
    )
    return alpha
}

/** Barra degli strumenti flottante (Material 3 Expressive) con le azioni sulla selezione. */
@Composable
fun SelectionActions(
    selection: SelectionState,
    trash: Boolean,
    modifier: Modifier = Modifier,
) {
    val actions = LocalMediaActions.current
    AnimatedVisibility(
        visible = selection.active,
        enter = slideInVertically(MaterialTheme.motionScheme.defaultSpatialSpec()) { it * 2 } +
            fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()),
        exit = slideOutVertically(MaterialTheme.motionScheme.fastSpatialSpec()) { it * 2 } +
            fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()),
        modifier = modifier,
    ) {
        HorizontalFloatingToolbar(
            expanded = true,
            colors = FloatingToolbarDefaults.vibrantFloatingToolbarColors(),
        ) {
            if (trash) {
                ActionButton(Icons.Rounded.RestoreFromTrash, "Ripristina") {
                    actions.restore(selection.items) { selection.clear() }
                }
                ActionButton(Icons.Rounded.DeleteForever, "Elimina definitivamente") {
                    actions.deleteForever(selection.items) { selection.clear() }
                }
            } else {
                val allFavorite by remember(selection) {
                    androidx.compose.runtime.derivedStateOf {
                        selection.active && selection.items.all { it.isFavorite }
                    }
                }
                ActionButton(Icons.Rounded.Share, "Condividi") { actions.share(selection.items) }
                ActionButton(
                    if (allFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    if (allFavorite) "Rimuovi dai preferiti" else "Aggiungi ai preferiti",
                ) {
                    actions.setFavorite(selection.items, !allFavorite) { ok -> if (ok) selection.clear() }
                }
                ActionButton(Icons.Rounded.LibraryAdd, "Aggiungi ad album") {
                    actions.chooseAlbum(selection.items) { selection.clear() }
                }
                if (actions.privateArea.available) {
                    val inside = actions.privateArea.inside
                    ActionButton(
                        if (inside) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                        if (inside) "Riporta fuori" else "Nascondi",
                    ) { actions.hide(selection.items) { selection.clear() } }
                }
                ActionButton(Icons.Rounded.Delete, "Sposta nel cestino") {
                    actions.trash(selection.items) { selection.clear() }
                }
            }
        }
    }
}

@Composable
private fun ActionButton(icon: ImageVector, label: String, onClick: () -> Unit) {
    val haptics = LocalHaptics.current
    IconButton(
        onClick = {
            haptics.click()
            onClick()
        },
        shapes = IconButtonDefaults.shapes(),
    ) {
        Icon(icon, contentDescription = label)
    }
}
