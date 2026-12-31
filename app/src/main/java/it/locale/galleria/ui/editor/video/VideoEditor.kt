package it.locale.galleria.ui.editor.video

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.view.TextureView
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledIconToggleButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilledTonalIconToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import it.locale.galleria.data.MediaItem
import it.locale.galleria.ui.Haptics
import it.locale.galleria.ui.LocalHaptics
import it.locale.galleria.ui.LocalMediaActions
import it.locale.galleria.ui.editor.DiscardDialog
import it.locale.galleria.ui.editor.EditorTopBar
import it.locale.galleria.ui.editor.SavingOverlay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import androidx.media3.common.MediaItem as ExoMediaItem

/** Lettore dell'anteprima: riproduce esattamente le clip mantenute, una dopo l'altra. */
@Stable
private class EditorPlayer(context: Context, private val uri: Uri) {
    val player: ExoPlayer = ExoPlayer.Builder(context).build().apply {
        setAudioAttributes(
            androidx.media3.common.AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                .build(),
            true,
        )
    }
    var isPlaying by mutableStateOf(false)
        private set
    var ended by mutableStateOf(false)
        private set
    var aspect by mutableFloatStateOf(0f)
        private set
    var firstFrame by mutableStateOf(false)
        private set
    private var clips: List<Clip> = emptyList()

    init {
        player.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlaybackStateChanged(state: Int) {
                ended = state == Player.STATE_ENDED
            }

            override fun onRenderedFirstFrame() {
                firstFrame = true
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.width > 0 && videoSize.height > 0) {
                    aspect = videoSize.width * videoSize.pixelWidthHeightRatio / videoSize.height
                }
            }
        })
    }

    fun load(edit: VideoEdit, atMs: Long) {
        val playing = player.playWhenReady && player.playbackState != Player.STATE_ENDED
        clips = edit.clips
        val (i, off) = edit.locate(atMs)
        player.setMediaItems(
            edit.clips.map { c ->
                ExoMediaItem.Builder()
                    .setUri(uri)
                    .setMediaId("clip-${c.id}")
                    .setClippingConfiguration(
                        ExoMediaItem.ClippingConfiguration.Builder()
                            .setStartPositionMs(c.start)
                            .setEndPositionMs(c.end)
                            .build(),
                    )
                    .build()
            },
            i,
            off,
        )
        player.prepare()
        player.playWhenReady = playing
    }

    fun outPosition(): Long {
        val i = player.currentMediaItemIndex
        if (i !in clips.indices) return 0L
        var t = 0L
        for (k in 0 until i) t += clips[k].length
        return t + player.currentPosition.coerceIn(0L, clips[i].length)
    }

    fun seek(ms: Long) {
        if (clips.isEmpty()) return
        val (i, off) = VideoEdit(clips).locate(ms)
        player.seekTo(i, off)
    }

    @OptIn(UnstableApi::class)
    fun setScrubbing(enabled: Boolean) {
        runCatching { player.setScrubbingModeEnabled(enabled) }
    }

    fun release() = player.release()
}

@Composable
fun VideoEditor(item: MediaItem, onClose: () -> Unit, onSaved: (Uri?) -> Unit, onError: (String) -> Unit) {
    val context = LocalContext.current
    var duration by remember { mutableLongStateOf(item.duration) }
    LaunchedEffect(item.uri) {
        if (duration <= 0) {
            duration = withContext(Dispatchers.IO) {
                runCatching {
                    val r = MediaMetadataRetriever()
                    try {
                        r.setDataSource(context, item.uri)
                        r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
                    } finally {
                        r.release()
                    }
                }.getOrDefault(0L)
            }
            if (duration <= 0) {
                onError("Impossibile aprire il video")
                onClose()
            }
        }
    }
    BackHandler(enabled = duration <= 0) { onClose() }
    if (duration <= 0) {
        Box(Modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) { LoadingIndicator() }
    } else {
        VideoEditorContent(item, duration, onClose, onSaved, onError)
    }
}

