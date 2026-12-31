package it.locale.galleria.ui.grid

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import it.locale.galleria.data.AppSettings
import it.locale.galleria.data.MediaItem
import it.locale.galleria.ui.LocalHaptics
import it.locale.galleria.ui.common.Format
import it.locale.galleria.ui.common.SelectionState
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private val CellSpacing = 2.dp
private val CellCorner = 4.dp

/** Colonne effettive: in orizzontale/tablet la griglia si allarga mantenendo la densità scelta. */
private fun effectiveColumns(base: Int, maxWidth: Dp): Int =
    if (maxWidth > 600.dp) (base * maxWidth.value / 420f).roundToInt().coerceAtLeast(base + 1) else base

@Composable
fun MediaGrid(
    model: GridModel,
    host: GridHost,
    selection: SelectionState,
    baseColumns: Int,
    onColumnsChange: (Int) -> Unit,
    onOpen: (MediaItem) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) {
    val haptics = LocalHaptics.current
    val gridState = host.gridState
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    val currentModel by rememberUpdatedState(model)
    val currentBase by rememberUpdatedState(baseColumns)
    val currentOpen by rememberUpdatedState(onOpen)
    val currentColumnsChange by rememberUpdatedState(onColumnsChange)

    var liveScale by remember { mutableFloatStateOf(1f) }
    var pivot by remember { mutableStateOf(TransformOrigin.Center) }
    var pendingAnchor by remember { mutableStateOf<Pair<Long, Int>?>(null) }

    BoxWithConstraints(
        modifier
            .fillMaxSize()
            .onGloballyPositioned { host.originInRoot = it.positionInRoot() },
    ) {
        val columns = effectiveColumns(baseColumns, maxWidth)
        val cellPx = with(density) { (maxWidth - CellSpacing * (columns - 1)).toPx() / columns }
        val thumbPx = thumbBucket(cellPx)
        val cornerPx = with(density) { CellCorner.toPx() }
        SideEffect {
            host.model = model
            host.thumbPx = thumbPx
            host.cornerPx = cornerPx
        }

        // Mantiene fermo sotto le dita l'elemento su cui si è fatto pinch quando cambiano le colonne.
        LaunchedEffect(model, columns) {
            val anchor = pendingAnchor ?: return@LaunchedEffect
            if (model.mode != groupModeFor(baseColumns)) return@LaunchedEffect
            pendingAnchor = null
            val mi = model.mediaIndexOf(anchor.first) ?: return@LaunchedEffect
            gridState.scrollToItem(model.entryOfMedia[mi])
            val before = gridState.layoutInfo.beforeContentPadding
            gridState.scrollBy(-(anchor.second - before).toFloat())
        }

        fun entryIndexAt(pos: Offset): Int? {
            val info = gridState.layoutInfo
            val x = pos.x.toInt()
            val y = pos.y.toInt() + info.viewportStartOffset
            return info.visibleItemsInfo.firstOrNull {
                x >= it.offset.x && x < it.offset.x + it.size.width &&
                    y >= it.offset.y && y < it.offset.y + it.size.height
            }?.index
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            state = gridState,
            contentPadding = contentPadding,
            horizontalArrangement = Arrangement.spacedBy(CellSpacing),
            verticalArrangement = Arrangement.spacedBy(CellSpacing),
            modifier = Modifier
                .fillMaxSize()
                // 1) Pinch a due dita: cambia il numero di colonne, a gradini, con scatto aptico.
                .pointerInput(Unit) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        var acc = 1f
                        var pinching = false
                        do {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val pressed = event.changes.count { it.pressed }
                            if (pressed >= 2) {
                                val centroid = event.calculateCentroid(useCurrent = true)
                                if (!pinching) {
                                    pinching = true
                                    if (size.width > 0 && size.height > 0) {
                                        pivot = TransformOrigin(centroid.x / size.width, centroid.y / size.height)
                                    }
                                }
                                acc *= event.calculateZoom()
                                val cols = currentBase
                                val change = when {
                                    acc > 1.28f && cols > AppSettings.MIN_COLUMNS -> -1
                                    acc < 1f / 1.28f && cols < AppSettings.MAX_COLUMNS -> 1
                                    else -> 0
                                }
                                if (change != 0) {
                                    val m = currentModel
                                    val info = gridState.layoutInfo
                                    val idx = entryIndexAt(centroid)
                                    val target = (idx?.let { m.entries.getOrNull(it) } as? MediaEntry)
                                        ?: info.visibleItemsInfo.firstNotNullOfOrNull { m.entries.getOrNull(it.index) as? MediaEntry }
                                    val visible = target?.let { t -> info.visibleItemsInfo.firstOrNull { it.key == t.item.id } }
                                    if (target != null && visible != null) {
                                        pendingAnchor = target.item.id to (visible.offset.y - info.viewportStartOffset)
                                    }
                                    currentColumnsChange(cols + change)
                                    haptics.step()
                                    acc = 1f
                                }
                                val atLimit = (acc > 1f && cols <= AppSettings.MIN_COLUMNS) ||
                                    (acc < 1f && cols >= AppSettings.MAX_COLUMNS)
                                val strength = if (atLimit) 0.15f else 0.45f
                                liveScale = (1f + (acc - 1f) * strength).coerceIn(0.92f, 1.08f)
                                event.changes.forEach { if (it.positionChanged()) it.consume() }
                            } else if (pinching) {
                                event.changes.forEach { it.consume() }
                            }
                        } while (event.changes.any { it.pressed })
                        if (pinching) {
                            scope.launch {
                                animate(liveScale, 1f, animationSpec = spring(dampingRatio = 0.6f, stiffness = 500f)) { v, _ ->
                                    liveScale = v
                                }
                            }
                        }
                    }
                }
                .graphicsLayer {
                    scaleX = liveScale
                    scaleY = liveScale
                    transformOrigin = pivot
                }
                // 2) Tocco: apre la foto, oppure la seleziona/deseleziona in modalità selezione.
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = { pos ->
                            val m = currentModel
                            when (val entry = entryIndexAt(pos)?.let { m.entries.getOrNull(it) }) {
                                is MediaEntry -> if (selection.active) {
                                    val wasSelected = selection.isSelected(entry.item.id)
                                    selection.toggle(entry.item)
                                    if (wasSelected) haptics.toggleOff() else haptics.toggleOn()
                                } else {
                                    currentOpen(entry.item)
                                }
                                is HeaderEntry -> if (selection.active) {
                                    val items = m.media.subList(entry.start, entry.end)
                                    val all = items.all { selection.isSelected(it.id) }
                                    selection.setAll(items, !all)
                                    if (all) haptics.toggleOff() else haptics.toggleOn()
                                }
                                null -> Unit
                            }
                        },
                        // Gestita dal rilevatore di trascinamento qui sotto: serve solo a non generare un tap.
                        onLongPress = { },
                    )
                }
                // 3) Pressione prolungata + trascinamento: selezione multipla a intervallo, con auto-scroll.
                .pointerInput(Unit) {
                    coroutineScope {
                        var anchor = -1
                        var last = -1
                        var adding = true
                        var base: Map<Long, MediaItem> = emptyMap()
                        var lastPos = Offset.Zero
                        var speed = 0f
                        var scrollJob: Job? = null
                        val edge = 72.dp.toPx()
                        val maxSpeed = 22.dp.toPx()

                        fun update(pos: Offset, withHaptic: Boolean) {
                            if (anchor < 0) return
                            val m = currentModel
                            val entry = entryIndexAt(pos)?.let { m.entries.getOrNull(it) } as? MediaEntry ?: return
                            if (entry.index == last) return
                            last = entry.index
                            selection.applyRange(base, m.media, min(anchor, last), max(anchor, last), adding)
                            if (withHaptic) haptics.tick()
                        }

                        fun stop() {
                            scrollJob?.cancel()
                            scrollJob = null
                            speed = 0f
                            anchor = -1
                        }

                        fun start(pos: Offset) {
                            val m = currentModel
                            val entry = entryIndexAt(pos)?.let { m.entries.getOrNull(it) }
                            if (entry is MediaEntry) {
                                haptics.longPress()
                                base = selection.snapshot()
                                adding = !selection.isSelected(entry.item.id)
                                anchor = entry.index
                                last = -1
                                lastPos = pos
                                update(pos, withHaptic = false)
                                scrollJob = launch {
                                    while (isActive) {
                                        if (speed != 0f) {
                                            gridState.scrollBy(speed)
                                            update(lastPos, withHaptic = true)
                                        }
                                        delay(16)
                                    }
                                }
                            } else if (entry is HeaderEntry) {
                                haptics.longPress()
                                selection.setAll(m.media.subList(entry.start, entry.end), true)
                            }
                        }

                        fun move(pos: Offset) {
                            lastPos = pos
                            val info = gridState.layoutInfo
                            val top = info.beforeContentPadding + edge
                            val bottom = size.height - info.afterContentPadding - edge
                            val y = pos.y
                            speed = when {
                                y < top -> -((top - y) / edge).coerceIn(0f, 1.5f) * maxSpeed
                                y > bottom -> ((y - bottom) / edge).coerceIn(0f, 1.5f) * maxSpeed
                                else -> 0f
                            }
                            update(pos, withHaptic = true)
                        }

                        // Gesto scritto a mano: dopo la pressione prolungata i movimenti vengono presi nel
                        // passaggio Initial, così lo scroll interno della griglia non li "ruba" mai.
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val press = awaitLongPressOrCancellation(down.id) ?: return@awaitEachGesture
                            start(press.position)
                            if (anchor < 0) return@awaitEachGesture
                            try {
                                press.consume()
                                while (true) {
                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                    val change = event.changes.firstOrNull { it.id == press.id } ?: break
                                    if (!change.pressed) {
                                        change.consume()
                                        break
                                    }
                                    if (event.changes.count { it.pressed } > 1) break
                                    if (change.positionChanged()) move(change.position)
                                    change.consume()
                                }
                            } finally {
                                stop()
                            }
                        }
                    }
                },
        ) {
            items(
                count = model.entries.size,
                key = { model.entries[it].key },
                span = { if (model.entries[it] is HeaderEntry) GridItemSpan(maxLineSpan) else GridItemSpan(1) },
                contentType = { if (model.entries[it] is HeaderEntry) 0 else 1 },
            ) { index ->
                val itemModifier = Modifier.animateItem(
                    fadeInSpec = null,
                    fadeOutSpec = null,
                    placementSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
                )
                when (val entry = model.entries[index]) {
                    is HeaderEntry -> SectionHeader(entry, model, selection, itemModifier)
                    is MediaEntry -> GridCell(
                        item = entry.item,
                        host = host,
                        selection = selection,
                        thumbPx = thumbPx,
                        onOpen = { currentOpen(entry.item) },
                        modifier = itemModifier,
                    )
                }
            }
        }

        val layoutDirection = LocalLayoutDirection.current
        FastScroller(
            state = gridState,
            model = model,
            topPadding = contentPadding.calculateTopPadding(),
            bottomPadding = contentPadding.calculateBottomPadding(),
            endPadding = contentPadding.calculateEndPadding(layoutDirection),
        )
    }
}

