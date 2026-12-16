package it.rullino.galleria.core.haptics

import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.VibrationEffect.Composition
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants as H
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalView

/**
 * Punto unico per l'aptica: `Haptics.perform(evento)` (DESIGN.md § Aptica).
 * Le composizioni di primitive si usano solo se il dispositivo le supporta tutte,
 * altrimenti si ripiega sulla costante di sistema più vicina. Rispetta «Vibrazioni».
 */
class Haptics(
    private val view: View,
    private val isEnabled: () -> Boolean,
) {
    private val vibrator: Vibrator? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            view.context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            view.context.getSystemService(Vibrator::class.java)
        }

    fun perform(event: HapticEvent) {
        if (!isEnabled()) return
        when (event) {
            HapticEvent.VaultUnlock -> composeOr(H.CONFIRM) {
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return@composeOr null
                listOf(
                    Primitive(Composition.PRIMITIVE_CLICK),
                    Primitive(Composition.PRIMITIVE_CLICK, delayMs = 60),
                    Primitive(Composition.PRIMITIVE_THUD, delayMs = 80),
                )
            }
            HapticEvent.VaultLock -> composeOr(H.CONTEXT_CLICK) {
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return@composeOr null
                listOf(
                    Primitive(Composition.PRIMITIVE_LOW_TICK),
                    Primitive(Composition.PRIMITIVE_THUD, scale = 0.4f, delayMs = 40),
                )
            }
            HapticEvent.PinDigit -> view(H.KEYBOARD_TAP)
            HapticEvent.PinWrong -> view(H.REJECT)
            HapticEvent.FavoriteOn -> composeOr(H.CONFIRM) {
                listOf(
                    Primitive(Composition.PRIMITIVE_QUICK_RISE, scale = 0.7f),
                    Primitive(Composition.PRIMITIVE_CLICK),
                )
            }
            HapticEvent.LongPress -> view(H.LONG_PRESS)
            HapticEvent.DragSelectStep -> view(segmentTick())
            HapticEvent.GridColumnsChange -> view(
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    H.GESTURE_THRESHOLD_ACTIVATE
                } else {
                    H.CONTEXT_CLICK
                },
            )
            HapticEvent.MonthChange -> view(
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    H.SEGMENT_FREQUENT_TICK
                } else {
                    H.TEXT_HANDLE_MOVE
                },
            )
            HapticEvent.SliderStep -> view(H.CLOCK_TICK)
            HapticEvent.SliderZero -> view(H.CONFIRM)
            HapticEvent.ClipSplit -> view(H.CONFIRM)
            HapticEvent.TrimSnap -> view(segmentTick())
            HapticEvent.CleanupDone -> composeOr(H.CONFIRM) {
                listOf(
                    Primitive(Composition.PRIMITIVE_SLOW_RISE, scale = 0.8f),
                    Primitive(Composition.PRIMITIVE_CLICK, delayMs = 20),
                )
            }
            HapticEvent.ToggleOn -> view(
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) H.TOGGLE_ON else H.CLOCK_TICK,
            )
            HapticEvent.ToggleOff -> view(
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) H.TOGGLE_OFF else H.CLOCK_TICK,
            )
        }
    }

    private fun segmentTick(): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) H.SEGMENT_TICK else H.CLOCK_TICK

    private fun view(constant: Int) {
        view.performHapticFeedback(constant)
    }

    private data class Primitive(val id: Int, val scale: Float = 1f, val delayMs: Int = 0)

    /** Suona la composizione se tutte le primitive sono supportate, altrimenti la costante. */
    private inline fun composeOr(fallback: Int, primitives: () -> List<Primitive>?) {
        val list = primitives()
        val vib = vibrator
        if (list == null || vib == null || !vib.hasVibrator() ||
            !vib.areAllPrimitivesSupported(*list.map { it.id }.toIntArray())
        ) {
            view(fallback)
            return
        }
        val effect = VibrationEffect.startComposition().apply {
            list.forEach { addPrimitive(it.id, it.scale, it.delayMs) }
        }.compose()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            vib.vibrate(effect, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_TOUCH))
        } else {
            vib.vibrate(effect)
        }
    }
}

val LocalHaptics = staticCompositionLocalOf<Haptics> { error("Haptics non fornito") }

@Composable
fun rememberHaptics(enabled: Boolean): Haptics {
    val view = LocalView.current
    val currentEnabled = rememberUpdatedState(enabled)
    return remember(view) { Haptics(view) { currentEnabled.value } }
}
