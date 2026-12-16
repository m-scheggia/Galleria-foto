package it.rullino.galleria.ui.nav

import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import it.rullino.galleria.BuildConfig
import it.rullino.galleria.R
import it.rullino.galleria.feature.albums.AlbumsScreen
import it.rullino.galleria.feature.debug.DebugScreen
import it.rullino.galleria.feature.memories.MemoriesScreen
import it.rullino.galleria.feature.photos.PhotosScreen
import it.rullino.galleria.feature.placeholder.PlaceholderScreen

@Composable
fun AppNavHost(navController: NavHostController, modifier: Modifier = Modifier) {
    val t = rememberNavTransitions()
    val back: () -> Unit = { navController.popBackStack() }
    NavHost(
        navController = navController,
        startDestination = PhotosRoute,
        modifier = modifier,
        enterTransition = t.enter,
        exitTransition = t.exit,
        popEnterTransition = t.popEnter,
        popExitTransition = t.popExit,
    ) {
        composable<PhotosRoute> {
            PhotosScreen(
                onOpenItem = { navController.navigate(ViewerRoute(it)) },
                onOpenSettings = { navController.navigate(SettingsRoute) },
            )
        }
        composable<AlbumsRoute> {
            AlbumsScreen(onOpenAlbum = { navController.navigate(AlbumDetailRoute(it)) })
        }
        composable<MemoriesRoute> {
            MemoriesScreen(onOpenMemory = { navController.navigate(MemoryDetailRoute(it)) })
        }

        placeholder<ViewerRoute>(R.string.screen_viewer, "03", back)
        placeholder<VideoPlayerRoute>(R.string.screen_video_player, "04", back)
        placeholder<AlbumDetailRoute>(R.string.screen_album_detail, "05", back)
        placeholder<TrashRoute>(R.string.screen_trash, "05", back)
        placeholder<SearchRoute>(R.string.screen_search, "06", back)
        placeholder<PlacesRoute>(R.string.screen_places, "06", back)
        placeholder<MemoryDetailRoute>(R.string.screen_memory_detail, "07", back)
        placeholder<PrivateFolderRoute>(R.string.screen_private_folder, "08", back)
        placeholder<PhotoEditorRoute>(R.string.screen_photo_editor, "09", back)
        placeholder<VideoEditorRoute>(R.string.screen_video_editor, "10", back)
        placeholder<CleanupRoute>(R.string.screen_cleanup, "11", back)

        composable<SettingsRoute> {
            PlaceholderScreen(stringResource(R.string.screen_settings), "12", back) {
                if (BuildConfig.DEBUG) {
                    FilledTonalButton(onClick = { navController.navigate(DebugRoute) }) {
                        Text(stringResource(R.string.debug_open))
                    }
                }
            }
        }
        if (BuildConfig.DEBUG) {
            composable<DebugRoute> { DebugScreen(onBack = back) }
        }
    }
}

private inline fun <reified T : Any> NavGraphBuilder.placeholder(
    title: Int,
    phase: String,
    noinline onBack: () -> Unit,
) {
    composable<T> { PlaceholderScreen(stringResource(title), phase, onBack) }
}
