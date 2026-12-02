package com.hitbosss.presentation.feature.forceupdate

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.HbWindow
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * «Pantalla / Bloqueo» · Actualización obligatoria (login.md LOG-10.1) con los insets de su marco del Figma Android
 * (barra de estado de 40; «Contenido» llega hasta abajo): capturas en claro y oscuro, letra grande y el botón que abre
 * Play.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ForceUpdateScreenTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private var updates = 0

    private fun show() {
        compose.runOnUiThread { WindowCompat.setDecorFitsSystemWindows(compose.activity.window, false) }
        compose.setContent {
            HbTheme {
                HbWindow { ForceUpdateScreen(onUpdate = { updates++ }) }
            }
        }
        compose.runOnUiThread {
            val decor = compose.activity.window.decorView
            val density = decor.resources.displayMetrics.density
            val insets = WindowInsetsCompat.Builder()
                .setInsets(WindowInsetsCompat.Type.statusBars(), Insets.of(0, (40 * density).toInt(), 0, 0))
                .build()
            ViewCompat.dispatchApplyWindowInsets(decor, insets)
        }
        compose.waitForIdle()
    }

    @Test @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun light() {
        show()
        compose.onRoot().captureRoboImage()
    }

    @Test @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun dark() {
        show()
        compose.onRoot().captureRoboImage()
    }

    /** Letra al 200 %: el bloque se desplaza en vez de cortarse. */
    @Test @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi", fontScale = 2f)
    fun largeFontLight() {
        show()
        compose.onRoot().captureRoboImage()
    }

    @Test @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun `el boton Actualizar pide abrir la tienda`() {
        show()

        compose.onNodeWithText("Actualizar", ignoreCase = true).performClick()

        assertEquals(1, updates)
    }
}
