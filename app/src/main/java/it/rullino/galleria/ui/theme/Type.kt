package it.rullino.galleria.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import it.rullino.galleria.R

/**
 * Roboto Flex variabile (DESIGN.md § Tipografia). Ogni combinazione peso/larghezza
 * è una famiglia a sé, perché gli assi variabili si fissano sul singolo Font.
 */
private fun robotoFlex(weight: Int, width: Float = 100f): FontFamily = FontFamily(
    Font(
        resId = R.font.roboto_flex,
        weight = FontWeight(weight),
        variationSettings = FontVariation.Settings(
            FontVariation.weight(weight),
            FontVariation.width(width),
        ),
    ),
)

private val FlexRegular = robotoFlex(400)
private val FlexMedium = robotoFlex(500)
private val FlexSemiBold = robotoFlex(600)
private val FlexSection = robotoFlex(750, 125f)
private val FlexDialog = robotoFlex(800, 125f)
private val FlexPageTitle = robotoFlex(850, 151f)

private fun style(family: FontFamily, weight: Int, size: Int, line: Int) = TextStyle(
    fontFamily = family,
    fontWeight = FontWeight(weight),
    fontSize = size.sp,
    lineHeight = line.sp,
)

/**
 * Mappatura sui ruoli M3:
 * - displaySmall  = titolo pagina 40/46, peso 850, larghezza 151
 * - headlineSmall = titolo dialogo/foglio 22/28, peso 800, larghezza 125
 * - titleLarge    = titolo di sezione 20, peso 750, larghezza 125
 */
val RullinoTypography: Typography = Typography().run {
    copy(
        displayLarge = displayLarge.merge(style(FlexPageTitle, 850, 57, 64)),
        displayMedium = displayMedium.merge(style(FlexPageTitle, 850, 45, 52)),
        displaySmall = displaySmall.merge(style(FlexPageTitle, 850, 40, 46)),
        headlineLarge = headlineLarge.merge(style(FlexDialog, 800, 32, 40)),
        headlineMedium = headlineMedium.merge(style(FlexDialog, 800, 28, 36)),
        headlineSmall = headlineSmall.merge(style(FlexDialog, 800, 22, 28)),
        titleLarge = titleLarge.merge(style(FlexSection, 750, 20, 28)),
        titleMedium = titleMedium.merge(style(FlexSemiBold, 600, 16, 24)),
        titleSmall = titleSmall.merge(style(FlexSemiBold, 600, 14, 20)),
        bodyLarge = bodyLarge.merge(style(FlexRegular, 400, 16, 24)),
        bodyMedium = bodyMedium.merge(style(FlexRegular, 400, 14, 20)),
        bodySmall = bodySmall.merge(style(FlexRegular, 400, 12, 16)),
        labelLarge = labelLarge.merge(style(FlexSemiBold, 600, 14, 20)),
        labelMedium = labelMedium.merge(style(FlexMedium, 500, 12, 16)),
        labelSmall = labelSmall.merge(style(FlexMedium, 500, 11, 16)),
    )
}
