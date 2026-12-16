package it.rullino.galleria.ui.nav

import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import it.rullino.galleria.BuildConfig
import it.rullino.galleria.R
import it.rullino.galleria.feature.access.AccessDeniedScreen
import it.rullino.galleria.feature.albums.AlbumsScreen
import it.rullino.galleria.feature.debug.DebugScreen
import it.rullino.galleria.feature.indexing.IndexingScreen
import it.rullino.galleria.feature.memories.MemoriesScreen
import it.rullino.galleria.feature.photos.PhotosScreen
import it.rullino.galleria.feature.placeholder.PlaceholderScreen
import it.rullino.galleria.feature.welcome.WelcomeScreen

@Composable
fun AppNavHost(navController: NavHostController, startDestination: Any, modifier: Modifier = Modifier) {
    val t = rememberNavTransitions()
    val back: () -> Unit = { navController.popBackStack() }
    // Sostituisce tutta la pila: dal primo avvio non si torna indietro.
    val replaceAll: (Any) -> Unit = { route ->
        navController.navigate(route) { popUpTo(navController.graph.id) { inclusive = true } }
    }

    SharedTransitionLayout(modifier) {
        CompositionLocalProvider(LocalSharedTransitionScope provides this) {
            NavHost(
                navController = navController,
                startDestination = startDestination,
                enterTransition = t.enter,
                exitTransition = t.exit,
                popEnterTransition = t.popEnter,
                popExitTransition = t.popExit,
                predictivePopEnterTransition = t.predictivePopEnter,
                predictivePopExitTransition = t.predictivePopExit,
            ) {
                animated<WelcomeRoute> { WelcomeScreen(onStart = { navController.navigate(IndexingRoute) }) }
                animated<IndexingRoute> {
                    IndexingScreen(
                        onFinished = { replaceAll(PhotosRoute) },
                        onDenied = { replaceAll(AccessDeniedRoute) },
                    )
                }
                composable<AccessDeniedRoute> {
                    AccessDeniedScreen(onGranted = { replaceAll(IndexingRoute) })
                }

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
    }
}

/** Destinazione che partecipa alle transizioni condivise: espone il proprio ambito di animazione. */
private inline fun <reified T : Any> NavGraphBuilder.animated(
    noinline content: @Composable AnimatedContentScope.(NavBackStackEntry) -> Unit,
) {
    composable<T> { entry ->
        CompositionLocalProvider(LocalNavAnimatedScope provides this) { content(entry) }
    }
}

private inline fun <reified T : Any> NavGraphBuilder.placeholder(
    title: Int,
    phase: String,
    noinline onBack: () -> Unit,
) {
    composable<T> { PlaceholderScreen(stringResource(title), phase, onBack) }
}
