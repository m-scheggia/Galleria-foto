package it.locale.galleria.ui.editor.photo

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BrightnessMedium
import androidx.compose.material.icons.rounded.Colorize
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.Exposure
import androidx.compose.material.icons.rounded.InvertColors
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Vignette
import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.vector.ImageVector
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin

/** Regolazioni disponibili: valori da -1 a 1 (0 = invariato). */
enum class AdjustKind(val label: String, val icon: ImageVector) {
    Exposure("Esposizione", Icons.Rounded.Exposure),
    Brightness("Luminosità", Icons.Rounded.BrightnessMedium),
    Contrast("Contrasto", Icons.Rounded.Contrast),
    Saturation("Saturazione", Icons.Rounded.InvertColors),
    Warmth("Calore", Icons.Rounded.Thermostat),
    Tint("Tinta", Icons.Rounded.Colorize),
    Vignette("Vignettatura", Icons.Rounded.Vignette),
}

/** Filtri predefiniti, ognuno descritto da una matrice di colore. */
enum class PhotoFilter(val label: String) {
    Original("Originale"),
    Vivid("Vivido"),
    Summer("Estate"),
    Winter("Inverno"),
    Vintage("Vintage"),
    Pastel("Pastello"),
    Cinema("Cinema"),
    Dramatic("Drammatico"),
    Sepia("Seppia"),
    Mono("B/N"),
    Noir("Noir"),
    ;

    fun matrix(): ColorMatrix = when (this) {
        Original -> ColorMatrix()
        Vivid -> saturation(1.4f).then(contrast(1.12f))
        Summer -> channels(1.08f, 1.02f, 0.9f, 10f, 4f, -8f).then(saturation(1.15f))
        Winter -> channels(0.92f, 1.0f, 1.1f, -6f, 0f, 12f).then(saturation(0.9f))
        Vintage -> saturation(0.7f).then(channels(1.0f, 0.95f, 0.82f, 24f, 16f, 10f)).then(contrast(0.9f))
        Pastel -> saturation(0.75f).then(contrast(0.82f)).then(offset(18f))
        Cinema -> channels(1.06f, 1.0f, 0.94f, -4f, 2f, 14f).then(contrast(1.18f)).then(saturation(0.9f))
        Dramatic -> contrast(1.35f).then(saturation(0.8f)).then(scale(0.92f))
        Sepia -> ColorMatrix(
            floatArrayOf(
                0.393f, 0.769f, 0.189f, 0f, 0f,
                0.349f, 0.686f, 0.168f, 0f, 0f,
                0.272f, 0.534f, 0.131f, 0f, 0f,
                0f, 0f, 0f, 1f, 0f,
            ),
        )
        Mono -> saturation(0f).then(contrast(1.05f))
        Noir -> saturation(0f).then(contrast(1.45f)).then(scale(0.95f))
    }
}

/** Proporzioni del ritaglio. ratio = larghezza / altezza; 0 = libero, -1 = come l'originale. */
@Immutable
data class AspectOption(val label: String, val w: Int, val h: Int) {
    val isFree get() = w == 0
    val isOriginal get() = w < 0
    fun ratio(baseAspect: Float): Float = when {
        isFree -> 0f
        isOriginal -> baseAspect
        else -> w.toFloat() / h
    }
    fun rotated(): AspectOption = if (w > 0) copy(w = h, h = w, label = "$h:$w") else this

    companion object {
        val Free = AspectOption("Libero", 0, 0)
        val Original = AspectOption("Originale", -1, -1)
        val all = listOf(
            Free,
            Original,
            AspectOption("1:1", 1, 1),
            AspectOption("4:3", 4, 3),
            AspectOption("3:4", 3, 4),
            AspectOption("16:9", 16, 9),
            AspectOption("9:16", 9, 16),
            AspectOption("3:2", 3, 2),
        )
    }
}

enum class StrokeTool { Pen, Highlighter }

/** Tratto a mano libera: punti normalizzati (0..1) sull'immagine sorgente. */
@Immutable
data class Stroke(
    val points: List<Offset>,
    val color: Int,
    /** Spessore in frazione del lato corto della sorgente. */
    val width: Float,
    val tool: StrokeTool,
)

val FullRect = Rect(0f, 0f, 1f, 1f)

