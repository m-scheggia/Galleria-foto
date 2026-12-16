package it.rullino.galleria.feature.placeholder

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import it.rullino.galleria.R
import it.rullino.galleria.ui.components.InnerPage

/**
 * Schermata interna provvisoria: serve a provare l'asse condiviso e il gesto «indietro» predittivo.
 * Le fasi successive la sostituiscono una rotta alla volta.
 */
@Composable
fun PlaceholderScreen(
    title: String,
    phase: String,
    onBack: () -> Unit,
    extra: @Composable ColumnScope.() -> Unit = {},
) {
    InnerPage(title = title, onBack = onBack) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = stringResource(R.string.placeholder_coming, phase),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            extra()
        }
    }
}
