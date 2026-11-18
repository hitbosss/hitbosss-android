package com.hitbosss.presentation.designsystem.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertTouchHeightIsEqualTo
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onChildren
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import coil.Coil
import com.hitbosss.R
import com.hitbosss.presentation.designsystem.HbTestImages
import com.hitbosss.presentation.designsystem.hbTestImageLoader
import com.hitbosss.presentation.designsystem.icons.HbFlags
import com.hitbosss.presentation.designsystem.theme.HbTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.Locale

/**
 * Comportamiento de los componentes de ranking del DS (F1.9): banderas, país, nivel, fila del ranking y «Tu posición».
 * Con gráficos nativos para que el texto mida de verdad; fotos de [hbTestImageLoader] (sin red).
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
class HbRankingTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Before
    fun setUpCoil() = Coil.setImageLoader(hbTestImageLoader(ApplicationProvider.getApplicationContext()))

    @After
    fun resetCoil() = Coil.reset()

    private fun hasRole(role: Role) = SemanticsMatcher.expectValue(SemanticsProperties.Role, role)

    // --- Banderas y país

    @Test
    fun `las 201 banderas del Figma se encuentran por su codigo, sin distinguir mayusculas ni espacios`() {
        assertEquals(201, HbFlags.codes.size)
        assertEquals(R.drawable.ic_flag_es, HbFlags.forCode("ES"))
        assertEquals(R.drawable.ic_flag_es, HbFlags.forCode(" es "))
        assertEquals(R.drawable.ic_flag_gb, HbFlags.forCode("gb"))
        HbFlags.codes.forEach { assertNotNull(it, HbFlags.forCode(it)) }
    }

    @Test
    fun `sin bandera un codigo nulo, mal formado o que el Figma no trae`() {
        listOf(null, "", "  ", "E", "ESP", "E1", "Ñ1", "XK").forEach { assertNull(it, HbFlags.forCode(it)) }
        assertEquals("XK", HbFlags.normalize("xk"))
        assertNull(HbFlags.normalize("ESP"))
    }

    @Test
    fun `el nombre del pais sale en el idioma de la app y, si no se conoce, el codigo`() {
        assertEquals("España", hbCountryName("es", Locale.forLanguageTag("es")))
        assertEquals("Reino Unido", hbCountryName("GB", Locale.forLanguageTag("es")))
        assertEquals("United Kingdom", hbCountryName("GB", Locale.forLanguageTag("en")))
        assertNull(hbCountryName(null, Locale.forLanguageTag("es")))
        assertNull(hbCountryName("ESP", Locale.forLanguageTag("es")))
    }

    @Test
    fun `la bandera mide 11 x 8 (Vaticano 9 y Nepal 7 de ancho) y no se anuncia`() {
        compose.setContent {
            HbTheme {
                Column {
                    HbFlag("ES", Modifier.testTag("es"))
                    HbFlag("VA", Modifier.testTag("va"))
                    HbFlag("NP", Modifier.testTag("np"))
                }
            }
        }

        compose.onNodeWithTag("es").assertWidthIsEqualTo(11.dp).assertHeightIsEqualTo(8.dp)
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.ContentDescription))
        compose.onNodeWithTag("va").assertWidthIsEqualTo(9.dp)
        compose.onNodeWithTag("np").assertWidthIsEqualTo(7.dp)
    }

    /**
     * Color en ([fx], [fy]) (fracciones del ancho y el alto) del nodo [tag], con la vista raíz pintada en un `Bitmap`
     * (`captureToImage` se agota en Robolectric).
     */
    private fun flagPixel(tag: String, fx: Float, fy: Float): Color {
        compose.waitForIdle()
        val box = compose.onNodeWithTag(tag).getBoundsInRoot()
        val root = compose.activity.findViewById<View>(android.R.id.content)
        val bitmap = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888).also { root.draw(Canvas(it)) }
        val density = root.resources.displayMetrics.density
        val x = (box.left + (box.right - box.left) * fx).value * density
        val y = (box.top + (box.bottom - box.top) * fy).value * density
        return Color(bitmap.getPixel(x.toInt(), y.toInt()))
    }

    /** Color de la tabla del vector (`fillColor`). */
    private fun hex(value: String) = Color(android.graphics.Color.parseColor(value))

    private fun assertColor(expected: Color, actual: Color) {
        val close = listOf(expected.red to actual.red, expected.green to actual.green, expected.blue to actual.blue)
            .all { (e, a) -> kotlin.math.abs(e - a) < 0.06f }
        assertTrue("esperado $expected, pintado $actual", close)
    }

    @Test
    fun `BH es Bahrein y BS Bahamas (el Figma las rotula al reves)`() {
        compose.setContent {
            HbTheme {
                Column {
                    HbFlag("BH", Modifier.testTag("bh").size(110.dp, 80.dp))
                    HbFlag("BS", Modifier.testTag("bs").size(110.dp, 80.dp))
                }
            }
        }

        // Bahréin: franja blanca a la izquierda y rojo a la derecha.
        assertColor(Color.White, flagPixel("bh", 0.15f, 0.5f))
        assertColor(hex("#D0091E"), flagPixel("bh", 0.8f, 0.5f))
        // Bahamas: triángulo negro a la izquierda, aguamarina arriba y oro en el centro.
        assertColor(Color.Black, flagPixel("bs", 0.12f, 0.5f))
        assertColor(hex("#00ABCB"), flagPixel("bs", 0.8f, 0.2f))
        assertColor(hex("#FBE22B"), flagPixel("bs", 0.8f, 0.5f))
    }

    @Test
    fun `el pais se lee por su nombre, sin bandera queda el codigo y sin codigo no se pinta`() {
        compose.setContent {
            HbTheme {
                Column {
                    HbCountryLabel("GB", Modifier.testTag("gb"))
                    HbCountryLabel("XK", Modifier.testTag("xk"))
                    HbCountryLabel(null, Modifier.testTag("none"))
                    HbCountryLabel("ESP", Modifier.testTag("bad"))
                }
            }
        }

        compose.onNodeWithTag("gb").assert(hasContentDescription("Reino Unido"))
        compose.onNodeWithTag("xk").assert(hasContentDescription("Kosovo"))
        // Con bandera mide 11 + 4 más que el código solo («GB» y «XK» casi igual de anchos).
        val withFlag = compose.onNodeWithTag("gb").getBoundsInRoot()
        val withoutFlag = compose.onNodeWithTag("xk").getBoundsInRoot()
        val extra = (withFlag.right - withFlag.left) - (withoutFlag.right - withoutFlag.left)
        assertTrue("diferencia $extra", extra.value in 13f..17f)
        compose.onNodeWithTag("none").assertDoesNotExist()
        compose.onNodeWithTag("bad").assertDoesNotExist()
    }

    @Test
    fun `el nivel se lee siempre con su nombre completo, tambien abreviado`() {
        compose.setContent {
            HbTheme {
                Column {
                    HbLevelLabel(HbLevel.Beginner, Modifier.testTag("full"))
                    HbLevelLabel(HbLevel.Beginner, Modifier.testTag("short"), full = false)
                }
            }
        }

        compose.onNodeWithTag("full").assert(hasContentDescription("Principiante"))
        compose.onNodeWithTag("short").assert(hasContentDescription("Principiante"))
        val full = compose.onNodeWithTag("full").getBoundsInRoot()
        val short = compose.onNodeWithTag("short").getBoundsInRoot()
        assertTrue((short.right - short.left) < (full.right - full.left))
    }

    // --- Ranking Card

    private fun setCard(
        photo: String? = null,
        country: String? = "GB",
        level: HbLevel? = HbLevel.Beginner,
        type: HbRankingCardType? = null,
        onClick: () -> Unit = {},
        onAvatarClick: (() -> Unit)? = null,
    ) {
        compose.setContent {
            HbTheme {
                HbRankingCard(
                    position = 4,
                    username = "OWEN_LIFTS",
                    profilePicUrl = photo,
                    countryCode = country,
                    primaryValue = "190",
                    primaryUnit = HbStatsUnit.KG,
                    secondaryValue = "124,1",
                    secondaryUnit = HbStatsUnit.HP,
                    onClick = onClick,
                    modifier = Modifier.testTag("row").width(358.dp),
                    type = type ?: HbRankingCardType.fromPosition(4),
                    level = level,
                    onAvatarClick = onAvatarClick,
                )
            }
        }
    }

    @Test
    fun `el tipo sale del puesto`() {
        assertEquals(HbRankingCardType.Gold, HbRankingCardType.fromPosition(1))
        assertEquals(HbRankingCardType.Silver, HbRankingCardType.fromPosition(2))
        assertEquals(HbRankingCardType.Bronze, HbRankingCardType.fromPosition(3))
        assertEquals(HbRankingCardType.Default, HbRankingCardType.fromPosition(4))
        assertEquals(HbRankingCardType.Default, HbRankingCardType.fromPosition(0))
    }

    @Test
    fun `la fila es un boton con una sola lectura - puesto, usuario, pais, nivel y cifras`() {
        var clicks = 0
        setCard(onClick = { clicks++ })

        compose.onNodeWithTag("row")
            .assert(hasContentDescription("Puesto 4, OWEN_LIFTS, Reino Unido, Principiante, 190 kilos, 124,1 HitPoints"))
            .assert(hasRole(Role.Button))
            .assert(hasClickAction())
            .performClick()
        assertEquals(1, clicks)
        // Lo de dentro no se anuncia por separado.
        compose.onNodeWithTag("row").onChildren().assertCountEquals(0)
        compose.onAllNodesWithText("OWEN_LIFTS").assertCountEquals(0)
    }

    @Test
    fun `tu fila dice tu en la lectura`() {
        setCard(type = HbRankingCardType.Mine)

        compose.onNodeWithTag("row")
            .assert(hasContentDescription("Puesto 4, tú, OWEN_LIFTS, Reino Unido, Principiante, 190 kilos, 124,1 HitPoints"))
    }

    @Test
    fun `sin pais ni nivel la lectura los omite`() {
        setCard(country = null, level = null)

        compose.onNodeWithTag("row").assert(hasContentDescription("Puesto 4, OWEN_LIFTS, 190 kilos, 124,1 HitPoints"))
    }

    @Test
    fun `la fila mide 64 mas el separador de 1`() {
        setCard()
        compose.onNodeWithTag("row").assertHeightIsEqualTo(65.dp)
    }

    @Test
    fun `la fila Mine mide 65`() {
        setCard(type = HbRankingCardType.Mine)
        compose.onNodeWithTag("row").assertHeightIsEqualTo(65.dp)
    }

    @Test
    fun `con foto, tocar el avatar abre el visor (no el Hit) y ver la foto es una accion de la lectura`() {
        var rowClicks = 0
        var avatarClicks = 0
        setCard(photo = HbTestImages.PHOTO, onClick = { rowClicks++ }, onAvatarClick = { avatarClicks++ })

        // Avatar de 48 que empieza a 56 del borde: su centro en (80, 32).
        compose.onNodeWithTag("row").performTouchInput { click(Offset(80.dp.toPx(), 32.dp.toPx())) }
        assertEquals(1, avatarClicks)
        assertEquals(0, rowClicks)

        val actions = compose.onNodeWithTag("row").fetchSemanticsNode().config
            .getOrNull(SemanticsActions.CustomActions).orEmpty()
        assertEquals(listOf("Ver foto de OWEN_LIFTS"), actions.map { it.label })
        actions.single().action()
        assertEquals(2, avatarClicks)
    }

    @Test
    fun `sin foto, el avatar no abre nada - tocarlo es tocar la fila y no hay accion de ver foto`() {
        var rowClicks = 0
        var avatarClicks = 0
        setCard(photo = null, onClick = { rowClicks++ }, onAvatarClick = { avatarClicks++ })

        compose.onNodeWithTag("row").performTouchInput { click(Offset(80.dp.toPx(), 32.dp.toPx())) }
        assertEquals(0, avatarClicks)
        assertEquals(1, rowClicks)
        assertNull(compose.onNodeWithTag("row").fetchSemanticsNode().config.getOrNull(SemanticsActions.CustomActions))
    }

    // --- Tu posición

    private fun setYourPosition(pinned: Boolean = false, onSee: () -> Unit = {}, onClick: (() -> Unit)? = null) {
        compose.setContent {
            HbTheme {
                HbYourPosition(
                    position = 16,
                    username = "MARCOS_VIDAL",
                    profilePicUrl = null,
                    countryCode = "ES",
                    primaryValue = "152,5",
                    primaryUnit = HbStatsUnit.KG,
                    secondaryValue = "90,2",
                    secondaryUnit = HbStatsUnit.HP,
                    pinned = pinned,
                    onSeeClick = onSee,
                    modifier = Modifier.testTag("zone"),
                    onClick = onClick,
                )
            }
        }
    }

    @Test
    fun `la zona mide 82 en Inicial y 91 en Fija (12 + tarjeta 66 + 4 o 12 + divisor)`() {
        setYourPosition(pinned = false)
        compose.onNodeWithTag("zone").assertHeightIsEqualTo(82.dp)
    }

    @Test
    fun `la zona Fija mide 91`() {
        setYourPosition(pinned = true)
        compose.onNodeWithTag("zone").assertHeightIsEqualTo(91.dp)
    }

    @Test
    fun `la tarjeta se lee de una vez y Ver es un boton aparte, que avisa y se toca en 48`() {
        var see = 0
        setYourPosition(onSee = { see++ })

        compose.onNodeWithContentDescription("Tu posición: puesto 16, España, 152,5 kilos, 90,2 HitPoints")
            .assert(SemanticsMatcher.keyNotDefined(SemanticsActions.OnClick))
        val see48 = compose.onNodeWithContentDescription("Ver tu puesto en la lista")
            .assert(hasRole(Role.Button))
            .assertTouchHeightIsEqualTo(48.dp)
        // El nodo de TalkBack también mide 48 o más (no solo la zona táctil ampliada por Compose).
        val bounds = see48.getBoundsInRoot()
        assertTrue("alto ${bounds.bottom - bounds.top}", bounds.bottom - bounds.top >= 48.dp)
        assertTrue("ancho ${bounds.right - bounds.left}", bounds.right - bounds.left >= 48.dp)
        see48.performClick()
        assertEquals(1, see)
    }

    @Test
    fun `con onClick la tarjeta es un boton que abre tu Hit y Ver sigue aparte`() {
        var opened = 0
        var see = 0
        setYourPosition(onSee = { see++ }, onClick = { opened++ })

        compose.onNodeWithContentDescription("Tu posición: puesto 16, España, 152,5 kilos, 90,2 HitPoints", substring = true)
            .assert(hasClickAction())
            .performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(1, opened)
        compose.onNodeWithContentDescription("Ver tu puesto en la lista").performClick()
        assertEquals(1, see)
        assertEquals(1, opened)
    }
}