/** Stato completo e non distruttivo di una modifica: si riapplica sempre alla foto originale. */
@Immutable
data class PhotoEdit(
    /** Rotazioni di 90° in senso orario. */
    val turns: Int = 0,
    val flip: Boolean = false,
    /** Raddrizzamento fine, in gradi. */
    val straighten: Float = 0f,
    /** Ritaglio normalizzato nello spazio dell'immagine già ruotata. */
    val crop: Rect = FullRect,
    val aspect: AspectOption = AspectOption.Free,
    val adjust: Map<AdjustKind, Float> = emptyMap(),
    val filter: PhotoFilter = PhotoFilter.Original,
    val filterAmount: Float = 1f,
    val strokes: List<Stroke> = emptyList(),
) {
    val isIdentity: Boolean
        get() = turns % 4 == 0 && !flip && straighten == 0f && crop == FullRect &&
            adjust.values.all { it == 0f } && filter == PhotoFilter.Original && strokes.isEmpty()

    val hasColor: Boolean get() = filter != PhotoFilter.Original || adjust.any { it.key != AdjustKind.Vignette && it.value != 0f }

    fun value(kind: AdjustKind) = adjust[kind] ?: 0f
}

// ---------------------------------------------------------------------------------------------
// Geometria
// ---------------------------------------------------------------------------------------------

/** Dimensioni dell'immagine dopo le rotazioni di 90°. */
fun baseSize(sw: Float, sh: Float, turns: Int): Pair<Float, Float> =
    if (turns % 2 != 0) sh to sw else sw to sh

/** Ingrandimento necessario perché l'immagine raddrizzata copra ancora tutto il riquadro. */
fun coverScale(bw: Float, bh: Float, degrees: Float): Float {
    val r = Math.toRadians(abs(degrees).toDouble())
    val ratio = max(bw / bh, bh / bw)
    return (cos(r) + ratio * sin(r)).toFloat()
}

/**
 * Matrice che porta i pixel della bitmap sorgente (sw×sh) nei pixel dell'uscita (outW×outH),
 * dove l'uscita è la regione [crop] dell'immagine ruotata/raddrizzata.
 */
fun geometryMatrix(sw: Float, sh: Float, edit: PhotoEdit, crop: Rect, outW: Float, outH: Float): Matrix {
    val (bw, bh) = baseSize(sw, sh, edit.turns)
    val m = Matrix()
    m.setTranslate(-sw / 2f, -sh / 2f)
    m.postRotate(edit.turns * 90f)
    if (edit.flip) m.postScale(-1f, 1f)
    if (edit.straighten != 0f) {
        val s = coverScale(bw, bh, edit.straighten)
        m.postRotate(edit.straighten)
        m.postScale(s, s)
    }
    m.postTranslate(-(crop.left * bw - bw / 2f), -(crop.top * bh - bh / 2f))
    val cw = (crop.width * bw).coerceAtLeast(1f)
    val ch = (crop.height * bh).coerceAtLeast(1f)
    m.postScale(outW / cw, outH / ch)
    return m
}

/** Ruota un ritaglio normalizzato di 90° in senso orario. */
fun Rect.rotatedCw(): Rect = Rect(1f - bottom, left, 1f - top, right)

fun Rect.flippedH(): Rect = Rect(1f - right, top, 1f - left, bottom)

/** Riquadro più grande, centrato, con le proporzioni richieste (in pixel) dentro l'immagine bw×bh. */
fun centeredCrop(ratio: Float, bw: Float, bh: Float, around: Rect = FullRect): Rect {
    if (ratio <= 0f) return around
    val base = bw / bh
    val (w, h) = if (ratio > base) 1f to base / ratio else ratio / base to 1f
    val cx = around.center.x.coerceIn(w / 2f, 1f - w / 2f)
    val cy = around.center.y.coerceIn(h / 2f, 1f - h / 2f)
    return Rect(cx - w / 2f, cy - h / 2f, cx + w / 2f, cy + h / 2f)
}

// ---------------------------------------------------------------------------------------------
// Colore
// ---------------------------------------------------------------------------------------------

private fun ColorMatrix.then(next: ColorMatrix): ColorMatrix = apply { postConcat(next) }

private fun saturation(s: Float) = ColorMatrix().apply { setSaturation(s) }

private fun scale(k: Float) = ColorMatrix().apply { setScale(k, k, k, 1f) }

private fun offset(v: Float) = channels(1f, 1f, 1f, v, v, v)

private fun contrast(k: Float): ColorMatrix {
    val t = 128f * (1f - k)
    return ColorMatrix(
        floatArrayOf(
            k, 0f, 0f, 0f, t,
            0f, k, 0f, 0f, t,
            0f, 0f, k, 0f, t,
            0f, 0f, 0f, 1f, 0f,
        ),
    )
}

private fun channels(r: Float, g: Float, b: Float, ro: Float, go: Float, bo: Float) = ColorMatrix(
    floatArrayOf(
        r, 0f, 0f, 0f, ro,
        0f, g, 0f, 0f, go,
        0f, 0f, b, 0f, bo,
        0f, 0f, 0f, 1f, 0f,
    ),
)

private fun lerpMatrix(m: ColorMatrix, t: Float): ColorMatrix {
    val id = ColorMatrix().array
    val a = m.array
    return ColorMatrix(FloatArray(20) { id[it] + (a[it] - id[it]) * t })
}

