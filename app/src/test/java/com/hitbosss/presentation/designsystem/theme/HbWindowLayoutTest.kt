package com.hitbosss.presentation.designsystem.theme

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertLeftPositionInRootIsEqualTo
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Clase de ventana (adaptive.md) y contenido centrado con 480 dp como mucho en ventanas anchas (B32). */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HbWindowLayoutTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `los cortes de ancho son 600, 840 y 1200 y el alto compact es menos de 480`() {
        assertEquals(HbWidthClass.Compact, HbWindowLayout.of(599, 900).width)
        assertEquals(HbWidthClass.Medium, HbWindowLayout.of(600, 900).width)
        assertEquals(HbWidthClass.Medium, HbWindowLayout.of(839, 900).width)
        assertEquals(HbWidthClass.Expanded, HbWindowLayout.of(840, 900).width)
        assertEquals(HbWidthClass.Large, HbWindowLayout.of(1200, 900).width)
        assertTrue(HbWindowLayout.of(915, 479).heightCompact)
        assertFalse(HbWindowLayout.of(390, 480).heightCompact)
    }

    @Test
    fun `en compact el contenido va a todo el ancho y en las demas, como mucho a 480`() {
        assertNull(HbWindowLayout.of(599, 900).contentMaxWidth)
        assertEquals(480.dp, HbWindowLayout.of(600, 900).contentMaxWidth)
        assertEquals(480.dp, HbWindowLayout.of(1280, 800).contentMaxWidth)
    }

    private fun showWindow() {
        compose.setContent {
            HbTheme {
                HbWindow {
                    val layout = LocalHbWindowLayout.current
                    Box(Modifier.fillMaxSize().testTag("content:${layout.width}"))
                }
            }
        }
    }

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun `en un movil el contenido ocupa todo el ancho`() {
        showWindow()
        compose.onNodeWithTag("content:Compact").assertWidthIsEqualTo(390.dp).assertLeftPositionInRootIsEqualTo(0.dp)
    }

    @Test
    @Config(qualifiers = "es-rES-w840dp-h1000dp-xxhdpi")
    fun `en una ventana ancha el contenido mide 480 y va centrado`() {
        showWindow()
        compose.onNodeWithTag("content:Expanded").assertWidthIsEqualTo(480.dp).assertLeftPositionInRootIsEqualTo(180.dp)
    }

    @Test
    @Config(qualifiers = "es-rES-w600dp-h900dp-xxhdpi")
    fun `desde 600 de ancho ya va centrado`() {
        showWindow()
        compose.onNodeWithTag("content:Medium").assertWidthIsEqualTo(480.dp).assertLeftPositionInRootIsEqualTo(60.dp)
    }

    /** Color de la esquina superior izquierda (fuera de la columna), con la vista raíz pintada en un `Bitmap`. */
    private fun sideColor(): Int {
        compose.waitForIdle()
        val root = compose.activity.findViewById<View>(android.R.id.content)
        val bitmap = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888).also { root.draw(Canvas(it)) }
        return bitmap.getPixel(4, 4)
    }

    @Test
    @Config(qualifiers = "es-rES-w840dp-h1000dp-mdpi")
    fun `fuera de la columna se ve bg canvas salvo que la pantalla pida otro fondo y vuelve al quitarlo`() {
        var dark by mutableStateOf(true)
        compose.setContent {
            HbTheme(darkTheme = false) {
                HbWindow {
                    if (dark) HbWindowBackdrop(Color.Black)
                    Box(Modifier.fillMaxSize())
                }
            }
        }

        assertEquals(Color.Black.toArgb(), sideColor())
        dark = false
        assertEquals(LightHbColors.bgCanvas.toArgb(), sideColor())
    }
}
