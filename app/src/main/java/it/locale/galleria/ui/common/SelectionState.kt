package it.locale.galleria.ui.common

import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import it.locale.galleria.data.MediaItem

@Stable
class SelectionState {
    private val map = mutableStateMapOf<Long, MediaItem>()

    val active: Boolean by derivedStateOf { map.isNotEmpty() }
    val count: Int by derivedStateOf { map.size }

    val items: List<MediaItem> get() = map.values.sortedByDescending { it.dateTaken }

    fun isSelected(id: Long): Boolean = map.containsKey(id)

    fun toggle(item: MediaItem) {
        if (map.remove(item.id) == null) map[item.id] = item
    }

    fun setAll(items: List<MediaItem>, selected: Boolean) {
        if (selected) items.forEach { map[it.id] = it } else items.forEach { map.remove(it.id) }
    }

    fun clear() = map.clear()

    fun snapshot(): Map<Long, MediaItem> = HashMap(map)

    /** Selezione a trascinamento: base iniziale +/- l'intervallo lo..hi, scrivendo solo le differenze. */
    fun applyRange(
        base: Map<Long, MediaItem>,
        media: List<MediaItem>,
        lo: Int,
        hi: Int,
        adding: Boolean,
    ) {
        val target = HashMap(base)
        for (i in lo..hi) {
            val item = media.getOrNull(i) ?: continue
            if (adding) target[item.id] = item else target.remove(item.id)
        }
        val toRemove = map.keys.filter { it !in target }
        toRemove.forEach { map.remove(it) }
        target.forEach { (k, v) -> if (!map.containsKey(k)) map[k] = v }
    }

    /** Elimina dalla selezione gli elementi che non esistono più. */
    fun retainOnly(ids: Set<Long>) {
        val gone = map.keys.filter { it !in ids }
        gone.forEach { map.remove(it) }
    }
}
