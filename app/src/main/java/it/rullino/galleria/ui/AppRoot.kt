package it.rullino.galleria.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import it.rullino.galleria.ui.components.FloatingNavBar
import it.rullino.galleria.ui.components.LocalSnackbarHostState
import it.rullino.galleria.ui.components.RullinoSnackbarHost
import it.rullino.galleria.ui.nav.AppNavHost
import it.rullino.galleria.ui.nav.SearchRoute
import it.rullino.galleria.ui.nav.TopLevelTab

/** Radice dell'interfaccia: NavHost, barra flottante (solo sulle tab) e snackbar condivisa. */
@Composable
fun AppRoot() {
    val navController = rememberNavController()
    val snackbar = remember { SnackbarHostState() }
    val entry by navController.currentBackStackEntryAsState()
    val currentTab = TopLevelTab.entries.firstOrNull { tab ->
        entry?.destination?.hasRoute(tab.route::class) == true
    }
    val motion = MaterialTheme.motionScheme

    CompositionLocalProvider(LocalSnackbarHostState provides snackbar) {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
            AppNavHost(navController, Modifier.fillMaxSize())

            Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth()) {
                RullinoSnackbarHost(
                    state = snackbar,
                    // Senza barra flottante la snackbar deve stare sopra la barra di sistema.
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (currentTab == null) Modifier.navigationBarsPadding() else Modifier),
                )
                AnimatedVisibility(
                    visible = currentTab != null,
                    enter = slideInVertically(motion.defaultSpatialSpec()) { it } + fadeIn(motion.defaultEffectsSpec()),
                    exit = slideOutVertically(motion.defaultSpatialSpec()) { it } + fadeOut(motion.fastEffectsSpec()),
                ) {
                    Box(
                        Modifier.background(
                            Brush.verticalGradient(listOf(Color.Transparent, MaterialTheme.colorScheme.surface)),
                        ),
                    ) {
                        FloatingNavBar(
                            selected = currentTab ?: TopLevelTab.Photos,
                            onSelect = { navController.navigateToTab(it) },
                            onSearch = { navController.navigate(SearchRoute) },
                            modifier = Modifier.navigationBarsPadding().padding(top = 24.dp),
                        )
                    }
                }
            }
        }
    }
}

private fun NavHostController.navigateToTab(tab: TopLevelTab) {
    navigate(tab.route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
