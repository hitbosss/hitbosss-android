package com.hitbosss.presentation.feature.hit

import android.content.Context
import android.view.LayoutInflater
import androidx.annotation.OptIn
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import coil.decode.VideoFrameDecoder
import coil.request.ImageRequest
import coil.request.videoFrameMillis
import com.hitbosss.R
import com.hitbosss.presentation.designsystem.components.HbSpinner
import com.hitbosss.presentation.designsystem.theme.HbTheme

/**
 * Un vídeo que se puede reproducir en una pantalla: lo que pinta la pantalla (botón de play, barra de progreso,
 * error) y el fotograma. [HitPlayer] es el de verdad (Media3); las capturas usan un fotograma fijo.
 */
@Stable
interface HitVideo {
    /** Reproduciendo ahora (no en pausa, terminado ni esperando datos). */
    val isPlaying: Boolean

    /** Aún no hay primer fotograma (y no ha fallado). */
    val isLoading: Boolean

    /** No se pudo cargar o reproducir. */
    val failed: Boolean

    /** Avance de 0 a 1 en el tramo que se reproduce (lambda para que cada cambio solo vuelva a pintar). */
    fun progress(): Float

    /** Play/pausa; terminado, vuelve a empezar desde el inicio del tramo. */
    fun toggle()

    fun pause()

    /** Tras un fallo, vuelve a cargar el vídeo. */
    fun retry()

    /** El fotograma a sangre (recortado al hueco que le den). */
    @Composable
    fun Frame(modifier: Modifier)
}

/**
 * Reproductor de los Hits (Ver Hit y Comprobar peso, B55): ExoPlayer de Media3 con la caché de disco de [VideoCache]
 * y decodificador de respaldo (los HEVC de iPhone que no arrancan con el primero). Empieza en pausa en [startSeconds]
 * (el primer fotograma ya es el del inicio); con [loop], al terminar vuelve a [startSeconds] y sigue (Ver Hit: del
 * inicio del levantamiento al final, en bucle); sin él, se para al final y el siguiente play empieza otra vez. Si
 * [startSeconds] cae en el último tramo del vídeo (dato raro o vídeo recortado), empieza en 0.
 *
 * Se crea con [rememberHitPlayer], que lo pausa cuando la app deja de verse (sin audio de fondo) y lo libera al salir
 * de la composición.
 */
@OptIn(UnstableApi::class)
@Stable
class HitPlayer internal constructor(
    private val player: ExoPlayer,
    url: String,
    startSeconds: Double,
    private val loop: Boolean,
) : HitVideo {

    private var startMs = (startSeconds * MS_PER_SECOND).toLong().coerceAtLeast(0L)

    override var isPlaying by mutableStateOf(false)
        private set

    private var firstFrame by mutableStateOf(false)

    override var failed by mutableStateOf(false)
        private set

    override val isLoading: Boolean get() = !firstFrame && !failed

    private val progressState = mutableFloatStateOf(0f)

    /** Liberado (al salir de la composición): ya no se puede usar. */
    var isReleased = false
        private set

    private val listener = object : Player.Listener {
        override fun onIsPlayingChanged(playing: Boolean) {
            isPlaying = playing
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            when (playbackState) {
                Player.STATE_READY -> {
                    val duration = player.duration
                    if (duration > 0 && startMs >= duration - END_MARGIN_MS) {
                        startMs = 0L
                        if (player.currentPosition >= duration - END_MARGIN_MS) player.seekTo(0L)
                    }
                }
                Player.STATE_ENDED -> if (loop) player.seekTo(startMs)
                else -> Unit
            }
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
        player.setMediaItem(MediaItem.fromUri(url))
        // Antes de preparar: el primer fotograma que se decodifica ya es el del inicio del tramo.
        player.seekTo(startMs)
        player.prepare()
    }

    override fun progress(): Float = progressState.floatValue

    internal fun updateProgress() {
        if (isReleased) return
        val duration = player.duration
        val span = duration - startMs
        progressState.floatValue = if (duration <= 0 || span <= 0) 0f else
            ((player.currentPosition - startMs).toFloat() / span).coerceIn(0f, 1f)
    }

    override fun toggle() {
        if (isReleased || failed) return
        if (player.isPlaying) {
            player.pause()
        } else {
            if (player.playbackState == Player.STATE_ENDED) player.seekTo(startMs)
            player.play()
        }
    }

    override fun pause() {
        if (!isReleased) player.pause()
    }

    override fun retry() {
        if (isReleased || !failed) return
        failed = false
        player.prepare()
    }

    @Composable
    override fun Frame(modifier: Modifier) {
        // Fundido de 200 ms cuando aparece el primer fotograma (como el reproductor de la 3.x).
        val alpha by animateFloatAsState(if (firstFrame) 1f else 0f, tween(FADE_MS), label = "hitPlayerFrame")
        AndroidView(
            factory = { context ->
                // TextureView (layout XML): respeta las esquinas redondeadas y el fundido.
                (LayoutInflater.from(context).inflate(R.layout.view_hit_player, null) as PlayerView).apply {
                    useController = false
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                    this.player = this@HitPlayer.player
                }
            },
            onRelease = { view -> view.player = null },
            modifier = modifier.alpha(alpha),
        )
    }

    /** El fotograma con los controles de Media3 al tocar (las pantallas de la 3.x, [VideoPlayer]). */
    @Composable
    internal fun LegacyFrame(modifier: Modifier) {
        AndroidView(
            factory = { context ->
                (LayoutInflater.from(context).inflate(R.layout.view_hit_player, null) as PlayerView).apply {
                    this.player = this@HitPlayer.player
                    controllerAutoShow = false
                    hideController()
                }
            },
            onRelease = { view -> view.player = null },
            modifier = modifier,
        )
    }

    internal fun release() {
        if (isReleased) return
        isReleased = true
        isPlaying = false
        player.removeListener(listener)
        player.release()
    }

    internal companion object {
        /** Margen final en el que un inicio se considera fuera del vídeo (empieza en 0). */
        const val END_MARGIN_MS = 300L
        const val MS_PER_SECOND = 1000
        const val FADE_MS = 200
    }
}

/**
 * [HitPlayer] de [url] que vive mientras esté en la composición (se libera al salir) y se pausa cuando la app deja de
 * verse. [factory] crea el ExoPlayer (los tests ponen el suyo).
 */
@Composable
fun rememberHitPlayer(
    url: String,
    startSeconds: Double,
    loop: Boolean,
    factory: (Context) -> ExoPlayer = ::defaultHitExoPlayer,
): HitPlayer {
    val context = LocalContext.current
    val hitPlayer = remember(url, startSeconds, loop) { HitPlayer(factory(context), url, startSeconds, loop) }
    DisposableEffect(hitPlayer) {
        onDispose { hitPlayer.release() }
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, hitPlayer) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) hitPlayer.pause()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    // El avance se lee a cada fotograma mientras reproduce (y una vez al pararse).
    LaunchedEffect(hitPlayer, hitPlayer.isPlaying) {
        while (hitPlayer.isPlaying) {
            hitPlayer.updateProgress()
            withFrameMillis { }
        }
        hitPlayer.updateProgress()
    }
    return hitPlayer
}

