package com.hitbosss.presentation.feature.upload

import android.net.Uri
import android.view.LayoutInflater
import androidx.annotation.OptIn
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.hitbosss.R
import com.hitbosss.presentation.feature.hit.HitVideo
import kotlinx.coroutines.delay
import java.io.File

/**
 * El vídeo local de Revisar Hit: reproduce solo el recorte (lo que se publicará) y deja ir a un segundo para enseñar
 * el fotograma del «Inicio». Los segundos son del vídeo recortado.
 */
@Stable
interface ReviewVideo : HitVideo {
    /** Segundo actual del vídeo recortado. */
    fun positionSeconds(): Double

    /** Va a [seconds] del vídeo recortado (en pausa). */
    fun seekTo(seconds: Double)
}

/**
 * [ReviewVideo] con ExoPlayer sobre el fichero local (sin la caché de los Hits publicados) y `ClippingConfiguration`
 * de Media3: el vídeo **dentro del recorte**, sin exportar (B55, H11). Empieza en pausa al principio del recorte; al
 * terminar se para y el siguiente play vuelve a empezar.
 */
@OptIn(UnstableApi::class)
@Stable
class ReviewPlayer internal constructor(
    private val player: ExoPlayer,
    private val file: File,
    clipStart: Double,
    clipEnd: Double,
) : ReviewVideo {

    private var clip = clipStart to clipEnd

    override var isPlaying by mutableStateOf(false)
        private set

    private var firstFrame by mutableStateOf(false)

    override var failed by mutableStateOf(false)
        private set

    override val isLoading: Boolean get() = !firstFrame && !failed

    private val position = mutableDoubleStateOf(0.0)

    private var released = false

    private val listener = object : Player.Listener {
        override fun onIsPlayingChanged(playing: Boolean) {
            isPlaying = playing
        }

        override fun onRenderedFirstFrame() {
            firstFrame = true
        }

        override fun onPlayerError(error: PlaybackException) {
            failed = true
        }
    }

    init {
        player.addListener(listener)
        player.repeatMode = Player.REPEAT_MODE_OFF
        player.playWhenReady = false
        player.setMediaItem(item())
        player.prepare()
    }

    private fun item(): MediaItem = MediaItem.Builder()
        .setUri(Uri.fromFile(file))
        .setClippingConfiguration(
            MediaItem.ClippingConfiguration.Builder()
                .setStartPositionMs(clip.first.ms())
                .setEndPositionMs(clip.second.ms())
                .build(),
        )
        .build()

    /** Otro recorte: vuelve al principio, en pausa. */
    fun setClip(start: Double, end: Double) {
        if (released || clip == (start to end)) return
        clip = start to end
        player.pause()
        player.setMediaItem(item())
        player.prepare()
        position.doubleValue = 0.0
    }

    override fun positionSeconds(): Double = position.doubleValue

    override fun progress(): Float {
        val span = clip.second - clip.first
        return if (span <= 0) 0f else (position.doubleValue / span).toFloat().coerceIn(0f, 1f)
    }

    internal fun updatePosition() {
        if (!released) position.doubleValue = player.currentPosition.coerceAtLeast(0L) / MS_PER_SECOND
    }

    override fun seekTo(seconds: Double) {
        if (released || failed) return
        player.pause()
        player.seekTo(seconds.ms())
        position.doubleValue = seconds.coerceAtLeast(0.0)
    }

    override fun toggle() {
        if (released || failed) return
        if (player.isPlaying) {
            player.pause()
        } else {
            if (player.playbackState == Player.STATE_ENDED) player.seekTo(0L)
            player.play()
        }
    }

    override fun pause() {
        if (!released) player.pause()
    }

    override fun retry() {
        if (released || !failed) return
        failed = false
        player.prepare()
    }

    @Composable
    override fun Frame(modifier: Modifier) {
        val alpha by animateFloatAsState(if (firstFrame) 1f else 0f, tween(FADE_MS), label = "reviewPlayerFrame")
        AndroidView(
            factory = { context ->
                // TextureView (el layout de Ver Hit): respeta las esquinas redondeadas.
                (LayoutInflater.from(context).inflate(R.layout.view_hit_player, null) as PlayerView).apply {
                    useController = false
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                    this.player = this@ReviewPlayer.player
                }
            },
            onRelease = { view -> view.player = null },
            modifier = modifier.alpha(alpha),
        )
    }

    internal fun release() {
        if (released) return
        released = true
        isPlaying = false
        player.removeListener(listener)
        player.release()
    }

    private fun Double.ms(): Long = (this * MS_PER_SECOND).toLong().coerceAtLeast(0L)

    private companion object {
        const val MS_PER_SECOND = 1000.0
        const val FADE_MS = 200
    }
}

/**
 * [ReviewPlayer] de [file] con el recorte [clipStart]–[clipEnd] (segundos de la grabación). Al mover las asas el
 * recorte se aplica al soltar (tras [CLIP_DEBOUNCE_MS] sin cambios), no en cada paso del arrastre. Se pausa cuando la
 * app deja de verse y se libera al salir de la composición.
 */
@Composable
fun rememberReviewPlayer(file: File, clipStart: Double, clipEnd: Double): ReviewPlayer {
    val context = LocalContext.current
    val reviewPlayer = remember(file) { ReviewPlayer(ExoPlayer.Builder(context).build(), file, clipStart, clipEnd) }
    DisposableEffect(reviewPlayer) {
        onDispose { reviewPlayer.release() }
    }
    LaunchedEffect(reviewPlayer, clipStart, clipEnd) {
        delay(CLIP_DEBOUNCE_MS)
        reviewPlayer.setClip(clipStart, clipEnd)
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, reviewPlayer) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) reviewPlayer.pause()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(reviewPlayer, reviewPlayer.isPlaying) {
        while (reviewPlayer.isPlaying) {
            reviewPlayer.updatePosition()
            withFrameMillis { }
        }
        reviewPlayer.updatePosition()
    }
    return reviewPlayer
}

private const val CLIP_DEBOUNCE_MS = 250L
