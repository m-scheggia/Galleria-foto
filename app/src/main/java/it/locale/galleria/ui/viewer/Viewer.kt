package it.locale.galleria.ui.viewer

import androidx.activity.compose.LocalActivity
import android.content.ContentUris
import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.ui.input.pointer.pointerInput
import it.locale.galleria.ui.editor.MediaEditor
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsIgnoringVisibility
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LibraryAdd
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import it.locale.galleria.GalleryApp
import it.locale.galleria.data.MediaItem
import it.locale.galleria.ui.LocalHaptics
import it.locale.galleria.ui.LocalMediaActions
import it.locale.galleria.ui.LocalSnackbarLift
import it.locale.galleria.ui.common.Format
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Viewer(request: ViewerRequest, onClosed: () -> Unit) {
    val items = request.items.value
    val haptics = LocalHaptics.current
    val scope = rememberCoroutineScope()
    val controller = remember { ViewerController(request, scope, haptics, onClosed) }
    val pagerState = rememberPagerState(
        initialPage = request.startIndex.coerceIn(0, (items.size - 1).coerceAtLeast(0)),
    ) { items.size }
    val player = rememberVideoPlayer()
    val openSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    val actions = LocalMediaActions.current
    val context = LocalContext.current
    val cutout = remember {
        CutoutController(context, (context.applicationContext as GalleryApp).subjectCutter, player, scope, haptics, actions)
            .also { controller.cutout = it }
    }
    val text = remember {
        TextController((context.applicationContext as GalleryApp).textReader, player, scope, haptics, actions)
            .also { controller.text = it }
    }
    // Editor integrato aperto sopra il visualizzatore; dopo il salvataggio si va alla nuova copia.
    var editing by remember { mutableStateOf<MediaItem?>(null) }
    var focusId by remember { mutableStateOf<Long?>(null) }

    LaunchedEffect(Unit) { controller.open(openSpec) }
    LaunchedEffect(items.isEmpty()) {
        if (items.isEmpty()) {
            request.host?.hiddenId = null
            onClosed()
        }
    }
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }.collect { controller.currentIndex = it }
    }

    val opened by remember { derivedStateOf { controller.progress.value > 0.92f } }
    // La ricerca del testo, che impegna il processore, parte solo a rimbalzo concluso, per non scattare.
    val fullyOpen by remember { derivedStateOf { controller.fullyOpen } }
    val settledIndex = stableSettledIndex(pagerState, items)
    val settled = items.getOrNull(settledIndex)

    // La miniatura nascosta nella griglia segue la foto mostrata.
    LaunchedEffect(settled?.id, opened) {
        if (opened && !controller.closing) request.host?.hiddenId = settled?.id
    }
    // Una volta aperto non si torna indietro: evita di ricominciare se il valore oscilla.
    var playerReady by remember { mutableStateOf(false) }
    LaunchedEffect(fullyOpen) { if (fullyOpen) playerReady = true }
    // Video: si prepara subito, mentre l'immagine si apre, e parte appena arriva a schermo intero.
    // Chiudendo si ferma soltanto: l'ultimo fotogramma resta visibile mentre sfuma nella miniatura.
    var landed by remember { mutableStateOf(false) }
    LaunchedEffect(settled?.id, controller.closing, editing == null) {
        when {
            controller.closing -> {
                player.pause()
                // Coperto dalla miniatura, si libera il decodificatore: farlo tutto alla fine bloccherebbe la griglia.
                delay(220)
                player.stop()
            }
            settled?.isVideo == true && editing == null -> player.load(settled, autoplay = landed)
            else -> player.clear()
        }
    }
    LaunchedEffect(Unit) {
        snapshotFlow { controller.progress.value >= 0.999f }.first { it }
        landed = true
        if (!controller.closing) player.start()
    }
    LaunchedEffect(focusId, items) {
        val id = focusId ?: return@LaunchedEffect
        val index = items.indexOfFirst { it.id == id }
        if (index >= 0) {
            pagerState.scrollToPage(index)
            focusId = null
        }
    }

    // Testo cercato in anticipo, a pagina ferma: così la pressione prolungata risponde subito.
    LaunchedEffect(settled?.id, settled?.dateModified, playerReady, controller.closing, editing == null) {
        text.cancel()
        text.forget()
        if (settled == null || !playerReady || controller.closing || editing != null) return@LaunchedEffect
        if (!settled.isVideo) {
            delay(250)
            text.scan(settled)
        } else {
            // Nei video si legge il fotogramma in pausa, di nuovo ogni volta che ci si sposta.
            snapshotFlow {
                player.positionMs.takeIf { player.currentId == settled.id && player.firstFrameRendered && !player.isPlaying }
            }.collectLatest { still ->
                if (text.active || text.searching) return@collectLatest
                text.forget()
                if (still != null) {
                    delay(400)
                    if (!text.active) text.scan(settled)
                }
            }
        }
    }

    // Lo scontorno vale solo per l'elemento su cui è nato.
    LaunchedEffect(settled?.id, settled?.dateModified) {
        val worked = cutout.item ?: return@LaunchedEffect
        if (worked.id != settled?.id || worked.dateModified != settled.dateModified) cutout.cancel()
    }

    // Tornando alla griglia le barre di sistema restano dove sono (o riappaiono subito, se erano nascoste).
    val darkBackdrop by remember { derivedStateOf { controller.backgroundAlpha > 0.5f } }
    SystemBarsEffect(
        visible = controller.chromeVisible || controller.closing || editing != null,
        darkBackdrop = darkBackdrop,
    )

    PredictiveBackHandler(enabled = !controller.closing && editing == null) { progress ->
        try {
            progress.collect { controller.backProgress = it.progress }
            controller.close()
        } catch (e: CancellationException) {
            controller.cancelBack()
            throw e
        }
    }

    // Dopo quello qui sopra, quindi ha la precedenza: "indietro" chiude prima lo scontorno.
    BackHandler(enabled = cutout.active) { cutout.close() }
    BackHandler(enabled = text.active) { text.close() }

    Box(
        Modifier
            .fillMaxSize()
            .onSizeChanged { controller.viewHeight = it.height.toFloat(); controller.viewWidth = it.width.toFloat() }
            .drawBehind { drawRect(Color.Black, alpha = controller.backgroundAlpha) },
    ) {
        val pagerEnabled by remember {
            derivedStateOf {
                controller.progress.value >= 0.999f && !controller.closing && !controller.dragging &&
                    controller.currentZoom?.isZoomed != true && !cutout.active && !text.active
            }
        }
        HorizontalPager(
            state = pagerState,
            key = { items.getOrNull(it)?.id ?: it },
            beyondViewportPageCount = 1,
            pageSpacing = 16.dp,
            userScrollEnabled = pagerEnabled,
            modifier = Modifier.fillMaxSize(),
        ) { page ->
            val item = items.getOrNull(page) ?: return@HorizontalPager
            ViewerPage(
                item = item,
                isCurrent = page == settledIndex,
                canGesture = { controller.gesturesEnabled && !pagerState.isScrollInProgress },
                controller = controller,
                player = player,
                thumbPx = request.host?.thumbPx ?: 512,
            )
        }

        val current = if (pagerState.currentPage == pagerState.settledPage) settled else items.getOrNull(pagerState.currentPage)
        // I comandi ci sono dal primo fotogramma, trasparenti, e compaiono seguendo l'apertura: costruirli
        // verso la fine rubava fotogrammi proprio durante il rimbalzo.
        val showChrome = controller.chromeVisible && !controller.closing && editing == null && !cutout.active && !text.active
        val chromeAlpha = { (1f - controller.dismissFraction * 3f).coerceIn(0f, 1f) * controller.chromeReveal }
        val chromeTouchable = { controller.closing || controller.chromeReveal >= 1f }

        // Con i comandi del video visibili lo snackbar sale sopra di loro invece di coprirli.
        val lift = LocalSnackbarLift.current
        val videoControlsShown = showChrome && current?.isVideo == true
        val textShown = showChrome && current != null && text.available(current)
        LaunchedEffect(videoControlsShown, textShown) {
            lift.extra = (if (videoControlsShown) 76.dp else 0.dp) + (if (textShown) 56.dp else 0.dp)
        }
        DisposableEffect(lift) { onDispose { lift.extra = 0.dp } }

        AnimatedVisibility(
            visible = showChrome,
            enter = fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()) +
                slideInVertically(MaterialTheme.motionScheme.defaultSpatialSpec()) { -it / 2 },
            exit = fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()) +
                slideOutVertically(MaterialTheme.motionScheme.fastSpatialSpec()) { -it / 2 },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .touchableWhen(chromeTouchable)
                .graphicsLayer {
                    alpha = chromeAlpha()
                    translationY = -(1f - controller.chromeReveal) * 24.dp.toPx()
                },
        ) {
            if (current != null) {
                TopChrome(
                    current,
                    request.mode,
                    onBack = { controller.close() },
                    onCutout = { cutout.start(current, null, Offset(controller.viewWidth / 2f, controller.viewHeight / 2f)) },
                    onText = { text.open(current) },
                    onInfo = { controller.showInfo = true },
                )
            }
        }

        AnimatedVisibility(
            visible = showChrome,
            enter = fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()) +
                slideInVertically(MaterialTheme.motionScheme.defaultSpatialSpec()) { it / 2 },
            exit = fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()) +
                slideOutVertically(MaterialTheme.motionScheme.fastSpatialSpec()) { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .touchableWhen(chromeTouchable)
                .graphicsLayer {
                    alpha = chromeAlpha()
                    translationY = (1f - controller.chromeReveal) * 24.dp.toPx()
                },
        ) {
            if (current != null) {
                BottomChrome(
                    item = current,
                    mode = request.mode,
                    player = player,
                    onInfo = { controller.showInfo = true },
                    onEdit = { editing = current },
                )
            }
        }

        AnimatedVisibility(
            visible = textShown,
            enter = fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()) +
                scaleIn(MaterialTheme.motionScheme.defaultSpatialSpec(), initialScale = 0.6f),
            exit = fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()) +
                scaleOut(MaterialTheme.motionScheme.fastSpatialSpec(), targetScale = 0.8f),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .graphicsLayer { alpha = chromeAlpha() }
                .windowInsetsPadding(WindowInsets.navigationBarsIgnoringVisibility)
                .padding(end = 16.dp, bottom = if (current?.isVideo == true) 168.dp else 92.dp),
        ) {
            TextButtonChip { current?.let { text.open(it) } }
        }

        if (text.searching) ContainedLoadingIndicator(Modifier.align(Alignment.Center))

        if (controller.showInfo && current != null) {
            InfoSheet(current, onDismiss = { controller.showInfo = false })
        }

        // Ultimo elemento in modifica, tenuto per l'animazione d'uscita dell'editor.
        val editorHolder = remember { arrayOfNulls<MediaItem>(1) }
        editing?.let { editorHolder[0] = it }
        val editorItem = editorHolder[0]
        AnimatedVisibility(
            visible = editing != null,
            enter = fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()) +
                scaleIn(MaterialTheme.motionScheme.defaultSpatialSpec(), initialScale = 0.92f),
            exit = fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()) +
                scaleOut(MaterialTheme.motionScheme.fastSpatialSpec(), targetScale = 0.96f),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    // Blocca i tocchi verso il visualizzatore sottostante.
                    .pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent() } },
            ) {
                editorItem?.let { item ->
                    MediaEditor(
                        item = item,
                        onClose = { editing = null },
                        onSaved = { uri ->
                            editing = null
                            if (uri != null) {
                                actions.notify(if (item.isVideo) "Video salvato come copia" else "Copia salvata")
                                if (request.mode == ViewerMode.Library) focusId = ContentUris.parseId(uri)
                            } else {
                                actions.notify("Modifiche salvate")
                            }
                        },
                        onError = { actions.notify(it) },
                    )
                }
            }
        }
    }
}

