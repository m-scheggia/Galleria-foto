package it.rullino.galleria.feature.welcome

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import it.rullino.galleria.R
import it.rullino.galleria.ui.nav.SharedKeys
import it.rullino.galleria.ui.nav.containerTransform
import it.rullino.galleria.ui.theme.PrivateFolderColors
import it.rullino.galleria.ui.theme.RullinoDimens

/** Taglia M3 «medium» del pulsante principale. */
private val StartButtonHeight = ButtonDefaults.MediumContainerHeight

/** Benvenuto (solo al primo avvio). «Inizia» si espande nella schermata di indicizzazione. */
@Composable
fun WelcomeScreen(onStart: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Column(
        Modifier
            .fillMaxSize()
            .background(c.surface)
            .systemBarsPadding(),
    ) {
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            WelcomeArt()
        }
        Column(
            Modifier.padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            OfflineTag()
            Text(
                text = buildAnnotatedString {
                    append(stringResource(R.string.welcome_title_line1))
                    append('\n')
                    withStyle(SpanStyle(color = c.primary)) { append(stringResource(R.string.welcome_title_line2)) }
                },
                style = MaterialTheme.typography.displayMedium,
                color = c.onSurface,
            )
            Text(
                text = stringResource(R.string.welcome_body),
                style = MaterialTheme.typography.bodyLarge,
                color = c.onSurfaceVariant,
            )
            PromiseTiles(Modifier.padding(top = 4.dp))
        }
        Column(
            Modifier
                .fillMaxWidth()
                .padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Button(
                onClick = onStart,
                shapes = ButtonDefaults.shapesFor(StartButtonHeight),
                contentPadding = ButtonDefaults.contentPaddingFor(StartButtonHeight),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = StartButtonHeight)
                    .containerTransform(SharedKeys.StartButton, CircleShape),
            ) {
                Text(stringResource(R.string.welcome_start), style = ButtonDefaults.textStyleFor(StartButtonHeight))
                Spacer(Modifier.width(ButtonDefaults.iconSpacingFor(StartButtonHeight)))
                Icon(
                    painterResource(R.drawable.ic_arrow_forward),
                    contentDescription = null,
                    modifier = Modifier.size(ButtonDefaults.iconSizeFor(StartButtonHeight)),
                )
            }
            Text(
                text = stringResource(R.string.welcome_next_step_note),
                style = MaterialTheme.typography.bodySmall,
                color = c.outline,
            )
        }
    }
}

@Composable
private fun OfflineTag() {
    val c = MaterialTheme.colorScheme
    Row(
        Modifier
            .clip(CircleShape)
            .background(c.tertiaryContainer)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(painterResource(R.drawable.ic_wifi_off), null, tint = c.onTertiaryContainer, modifier = Modifier.size(16.dp))
        Text(stringResource(R.string.welcome_offline_tag), style = MaterialTheme.typography.labelLarge, color = c.onTertiaryContainer)
    }
}

/** Tre riquadri a gruppo: angoli esterni `shapes.medium`, interni `shapes.extraSmall`. */
@Composable
private fun PromiseTiles(modifier: Modifier = Modifier) {
    val c = MaterialTheme.colorScheme
    val outer = MaterialTheme.shapes.medium.topStart
    val inner = MaterialTheme.shapes.extraSmall.topStart
    val tiles = listOf(
        Triple(R.drawable.ic_cloud_off, R.string.welcome_no_cloud, c.primary),
        Triple(R.drawable.ic_no_accounts, R.string.welcome_no_account, c.tertiary),
        Triple(R.drawable.ic_memory, R.string.welcome_on_device_ai, PrivateFolderColors.primary),
    )
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(RullinoDimens.GridSpacing)) {
        tiles.forEachIndexed { i, (icon, label, tint) ->
            val shape = when (i) {
                0 -> RoundedCornerShape(topStart = outer, bottomStart = outer, topEnd = inner, bottomEnd = inner)
                tiles.lastIndex -> RoundedCornerShape(topStart = inner, bottomStart = inner, topEnd = outer, bottomEnd = outer)
                else -> RoundedCornerShape(inner)
            }
            PromiseTile(icon, stringResource(label), tint, shape, Modifier.weight(1f))
        }
    }
}

@Composable
private fun PromiseTile(icon: Int, label: String, tint: Color, shape: RoundedCornerShape, modifier: Modifier) {
    Column(
        modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(horizontal = 10.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(painterResource(icon), contentDescription = null, tint = tint)
        Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
    }
}
