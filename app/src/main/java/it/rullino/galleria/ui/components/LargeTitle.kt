package it.rullino.galleria.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import it.rullino.galleria.R
import it.rullino.galleria.ui.theme.RullinoDimens

/** Altezza della fascia in alto con i pulsanti a pillola (sotto la status bar). */
private val TopBarHeight = 64.dp

/** Spazio in basso per non finire sotto la barra di navigazione flottante. */
private val BottomBarSpace = RullinoDimens.NavBarHeight + RullinoDimens.NavBarMargin * 2

/**
 * Pagina di una tab: titolo grande (primo elemento della lista, a cura della schermata),
 * pulsanti a pillola fissi in alto a destra e pillola titolo che compare scorrendo.
 */
@Composable
fun TabPage(
    title: String,
    showTitlePill: Boolean,
    onScrollToTop: () -> Unit,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable (contentPadding: PaddingValues) -> Unit,
) {
    val status = WindowInsets.statusBars.asPaddingValues()
    val nav = WindowInsets.navigationBars.asPaddingValues()
    val dir = LocalLayoutDirection.current
    val padding = PaddingValues(
        start = nav.calculateStartPadding(dir),
        end = nav.calculateEndPadding(dir),
        top = status.calculateTopPadding() + TopBarHeight,
        bottom = nav.calculateBottomPadding() + BottomBarSpace,
    )
    Box(modifier.fillMaxSize()) {
        content(padding)
        Box(
            Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .height(TopBarHeight)
                .padding(horizontal = 16.dp),
        ) {
            TitlePill(
                visible = showTitlePill,
                title = title,
                onClick = onScrollToTop,
                modifier = Modifier.align(Alignment.Center),
            )
            Row(
                modifier = Modifier.align(Alignment.CenterEnd),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                content = actions,
            )
        }
    }
}

/** Titolo grande della pagina (40/46 sp, Roboto Flex largo). */
@Composable
fun LargeTitle(text: String, modifier: Modifier = Modifier, horizontalPadding: Dp = 20.dp) {
    Text(
        text = text,
        style = MaterialTheme.typography.displaySmall,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier.padding(start = horizontalPadding, end = horizontalPadding, top = 4.dp, bottom = 16.dp),
    )
}

/** Pillola titolo: compare dopo ~56 dp di scorrimento; un tocco torna in cima. */
@Composable
fun TitlePill(
    visible: Boolean,
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val motion = MaterialTheme.motionScheme
    val label = stringResource(R.string.action_scroll_to_top)
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = fadeIn(motion.fastEffectsSpec()) + scaleIn(motion.fastSpatialSpec(), initialScale = 0.8f),
        exit = fadeOut(motion.fastEffectsSpec()) + scaleOut(motion.fastSpatialSpec(), targetScale = 0.8f),
    ) {
        Surface(
            onClick = onClick,
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            shadowElevation = 2.dp,
            modifier = Modifier.semantics { contentDescription = "$title. $label" },
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
            )
        }
    }
}

@Composable
fun LazyListState.isScrolledPastTitle(): State<Boolean> {
    val px = with(LocalDensity.current) { RullinoDimens.TitlePillThreshold.toPx() }
    return remember(this, px) {
        derivedStateOf { firstVisibleItemIndex > 0 || firstVisibleItemScrollOffset > px }
    }
}

@Composable
fun LazyGridState.isScrolledPastTitle(): State<Boolean> {
    val px = with(LocalDensity.current) { RullinoDimens.TitlePillThreshold.toPx() }
    return remember(this, px) {
        derivedStateOf { firstVisibleItemIndex > 0 || firstVisibleItemScrollOffset > px }
    }
}