/** Matrice complessiva: prima il filtro (con la sua intensità), poi le regolazioni. */
fun colorMatrix(edit: PhotoEdit): ColorMatrix {
    val cm = lerpMatrix(edit.filter.matrix(), edit.filterAmount)
    val e = edit.value(AdjustKind.Exposure)
    if (e != 0f) cm.postConcat(scale(Math.pow(2.0, e * 1.2).toFloat()))
    val b = edit.value(AdjustKind.Brightness)
    if (b != 0f) cm.postConcat(offset(b * 64f))
    val c = edit.value(AdjustKind.Contrast)
    if (c != 0f) cm.postConcat(contrast(if (c > 0) 1f + c * 0.7f else 1f + c * 0.55f))
    val s = edit.value(AdjustKind.Saturation)
    if (s != 0f) cm.postConcat(saturation(1f + s))
    val w = edit.value(AdjustKind.Warmth)
    if (w != 0f) cm.postConcat(channels(1f + w * 0.12f, 1f + w * 0.02f, 1f - w * 0.14f, w * 10f, 0f, -w * 10f))
    val t = edit.value(AdjustKind.Tint)
    if (t != 0f) cm.postConcat(channels(1f + t * 0.04f, 1f - t * 0.12f, 1f + t * 0.04f, 0f, -t * 8f, 0f))
    return cm
}

// ---------------------------------------------------------------------------------------------
// Disegno (comune ad anteprima ed esportazione)
// ---------------------------------------------------------------------------------------------

/**
 * Disegna la foto modificata nel canvas, dentro il rettangolo (left, top, outW, outH).
 * Usata identica per l'anteprima a schermo e per il salvataggio a piena risoluzione.
 */
fun drawEdited(
    canvas: Canvas,
    src: Bitmap,
    edit: PhotoEdit,
    crop: Rect,
    left: Float,
    top: Float,
    outW: Float,
    outH: Float,
    showColor: Boolean = true,
    showStrokes: Boolean = true,
    colorFilter: ColorMatrixColorFilter? = null,
) {
    val sw = src.width.toFloat()
    val sh = src.height.toFloat()
    val m = geometryMatrix(sw, sh, edit, crop, outW, outH)
    m.postTranslate(left, top)
    canvas.save()
    canvas.clipRect(left, top, left + outW, top + outH)
    val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
    if (showColor && edit.hasColor) paint.colorFilter = colorFilter ?: ColorMatrixColorFilter(colorMatrix(edit))
    canvas.drawBitmap(src, m, paint)

    val v = edit.value(AdjustKind.Vignette)
    if (showColor && v != 0f) {
        val cx = left + outW / 2f
        val cy = top + outH / 2f
        val radius = hypot(outW, outH) / 2f
        val edge = if (v > 0) android.graphics.Color.argb((v * 200).toInt(), 0, 0, 0)
        else android.graphics.Color.argb((-v * 200).toInt(), 255, 255, 255)
        val vp = Paint(Paint.ANTI_ALIAS_FLAG)
        vp.shader = RadialGradient(
            cx, cy, radius,
            intArrayOf(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT, edge),
            floatArrayOf(0f, 0.45f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(left, top, left + outW, top + outH, vp)
    }

    if (showStrokes && edit.strokes.isNotEmpty()) {
        canvas.save()
        canvas.concat(m)
        val minSide = minOf(sw, sh)
        val sp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        for (stroke in edit.strokes) drawStroke(canvas, stroke, sw, sh, minSide, sp)
        canvas.restore()
    }
    canvas.restore()
}

fun drawStroke(canvas: Canvas, stroke: Stroke, sw: Float, sh: Float, minSide: Float, paint: Paint) {
    if (stroke.points.isEmpty()) return
    paint.color = stroke.color
    paint.strokeWidth = stroke.width * minSide
    if (stroke.tool == StrokeTool.Highlighter) {
        paint.alpha = 110
        paint.strokeCap = Paint.Cap.SQUARE
    } else {
        paint.strokeCap = Paint.Cap.ROUND
    }
    val path = Path()
    val first = stroke.points.first()
    path.moveTo(first.x * sw, first.y * sh)
    if (stroke.points.size == 1) {
        path.lineTo(first.x * sw + 0.1f, first.y * sh)
    } else {
        // Curve quadratiche tra i punti medi: tratto morbido anche con pochi campioni.
        for (i in 1 until stroke.points.size) {
            val p0 = stroke.points[i - 1]
            val p1 = stroke.points[i]
            path.quadTo(p0.x * sw, p0.y * sh, (p0.x + p1.x) / 2f * sw, (p0.y + p1.y) / 2f * sh)
        }
        val last = stroke.points.last()
        path.lineTo(last.x * sw, last.y * sh)
    }
    canvas.drawPath(path, paint)
}
