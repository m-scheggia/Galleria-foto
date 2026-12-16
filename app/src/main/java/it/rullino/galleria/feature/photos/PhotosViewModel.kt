package it.rullino.galleria.feature.photos

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import dagger.hilt.android.lifecycle.HiltViewModel
import it.rullino.galleria.data.media.MediaAccess
import it.rullino.galleria.data.media.MediaAccessTracker
import it.rullino.galleria.data.media.MediaListItem
import it.rullino.galleria.data.media.MediaRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

@HiltViewModel
class PhotosViewModel @Inject constructor(
    private val tracker: MediaAccessTracker,
    private val repository: MediaRepository,
) : ViewModel() {

    val access: StateFlow<MediaAccess> = tracker.access

    /** Foto e video dal più recente, con intestazioni per giorno. */
    val media: Flow<PagingData<MediaListItem>> = repository.pagedByDay().cachedIn(viewModelScope)

    fun onPermissionResult() {
        tracker.refresh()
        repository.invalidate()
    }
}