/**
 * Pagina ferma, seguita per elemento e non per posizione. Quando la libreria cambia (es. si salva un
 * ritaglio, che finisce in cima) il pager aggiorna il suo indice solo un fotogramma dopo: usandolo
 * subito si crederebbe di essere su un'altra foto, azzerando lo zoom e facendo ripartire il video.
 */
@Composable
private fun stableSettledIndex(pager: PagerState, items: List<MediaItem>): Int {
    val last = remember { SettledItem() }
    val raw = pager.settledPage
    val followed = if (raw == last.page) items.indexOfFirst { it.id == last.id } else -1
    val index = if (followed >= 0) followed else raw
    if (followed < 0) {
        last.page = raw
        last.id = items.getOrNull(raw)?.id
    }
    // Di norma il pager si riallinea da solo; se lo spostamento è troppo grande lo si accompagna.
    LaunchedEffect(index, raw) {
        if (index != raw) {
            repeat(3) { withFrameNanos { } }
            pager.scrollToPage(index)
        }
    }
    return index
}

/** Ferma i tocchi finché [ready] è falso: i comandi ancora trasparenti non devono rispondere a un doppio tocco. */
private fun Modifier.touchableWhen(ready: () -> Boolean) = pointerInput(Unit) {
    awaitPointerEventScope {
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            if (!ready()) event.changes.forEach { it.consume() }
        }
    }
}

