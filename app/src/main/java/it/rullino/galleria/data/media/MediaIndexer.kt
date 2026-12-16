package it.rullino.galleria.data.media

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/** Avanzamento della prima indicizzazione. */
data class IndexProgress(
    val total: Int = 0,
    val read: Int = 0,
    /** I primi elementi in ordine (per riempire la griglia scheletro). */
    val preview: List<MediaItem> = emptyList(),
    val started: Boolean = false,
    val done: Boolean = false,
)

/**
 * Prima indicizzazione. In questa fase legge solo MediaStore (date, cartelle, tipo);
 * il riconoscimento sul telefono si aggiunge in fase 06. Continua anche se l'utente
 * esce dalla schermata con «Sfoglia intanto».
 */
@Singleton
class MediaIndexer @Inject constructor(
    private val repository: MediaRepository,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var job: Job? = null

    private val _progress = MutableStateFlow(IndexProgress())
    val progress: StateFlow<IndexProgress> = _progress.asStateFlow()

    /** Avvia la lettura se non è già in corso o finita. */
    fun start() {
        if (job != null) return
        job = scope.launch {
            val total = repository.safeCount()
            _progress.value = IndexProgress(total = total, started = true)
            val preview = ArrayList<MediaItem>(PreviewSize)
            repository.forEachItem { index, item ->
                if (index < PreviewSize) preview += item
                val read = index + 1
                if (read % EmitEvery == 0 || read == PreviewSize) {
                    _progress.update { it.copy(read = read, preview = preview.toList()) }
                }
            }
            _progress.update { it.copy(read = it.total, preview = preview.toList(), done = true) }
        }
    }

    private companion object {
        /** Celle della griglia scheletro che possono stare in uno schermo. */
        const val PreviewSize = 48
        const val EmitEvery = 64
    }
}
