package it.rullino.galleria.feature.indexing

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import it.rullino.galleria.R
import java.text.NumberFormat
import java.util.Locale

private val ButtonHeight = 48.dp

/** Pannello in basso: indicatore a forme, «Sto mettendo in ordine N ricordi», «Sfoglia intanto». */
@Composable
fun IndexingPanel(count: () -> Int, onBrowse: () -> Unit, modifier: Modifier = Modifier) {
    val c = MaterialTheme.colorScheme
    Column(
        modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraLarge)
            .background(c.surfaceContainerHigh)
            .padding(start = 24.dp, end = 24.dp, top = 28.dp, bottom = 24.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Misura e forma del componente M3; solo i colori dal tema.
        ContainedLoadingIndicator(
            containerColor = c.surfaceContainerHighest,
            indicatorColor = c.primary,
        )
        CounterTitle(count, Modifier.padding(top = 6.dp))
        Text(
            text = stringResource(R.string.indexing_body),
            style = MaterialTheme.typography.bodyMedium,
            color = c.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        OutlinedButton(
            onClick = onBrowse,
            shapes = ButtonDefaults.shapesFor(ButtonHeight),
            modifier = Modifier.padding(top = 8.dp).height(ButtonHeight),
        ) {
            Text(stringResource(R.string.indexing_browse))
        }
    }
}

@Composable
private fun CounterTitle(count: () -> Int, modifier: Modifier = Modifier) {
    val value by remember { derivedStateOf(count) }
    val format = remember { NumberFormat.getIntegerInstance(Locale.ITALY) }
    Text(
        text = stringResource(R.string.indexing_title_line1) + "\n" +
            pluralStringResource(R.plurals.indexing_title_line2, value, format.format(value)),
        // Cifre tabellari: il numero che cambia non fa ballare il testo.
        style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = TextAlign.Center,
        modifier = modifier,
    )
}