@Composable
private fun GridCell(
    item: MediaItem,
    host: GridHost,
    selection: SelectionState,
    thumbPx: Int,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val selected by remember(item.id, selection) { derivedStateOf { selection.isSelected(item.id) } }
    val selecting = selection.active
    val spec = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
    val scale = animateFloatAsState(if (selected) 0.82f else 1f, spec, label = "scale")
    val round = animateFloatAsState(if (selected) 1f else 0f, spec, label = "round")
    val placeholder = MaterialTheme.colorScheme.surfaceContainerHighest
    val description = (if (item.isVideo) "Video del " else "Foto del ") + Format.fullDate(item.dateTaken)

    Box(
        modifier
            .aspectRatio(1f)
            .semantics(mergeDescendants = true) {
                contentDescription = description
                this.selected = selected
                onClick(label = if (selecting) "Seleziona" else "Apri") {
                    if (selecting) selection.toggle(item) else onOpen()
                    true
                }
                onLongClick(label = "Seleziona") {
                    selection.toggle(item)
                    true
                }
            },
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val s = scale.value
                    scaleX = s
                    scaleY = s
                    val r = lerp(CellCorner.toPx(), 22.dp.toPx(), round.value)
                    shape = RoundedCornerShape(r)
                    clip = true
                    alpha = if (host.hiddenId == item.id) 0f else 1f
                }
                .background(placeholder),
        ) {
            MediaThumbnail(item, thumbPx, Modifier.fillMaxSize())
            if (item.isVideo) {
                Row(
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(5.dp)
                        .background(Color.Black.copy(alpha = 0.45f), RoundedCornerShape(50))
                        .padding(start = 4.dp, end = 7.dp, top = 1.dp, bottom = 1.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size(14.dp))
                    Text(
                        Format.duration(item.duration),
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }
            if (item.isFavorite) {
                Icon(
                    Icons.Rounded.Favorite,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(6.dp)
                        .size(16.dp),
                )
            }
        }
        AnimatedVisibility(
            visible = selecting,
            enter = scaleIn(MaterialTheme.motionScheme.fastSpatialSpec()) + fadeIn(),
            exit = scaleOut(MaterialTheme.motionScheme.fastSpatialSpec()) + fadeOut(),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(6.dp),
        ) {
            SelectionCheck(selected)
        }
    }
}

