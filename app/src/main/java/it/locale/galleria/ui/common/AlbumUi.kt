package it.locale.galleria.ui.common

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.LibraryAdd
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import it.locale.galleria.data.Album
import it.locale.galleria.data.Albums
import it.locale.galleria.ui.AlbumRequest
import it.locale.galleria.ui.LocalHaptics
import it.locale.galleria.ui.LocalMediaActions
import it.locale.galleria.ui.Transfer
import it.locale.galleria.ui.grid.MediaThumbnail
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Pannello "Aggiungi ad album" e avanzamento: si apre da qualsiasi schermata con MediaActions.chooseAlbum. */
@Composable
fun AlbumTransferHost(albums: List<Album>) {
    val actions = LocalMediaActions.current
    actions.albumRequest?.let { AddToAlbumSheet(it, albums) }
    actions.transfer?.let { TransferDialog(it) }
    HideHost()
    actions.deleteRequest?.let { DeleteForeverDialog(it.items.size, it.hidden.size, it.noTrash, actions::answerDelete) }
}

@Composable
private fun AddToAlbumSheet(request: AlbumRequest, albums: List<Album>) {
    val actions = LocalMediaActions.current
    val haptics = LocalHaptics.current
    val scope = rememberCoroutineScope()
    val sheet = rememberBottomSheetState(initialValue = SheetValue.Hidden)
    var copy by rememberSaveable { mutableStateOf(false) }
    var naming by rememberSaveable { mutableStateOf(false) }

    // Solo gli album in cui Android lascia mettere tutti gli elementi scelti, tranne quello dove sono già.
    val targets = remember(albums, request) {
        albums.filter { album ->
            Albums.onPrimaryStorage(album) &&
                request.items.all { Albums.accepts(album.relativePath, it.isVideo) } &&
                request.items.any { it.bucketId != album.id }
        }
    }

    fun choose(path: String) {
        naming = false
        scope.launch { sheet.hide() }.invokeOnCompletion {
            actions.closeAlbumChooser()
            actions.addToAlbum(request.items, path, copy, request.onDone)
        }
    }

    ModalBottomSheet(onDismissRequest = { actions.closeAlbumChooser() }, sheetState = sheet) {
        Column(Modifier.padding(horizontal = 24.dp)) {
            Text("Aggiungi ad album", style = MaterialTheme.typography.headlineSmallEmphasized)
            Text(
                Format.count(request.items.size, "elemento", "elementi"),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
            ) {
                listOf(false, true).forEach { isCopy ->
                    ToggleButton(
                        checked = copy == isCopy,
                        onCheckedChange = {
                            if (copy != isCopy) haptics.toggleOn()
                            copy = isCopy
                        },
                        shapes = if (isCopy) {
                            ButtonGroupDefaults.connectedTrailingButtonShapes()
                        } else {
                            ButtonGroupDefaults.connectedLeadingButtonShapes()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .semantics { role = Role.RadioButton },
                    ) {
                        Icon(
                            if (isCopy) Icons.Rounded.ContentCopy else Icons.AutoMirrored.Rounded.DriveFileMove,
                            null,
                            Modifier.size(ButtonDefaults.IconSize),
                        )
                        Spacer(Modifier.size(ButtonDefaults.IconSpacing))
                        Text(if (isCopy) "Copia" else "Sposta")
                    }
                }
            }
            Text(
                if (copy) "Crea un duplicato nell'album e lascia l'originale dov'è."
                else "Passa dall'album attuale a quello scelto, senza duplicati.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 10.dp, bottom = 8.dp),
            )
        }
        val colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
        val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        LazyColumn(
            contentPadding = PaddingValues(start = 8.dp, end = 8.dp, bottom = navBottom + 16.dp),
        ) {
            item(key = "new") {
                ListItem(
                    onClick = {
                        haptics.click()
                        naming = true
                    },
                    leadingContent = {
                        Box(
                            Modifier
                                .size(56.dp)
                                .background(MaterialTheme.colorScheme.primaryContainer, MaterialShapes.Cookie9Sided.toShape()),
                            contentAlignment = Alignment.Center,
                        ) { Icon(Icons.Rounded.Add, null, tint = MaterialTheme.colorScheme.onPrimaryContainer) }
                    },
                    colors = colors,
                ) { Text("Nuovo album", style = MaterialTheme.typography.titleMediumEmphasized) }
            }
            items(targets, key = { it.id }) { album ->
                ListItem(
                    onClick = {
                        haptics.click()
                        choose(album.relativePath)
                    },
                    leadingContent = {
                        AlbumCover(
                            album,
                            128,
                            Modifier
                                .size(56.dp)
                                .clip(MaterialTheme.shapes.large),
                        )
                    },
                    supportingContent = { Text(albumCount(album)) },
                    colors = colors,
                ) { Text(album.name, maxLines = 1, overflow = TextOverflow.Ellipsis) }
            }
        }
    }

    if (naming) {
        AlbumNameDialog(
            albums = albums,
            confirm = if (copy) "Crea e copia" else "Crea e sposta",
            onDismiss = { naming = false },
            onConfirm = { choose(Albums.newPath(it)) },
        )
    }
}

fun albumCount(album: Album): String =
    if (album.count == 0) "Vuoto" else Format.count(album.count, "elemento", "elementi")

/** Copertina dell'album, con un'icona quando è ancora vuoto. */
@Composable
fun AlbumCover(album: Album, thumbPx: Int, modifier: Modifier = Modifier) {
    Box(
        modifier.background(MaterialTheme.colorScheme.surfaceContainerHighest),
        contentAlignment = Alignment.Center,
    ) {
        if (album.cover != null) {
            MediaThumbnail(album.cover, thumbPx, Modifier.fillMaxSize())
        } else {
            Icon(
                Icons.Rounded.PhotoLibrary,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxSize(0.36f),
            )
        }
    }
}

/** Chiede il nome di un nuovo album e segnala subito quelli non validi o già usati. */
@Composable
fun AlbumNameDialog(
    albums: List<Album>,
    confirm: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    val haptics = LocalHaptics.current
    var name by rememberSaveable { mutableStateOf("") }
    val error = Albums.nameError(name, albums)
    val valid = name.isNotBlank() && error == null
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    LaunchedEffect(error != null) { if (error != null) haptics.reject() }

    fun submit() {
        if (!valid) {
            haptics.reject()
            return
        }
        haptics.confirm()
        onConfirm(name.trim())
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.LibraryAdd, null) },
        title = { Text("Nuovo album") },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Nome") },
                singleLine = true,
                isError = error != null,
                supportingText = { Text(error.orEmpty()) },
                shape = MaterialTheme.shapes.large,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(onDone = { submit() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focus),
            )
        },
        confirmButton = {
            TextButton(onClick = { submit() }, enabled = valid, shapes = ButtonDefaults.shapes()) { Text(confirm) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, shapes = ButtonDefaults.shapes()) { Text("Annulla") }
        },
    )
}

