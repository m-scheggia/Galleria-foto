package it.locale.galleria.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorSpace
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import com.google.android.gms.common.moduleinstall.InstallStatusListener
import com.google.android.gms.common.moduleinstall.ModuleInstall
import com.google.android.gms.common.moduleinstall.ModuleInstallRequest
import com.google.android.gms.common.moduleinstall.ModuleInstallStatusUpdate.InstallState
import com.google.android.gms.tasks.Task
import com.google.mlkit.common.MlKitException
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.segmentation.subject.SubjectSegmentation
import com.google.mlkit.vision.segmentation.subject.SubjectSegmenterOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.nio.ByteBuffer
import java.nio.FloatBuffer
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** Un soggetto trovato nell'immagine: maschera di trasparenza e posizione, nei pixel di [CutoutFrame.work]. */
class CutoutSubject(val left: Int, val top: Int, val mask: Bitmap, private val alpha: ByteArray, val area: Int) {
    val right: Int get() = left + mask.width
    val bottom: Int get() = top + mask.height

    private fun covers(x: Int, y: Int): Boolean {
        val mx = x - left
        val my = y - top
        return mx in 0 until mask.width && my in 0 until mask.height &&
            (alpha[my * mask.width + mx].toInt() and 0xFF) > 127
    }

    /** Distanza approssimata del punto dal soggetto: 0 se è sopra, null se è oltre [radius]. */
    fun distanceTo(x: Int, y: Int, radius: Int): Float? {
        if (covers(x, y)) return 0f
        for (ring in 1..4) {
            val r = radius * ring / 4f
            for (a in 0 until 16) {
                val angle = a * Math.PI / 8
                if (covers((x + r * Math.cos(angle)).roundToInt(), (y + r * Math.sin(angle)).roundToInt())) return r
            }
        }
        return null
    }
}

/** L'immagine su cui si lavora: una foto (riletta a piena risoluzione solo per salvare) o il fotogramma di un video. */
class CutoutFrame(
    val work: Bitmap,
    val fullWidth: Int,
    val fullHeight: Int,
    /** Porzione dell'immagine alla massima risoluzione, in pixel [fullWidth] × [fullHeight]. */
    val crop: suspend (Rect) -> Bitmap,
)

/** Motivo, già in italiano, per cui lo scontorno non è disponibile. */
class CutoutUnavailable(message: String) : Exception(message)

/**
 * Trova e ritaglia i soggetti (persone, animali, oggetti) con ML Kit.
 *
 * L'analisi avviene sul telefono e nessuna immagine viene inviata. Il modello però non sta nell'APK:
 * lo fornisce Google Play Services, che lo scarica una volta sola al primo utilizzo
 * (l'app resta senza permesso di rete).
 */
class SubjectCutter(private val context: Context) {

    private val segmenter by lazy {
        SubjectSegmentation.getClient(
            SubjectSegmenterOptions.Builder()
                .enableMultipleSubjects(
                    SubjectSegmenterOptions.SubjectResultOptions.Builder().enableConfidenceMask().build(),
                )
                .build(),
        )
    }
    private var modelReady = false

    // ---------------------------------------------------------------- Immagini

    suspend fun photoFrame(item: MediaItem): CutoutFrame = withContext(Dispatchers.IO) {
        var fullW = 0
        var fullH = 0
        val work = decode(item) { w, h ->
            val k = min(1f, MAX_EXPORT / max(w, h).toFloat())
            fullW = (w * k).roundToInt().coerceAtLeast(1)
            fullH = (h * k).roundToInt().coerceAtLeast(1)
            workSize(w, h) to null
        }
        CutoutFrame(work, fullW, fullH) { rect ->
            withContext(Dispatchers.IO) { decode(item) { _, _ -> (fullW to fullH) to rect } }
        }
    }