private class SettledItem(var page: Int = -1, var id: Long? = null)

@Composable
private fun SystemBarsEffect(visible: Boolean, darkBackdrop: Boolean) {
    val view = LocalView.current
    val window = LocalActivity.current?.window ?: return
    val insets = remember(window, view) { WindowCompat.getInsetsController(window, view) }
    val light = remember(insets) { insets.isAppearanceLightStatusBars }
    val lightNav = remember(insets) { insets.isAppearanceLightNavigationBars }
    // Icone chiare solo finché lo sfondo è nero: cambiano a metà strada, non di colpo alla fine.
    LaunchedEffect(insets, darkBackdrop) {
        insets.isAppearanceLightStatusBars = light && !darkBackdrop
        insets.isAppearanceLightNavigationBars = lightNav && !darkBackdrop
    }
    DisposableEffect(insets) {
        insets.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        onDispose {
            insets.show(WindowInsetsCompat.Type.systemBars())
            insets.isAppearanceLightStatusBars = light
            insets.isAppearanceLightNavigationBars = lightNav
        }
    }
    LaunchedEffect(visible) {
        if (visible) insets.show(WindowInsetsCompat.Type.systemBars()) else insets.hide(WindowInsetsCompat.Type.systemBars())
    }
}

@Composable
private fun TopChrome(
    item: MediaItem,
    mode: ViewerMode,
    onBack: () -> Unit,
    onCutout: () -> Unit,
    onText: () -> Unit,
    onInfo: () -> Unit,
) {
    val actions = LocalMediaActions.current
    val haptics = LocalHaptics.current
    var menu by remember { mutableStateOf(false) }
    Box(
        Modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.6f), Color.Transparent)))
            .windowInsetsPadding(WindowInsets.statusBarsIgnoringVisibility)
            .padding(start = 4.dp, end = 4.dp, top = 4.dp, bottom = 24.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = {
                    haptics.click()
                    onBack()
                },
                shapes = IconButtonDefaults.shapes(),
                colors = IconButtonDefaults.iconButtonColors(contentColor = Color.White),
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Indietro")
            }
            Column(
                Modifier
                    .weight(1f)
                    .padding(start = 4.dp),
            ) {
                if (mode == ViewerMode.External) {
                    Text(
                        item.name.ifEmpty { "Anteprima" },
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                } else {
                    Text(
                        Format.fullDate(item.dateTaken),
                        color = Color.White,
                        style = MaterialTheme.typography.titleMediumEmphasized,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val sub = if (mode == ViewerMode.Trash && item.dateExpires > 0) {
                        val days = ((item.dateExpires * 1000 - System.currentTimeMillis()) / 86_400_000L).coerceAtLeast(0)
                        if (days == 0L) "Verrà eliminato oggi" else "Eliminazione tra $days giorni"
                    } else if (item.inSamsungTrash) {
                        "Dal cestino di Samsung Gallery"
                    } else {
                        Format.time(item.dateTaken)
                    }
                    Text(sub, color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.bodySmall)
                }
            }
            if (mode == ViewerMode.Library) {
                Box {
                    IconButton(
                        onClick = {
                            haptics.click()
                            menu = true
                        },
                        shapes = IconButtonDefaults.shapes(),
                        colors = IconButtonDefaults.iconButtonColors(contentColor = Color.White),
                    ) {
                        Icon(Icons.Rounded.MoreVert, contentDescription = "Altre opzioni")
                    }
                    DropdownMenu(
                        expanded = menu,
                        onDismissRequest = { menu = false },
                        shape = MaterialTheme.shapes.large,
                    ) {
                        DropdownMenuItem(
                            text = { Text("Modifica con…") },
                            leadingIcon = { Icon(Icons.Rounded.Edit, null) },
                            onClick = {
                                menu = false
                                actions.edit(item)
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Scontorna soggetto") },
                            leadingIcon = { Icon(Icons.Rounded.ContentCut, null) },
                            onClick = {
                                menu = false
                                onCutout()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Seleziona testo") },
                            leadingIcon = { Icon(Icons.Rounded.TextFields, null) },
                            onClick = {
                                menu = false
                                onText()
                            },
                        )
                        if (!item.isVideo) {
                            DropdownMenuItem(
                                text = { Text("Usa come…") },
                                leadingIcon = { Icon(Icons.Rounded.Wallpaper, null) },
                                onClick = {
                                    menu = false
                                    actions.useAs(item)
                                },
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Apri con…") },
                            leadingIcon = { Icon(Icons.AutoMirrored.Rounded.OpenInNew, null) },
                            onClick = {
                                menu = false
                                actions.openWith(item)
                            },
                        )
                        if (actions.privateArea.available) {
                            val inside = actions.privateArea.inside
                            DropdownMenuItem(
                                text = { Text(if (inside) "Riporta fuori" else "Nascondi") },
                                leadingIcon = { Icon(if (inside) Icons.Rounded.LockOpen else Icons.Rounded.Lock, null) },
                                onClick = {
                                    menu = false
                                    actions.hide(listOf(item))
                                },
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Dettagli") },
                            leadingIcon = { Icon(Icons.Rounded.Info, null) },
                            onClick = {
                                menu = false
                                onInfo()
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BottomChrome(
    item: MediaItem,
    mode: ViewerMode,
    player: VideoPlayerState,
    onInfo: () -> Unit,
    onEdit: () -> Unit,
) {
    val actions = LocalMediaActions.current
    Column(
        Modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.55f))))
            .windowInsetsPadding(WindowInsets.navigationBarsIgnoringVisibility)
            .padding(top = 32.dp, bottom = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Passando da un video a una foto la barra si ritira mostrando ancora l'ultimo video.
        val lastVideo = remember { arrayOfNulls<MediaItem>(1) }
        if (item.isVideo) lastVideo[0] = item
        AnimatedVisibility(
            visible = item.isVideo,
            enter = fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()) +
                expandVertically(MaterialTheme.motionScheme.defaultEffectsSpec(), expandFrom = Alignment.Top),
            exit = fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()) +
                shrinkVertically(MaterialTheme.motionScheme.defaultEffectsSpec(), shrinkTowards = Alignment.Top),
        ) {
            lastVideo[0]?.let { video ->
                VideoControls(
                    player,
                    video,
                    Modifier
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 14.dp),
                )
            }
        }
        HorizontalFloatingToolbar(
            expanded = true,
            colors = FloatingToolbarDefaults.vibrantFloatingToolbarColors(),
        ) {
            when (mode) {
                ViewerMode.Library -> {
                    ToolbarButton(Icons.Rounded.Share, "Condividi") { actions.share(listOf(item)) }
                    FavoriteButton(item)
                    ToolbarButton(Icons.Rounded.Edit, "Modifica") { onEdit() }
                    ToolbarButton(Icons.Rounded.LibraryAdd, "Aggiungi ad album") { actions.chooseAlbum(listOf(item)) }
                    ToolbarButton(Icons.Rounded.Info, "Dettagli") { onInfo() }
                    ToolbarButton(Icons.Rounded.Delete, "Sposta nel cestino") { actions.trash(listOf(item)) }
                }
                ViewerMode.Trash -> {
                    ToolbarButton(Icons.Rounded.RestoreFromTrash, "Ripristina") { actions.restore(listOf(item)) }
                    ToolbarButton(Icons.Rounded.Info, "Dettagli") { onInfo() }
                    ToolbarButton(Icons.Rounded.DeleteForever, "Elimina definitivamente") {
                        actions.deleteForever(listOf(item))
                    }
                }
                ViewerMode.External -> {
                    ToolbarButton(Icons.Rounded.Share, "Condividi") { actions.share(listOf(item)) }
                    ToolbarButton(Icons.Rounded.Edit, "Modifica") { onEdit() }
                    ToolbarButton(Icons.AutoMirrored.Rounded.OpenInNew, "Apri con") { actions.openWith(item) }
                }
            }
        }
    }
}

@Composable
private fun ToolbarButton(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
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

/** Preferito con aggiornamento ottimistico e "rimbalzo" del cuore. */
@Composable
private fun FavoriteButton(item: MediaItem) {
    val actions = LocalMediaActions.current
    var override by remember(item.id) { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(item.isFavorite) { if (override == item.isFavorite) override = null }
    val favorite = override ?: item.isFavorite
    val bounce = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()
    IconToggleButton(
        checked = favorite,
        onCheckedChange = { checked ->
            override = checked
            if (checked) {
                scope.launch {
                    bounce.snapTo(0.6f)
                    bounce.animateTo(1f, spring(dampingRatio = 0.35f, stiffness = 500f))
                }
            }
            actions.setFavorite(listOf(item), checked) { ok -> if (!ok) override = null }
        },
        shapes = IconButtonDefaults.toggleableShapes(),
    ) {
        Icon(
            if (favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
            contentDescription = if (favorite) "Rimuovi dai preferiti" else "Aggiungi ai preferiti",
            modifier = Modifier.graphicsLayer {
                scaleX = bounce.value
                scaleY = bounce.value
            },
        )
    }
}
