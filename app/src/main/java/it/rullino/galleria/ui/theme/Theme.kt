package it.rullino.galleria.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import it.rullino.galleria.data.settings.ThemeMode

val LocalExtraColors = staticCompositionLocalOf { DarkExtraColors }

@Composable
fun isAppInDarkTheme(mode: ThemeMode): Boolean = when (mode) {
    ThemeMode.System -> isSystemInDarkTheme()
    ThemeMode.Light -> false
    ThemeMode.Dark -> true
}

/** Tema dell'app: «Rullino» o colori dinamici di sistema; motion sempre Expressive. */
@Composable
fun RullinoTheme(
    themeMode: ThemeMode = ThemeMode.Dark,
    dynamicColors: Boolean = false,
    content: @Composable () -> Unit,
) {
    val dark = isAppInDarkTheme(themeMode)
    val context = LocalContext.current
    // I colori dinamici esistono da Android 12 (API 31); su Android 11 resta lo schema «Rullino».
    val dynamic = dynamicColors && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val colors = when {
        dynamic && dark -> dynamicDarkColorScheme(context)
        dynamic -> dynamicLightColorScheme(context)
        dark -> RullinoDarkColors
        else -> RullinoLightColors
    }
    val extra = if (dark) DarkExtraColors else LightExtraColors
    CompositionLocalProvider(LocalExtraColors provides extra) {
        MaterialExpressiveTheme(
            colorScheme = colors,
            motionScheme = MotionScheme.expressive(),
            shapes = RullinoShapes,
            typography = RullinoTypography,
            content = content,
        )
    }
}

/** Tema viola della cartella privata: sempre scuro, ignora tema e colori dinamici. */
@Composable
fun PrivateFolderTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalExtraColors provides DarkExtraColors.copy(accentText = PrivateFolderColors.primary)) {
        MaterialExpressiveTheme(
            colorScheme = PrivateFolderColors,
            motionScheme = MotionScheme.expressive(),
            shapes = RullinoShapes,
            typography = RullinoTypography,
            content = content,
        )
    }
}
