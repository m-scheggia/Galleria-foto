package it.rullino.galleria.ui.nav

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import it.rullino.galleria.R
import kotlinx.serialization.Serializable

// Rotte tipizzate di tutte le schermate previste dalle fasi (molte ancora segnaposto).

// --- Primo avvio (fase 01) ---
@Serializable data object WelcomeRoute
@Serializable data object IndexingRoute
@Serializable data object AccessDeniedRoute

// --- Tab principali ---
@Serializable data object PhotosRoute
@Serializable data object AlbumsRoute
@Serializable data object MemoriesRoute

// --- Schermate interne ---
@Serializable data class ViewerRoute(val mediaId: Long)            // fase 03
@Serializable data class VideoPlayerRoute(val mediaId: Long)       // fase 04
@Serializable data class AlbumDetailRoute(val albumId: Long)       // fase 05
@Serializable data object TrashRoute                               // fase 05
@Serializable data object SearchRoute                              // fase 06
@Serializable data object PlacesRoute                              // fase 06
@Serializable data class MemoryDetailRoute(val memoryId: Long)     // fase 07
@Serializable data object PrivateFolderRoute                       // fase 08
@Serializable data class PhotoEditorRoute(val mediaId: Long)       // fase 09
@Serializable data class VideoEditorRoute(val mediaId: Long)       // fase 10
@Serializable data object CleanupRoute                             // fase 11
@Serializable data object SettingsRoute                            // fase 12
@Serializable data object DebugRoute                               // solo build debug

/** Le tre voci della barra di navigazione. */
enum class TopLevelTab(
    val route: Any,
    @param:StringRes val label: Int,
    @param:DrawableRes val icon: Int,
) {
    Photos(PhotosRoute, R.string.tab_photos, R.drawable.ic_photo),
    Albums(AlbumsRoute, R.string.tab_albums, R.drawable.ic_album),
    Memories(MemoriesRoute, R.string.tab_memories, R.drawable.ic_memories),
}