@Composable
private fun VideoEditorContent(
    item: MediaItem,
    duration: Long,
    onClose: () -> Unit,
    onSaved: (Uri?) -> Unit,
    onError: (String) -> Unit,
) {
    val context = LocalContext.current
    val haptics = LocalHaptics.current
    val actions = LocalMediaActions.current
    val scope = rememberCoroutineScope()
    val state = remember { VideoEditorState(duration, haptics) }
    val strip = rememberFrameStrip(item.uri, duration)
    val ep = remember { EditorPlayer(context.applicationContext, item.uri) }
    var exportJob by remember { mutableStateOf<Job?>(null) }
    var progress by remember { mutableFloatStateOf(0f) }
    var showDiscard by remember { mutableStateOf(false) }

    DisposableEffect(ep) { onDispose { ep.release() } }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { ep.player.pause() }
    SideEffect { state.onSeek = { ms -> if (!state.trimming) ep.seek(ms) } }

    // Il lettore si ricarica solo quando il montaggio viene confermato.
    LaunchedEffect(state.committed.clips) { ep.load(state.committed, state.positionMs.toLong()) }
    LaunchedEffect(state.committed.muted) { ep.player.volume = if (state.committed.muted) 0f else 1f }
    LaunchedEffect(ep.isPlaying) {
        while (ep.isPlaying) {
            withFrameNanos { }
            if (!state.scrubbing && !state.trimming) state.positionMs = ep.outPosition().toFloat()
        }
    }
    LaunchedEffect(ep.ended) { if (ep.ended) state.positionMs = state.edit.duration.toFloat() }
    LaunchedEffect(state.scrubbing) {
        if (state.scrubbing) ep.player.pause()
        ep.setScrubbing(state.scrubbing)
    }
    LaunchedEffect(state.trimming) { if (state.trimming) ep.player.pause() }

    // Anteprima esatta del bordo mentre lo si ritaglia.
    var peek by remember { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(item.uri) {
        val retriever = MediaMetadataRetriever()
        try {
            withContext(Dispatchers.IO) { retriever.setDataSource(context, item.uri) }
            snapshotFlow { state.peekMs }.collectLatest { ms ->
                peek = if (ms == null) {
                    null
                } else {
                    withContext(Dispatchers.IO) {
                        runCatching {
                            retriever.getScaledFrameAtTime(ms * 1000, MediaMetadataRetriever.OPTION_CLOSEST, 720, 720)
                        }.getOrNull()
                    }?.asImageBitmap() ?: peek
                }
            }
        } catch (_: Exception) {
        } finally {
            retriever.release()
        }
    }

    fun togglePlay() {
        haptics.click()
        if (ep.isPlaying) {
            ep.player.pause()
        } else {
            if (ep.ended || state.positionMs >= state.edit.duration - 60) {
                state.positionMs = 0f
                ep.seek(0)
            }
            ep.player.play()
        }
    }

    fun export() {
        if (exportJob != null) return
        ep.player.pause()
        progress = 0f
        val edit = state.edit
        exportJob = scope.launch {
            runCatching { VideoExporter.export(context, item, edit) { progress = it } }
                .onSuccess { uri ->
                    haptics.confirm()
                    onSaved(uri)
                }
                .onFailure { e ->
                    exportJob = null
                    if (e !is kotlinx.coroutines.CancellationException) {
                        haptics.reject()
                        onError("Impossibile esportare il video")
                    }
                }
        }
    }

    val requestClose = { if (state.dirty) showDiscard = true else onClose() }
    BackHandler(enabled = exportJob == null) { requestClose() }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        Column(Modifier.fillMaxSize()) {
            EditorTopBar(
                title = "Modifica",
                canUndo = state.canUndo,
                canRedo = state.canRedo,
                onClose = requestClose,
                onUndo = state::undo,
                onRedo = state::redo,
            ) {
                Button(
                    onClick = {
                        haptics.click()
                        export()
                    },
                    enabled = state.dirty && exportJob == null,
                    shapes = ButtonDefaults.shapes(),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                ) { Text("Salva copia") }
            }

            VideoPreview(
                item = item,
                ep = ep,
                state = state,
                peek = peek,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                onToggle = ::togglePlay,
            )

            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilledIconToggleButton(
                    checked = ep.isPlaying,
                    onCheckedChange = { togglePlay() },
                    shapes = IconButtonDefaults.toggleableShapes(),
                ) {
                    Icon(
                        if (ep.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (ep.isPlaying) "Pausa" else "Riproduci",
                    )
                }
                Spacer(Modifier.width(12.dp))
                Text(formatPrecise(state.positionMs.toLong()), style = MaterialTheme.typography.titleMediumEmphasized)
                Text(
                    "  /  ${formatPrecise(state.edit.duration)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.weight(1f))
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                ) {
                    Row(Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (state.edit.muted) {
                            Icon(Icons.AutoMirrored.Rounded.VolumeOff, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                        }
                        val n = state.edit.clips.size
                        Text(if (n == 1) "1 clip" else "$n clip", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            val hint = when {
                state.trimming -> "Trascina per regolare il bordo"
                state.selectedId != null -> "Trascina le maniglie per ritagliare · Elimina per toglierla"
                state.edit.clips.size == 1 -> "Scorri la timeline e tocca Dividi per tagliare"
                else -> "Tocca una clip per selezionarla"
            }
            Text(
                hint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )

            Timeline(state, strip, Modifier.padding(top = 4.dp))

            VideoActions(
                state = state,
                haptics = haptics,
                onSplit = {
                    if (state.splitAtPlayhead()) {
                        scope.launch {
                            state.cutPulse.snapTo(1f)
                            state.cutPulse.animateTo(0f, tween(650))
                        }
                    }
                },
                onFrame = {
                    val src = state.edit.toSource(state.positionMs.toLong())
                    scope.launch {
                        runCatching { VideoExporter.saveFrame(context, item, src, state.edit.turns) }
                            .onSuccess {
                                haptics.confirm()
                                actions.notify("Fotogramma salvato nella galleria")
                            }
                            .onFailure {
                                haptics.reject()
                                onError("Impossibile salvare il fotogramma")
                            }
                    }
                },
            )
        }

        SavingOverlay(
            visible = exportJob != null,
            label = "Esportazione del video…",
            progress = progress,
            onCancel = {
                haptics.click()
                exportJob?.cancel()
                exportJob = null
            },
        )
        if (showDiscard) {
            DiscardDialog(
                onDiscard = {
                    showDiscard = false
                    onClose()
                },
                onDismiss = { showDiscard = false },
            )
        }
    }
}

@Composable
private fun VideoPreview(
    item: MediaItem,
    ep: EditorPlayer,
    state: VideoEditorState,
    peek: ImageBitmap?,
    modifier: Modifier,
    onToggle: () -> Unit,
) {
    val density = LocalDensity.current
    // Rotazione animata sempre "in avanti" (270° → 360°, non all'indietro).
    val rotation = remember { Animatable(0f) }
    val spatial = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    LaunchedEffect(state.edit.turns) {
        val target = state.edit.turns * 90f
        val current = rotation.value
        var delta = (target - current) % 360f
        if (delta > 180f) delta -= 360f
        if (delta < -180f) delta += 360f
        rotation.animateTo(current + delta, spatial)
    }
    BoxWithConstraints(
        modifier
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onToggle),
        contentAlignment = Alignment.Center,
    ) {
        val w = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val h = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val a = ep.aspect.takeIf { it > 0f } ?: item.aspectRatio.takeIf { it > 0f } ?: (16f / 9f)
        val (fw, fh) = if (a > w / h) w to w / a else h * a to h
        val s90 = min(w / fh, h / fw)
        val k = lerp(1f, s90, abs(sin(Math.toRadians(rotation.value.toDouble()))).toFloat())
        val size = with(density) { DpSize(fw.toDp(), fh.toDp()) }
        Box(
            Modifier
                .size(size)
                .graphicsLayer {
                    rotationZ = rotation.value
                    scaleX = k
                    scaleY = k
                }
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceContainer),
        ) {
            AndroidView(
                factory = { ctx -> TextureView(ctx).also { ep.player.setVideoTextureView(it) } },
                onRelease = { ep.player.clearVideoTextureView(it) },
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = if (ep.firstFrame) 1f else 0f },
            )
            if (state.trimming && peek != null) {
                Image(peek, null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize().background(Color.Black))
            }
        }
        AnimatedVisibility(
            visible = !ep.isPlaying && !state.scrubbing && !state.trimming,
            enter = fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()) + scaleIn(MaterialTheme.motionScheme.defaultSpatialSpec(), initialScale = 0.6f),
            exit = fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()) + scaleOut(MaterialTheme.motionScheme.fastSpatialSpec(), targetScale = 1.3f),
        ) {
            Box(
                Modifier
                    .size(72.dp)
                    .background(Color.Black.copy(alpha = 0.45f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size(40.dp))
            }
        }
    }
}

@Composable
private fun VideoActions(state: VideoEditorState, haptics: Haptics, onSplit: () -> Unit, onFrame: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(top = 6.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        Action(Icons.Rounded.ContentCut, "Dividi") { onSplit() }
        Action(Icons.Rounded.Delete, "Elimina", enabled = state.edit.clips.size > 1) { state.deleteClip() }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            FilledTonalIconToggleButton(
                checked = state.edit.muted,
                onCheckedChange = { state.toggleMute() },
                shapes = IconButtonDefaults.toggleableShapes(),
                modifier = Modifier.size(52.dp),
            ) {
                Icon(
                    if (state.edit.muted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                    contentDescription = null,
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(if (state.edit.muted) "Muto" else "Audio", style = MaterialTheme.typography.labelMedium)
        }
        Action(Icons.AutoMirrored.Rounded.RotateRight, "Ruota") { state.rotate() }
        Action(Icons.Rounded.PhotoCamera, "Fotogramma") {
            haptics.click()
            onFrame()
        }
    }
}

@Composable
private fun Action(icon: ImageVector, label: String, enabled: Boolean = true, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        FilledTonalIconButton(
            onClick = onClick,
            enabled = enabled,
            shapes = IconButtonDefaults.shapes(),
            modifier = Modifier.size(52.dp),
        ) { Icon(icon, contentDescription = null) }
        Spacer(Modifier.height(4.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
        )
    }
}
