package it.locale.galleria.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ColorSpace
import android.graphics.ImageDecoder
import android.graphics.Rect
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.TextRange
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Una riga di testo nell'immagine, anche inclinata: parte da [origin], corre lungo [along] ed è
 * alta [across] (in pixel di [TextPage]). [edges] contiene, per ogni carattere, dove inizia e dove
 * finisce lungo la riga (0..1). [start] è la posizione del primo carattere in [TextPage.text].
 */
class TextLine(
    val start: Int,
    val text: String,
    private val origin: Offset,
    private val along: Offset,
    private val across: Offset,
    private val edges: FloatArray,
) {
    val end: Int get() = start + text.length
    val length: Float get() = along.getDistance()
    val height: Float get() = across.getDistance()
    val degrees: Float get() = Math.toDegrees(atan2(along.y, along.x).toDouble()).toFloat()

    /** Punto dell'immagine a [u] lungo la riga e [v] dall'alto in basso (0..1). */
    fun point(u: Float, v: Float): Offset = origin + along * u + across * v

    private fun local(p: Offset): Offset {
        val d = p - origin
        val det = along.x * across.y - along.y * across.x
        return Offset((d.x * across.y - d.y * across.x) / det, (along.x * d.y - along.y * d.x) / det)
    }

    fun leftOf(offset: Int): Float = edges[(offset - start).coerceIn(0, text.length - 1) * 2]
    fun rightOf(offset: Int): Float = edges[(offset - start).coerceIn(0, text.length - 1) * 2 + 1]

    /** Distanza dal riquadro della riga; [sideways] pesa meno lo scarto di lato, così un dito oltre la fine resta sulla sua riga. */
    fun distanceTo(p: Offset, sideways: Float = 1f): Float {
        val l = local(p)
        val du = max(0f, max(-l.x, l.x - 1f)) * length * sideways
        val dv = max(0f, max(-l.y, l.y - 1f)) * height
        return hypot(du, dv)
    }

    /** Carattere sotto il punto (o il più vicino). */
    fun charAt(p: Offset): Int {
        val u = local(p).x
        val i = text.indices.firstOrNull { u < edges[it * 2 + 1] } ?: text.lastIndex
        return start + i
    }

    /** Posizione del cursore più vicina al punto, tra un carattere e l'altro. */
    fun caretAt(p: Offset): Int {
        val u = local(p).x
        val i = text.indices.firstOrNull { u < (edges[it * 2] + edges[it * 2 + 1]) / 2f } ?: text.length
        return start + i
    }
}

/** Tutto il testo trovato in un'immagine di [width] × [height] pixel. */
class TextPage(val width: Int, val height: Int, val lines: List<TextLine>) {
    val text: String = lines.joinToString("\n") { it.text }

    /** C'è abbastanza testo da proporre la selezione senza che nessuno l'abbia chiesta. */
    val isNotable: Boolean = text.count { it.isLetterOrDigit() } >= 3

    /** Riga sotto il punto, con un po' di tolleranza per il dito. */
    fun lineAt(p: Offset): TextLine? {
        val slack = min(width, height) * 0.012f
        return lines.map { it to it.distanceTo(p) }
            .filter { (line, d) -> d <= max(line.height * 0.35f, slack) }
            .minByOrNull { it.second }?.first
    }

    private fun nearest(p: Offset): TextLine? = lines.minByOrNull { it.distanceTo(p, sideways = 0.25f) }

    fun caretAt(p: Offset): Int = nearest(p)?.caretAt(p) ?: 0

    /** Parola più vicina al punto, senza la punteggiatura attorno. */
    fun wordAt(p: Offset): TextRange? {
        val line = nearest(p) ?: return null
        val at = line.charAt(p) - line.start
        val t = line.text
        var a = at
        var b = at + 1
        while (a > 0 && !t[a - 1].isWhitespace()) a--
        while (b < t.length && !t[b].isWhitespace()) b++
        var x = a
        var y = b
        while (x < y && !t[x].isLetterOrDigit()) x++
        while (y > x && !t[y - 1].isLetterOrDigit()) y--
        return if (x < y) TextRange(line.start + x, line.start + y) else TextRange(line.start + a, line.start + b)
    }

