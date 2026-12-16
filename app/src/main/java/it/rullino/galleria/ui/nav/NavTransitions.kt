package it.rullino.galleria.ui.nav

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
import it.rullino.galleria.core.motion.LocalReducedMotion

private typealias Scope = AnimatedContentTransitionScope<NavBackStackEntry>

/** Durata di riferimento del gesto predittivo: token M3 «medium 4» (400 ms). */
private const val PredictiveBackMillis = 400

fun NavDestination?.isTopLevel(): Boolean =
    this != null && TopLevelTab.entries.any { hasRoute(it.route::class) }

private fun NavDestination?.isOnboarding(): Boolean =
    this != null && (hasRoute(WelcomeRoute::class) || hasRoute(IndexingRoute::class) || hasRoute(AccessDeniedRoute::class))

/** «Inizia» → indicizzazione: lo schermo nuovo nasce dal pulsante (container transform), niente scorrimento. */
private fun Scope.isStartContainerTransform(): Boolean =
    (initialState.destination.hasRoute(WelcomeRoute::class) && targetState.destination.hasRoute(IndexingRoute::class)) ||
        (initialState.destination.hasRoute(IndexingRoute::class) && targetState.destination.hasRoute(WelcomeRoute::class))

/**
 * Transizioni M3 tra schermate, con specifiche prese solo da `MaterialTheme.motionScheme`:
 * fade through tra le tab, asse condiviso orizzontale avanti/indietro. Il gesto «indietro»
 * predittivo usa le stesse transizioni di ritorno (vedi [predictivePopEnter]).
 * Con «Rimuovi animazioni» ([reducedMotion]) restano solo dissolvenze.
 */
@Immutable
class NavTransitions(
    private val slidePx: Int,
    private val spatial: FiniteAnimationSpec<IntOffset>,
    private val scaleSpatial: FiniteAnimationSpec<Float>,
    private val fadeIn: FiniteAnimationSpec<Float>,
    private val fadeOut: FiniteAnimationSpec<Float>,
    private val slowFade: FiniteAnimationSpec<Float>,
    private val reducedMotion: Boolean,
) {
    // Tra le tab e nel primo avvio: fade through. Senza animazioni: sempre e solo dissolvenza.
    private fun Scope.fadeThrough() = reducedMotion ||
        (initialState.destination.isTopLevel() && targetState.destination.isTopLevel()) ||
        initialState.destination.isOnboarding() || targetState.destination.isOnboarding()

    private fun fadeThroughIn(): EnterTransition =
        if (reducedMotion) fadeIn(fadeIn) else fadeIn(fadeIn) + scaleIn(scaleSpatial, initialScale = 0.92f)

    private fun fadeThroughOut(): ExitTransition = fadeOut(fadeOut)

    val enter: Scope.() -> EnterTransition = {
        when {
            isStartContainerTransform() -> EnterTransition.None
            fadeThrough() -> fadeThroughIn()
            else -> slideInHorizontally(spatial) { slidePx } + fadeIn(fadeIn)
        }
    }
    val exit: Scope.() -> ExitTransition = {
        when {
            isStartContainerTransform() -> fadeOut(fadeOut)
            fadeThrough() -> fadeThroughOut()
            else -> slideOutHorizontally(spatial) { -slidePx } + fadeOut(fadeOut)
        }
    }
    val popEnter: Scope.() -> EnterTransition = {
        when {
            isStartContainerTransform() -> fadeIn(fadeIn)
            fadeThrough() -> fadeThroughIn()
            else -> slideInHorizontally(spatial) { -slidePx } + fadeIn(fadeIn)
        }
    }
    val popExit: Scope.() -> ExitTransition = {
        when {
            isStartContainerTransform() -> fadeOut(fadeOut)
            fadeThrough() -> fadeThroughOut()
            else -> slideOutHorizontally(spatial) { slidePx } + fadeOut(fadeOut)
        }
    }

    /*
     * Gesto «indietro» predittivo. Senza questi NavHost usa i suoi predefiniti (scaleOut al 70%
     * senza dissolvenza): la pagina restava rimpicciolita e spariva di colpo.
     * Il gesto «scorre» la transizione in proporzione al dito. La pagina che esce (disegnata
     * sopra) si rimpicciolisce al 90% e si sposta di 30 dp come nell'asse condiviso; la
     * dissolvenza accelera verso la fine (resta quasi piena mentre si trascina, svanisce alla
     * conferma), così gesto e freccia «indietro» finiscono allo stesso modo.
     */
    val predictivePopEnter: Scope.(Int) -> EnterTransition = {
        when {
            reducedMotion -> fadeIn(fadeIn)
            else -> slideInHorizontally(gesture()) { -slidePx } + fadeIn(gesture())
        }
    }
    // Il bordo del gesto è ignorato: da destra o da sinistra l'animazione è la stessa
    // (indietro = verso destra, come l'asse condiviso della freccia «indietro»).
    val predictivePopExit: Scope.(Int) -> ExitTransition = {
        if (reducedMotion) {
            fadeOut(fadeOut)
        } else {
            scaleOut(gesture(), targetScale = 0.9f) +
                slideOutHorizontally(gesture()) { slidePx } +
                fadeOut(tween(PredictiveBackMillis, easing = FastOutLinearInEasing))
        }
    }

    /*
     * Durante il gesto il tempo lo dà il dito: NavHost converte l'avanzamento del gesto in una
     * frazione della durata. Con una molla (molto rapida all'inizio) la transizione sarebbe già
     * quasi finita al primo centimetro; con andamento lineare la pagina segue il dito 1:1.
     */
    private fun <T> gesture() = tween<T>(PredictiveBackMillis, easing = LinearEasing)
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
        slowFade = motion.slowEffectsSpec(),
        reducedMotion = LocalReducedMotion.current,
    )
}