/**
 * Fotograma fijo de [url] en el segundo [startSeconds] (Coil con `VideoFrameDecoder` y la caché de disco del cargador
 * de la app), sin reproductor: las páginas vecinas del carrusel de Ver Hit (F13.2). No se reproduce.
 */
@Composable
fun rememberHitStill(url: String, startSeconds: Double): HitVideo = remember(url, startSeconds) { HitStill(url, startSeconds) }

@Stable
private class HitStill(private val url: String, startSeconds: Double) : HitVideo {
    private val frameMs = (startSeconds * HitPlayer.MS_PER_SECOND).toLong().coerceAtLeast(0L)
    override val isPlaying = false
    override val isLoading = false
    override val failed = false
    override fun progress(): Float = 0f
    override fun toggle() = Unit
    override fun pause() = Unit
    override fun retry() = Unit

    @Composable
    override fun Frame(modifier: Modifier) {
        AsyncImage(
            model = ImageRequest.Builder(LocalContext.current)
                .data(url)
                .videoFrameMillis(frameMs)
                .decoderFactory(VideoFrameDecoder.Factory())
                .build(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier,
        )
    }
}

@OptIn(UnstableApi::class)
internal fun defaultHitExoPlayer(context: Context): ExoPlayer =
    ExoPlayer.Builder(context, DefaultRenderersFactory(context).setEnableDecoderFallback(true))
        .setMediaSourceFactory(VideoCache.mediaSourceFactory(context))
        .build()

/**
 * Reproductor sencillo de la 3.x (subida, Hits guardados, tutoriales): empieza solo cuando hay imagen, con los
 * controles de Media3 al tocar y un spinner hasta el primer fotograma. Se libera al salir de la composición.
 */
@OptIn(UnstableApi::class)
@Composable
internal fun VideoPlayer(url: String) {
    val hitPlayer = rememberHitPlayer(url, startSeconds = 0.0, loop = false)
    LaunchedEffect(hitPlayer, hitPlayer.isLoading) {
        if (!hitPlayer.isLoading && !hitPlayer.isPlaying) hitPlayer.toggle()
    }
    val alpha by animateFloatAsState(if (hitPlayer.isLoading) 0f else 1f, tween(HitPlayer.FADE_MS), label = "videoPlayer")
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        hitPlayer.LegacyFrame(Modifier.fillMaxSize().alpha(alpha))
        if (hitPlayer.isLoading) {
            HbTheme(darkTheme = true) { HbSpinner() }
        }
    }
}
