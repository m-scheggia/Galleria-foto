package it.rullino.galleria.feature.access

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import it.rullino.galleria.data.media.MediaAccess
import it.rullino.galleria.data.media.MediaAccessTracker
import it.rullino.galleria.data.media.MediaRepository
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

@HiltViewModel
class AccessDeniedViewModel @Inject constructor(
    private val tracker: MediaAccessTracker,
    private val repository: MediaRepository,
) : ViewModel() {

    /** Aggiornato anche al ritorno dalle impostazioni di sistema (onResume dell'Activity). */
    val access: StateFlow<MediaAccess> = tracker.access

    fun onPermissionResult() {
        if (tracker.refresh().canRead) repository.invalidate()
    }
}
