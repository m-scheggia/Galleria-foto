package it.rullino.galleria.ui.nav

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute

private typealias Scope = AnimatedContentTransitionScope<NavBackStackEntry>

fun NavDestination?.isTopLevel(): Boolean =
    this != null && TopLevelTab.entries.any { hasRoute(it.route::class) }

/**
 * Transizioni M3 tra schermate, con specifiche prese solo da `MaterialTheme.motionScheme`:
 * fade through tra le tab, asse condiviso orizzontale avanti/indietro (anche nel gesto predittivo).
 */
@Immutable
class NavTransitions(
    private val slidePx: Int,
    private val spatial: FiniteAnimationSpec<IntOffset>,
    private val scaleSpatial: FiniteAnimationSpec<Float>,
    private val fadeIn: FiniteAnimationSpec<Float>,
    private val fadeOut: FiniteAnimationSpec<Float>,
) {
    private fun Scope.betweenTabs() =
        initialState.destination.isTopLevel() && targetState.destination.isTopLevel()

    private fun fadeThroughIn(): EnterTransition =
        fadeIn(fadeIn) + scaleIn(scaleSpatial, initialScale = 0.92f)

    private fun fadeThroughOut(): ExitTransition = fadeOut(fadeOut)

    val enter: Scope.() -> EnterTransition = {
        if (betweenTabs()) fadeThroughIn()
        else slideInHorizontally(spatial) { slidePx } + fadeIn(fadeIn)
    }
    val exit: Scope.() -> ExitTransition = {
        if (betweenTabs()) fadeThroughOut()
        else slideOutHorizontally(spatial) { -slidePx } + fadeOut(fadeOut)
    }
    val popEnter: Scope.() -> EnterTransition = {
        if (betweenTabs()) fadeThroughIn()
        else slideInHorizontally(spatial) { -slidePx } + fadeIn(fadeIn)
    }
    val popExit: Scope.() -> ExitTransition = {
        if (betweenTabs()) fadeThroughOut()
        else slideOutHorizontally(spatial) { slidePx } + fadeOut(fadeOut)
    }
}

@Composable
fun rememberNavTransitions(): NavTransitions {
    val motion = MaterialTheme.motionScheme
    val slidePx = with(LocalDensity.current) { 30.dp.roundToPx() }
    return NavTransitions(
        slidePx = slidePx,
        spatial = motion.defaultSpatialSpec(),
        scaleSpatial = motion.defaultSpatialSpec(),
        fadeIn = motion.defaultEffectsSpec(),
        fadeOut = motion.fastEffectsSpec(),
    )
}
