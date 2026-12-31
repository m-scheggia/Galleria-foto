package it.locale.galleria

import android.app.Application
import android.content.ContentValues
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import android.system.Os
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.IntentCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import it.locale.galleria.data.HideProvider
import it.locale.galleria.data.HideStore
import it.locale.galleria.data.MediaSaver
import it.locale.galleria.data.PrivateArea
import it.locale.galleria.ui.common.Format
import it.locale.galleria.ui.rememberHaptics
import it.locale.galleria.ui.theme.GalleryTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * "Salva in Galleria" nel pannello di condivisione. È anche il punto d'arrivo di «Nascondi» (dentro l'area
 * privata) e di «Riporta fuori» (nella libreria normale). Appare come una finestra sopra l'app di partenza.
 */
class ImportActivity : ComponentActivity() {

    private val import: ImportViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (import.state == ImportState.Idle) {
            val uris = received(intent)
            // Ricreata dopo che il sistema aveva chiuso l'app: ricominciare creerebbe doppioni.
            if (savedInstanceState != null || uris.isEmpty()) {
                finish()
                return
            }
            import.start(uris)
        }
        val app = application as GalleryApp
        setContent {
            GalleryTheme(app.settings) { ImportDialog(import, app.privateArea, rememberHaptics(app.settings), ::finish) }
        }
    }

    private fun received(intent: Intent): List<Uri> {
        val list = if (intent.action == Intent.ACTION_SEND_MULTIPLE) {
            IntentCompat.getParcelableArrayListExtra(intent, Intent.EXTRA_STREAM, Uri::class.java).orEmpty()
        } else {
            listOfNotNull(IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java))
        }
        return list.filter { it.scheme == "content" }.distinct()
    }
}

enum class ImportState { Idle, Copying, Done, WrongTab }

class ImportViewModel(app: Application) : AndroidViewModel(app) {
    private val context get() = getApplication<Application>()

    var state by mutableStateOf(ImportState.Idle)
        private set
    var total by mutableIntStateOf(0)
        private set
    var done by mutableIntStateOf(0)
        private set
    var failed by mutableIntStateOf(0)
        private set

    /** I file arrivano dall'altra copia di Galleria, che dopo la conferma eliminerà gli originali. */
    var moving by mutableStateOf(false)
        private set

    @Volatile
    private var cancelled = false

    fun start(uris: List<Uri>) {
        val own = HideStore.authority(context)
        moving = uris.all { it.host == own }
        // Senza utente nell'indirizzo il file viene da questa stessa area: spostarlo qui non lo nasconderebbe.
        if (moving && uris.any { it.userInfo == null }) {
            state = ImportState.WrongTab
            return
        }
        total = uris.size
        state = ImportState.Copying
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                for (uri in uris) {
                    if (cancelled) break
                    val ok = try {
                        receive(uri)
                    } catch (_: CancellationException) {
                        break
                    } catch (_: Exception) {
                        false
                    }
                    if (ok) done++ else failed++
                }
            }
            state = ImportState.Done
        }
    }

    fun cancel() {
        cancelled = true
    }

    private fun receive(uri: Uri): Boolean {
        val resolver = context.contentResolver
        var name = ""
        var path = ""
        var taken = 0L
        var modified = 0L
        resolver.query(uri, null, null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                fun column(key: String) = c.getColumnIndex(key).takeIf { it >= 0 && !c.isNull(it) }
                name = column(MediaStore.MediaColumns.DISPLAY_NAME)?.let(c::getString).orEmpty()
                path = column(MediaStore.MediaColumns.RELATIVE_PATH)?.let(c::getString).orEmpty()
                taken = column(MediaStore.MediaColumns.DATE_TAKEN)?.let(c::getLong) ?: 0L
                modified = column(MediaStore.MediaColumns.DATE_MODIFIED)?.let(c::getLong) ?: 0L
            }
        }
        val mime = resolver.getType(uri) ?: return false
        val video = mime.startsWith("video/")
        if (!video && !mime.startsWith("image/")) return false
        val saved = MediaSaver.receive(context, video, name.ifBlank { "Ricevuta" }, mime, path, taken, modified) { out ->
            resolver.openInputStream(uri)!!.use { input ->
                val buffer = ByteArray(256 * 1024)
                while (true) {
                    if (cancelled) throw CancellationException()
                    val n = input.read(buffer)
                    if (n < 0) break
                    out.write(buffer, 0, n)
                }
            }
        }
        if (!moving) return true

        // Si rilegge il file appena scritto: l'impronta deve dimostrare che è davvero sul disco e intero.
        val print = runCatching {
            resolver.openFileDescriptor(saved, "r")!!.let { fd ->
                runCatching { Os.fsync(fd.fileDescriptor) }
                ParcelFileDescriptor.AutoCloseInputStream(fd).use(HideStore::sha256)
            }
        }.getOrDefault("")
        // Se la risposta non arriva non si sa se l'originale verrà eliminato: in quel caso la copia resta.
        val confirmed = resolver.update(uri, ContentValues().apply { put(HideProvider.SHA256, print) }, null, null)
        if (confirmed != 1) runCatching { resolver.delete(saved, null, null) }
        return confirmed == 1
    }
}

