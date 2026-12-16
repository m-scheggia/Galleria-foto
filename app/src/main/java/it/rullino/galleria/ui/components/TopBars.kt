package it.rullino.galleria.ui.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import it.rullino.galleria.R

/**
 * Azione della barra superiore: icon button standard (senza contenitore), con il cambio
 * forma Expressive alla pressione di `IconButtonDefaults.shapes()`.
 */
@Composable
fun TopBarAction(
    @DrawableRes icon: Int,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    IconButton(onClick = onClick, shapes = IconButtonDefaults.shapes(), modifier = modifier) {
        Icon(painterResource(icon), contentDescription)
    }
}

/** Voce del menu «Altre opzioni». */
data class OverflowItem(
    @param:StringRes val label: Int,
    @param:DrawableRes val icon: Int,
    val onClick: () -> Unit,
)

/**
 * ⋮ «Altre opzioni»: apre un menu Expressive (`DropdownMenuPopup` + `DropdownMenuGroup`).
 * Le voci si aggiungono fase per fase (Cestino, Pulizia, Cartella privata…).
 */
@Composable
fun OverflowMenu(items: List<OverflowItem>, modifier: Modifier = Modifier) {
    var open by remember { mutableStateOf(false) }
    Box(modifier) {
        TopBarAction(R.drawable.ic_more_vert, stringResource(R.string.action_more_options), { open = true })
        DropdownMenuPopup(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuGroup(shapes = MenuDefaults.groupShape(0, 1)) {
                items.forEachIndexed { index, item ->
                    DropdownMenuItem(
                        onClick = {
                            open = false
                            item.onClick()
                        },
                        text = { Text(stringResource(item.label)) },
                        shape = when {
                            items.size == 1 -> MenuDefaults.standaloneItemShape
                            index == 0 -> MenuDefaults.leadingItemShape
                            index == items.lastIndex -> MenuDefaults.trailingItemShape
                            else -> MenuDefaults.middleItemShape
                        },
                        leadingIcon = { Icon(painterResource(item.icon), contentDescription = null) },
                    )
                }
            }
        }
    }
}

/**
 * Pagina interna: barra superiore standard con la freccia «indietro» nello slot
 * `navigationIcon`, titolo e azioni. Il gesto indietro di sistema resta quello del NavHost.
 */
@Composable
fun InnerPage(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable (contentPadding: PaddingValues) -> Unit,
) {
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            TopAppBar(
                title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    TopBarAction(R.drawable.ic_arrow_back, stringResource(R.string.action_back), onBack)
                },
                actions = actions,
                scrollBehavior = scrollBehavior,
            )
        },
        containerColor = MaterialTheme.colorScheme.surface,
        content = content,
    )
}
