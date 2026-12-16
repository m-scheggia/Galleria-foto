package it.rullino.galleria.core.motion

import android.content.Context
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext

/**
 * `true` quando nel sistema è attivo «Rimuovi animazioni» (scala durata animazioni = 0).
 * Compose in quel caso porta già ogni animazione alla fine; qui servono a togliere
 * movimenti e ritardi scritti da noi (es. le attese a cascata delle forme).
 */
val LocalReducedMotion = staticCompositionLocalOf { false }

private fun Context.animationsRemoved(): Boolean =
    Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f

/** Legge l'impostazione di sistema e la aggiorna se cambia mentre l'app è aperta. */
@Composable
fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    var removed by remember { mutableStateOf(context.animationsRemoved()) }
    DisposableEffect(context) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                removed = context.animationsRemoved()
            }
        }
        context.contentResolver.registerContentObserver(
            Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE), false, observer,
        )
        onDispose { context.contentResolver.unregisterContentObserver(observer) }
    }
    return removed
}
