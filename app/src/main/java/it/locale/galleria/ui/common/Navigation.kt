package it.locale.galleria.ui.common

import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Vero solo per la schermata in cima allo stack. Le schermate coperte restano composte (servono al
 * "predictive back"), quindi i loro gestori di Indietro devono spegnersi guardando questo valore.
 */
val LocalIsTopScreen = compositionLocalOf { true }

/** Voce dello stack di navigazione, con il proprio stato di animazione. */
@Stable
class NavEntry<T>(val screen: T, val id: Int, root: Boolean) {
    /** Posizione in unità di [PageMotion.Distance]: 1 = a destra, 0 = ferma al centro, -1 = a sinistra. */
    val offset = Animatable(if (root) 0f else 1f)
    val fade = Animatable(if (root) 1f else 0f)
    var closing by mutableStateOf(false)
        internal set
    var back by mutableFloatStateOf(0f)
    var fromLeftEdge by mutableStateOf(false)
}

@Stable
class Navigator<T>(root: T) {
    private var nextId = 0
    val entries = mutableStateListOf(NavEntry(root, nextId++, root = true))

    val top: T get() = entries.last().screen
    val canPop: Boolean get() = entries.size > 1
    val popping: Boolean get() = entries.last().closing

    fun push(screen: T) {
        if (popping) return
        entries.add(NavEntry(screen, nextId++, root = false))
    }

    /** Avvia la chiusura della schermata in cima; [NavStack] la anima e poi la toglie dallo stack. */
    fun pop() {
        if (canPop) entries.last().closing = true
    }
}

/**
 * Stack di schermate con la transizione di Google Foto ([PageMotion]) e "predictive back" di Android:
 * durante il gesto Indietro la schermata si rimpicciolisce e arrotonda seguendo il dito.
 */
@Composable
fun <T : Any> NavStack(
    navigator: Navigator<T>,
    enabled: Boolean,
    content: @Composable (T) -> Unit,
) {
    val saveable = rememberSaveableStateHolder()
    val scope = rememberCoroutineScope()

    // Resta attivo anche mentre una schermata si chiude, così un secondo Indietro ravvicinato non esce dall'app.
    PredictiveBackHandler(enabled = enabled && navigator.canPop) { progress ->
        val entry = navigator.entries.last()
        if (entry.closing) {
            progress.collect { }
            return@PredictiveBackHandler
        }
        try {
            progress.collect { event ->
                entry.back = event.progress
                entry.fromLeftEdge = event.swipeEdge == BackEventCompat.EDGE_LEFT
            }
            navigator.pop()
        } catch (e: CancellationException) {
            scope.launch {
                Animatable(entry.back).animateTo(0f, spring(stiffness = 600f)) { entry.back = value }
            }
            throw e
        }
    }

    Box(Modifier.fillMaxSize()) {
        val entries = navigator.entries
        entries.forEachIndexed { index, entry ->
            key(entry.id) {
                val isTop = index == entries.lastIndex
                val above = entries.getOrNull(index + 1)
                val target = when {
                    entry.closing -> 1f
                    above != null && !above.closing -> -1f
                    else -> 0f
                }
                LaunchedEffect(target) { entry.offset.animateTo(target, PageMotion.slide) }
                LaunchedEffect(entry.closing) {
                    if (entry.closing) {
                        // Appena è invisibile si toglie: quella sotto finisce di frenare già utilizzabile.
                        entry.fade.animateTo(0f, PageMotion.fadeOut)
                        entries.remove(entry)
                    } else {
                        entry.fade.animateTo(1f, PageMotion.fadeIn)
                    }
                }
                Box(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val covered = above != null &&
                                (index < entries.lastIndex - 1 || (above.fade.value >= 1f && above.back == 0f))
                            alpha = if (covered) 0f else entry.fade.value
                            val b = entry.back
                            if (b > 0f) {
                                val s = 1f - 0.1f * b
                                scaleX = s
                                scaleY = s
                                val edgeSign = if (entry.fromLeftEdge) 1f else -1f
                                translationX = edgeSign * b * (size.width / 20f - 8.dp.toPx()) +
                                    entry.offset.value * PageMotion.Distance.toPx()
                                shape = RoundedCornerShape(32.dp * b)
                                clip = true
                            }
                        }
                        // Durante il gesto è l'intera scheda a spostarsi (sopra), non il suo contenuto.
                        .slideWithExtendedEdge {
                            if (entry.back > 0f) 0f else entry.offset.value * PageMotion.Distance.toPx()
                        }
                        // Livello proprio: durante lo scorrimento il contenuto non va ridisegnato.
                        .graphicsLayer { },
                ) {
                    Surface(color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxSize()) {
                        saveable.SaveableStateProvider(entry.id) {
                            CompositionLocalProvider(LocalIsTopScreen provides isTop) {
                                content(entry.screen)
                            }
                        }
                    }
                    if (above != null) {
                        // Velo leggero solo durante il gesto Indietro, per staccare la scheda dallo sfondo.
                        Box(
                            Modifier
                                .fillMaxSize()
                                .graphicsLayer { alpha = 0.2f * (above.back * 4f).coerceAtMost(1f) * above.fade.value }
                                .background(Color.Black),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Sposta il contenuto in orizzontale e riempie la striscia che resta scoperta allungando il bordo
 * della pagina, come fa Android: barre e foto arrivano sempre fino al margine dello schermo.
 */
private fun Modifier.slideWithExtendedEdge(offset: Density.() -> Float): Modifier = drawWithContent {
    val x = offset()
    if (x == 0f) {
        drawContent()
        return@drawWithContent
    }
    val edge = if (x > 0f) 0f else size.width
    scale(scaleX = abs(x), scaleY = 1f, pivot = Offset(edge, 0f)) {
        clipRect(left = if (x > 0f) 0f else edge - 1f, right = if (x > 0f) 1f else edge) {
            this@drawWithContent.drawContent()
        }
    }
    translate(left = x) { this@drawWithContent.drawContent() }
}
