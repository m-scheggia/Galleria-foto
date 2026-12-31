package it.locale.galleria.ui.editor.video

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.ScaleAndRotateTransformation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import it.locale.galleria.data.MediaItem as GalleryItem
import it.locale.galleria.data.MediaSaver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** Esportazione del montaggio con Media3 Transformer (tutto sul dispositivo, nessuna rete). */
object VideoExporter {

    // Il costruttore da lista deduce da sé le tracce (anche per video senza audio).
    @Suppress("DEPRECATION")
    @OptIn(UnstableApi::class)
    private fun composition(item: GalleryItem, edit: VideoEdit, toneMap: Boolean): Composition {
        val rotation = (360 - edit.turns * 90) % 360
        val videoEffects = if (rotation != 0) {
            listOf(ScaleAndRotateTransformation.Builder().setRotationDegrees(rotation.toFloat()).build())
        } else {
            emptyList()
        }
        val clips = edit.clips.map { clip ->
            val media = MediaItem.Builder()
                .setUri(item.uri)
                .setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs(clip.start)
                        .setEndPositionMs(clip.end)
                        .build(),
                )
                .build()
            EditedMediaItem.Builder(media)
                .setRemoveAudio(edit.muted)
                .setEffects(Effects(emptyList(), videoEffects))
                .build()
        }
        val builder = Composition.Builder(EditedMediaItemSequence.Builder(clips).build())
        if (toneMap) builder.setHdrMode(Composition.HDR_MODE_TONE_MAP_HDR_TO_SDR_USING_OPEN_GL)
        return builder.build()
    }

    /** Esporta il montaggio e lo salva come nuovo video accanto all'originale. */
    @OptIn(UnstableApi::class)
    suspend fun export(context: Context, item: GalleryItem, edit: VideoEdit, onProgress: (Float) -> Unit): Uri {
        val file = File(context.cacheDir, "montaggio-${System.nanoTime()}.mp4")
        try {
            try {
                transform(context, composition(item, edit, toneMap = false), file, onProgress)
            } catch (e: ExportException) {
                // Molti telefoni registrano in HDR ma non sanno ricodificarlo: si riprova convertendo in SDR.
                if (e.errorCode !in setOf(
                        ExportException.ERROR_CODE_ENCODER_INIT_FAILED,
                        ExportException.ERROR_CODE_ENCODING_FORMAT_UNSUPPORTED,
                        ExportException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED,
                    )
                ) {
                    throw e
                }
                file.delete()
                transform(context, composition(item, edit, toneMap = true), file, onProgress)
            }
            onProgress(1f)
            return withContext(Dispatchers.IO) {
                MediaSaver.save(
                    context = context,
                    video = true,
                    name = MediaSaver.editedName(item.name, "mp4", "modificato"),
                    mime = "video/mp4",
                    originalPath = item.relativePath,
                    dateTaken = if (item.id >= 0) item.dateTaken else System.currentTimeMillis(),
                ) { out -> file.inputStream().use { it.copyTo(out) } }
            }
        } finally {
            file.delete()
        }
    }

    @OptIn(UnstableApi::class)
    private suspend fun transform(context: Context, composition: Composition, file: File, onProgress: (Float) -> Unit) {
        withContext(Dispatchers.Main) {
            coroutineScope {
                var transformer: Transformer? = null
                val poll = launch {
                    val holder = ProgressHolder()
                    while (isActive) {
                        val t = transformer
                        if (t != null && t.getProgress(holder) == Transformer.PROGRESS_STATE_AVAILABLE) {
                            onProgress(holder.progress / 100f)
                        }
                        delay(120)
                    }
                }
                try {
                    suspendCancellableCoroutine { cont ->
                        val main = Handler(Looper.getMainLooper())
                        val t = Transformer.Builder(context)
                            .addListener(object : Transformer.Listener {
                                override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                                    if (cont.isActive) cont.resume(Unit)
                                }

                                override fun onError(
                                    composition: Composition,
                                    exportResult: ExportResult,
                                    exportException: ExportException,
                                ) {
                                    if (cont.isActive) cont.resumeWithException(exportException)
                                }
                            })
                            .build()
                        transformer = t
                        cont.invokeOnCancellation { main.post { t.cancel() } }
                        t.start(composition, file.absolutePath)
                    }
                } finally {
                    poll.cancel()
                }
            }
        }
    }

    /** Salva come foto il fotogramma esatto all'istante indicato del video sorgente. */
    suspend fun saveFrame(context: Context, item: GalleryItem, sourceMs: Long, turns: Int): Uri = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        val frame = try {
            retriever.setDataSource(context, item.uri)
            retriever.getFrameAtTime(sourceMs * 1000, MediaMetadataRetriever.OPTION_CLOSEST)
                ?: error("Fotogramma non disponibile")
        } finally {
            retriever.release()
        }
        val rotated = if (turns % 4 != 0) {
            val m = android.graphics.Matrix().apply { postRotate(turns * 90f) }
            Bitmap.createBitmap(frame, 0, 0, frame.width, frame.height, m, true).also { frame.recycle() }
        } else {
            frame
        }
        try {
            MediaSaver.save(
                context = context,
                video = false,
                name = MediaSaver.editedName(item.name, "jpg", "fotogramma"),
                mime = "image/jpeg",
                originalPath = item.relativePath,
                dateTaken = if (item.id >= 0) item.dateTaken + sourceMs else System.currentTimeMillis(),
            ) { out -> rotated.compress(Bitmap.CompressFormat.JPEG, 95, out) }
        } finally {
            rotated.recycle()
        }
    }
}
