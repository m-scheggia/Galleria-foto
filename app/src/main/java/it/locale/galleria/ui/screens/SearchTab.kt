package it.locale.galleria.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ImageSearch
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarState
import androidx.compose.material3.toPath
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.locale.galleria.GalleryApp
import it.locale.galleria.data.Library
import it.locale.galleria.data.MediaItem
import it.locale.galleria.data.SmartIndex
import it.locale.galleria.ui.LocalHaptics
import it.locale.galleria.ui.common.EmptyState
import it.locale.galleria.ui.common.Format
import it.locale.galleria.ui.common.LocalIsTopScreen
import it.locale.galleria.ui.common.MorphingShape
import it.locale.galleria.ui.common.PageMotion
import it.locale.galleria.ui.common.SelectionActions
import it.locale.galleria.ui.common.SelectionState
import it.locale.galleria.ui.common.SelectionTopBar
import it.locale.galleria.ui.common.animateHeight
import it.locale.galleria.ui.common.rememberCollapsingBarBehavior
import it.locale.galleria.ui.common.selectionTitleAlpha
import it.locale.galleria.ui.grid.GridHost
import it.locale.galleria.ui.grid.MediaGrid
import it.locale.galleria.ui.grid.MediaThumbnail
import it.locale.galleria.ui.grid.groupModeFor
import it.locale.galleria.ui.grid.rememberGridModel
import it.locale.galleria.ui.viewer.ViewerMode
import it.locale.galleria.ui.viewer.ViewerRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class SearchMode { Explore, Loading, Results, NoResults }

/** Risultati calcolati per una certa ricerca (per non mostrare quelli della ricerca precedente come nuovi). */
private class SearchResults(val query: String, val items: List<MediaItem>)

private class ExploreData(
    val topics: List<SmartIndex.Topic> = emptyList(),
    val quick: List<Pair<String, Int>> = emptyList(),
)

/** Esempi che ruotano nel campo di ricerca vuoto. */
private val HINTS = listOf("gatti", "mani", "spiaggia", "persone", "cani", "piedi", "tramonti", "cibo")

/** Ricerche proposte quando l'analisi non ha ancora trovato nulla. */
private val STARTERS = listOf("Persone", "Animali", "Gatti", "Cani", "Mani", "Piedi", "Cibo", "Spiaggia")

/** Forme Material delle copertine di "Esplora": alla pressione si trasformano in cerchio. */
private val TOPIC_SHAPES = listOf(
    MaterialShapes.Cookie9Sided, MaterialShapes.Clover4Leaf, MaterialShapes.Sunny,
    MaterialShapes.Cookie6Sided, MaterialShapes.Flower, MaterialShapes.Gem,
    MaterialShapes.SoftBurst, MaterialShapes.Puffy, MaterialShapes.Cookie4Sided,
    MaterialShapes.Pentagon, MaterialShapes.Clover8Leaf, MaterialShapes.Cookie7Sided,
)

