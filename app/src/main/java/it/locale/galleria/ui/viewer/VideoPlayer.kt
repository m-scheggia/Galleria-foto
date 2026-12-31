package it.locale.galleria.ui.viewer

import android.content.Context
import android.graphics.Bitmap
import android.view.TextureView
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.FilledIconToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.runtime.SideEffect
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.exoplayer.ExoPlayer
import it.locale.galleria.data.MediaItem
import it.locale.galleria.ui.LocalHaptics
import it.locale.galleria.ui.common.Format
import kotlinx.coroutines.delay
import androidx.media3.common.MediaItem as ExoMediaItem

@Stable
class VideoPlayerState(context: Context) {
    val player: ExoPlayer = ExoPlayer.Builder(context)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                .build(),
            true,
        )
        .setHandleAudioBecomingNoisy(true)
        .build()

    var isPlaying by mutableStateOf(false)
        private set
    var positionMs by mutableLongStateOf(0L)
    var durationMs by mutableLongStateOf(0L)
        private set
    var firstFrameRendered by mutableStateOf(false)
        private set
    var videoAspect by mutableFloatStateOf(0f)
        private set
    var muted by mutableStateOf(false)
        private set
    var currentId by mutableStateOf<Long?>(null)
        private set

    /** La riproduzione è stata avviata almeno una volta; prima il video è solo preparato in anticipo. */
    private var started by mutableStateOf(false)

    /** Il video si può mostrare al posto della miniatura. */
    val visible: Boolean get() = started && firstFrameRendered

    /** In riproduzione o in procinto di partire: evita che il pulsante passi da "play" a "pausa" all'avvio. */
    var wantsToPlay by mutableStateOf(false)
        private set

    init {
        player.addListener(object : Player.Listener {
            override fun onEvents(p: Player, events: Player.Events) = refreshWantsToPlay()

            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlaybackStateChanged(state: Int) {
                if (state == Player.STATE_READY && player.duration > 0) durationMs = player.duration
                if (state == Player.STATE_ENDED) positionMs = durationMs
            }

            override fun onRenderedFirstFrame() {
                firstFrameRendered = true
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.width > 0 && videoSize.height > 0) {
                    videoAspect = videoSize.width * videoSize.pixelWidthHeightRatio / videoSize.height
                }
            }
        })
    }

    private fun refreshWantsToPlay() {
        wantsToPlay = player.playerError == null && player.playbackState != Player.STATE_ENDED &&
            player.playbackSuppressionReason == Player.PLAYBACK_SUPPRESSION_REASON_NONE &&
            (player.playWhenReady || !started)
    }

    /**
     * Prepara il video fino al primo fotogramma. Con [autoplay] falso resta fermo lì finché non si chiama
     * [start]: durante l'apertura il lavoro lento (decodificatore, superficie) è così già fatto all'arrivo.
     */
    fun load(item: MediaItem, autoplay: Boolean) {
        if (currentId == item.id) return
        currentId = item.id
        started = autoplay
        firstFrameRendered = false
        videoAspect = 0f
        positionMs = 0L
        durationMs = item.duration
        player.setMediaItem(ExoMediaItem.fromUri(item.uri))
        player.prepare()
        player.playWhenReady = autoplay
        refreshWantsToPlay()
    }

    /** Fa partire il video preparato da [load]. */
    fun start() {
        if (currentId == null || started) return
        started = true
        player.play()
        refreshWantsToPlay()
    }

    fun clear() {
        if (currentId == null) return
        currentId = null
        started = false
        firstFrameRendered = false
        player.stop()
        player.clearMediaItems()
    }

    fun toggle() {
        when {
            player.playbackState == Player.STATE_ENDED -> {
                player.seekTo(0)
                player.play()
            }
            wantsToPlay -> {
                started = true
                player.pause()
            }
            else -> player.play()
        }
    }

    fun seekTo(ms: Long) {
        player.seekTo(ms)
        positionMs = ms
    }

    fun pause() = player.pause()

    fun play() = player.play()

    /** Libera il decodificatore lasciando sullo schermo l'ultimo fotogramma. */
    fun stop() = player.stop()

    /** Superficie su cui si vede il video: serve a leggerne il fotogramma mostrato. */
    var surface: TextureView? = null

    /** Il fotogramma esattamente come appare ora, alla risoluzione del video; null se non c'è ancora. */
    fun captureFrame(): Bitmap? {
        val size = player.videoSize
        if (!firstFrameRendered || size.width <= 0 || size.height <= 0) return null
        val width = (size.width * size.pixelWidthHeightRatio).toInt().coerceAtLeast(1)
        return surface?.takeIf { it.isAvailable }?.getBitmap(width, size.height)
    }

    fun toggleMute() {
        muted = !muted
        player.volume = if (muted) 0f else 1f
    }

    fun release() = player.release()
}

