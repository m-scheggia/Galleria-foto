package it.locale.galleria.data

import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.UserManager
import android.provider.MediaStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.InputStream
import java.security.MessageDigest
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * Area privata del telefono: "Spazio privato" di Android 15+, "Area personale" sui Samsung. È un profilo a
 * parte, con le sue app e i suoi file, e nessuna app può scriverci dall'esterno. L'unico passaggio ammesso
 * è il pannello di condivisione, ad area sbloccata: Galleria passa quindi i file alla copia di sé stessa
 * installata lì (vedi [HideProvider] e ImportActivity).
 */
class PrivateArea(context: Context) {
    val samsung = Build.MANUFACTURER.equals("samsung", ignoreCase = true)

    /** Questa copia di Galleria è quella dentro l'area privata: qui i file si riportano fuori. */
    val inside: Boolean = context.getSystemService(UserManager::class.java).isProfile

    val available: Boolean = inside || samsung || Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM

    val name: String = if (samsung) "Area personale" else "Spazio privato"
}

/** Elemento offerto all'altra area, con i dati per ricrearlo uguale; [verified] quando la copia è confermata. */
class HideItem(
    val id: Long,
    val uri: Uri,
    val isVideo: Boolean,
    val mime: String,
    val name: String,
    val size: Long,
    val taken: Long,
    val modified: Long,
    val path: String,
    val verified: Boolean = false,
) {
    fun verified() = HideItem(id, uri, isVideo, mime, name, size, taken, modified, path, true)

    fun toMediaItem() = MediaItem(
        id = id, uri = uri, isVideo = isVideo, mimeType = mime, name = name, dateTaken = taken, dateModified = modified,
        width = 0, height = 0, orientation = 0, size = size, duration = 0L, bucketId = 0L, bucketName = "",
        relativePath = path, isFavorite = false,
    )
}

/**
 * Passaggi in corso verso l'altra area. Sono salvati su disco: mentre l'altra copia lavora il sistema può
 * chiudere questa app, e al ritorno bisogna sapere quali originali si possono togliere.
 */
class HideStore(private val context: Context) {

    private class Session(val created: Long, val items: List<HideItem>)

    private val file = File(context.filesDir, "nascondi.json")
    private val sessions = LinkedHashMap<String, Session>()
    private val opened = ConcurrentHashMap.newKeySet<String>()

    private val _confirmed = MutableStateFlow(0)

    /** Cambia a ogni copia confermata. */
    val confirmed: StateFlow<Int> = _confirmed.asStateFlow()

    init {
        runCatching { read() }
    }

    /** Prepara gli elementi e restituisce il codice del passaggio con gli indirizzi da condividere. */
    @Synchronized
    fun begin(items: List<MediaItem>): Pair<String, List<Uri>> {
        val now = System.currentTimeMillis()
        sessions.entries.removeAll { (_, s) -> now - s.created > MAX_AGE && s.items.none { it.verified } }
        val token = UUID.randomUUID().toString()
        sessions[token] = Session(
            now,
            items.map {
                HideItem(
                    it.id, it.uri, it.isVideo, it.mimeType, it.name, it.size, it.dateTaken, it.dateModified, it.relativePath,
                )
            },
        )
        write()
        return token to items.indices.map { Uri.parse("content://${authority(context)}/$token/$it") }
    }

    @Synchronized
    fun find(uri: Uri): HideItem? {
        val (token, index) = locate(uri) ?: return null
        return sessions[token]?.items?.getOrNull(index)
    }

    /** L'altra copia ha iniziato a leggere: l'utente ha scelto davvero una destinazione. */
    fun markOpened(uri: Uri) {
        locate(uri)?.let { opened += it.first }
    }

    fun wasOpened(token: String): Boolean = token in opened

