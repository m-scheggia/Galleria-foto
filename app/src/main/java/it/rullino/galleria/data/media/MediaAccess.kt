package it.rullino.galleria.data.media

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/** Accesso a foto e video concesso dall'utente. */
enum class MediaAccess {
    /** Tutte le foto e i video. */
    Full,

    /** Solo gli elementi scelti (Android 14+, «Seleziona foto e video»). */
    Partial,

    Denied;

    val canRead: Boolean get() = this != Denied
}

object MediaPermissions {
    /** Il permesso che decide se il sistema mostrerà ancora la richiesta (rationale). */
    val primary: String =
        if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_IMAGES
        else Manifest.permission.READ_EXTERNAL_STORAGE

    /** Permessi da chiedere insieme. Da Android 14 il sistema offre anche la scelta parziale. */
    val request: Array<String> = buildList {
        if (Build.VERSION.SDK_INT >= 33) {
            add(Manifest.permission.READ_MEDIA_IMAGES)
            add(Manifest.permission.READ_MEDIA_VIDEO)
        } else {
            add(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
        if (Build.VERSION.SDK_INT >= 34) add(Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED)
        add(Manifest.permission.ACCESS_MEDIA_LOCATION)
    }.toTypedArray()

    /** L'accesso parziale esiste solo da Android 14. */
    val supportsPartial: Boolean get() = Build.VERSION.SDK_INT >= 34

    fun current(context: Context): MediaAccess {
        fun granted(p: String) =
            ContextCompat.checkSelfPermission(context, p) == PackageManager.PERMISSION_GRANTED
        return when {
            Build.VERSION.SDK_INT >= 33 &&
                (granted(Manifest.permission.READ_MEDIA_IMAGES) || granted(Manifest.permission.READ_MEDIA_VIDEO)) ->
                MediaAccess.Full
            Build.VERSION.SDK_INT >= 34 && granted(Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED) ->
                MediaAccess.Partial
            Build.VERSION.SDK_INT < 33 && granted(Manifest.permission.READ_EXTERNAL_STORAGE) ->
                MediaAccess.Full
            else -> MediaAccess.Denied
        }
    }
}

/**
 * Stato dell'accesso, ricontrollato a ogni ritorno nell'app (l'utente può cambiarlo
 * dalle impostazioni di sistema o con una nuova selezione).
 */
@Singleton
class MediaAccessTracker @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    private val _access = MutableStateFlow(MediaPermissions.current(context))
    val access: StateFlow<MediaAccess> = _access.asStateFlow()

    /** Ricontrolla i permessi. Restituisce lo stato aggiornato. */
    fun refresh(): MediaAccess = MediaPermissions.current(context).also { _access.value = it }
}
