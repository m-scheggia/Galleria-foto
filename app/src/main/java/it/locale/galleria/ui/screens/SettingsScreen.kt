package it.locale.galleria.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pinch
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import it.locale.galleria.data.AppSettings
import it.locale.galleria.data.ThemeMode
import it.locale.galleria.ui.LocalHaptics
import it.locale.galleria.ui.LocalMediaActions
import it.locale.galleria.ui.common.rememberCollapsingBarBehavior

@Composable
fun SettingsScreen(settings: AppSettings, onBack: () -> Unit) {
    val haptics = LocalHaptics.current
    val actions = LocalMediaActions.current
    val scrollState = rememberScrollState()
    val behavior = rememberCollapsingBarBehavior(scrollState)
    var canManage by remember { mutableStateOf(actions.canManageMedia()) }
    var canReadSamsung by remember { mutableStateOf(actions.canReadSamsungTrash()) }
    LifecycleResumeEffect(Unit) {
        canManage = actions.canManageMedia()
        canReadSamsung = actions.canReadSamsungTrash()
        onPauseOrDispose { }
    }

    Scaffold(
        modifier = Modifier.nestedScroll(behavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets(0),
        topBar = {
            LargeFlexibleTopAppBar(
                title = { Text("Impostazioni") },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            haptics.click()
                            onBack()
                        },
                        shapes = IconButtonDefaults.shapes(),
                    ) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Indietro") }
                },
                scrollBehavior = behavior,
                windowInsets = WindowInsets.statusBarsIgnoringVisibility,
            )
        },
    ) { inner ->
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(top = inner.calculateTopPadding())
                .padding(horizontal = 16.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Section("Aspetto") {
                Column(Modifier.padding(16.dp)) {
                    Text("Tema", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(12.dp))
                    // Gruppo di pulsanti "connessi" Material 3 Expressive.
                    val options = listOf(
                        Triple(ThemeMode.System, "Sistema", Icons.Rounded.BrightnessAuto),
                        Triple(ThemeMode.Light, "Chiaro", Icons.Rounded.LightMode),
                        Triple(ThemeMode.Dark, "Scuro", Icons.Rounded.DarkMode),
                    )
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                    ) {
                        options.forEachIndexed { index, (mode, label, icon) ->
                            ToggleButton(
                                checked = settings.themeMode == mode,
                                onCheckedChange = {
                                    if (settings.themeMode != mode) haptics.toggleOn()
                                    settings.themeMode = mode
                                },
                                shapes = when (index) {
                                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                                    options.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .semantics { role = Role.RadioButton },
                            ) {
                                Icon(icon, null, Modifier.size(ButtonDefaults.IconSize))
                                Spacer(Modifier.size(ButtonDefaults.IconSpacing))
                                Text(label, maxLines = 1)
                            }
                        }
                    }
                }
                SwitchRow(
                    icon = Icons.Rounded.Palette,
                    shape = MaterialShapes.Flower.toShape(),
                    title = "Colori dinamici",
                    body = "Usa i colori dello sfondo (Material You)",
                    checked = settings.dynamicColor,
                ) { settings.dynamicColor = it }
            }

            Section("Interazione") {
                SwitchRow(
                    icon = Icons.Rounded.Vibration,
                    shape = MaterialShapes.Cookie7Sided.toShape(),
                    title = "Feedback aptico",
                    body = "Vibrazioni leggere su selezione, zoom e gesti",
                    checked = settings.haptics,
                ) { settings.haptics = it }
                InfoRow(
                    icon = Icons.Rounded.Pinch,
                    shape = MaterialShapes.Clover4Leaf.toShape(),
                    title = "Densità della griglia: ${settings.gridColumns} colonne",
                    body = "Pizzica la griglia con due dita per cambiarla",
                )
            }

            Section("Gestione file") {
                ListItem(
                    onClick = {
                        haptics.click()
                        actions.requestManageMedia()
                    },
                    supportingContent = {
                        Text(
                            if (canManage) "Attiva: cestino e preferiti senza conferma di sistema"
                            else "Non attiva: il sistema chiederà conferma a ogni modifica",
                        )
                    },
                    leadingContent = { ShapeIcon(Icons.Rounded.AdminPanelSettings, MaterialShapes.Sunny.toShape()) },
                    colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                ) { Text("App di gestione dei contenuti multimediali") }
                if (actions.hasSamsungTrash) {
                    ListItem(
                        onClick = {
                            haptics.click()
                            actions.requestSamsungTrash()
                        },
                        supportingContent = {
                            Text(
                                if (canReadSamsung) "Attivo: nel cestino vedi anche le foto eliminate da Samsung Gallery"
                                else "Non attivo: richiede l'accesso a tutti i file",
                            )
                        },
                        leadingContent = { ShapeIcon(Icons.Rounded.Delete, MaterialShapes.Clover4Leaf.toShape()) },
                        colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    ) { Text("Cestino di Samsung Gallery") }
                }
            }

            Section("Privacy") {
                InfoRow(
                    icon = Icons.Rounded.CloudOff,
                    shape = MaterialShapes.Pentagon.toShape(),
                    title = "100% locale",
                    body = "Nessun account, nessun cloud. L'app non ha il permesso di accedere a Internet.",
                )
            }
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column {
        Text(
            title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 16.dp, bottom = 8.dp),
        )
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            Column { content() }
        }
    }
}

@Composable
private fun ShapeIcon(icon: ImageVector, shape: Shape) {
    Box(
        Modifier
            .size(40.dp)
            .background(MaterialTheme.colorScheme.secondaryContainer, shape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun SwitchRow(
    icon: ImageVector,
    shape: Shape,
    title: String,
    body: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    val haptics = LocalHaptics.current
    val toggle: (Boolean) -> Unit = {
        if (it) haptics.toggleOn() else haptics.toggleOff()
        onChange(it)
    }
    // Voce "toggleable": tutta la riga commuta l'interruttore.
    ListItem(
        checked = checked,
        onCheckedChange = toggle,
        supportingContent = { Text(body) },
        leadingContent = { ShapeIcon(icon, shape) },
        trailingContent = { Switch(checked = checked, onCheckedChange = null) },
        colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) { Text(title) }
}

@Composable
private fun InfoRow(icon: ImageVector, shape: Shape, title: String, body: String) {
    ListItem(
        supportingContent = { Text(body) },
        leadingContent = { ShapeIcon(icon, shape) },
        colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) { Text(title) }
}
