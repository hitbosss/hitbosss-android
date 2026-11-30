package com.hitbosss.presentation.feature.hit

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import android.graphics.SurfaceTexture
import android.view.TextureView
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import android.view.View
import android.view.ViewGroup
import androidx.media3.ui.PlayerView
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * [rememberHitPlayer] con un ExoPlayer de verdad (sin red: el vídeo no carga): empieza en pausa en el segundo pedido,
 * no carga hasta tener superficie (F15.27) y se libera al salir de la composición (salir de Ver Hit o cerrar Comprobar
 * peso no deja audio de fondo).
 */
@RunWith(AndroidJUnit4::class)
class HitPlayerTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `empieza en pausa en el inicio pedido y se libera al salir de la composicion`() {
        var shown by mutableStateOf(true)
        var hitPlayer: HitPlayer? = null
        var exoPlayer: ExoPlayer? = null
        compose.setContent {
            if (shown) {
                hitPlayer = rememberHitPlayer(
                    url = "https://cdn.test/v.mp4",
                    clip = HitClip(11.0),
                    loop = true,
                    factory = { context -> ExoPlayer.Builder(context).build().also { exoPlayer = it } },
                )
            }
        }
        compose.waitForIdle()

        val player = checkNotNull(exoPlayer)
        assertFalse(player.playWhenReady)
        assertEquals(11_000L, player.currentPosition)
        assertFalse(hitPlayer!!.isReleased)
        assertFalse(hitPlayer!!.isPlaying)

        shown = false
        compose.waitForIdle()

        assertTrue(hitPlayer!!.isReleased)
        // Liberado, ya no hace nada (ni reproduce).
        hitPlayer!!.toggle()
        assertFalse(hitPlayer!!.isPlaying)
    }

    @Test
    fun `con fin, el video se corta en el fin del tramo`() {
        var exoPlayer: ExoPlayer? = null
        compose.setContent {
            rememberHitPlayer(
                url = "https://cdn.test/v.mp4",
                clip = HitClip(0.0, 11.0),
                loop = false,
                factory = { context -> ExoPlayer.Builder(context).build().also { exoPlayer = it } },
            )
        }
        compose.waitForIdle()

        val player = checkNotNull(exoPlayer)
        assertEquals(0L, player.currentPosition)
        val clipping = checkNotNull(player.currentMediaItem).clippingConfiguration
        assertEquals(0L, clipping.startPositionMs)
        assertEquals(11_000L, clipping.endPositionMs)
    }

    @Test
    fun `sin fin, el video sigue hasta el final`() {
        var exoPlayer: ExoPlayer? = null
        compose.setContent {
            rememberHitPlayer(
                url = "https://cdn.test/v.mp4",
                clip = HitClip(11.0),
                loop = true,
                factory = { context -> ExoPlayer.Builder(context).build().also { exoPlayer = it } },
            )
        }
        compose.waitForIdle()

        val clipping = checkNotNull(checkNotNull(exoPlayer).currentMediaItem).clippingConfiguration
        assertEquals(C.TIME_END_OF_SOURCE, clipping.endPositionMs)
    }

    @Test
    fun `no se prepara hasta que hay superficie (el primer fotograma en pausa se pinta en ella)`() {
        var exoPlayer: ExoPlayer? = null
        compose.setContent {
            rememberHitPlayer(
                url = "https://cdn.test/v.mp4",
                clip = HitClip(11.0),
                loop = true,
                factory = { context -> ExoPlayer.Builder(context).build().also { exoPlayer = it } },
            )
        }
        compose.waitForIdle()

        val player = checkNotNull(exoPlayer)
        // Sin el Frame en pantalla (sin superficie): ni carga ni arranca el decodificador.
        assertEquals(Player.STATE_IDLE, player.playbackState)

        // Lo que hace el PlayerView del Frame: le da su TextureView, que tiene superficie al dibujarse por primera vez.
        val textureView = TextureView(ApplicationProvider.getApplicationContext())
        compose.runOnIdle { player.setVideoTextureView(textureView) }
        compose.waitForIdle()
        assertEquals(Player.STATE_IDLE, player.playbackState)

        val texture = SurfaceTexture(false)
        val surfaceListener = checkNotNull(textureView.surfaceTextureListener)
        compose.runOnIdle { surfaceListener.onSurfaceTextureAvailable(texture, 1092, 1941) }
        compose.waitForIdle()

        // Con superficie: prepara (cargando) en pausa y en el inicio del tramo.
        assertEquals(Player.STATE_BUFFERING, player.playbackState)
        assertFalse(player.playWhenReady)
        assertEquals(11_000L, player.currentPosition)
        texture.release()
    }

    @Test
    fun `si cambia el tramo en el mismo sitio, el Frame pasa al reproductor nuevo`() {
        var clip by mutableStateOf(HitClip(11.0))
        val players = mutableListOf<ExoPlayer>()
        compose.setContent {
            val hitPlayer = rememberHitPlayer(
                url = "https://cdn.test/v.mp4",
                clip = clip,
                loop = true,
                factory = { context -> ExoPlayer.Builder(context).build().also { players += it } },
            )
            hitPlayer.Frame(Modifier.size(100.dp))
        }
        compose.waitForIdle()
        assertTrue(playerView().player === players.single())

        // Recarga con otros segmentos: otro reproductor en el mismo sitio, que recibe la superficie del Frame.
        clip = HitClip(5.0)
        compose.waitForIdle()

        assertEquals(2, players.size)
        assertTrue(playerView().player === players.last())
        assertEquals(5_000L, players.last().currentPosition)
    }

    private fun playerView(): PlayerView = checkNotNull(findPlayerView(compose.activity.window.decorView))

    private fun findPlayerView(view: View): PlayerView? = when (view) {
        is PlayerView -> view
        is ViewGroup -> (0 until view.childCount).firstNotNullOfOrNull { findPlayerView(view.getChildAt(it)) }
        else -> null
    }
}
