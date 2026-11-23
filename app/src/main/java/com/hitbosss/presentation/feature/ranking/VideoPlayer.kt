package com.hitbosss.presentation.feature.ranking

import androidx.annotation.OptIn
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.hitbosss.R

// Reproductor de la 3.x (lo usan la subida, los Hits guardados y los tutoriales). Se quedó aquí al borrar el modal de
// Hits del ranking de la 3.x (F4.2a); F4.4 lo mueve a un sitio compartido para Ver Hit (ranking.md «Código Android»).

/** ExoPlayer envuelto en PlayerView — equivalente a AVPlayer + AVPlayerViewController de iOS. */
@OptIn(UnstableApi::class)
@Composable
internal fun VideoPlayer(url: String, seekSeconds: Double, isActive: Boolean) {
    val context = LocalContext.current
    // Solo se considera "listo" cuando el PRIMER FOTOGRAMA está renderizado (no solo STATE_READY).
    // Así no se reproduce de forma invisible mientras decodifica (sobre todo HEVC de iPhone), que
    // hacía que el vídeo apareciera "ya empezado". Mirroring de iOS: seek al lift y mostrar/reproducir
    // cuando hay imagen real.
    var firstFrame by remember(url) { mutableStateOf(false) }

    val player = remember(url) {
        // Renderers con fallback de decodificador: si el decodificador (p. ej. HEVC de iPhone) falla
        // al inicializarse, intenta otro en vez de romper la reproducción ("a veces no cargan").
        val renderers = androidx.media3.exoplayer.DefaultRenderersFactory(context)
            .setEnableDecoderFallback(true)
        // MediaSource con caché en disco compartida → reapertura instantánea y arranque más rápido.
        ExoPlayer.Builder(context, renderers)
            .setMediaSourceFactory(com.hitbosss.presentation.feature.hit.VideoCache.mediaSourceFactory(context))
            .build().apply {
            setMediaItem(MediaItem.fromUri(url))
            repeatMode = Player.REPEAT_MODE_OFF // iOS no hace loop
            playWhenReady = false
            // Seek al instante del lift (performedAt en segundos) ANTES de preparar → el primer fotograma
            // ya sale en el lift, no al principio (mirroring de iOS). El caso "performedAt fuera del recorte"
            // se corrige abajo cuando ya se conoce la duración.
            seekTo((seekSeconds * 1000).toLong().coerceAtLeast(0L))
            prepare()
        }
    }

    // Si el lift cae al final/fuera del clip (recorte), arrancar desde el principio en vez de quedar "ya acabado".
    var fixedOvershoot by remember(url) { mutableStateOf(false) }
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                if (state == Player.STATE_READY && !fixedOvershoot) {
                    fixedOvershoot = true
                    val dur = player.duration
                    if (dur > 0 && player.currentPosition >= dur - 300) player.seekTo(0)
                }
            }
            // El primer fotograma decodificado y mostrado en la superficie (también en pausa tras el seek).
            override fun onRenderedFirstFrame() { firstFrame = true }
        }
        player.addListener(listener)
        onDispose {
            player.removeListener(listener)
            player.release()
        }
    }

    // Reproduce solo cuando hay imagen y la página está activa (iOS: play() tras isPlaybackLikelyToKeepUp).
    LaunchedEffect(isActive, firstFrame) {
        player.playWhenReady = isActive && firstFrame
        if (!isActive) player.pause()
    }

    // Crossfade del vídeo cuando aparece el primer fotograma (iOS: opacity 0->1 easeIn 0.2s)
    val videoAlpha by animateFloatAsState(targetValue = if (firstFrame) 1f else 0f, animationSpec = tween(200), label = "videoAlpha")

    AndroidView(
        factory = { ctx ->
            // PlayerView con TextureView (layout XML) para que el alpha/crossfade funcione.
            (android.view.LayoutInflater.from(ctx).inflate(R.layout.view_hit_player, null) as PlayerView).apply {
                this.player = player
                // Controles ocultos durante la reproducción; aparecen al tocar el vídeo (no auto-show).
                controllerAutoShow = false
                hideController()
            }
        },
        modifier = Modifier.fillMaxSize().alpha(videoAlpha),
    )

    // Placeholder mientras carga (iOS: rect gris + ProgressView)
    if (!firstFrame) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = Color.White)
        }
    }
}