@Composable
fun SearchTab(
    library: Library,
    query: String,
    onQueryChange: (String) -> Unit,
    host: GridHost,
    exploreGrid: LazyGridState,
    selection: SelectionState,
    barState: TopAppBarState,
    focusRequests: Int,
    columns: Int,
    onColumns: (Int) -> Unit,
    openViewer: (ViewerRequest) -> Unit,
    bottomPadding: Dp,
) {
    val haptics = LocalHaptics.current
    val focusManager = LocalFocusManager.current
    val motion = MaterialTheme.motionScheme
    val scope = rememberCoroutineScope()
    val index = (LocalContext.current.applicationContext as GalleryApp).smartIndex
    val progress by index.progress.collectAsStateWithLifecycle()
    val focusRequester = remember { FocusRequester() }
    val fieldInteraction = remember { MutableInteractionSource() }
    val focused by fieldInteraction.collectIsFocusedAsState()

    // ---- Risultati: ricalcolati mentre si scrive e mentre l'analisi trova nuove etichette.
    var results by remember { mutableStateOf<SearchResults?>(null) }
    LaunchedEffect(query, library.all, progress.revision) {
        val q = query.trim()
        if (q.isEmpty()) {
            results = null
            host.gridState.requestScrollToItem(0) // la prossima ricerca parte dall'inizio
            return@LaunchedEffect
        }
        if (results?.query != q) delay(110) // piccola attesa: non si cerca a ogni lettera digitata di corsa
        val found = withContext(Dispatchers.Default) { index.search(q, library.all) }
        val changed = results.let { it != null && it.query != q }
        results = SearchResults(q, found)
        if (changed) host.gridState.requestScrollToItem(0)
    }
    val resultsState = remember { derivedStateOf { results?.items.orEmpty() } }

    // ---- Esplora: aggiornato a scatti durante l'analisi, così le copertine non "ballano".
    var explore by remember { mutableStateOf(ExploreData()) }
    val exploreKey = if (progress.running) progress.revision / 30 else -1
    LaunchedEffect(library.all, exploreKey, progress.running) {
        explore = withContext(Dispatchers.Default) {
            ExploreData(index.topics(library.all), index.categorySuggestions(library.all).take(10))
        }
    }

    val mode = when {
        query.isBlank() -> SearchMode.Explore
        results == null -> SearchMode.Loading
        results!!.items.isEmpty() -> SearchMode.NoResults
        else -> SearchMode.Results
    }

    // ---- Barra: si comprime con una molla quando si tocca il campo, si riapre chiudendo la ricerca.
    val barJob = remember { arrayOfNulls<Job>(1) }
    fun animateBar(collapsed: Boolean) {
        barJob[0]?.cancel()
        barJob[0] = scope.launch { barState.animateHeight(collapsed, motion.defaultSpatialSpec()) }
    }
    LaunchedEffect(focused) { if (focused) animateBar(collapsed = true) }
    // Solo le richieste nuove: rientrando nella tab, quella vecchia non deve riaprire la tastiera.
    val servedRequests = remember { focusRequests }
    LaunchedEffect(focusRequests) { if (focusRequests != servedRequests) focusRequester.requestFocus() }

    fun closeSearch() {
        onQueryChange("")
        focusManager.clearFocus()
        // "Esplora" può essere rimasta a metà: lì la barra grande non ci va.
        if (!exploreGrid.canScrollBackward) animateBar(collapsed = false)
    }

    fun pick(text: String) {
        haptics.click()
        onQueryChange(text)
        focusManager.clearFocus()
    }

    val isTop = LocalIsTopScreen.current
    BackHandler(isTop && !selection.active && (query.isNotEmpty() || focused)) { closeSearch() }
    BackHandler(isTop && selection.active) { selection.clear() }
    LaunchedEffect(results) {
        val r = results
        if (selection.active && r != null) selection.retainOnly(r.items.mapTo(HashSet()) { it.id })
    }

    // Scorrendo i risultati si chiude la tastiera.
    val hideKeyboard = remember(focusManager) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && available.y != 0f) focusManager.clearFocus()
                return Offset.Zero
            }
        }
    }

    val behavior = rememberCollapsingBarBehavior(
        if (mode == SearchMode.Results) host.gridState else exploreGrid,
        barState,
    )
    host.bar = barState
    val barColor = MaterialTheme.colorScheme.surface
    val barScrolledColor = MaterialTheme.colorScheme.surfaceContainer

    Scaffold(
        modifier = Modifier
            .nestedScroll(hideKeyboard)
            .nestedScroll(behavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets(0),
        topBar = {
            Box {
                val titleAlpha = selectionTitleAlpha(selection)
                // Titolo e campo di ricerca sono un'unica barra: lo sfondo lo disegna la colonna, con la
                // stessa sfumatura delle altre pagine, altrimenti la barra ridotta resta di due colori.
                Column(
                    Modifier.drawBehind {
                        val f = FastOutLinearInEasing.transform(barState.collapsedFraction.coerceIn(0f, 1f))
                        drawRect(lerp(barColor, barScrolledColor, f))
                    },
                ) {
                    LargeFlexibleTopAppBar(
                        title = { Text("Cerca", Modifier.graphicsLayer { alpha = titleAlpha }) },
                        subtitle = {
                            Text(
                                if (progress.running) {
                                    "Analisi sul telefono · ${(progress.fraction * 100).toInt()}%"
                                } else {
                                    "Oggetti, animali e persone"
                                },
                                Modifier.graphicsLayer { alpha = titleAlpha },
                            )
                        },
                        scrollBehavior = behavior,
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = Color.Transparent,
                            scrolledContainerColor = Color.Transparent,
                        ),
                        windowInsets = WindowInsets.statusBarsIgnoringVisibility,
                    )
                    SearchField(
                        query = query,
                        onQueryChange = onQueryChange,
                        focusRequester = focusRequester,
                        interaction = fieldInteraction,
                        active = focused || query.isNotEmpty(),
                        onBack = {
                            haptics.click()
                            closeSearch()
                        },
                        onSearch = {
                            focusManager.clearFocus()
                            val r = results
                            if (r != null && r.items.isEmpty()) haptics.reject() else haptics.confirm()
                        },
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 8.dp),
                    )
                    ResultCount(
                        visible = mode == SearchMode.Results,
                        count = results?.items?.size ?: 0,
                    )
                }
                SelectionTopBar(selection)
            }
        },
    ) { inner ->
        val topPadding = inner.calculateTopPadding()
        Box(Modifier.fillMaxSize()) {
            AnimatedContent(
                targetState = mode,
                transitionSpec = { PageMotion.fadeThrough() },
                label = "search",
            ) { m ->
                when (m) {
                    SearchMode.Explore -> ExploreContent(
                        library = library,
                        data = explore,
                        progress = progress,
                        gridState = exploreGrid,
                        topPadding = topPadding,
                        bottomPadding = bottomPadding,
                        onPick = ::pick,
                    )
                    SearchMode.Loading -> Box(Modifier.fillMaxSize()) {
                        LoadingIndicator(Modifier.align(Alignment.Center).padding(bottom = bottomPadding))
                    }
                    SearchMode.NoResults -> Column(Modifier.fillMaxSize().padding(top = topPadding)) {
                        if (progress.running) IndexingCard(progress, Modifier.padding(horizontal = 16.dp))
                        EmptyState(
                            title = "Nessun risultato",
                            body = if (progress.running) {
                                "Nessuna foto con «${query.trim()}» per ora: l'analisi è ancora in corso e i risultati possono aumentare."
                            } else {
                                "Nessuna foto o video con «${query.trim()}». Prova con un'altra parola, come «cane» o «spiaggia»."
                            },
                            icon = Icons.Rounded.SearchOff,
                            shapes = listOf(MaterialShapes.Cookie7Sided, MaterialShapes.SoftBurst, MaterialShapes.Clover8Leaf),
                            modifier = Modifier.padding(bottom = bottomPadding),
                        )
                    }
                    SearchMode.Results -> ResultsGrid(
                        items = resultsState.value,
                        itemsState = resultsState,
                        host = host,
                        selection = selection,
                        columns = columns,
                        onColumns = onColumns,
                        openViewer = openViewer,
                        topPadding = topPadding,
                        bottomPadding = bottomPadding,
                    )
                }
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

// -------------------------------------------------------------------- Campo di ricerca

@Composable
private fun SearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    focusRequester: FocusRequester,
    interaction: MutableInteractionSource,
    active: Boolean,
    onBack: () -> Unit,
    onSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHaptics.current
    val motion = MaterialTheme.motionScheme
    val colors = MaterialTheme.colorScheme
    val focused by interaction.collectIsFocusedAsState()
    val container by animateColorAsState(
        if (focused) colors.surfaceContainerHighest else colors.surfaceContainerHigh,
        motion.defaultEffectsSpec(),
        label = "container",
    )
    // Il campo si "gonfia" leggermente quando è attivo.
    val grow by animateFloatAsState(if (active) 1f else 0f, motion.defaultSpatialSpec(), label = "grow")

    var hint by remember { mutableIntStateOf(0) }
    LaunchedEffect(query.isEmpty()) {
        while (query.isEmpty()) {
            delay(2600)
            hint = (hint + 1) % HINTS.size
        }
    }

    Surface(
        shape = CircleShape,
        color = container,
        modifier = modifier
            .fillMaxWidth()
            .height((56f + 4f * grow).dp),
    ) {
        Row(Modifier.padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            AnimatedContent(
                targetState = active,
                transitionSpec = {
                    (scaleIn(motion.fastSpatialSpec(), initialScale = 0.4f) + fadeIn(motion.fastEffectsSpec())) togetherWith
                        (scaleOut(motion.fastSpatialSpec(), targetScale = 0.4f) + fadeOut(motion.fastEffectsSpec()))
                },
                label = "leading",
            ) { isActive ->
                IconButton(
                    onClick = {
                        if (isActive) {
                            onBack()
                        } else {
                            haptics.click()
                            focusRequester.requestFocus()
                        }
                    },
                    shapes = IconButtonDefaults.shapes(),
                ) {
                    Icon(
                        if (isActive) Icons.AutoMirrored.Rounded.ArrowBack else Icons.Rounded.Search,
                        contentDescription = if (isActive) "Chiudi la ricerca" else "Cerca",
                    )
                }
            }
            Box(
                Modifier
                    .weight(1f)
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (query.isEmpty()) {
                    Row {
                        Text(
                            "Cerca ",
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.onSurfaceVariant,
                        )
                        AnimatedContent(
                            targetState = hint,
                            transitionSpec = {
                                (slideInVertically(motion.defaultSpatialSpec()) { it } + fadeIn(motion.defaultEffectsSpec())) togetherWith
                                    (slideOutVertically(motion.defaultSpatialSpec()) { -it } + fadeOut(motion.fastEffectsSpec()))
                            },
                            label = "hint",
                        ) { i ->
                            Text(
                                "«${HINTS[i]}»",
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.onSurfaceVariant,
                            )
                        }
                    }
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.onSurface),
                    cursorBrush = SolidColor(colors.primary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSearch() }),
                    interactionSource = interaction,
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester),
                )
            }
            AnimatedVisibility(
                visible = query.isNotEmpty(),
                enter = scaleIn(motion.fastSpatialSpec(), initialScale = 0.4f) + fadeIn(motion.fastEffectsSpec()),
                exit = scaleOut(motion.fastSpatialSpec(), targetScale = 0.4f) + fadeOut(motion.fastEffectsSpec()),
            ) {
                IconButton(
                    onClick = {
                        haptics.click()
                        onQueryChange("")
                        focusRequester.requestFocus()
                    },
                    shapes = IconButtonDefaults.shapes(),
                ) { Icon(Icons.Rounded.Close, contentDescription = "Cancella") }
            }
        }
    }
}

