package it.rullino.galleria.feature.welcome

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import it.rullino.galleria.R
import it.rullino.galleria.ui.components.PopInShape
import it.rullino.galleria.ui.components.PrototypeWidth
import it.rullino.galleria.ui.components.ShapeArt
import it.rullino.galleria.ui.theme.PrivateFolderColors

/**
 * Composizione del benvenuto: «foto» ritagliate con MaterialShapes e lucchetto lime al centro.
 * Senza permesso non si possono mostrare foto vere: le forme sono riempite con sfumature del tema.
 */
@Composable
fun WelcomeArt(modifier: Modifier = Modifier) {
    val c = MaterialTheme.colorScheme
    val violet = PrivateFolderColors.primary
    val violetDeep = PrivateFolderColors.primaryContainer
    fun g(a: Color, b: Color) = Brush.linearGradient(listOf(a, b))

    ShapeArt(designWidth = PrototypeWidth, designHeight = 352.dp, modifier = modifier) {
        val s = scale
        PopInShape(0, 20.dp, 40.dp, 196.dp, 196.dp, MaterialShapes.Cookie9Sided.toShape(), g(c.primary, c.secondaryContainer), rotation = -6f)
        PopInShape(1, 226.dp, 28.dp, 138.dp, 138.dp, MaterialShapes.Flower.toShape(), g(c.primaryContainer, c.secondary), rotation = 8f)
        PopInShape(
            2, 236.dp, 178.dp, 128.dp, 160.dp,
            RoundedCornerShape(topStart = 64.dp, topEnd = 64.dp, bottomStart = 20.dp, bottomEnd = 20.dp),
            g(violet, violetDeep),
        )
        PopInShape(3, 150.dp, 236.dp, 96.dp, 96.dp, MaterialShapes.Sunny.toShape(), g(c.tertiary, c.tertiaryContainer))
        PopInShape(4, 24.dp, 256.dp, 118.dp, 64.dp, CircleShape, g(c.surfaceContainerHighest, c.outline))
        PopInShape(5, 172.dp, 4.dp, 60.dp, 60.dp, MaterialShapes.Clover4Leaf.toShape(), g(violetDeep, c.surfaceContainerHigh))
        PopInShape(6, 168.dp, 140.dp, 64.dp, 64.dp, MaterialShapes.Cookie12Sided.toShape(), SolidColor(c.tertiary)) {
            Icon(
                painterResource(R.drawable.ic_lock),
                contentDescription = null,
                tint = c.onTertiary,
                modifier = Modifier.size(30.dp * s),
            )
        }
    }
}
