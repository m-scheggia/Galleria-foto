package it.rullino.galleria.feature.access

import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.rullino.galleria.ui.components.rememberMediaAccessRequest

/** Schermata dedicata all'accesso negato nel primo avvio. Con l'accesso concesso prosegue. */
@Composable
fun AccessDeniedScreen(
    onGranted: () -> Unit,
    viewModel: AccessDeniedViewModel = hiltViewModel(),
) {
    val access by viewModel.access.collectAsStateWithLifecycle()
    val granted by rememberUpdatedState(onGranted)
    LaunchedEffect(access.canRead) { if (access.canRead) granted() }

    val request = rememberMediaAccessRequest { viewModel.onPermissionResult() }
    AccessDeniedContent(
        onAllowFull = request::askAgain,
        onChooseSome = request::askAgain,
        modifier = Modifier.systemBarsPadding(),
    )
}
