package it.rullino.galleria.feature.access

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import it.rullino.galleria.R
import it.rullino.galleria.data.media.MediaPermissions
import it.rullino.galleria.ui.components.PopInShape
import it.rullino.galleria.ui.components.PrototypeWidth
import it.rullino.galleria.ui.components.ShapeArt

/** Taglia M3 «medium» per entrambi i pulsanti. */
private val ButtonHeight = ButtonDefaults.MediumContainerHeight

/**
 * «Non vedo ancora le tue foto»: usato dopo il rifiuto al primo avvio e nella tab Foto
 * se l'accesso viene tolto in seguito. Entrambi i pulsanti chiedono di nuovo al sistema
 * (o aprono le impostazioni se il sistema non chiede più).
 */
@Composable
fun AccessDeniedContent(
    onAllowFull: () -> Unit,
    onChooseSome: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = MaterialTheme.colorScheme
    Column(modifier.fillMaxSize().background(c.surface)) {
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            ShapeArt(designWidth = PrototypeWidth, designHeight = 380.dp) {
                val s = scale
                PopInShape(0, 40.dp, 90.dp, 90.dp, 90.dp, MaterialShapes.Clover4Leaf.toShape(), SolidColor(c.surfaceContainerHighest))
                PopInShape(1, 120.dp, 120.dp, 150.dp, 150.dp, MaterialShapes.Cookie9Sided.toShape(), SolidColor(c.primaryContainer)) {
                    Icon(
                        painterResource(R.drawable.ic_hide_image),
                        contentDescription = null,
                        tint = c.onPrimaryContainer,
                        modifier = Modifier.size(64.dp * s),
                    )
                }
                PopInShape(2, 270.dp, 80.dp, 70.dp, 70.dp, MaterialShapes.Sunny.toShape(), SolidColor(c.tertiaryContainer))
            }
        }
        Column(Modifier.padding(horizontal = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                stringResource(R.string.access_denied_title),
                style = MaterialTheme.typography.displaySmall,
                color = c.onSurface,
            )
            Text(
                stringResource(R.string.access_denied_body),
                style = MaterialTheme.typography.bodyLarge,
                color = c.onSurfaceVariant,
            )
        }
        Column(
            Modifier.padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            NoInternetNote()
            Button(
                onClick = onAllowFull,
                shapes = ButtonDefaults.shapesFor(ButtonHeight),
                contentPadding = ButtonDefaults.contentPaddingFor(ButtonHeight),
                modifier = Modifier.fillMaxWidth().heightIn(min = ButtonHeight),
            ) { Text(stringResource(R.string.access_allow_full), style = ButtonDefaults.textStyleFor(ButtonHeight)) }
            // La scelta parziale esiste solo da Android 14.
            if (MediaPermissions.supportsPartial) {
                OutlinedButton(
                    onClick = onChooseSome,
                    shapes = ButtonDefaults.shapesFor(ButtonHeight),
                    contentPadding = ButtonDefaults.contentPaddingFor(ButtonHeight),
                    modifier = Modifier.fillMaxWidth().heightIn(min = ButtonHeight),
                ) { Text(stringResource(R.string.access_choose_some), style = ButtonDefaults.textStyleFor(ButtonHeight)) }
            }
        }
    }
}

@Composable
private fun NoInternetNote() {
    val c = MaterialTheme.colorScheme
    Row(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(c.surfaceContainer)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(R.drawable.ic_wifi_off), contentDescription = null, tint = c.tertiary)
        Text(stringResource(R.string.access_no_internet), style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant)
    }
}
