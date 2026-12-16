package it.rullino.galleria.ui.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp

/**
 * Pagina di una tab: barra superiore grande Expressive (`LargeFlexibleTopAppBar`) che si
 * compatta scorrendo, azioni a destra, contenuto con lo spazio per la barra flottante.
 * Il contenuto deve essere scorrevole (lista o griglia) per far compattare la barra.
 */
@Composable
fun TabPage(
    title: String,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable (contentPadding: PaddingValues) -> Unit,
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = { RullinoLargeTopBar(title, actions = actions, scrollBehavior = scrollBehavior) },
        containerColor = MaterialTheme.colorScheme.surface,
    ) { inner ->
        val dir = LocalLayoutDirection.current
        content(
            PaddingValues(
                start = inner.calculateStartPadding(dir),
                end = inner.calculateEndPadding(dir),
                top = inner.calculateTopPadding(),
                bottom = inner.calculateBottomPadding() + BottomBarSpace,
            ),
        )
    }
}

/** Barra superiore grande dell'app; senza [scrollBehavior] resta espansa (es. indicizzazione). */
@Composable
fun RullinoLargeTopBar(
    title: String,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
    scrollBehavior: TopAppBarScrollBehavior? = null,
) {
    LargeFlexibleTopAppBar(
        title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        modifier = modifier,
        actions = actions,
        scrollBehavior = scrollBehavior,
    )
}
