package it.locale.galleria.ui.screens

import androidx.compose.runtime.Immutable
import it.locale.galleria.data.Album
import it.locale.galleria.data.Albums

@Immutable
sealed interface Screen {
    data object Home : Screen
    data class Album(val kind: AlbumKind) : Screen
    /** Scelta delle foto da mettere in un album. */
    data class AddPhotos(val album: AlbumKind.Folder) : Screen
    data object Settings : Screen
}

@Immutable
sealed interface AlbumKind {
    data class Folder(val id: Long, val name: String, val path: String) : AlbumKind {
        constructor(album: Album) : this(album.id, album.name, album.relativePath)

        /** Android permette di aggiungere foto o video solo in alcune cartelle della memoria principale. */
        val canReceive: Boolean
            get() = id == Albums.idFor(path) && (Albums.accepts(path, video = false) || Albums.accepts(path, video = true))
    }
    data object Favorites : AlbumKind
    data object Videos : AlbumKind
    data object Trash : AlbumKind
}
