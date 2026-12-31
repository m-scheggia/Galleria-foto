package it.locale.galleria.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.core.graphics.scale
import java.io.File
import java.io.OutputStream
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

enum class StickerStyle(val label: String) {
    Outline("Contorno"),
    Plain("Semplice"),
    Comic("Fumetto"),
}

/** Crea sticker nel formato usato dalle app di messaggistica: WebP trasparente 512 × 512. */
object StickerMaker {
    const val SIZE = 512
    private const val OUTLINE = 13
    private const val INK = 4

    fun render(cut: Bitmap, style: StickerStyle): Bitmap {
        val margin = when (style) {
            StickerStyle.Plain -> 8
            StickerStyle.Outline -> OUTLINE + 8
            StickerStyle.Comic -> OUTLINE + INK + 8
        }
        val room = SIZE - margin * 2
        val k = room / max(cut.width, cut.height).toFloat()
        val w = (cut.width * k).roundToInt().coerceAtLeast(1)
        val h = (cut.height * k).roundToInt().coerceAtLeast(1)
        var subject = shrink(cut, w, h)
        if (style == StickerStyle.Comic) subject = comic(subject)

        val out = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val x = (SIZE - w) / 2f
        val y = (SIZE - h) / 2f
        fun border(radius: Int, color: Int) = canvas.drawBitmap(
            SubjectCutter.silhouette(subject, radius), x - radius, y - radius, Paint().apply { this.color = color },
        )
        when (style) {
            StickerStyle.Plain -> Unit
            StickerStyle.Outline -> border(OUTLINE, Color.WHITE)
            StickerStyle.Comic -> {
                border(OUTLINE + INK, Color.WHITE)
                border(INK, Color.BLACK)
            }
        }
        canvas.drawBitmap(subject, x, y, null)
        return out
    }

    /** Riduce a metà per volta: un salto unico salterebbe pixel e renderebbe i bordi seghettati. */
    private fun shrink(source: Bitmap, w: Int, h: Int): Bitmap {
        var b = source
        while (b.width > w * 2 && b.height > h * 2) b = b.scale(b.width / 2, b.height / 2)
        return b.scale(w, h)
    }

    /** Effetto fumetto: colori vivaci a fasce piatte e linee scure sui bordi interni. */
    private fun comic(source: Bitmap): Bitmap {
        val w = source.width
        val h = source.height
        val px = IntArray(w * h)
        source.getPixels(px, 0, w, 0, 0, w, h)
        val luma = FloatArray(w * h) {
            val c = px[it]
            0.299f * Color.red(c) + 0.587f * Color.green(c) + 0.114f * Color.blue(c)
        }
        val out = IntArray(w * h)
        for (y in 0 until h) for (x in 0 until w) {
            val i = y * w + x
            val a = Color.alpha(px[i])
            if (a == 0) continue
            val l = luma[i]
            // Fasce di luminosità: il colore resta riconoscibile, le sfumature diventano piatte.
            val band = ((l / 255f * LEVELS).roundToInt() / LEVELS.toFloat()) * 255f
            val gain = if (l > 1f) band / l else 1f
            fun channel(v: Int): Float = ((l + (v - l) * SATURATION) * gain + 6f)
            var ink = 0f
            val inside = x in 1 until w - 1 && y in 1 until h - 1 &&
                Color.alpha(px[i - 1]) > 200 && Color.alpha(px[i + 1]) > 200 &&
                Color.alpha(px[i - w]) > 200 && Color.alpha(px[i + w]) > 200
            if (inside) {
                val edge = abs(luma[i + 1] - luma[i - 1]) + abs(luma[i + w] - luma[i - w])
                ink = ((edge - 34f) / 60f).coerceIn(0f, 0.85f)
            }
            fun mix(v: Int) = (channel(v) * (1f - ink)).roundToInt().coerceIn(0, 255)
            out[i] = Color.argb(a, mix(Color.red(px[i])), mix(Color.green(px[i])), mix(Color.blue(px[i])))
        }
        return Bitmap.createBitmap(out, w, h, Bitmap.Config.ARGB_8888)
    }

    private const val LEVELS = 6
    private const val SATURATION = 1.45f
}

/** Formato e destinazione di un ritaglio. */
enum class CutoutFile(val ext: String, val mime: String, val suffix: String, val folder: String) {
    Png("png", "image/png", "ritaglio", "Pictures/Ritagli/"),
    Sticker("webp", "image/webp", "sticker", "Pictures/Sticker/");

    fun write(bitmap: Bitmap, out: OutputStream) {
        val ok = when (this) {
            Png -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            Sticker -> bitmap.compress(Bitmap.CompressFormat.WEBP_LOSSY, 92, out)
        }
        check(ok) { "Compressione non riuscita" }
    }

    /** Salva nella libreria, con la data di adesso: compare subito in cima e nel suo album. */
    fun save(context: Context, bitmap: Bitmap, originalName: String): Uri = MediaSaver.save(
        context = context,
        video = false,
        name = MediaSaver.editedName(originalName, ext, suffix),
        mime = mime,
        originalPath = folder,
        dateTaken = System.currentTimeMillis(),
    ) { write(bitmap, it) }

    /** File temporaneo leggibile da un'altra app, per copiare o condividere senza riempire la libreria. */
    fun temporary(context: Context, bitmap: Bitmap): Uri {
        val dir = File(context.cacheDir, "ritagli").apply { mkdirs() }
        // Gli ultimi restano: uno può essere ancora negli appunti o in uso nell'app che lo ha ricevuto.
        dir.listFiles().orEmpty().sortedByDescending { it.lastModified() }.drop(KEEP).forEach { it.delete() }
        val file = File(dir, "$suffix-${System.currentTimeMillis()}.$ext")
        file.outputStream().use { write(bitmap, it) }
        return FileProvider.getUriForFile(context, "${context.packageName}.file", file)
    }

    private companion object {
        const val KEEP = 8
    }
}