@Composable
fun DeleteAlbumDialog(name: String, count: Int, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    val haptics = LocalHaptics.current
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.Delete, null) },
        title = { Text("Eliminare «$name»?") },
        text = {
            Text(
                when (count) {
                    0 -> "L'album è vuoto: non verrà eliminata nessuna foto."
                    1 -> "Anche l'elemento che contiene finirà nel cestino. Hai 30 giorni per ripristinarlo.\n\n" +
                        "Per conservarlo, spostalo prima in un altro album."
                    else -> "Anche i $count elementi che contiene finiranno nel cestino. Hai 30 giorni per ripristinarli.\n\n" +
                        "Per conservarli, spostali prima in un altro album."
                },
            )
        },
        confirmButton = {
            TextButton(
                onClick = {
                    haptics.click()
                    onConfirm()
                },
                shapes = ButtonDefaults.shapes(),
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) { Text("Elimina") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, shapes = ButtonDefaults.shapes()) { Text("Annulla") }
        },
    )
}

@Composable
private fun DeleteForeverDialog(count: Int, hidden: Int, noTrash: Boolean, onAnswer: (Boolean) -> Unit) {
    val haptics = LocalHaptics.current
    AlertDialog(
        onDismissRequest = { onAnswer(false) },
        icon = { Icon(Icons.Rounded.DeleteForever, null) },
        title = { Text("Eliminare definitivamente?") },
        text = {
            Text(
                listOfNotNull(
                    when {
                        count == 0 -> null
                        noTrash -> "Il sistema non riesce a spostare nel cestino " +
                            (if (count == 1) "questo elemento: verrà eliminato" else "$count elementi: verranno eliminati") +
                            " per sempre, senza possibilità di ripristino."
                        count == 1 -> "L'elemento verrà eliminato per sempre, anche dal cestino di Samsung Gallery."
                        else -> "$count elementi verranno eliminati per sempre, compresi quelli nel cestino di Samsung Gallery."
                    },
                    when (hidden) {
                        0 -> null
                        1 -> "Verrà eliminato anche 1 file del cestino di Samsung Gallery che Galleria non può mostrare."
                        else -> "Verranno eliminati anche $hidden file del cestino di Samsung Gallery che Galleria non può mostrare."
                    },
                ).joinToString("\n\n"),
            )
        },
        confirmButton = {
            TextButton(
                onClick = {
                    haptics.click()
                    onAnswer(true)
                },
                shapes = ButtonDefaults.shapes(),
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) { Text("Elimina") }
        },
        dismissButton = {
            TextButton(onClick = { onAnswer(false) }, shapes = ButtonDefaults.shapes()) { Text("Annulla") }
        },
    )
}

/** Avanzamento: compare solo se l'operazione dura abbastanza da farsi notare. */
@Composable
private fun TransferDialog(transfer: Transfer) {
    val haptics = LocalHaptics.current
    var visible by remember(transfer) { mutableStateOf(false) }
    LaunchedEffect(transfer) {
        delay(400)
        visible = true
    }
    if (!visible) return
    val fraction by animateFloatAsState(
        transfer.done.toFloat() / transfer.total,
        MaterialTheme.motionScheme.slowEffectsSpec(),
        label = "transfer",
    )
    AlertDialog(
        onDismissRequest = { },
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
        title = { Text(if (transfer.copy) "Copia in corso" else "Spostamento in corso") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("${(transfer.done + 1).coerceAtMost(transfer.total)} di ${transfer.total}")
                LinearWavyProgressIndicator(progress = { fraction }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    haptics.click()
                    transfer.cancel()
                },
                shapes = ButtonDefaults.shapes(),
            ) { Text("Interrompi") }
        },
    )
}
