package it.rullino.galleria.data.media

import android.content.ContentResolver
import androidx.paging.PagingSource
import androidx.paging.PagingState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Pagine di MediaStore con chiave = offset. Placeholder abilitati: la griglia conosce il totale. */
internal class MediaPagingSource(
    private val resolver: ContentResolver,
) : PagingSource<Int, MediaItem>() {

    override val jumpingSupported: Boolean get() = true

    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, MediaItem> =
        withContext(Dispatchers.IO) {
            try {
                val total = MediaStoreQueries.count(resolver)
                val requested = params.key ?: 0
                // In «prepend» la chiave è l'offset di fine pagina: si legge la pagina che lo precede.
                val offset = when (params) {
                    is LoadParams.Prepend -> (requested - params.loadSize).coerceAtLeast(0)
                    else -> requested.coerceIn(0, total)
                }
                val size = when (params) {
                    is LoadParams.Prepend -> requested - offset
                    else -> params.loadSize
                }
                val items = if (size > 0) MediaStoreQueries.page(resolver, offset, size) else emptyList()
                val end = offset + items.size
                LoadResult.Page(
                    data = items,
                    prevKey = if (offset > 0) offset else null,
                    nextKey = if (end < total && items.isNotEmpty()) end else null,
                    itemsBefore = offset,
                    itemsAfter = (total - end).coerceAtLeast(0),
                )
            } catch (e: SecurityException) {
                // Permesso revocato mentre l'app era aperta: lista vuota, la UI mostra lo stato «negato».
                LoadResult.Page(emptyList(), null, null, 0, 0)
            }
        }

    override fun getRefreshKey(state: PagingState<Int, MediaItem>): Int? {
        val anchor = state.anchorPosition ?: return null
        return (anchor - state.config.initialLoadSize / 2).coerceAtLeast(0)
    }
}