    suspend fun videoFrame(frame: Bitmap): CutoutFrame = withContext(Dispatchers.Default) {
        val (w, h) = workSize(frame.width, frame.height)
        CutoutFrame(Bitmap.createScaledBitmap(frame, w, h, true), frame.width, frame.height) { rect ->
            withContext(Dispatchers.Default) {
                Bitmap.createBitmap(frame, rect.left, rect.top, rect.width(), rect.height())
            }
        }
    }

    /** ImageDecoder applica già l'orientamento EXIF, quindi le coordinate coincidono con ciò che si vede. */
    private fun decode(item: MediaItem, spec: (Int, Int) -> Pair<Pair<Int, Int>, Rect?>): Bitmap =
        ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, item.uri)) { decoder, info, _ ->
            val (size, crop) = spec(info.size.width, info.size.height)
            decoder.setTargetSize(size.first, size.second)
            crop?.let { decoder.crop = it }
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            decoder.setTargetColorSpace(ColorSpace.get(ColorSpace.Named.SRGB))
        }

    /** Il modello rende al meglio con almeno 512 px per lato; oltre [MAX_WORK] costerebbe solo tempo e memoria. */
    private fun workSize(w: Int, h: Int): Pair<Int, Int> {
        val enlarge = max(1f, MIN_WORK / min(w, h).toFloat())
        val k = min(enlarge, MAX_WORK / max(w, h).toFloat())
        return (w * k).roundToInt().coerceAtLeast(1) to (h * k).roundToInt().coerceAtLeast(1)
    }

    // ---------------------------------------------------------------- Modello

    /** Si assicura che il modello ci sia; se va scaricato riporta l'avanzamento (0..1, negativo se ignoto). */
    private suspend fun ensureModel(onDownload: (Float) -> Unit) {
        if (modelReady) return
        val client = ModuleInstall.getClient(context)
        try {
            if (!client.areModulesAvailable(segmenter).await().areModulesAvailable()) {
                onDownload(-1f)
                download(onDownload)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: CutoutUnavailable) {
            throw e
        } catch (_: Exception) {
            throw CutoutUnavailable("Lo scontorno richiede Google Play Services aggiornato")
        }
        modelReady = true
    }

    private suspend fun download(onDownload: (Float) -> Unit) {
        val client = ModuleInstall.getClient(context)
        val done = CompletableDeferred<Boolean>()
        var lastActivity = System.nanoTime()
        val listener = InstallStatusListener { update ->
            lastActivity = System.nanoTime()
            update.progressInfo?.let {
                if (it.totalBytesToDownload > 0 && it.bytesDownloaded > 0) onDownload(it.bytesDownloaded.toFloat() / it.totalBytesToDownload)
            }
            when (update.installState) {
                InstallState.STATE_COMPLETED -> done.complete(true)
                InstallState.STATE_FAILED, InstallState.STATE_CANCELED -> done.complete(false)
            }
        }
        try {
            val request = ModuleInstallRequest.newBuilder().addApi(segmenter).setListener(listener).build()
            if (client.installModules(request).await().areModulesAlreadyInstalled()) return
            // Senza rete Play Services resta in attesa all'infinito: se non succede nulla ci si arrende.
            var ok: Boolean? = null
            while (ok == null && System.nanoTime() - lastActivity < DOWNLOAD_STALL_NS) {
                ok = withTimeoutOrNull(1000) { done.await() }
            }
            if (ok != true && !client.areModulesAvailable(segmenter).await().areModulesAvailable()) {
                throw CutoutUnavailable("Serve internet solo la prima volta, per scaricare il modello di scontorno")
            }
        } finally {
            client.unregisterListener(listener)
        }
    }

    suspend fun findSubjects(frame: CutoutFrame, onDownload: (Float) -> Unit): List<CutoutSubject> {
        ensureModel(onDownload)
        val image = InputImage.fromBitmap(frame.work, 0)
        var attempt = 0
        while (true) {
            try {
                val result = segmenter.process(image).await()
                return withContext(Dispatchers.Default) {
                    val minArea = frame.work.width * frame.work.height * MIN_AREA
                    result.subjects.mapNotNull { s ->
                        s.confidenceMask?.let { toSubject(it, s.startX, s.startY, s.width, s.height) }
                    }.filter { it.area >= minArea }
                }
            } catch (e: MlKitException) {
                // Appena scaricato, il modello può impiegare qualche istante a diventare utilizzabile.
                if (e.errorCode != MlKitException.UNAVAILABLE) throw e
                if (++attempt >= 10) throw CutoutUnavailable("Il modello di scontorno non è ancora pronto, riprova tra poco")
                delay(700)
            }
        }
    }

    /** Converte la confidenza del modello in trasparenza, ritagliando i margini vuoti. */
    private fun toSubject(buffer: FloatBuffer, startX: Int, startY: Int, w: Int, h: Int): CutoutSubject? {
        val values = FloatArray(w * h)
        buffer.rewind()
        buffer.get(values)
        // La maschera nasce più piccola dell'immagine: senza levigarla i bordi avrebbero i gradini.
        repeat(2) { smooth(values, w, h) }
        val alpha = ByteArray(w * h)
        var minX = w
        var minY = h
        var maxX = -1
        var maxY = -1
        var area = 0
        for (y in 0 until h) for (x in 0 until w) {
            // La curva elimina l'alone incerto dello sfondo ma lascia morbidi capelli e pelo.
            val a = ((values[y * w + x] - EDGE_LOW) / (EDGE_HIGH - EDGE_LOW)).coerceIn(0f, 1f)
            if (a <= 0.02f) continue
            alpha[y * w + x] = (a * 255).roundToInt().toByte()
            if (a > 0.5f) area++
            if (x < minX) minX = x
            if (x > maxX) maxX = x
            if (y < minY) minY = y
            if (y > maxY) maxY = y
        }
        if (area == 0) return null
        val cw = maxX - minX + 1
        val ch = maxY - minY + 1
        val trimmed = ByteArray(cw * ch)
        for (y in 0 until ch) alpha.copyInto(trimmed, y * cw, (minY + y) * w + minX, (minY + y) * w + minX + cw)
        return CutoutSubject(startX + minX, startY + minY, alphaBitmap(trimmed, cw, ch), trimmed, area)
    }

    /** Media mobile in orizzontale e verticale; ai margini ripete l'ultimo valore, così chi tocca il bordo non sfuma. */
    private fun smooth(values: FloatArray, w: Int, h: Int) {
        val line = FloatArray(max(w, h))
        fun pass(start: Int, step: Int, n: Int) {
            for (i in 0 until n) line[i] = values[start + i * step]
            var sum = 0f
            for (i in -SMOOTH..SMOOTH) sum += line[i.coerceIn(0, n - 1)]
            for (i in 0 until n) {
                values[start + i * step] = sum / (SMOOTH * 2 + 1)
                sum += line[min(i + SMOOTH + 1, n - 1)] - line[max(i - SMOOTH, 0)]
            }
        }
        for (y in 0 until h) pass(y * w, 1, w)
        for (x in 0 until w) pass(x, w, h)
    }

    private fun alphaBitmap(alpha: ByteArray, w: Int, h: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ALPHA_8)
        // Le righe di un bitmap ALPHA_8 possono essere più lunghe della sua larghezza.
        val stride = bitmap.rowBytes
        val rows = ByteArray(stride * h)
        for (y in 0 until h) alpha.copyInto(rows, y * stride, y * w, y * w + w)
        bitmap.copyPixelsFromBuffer(ByteBuffer.wrap(rows))
        return bitmap
    }

    // ---------------------------------------------------------------- Ritaglio

    /** Ritaglio pronto per lo schermo, alla risoluzione di lavoro. */
    suspend fun preview(frame: CutoutFrame, subjects: List<CutoutSubject>): Bitmap = withContext(Dispatchers.Default) {
        val b = bounds(subjects)
        cut(frame.work, 0, 0, b, 1f, 1f, subjects)
    }

    /** Ritaglio alla risoluzione originale (fino a [MAX_EXPORT] px per lato). */
    suspend fun full(frame: CutoutFrame, subjects: List<CutoutSubject>): Bitmap {
        val b = bounds(subjects)
        val sx = frame.fullWidth.toFloat() / frame.work.width
        val sy = frame.fullHeight.toFloat() / frame.work.height
        val rect = Rect(
            floor(b.left * sx).toInt().coerceIn(0, frame.fullWidth - 1),
            floor(b.top * sy).toInt().coerceIn(0, frame.fullHeight - 1),
            ceil(b.right * sx).toInt().coerceAtMost(frame.fullWidth),
            ceil(b.bottom * sy).toInt().coerceAtMost(frame.fullHeight),
        )
        val source = frame.crop(rect)
        return withContext(Dispatchers.Default) { cut(source, rect.left, rect.top, rect, sx, sy, subjects) }
    }

    /** Porzione [area] di [source] (che inizia in [left],[top]) con le maschere, ingrandite di [sx],[sy]. */
    private fun cut(
        source: Bitmap,
        left: Int,
        top: Int,
        area: Rect,
        sx: Float,
        sy: Float,
        subjects: List<CutoutSubject>,
    ): Bitmap {
        val out = Bitmap.createBitmap(area.width(), area.height(), Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
        for (s in subjects) {
            val m = Matrix().apply {
                setScale(sx, sy)
                postTranslate(s.left * sx - area.left, s.top * sy - area.top)
            }
            canvas.drawBitmap(s.mask, m, paint)
        }
        paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        canvas.drawBitmap(source, (left - area.left).toFloat(), (top - area.top).toFloat(), paint)
        return out
    }

    companion object {
        private const val MIN_WORK = 512f
        private const val MAX_WORK = 1600f
        private const val MAX_EXPORT = 4096f
        private const val MIN_AREA = 0.0015f
        private const val SMOOTH = 3
        private const val EDGE_LOW = 0.35f
        private const val EDGE_HIGH = 0.75f
        private const val DOWNLOAD_STALL_NS = 25_000_000_000L

        fun bounds(subjects: List<CutoutSubject>) = Rect(
            subjects.minOf { it.left }, subjects.minOf { it.top }, subjects.maxOf { it.right }, subjects.maxOf { it.bottom },
        )

        /** Sagoma del ritaglio allargata di [radius] pixel su ogni lato (il bitmap cresce di 2×[radius]). */
        fun silhouette(cut: Bitmap, radius: Int): Bitmap {
            val alpha = cut.extractAlpha()
            val out = Bitmap.createBitmap(cut.width + radius * 2, cut.height + radius * 2, Bitmap.Config.ALPHA_8)
            val canvas = Canvas(out)
            val paint = Paint()
            val steps = (radius * 3).coerceIn(16, 48)
            for (i in 0 until steps) {
                val a = i * 2 * Math.PI / steps
                canvas.drawBitmap(
                    alpha,
                    radius + (radius * Math.cos(a)).toFloat(),
                    radius + (radius * Math.sin(a)).toFloat(),
                    paint,
                )
            }
            canvas.drawBitmap(alpha, radius.toFloat(), radius.toFloat(), paint)
            alpha.recycle()
            return out
        }
    }
}

internal suspend fun <T> Task<T>.await(): T = suspendCancellableCoroutine { cont ->
    val direct = java.util.concurrent.Executor { it.run() }
    addOnSuccessListener(direct) { cont.resume(it) }
    addOnFailureListener(direct) { cont.resumeWithException(it) }
    addOnCanceledListener(direct) { cont.cancel() }
}
