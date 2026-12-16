package it.rullino.galleria.ui.nav

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape

/**
 * Ambito delle transizioni condivise (container transform) attorno al NavHost.
 * Usato da «Inizia» → indicizzazione; in fase 03 da cella → visualizzatore.
 */
val LocalSharedTransitionScope = compositionLocalOf<SharedTransitionScope?> { null }

/** Ambito di animazione della destinazione corrente del NavHost. */
val LocalNavAnimatedScope = compositionLocalOf<AnimatedVisibilityScope?> { null }

/** Chiavi delle transizioni condivise. */
object SharedKeys {
    const val StartButton = "start-button"
}

/**
 * Container transform: il contenitore con questa chiave si trasforma in quello con la stessa
 * chiave nella destinazione successiva. Movimento a tutto schermo → molla *slow spatial*.
 * [clipShape] ritaglia il contenitore mentre è in volo. Senza ambito condiviso non fa nulla.
 */
@Composable
fun Modifier.containerTransform(key: String, clipShape: Shape): Modifier {
    val shared = LocalSharedTransitionScope.current ?: return this
    val animated = LocalNavAnimatedScope.current ?: return this
    val motion = MaterialTheme.motionScheme
    return with(shared) {
        this@containerTransform.sharedBounds(
            sharedContentState = rememberSharedContentState(key),
            animatedVisibilityScope = animated,
            boundsTransform = BoundsTransform { _, _ -> motion.slowSpatialSpec() },
            resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds,
            clipInOverlayDuringTransition = OverlayClip(clipShape),
        )
    }
}
