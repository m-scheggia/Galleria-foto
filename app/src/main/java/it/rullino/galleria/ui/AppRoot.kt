package it.rullino.galleria.ui

import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import it.rullino.galleria.ui.components.BottomBarSpace
import it.rullino.galleria.ui.components.LocalSnackbarHostState
import it.rullino.galleria.ui.components.MainNavBar
import it.rullino.galleria.ui.components.RullinoSnackbarHost
import it.rullino.galleria.ui.nav.AppNavHost
import it.rullino.galleria.ui.nav.PhotosRoute
import it.rullino.galleria.ui.nav.SearchRoute
import it.rullino.galleria.ui.nav.TopLevelTab
import it.rullino.galleria.ui.nav.WelcomeRoute
import kotlin.math.roundToInt

/** Radice dell'interfaccia: NavHost, barra di navigazione (solo sulle tab) e snackbar condivisa. */
@Composable
fun AppRoot(onboardingDone: Boolean) {
    val navController = rememberNavController()
    // Deciso una volta sola: il NavHost non deve cambiare destinazione iniziale.
    val startDestination: Any = remember { if (onboardingDone) PhotosRoute else WelcomeRoute }
    val snackbar = remember { SnackbarHostState() }
    val entry by navController.currentBackStackEntryAsState()
    val currentTab = TopLevelTab.entries.firstOrNull { tab ->
        entry?.destination?.hasRoute(tab.route::class) == true
    }
    val motion = MaterialTheme.motionScheme

    CompositionLocalProvider(LocalSnackbarHostState provides snackbar) {
        Box(
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surface),
        ) {
            AppNavHost(navController, startDestination, Modifier.fillMaxSize())

            RullinoSnackbarHost(
                state = snackbar,
                // Sopra la barra di sistema e, sulle tab, sopra barra di navigazione e FAB.
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(bottom = if (currentTab != null) BottomBarSpace else 0.dp),
            )

            // Nelle schermate interne la barra scende fuori dallo schermo restando composta
            // (niente nuova animazione d'ingresso del componente a ogni ritorno). Lo spostamento
            // agisce sul piazzamento, così fuori schermo non intercetta i tocchi.
            var lastTab by remember { mutableStateOf(TopLevelTab.Photos) }
            if (currentTab != null) lastTab = currentTab
            val shown = updateTransition(currentTab != null, label = "barra")
            val hidden by shown.animateFloat(
                transitionSpec = { motion.defaultSpatialSpec() },
                label = "spostamento",
            ) { visible -> if (visible) 0f else 1f }
            val alpha by shown.animateFloat(
                transitionSpec = { if (targetState) motion.defaultEffectsSpec() else motion.fastEffectsSpec() },
                label = "opacità",
            ) { visible -> if (visible) 1f else 0f }
            MainNavBar(
                selected = currentTab ?: lastTab,
                onSelect = { navController.navigateToTab(it) },
                onSearch = { navController.navigate(SearchRoute) },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .layout { measurable, constraints ->
                        val placeable = measurable.measure(constraints)
                        layout(placeable.width, placeable.height) {
                            placeable.place(0, (hidden * placeable.height).roundToInt())
                        }
                    }
                    .graphicsLayer { this.alpha = alpha.coerceIn(0f, 1f) },
            )
        }
    }
}

private fun NavHostController.navigateToTab(tab: TopLevelTab) {
    navigate(tab.route) {
        // Foto è sempre la radice delle tab (la destinazione iniziale può essere il Benvenuto).
        popUpTo(PhotosRoute) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
