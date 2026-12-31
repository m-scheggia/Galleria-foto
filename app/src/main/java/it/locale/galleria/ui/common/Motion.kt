package it.locale.galleria.ui.common

import android.graphics.Path
import android.view.animation.PathInterpolator
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.ui.unit.dp

/**
 * Transizioni tra schermate, uguali a quelle di Google Foto (Material "forward/backward" e
 * "fade through"). Sono tutte qui: cambiando questi valori cambia il passaggio di pagina in tutta l'app.
 */
object PageMotion {
    /** Spazio percorso insieme dalle due pagine, quella che entra e quella che esce. */
    val Distance = 96.dp

    /** Curva "emphasized" di Material: parte decisa e frena molto a lungo, senza rimbalzi. */
    private val Emphasized: Easing = PathInterpolator(
        Path().apply {
            cubicTo(0.05f, 0f, 0.133333f, 0.06f, 0.166666f, 0.4f)
            cubicTo(0.208333f, 0.82f, 0.25f, 1f, 1f, 1f)
        },
    ).let { curve -> Easing { curve.getInterpolation(it) } }

    val slide: FiniteAnimationSpec<Float> = tween(450, easing = Emphasized)
    val fadeIn: FiniteAnimationSpec<Float> = tween(83, delayMillis = 50, easing = LinearEasing)
    val fadeOut: FiniteAnimationSpec<Float> = tween(83, delayMillis = 35, easing = LinearEasing)

    /** Cambio tra contenuti dello stesso livello (tab): il vecchio svanisce, poi il nuovo appare salendo appena. */
    fun fadeThrough(): ContentTransform =
        (fadeIn(tween(210, delayMillis = 90, easing = LinearOutSlowInEasing)) +
            slideInVertically(tween(360, delayMillis = 90, easing = LinearOutSlowInEasing)) { it / 50 }) togetherWith
            fadeOut(tween(90, easing = LinearEasing))
}
