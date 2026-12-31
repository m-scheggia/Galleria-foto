package it.locale.galleria.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import it.locale.galleria.ui.LocalHaptics
import it.locale.galleria.ui.common.MorphingShape

@Composable
fun PermissionScreen(permanentlyDenied: Boolean, onRequest: () -> Unit, onOpenSettings: () -> Unit) {
    val haptics = LocalHaptics.current
    val shapes = remember {
        listOf(
            MaterialShapes.Cookie9Sided,
            MaterialShapes.Flower,
            MaterialShapes.Clover8Leaf,
            MaterialShapes.SoftBurst,
            MaterialShapes.Sunny,
        )
    }
    Column(
        Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 32.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Spacer(Modifier.height(24.dp))
        Box(contentAlignment = Alignment.Center) {
            MorphingShape(
                shapes = shapes,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(220.dp),
            )
            Icon(
                Icons.Rounded.PhotoLibrary,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(72.dp),
            )
        }
        Spacer(Modifier.height(40.dp))
        Text(
            "Le tue foto,\nsolo sul tuo telefono",
            style = MaterialTheme.typography.displaySmallEmphasized,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(16.dp))
        Text(
            if (permanentlyDenied) {
                "L'accesso a foto e video è stato negato. Puoi attivarlo dalle impostazioni dell'app, alla voce Autorizzazioni."
            } else {
                "Galleria funziona al 100% in locale: nessun account, nessun cloud, nessun accesso a Internet. " +
                    "Per mostrarti foto e video serve il permesso di leggere la libreria del telefono."
            },
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(36.dp))
        Button(
            onClick = {
                haptics.click()
                if (permanentlyDenied) onOpenSettings() else onRequest()
            },
            shapes = ButtonDefaults.shapes(),
            contentPadding = PaddingValues(horizontal = 36.dp, vertical = 18.dp),
            modifier = Modifier.heightIn(min = 64.dp),
        ) {
            Text(
                if (permanentlyDenied) "Apri impostazioni" else "Consenti accesso",
                style = MaterialTheme.typography.titleMedium,
            )
        }
        Spacer(Modifier.height(24.dp))
    }
}