@Composable
fun SelectionCheck(
    selected: Boolean,
    modifier: Modifier = Modifier,
    outline: Color = Color.White,
) {
    val fill = animateFloatAsState(
        if (selected) 1f else 0f,
        MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "check",
    )
    val primary = MaterialTheme.colorScheme.primary
    Box(
        modifier
            .size(24.dp)
            .background(Color.Black.copy(alpha = 0.18f), CircleShape)
            .border(2.dp, outline, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(24.dp)
                .graphicsLayer {
                    val f = fill.value
                    scaleX = f
                    scaleY = f
                    alpha = f.coerceIn(0f, 1f)
                }
                .background(primary, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Rounded.Check,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Composable
private fun SectionHeader(
    entry: HeaderEntry,
    model: GridModel,
    selection: SelectionState,
    modifier: Modifier = Modifier,
) {
    val all by remember(entry, model, selection) {
        derivedStateOf {
            selection.active && (entry.start until entry.end).all { selection.isSelected(model.media[it].id) }
        }
    }
    Row(
        modifier
            .fillMaxWidth()
            .padding(start = 14.dp, end = 12.dp, top = 22.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            entry.title,
            style = MaterialTheme.typography.titleMediumEmphasized,
            modifier = Modifier.weight(1f),
        )
        AnimatedVisibility(
            visible = selection.active,
            enter = scaleIn(MaterialTheme.motionScheme.fastSpatialSpec()) + fadeIn(),
            exit = scaleOut(MaterialTheme.motionScheme.fastSpatialSpec()) + fadeOut(),
        ) {
            SelectionCheck(all, outline = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Maniglia di scorrimento rapido con etichetta del mese e scatti aptici al cambio di mese. */
@Composable
private fun BoxScope.FastScroller(
    state: LazyGridState,
    model: GridModel,
    topPadding: Dp,
    bottomPadding: Dp,
    endPadding: Dp,
) {
    val total = model.entries.size
    if (total < 80) return
    val haptics = LocalHaptics.current
    val density = LocalDensity.current
    var dragging by remember { mutableStateOf(false) }
    var visible by remember { mutableStateOf(false) }
    val scrolling = state.isScrollInProgress

    LaunchedEffect(scrolling, dragging) {
        if (scrolling || dragging) {
            visible = true
        } else {
            delay(1500)
            visible = false
        }
    }
    val alpha by animateFloatAsState(
        if (visible) 1f else 0f,
        MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "scroller",
    )
    val fraction by remember(state, total) {
        derivedStateOf {
            val visibleCount = state.layoutInfo.visibleItemsInfo.size
            val maxFirst = (total - visibleCount).coerceAtLeast(1)
            (state.firstVisibleItemIndex.toFloat() / maxFirst).coerceIn(0f, 1f)
        }
    }
    var dragFraction by remember { mutableFloatStateOf(0f) }
    val grow by animateFloatAsState(
        if (dragging) 1f else 0f,
        MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "grow",
    )

    LaunchedEffect(dragging, total) {
        if (!dragging) return@LaunchedEffect
        snapshotFlow { dragFraction }.collectLatest { f ->
            state.scrollToItem(((total - 1) * f).roundToInt())
        }
    }
    val label = if (dragging) {
        model.mediaNear(((total - 1) * dragFraction).roundToInt())?.let { Format.monthShort(it.dateTaken) }
    } else {
        null
    }
    LaunchedEffect(label) { if (label != null) haptics.tick() }

    BoxWithConstraints(
        Modifier
            .align(Alignment.TopEnd)
            .fillMaxHeight()
            .padding(top = topPadding + 8.dp, bottom = bottomPadding + 8.dp, end = endPadding),
    ) {
        val thumbH = with(density) { 52.dp.toPx() }
        val range = (constraints.maxHeight - thumbH).coerceAtLeast(1f)
        val f = if (dragging) dragFraction else fraction
        if (alpha > 0.01f) {
            Row(
                Modifier
                    .align(Alignment.TopEnd)
                    .offset { IntOffset(0, (f * range).roundToInt()) }
                    .graphicsLayer { this.alpha = alpha },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AnimatedVisibility(
                    visible = label != null,
                    enter = scaleIn(MaterialTheme.motionScheme.fastSpatialSpec(), transformOrigin = TransformOrigin(1f, 0.5f)) + fadeIn(),
                    exit = scaleOut(transformOrigin = TransformOrigin(1f, 0.5f)) + fadeOut(),
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primary,
                        shadowElevation = 3.dp,
                    ) {
                        Text(
                            label.orEmpty(),
                            style = MaterialTheme.typography.titleMediumEmphasized,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                        )
                    }
                }
                Spacer(Modifier.width(10.dp))
                Box(
                    Modifier
                        .graphicsLayer {
                            val s = 1f + 0.12f * grow
                            scaleX = s
                            scaleY = s
                            transformOrigin = TransformOrigin(1f, 0.5f)
                        }
                        .size(width = 30.dp, height = 52.dp)
                        .background(
                            MaterialTheme.colorScheme.primaryContainer,
                            RoundedCornerShape(topStart = 26.dp, bottomStart = 26.dp, topEnd = 6.dp, bottomEnd = 6.dp),
                        )
                        .pointerInput(total) {
                            detectVerticalDragGestures(
                                onDragStart = {
                                    dragFraction = fraction
                                    dragging = true
                                    haptics.gestureStart()
                                },
                                onDragEnd = {
                                    dragging = false
                                    haptics.gestureEnd()
                                },
                                onDragCancel = { dragging = false },
                                onVerticalDrag = { change, dy ->
                                    change.consume()
                                    dragFraction = (dragFraction + dy / range).coerceIn(0f, 1f)
                                },
                            )
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Rounded.UnfoldMore,
                        contentDescription = "Scorrimento rapido",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}
