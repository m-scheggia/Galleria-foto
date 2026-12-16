package it.rullino.galleria.ui.components

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import it.rullino.galleria.data.media.MediaPermissions

/** Richiesta di sistema per foto e video. */
class MediaAccessRequest internal constructor(
    private val launchRequest: () -> Unit,
    private val canAskAgain: () -> Boolean,
    private val openAppSettings: () -> Unit,
) {
    /** Mostra la richiesta di sistema (prima volta). */
    fun launch() = launchRequest()

    /**
     * Dopo un rifiuto: se il sistema può ancora chiedere mostra la richiesta
     * (da Android 14 include «Seleziona foto e video»), altrimenti apre le impostazioni dell'app.
     */
    fun askAgain() = if (canAskAgain()) launchRequest() else openAppSettings()
}

/** [onResult] viene chiamato dopo ogni risposta (anche al ritorno dalle impostazioni passa da `onResume`). */
@Composable
fun rememberMediaAccessRequest(onResult: () -> Unit): MediaAccessRequest {
    val activity = LocalActivity.current
    val currentOnResult by rememberUpdatedState(onResult)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        currentOnResult()
    }
    return remember(activity, launcher) {
        MediaAccessRequest(
            launchRequest = { launcher.launch(MediaPermissions.request) },
            canAskAgain = { activity?.shouldShowRequestPermissionRationale(MediaPermissions.primary) == true },
            openAppSettings = {
                activity?.startActivity(
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", activity.packageName, null)),
                )
            },
        )
    }
}
