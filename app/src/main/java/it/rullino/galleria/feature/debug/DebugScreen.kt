package it.rullino.galleria.feature.debug

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.rullino.galleria.R
import it.rullino.galleria.core.haptics.HapticEvent
import it.rullino.galleria.core.haptics.LocalHaptics
import it.rullino.galleria.data.settings.ThemeMode
import it.rullino.galleria.ui.components.LocalSnackbarHostState
import it.rullino.galleria.ui.components.TopPillButton
import it.rullino.galleria.ui.components.showUndo
import it.rullino.galleria.ui.theme.PrivateFolderTheme
import kotlinx.coroutines.launch

/** Solo build debug: prova tema (scrivendo in DataStore), ogni evento aptico e la snackbar. */
@Composable
fun DebugScreen(onBack: () -> Unit, viewModel: DebugViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val haptics = LocalHaptics.current
    val snackbar = LocalSnackbarHostState.current
    val scope = rememberCoroutineScope()
    val message = stringResource(R.string.debug_snackbar_message)
    val undo = stringResource(R.string.action_undo)
    val undone = stringResource(R.string.debug_snackbar_undone)

    Surface(color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = WindowInsets.safeDrawing.asPaddingValues(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(horizontal = 16.dp),
        ) {
            item {
                TopPillButton(R.drawable.ic_arrow_back, stringResource(R.string.action_back), onBack)
            }
            item { Text(stringResource(R.string.debug_title), style = MaterialTheme.typography.displaySmall) }

            item { Section(stringResource(R.string.debug_section_theme)) }
            item {
                val modes = ThemeMode.entries
                val labels = listOf(R.string.debug_theme_system, R.string.debug_theme_light, R.string.debug_theme_dark)
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    modes.forEachIndexed { i, mode ->
                        SegmentedButton(
                            selected = state.themeMode == mode,
                            onClick = { viewModel.setThemeMode(mode) },
                            shape = SegmentedButtonDefaults.itemShape(i, modes.size),
                        ) { Text(stringResource(labels[i])) }
                    }
                }
            }
            item {
                SwitchRow(stringResource(R.string.debug_dynamic_colors), state.dynamicColors) {
                    haptics.perform(if (it) HapticEvent.ToggleOn else HapticEvent.ToggleOff)
                    viewModel.setDynamicColors(it)
                }
            }
            item {
                PrivateFolderTheme {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(stringResource(R.string.debug_private_theme), Modifier.weight(1f))
                            Button(onClick = { haptics.perform(HapticEvent.VaultUnlock) }) {
                                Text(stringResource(R.string.haptic_vault_unlock))
                            }
                        }
                    }
                }
            }

            item { Section(stringResource(R.string.debug_section_snackbar)) }
            item {
                FilledTonalButton(onClick = {
                    scope.launch {
                        snackbar.showUndo(message, undo) { snackbar.showSnackbar(undone) }
                    }
                }) { Text(stringResource(R.string.debug_snackbar_try)) }
            }

            item { Section(stringResource(R.string.debug_section_haptics)) }
            item {
                SwitchRow(stringResource(R.string.debug_haptics_enabled), state.hapticsEnabled) {
                    viewModel.setHaptics(it)
                }
            }
            items(HapticEvent.entries, key = { it.name }) { event ->
                FilledTonalButton(
                    onClick = { haptics.perform(event) },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(stringResource(event.label)) }
            }
            item { Spacer(Modifier.padding(16.dp)) }
        }
    }
}

@Composable
private fun Section(text: String) {
    Text(text, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 12.dp))
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