/** "12 risultati": il numero scorre in verticale quando cambia. */
@Composable
private fun ResultCount(visible: Boolean, count: Int) {
    val motion = MaterialTheme.motionScheme
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(motion.defaultEffectsSpec()) + androidx.compose.animation.expandVertically(motion.defaultSpatialSpec()),
        exit = fadeOut(motion.fastEffectsSpec()) + androidx.compose.animation.shrinkVertically(motion.fastSpatialSpec()),
    ) {
        AnimatedContent(
            targetState = count,
            transitionSpec = {
                val up = targetState > initialState
                (slideInVertically(motion.defaultSpatialSpec()) { if (up) it else -it } + fadeIn(motion.defaultEffectsSpec())) togetherWith
                    (slideOutVertically(motion.defaultSpatialSpec()) { if (up) -it else it } + fadeOut(motion.fastEffectsSpec()))
            },
            label = "count",
        ) { n ->
            Text(
                Format.count(n, "risultato", "risultati"),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 28.dp, bottom = 8.dp),
            )
        }
    }
}

// -------------------------------------------------------------------- Esplora

@Composable
private fun ExploreContent(
    library: Library,
    data: ExploreData,
    progress: SmartIndex.Progress,
    gridState: LazyGridState,
    topPadding: Dp,
    bottomPadding: Dp,
    onPick: (String) -> Unit,
) {
    if (!library.loaded) {
        Box(Modifier.fillMaxSize()) { LoadingIndicator(Modifier.align(Alignment.Center)) }
        return
    }
    if (library.all.isEmpty()) {
        EmptyState(
            title = "Niente da cercare",
            body = "Quando avrai foto e video sul telefono potrai cercarli per ciò che contengono.",
            icon = Icons.Rounded.ImageSearch,
            shapes = listOf(MaterialShapes.Cookie9Sided, MaterialShapes.Sunny, MaterialShapes.Clover4Leaf),
            modifier = Modifier.padding(top = topPadding, bottom = bottomPadding),
        )
        return
    }
    // Le copertine già comparse non rifanno l'animazione d'ingresso tornando su.
    val appeared = remember { HashSet<String>() }
    LazyVerticalGrid(
        columns = GridCells.Adaptive(104.dp),
        state = gridState,
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = topPadding + 4.dp,
            bottom = bottomPadding + 24.dp,
        ),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        if (progress.running) {
            item(key = "progress", span = { GridItemSpan(maxLineSpan) }) {
                IndexingCard(progress, Modifier.animateItem())
            }
        }
        val quick = data.quick.ifEmpty { if (data.topics.isEmpty()) STARTERS.map { it to 0 } else emptyList() }
        if (quick.isNotEmpty()) {
            item(key = "quick", span = { GridItemSpan(maxLineSpan) }) {
                Column(Modifier.animateItem()) {
                    SectionTitle("Ricerche rapide")
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        quick.forEach { (name, count) -> QuickChip(name, count) { onPick(name) } }
                    }
                }
            }
        }
        if (data.topics.isNotEmpty()) {
            item(key = "explore", span = { GridItemSpan(maxLineSpan) }) {
                SectionTitle("Esplora", Modifier.animateItem())
            }
            itemsIndexed(data.topics, key = { _, t -> t.label }) { i, topic ->
                TopicTile(
                    topic = topic,
                    polygon = TOPIC_SHAPES[i % TOPIC_SHAPES.size],
                    order = i,
                    animateIn = appeared.add(topic.label),
                    modifier = Modifier.animateItem(),
                ) { onPick(topic.name) }
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.titleMediumEmphasized,
        modifier = modifier.padding(top = 8.dp, bottom = 10.dp),
    )
}

