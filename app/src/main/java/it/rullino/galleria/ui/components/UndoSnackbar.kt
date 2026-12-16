package it.rullino.galleria.ui.components

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** Snackbar unica dell'app, fornita dalla radice e posata sopra la barra di navigazione. */
val LocalSnackbarHostState = staticCompositionLocalOf<SnackbarHostState> {
    error("SnackbarHostState non fornito")
}

/**
 * Mostra un messaggio con «Annulla» per le azioni distruttive o di spostamento.
 * Restituisce true se la persona ha toccato «Annulla» (e in quel caso chiama [onUndo]).
 */
suspend fun SnackbarHostState.showUndo(
    message: String,
    undoLabel: String,
    onUndo: suspend () -> Unit,
): Boolean {
    currentSnackbarData?.dismiss()
    val result = showSnackbar(
        message = message,
        actionLabel = undoLabel,
        withDismissAction = false,
        duration = SnackbarDuration.Long,
    )
    val undone = result == SnackbarResult.ActionPerformed
    if (undone) onUndo()
    return undone
}

@Composable
fun RullinoSnackbarHost(state: SnackbarHostState, modifier: Modifier = Modifier) {
    SnackbarHost(state, modifier) { data ->
        Snackbar(
            snackbarData = data,
            shape = RoundedCornerShape(16.dp),
            containerColor = MaterialTheme.colorScheme.inverseSurface,
            contentColor = MaterialTheme.colorScheme.inverseOnSurface,
            actionColor = MaterialTheme.colorScheme.inversePrimary,
        )
    }
}
