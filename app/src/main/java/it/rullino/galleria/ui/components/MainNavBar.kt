package it.rullino.galleria.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import it.rullino.galleria.R
import it.rullino.galleria.ui.nav.TopLevelTab

/** Altezza della barra di navigazione M3 (esclusa la barra di sistema). */
val NavBarHeight = 64.dp

/** Distanza del FAB dai bordi e dalla barra (M3). */
private val FabMargin = 16.dp

/** Lato del FAB standard M3. */
private val FabSize = 56.dp

/**
 * Spazio in basso che le pagine delle tab lasciano libero: barra di navigazione e FAB sopra
 * di essa (la barra di sistema la aggiunge la pagina con i suoi inset).
 */
val BottomBarSpace = NavBarHeight + FabMargin * 2 + FabSize

/**
 * Navigazione principale M3 Expressive: `ShortNavigationBar` con le tre tab e, sopra a destra,
 * il FAB della ricerca. Componenti standard, con misure, indicatore e animazioni loro.
 */
@Composable
fun MainNavBar(
    selected: TopLevelTab,
    onSelect: (TopLevelTab) -> Unit,
    onSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = MaterialTheme.colorScheme
    Column(modifier, horizontalAlignment = Alignment.End) {
        FloatingActionButton(
            onClick = onSearch,
            containerColor = c.tertiary,
            contentColor = c.onTertiary,
            modifier = Modifier.padding(end = FabMargin, bottom = FabMargin),
        ) {
            Icon(painterResource(R.drawable.ic_search), stringResource(R.string.action_search))
        }
        ShortNavigationBar {
            TopLevelTab.entries.forEach { tab ->
                ShortNavigationBarItem(
                    selected = tab == selected,
                    onClick = { onSelect(tab) },
                    icon = { Icon(painterResource(tab.icon), contentDescription = null) },
                    label = { Text(stringResource(tab.label)) },
                )
            }
        }
    }
}
