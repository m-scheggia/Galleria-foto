package it.rullino.galleria.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import it.rullino.galleria.R
import it.rullino.galleria.ui.nav.TopLevelTab
import it.rullino.galleria.ui.theme.RullinoDimens
import kotlin.math.roundToInt

private val BarPadding = 6.dp

/**
 * Barra di navigazione flottante a pillola + FAB ricerca (DESIGN.md § Componenti).
 * L'indicatore scorre con la molla *fast spatial*; `animateFloatAsState` riparte dalla
 * velocità corrente se si cambia tab durante l'animazione.
 */
@Composable
fun FloatingNavBar(
    selected: TopLevelTab,
    onSelect: (TopLevelTab) -> Unit,
    onSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = RullinoDimens.NavBarMargin)
            .padding(bottom = RullinoDimens.NavBarMargin),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(
            modifier = Modifier
                .weight(1f)
                .height(RullinoDimens.NavBarHeight),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            shadowElevation = 3.dp,
        ) {
            NavItems(selected = selected, onSelect = onSelect)
        }
        FloatingActionButton(
            onClick = onSearch,
            modifier = Modifier.size(RullinoDimens.NavBarHeight),
            shape = RoundedCornerShape(RullinoDimens.SearchFabCorner),
            containerColor = MaterialTheme.colorScheme.tertiary,
            contentColor = MaterialTheme.colorScheme.onTertiary,
            elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 3.dp),
        ) {
            Icon(painterResource(R.drawable.ic_search), stringResource(R.string.action_search))
        }
    }
}

@Composable
private fun NavItems(selected: TopLevelTab, onSelect: (TopLevelTab) -> Unit) {
    val tabs = TopLevelTab.entries
    val motion = MaterialTheme.motionScheme
    val indicatorIndex by animateFloatAsState(
        targetValue = selected.ordinal.toFloat(),
        animationSpec = motion.fastSpatialSpec(),
        label = "indicatore",
    )
    BoxWithConstraints(Modifier.padding(BarPadding)) {
        val slot = maxWidth / tabs.size
        Box(
            Modifier
                .offset { IntOffset((slot.toPx() * indicatorIndex).roundToInt(), 0) }
                .width(slot)
                .fillMaxHeight()
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary),
        )
        Row(Modifier.fillMaxWidth().fillMaxHeight()) {
            tabs.forEach { tab ->
                NavItem(
                    tab = tab,
                    selected = tab == selected,
                    onClick = { onSelect(tab) },
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
            }
        }
    }
}

@Composable
private fun NavItem(
    tab: TopLevelTab,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val motion = MaterialTheme.motionScheme
    val colors = MaterialTheme.colorScheme
    val content by animateColorAsState(
        targetValue = if (selected) colors.onPrimary else colors.onSurfaceVariant,
        animationSpec = motion.fastEffectsSpec(),
        label = "colore voce",
    )
    // Guizzo dell'icona: impulso di velocità sulla molla fast spatial (interrompibile).
    val bounce = remember { Animatable(1f) }
    LaunchedEffect(selected) {
        if (selected) bounce.animateTo(1f, motion.fastSpatialSpec(), initialVelocity = 4f)
    }
    Row(
        modifier = modifier
            .clip(CircleShape)
            .selectable(selected = selected, onClick = onClick, role = Role.Tab),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(tab.icon),
            contentDescription = if (selected) null else stringResource(tab.label),
            tint = content,
            modifier = Modifier.graphicsLayer {
                scaleX = bounce.value
                scaleY = bounce.value
            },
        )
        AnimatedVisibility(
            visible = selected,
            enter = fadeIn(motion.fastEffectsSpec()) + expandHorizontally(motion.fastSpatialSpec()),
            exit = fadeOut(motion.fastEffectsSpec()) + shrinkHorizontally(motion.fastSpatialSpec()),
        ) {
            Row {
                Spacer(Modifier.width(6.dp))
                Text(
                    text = stringResource(tab.label),
                    color = content,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                )
            }
        }
    }
}
