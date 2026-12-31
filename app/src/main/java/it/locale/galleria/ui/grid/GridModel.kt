package it.locale.galleria.ui.grid

import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.material3.TopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.toSize
import it.locale.galleria.data.MediaItem
import it.locale.galleria.ui.common.Format
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate

enum class GroupMode { Day, Month }

fun groupModeFor(columns: Int): GroupMode = if (columns >= 6) GroupMode.Month else GroupMode.Day

sealed interface GridEntry {
    val key: Any
}

@Immutable
class HeaderEntry(
    override val key: String,
    val title: String,
    /** Intervallo di indici media [start, end). */
    val start: Int,
    val end: Int,
) : GridEntry

@Immutable
class MediaEntry(val item: MediaItem, val index: Int) : GridEntry {
    override val key: Any get() = item.id
}

@Immutable
class GridModel(
    val media: List<MediaItem>,
    val entries: List<GridEntry>,
    val entryOfMedia: IntArray,
    val mode: GroupMode,
) {
    private val indexById: HashMap<Long, Int> by lazy {
        HashMap<Long, Int>(media.size * 2).also { map -> media.forEachIndexed { i, m -> map[m.id] = i } }
    }

    fun mediaIndexOf(id: Long): Int? = indexById[id]

    /** Elemento media più vicino all'indice di voce indicato (per l'etichetta dello scorrimento rapido). */
    fun mediaNear(entryIndex: Int): MediaItem? {
        for (i in entryIndex.coerceIn(0, entries.lastIndex.coerceAtLeast(0)) until entries.size) {
            (entries[i] as? MediaEntry)?.let { return it.item }
        }
        return media.lastOrNull()
    }

    companion object {
        fun build(media: List<MediaItem>, mode: GroupMode, today: LocalDate): GridModel {
            val entries = ArrayList<GridEntry>(media.size + media.size / 8 + 1)
            val entryOfMedia = IntArray(media.size)
            var currentKey: Any? = null
            var headerIndex = -1
            var headerStart = 0
            var headerTitle = ""
            var headerKey = ""

            fun closeHeader(end: Int) {
                if (headerIndex >= 0) entries[headerIndex] = HeaderEntry(headerKey, headerTitle, headerStart, end)
            }

            media.forEachIndexed { i, item ->
                val date = Format.localDate(item.dateTaken)
                val groupKey: Any = if (mode == GroupMode.Day) date else date.withDayOfMonth(1)
                if (groupKey != currentKey) {
                    closeHeader(i)
                    currentKey = groupKey
                    headerStart = i
                    headerTitle = if (mode == GroupMode.Day) Format.dayHeader(date, today) else Format.monthHeader(date)
                    headerKey = (if (mode == GroupMode.Day) "d:" else "m:") + groupKey.toString()
                    headerIndex = entries.size
                    entries += HeaderEntry(headerKey, headerTitle, i, i)
                }
                entryOfMedia[i] = entries.size
                entries += MediaEntry(item, i)
            }
            closeHeader(media.size)
            return GridModel(media, entries, entryOfMedia, mode)
        }
    }
}

/** Costruisce il modello in background; durante il ricalcolo mostra quello precedente. */
@Composable
fun rememberGridModel(media: List<MediaItem>, mode: GroupMode): GridModel? {
    val holder = remember { arrayOfNulls<GridModel>(1) }
    val state = produceState(initialValue = holder[0], media, mode) {
        val built = withContext(Dispatchers.Default) { GridModel.build(media, mode, LocalDate.now()) }
        holder[0] = built
        value = built
    }
    return state.value
}

/**
 * Collega una griglia al visualizzatore: conosce la posizione delle miniature sullo schermo
 * (per la transizione "container transform") e sa scorrere fino a un elemento.
 */
@Stable
class GridHost(val gridState: LazyGridState) {
    internal var model: GridModel? = null
    internal var originInRoot: Offset = Offset.Zero
    /** Dimensione in px delle miniature attualmente in uso (per riusare la cache all'apertura). */
    var thumbPx: Int = 256
        internal set
    var cornerPx: Float = 0f
        internal set

    /** Barra grande sopra la griglia, da ridurre quando la griglia salta a un elemento più in basso. */
    internal var bar: TopAppBarState? = null

    /** Elemento nascosto nella griglia perché "sollevato" nel visualizzatore. */
    var hiddenId by mutableStateOf<Long?>(null)

    fun boundsOf(id: Long): Rect? {
        val info = gridState.layoutInfo
        val item = info.visibleItemsInfo.firstOrNull { it.key == id } ?: return null
        val top = item.offset.y - info.viewportStartOffset
        return Rect(
            offset = originInRoot + Offset(item.offset.x.toFloat(), top.toFloat()),
            size = item.size.toSize(),
        )
    }

    /** Scorre la griglia (istantaneamente) finché l'elemento è interamente visibile. */
    suspend fun ensureVisible(id: Long) {
        val m = model ?: return
        val mediaIndex = m.mediaIndexOf(id) ?: return
        val entryIndex = m.entryOfMedia[mediaIndex]
        val info = gridState.layoutInfo
        val item = info.visibleItemsInfo.firstOrNull { it.key == id }
        val visibleEnd = info.viewportEndOffset - info.afterContentPadding
        val fully = item != null && item.offset.y >= 0 && item.offset.y + item.size.height <= visibleEnd
        if (!fully) {
            val viewport = info.viewportSize.height - info.beforeContentPadding - info.afterContentPadding
            val cell = item?.size?.height ?: info.visibleItemsInfo.firstOrNull()?.size?.height ?: 0
            // La barra si riduce subito e non con un'animazione: la miniatura deve essere già al suo
            // posto quando la foto ci torna sopra. Se si finisce in cima alla griglia, resta com'era.
            val bar = bar
            val barOffset = bar?.heightOffset ?: 0f
            bar?.let { it.heightOffset = it.heightOffsetLimit }
            gridState.scrollToItem(entryIndex)
            gridState.scrollBy(-((viewport - cell) / 2f).coerceAtLeast(0f))
            if (!gridState.canScrollBackward) bar?.heightOffset = barOffset
        }
    }
}
