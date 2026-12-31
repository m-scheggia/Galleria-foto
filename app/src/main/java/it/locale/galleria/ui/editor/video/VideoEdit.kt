package it.locale.galleria.ui.editor.video

import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import it.locale.galleria.ui.Haptics

/** Durata minima di una clip dopo un taglio o un ritaglio. */
const val MIN_CLIP_MS = 300L

/** Porzione del video sorgente mantenuta nel risultato. */
@Immutable
data class Clip(val id: Int, val start: Long, val end: Long) {
    val length: Long get() = end - start
}

/**
 * Montaggio non distruttivo: sequenza ordinata di porzioni del video originale.
 * Tagliare nel mezzo = dividere una clip in due ed eliminarne una parte.
 */
@Immutable
data class VideoEdit(
    val clips: List<Clip>,
    val muted: Boolean = false,
    val turns: Int = 0,
) {
    val duration: Long = clips.sumOf { it.length }

    fun outStart(index: Int): Long {
        var t = 0L
        for (i in 0 until index.coerceAtMost(clips.size)) t += clips[i].length
        return t
    }

    /** Clip e posizione al suo interno per un istante del risultato finale. */
    fun locate(outMs: Long): Pair<Int, Long> {
        var t = 0L
        clips.forEachIndexed { i, c ->
            if (outMs < t + c.length || i == clips.lastIndex) return i to (outMs - t).coerceIn(0L, c.length)
            t += c.length
        }
        return 0 to 0L
    }

    fun toSource(outMs: Long): Long {
        val (i, off) = locate(outMs)
        return clips.getOrNull(i)?.let { it.start + off } ?: 0L
    }

    fun isIdentity(sourceDuration: Long): Boolean =
        clips.size == 1 && clips[0].start == 0L && clips[0].end >= sourceDuration && !muted && turns % 4 == 0
}

private class TrimSession(
    val clipId: Int,
    val start: Boolean,
    val clip0: Clip,
    val lower: Long,
    val upper: Long,
    val scroll0: Float,
) {
    var total = 0f
    var atLimit = false
    var lastSecond = -1L
}

/**
 * Stato dell'editor video: montaggio con cronologia, posizione della testina,
 * zoom della timeline, selezione e ritaglio dei bordi delle clip.
 */
@Stable
class VideoEditorState(val sourceDuration: Long, private val haptics: Haptics) {
    private var nextId = 1

    var edit by mutableStateOf(VideoEdit(listOf(Clip(0, 0L, sourceDuration))))
        private set
    /** Ultimo montaggio confermato (quello caricato nel lettore). */
    var committed by mutableStateOf(edit)
        private set
    private val undoStack = mutableStateListOf<VideoEdit>()
    private val redoStack = mutableStateListOf<VideoEdit>()
    val canUndo get() = undoStack.isNotEmpty()
    val canRedo get() = redoStack.isNotEmpty()
    val dirty get() = !edit.isIdentity(sourceDuration)

    /** Istante del risultato sotto la testina (al centro della timeline). */
    var positionMs by mutableFloatStateOf(0f)
    var pxPerMs by mutableFloatStateOf(0f)
    var minPx = 0.0001f
        private set
    var maxPx = 0.5f
        private set
    var selectedId by mutableStateOf<Int?>(null)
    var scrubbing by mutableStateOf(false)
        private set
    var trimming by mutableStateOf(false)
        private set
    /** Fotogramma sorgente da mostrare in anteprima mentre si ritaglia un bordo. */
    var peekMs by mutableStateOf<Long?>(null)
        private set
    /** Impulso visivo nel punto dell'ultimo taglio. */
    val cutPulse = Animatable(0f)
    var cutPulseAt by mutableFloatStateOf(0f)

    /** Collegato al lettore: sposta la riproduzione a un istante del risultato. */
    var onSeek: (Long) -> Unit = {}

    private var trim: TrimSession? = null
    private var lastClipIndex = 0
    private var atEdge = false

    val selectedIndex: Int? get() = edit.clips.indexOfFirst { it.id == selectedId }.takeIf { it >= 0 }

    fun setViewport(px: Float) {
        if (px <= 0f || sourceDuration <= 0) return
        val fit = px * 0.72f / sourceDuration
        minPx = fit * 0.5f
        maxPx = maxOf(fit * 1.5f, 0.45f)
        if (pxPerMs == 0f) pxPerMs = fit
    }

    // ----- cronologia -----

    private fun commit() {
        if (edit != committed) {
            undoStack.add(committed)
            redoStack.clear()
            committed = edit
        }
    }

    private fun apply(e: VideoEdit) {
        edit = e
        commit()
    }

    fun undo() {
        if (undoStack.isEmpty()) return
        redoStack.add(committed)
        committed = undoStack.removeAt(undoStack.lastIndex)
        edit = committed
        afterStructureChange()
    }

    fun redo() {
        if (redoStack.isEmpty()) return
        undoStack.add(committed)
        committed = redoStack.removeAt(redoStack.lastIndex)
        edit = committed
        afterStructureChange()
    }

