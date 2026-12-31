package it.locale.galleria.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import it.locale.galleria.data.PrivateArea
import it.locale.galleria.ui.HideRequest
import it.locale.galleria.ui.LocalHaptics
import it.locale.galleria.ui.LocalMediaActions
import kotlinx.coroutines.launch

/** Spiegazione di «Nascondi» e, ogni volta che si torna nell'app, eliminazione degli originali già copiati. */
@Composable
fun HideHost() {
    val actions = LocalMediaActions.current
    val lifecycle = LocalLifecycleOwner.current
    LaunchedEffect(actions, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            // Un'unica raccolta: le conferme che arrivano durante il primo controllo ne fanno partire un altro.
            var returned = true
            actions.hideConfirmed.collect {
                actions.finishHiding(returned)
                returned = false
            }
        }
    }
    actions.hideRequest?.let { HideSheet(it, actions.privateArea) }
}

@Composable
private fun HideSheet(request: HideRequest, area: PrivateArea) {
    val actions = LocalMediaActions.current
    val haptics = LocalHaptics.current
    val scope = rememberCoroutineScope()
    val sheet = rememberBottomSheetState(initialValue = SheetValue.Hidden)
    ModalBottomSheet(onDismissRequest = { actions.closeHideHelp() }, sheetState = sheet) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .navigationBarsPadding()
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                if (area.inside) "Riporta nella libreria" else "Nascondi in ${area.name}",
                style = MaterialTheme.typography.headlineSmallEmphasized,
            )
            steps(area).forEachIndexed { index, text -> Step(index + 1, text) }
            Text(
                "Gli originali vengono eliminati da qui, senza passare dal cestino, solo dopo aver controllato che la " +
                    "copia sia identica." +
                    if (area.inside) "" else " Se un giorno rimuovi ${area.name}, perdi anche quello che contiene.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
                onClick = {
                    haptics.click()
                    scope.launch { sheet.hide() }.invokeOnCompletion {
                        actions.closeHideHelp()
                        actions.sendToOtherArea(request)
                    }
                },
                shapes = ButtonDefaults.shapes(),
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Continua") }
        }
    }
}

private fun steps(area: PrivateArea): List<String> = when {
    area.inside -> listOf(
        "Tocca Continua: si apre il pannello di condivisione.",
        "Passa alla scheda Personale e scegli Galleria.",
    )
    area.samsung -> listOf(
        "Solo la prima volta: apri Area personale, tocca + e aggiungi Galleria.",
        "Con One UI 8 o successive, in Area personale apri Impostazioni › Altre impostazioni di sicurezza e attiva la " +
            "voce che mostra le sue app nel pannello di condivisione.",
        "Sblocca Area personale, poi torna qui e tocca Continua.",
        "Nel pannello passa alla scheda Area personale e scegli Galleria (se non la vedi, scorri in basso).",
    )
    else -> listOf(
        "Solo la prima volta: installa Galleria anche dentro lo Spazio privato.",
        "Sblocca lo Spazio privato, poi torna qui e tocca Continua.",
        "Nel pannello passa alla scheda Privato e scegli Galleria (se non la vedi, scorri in basso).",
    )
}

@Composable
private fun Step(number: Int, text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(40.dp)
                .background(MaterialTheme.colorScheme.primaryContainer, MaterialShapes.Cookie9Sided.toShape()),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                "$number",
                style = MaterialTheme.typography.titleMediumEmphasized,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
        Text(text, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
    }
}
