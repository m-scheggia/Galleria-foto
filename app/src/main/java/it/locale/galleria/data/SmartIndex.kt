package it.locale.galleria.data

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.os.Process
import android.util.AtomicFile
import android.util.Size
import com.google.android.gms.tasks.Task
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.label.ImageLabeling
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.roundToInt

/**
 * Indice della ricerca intelligente.
 *
 * Ogni foto (e alcuni fotogrammi di ogni video) viene analizzata dal modello di riconoscimento
 * di ML Kit incluso nell'app: nessuna immagine lascia il telefono e non serve la rete.
 * Le etichette trovate vengono salvate in un file privato, così l'analisi riprende da dove
 * si era fermata e si ripete solo per le foto nuove o modificate.
 */
class SmartIndex(private val context: Context) {

    class Tag(val label: String, val confidence: Float)

    private class Entry(val modified: Long, val tags: List<Tag>)

    data class Progress(
        val indexed: Int = 0,
        val total: Int = 0,
        val running: Boolean = false,
        /** Cresce ogni volta che l'indice cambia: chi mostra risultati li ricalcola. */
        val revision: Int = 0,
    ) {
        val fraction: Float get() = if (total == 0) 1f else indexed.toFloat() / total
    }

    /** Un soggetto ricorrente nella libreria, mostrato in "Esplora". */
    class Topic(val label: String, val name: String, val cover: MediaItem, val count: Int)

    private val entries = ConcurrentHashMap<Long, Entry>()
    private val _progress = MutableStateFlow(Progress())
    val progress: StateFlow<Progress> = _progress.asStateFlow()