    fun lineOf(offset: Int): TextLine? = lines.firstOrNull { offset < it.end } ?: lines.lastOrNull()

    /** Le righe toccate dalla selezione, ognuna con l'inizio e la fine da evidenziare (0..1). */
    fun spans(range: TextRange): List<Triple<TextLine, Float, Float>> = lines.mapNotNull { line ->
        val a = max(range.min, line.start)
        val b = min(range.max, line.end)
        if (a < b) Triple(line, line.leftOf(a), line.rightOf(b - 1)) else null
    }
}

/**
 * Legge il testo nelle foto e nei fotogrammi dei video con ML Kit.
 * Il modello (alfabeto latino) è incluso nell'APK: funziona senza rete e nessuna immagine lascia il telefono.
 */
class TextReader(private val context: Context) {

    private val recognizer by lazy { TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS) }

    /** Una lettura alla volta: chi chiede la stessa foto mentre la si legge trova il risultato già pronto. */
    private val mutex = Mutex()

    private data class Key(val id: Long, val modified: Long)

    private val cache = object : LinkedHashMap<Key, TextPage>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Key, TextPage>) = size > CACHED_PAGES
    }

    suspend fun photo(item: MediaItem): TextPage = mutex.withLock {
        val key = Key(item.id, item.dateModified)
        cache[key]?.let { return@withLock it }
        read(withContext(Dispatchers.IO) { decode(item) }).also { cache[key] = it }
    }

    suspend fun frame(bitmap: Bitmap): TextPage = mutex.withLock { read(bitmap) }

    private suspend fun read(bitmap: Bitmap): TextPage {
        // Il bitmap non va riciclato a mano: se la lettura viene annullata il modello potrebbe ancora usarlo.
        val result = recognizer.process(InputImage.fromBitmap(bitmap, 0)).await()
        return withContext(Dispatchers.Default) { layout(result, bitmap.width, bitmap.height) }
    }

    /** ImageDecoder applica già l'orientamento EXIF, quindi le coordinate coincidono con ciò che si vede. */
    private fun decode(item: MediaItem): Bitmap =
        ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, item.uri)) { decoder, info, _ ->
            val w = info.size.width
            val h = info.size.height
            // Limite sull'area e non sul lato: uno screenshot lungo rimpicciolito sul lato diventerebbe illeggibile.
            val fit = sqrt(MAX_PIXELS / (w.toFloat() * h))
            val enlarge = max(1f, MIN_SIDE / max(w, h)).coerceAtMost(2f)
            val k = min(fit, enlarge)
            decoder.setTargetSize(
                (w * k).roundToInt().coerceAtLeast(MIN_INPUT),
                (h * k).roundToInt().coerceAtLeast(MIN_INPUT),
            )
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            decoder.setTargetColorSpace(ColorSpace.get(ColorSpace.Named.SRGB))
        }

    private fun layout(result: Text, width: Int, height: Int): TextPage {
        val lines = ArrayList<TextLine>()
        var start = 0
        for (block in readingOrder(result.textBlocks.filter { it.boundingBox != null })) for (line in block.lines) {
            if (line.confidence < MIN_CONFIDENCE || line.text.none { it.isLetterOrDigit() }) continue
            val built = toLine(line, start) ?: continue
            lines += built
            start = built.end + 1 // l'a capo che separa le righe
        }
        return TextPage(width, height, lines)
    }

    /**
     * Il modello non garantisce l'ordine di lettura: trascinando si prenderebbe testo lontano.
     * Si divide la pagina dove c'è una fascia vuota, prima in sezioni (dall'alto) e poi in colonne (da sinistra).
     */
    private fun readingOrder(blocks: List<Text.TextBlock>): List<Text.TextBlock> {
        if (blocks.size < 2) return blocks
        val groups = split(blocks, { it.top }, { it.bottom }) ?: split(blocks, { it.left }, { it.right })
        return groups?.flatMap(::readingOrder)
            ?: blocks.sortedWith(compareBy({ it.boundingBox!!.top }, { it.boundingBox!!.left }))
    }

    private fun split(
        blocks: List<Text.TextBlock>,
        from: (Rect) -> Int,
        to: (Rect) -> Int,
    ): List<List<Text.TextBlock>>? {
        val groups = ArrayList<MutableList<Text.TextBlock>>()
        var reach = 0
        for (block in blocks.sortedBy { from(it.boundingBox!!) }) {
            val box = block.boundingBox!!
            // I riquadri possono sfiorarsi: si tollera un quarto dell'altezza di una riga.
            val slack = box.height() / block.lines.size.coerceAtLeast(1) / 4
            if (groups.isEmpty() || from(box) + slack >= reach) groups += mutableListOf(block) else groups.last() += block
            reach = if (groups.last().size == 1) to(box) else max(reach, to(box))
        }
        return groups.takeIf { it.size > 1 }
    }

    private fun toLine(line: Text.Line, start: Int): TextLine? {
        val quad = line.cornerPoints?.takeIf { it.size == 4 }?.map { Offset(it.x.toFloat(), it.y.toFloat()) } ?: return null
        // Pezzi di testo col loro centro e gli angoli: simboli, o parole intere se il modello non li separa.
        val words = line.elements.map { e ->
            val symbols = e.symbols.mapNotNull { s -> s.cornerPoints?.let { s.text to it } }
            if (symbols.isNotEmpty() && symbols.joinToString("") { it.first } == e.text) symbols
            else listOf(e.text to (e.cornerPoints ?: return null))
        }.map { parts -> parts.map { (t, c) -> t to c.map { Offset(it.x.toFloat(), it.y.toFloat()) } } }
        val all = words.flatten()
        if (all.isEmpty()) return null

        // Il primo angolo deve essere quello d'inizio lettura, anche per il testo ruotato.
        fun center(c: List<Offset>) = c.reduce(Offset::plus) / c.size.toFloat()
        val reading = center(all.last().second) - center(all.first().second)
        val first = if (reading.getDistance() < 1f) 0 else (0..3).maxBy { i ->
            val side = quad[(i + 1) % 4] - quad[i]
            (side.x * reading.x + side.y * reading.y) / side.getDistance().coerceAtLeast(1f)
        }
        var origin = quad[first]
        var along = quad[(first + 1) % 4] - origin
        val across = quad[(first + 3) % 4] - origin
        if (abs(along.x * across.y - along.y * across.x) < 1f || along.getDistanceSquared() < 1f) return null
        fun position(p: Offset) = (p - origin).let { (it.x * along.x + it.y * along.y) / along.getDistanceSquared() }

        // Il riquadro della riga a volte taglia la prima o l'ultima lettera: lo si allarga fino ai suoi caratteri.
        val reach = all.flatMap { it.second }.map(::position)
        val room = across.getDistance() / along.getDistance()
        val from = reach.min().coerceIn(-room, 0f)
        val to = reach.max().coerceIn(1f, 1f + room)
        origin += along * from
        along *= to - from

        val text = StringBuilder()
        val edges = ArrayList<Float>()
        for ((n, word) in words.withIndex()) {
            for ((i, part) in word.withIndex()) {
                val (t, corners) = part
                val us = corners.map(::position)
                val previous = edges.lastOrNull() ?: 0f
                val a = us.min().coerceIn(previous, max(1f, previous))
                val b = us.max().coerceIn(a, max(1f, a))
                if (n > 0 && i == 0) {
                    text.append(' ')
                    edges += previous
                    edges += a
                }
                for (c in t.indices) {
                    edges += a + (b - a) * c / t.length
                    edges += a + (b - a) * (c + 1) / t.length
                }
                text.append(t)
            }
        }
        return TextLine(start, text.toString(), origin, along, across, edges.toFloatArray())
    }

    private companion object {
        const val MAX_PIXELS = 9_000_000f
        const val MIN_SIDE = 1200f
        const val MIN_INPUT = 32
        const val MIN_CONFIDENCE = 0.4f
        const val CACHED_PAGES = 24
    }
}