@Composable
private fun ImportDialog(
    import: ImportViewModel,
    area: PrivateArea,
    haptics: it.locale.galleria.ui.Haptics,
    onClose: () -> Unit,
) {
    val state = import.state
    val success = state == ImportState.Done && import.failed == 0 && import.done > 0
    LaunchedEffect(state) {
        when {
            state == ImportState.Idle || state == ImportState.Copying -> Unit
            success -> {
                haptics.confirm()
                // Tutto a posto: si torna da soli all'app di partenza, che completa lo spostamento.
                if (import.moving) {
                    delay(900)
                    onClose()
                }
            }
            else -> haptics.reject()
        }
    }
    val place = if (area.inside) "in «${area.name}»" else "nella libreria"
    val fraction by animateFloatAsState(
        if (import.total == 0) 0f else (import.done + import.failed).toFloat() / import.total,
        MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "import",
    )
    AlertDialog(
        onDismissRequest = { if (state != ImportState.Copying) onClose() },
        properties = DialogProperties(dismissOnClickOutside = false),
        icon = {
            Icon(
                when {
                    success -> Icons.Rounded.CheckCircle
                    state == ImportState.Copying || state == ImportState.Idle ->
                        if (area.inside) Icons.Rounded.Lock else Icons.Rounded.PhotoLibrary
                    else -> Icons.Rounded.ErrorOutline
                },
                null,
            )
        },
        title = {
            Text(
                when (state) {
                    ImportState.Idle, ImportState.Copying -> "Salvataggio $place"
                    ImportState.WrongTab -> "Scheda sbagliata"
                    ImportState.Done -> when {
                        success -> "Fatto"
                        import.done == 0 && import.failed == 0 -> "Operazione annullata"
                        else -> "Non tutto è stato salvato"
                    }
                },
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                when (state) {
                    ImportState.Idle, ImportState.Copying -> {
                        Text("${(import.done + import.failed + 1).coerceAtMost(import.total)} di ${import.total}")
                        LinearWavyProgressIndicator(progress = { fraction }, modifier = Modifier.fillMaxWidth())
                    }
                    ImportState.WrongTab -> Text(
                        if (area.inside) {
                            "Hai scelto la Galleria dell'area privata, dove i file sono già. Nel pannello di condivisione passa " +
                                "alla scheda Personale e scegli lì Galleria. Non è stato spostato nulla."
                        } else {
                            "Hai scelto la Galleria normale. Nel pannello di condivisione passa alla scheda " +
                                (if (area.samsung) "«Area personale»" else "«Privato»") +
                                " e scegli lì Galleria. Non è stato spostato nulla."
                        },
                    )
                    ImportState.Done -> Text(
                        listOfNotNull(
                            Format.count(import.done, "elemento salvato", "elementi salvati").let { "$it $place" }
                                .takeIf { import.done > 0 },
                            (Format.count(import.failed, "elemento non salvato", "elementi non salvati") +
                                if (import.moving) ": l'originale è rimasto dov'era. Controlla lo spazio libero e riprova." else ".")
                                .takeIf { import.failed > 0 },
                            "Gli elementi non copiati sono rimasti dov'erano.".takeIf { import.done == 0 && import.failed == 0 },
                        ).joinToString("\n\n"),
                    )
                }
            }
        },
        confirmButton = {
            if (state == ImportState.Copying) {
                TextButton(onClick = { haptics.click(); import.cancel() }, shapes = ButtonDefaults.shapes()) { Text("Interrompi") }
            } else {
                TextButton(onClick = { haptics.click(); onClose() }, shapes = ButtonDefaults.shapes()) { Text("Chiudi") }
            }
        },
    )
}