@Composable
private fun QuickChip(name: String, count: Int, onClick: () -> Unit) {
    FilledTonalButton(
        onClick = onClick,
        shapes = ButtonDefaults.shapes(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Text(name)
        if (count > 0) {
            Spacer(Modifier.width(8.dp))
            Text(
                count.toString(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.7f),
            )
        }
    }
}

/** Ritaglio che si trasforma dalla forma Material al cerchio (progress 0 → 1). */
private class MorphShape(private val morph: Morph, private val progress: Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val path = morph.toPath(progress)
        path.transform(Matrix().apply { scale(size.width, size.height) })
        return Outline.Generic(path)
    }
}

/**
 * Soggetto riconosciuto (es. "Gatti"): copertina ritagliata in una forma espressiva
 * che alla pressione diventa un cerchio e si comprime; all'ingresso compare a molla, in sequenza.
 */
@Composable
private fun TopicTile(
    topic: SmartIndex.Topic,
    polygon: RoundedPolygon,
    order: Int,
    animateIn: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val motion = MaterialTheme.motionScheme
    val morph = remember(polygon) { Morph(polygon, MaterialShapes.Circle) }
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val press by animateFloatAsState(if (pressed) 1f else 0f, motion.fastSpatialSpec(), label = "press")
    val appear = remember { Animatable(if (animateIn) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (appear.value < 1f) {
            delay(order.coerceAtMost(14) * 35L)
            appear.animateTo(1f, motion.slowSpatialSpec())
        }
    }
    Column(
        modifier.clickable(interaction, indication = null, role = Role.Button, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .graphicsLayer {
                    val a = appear.value
                    val s = lerp(0.55f, 1f, a) * lerp(1f, 0.9f, press)
                    scaleX = s
                    scaleY = s
                    alpha = a.coerceIn(0f, 1f)
                    rotationZ = (1f - a) * -18f
                    shape = MorphShape(morph, press.coerceIn(0f, 1f))
                    clip = true
                }
                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
        ) {
            MediaThumbnail(topic.cover, 256, Modifier.fillMaxSize())
        }
        Text(
            topic.name,
            style = MaterialTheme.typography.titleSmallEmphasized,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 8.dp),
        )
        Text(
            topic.count.toString(),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Stato dell'analisi: forma che si trasforma, conteggio e barra ondulata espressiva. */
@Composable
private fun IndexingCard(progress: SmartIndex.Progress, modifier: Modifier = Modifier) {
    val motion = MaterialTheme.motionScheme
    val fraction by animateFloatAsState(progress.fraction, motion.slowEffectsSpec(), label = "fraction")
    Card(
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(contentAlignment = Alignment.Center) {
                    MorphingShape(
                        shapes = listOf(MaterialShapes.Sunny, MaterialShapes.Cookie9Sided, MaterialShapes.Flower),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(44.dp),
                        segmentMillis = 1400,
                    )
                    Icon(
                        Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Column(Modifier.padding(start = 14.dp)) {
                    Text("Sto imparando le tue foto", style = MaterialTheme.typography.titleMediumEmphasized)
                    Text(
                        "${progress.indexed} di ${progress.total} · tutto resta sul telefono",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            LinearWavyProgressIndicator(
                progress = { fraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp),
            )
        }
    }
}

// -------------------------------------------------------------------- Risultati

@Composable
private fun ResultsGrid(
    items: List<MediaItem>,
    itemsState: androidx.compose.runtime.State<List<MediaItem>>,
    host: GridHost,
    selection: SelectionState,
    columns: Int,
    onColumns: (Int) -> Unit,
    openViewer: (ViewerRequest) -> Unit,
    topPadding: Dp,
    bottomPadding: Dp,
) {
    val model = rememberGridModel(items, groupModeFor(columns))
    if (model == null) {
        Box(Modifier.fillMaxSize()) { LoadingIndicator(Modifier.align(Alignment.Center)) }
        return
    }
    MediaGrid(
        model = model,
        host = host,
        selection = selection,
        baseColumns = columns,
        onColumnsChange = onColumns,
        onOpen = { item ->
            val index = itemsState.value.indexOfFirst { it.id == item.id }
            if (index >= 0) openViewer(ViewerRequest(itemsState, index, host, ViewerMode.Library))
        },
        contentPadding = PaddingValues(top = topPadding, bottom = bottomPadding + 12.dp),
    )
}