    private fun afterStructureChange() {
        if (selectedIndex == null) selectedId = null
        positionMs = positionMs.coerceIn(0f, edit.duration.toFloat())
    }

    // ----- testina -----

    fun beginScrub() {
        scrubbing = true
        lastClipIndex = edit.locate(positionMs.toLong()).first
    }

    fun scrubTo(ms: Float) {
        val max = edit.duration.toFloat()
        val clamped = ms.coerceIn(0f, max)
        val edge = ms <= 0f || ms >= max
        if (edge && !atEdge) haptics.edge()
        atEdge = edge
        val idx = edit.locate(clamped.toLong()).first
        if (idx != lastClipIndex && !edge) haptics.step()
        lastClipIndex = idx
        positionMs = clamped
        onSeek(clamped.toLong())
    }

    fun endScrub() {
        scrubbing = false
        atEdge = false
    }

    fun zoomBy(factor: Float) {
        val target = pxPerMs * factor
        val clamped = target.coerceIn(minPx, maxPx)
        if (clamped != target && pxPerMs != clamped) haptics.edge()
        pxPerMs = clamped
    }

    // ----- montaggio -----

    fun toggleMute() {
        apply(edit.copy(muted = !edit.muted))
        if (edit.muted) haptics.toggleOff() else haptics.toggleOn()
    }

    fun rotate() {
        apply(edit.copy(turns = (edit.turns + 1) % 4))
        haptics.step()
    }

    /** Divide la clip sotto la testina. Restituisce false se troppo vicino a un bordo. */
    fun splitAtPlayhead(): Boolean {
        val (i, off) = edit.locate(positionMs.toLong())
        val c = edit.clips.getOrNull(i) ?: return false
        if (off < MIN_CLIP_MS || c.length - off < MIN_CLIP_MS) {
            haptics.reject()
            return false
        }
        val a = c.copy(end = c.start + off)
        val b = Clip(nextId++, c.start + off, c.end)
        val clips = edit.clips.toMutableList().apply {
            set(i, a)
            add(i + 1, b)
        }
        apply(edit.copy(clips = clips))
        selectedId = null
        cutPulseAt = positionMs
        haptics.confirm()
        return true
    }

    /** Elimina la clip selezionata (o quella sotto la testina). */
    fun deleteClip(): Boolean {
        val i = selectedIndex ?: edit.locate(positionMs.toLong()).first
        if (edit.clips.size <= 1 || i !in edit.clips.indices) {
            haptics.reject()
            return false
        }
        val start = edit.outStart(i)
        val clips = edit.clips.toMutableList().apply { removeAt(i) }
        apply(edit.copy(clips = clips))
        selectedId = null
        positionMs = start.toFloat().coerceIn(0f, edit.duration.toFloat())
        haptics.confirm()
        return true
    }

    fun select(id: Int?) {
        if (id != selectedId) haptics.click()
        selectedId = id
    }

    // ----- ritaglio dei bordi -----

    fun beginTrim(clipId: Int, start: Boolean) {
        val i = edit.clips.indexOfFirst { it.id == clipId }
        if (i < 0) return
        val c = edit.clips[i]
        val lower = edit.clips.getOrNull(i - 1)?.end ?: 0L
        val upper = edit.clips.getOrNull(i + 1)?.start ?: sourceDuration
        trim = TrimSession(clipId, start, c, lower, upper, positionMs)
        trimming = true
        peekMs = if (start) c.start else c.end
        haptics.gestureStart()
    }

    fun trimBy(deltaMs: Float) {
        val s = trim ?: return
        val i = edit.clips.indexOfFirst { it.id == s.clipId }
        if (i < 0) return
        s.total += deltaMs
        val c = edit.clips[i]
        val peek: Long
        val limited: Boolean
        if (s.start) {
            val raw = s.clip0.start + s.total.toLong()
            val ns = raw.coerceIn(s.lower, s.clip0.end - MIN_CLIP_MS)
            limited = ns != raw
            edit = edit.copy(clips = edit.clips.toMutableList().apply { set(i, c.copy(start = ns)) })
            positionMs = (s.scroll0 - (ns - s.clip0.start)).coerceIn(0f, edit.duration.toFloat())
            peek = ns
        } else {
            val raw = s.clip0.end + s.total.toLong()
            val ne = raw.coerceIn(s.clip0.start + MIN_CLIP_MS, s.upper)
            limited = ne != raw
            edit = edit.copy(clips = edit.clips.toMutableList().apply { set(i, c.copy(end = ne)) })
            positionMs = positionMs.coerceIn(0f, edit.duration.toFloat())
            peek = (ne - 33).coerceAtLeast(c.start)
        }
        if (limited && !s.atLimit) haptics.edge()
        s.atLimit = limited
        val sec = peek / 1000
        if (sec != s.lastSecond && s.lastSecond >= 0 && !limited) haptics.tick()
        s.lastSecond = sec
        peekMs = peek
    }

    fun endTrim() {
        if (trim == null) return
        trim = null
        trimming = false
        peekMs = null
        haptics.gestureEnd()
        commit()
    }
}
