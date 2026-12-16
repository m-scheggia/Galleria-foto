package it.rullino.galleria.feature.indexing

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import it.rullino.galleria.data.media.IndexProgress
import it.rullino.galleria.data.media.MediaAccess
import it.rullino.galleria.data.media.MediaAccessTracker
import it.rullino.galleria.data.media.MediaIndexer
import it.rullino.galleria.data.media.MediaRepository
import it.rullino.galleria.data.settings.SettingsRepository
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class IndexingViewModel @Inject constructor(
    private val access: MediaAccessTracker,
    private val indexer: MediaIndexer,
    private val repository: MediaRepository,
    private val settings: SettingsRepository,
) : ViewModel() {

    val progress: StateFlow<IndexProgress> = indexer.progress
    private var completed = false

    /** Se l'accesso c'è già (es. dato dalla schermata «negato») si parte subito. */
    fun hasAccess(): Boolean = access.refresh().canRead

    /** Dopo la risposta alla richiesta di sistema. Restituisce lo stato aggiornato. */
    fun onPermissionResult(): MediaAccess {
        val now = access.refresh()
        if (now.canRead) {
            repository.invalidate()
            indexer.start()
        }
        return now
    }

    fun startIndexing() = indexer.start()

    /** Segna il primo avvio come completato, poi esegue [then] (navigazione). */
    fun completeOnboarding(then: () -> Unit) {
        if (completed) return // «Sfoglia intanto» e fine lettura possono arrivare entrambi
        completed = true
        viewModelScope.launch {
            settings.setOnboardingDone()
            then()
        }
    }
}
