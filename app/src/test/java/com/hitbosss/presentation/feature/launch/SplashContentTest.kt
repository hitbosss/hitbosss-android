package com.hitbosss.presentation.feature.launch

import android.view.View
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * El reloj del splash con el reloj de Compose congelado (login.md ANI-SPL, notas 4–7): navega cuando acaban la
 * animación y la decisión (lo último que llegue, una sola vez), el háptico suena una vez en el impacto y con «Quitar
 * animaciones» (o ya vista en este proceso) no hay animación ni espera.
 */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
class SplashContentTest {

    @get:Rule
    val compose = createComposeRule()

    private val finished = mutableListOf<LaunchTarget>()
    private var impacts = 0
    private var target by mutableStateOf(LaunchTarget.LOADING)

    private fun show(motion: SplashMotion, initial: LaunchTarget) {
        target = initial
        compose.mainClock.autoAdvance = false
        compose.setContent {
            SplashContent(
                target = target,
                motion = motion,
                version = "4.0.0",
                onImpact = { impacts++ },
                onFinished = { finished += it },
            )
        }
    }

    /** Avanza el reloj hasta [ms] desde el primer frame. */
    private var now = 0L

    private fun advanceTo(ms: Long) {
        compose.mainClock.advanceTimeBy(ms - now)
        now = ms
    }

    @Test
    fun `con la animacion entera no navega hasta 1,7 s aunque el destino ya este decidido`() {
        show(SplashMotion.Full, LaunchTarget.MAIN)

        advanceTo(580)
        assertEquals(0, impacts)
        advanceTo(700)
        assertEquals(1, impacts)
        advanceTo(1650)
        assertTrue(finished.isEmpty())
        advanceTo(1800)
        assertEquals(listOf(LaunchTarget.MAIN), finished)

        advanceTo(4000)
        assertEquals(listOf(LaunchTarget.MAIN), finished)
        assertEquals(1, impacts)
    }

    @Test
    fun `si la decision tarda se queda en el ultimo fotograma y navega en cuanto llega`() {
        show(SplashMotion.Full, LaunchTarget.LOADING)

        advanceTo(3000)
        assertTrue(finished.isEmpty())
        compose.runOnUiThread {
            target = LaunchTarget.COMPLETE_PROFILE
            // Con el reloj parado nadie avisa del cambio hecho fuera de la composición: se avisa a mano.
            Snapshot.sendApplyNotifications()
        }
        advanceTo(3050)

        assertEquals(listOf(LaunchTarget.COMPLETE_PROFILE), finished)
    }

    @Test
    fun `con Quitar animaciones no hay animacion ni haptico y navega en cuanto hay destino`() {
        show(SplashMotion.Reduced, LaunchTarget.WELCOME)

        advanceTo(50)
        assertEquals(listOf(LaunchTarget.WELCOME), finished)
        advanceTo(2000)
        assertEquals(listOf(LaunchTarget.WELCOME), finished)
        assertEquals(0, impacts)
    }

    @Test
    fun `sin animacion (ya vista en este proceso) navega en cuanto hay destino`() {
        show(SplashMotion.None, LaunchTarget.FORCE_UPDATE)

        advanceTo(50)

        assertEquals(listOf(LaunchTarget.FORCE_UPDATE), finished)
        assertEquals(0, impacts)
    }

    @Test
    fun `TalkBack lo lee como HitBosss`() {
        show(SplashMotion.None, LaunchTarget.LOADING)
        advanceTo(50)

        compose.onNodeWithContentDescription("HitBosss").assertExists()
        // La versión y el lema no se leen sueltos.
        compose.onNodeWithText("4.0.0", substring = true).assertDoesNotExist()
        compose.onNodeWithText("Demuestra", substring = true, ignoreCase = true).assertDoesNotExist()
    }

    @Test
    fun `el haptico del impacto no falla sin vibrador ni permiso`() {
        var view: View? = null
        compose.setContent { view = LocalView.current }
        compose.waitForIdle()

        // El manifest no pide VIBRATE y el dispositivo de Robolectric no tiene vibrador: no hace nada, sin excepción.
        compose.runOnIdle { checkNotNull(view).performSplashImpact() }
    }
}
