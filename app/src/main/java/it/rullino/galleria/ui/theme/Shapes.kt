package it.rullino.galleria.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/** Angoli (DESIGN.md § Forme). Le forme Expressive vengono da `MaterialShapes`. */
val RullinoShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),   // celle griglia, angoli interni dei gruppi
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),      // card, angoli esterni dei gruppi
    large = RoundedCornerShape(28.dp),       // dialoghi
    extraLarge = RoundedCornerShape(32.dp),  // fogli dal basso
)

object RullinoDimens {
    val GridContainerCorner = 24.dp
    val GridCellCorner = 4.dp
    val GridSpacing = 3.dp
    val GroupOuterCorner = 20.dp
    val GroupInnerCorner = 4.dp
    val NavBarHeight = 68.dp
    val NavBarMargin = 16.dp
    val SearchFabCorner = 26.dp
    val TopPillButtonSize = 48.dp
    val TitlePillThreshold = 56.dp
}
