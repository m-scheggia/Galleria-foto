package it.locale.galleria.ui

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalView
import it.locale.galleria.data.AppSettings

/**
 * Feedback aptico semantico: ogni gesto ha il suo "sapore" tattile.
 * Usa le costanti di sistema (rispettano le impostazioni del telefono) con fallback per API < 34.
 */
@Stable
class Haptics(private val view: View, private val settings: AppSettings?) {

    private val modern = Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE

    private fun perform(constant: Int) {
        if (settings?.haptics == false) return
        view.performHapticFeedback(constant)
    }

    /** Scatto leggerissimo e frequente: aggiunta di un elemento durante la selezione a trascinamento. */
    fun tick() = perform(
        if (modern) HapticFeedbackConstants.SEGMENT_FREQUENT_TICK else HapticFeedbackConstants.CLOCK_TICK,
    )

    /** Scatto marcato: cambio di gradino (colonne della griglia, sezioni dello scorrimento rapido). */
    fun step() = perform(
        if (modern) HapticFeedbackConstants.SEGMENT_TICK else HapticFeedbackConstants.CONTEXT_CLICK,
    )

    /** Pressione prolungata: ingresso in modalità selezione. */
    fun longPress() = perform(HapticFeedbackConstants.LONG_PRESS)

    /** Tocco su un controllo (tab, pulsanti della barra). */
    fun click() = perform(HapticFeedbackConstants.VIRTUAL_KEY)

    /** La selezione del testo avanza di un carattere o di una parola. */
    fun textMove() = perform(HapticFeedbackConstants.TEXT_HANDLE_MOVE)

    /** Azione completata con successo. */
    fun confirm() = perform(HapticFeedbackConstants.CONFIRM)

    /** Azione annullata / rifiutata. */
    fun reject() = perform(HapticFeedbackConstants.REJECT)

    fun toggleOn() = perform(
        if (modern) HapticFeedbackConstants.TOGGLE_ON else HapticFeedbackConstants.CONTEXT_CLICK,
    )

    fun toggleOff() = perform(
        if (modern) HapticFeedbackConstants.TOGGLE_OFF else HapticFeedbackConstants.CLOCK_TICK,
    )

    /** Un gesto ha superato la soglia (es. trascina-per-chiudere: rilasciando si chiude). */
    fun thresholdActivate() = perform(
        if (modern) HapticFeedbackConstants.GESTURE_THRESHOLD_ACTIVATE else HapticFeedbackConstants.CONTEXT_CLICK,
    )

    /** Il gesto è tornato sotto la soglia. */
    fun thresholdDeactivate() = perform(
        if (modern) HapticFeedbackConstants.GESTURE_THRESHOLD_DEACTIVATE else HapticFeedbackConstants.CLOCK_TICK,
    )

    fun gestureStart() = perform(HapticFeedbackConstants.GESTURE_START)

    fun gestureEnd() = perform(HapticFeedbackConstants.GESTURE_END)

    /** Raggiunto un limite (zoom massimo, inizio/fine elenco). */
    fun edge() = perform(HapticFeedbackConstants.CLOCK_TICK)
}

val LocalHaptics = staticCompositionLocalOf<Haptics> { error("Haptics non fornito") }

@Composable
fun rememberHaptics(settings: AppSettings): Haptics {
    val view = LocalView.current
    return remember(view, settings) { Haptics(view, settings) }
}
