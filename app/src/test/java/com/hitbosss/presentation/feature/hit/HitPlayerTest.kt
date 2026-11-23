package com.hitbosss.presentation.feature.hit

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.media3.exoplayer.ExoPlayer
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * [rememberHitPlayer] con un ExoPlayer de verdad (sin red: el vídeo no carga): empieza en pausa en el segundo pedido y
 * se libera al salir de la composición (salir de Ver Hit o cerrar Comprobar peso no deja audio de fondo).
 */
@RunWith(AndroidJUnit4::class)
class HitPlayerTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `empieza en pausa en el inicio pedido y se libera al salir de la composicion`() {
        var shown by mutableStateOf(true)
        var hitPlayer: HitPlayer? = null
        var exoPlayer: ExoPlayer? = null
        compose.setContent {
            if (shown) {
                hitPlayer = rememberHitPlayer(
                    url = "https://cdn.test/v.mp4",
                    startSeconds = 11.0,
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
}
