package it.rullino.galleria

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import it.rullino.galleria.core.haptics.LocalHaptics
import it.rullino.galleria.core.haptics.rememberHaptics
import it.rullino.galleria.core.motion.LocalReducedMotion
import it.rullino.galleria.core.motion.rememberReducedMotion
import it.rullino.galleria.data.media.MediaAccessTracker
import it.rullino.galleria.data.media.MediaRepository
import it.rullino.galleria.data.settings.AppSettings
import javax.inject.Inject
import it.rullino.galleria.ui.AppRoot
import it.rullino.galleria.ui.theme.RullinoTheme
import it.rullino.galleria.ui.theme.isAppInDarkTheme

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    @Inject lateinit var mediaAccess: MediaAccessTracker
    @Inject lateinit var mediaRepository: MediaRepository

    override fun onResume() {
        super.onResume()
        // L'accesso può essere cambiato fuori dall'app (impostazioni, nuova selezione parziale).
        if (mediaAccess.refresh().canRead) mediaRepository.invalidate()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            // Finché DataStore non ha risposto resta lo sfondo della finestra (niente lampo di tema).
            settings?.let { AppContent(it) }
        }
    }

    @Composable
    private fun AppContent(settings: AppSettings) {
        val dark = isAppInDarkTheme(settings.themeMode)
        DisposableEffect(dark) {
            val style = if (dark) {
                SystemBarStyle.dark(Color.TRANSPARENT)
            } else {
                SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
            }
            enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            onDispose {}
        }
        RullinoTheme(themeMode = settings.themeMode, dynamicColors = settings.dynamicColors) {
            CompositionLocalProvider(
                LocalHaptics provides rememberHaptics(settings.hapticsEnabled),
                LocalReducedMotion provides rememberReducedMotion(),
            ) {
                AppRoot(onboardingDone = settings.onboardingDone)
            }
        }
    }
}
