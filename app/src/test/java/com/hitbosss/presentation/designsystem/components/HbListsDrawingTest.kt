package com.hitbosss.presentation.designsystem.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import coil.Coil
import com.hitbosss.presentation.designsystem.HbSheet
import com.hitbosss.presentation.designsystem.HbTestImages
import com.hitbosss.presentation.designsystem.Shown
import com.hitbosss.presentation.designsystem.hbTestImageLoader
import com.hitbosss.presentation.designsystem.rememberShownInteraction
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.LightHbColors
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Lo que solo se ve pintando (F1.6a): frame a frame con el reloj parado (el primer frame del avatar con la foto en la
 * caché) y el orden de dibujo de filas pegadas (el anillo de foco). Se pinta la vista raíz en un `Bitmap`
 * (`captureToImage` no termina con el reloj parado ni, aquí, con el anillo de foco simulado).
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
class HbListsDrawingTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Before
    fun setUpCoil() = Coil.setImageLoader(hbTestImageLoader(ApplicationProvider.getApplicationContext()))

    @After
    fun resetCoil() = Coil.reset()

    private fun drawRoot(): Bitmap {
        val root = compose.activity.findViewById<View>(android.R.id.content)
        return Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888).also { root.draw(Canvas(it)) }
    }

    private fun Bitmap.at(xDp: Float, yDp: Float): Int = getPixel((xDp * DENSITY).toInt(), (yDp * DENSITY).toInt())

    /** Pinta un avatar L de [photoUrl] en el frame 1 y devuelve un píxel de su borde izquierdo en los 5 siguientes. */
    private fun avatarFrames(photoUrl: String): List<Int> {
        compose.mainClock.autoAdvance = false
        var show by mutableStateOf(false)
        compose.setContent {
            HbTheme(darkTheme = false) {
                Box(Modifier.size(56.dp)) { if (show) HbAvatar("iker_sola", photoUrl, HbAvatarSize.L) }
            }
        }
        compose.mainClock.advanceTimeByFrame()
        show = true
        return List(5) {
            compose.mainClock.advanceTimeByFrame()
            drawRoot().at(6f, 28f)
        }
    }

    @Test
    fun `con la foto en la cache en memoria el avatar no pinta las iniciales en ningun frame`() {
        val initials = LightHbColors.bgInverse.toArgb()
        val frames = avatarFrames(HbTestImages.PHOTO_CACHED)

        frames.forEachIndexed { i, pixel -> assertNotEquals("frame ${i + 1}", hex(initials), hex(pixel)) }
        assertNotEquals(hex(WHITE), hex(frames.last()))
    }

    @Test
    fun `si la foto falla se quedan las iniciales`() {
        val frames = avatarFrames(HbTestImages.BROKEN)

        assertEquals(hex(LightHbColors.bgInverse.toArgb()), hex(frames.last()))
    }

    /** Dos filas pegadas en una columna con la primera enfocada; devuelve la pantalla pintada (hoja en 0, 0; margen 16). */
    private fun stacked(first: @Composable (Modifier) -> Unit, second: @Composable (Modifier) -> Unit): Bitmap {
        compose.setContent {
            HbSheet(390.dp, 200.dp) {
                Column(Modifier.padding(16.dp)) {
                    first(Modifier.width(358.dp))
                    second(Modifier.width(358.dp))
                }
            }
        }
        compose.waitForIdle()
        return drawRoot()
    }

    @Test
    fun `el anillo de foco de una fila no lo tapa la fila siguiente`() {
        val focus = LightHbColors.borderFocus.toArgb()
        val sheet = stacked(
            first = { HbListItem("Editar perfil", {}, it, interactionSource = rememberShownInteraction(Shown.Focused)) },
            second = { HbListItem("Idioma", {}, it, value = "Español") },
        )

        // Fila de 56 en y 16: anillo de 2 por fuera, arriba en y 14–16 y abajo en y 72–74 (encima de la fila 2).
        assertEquals(hex(focus), hex(sheet.at(100f, 15f)))
        assertEquals(hex(focus), hex(sheet.at(100f, 73f)))
        assertFalse(hex(sheet.at(100f, 80f)) == hex(focus))
    }

    @Test
    fun `el anillo de foco de una opcion no lo tapa la opcion siguiente aunque vayan pegadas`() {
        val focus = LightHbColors.borderFocus.toArgb()
        val sheet = stacked(
            first = { HbOptionRow("Hombre", false, {}, it, interactionSource = rememberShownInteraction(Shown.Focused)) },
            second = { HbOptionRow("Mujer", true, {}, it) },
        )

        assertEquals(hex(focus), hex(sheet.at(100f, 73f)))
    }

    // Radio y Checkbox no tienen fondo: la opción siguiente no tapa nada (comprobado, sin zIndex).
    @Test
    fun `el anillo de foco del radio se ve entero con otro radio pegado debajo`() {
        val radios = stacked(
            first = { HbRadioButton(false, {}, "Hombre", it, interactionSource = rememberShownInteraction(Shown.Focused)) },
            second = { HbRadioButton(true, {}, "Mujer", it) },
        )

        assertEquals(hex(LightHbColors.borderFocus.toArgb()), hex(radios.at(100f, 65f)))
    }

    @Test
    fun `el anillo de foco de la casilla se ve entero con otra casilla pegada debajo`() {
        val boxes = stacked(
            first = { HbCheckbox(false, {}, "Acepto", it, interactionSource = rememberShownInteraction(Shown.Focused)) },
            second = { HbCheckbox(true, {}, "Acepto", it) },
        )

        assertEquals(hex(LightHbColors.borderFocus.toArgb()), hex(boxes.at(100f, 37f)))
    }

    private fun hex(argb: Int) = String.format("#%06X", argb and 0xFFFFFF)

    private companion object {
        const val DENSITY = 3f
        const val WHITE = 0xFFFFFFFF.toInt()
    }
}
