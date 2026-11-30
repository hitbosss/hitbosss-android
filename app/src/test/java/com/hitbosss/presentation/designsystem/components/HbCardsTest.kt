package com.hitbosss.presentation.designsystem.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.ComponentDialog
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import coil.Coil
import com.hitbosss.presentation.designsystem.HbTestImages
import com.hitbosss.presentation.designsystem.hbTestImageLoader
import com.hitbosss.presentation.designsystem.theme.DarkHbColors
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.LightHbColors
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog

/**
 * Comportamiento de las tarjetas del DS (F1.6b): Stat, Ficha de estadísticas, Hero (con su indicador de página) y el
 * visor de la foto de perfil (cierre con la X, atrás y deslizando de verdad sobre la ventana del diálogo).
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
class HbCardsTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Before
    fun setUpCoil() = Coil.setImageLoader(hbTestImageLoader(ApplicationProvider.getApplicationContext()))

    @After
    fun resetCoil() = Coil.reset()

    private fun hasRole(role: Role) = SemanticsMatcher.expectValue(SemanticsProperties.Role, role)

    /** Color en (x, y) dp de la vista raíz pintada en un `Bitmap` (`captureToImage` se agota en Robolectric). */
    private fun pixelAt(xDp: Float, yDp: Float): Int {
        compose.waitForIdle()
        val root = compose.activity.findViewById<View>(android.R.id.content)
        val bitmap = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888).also { root.draw(Canvas(it)) }
        return bitmap.getPixel((xDp * DENSITY).toInt(), (yDp * DENSITY).toInt())
    }

    // --- Stat ---

    @Test
    fun `el stat se lee en un solo nodo con etiqueta, cifra y unidad`() {
        compose.setContent {
            HbTheme {
                HbStat("180", label = "Peso levantado", unit = "kg", modifier = Modifier.testTag("a"))
                HbStat("90,2", label = "HitPoints", unit = "HP", unitDescription = "HitPoints", modifier = Modifier.testTag("b"))
                HbStat("#7", modifier = Modifier.testTag("c"))
            }
        }

        compose.onNodeWithTag("a").assert(hasContentDescription("Peso levantado: 180 kg"))
        compose.onNodeWithTag("b").assert(hasContentDescription("HitPoints: 90,2 HitPoints"))
        compose.onNodeWithTag("c").assert(hasContentDescription("#7"))
        // Los textos no se anuncian sueltos.
        compose.onAllNodesWithText("180", substring = true).assertCountEquals(0)
    }

    // --- Ficha de estadísticas ---

    @Test
    fun `la ficha se lee en tres nodos y no tiene nada tocable`() {
        compose.setContent {
            HbTheme {
                HbStatsCard(HbStatsUnit.KG, "1.269,8", 9, shares(49, 26), "Peso muerto", "262,5 kg")
            }
        }

        compose.onNodeWithContentDescription("Peso total acumulado: 1.269,8 kilos, En 9 ejercicios").assertExists()
        compose.onNodeWithContentDescription("PowerHIT: 49 %, CrossHIT: 26 %").assertExists()
        compose.onNodeWithContentDescription("Ejercicio estrella: Peso muerto, 262,5 kg").assertExists()
        compose.onAllNodes(hasClickAction()).assertCountEquals(0)
    }

    @Test
    fun `la ficha cambia la etiqueta y la unidad con la variante y pone el singular`() {
        var unit by mutableStateOf(HbStatsUnit.HP)
        compose.setContent { HbTheme { HbStatsCard(unit, "12.000", 1, shares(100, 0), "Sentadilla", "1.980 HP") } }

        compose.onNodeWithContentDescription("HitPoints totales acumulados: 12.000 HitPoints, En 1 ejercicio").assertExists()
        unit = HbStatsUnit.LBS
        compose.onNodeWithContentDescription("Peso total acumulado: 12.000 libras, En 1 ejercicio").assertExists()
    }

    @Test
    fun `la barra reparte el ancho en proporcion a los porcentajes aunque no sumen 100`() {
        compose.setContent {
            HbTheme(darkTheme = false) {
                Box(Modifier.testTag("card").width(358.dp)) {
                    HbStatsCard(HbStatsUnit.KG, "100", 2, shares(30, 10), "Sentadilla", "75 kg")
                }
            }
        }

        // Barra de 324 desde x 17 en y 101–109: 30 : 10 = 75 % rojo (hasta x 260) y 25 % negro.
        assertEquals(LightHbColors.bgBrand.toArgb(), pixelAt(250f, 105f))
        assertEquals(LightHbColors.bgInverse.toArgb(), pixelAt(270f, 105f))
        assertEquals(LightHbColors.bgInverse.toArgb(), pixelAt(335f, 105f))
    }

    // --- Hero e indicador ---

    @Test
    fun `el hero es un encabezado, anuncia el paso y Ver todos se toca en 48`() {
        var seeAll = 0
        compose.setContent {
            HbTheme {
                HbHero("PowerHit", "Sentadilla", "1.412 competidores", onSeeAll = { seeAll++ }, pageCount = 9, currentPage = 1)
            }
        }

        compose.onNode(isHeading()).assert(hasContentDescription("PowerHit, Sentadilla, 1.412 competidores"))
        compose.onNodeWithContentDescription("2 de 9").assertExists()
        val button = compose.onNodeWithText("VER TODOS", useUnmergedTree = false)
        button.assert(hasRole(Role.Button)).performClick()
        assertEquals(1, seeAll)
        // La píldora mide 36 de alto: un toque 5 dp por encima de su borde también cuenta (zona de 48).
        button.performTouchInput { click(Offset(centerX, -5.dp.toPx())) }
        assertEquals(2, seeAll)
    }

    @Test
    fun `el hero sin pasos no pinta indicador y es oscuro aunque el tema sea claro`() {
        compose.setContent {
            HbTheme(darkTheme = false) {
                HbHero("Sumatorio", "Powerhit", "874 competidores · 3 ejercicios", onSeeAll = {})
            }
        }

        compose.onNodeWithContentDescription("1 de", substring = true).assertDoesNotExist()
        assertEquals(DarkHbColors.bgCanvas.toArgb(), pixelAt(200f, 5f))
    }

    @Test
    fun `el titulo del hero parte en la columna de 183 como el Figma`() {
        var title by mutableStateOf("Peso muerto sumo")
        compose.setContent { HbTheme { Box(Modifier.width(390.dp)) { HbHero("PowerHit", title, "1.412 competidores", onSeeAll = {}) } } }

        // Bloque de texto (sin el padding): overline 16 + título 40 por línea + subtítulo 20.
        val twoLines = (16 + 80 + 20).dp
        val oneLine = (16 + 40 + 20).dp
        for ((t, height) in listOf(
            "Peso muerto sumo" to twoLines, // «PESO MUERTO» / «SUMO»
            "Sumo Deadlift" to twoLines, // «SUMO» / «DEADLIFT»
            "Peso muerto" to oneLine, // 182 de 183: el más largo que el Figma deja en una línea
            "Clean & Jerk" to oneLine,
            "Bench press" to oneLine,
        )) {
            title = t
            compose.onNode(isHeading()).assertHeightIsEqualTo(height)
        }
    }

    @Test
    fun `el indicador mide 20 mas 8 por paso`() {
        var count by mutableIntStateOf(1)
        compose.setContent { HbTheme { HbPageIndicator(count, currentPage = 0, modifier = Modifier.testTag("pi")) } }

        for (n in listOf(1, 3, 9, 13)) {
            count = n
            compose.onNodeWithTag("pi").assertWidthIsEqualTo((20 + (n - 1) * 8).dp)
        }
    }

    @Test
    fun `el indicador no admite mas de 13 pasos`() {
        assertThrows(IllegalArgumentException::class.java) {
            compose.setContent { HbTheme { HbPageIndicator(14, currentPage = 0) } }
        }
    }

    // --- Visor de la foto ---

    private var closed = 0
    private var viewProfile = 0

    private fun showViewer(origin: HbPhotoViewerOrigin = HbPhotoViewerOrigin.Ranking) {
        compose.setContent {
            HbTheme {
                HbProfilePhotoViewer(
                    photoUrl = HbTestImages.PHOTO,
                    origin = origin,
                    onClose = { closed++ },
                    username = "TOMAS_REY",
                    detail = "ES · Élite · #1 en Sentadilla",
                    ring = HbAvatarRing.Gold,
                    onViewProfile = { viewProfile++ },
                )
            }
        }
    }

    private val photo get() = compose.onNodeWithContentDescription("Foto de TOMAS_REY")

    /** Arrastra la foto en vertical [fraction] del alto de la pantalla en [millis] ms. */
    private fun drag(fraction: Float, millis: Long) {
        photo.performTouchInput {
            val distance = SCREEN_HEIGHT.dp.toPx() * fraction
            swipe(start = center, end = center + Offset(0f, distance), durationMillis = millis)
        }
        compose.waitForIdle()
    }

    @Test
    fun `el visor se cierra con la X y Ver perfil abre la ficha`() {
        showViewer()

        photo.assert(hasRole(Role.Image))
        compose.onNodeWithText("TOMAS_REY").assertExists()
        compose.onNodeWithText("VER PERFIL").performClick()
        assertEquals(1, viewProfile)
        compose.onNodeWithContentDescription("Cerrar").assert(hasRole(Role.Button)).performClick()
        assertEquals(1, closed)
    }

    @Test
    fun `el visor desde el perfil solo tiene la foto y la X`() {
        showViewer(HbPhotoViewerOrigin.Profile)

        photo.assertExists()
        compose.onNodeWithText("TOMAS_REY").assertDoesNotExist()
        compose.onNodeWithText("VER PERFIL").assertDoesNotExist()
        compose.onNodeWithContentDescription("Cerrar").assertExists()
    }

    @Test
    fun `atras del sistema cierra el visor`() {
        showViewer()

        compose.runOnUiThread { (ShadowDialog.getLatestDialog() as ComponentDialog).onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
        assertEquals(1, closed)
    }

    @Test
    fun `la ventana del visor no tiene velo y pone iconos claros en las barras`() {
        showViewer()

        val window = ShadowDialog.getLatestDialog().window!!
        assertEquals(0f, window.attributes.dimAmount)
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        assertFalse(controller.isAppearanceLightStatusBars)
        assertFalse(controller.isAppearanceLightNavigationBars)
    }

    @Test
    fun `deslizar despacio mas de un cuarto de la pantalla hacia abajo cierra el visor`() {
        showViewer()

        drag(fraction = 0.4f, millis = 1500)
        assertEquals(1, closed)
    }

    @Test
    fun `un golpe rapido hacia abajo cierra el visor aunque recorra poco`() {
        showViewer()

        drag(fraction = 0.1f, millis = 60)
        assertEquals(1, closed)
    }

    @Test
    fun `un arrastre corto y lento mueve la foto, no cierra y la foto vuelve a su sitio`() {
        showViewer()
        val top = photo.fetchSemanticsNode().boundsInRoot.top
        var step = 0f

        // Dos pasos lentos de 40 dp (el primero pasa el umbral de arrastre): la foto sigue al dedo.
        photo.performTouchInput {
            step = 40.dp.toPx()
            down(center)
            moveBy(Offset(0f, step), delayMillis = 300)
            moveBy(Offset(0f, step), delayMillis = 300)
        }
        compose.waitForIdle()
        val moved = photo.fetchSemanticsNode().boundsInRoot.top - top
        assertTrue("la foto bajó $moved px", moved > step && moved <= 2 * step)

        photo.performTouchInput { up() }
        compose.waitForIdle()
        assertEquals(0, closed)
        assertEquals(top, photo.fetchSemanticsNode().boundsInRoot.top, 0.5f)
    }

    @Test
    fun `arrastrar hacia arriba no cierra el visor`() {
        showViewer()

        drag(fraction = -0.4f, millis = 1500)
        assertEquals(0, closed)
    }

    private companion object {
        const val DENSITY = 3f
        const val SCREEN_HEIGHT = 844
    }
}

private fun shares(power: Int, cross: Int) =
    listOf(HbDisciplineShare(HbDiscipline.PowerHit, power), HbDisciplineShare(HbDiscipline.CrossHit, cross))
