package it.locale.galleria.ui.common

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.animate
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyLayoutScrollScope
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.TopAppBarState
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.text.style.TextOverflow
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlin.math.exp

/** Disaccordo tra barra e contenuto, da correggere. */
private enum class BarFix { None, Collapse, Settle }

/**
 * Barra grande che si riduce scorrendo, ma solo se il contenuto scorre davvero.
 * Senza questo controllo, con pochi elementi la barra si ridurrebbe lo stesso:
 * lo spazio in alto della lista cambierebbe e gli elementi salterebbero.
 * Se la barra è già ridotta, resta attiva così si può riaprirla trascinando.
 *
 * La barra segue solo lo scorrimento fatto con il dito sulla lista. Qui la si tiene d'accordo anche
 * negli altri casi (scorrimento rapido, selezione trascinata, cambio di tab a metà animazione):
 * è grande solo in cima alla lista e non resta mai ferma a metà.
 */
@Composable
fun rememberCollapsingBarBehavior(
    scrollable: ScrollableState,
    state: TopAppBarState = rememberTopAppBarState(),
): TopAppBarScrollBehavior {
    val spec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    LaunchedEffect(scrollable, state, spec) {
        snapshotFlow {
            val limit = state.heightOffsetLimit
            when {
                limit == -Float.MAX_VALUE || state.heightOffset <= limit -> BarFix.None // non misurata o già ridotta
                scrollable.canScrollBackward -> BarFix.Collapse
                state.heightOffset < 0f && !scrollable.isScrollInProgress -> BarFix.Settle
                else -> BarFix.None
            }
        }.collectLatest { fix ->
            when (fix) {
                BarFix.None -> Unit
                BarFix.Collapse -> state.animateHeight(collapsed = true, spec)
                BarFix.Settle -> {
                    // Se la barra si sta già muovendo per conto suo (rilascio del dito, tocco sul campo
                    // di ricerca) la si lascia finire: si interviene solo se è davvero ferma.
                    var last: Float
                    do {
                        last = state.heightOffset
                        delay(100)
                    } while (last != state.heightOffset)
                    state.animateHeight(collapsed = state.collapsedFraction >= 0.5f, spec)
                }
            }
        }
    }
    return TopAppBarDefaults.exitUntilCollapsedScrollBehavior(
        state = state,
        canScroll = {
            scrollable.canScrollForward || scrollable.canScrollBackward || state.collapsedFraction > 0f
        },
    )
}

suspend fun TopAppBarState.animateHeight(collapsed: Boolean, spec: AnimationSpec<Float>) {
    animate(
        initialValue = heightOffset,
        targetValue = if (collapsed) heightOffsetLimit else 0f,
        animationSpec = spec,
    ) { value, _ -> heightOffset = value }
}

/** Rapidità della molla del ritorno in cima (1/s): l'intero movimento dura circa mezzo secondo. */
private const val TOP_SPRING = 13f

/** Oltre queste altezze di schermo la parte in mezzo si salta, altrimenti le liste lunghe non finiscono mai. */
private const val TOP_MAX_SCREENS = 2.5f

/**
 * Torna in cima e apre la barra con un unico movimento, come un solo trascinamento: finita la lista,
 * lo spostamento che avanza apre la barra senza fermarsi.
 *
 * Non usa animateScrollToItem: quella stima la distanza come se ogni riga fosse piena e, con le
 * intestazioni e i giorni con poche foto, si ferma e riparte più volte. Qui la distanza si ricalcola a
 * ogni fotogramma e la velocità si conserva, quindi un errore di stima non si vede.
 */
suspend fun scrollToTop(grid: LazyGridState, bar: TopAppBarState) {
    val timeScale = currentCoroutineContext()[MotionDurationScale]?.scaleFactor ?: 1f
    grid.scroll {
        val list = LazyLayoutScrollScope(grid, this)
        if (timeScale == 0f) { // animazioni disattivate nel sistema
            list.snapToItem(0)
            bar.heightOffset = 0f
            return@scroll
        }
        val screen = grid.layoutInfo.viewportSize.height.toFloat()
        val far = screen * TOP_MAX_SCREENS
        var velocity = 0f
        var travelled = 0f
        var lastFrame = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            // Un fotogramma lento non deve diventare un salto.
            val dt = ((now - lastFrame) / 1e9f / timeScale).coerceAtMost(0.032f)
            lastFrame = now

            // Il salto avviene a movimento già lanciato, quando non si distingue dallo scorrimento.
            if (travelled > screen / 2 && grid.distanceToTop() > far) {
                list.snapToItem((far / grid.averageItemExtent()).toInt().coerceAtMost(grid.firstVisibleItemIndex))
                travelled = Float.NEGATIVE_INFINITY // una volta sola
            }

            val remaining = grid.distanceToTop() - bar.heightOffset
            if (remaining < 0.5f) break
            // Molla senza rimbalzo (smorzamento critico), soluzione esatta per questo fotogramma.
            val x = remaining.coerceAtMost(far)
            val c = velocity - TOP_SPRING * x
            val decay = exp(-TOP_SPRING * dt)
            val step = x - (x - c * dt) * decay
            velocity = (velocity - TOP_SPRING * c * dt) * decay
            travelled += step

            val left = step + scrollBy(-step) // scrollBy restituisce un valore negativo: lo spostamento fatto
            if (!grid.canScrollBackward && left > 0f) bar.heightOffset += left
        }
        bar.heightOffset = 0f
    }
}

/** Altezza media occupata da ogni elemento, misurata su quelli visibili (righe incomplete comprese). */
private fun LazyGridState.averageItemExtent(): Float {
    val items = layoutInfo.visibleItemsInfo
    if (items.isEmpty()) return 1f
    val bottom = items.maxOf { it.offset.y + it.size.height }
    return ((bottom - items.first().offset.y).toFloat() / items.size).coerceAtLeast(1f)
}

/** Pixel che mancano alla cima: esatti quando il primo elemento è visibile, altrimenti stimati. */
private fun LazyGridState.distanceToTop(): Float {
    if (!canScrollBackward) return 0f
    val first = layoutInfo.visibleItemsInfo.firstOrNull() ?: return 0f
    return (first.index * averageItemExtent() - first.offset.y).coerceAtLeast(1f)
}

/**
 * Titolo di lunghezza libera (nome di un album): va a capo nella barra grande, ma sta su una riga in
 * quella ridotta, che ha altezza fissa. La barra disegna il titolo due volte, con caratteri diversi.
 */
@Composable
fun CollapsingBarTitle(text: String, modifier: Modifier = Modifier) {
    val large = LocalTextStyle.current.fontSize.value > MaterialTheme.typography.titleLarge.fontSize.value
    Text(text, modifier, maxLines = if (large) 3 else 1, overflow = TextOverflow.Ellipsis)
}