    @Synchronized
    fun confirm(uri: Uri): Boolean {
        val (token, index) = locate(uri) ?: return false
        val session = sessions[token] ?: return false
        if (index !in session.items.indices) return false
        sessions[token] = Session(session.created, session.items.mapIndexed { i, item -> if (i == index) item.verified() else item })
        // Senza traccia su disco la conferma andrebbe persa: meglio dichiararla fallita.
        return runCatching { write() }.isSuccess.also { if (it) _confirmed.value++ }
    }

    /** Elementi copiati con certezza, i cui originali si possono togliere. */
    @Synchronized
    fun verified(): List<HideItem> = sessions.values.flatMap { it.items }.filter { it.verified }.distinctBy { it.id }

    /** Dimentica gli elementi già sistemati: non verranno più toccati. */
    @Synchronized
    fun forget(items: List<HideItem>) {
        if (items.isEmpty()) return
        val ids = items.mapTo(HashSet()) { it.id }
        // Il posto nell'elenco fa parte dell'indirizzo: la voce resta, ma non più come confermata.
        for ((token, session) in sessions.entries.toList()) {
            val kept = session.items.map { if (it.verified && it.id in ids) unverified(it) else it }
            sessions[token] = Session(session.created, kept)
        }
        runCatching { write() }
    }

    /** L'originale è ancora quello copiato? Se manca o è stato modificato nel frattempo non va eliminato. */
    fun unchanged(item: HideItem): Boolean = runCatching {
        context.contentResolver.query(
            item.uri, arrayOf(MediaStore.MediaColumns.DATE_MODIFIED, MediaStore.MediaColumns.SIZE), null, null, null,
        )?.use { c -> c.moveToFirst() && c.getLong(0) == item.modified && c.getLong(1) == item.size } == true
    }.getOrDefault(false)

    private fun unverified(it: HideItem) =
        HideItem(it.id, it.uri, it.isVideo, it.mime, it.name, it.size, it.taken, it.modified, it.path)

    private fun locate(uri: Uri): Pair<String, Int>? {
        val parts = uri.pathSegments
        if (parts.size != 2) return null
        return parts[0] to (parts[1].toIntOrNull() ?: return null)
    }

    private fun write() {
        val root = JSONObject()
        for ((token, session) in sessions) {
            val items = JSONArray()
            for (i in session.items) {
                items.put(
                    JSONObject().put("id", i.id).put("uri", i.uri.toString()).put("video", i.isVideo).put("mime", i.mime)
                        .put("name", i.name).put("size", i.size).put("taken", i.taken).put("modified", i.modified)
                        .put("path", i.path).put("verified", i.verified),
                )
            }
            root.put(token, JSONObject().put("created", session.created).put("items", items))
        }
        val temp = File(file.path + ".tmp")
        temp.writeText(root.toString())
        check(temp.renameTo(file)) { "Stato non salvato" }
    }

    private fun read() {
        if (!file.exists()) return
        val root = JSONObject(file.readText())
        for (token in root.keys()) {
            val s = root.getJSONObject(token)
            val items = s.getJSONArray("items")
            sessions[token] = Session(
                s.getLong("created"),
                List(items.length()) { n ->
                    val i = items.getJSONObject(n)
                    HideItem(
                        i.getLong("id"), Uri.parse(i.getString("uri")), i.getBoolean("video"), i.getString("mime"),
                        i.getString("name"), i.getLong("size"), i.getLong("taken"), i.getLong("modified"),
                        i.getString("path"), i.getBoolean("verified"),
                    )
                },
            )
        }
    }

    companion object {
        private const val MAX_AGE = 24 * 60 * 60 * 1000L

        fun authority(context: Context) = "${context.packageName}.nascondi"

        fun sha256(input: InputStream): String {
            val digest = MessageDigest.getInstance("SHA-256")
            val buffer = ByteArray(256 * 1024)
            while (true) {
                val n = input.read(buffer)
                if (n < 0) break
                digest.update(buffer, 0, n)
            }
            return digest.digest().joinToString("") { "%02x".format(it) }
        }
    }
}
