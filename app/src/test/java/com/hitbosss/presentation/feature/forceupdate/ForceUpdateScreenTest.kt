package com.hitbosss.presentation.feature.forceupdate

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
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
 * Actualización obligatoria con el DS (sin diseño en el Figma, B6): capturas en claro y oscuro (se revisan contra los
 * tokens y el Empty State de la ficha) y el botón que abre Play.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ForceUpdateScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private var updates = 0

    private fun show() {
        compose.setContent {
            HbTheme {
                HbWindow { ForceUpdateScreen(onUpdate = { updates++ }) }
            }
        }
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
