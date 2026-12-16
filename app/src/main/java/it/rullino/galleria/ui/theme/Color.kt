package it.rullino.galleria.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// Palette «Rullino» (DESIGN.md § Colori): mandarino, lime, viola.

val RullinoDarkColors: ColorScheme = darkColorScheme(
    primary = Color(0xFFFF8A4C),
    onPrimary = Color(0xFF2B0E00),
    primaryContainer = Color(0xFFFFDBC9),
    onPrimaryContainer = Color(0xFF3A1300),
    secondary = Color(0xFFFFB38A),
    onSecondary = Color(0xFF2B0E00),
    secondaryContainer = Color(0xFF4A2C1C),
    onSecondaryContainer = Color(0xFFFFDBC9),
    surfaceDim = Color(0xFF15110E),
    surfaceBright = Color(0xFF3C3530),
    tertiary = Color(0xFFD4F25A),
    onTertiary = Color(0xFF1E2600),
    tertiaryContainer = Color(0xFF3C4A00),
    onTertiaryContainer = Color(0xFFE6FF8F),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF15110E),
    onBackground = Color(0xFFF3E9E1),
    surface = Color(0xFF15110E),
    onSurface = Color(0xFFF3E9E1),
    surfaceVariant = Color(0xFF3A322B),
    onSurfaceVariant = Color(0xFFD6C6B9),
    surfaceContainerLowest = Color(0xFF100C09),
    surfaceContainerLow = Color(0xFF221C17),
    surfaceContainer = Color(0xFF251F1A),
    surfaceContainerHigh = Color(0xFF2F2822),
    surfaceContainerHighest = Color(0xFF3A322B),
    outline = Color(0xFFB9A99C),
    outlineVariant = Color(0xFF5C4F45),
    inverseSurface = Color(0xFFF3E9E1),
    inverseOnSurface = Color(0xFF221A14),
    inversePrimary = Color(0xFF9A3E00),
)

val RullinoLightColors: ColorScheme = lightColorScheme(
    primary = Color(0xFFFF8A4C),
    onPrimary = Color(0xFF2B0E00),
    primaryContainer = Color(0xFFFFC7A8),
    onPrimaryContainer = Color(0xFF3A1300),
    secondary = Color(0xFF9A3E00),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFDBC9),
    onSecondaryContainer = Color(0xFF3A1300),
    surfaceDim = Color(0xFFE8D7CC),
    surfaceBright = Color(0xFFFFF8F4),
    tertiary = Color(0xFFD4F25A),
    onTertiary = Color(0xFF1E2600),
    tertiaryContainer = Color(0xFFDDF59A),
    onTertiaryContainer = Color(0xFF2C3700),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF93000A),
    background = Color(0xFFFFF8F4),
    onBackground = Color(0xFF221A14),
    surface = Color(0xFFFFF8F4),
    onSurface = Color(0xFF221A14),
    surfaceVariant = Color(0xFFE6D6CA),
    onSurfaceVariant = Color(0xFF53443A),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF8EBE2),
    surfaceContainer = Color(0xFFF4E6DC),
    surfaceContainerHigh = Color(0xFFF1E4DB),
    surfaceContainerHighest = Color(0xFFE6D6CA),
    outline = Color(0xFF85736A),
    outlineVariant = Color(0xFFD3C3B8),
    inverseSurface = Color(0xFF382E28),
    inverseOnSurface = Color(0xFFFFEDE4),
    inversePrimary = Color(0xFFFFB38A),
)

/** Cartella privata: schema viola, sempre scuro, indipendente da tema e colori dinamici. */
val PrivateFolderColors: ColorScheme = darkColorScheme(
    primary = Color(0xFFC8B2FF),
    onPrimary = Color(0xFF22005D),
    primaryContainer = Color(0xFF4B2F94),
    onPrimaryContainer = Color(0xFFE9DDFF),
    secondary = Color(0xFFC8B2FF),
    onSecondary = Color(0xFF22005D),
    secondaryContainer = Color(0xFF4B2F94),
    onSecondaryContainer = Color(0xFFE9DDFF),
    tertiary = Color(0xFFD4F25A),
    onTertiary = Color(0xFF1E2600),
    background = Color(0xFF120F17),
    onBackground = Color(0xFFEAE1F2),
    surface = Color(0xFF120F17),
    onSurface = Color(0xFFEAE1F2),
    onSurfaceVariant = Color(0xFFCBC2DB),
    surfaceContainerLow = Color(0xFF1B1622),
    surfaceContainer = Color(0xFF221B2C),
    surfaceContainerHigh = Color(0xFF2B2436),
    surfaceContainerHighest = Color(0xFF362E42),
    outline = Color(0xFF958DA5),
    outlineVariant = Color(0xFF4A4458),
)

/** Ruoli che M3 non ha: accento per testo (link, icone delle righe). */
@Immutable
data class RullinoExtraColors(val accentText: Color)

val DarkExtraColors = RullinoExtraColors(accentText = Color(0xFFFFB38A))
val LightExtraColors = RullinoExtraColors(accentText = Color(0xFF9A3E00))
