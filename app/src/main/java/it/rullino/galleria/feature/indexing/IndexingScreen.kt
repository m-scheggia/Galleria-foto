package it.rullino.galleria.feature.indexing

import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDp
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.rullino.galleria.R
import it.rullino.galleria.ui.components.RullinoLargeTopBar
import it.rullino.galleria.ui.components.rememberMediaAccessRequest
import it.rullino.galleria.ui.nav.LocalNavAnimatedScope
import it.rullino.galleria.ui.nav.SharedKeys
import it.rullino.galleria.ui.nav.containerTransform
import kotlinx.coroutines.flow.first
import androidx.compose.material3.ButtonDefaults
import kotlin.math.ceil

/** Metà dell'altezza del pulsante «Inizia»: gli angoli partono da qui nel container transform. */
private val StartCorner = ButtonDefaults.MediumContainerHeight / 2

/**
 * Prima indicizzazione: chiede l'accesso (richiesta di sistema), poi legge MediaStore
 * riempiendo la griglia scheletro. A fine lettura passa a Foto.
 */
@Composable
fun IndexingScreen(
    onFinished: () -> Unit,
    onDenied: () -> Unit,
    viewModel: IndexingViewModel = hiltViewModel(),
) {
    val progress by viewModel.progress.collectAsStateWithLifecycle()
    val motion = MaterialTheme.motionScheme
    val animated = LocalNavAnimatedScope.current

    // --- Permesso: chiesto una volta, a container transform finito ---
    var asked by rememberSaveable { mutableStateOf(false) }
    val request = rememberMediaAccessRequest {
        if (!viewModel.onPermissionResult().canRead) viewModel.completeOnboarding(onDenied)
    }
    LaunchedEffect(Unit) {
        if (viewModel.hasAccess()) {
            viewModel.startIndexing()
        } else if (!asked) {
            asked = true
            animated?.let { scope -> snapshotFlow { scope.transition.isRunning }.first { !it } }
            request.launch()
        }
    }

    // --- Contatore: segue le righe lette con una molla, a fine lettura si passa a Foto ---
    val counter = remember { Animatable(0f) }
    LaunchedEffect(progress.read, progress.done) {
        counter.animateTo(progress.read.toFloat(), motion.slowSpatialSpec())
        if (progress.done) viewModel.completeOnboarding(onFinished)
    }
    val total = progress.total
    val shown: () -> Int = { counter.value.coerceIn(0f, total.toFloat()).toInt() }
    val cells = minOf(total, PreviewCells)
    val revealed: () -> Int = {
        if (total == 0) 0 else ceil(shown().toFloat() * cells / total).toInt()
    }

    // --- Container transform da «Inizia»: angoli da pillola a schermo pieno ---
    val corner = animated?.transition?.animateDp(
        transitionSpec = { motion.slowSpatialSpec() },
        label = "corner",
    ) { if (it == EnterExitState.Visible) 0.dp else StartCorner }?.value
        // La molla supera di poco lo 0: un angolo negativo fa crashare la forma.
        ?.coerceAtLeast(0.dp) ?: 0.dp

    Box(
        Modifier
            .fillMaxSize()
            .containerTransform(SharedKeys.StartButton, RoundedCornerShape(corner))
            .background(MaterialTheme.colorScheme.surface),
    ) {
        // Stessa intestazione della tab Foto in cui si arriva.
        Column(Modifier.fillMaxSize()) {
            RullinoLargeTopBar(stringResource(R.string.tab_photos))
            SkeletonGrid(
                cells = cells,
                revealed = revealed,
                preview = progress.preview,
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier.weight(1f),
            )
        }
        IndexingPanel(
            count = shown,
            onBrowse = { viewModel.completeOnboarding(onFinished) },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(start = 16.dp, end = 16.dp, bottom = 28.dp),
        )
    }
}

/** Celle scheletro al massimo (riempiono uno schermo). */
private const val PreviewCells = 48