    // Un solo thread a bassa priorità: l'analisi non deve mai rallentare scorrimento e animazioni.
    private val executor = Executors.newSingleThreadExecutor { runnable ->
        Thread({
            Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND)
            runnable.run()
        }, "indice-ricerca")
    }
    private val dispatcher = executor.asCoroutineDispatcher()
    private val scope = CoroutineScope(SupervisorJob() + dispatcher)
    private val file = AtomicFile(File(context.filesDir, "indice_ricerca.bin"))
    private var job: Job? = null
    private var loaded = false

    private val labeler by lazy {
        ImageLabeling.getClient(
            ImageLabelerOptions.Builder()
                .setConfidenceThreshold(STORE_THRESHOLD)
                .setExecutor(executor)
                .build(),
        )
    }

    /** Allinea l'indice alla libreria: rimuove gli elementi spariti e analizza quelli nuovi. */
    fun sync(items: List<MediaItem>) {
        val previous = job
        previous?.cancel()
        job = scope.launch {
            previous?.join()
            if (!loaded) {
                load()
                loaded = true
            }
            val ids = items.mapTo(HashSet(items.size)) { it.id }
            val removed = entries.keys.retainAll(ids)
            // Prima le più recenti: sono quelle che si cercano più spesso.
            val pending = items.filter { entries[it.id]?.modified != it.dateModified }
            val total = items.size
            var done = total - pending.size
            publish(done, total, running = pending.isNotEmpty())

            var unsaved = if (removed) 1 else 0
            var sincePublish = 0
            var failures = 0
            try {
                for (item in pending) {
                    ensureActive()
                    val tags = try {
                        analyze(item)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Throwable) {
                        // Errore del modello (non del file): non si segna come analizzato e si riprova
                        // la prossima volta; se capita di continuo ci si ferma.
                        if (++failures >= MAX_CONSECUTIVE_FAILURES) break
                        continue
                    }
                    failures = 0
                    entries[item.id] = Entry(item.dateModified, tags)
                    done++
                    unsaved++
                    if (++sincePublish >= PUBLISH_EVERY) {
                        sincePublish = 0
                        publish(done, total, running = true)
                    }
                    if (unsaved >= SAVE_EVERY) {
                        save()
                        unsaved = 0
                    }
                }
            } finally {
                if (unsaved > 0) withContext(NonCancellable) { save() }
            }
            publish(done, total, running = false)
        }
    }

    private fun publish(indexed: Int, total: Int, running: Boolean) {
        val current = _progress.value
        _progress.value = Progress(indexed, total, running, current.revision + 1)
    }

    // ---------------------------------------------------------------- Analisi

    private suspend fun analyze(item: MediaItem): List<Tag> {
        val frames = ArrayList<Bitmap>(3)
        runCatching { context.contentResolver.loadThumbnail(item.uri, Size(FRAME_SIZE, FRAME_SIZE), null) }
            .getOrNull()?.let { frames += it.software() }
        // Nei video il soggetto può comparire più avanti: si guardano anche due fotogrammi interni.
        if (item.isVideo) frames += videoFrames(item)
        // File illeggibile: lo si considera analizzato (senza etichette) per non riprovarci all'infinito.
        if (frames.isEmpty()) return emptyList()

        val best = HashMap<String, Float>()
        try {
            for (bitmap in frames) {
                val labels = labeler.process(InputImage.fromBitmap(bitmap, 0)).await()
                for (label in labels) {
                    if (label.confidence > (best[label.text] ?: 0f)) best[label.text] = label.confidence
                }
            }
        } finally {
            frames.forEach { it.recycle() }
        }
        return best.map { Tag(it.key, it.value) }.sortedByDescending { it.confidence }
    }

    private fun videoFrames(item: MediaItem): List<Bitmap> {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, item.uri)
            val durationMs = item.duration.takeIf { it > 0 }
                ?: retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
                ?: return emptyList()
            listOf(0.35, 0.75).mapNotNull { at ->
                runCatching {
                    retriever.getScaledFrameAtTime(
                        (durationMs * at * 1000).toLong(),
                        MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
                        FRAME_SIZE,
                        FRAME_SIZE,
                    )
                }.getOrNull()?.software()
            }
        } catch (_: Exception) {
            emptyList()
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun Bitmap.software(): Bitmap =
        if (config == Bitmap.Config.HARDWARE) copy(Bitmap.Config.ARGB_8888, false).also { recycle() } else this

    private suspend fun <T> Task<T>.await(): T = suspendCancellableCoroutine { cont ->
        addOnSuccessListener(executor) { cont.resume(it) }
        addOnFailureListener(executor) { cont.resumeWithException(it) }
        addOnCanceledListener(executor) { cont.cancel() }
    }

    // ---------------------------------------------------------------- Ricerca

    /**
     * Elementi che corrispondono alla ricerca, nello stesso ordine della libreria (più recenti prima).
     * Più parole si combinano: "cane spiaggia" trova i cani in spiaggia.
     */
    fun search(query: String, items: List<MediaItem>): List<MediaItem> {
        val normalized = SearchVocabulary.normalize(query)
        if (normalized.isEmpty()) return emptyList()

        // Prima si prova la frase intera ("barca a vela", "in piedi"), poi parola per parola.
        val phrase = SearchVocabulary.labelsFor(normalized)
        val groups: List<Pair<String, Set<String>>> =
            if (phrase.isNotEmpty() || !normalized.contains(' ')) {
                listOf(normalized to phrase)
            } else {
                val words = normalized.split(SPACES).filter { it.length >= 3 }
                    .ifEmpty { normalized.split(SPACES).filter { it.isNotEmpty() } }
                words.map { it to SearchVocabulary.labelsFor(it) }
            }

        return items.filter { item ->
            val tags = entries[item.id]?.tags.orEmpty()
            val album by lazy(LazyThreadSafetyMode.NONE) { SearchVocabulary.normalize(item.bucketName) }
            groups.all { (word, labels) ->
                tags.any {
                    it.confidence >= MATCH_THRESHOLD &&
                        (it.label in labels || SearchVocabulary.matchesUnknownLabel(word, it.label))
                } || (word.length >= 3 && album.contains(word))
            }
        }
    }

    /** I soggetti più presenti nella libreria, ognuno con una copertina diversa. */
    fun topics(items: List<MediaItem>, max: Int = 30): List<Topic> {
        val counts = HashMap<String, Int>()
        // Per ogni etichetta, i migliori candidati copertina (confidenza più alta).
        val candidates = HashMap<String, MutableList<Pair<MediaItem, Float>>>()
        for (item in items) {
            val tags = entries[item.id]?.tags ?: continue
            for (tag in tags) {
                if (tag.confidence < EXPLORE_THRESHOLD || !SearchVocabulary.isExplorable(tag.label)) continue
                counts[tag.label] = (counts[tag.label] ?: 0) + 1
                val list = candidates.getOrPut(tag.label) { ArrayList() }
                if (list.size < 6 || tag.confidence > list.last().second) {
                    list += item to tag.confidence
                    list.sortByDescending { it.second }
                    if (list.size > 6) list.removeAt(list.lastIndex)
                }
            }
        }
        val usedCovers = HashSet<Long>()
        val usedNames = HashSet<String>()
        val out = ArrayList<Topic>()
        for ((label, count) in counts.entries.sortedByDescending { it.value }) {
            if (out.size >= max) break
            val name = SearchVocabulary.displayName(label)
            if (!usedNames.add(name)) continue // sinonimi (es. "Plush" e "Stuffed toy" → Peluche)
            val options = candidates[label].orEmpty()
            val cover = options.firstOrNull { it.first.id !in usedCovers }?.first ?: options.firstOrNull()?.first ?: continue
            usedCovers += cover.id
            out += Topic(label, name, cover, count)
        }
        return out
    }

    /** Ricerche generiche suggerite ("Persone", "Animali"...) con quanti elementi trovano. */
    fun categorySuggestions(items: List<MediaItem>): List<Pair<String, Int>> =
        SearchVocabulary.categoryNames.mapNotNull { name ->
            val n = search(name, items).size
            if (n > 0) name to n else null
        }.sortedByDescending { it.second }

    // ---------------------------------------------------------------- Salvataggio

    private fun load() {
        if (!file.baseFile.exists()) return
        try {
            DataInputStream(BufferedInputStream(file.openRead())).use { d ->
                if (d.readInt() != MAGIC || d.readInt() != VERSION) return
                val strings = Array(d.readInt()) { d.readUTF() }
                repeat(d.readInt()) {
                    val id = d.readLong()
                    val modified = d.readLong()
                    val tags = List(d.readUnsignedByte()) {
                        Tag(strings[d.readUnsignedShort()], d.readUnsignedByte() / 100f)
                    }
                    entries[id] = Entry(modified, tags)
                }
            }
        } catch (_: Exception) {
            // Indice danneggiato: si riparte da zero, verrà ricostruito.
            entries.clear()
        }
    }

    private fun save() {
        val snapshot = entries.entries.map { it.key to it.value }
        val strings = LinkedHashMap<String, Int>()
        snapshot.forEach { (_, e) -> e.tags.forEach { strings.getOrPut(it.label) { strings.size } } }
        val stream = try {
            file.startWrite()
        } catch (_: Exception) {
            return
        }
        try {
            val d = DataOutputStream(BufferedOutputStream(stream))
            d.writeInt(MAGIC)
            d.writeInt(VERSION)
            d.writeInt(strings.size)
            strings.keys.forEach(d::writeUTF)
            d.writeInt(snapshot.size)
            for ((id, e) in snapshot) {
                val tags = e.tags.take(255)
                d.writeLong(id)
                d.writeLong(e.modified)
                d.writeByte(tags.size)
                for (tag in tags) {
                    d.writeShort(strings.getValue(tag.label))
                    d.writeByte((tag.confidence * 100).roundToInt().coerceIn(0, 100))
                }
            }
            d.flush()
            file.finishWrite(stream)
        } catch (_: Exception) {
            file.failWrite(stream)
        }
    }

    private companion object {
        const val MAGIC = 0x47414C53 // "GALS"
        const val VERSION = 1
        const val FRAME_SIZE = 384
        const val STORE_THRESHOLD = 0.5f
        const val MATCH_THRESHOLD = 0.55f
        const val EXPLORE_THRESHOLD = 0.7f
        const val PUBLISH_EVERY = 8
        const val SAVE_EVERY = 60
        const val MAX_CONSECUTIVE_FAILURES = 20
        val SPACES = Regex("\\s+")
    }
}