@Composable
fun rememberVideoPlayer(): VideoPlayerState {
    val context = LocalContext.current
    val state = remember { VideoPlayerState(context.applicationContext) }
    DisposableEffect(state) { onDispose { state.release() } }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { state.pause() }
    LaunchedEffect(state.isPlaying) {
        while (state.isPlaying) {
            state.positionMs = state.player.currentPosition
            delay(100)
        }
    }
    return state
}

/**
 * Comandi del video [item]. Si possono mostrare anche prima che il lettore lo abbia caricato (apertura,
 * scorrimento tra le pagine): in quel caso appaiono già com'è appena parte e non rispondono ai tocchi.
 */
@Composable
fun VideoControls(player: VideoPlayerState, item: MediaItem, modifier: Modifier = Modifier) {
    val haptics = LocalHaptics.current
    val active = player.currentId == item.id
    val playing = !active || player.wantsToPlay
    val position = if (active) player.positionMs else 0L
    val total = if (active) player.durationMs else item.duration
    var scrubbing by remember(item.id) { mutableStateOf(false) }
    var scrubValue by remember(item.id) { mutableFloatStateOf(0f) }
    val duration = total.coerceAtLeast(1L)
    val value = if (scrubbing) scrubValue else (position.toFloat() / duration).coerceIn(0f, 1f)
    val sliderState = remember { SliderState() }
    SideEffect { if (!scrubbing) sliderState.value = value }

    Surface(
        shape = RoundedCornerShape(32.dp),
        color = Color.Black.copy(alpha = 0.5f),
        contentColor = Color.White,
        modifier = modifier.widthIn(max = 640.dp),
    ) {
        Row(
            Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Forma che si trasforma: cerchio in pausa, quadrato arrotondato in riproduzione.
            FilledIconToggleButton(
                checked = playing,
                onCheckedChange = {
                    if (active) {
                        player.toggle()
                        haptics.click()
                    }
                },
                shapes = IconButtonDefaults.toggleableShapes(),
            ) {
                Icon(
                    if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (playing) "Pausa" else "Riproduci",
                )
            }
            Text(
                Format.duration(if (scrubbing) (scrubValue * duration).toLong() else position),
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.padding(start = 8.dp),
            )
            Slider(
                state = sliderState,
                enabled = active,
                onValueChange = {
                    if (!scrubbing) haptics.gestureStart()
                    scrubbing = true
                    scrubValue = it
                    sliderState.value = it
                },
                onValueChangeFinished = {
                    player.seekTo((scrubValue * duration).toLong())
                    scrubbing = false
                    haptics.gestureEnd()
                },
                colors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = Color.White,
                    inactiveTrackColor = Color.White.copy(alpha = 0.3f),
                    // Stessi colori mentre il video si carica, altrimenti la barra lampeggerebbe.
                    disabledThumbColor = Color.White,
                    disabledActiveTrackColor = Color.White,
                    disabledInactiveTrackColor = Color.White.copy(alpha = 0.3f),
                ),
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 10.dp),
            )
            Text(Format.duration(total), style = MaterialTheme.typography.labelLarge)
            IconToggleButton(
                checked = player.muted,
                onCheckedChange = {
                    player.toggleMute()
                    haptics.click()
                },
                shapes = IconButtonDefaults.toggleableShapes(),
            ) {
                Icon(
                    if (player.muted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                    contentDescription = if (player.muted) "Attiva audio" else "Disattiva audio",
                    tint = Color.White,
                )
            }
        }
    }
}
