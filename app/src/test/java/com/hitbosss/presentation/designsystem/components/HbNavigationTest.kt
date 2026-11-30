package com.hitbosss.presentation.designsystem.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.SemanticsPropertiesAndroid
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTouchHeightIsEqualTo
import androidx.compose.ui.test.assertTouchWidthIsEqualTo
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.click
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hitbosss.BuildConfig
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.designsystem.theme.DarkHbColors
import com.hitbosss.presentation.designsystem.theme.HbTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog

/**
 * Comportamiento de la navegación del DS (F1.7): Header (encabezado, acciones, volver, Compact oscura y pulsable),
 * Sheet Header y la hoja modal (cerrar, asa con acciones de TalkBack, testTags de su ventana), la barra inferior
 * (pestañas, selección, posición, medidas) y la política de barras del sistema.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
class HbNavigationTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun hasRole(role: Role) = SemanticsMatcher.expectValue(SemanticsProperties.Role, role)

    /** Color en (x, y) dp de la vista raíz pintada en un `Bitmap`. */
    private fun pixelAt(xDp: Float, yDp: Float): Int {
        compose.waitForIdle()
        val root = compose.activity.findViewById<View>(android.R.id.content)
        val bitmap = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888).also { root.draw(Canvas(it)) }
        return bitmap.getPixel((xDp * DENSITY).toInt(), (yDp * DENSITY).toInt())
    }

    // --- Header ---

    @Test
    fun `el titulo del header es un encabezado y cada accion avisa al tocarla`() {
        var search = 0
        var bell = 0
        compose.setContent {
            HbTheme {
                HbHeader(
                    title = "Ranking",
                    type = HbHeaderType.Large,
                    actions = listOf(
                        HbHeaderAction(painterResource(HbIcons.Search), "Buscar", { search++ }),
                        HbHeaderAction(painterResource(HbIcons.NotificationsFill), "Notificaciones, 2 sin leer", { bell++ }, HbBadgeValue.Count(2)),
                    ),
                    windowInsets = WindowInsets(0),
                )
            }
        }

        compose.onNode(isHeading()).assert(hasText("RANKING"))
        compose.onNodeWithContentDescription("Buscar").assert(hasRole(Role.Button)).performClick()
        compose.onNodeWithContentDescription("Notificaciones, 2 sin leer").performClick()
        assertEquals(1, search)
        assertEquals(1, bell)
    }

    @Test
    fun `las acciones tienen el centro a 72 y 28 del borde derecho y se tocan en 48`() {
        compose.setContent {
            HbTheme {
                HbHeader(
                    title = "Ranking",
                    type = HbHeaderType.Large,
                    modifier = Modifier.width(390.dp),
                    actions = listOf(
                        HbHeaderAction(painterResource(HbIcons.Search), "Buscar", {}),
                        HbHeaderAction(painterResource(HbIcons.NotificationsFill), "Avisos", {}),
                    ),
                    windowInsets = WindowInsets(0),
                )
            }
        }

        val search = compose.onNodeWithContentDescription("Buscar").fetchSemanticsNode().boundsInRoot
        val bell = compose.onNodeWithContentDescription("Avisos").fetchSemanticsNode().boundsInRoot
        assertEquals((390 - 72) * DENSITY, search.center.x, 1f)
        assertEquals((390 - 28) * DENSITY, bell.center.x, 1f)
        assertEquals(28 * DENSITY, bell.center.y, 1f)
        // Círculo de 40 dentro de un hueco de 48 (zona táctil).
        compose.onNodeWithContentDescription("Avisos").assertWidthIsEqualTo(40.dp).assertTouchWidthIsEqualTo(48.dp)
        compose.onNodeWithContentDescription("Buscar").assertTouchHeightIsEqualTo(48.dp)
    }

    @Test
    fun `Nav tiene la flecha Volver que avisa, y sin onBack no se puede`() {
        var back = 0
        compose.setContent { HbTheme { HbHeader("Ajustes", HbHeaderType.Nav, onBack = { back++ }, windowInsets = WindowInsets(0)) } }

        compose.onNodeWithContentDescription("Volver").assert(hasRole(Role.Button)).performClick()
        assertEquals(1, back)
    }

    @Test
    fun `el header rechaza combinaciones que el Figma no tiene`() {
        assertThrows(IllegalArgumentException::class.java) {
            compose.setContent { HbTheme { HbHeader("Ajustes", HbHeaderType.Nav) } }
        }
    }

    @Test
    fun `el header no admite mas de dos acciones`() {
        assertThrows(IllegalArgumentException::class.java) {
            compose.setContent {
                HbTheme {
                    val action = HbHeaderAction(painterResource(HbIcons.Search), "Buscar", {})
                    HbHeader("Ranking", HbHeaderType.Large, actions = listOf(action, action, action))
                }
            }
        }
    }

    @Test
    fun `la Compact es oscura con el tema claro, llega bajo la barra de estado y su titulo es pulsable`() {
        var titleClicks = 0
        compose.setContent {
            HbTheme(darkTheme = false) {
                HbHeader(
                    title = "Sentadilla",
                    type = HbHeaderType.Compact,
                    modifier = Modifier.testTag("header"),
                    overline = "Ranking · 1.412 competidores",
                    onTitleClick = { titleClicks++ },
                    windowInsets = WindowInsets(top = 40.dp),
                )
            }
        }

        compose.onNodeWithTag("header").assertHeightIsEqualTo(96.dp)
        assertEquals(DarkHbColors.bgCanvas.toArgb(), pixelAt(200f, 20f))
        assertEquals(DarkHbColors.bgCanvas.toArgb(), pixelAt(200f, 90f))
        compose.onNodeWithText("SENTADILLA", useUnmergedTree = false).assert(hasRole(Role.Button)).performClick()
        assertEquals(1, titleClicks)
    }

    @Test
    fun `la seccion y el ejercicio de la Compact se tocan juntos en 48 de alto y dicen que hacen`() {
        var clicks = 0
        compose.setContent {
            HbTheme {
                HbHeader(
                    title = "Sentadilla",
                    type = HbHeaderType.Compact,
                    modifier = Modifier.width(390.dp),
                    overline = "Ranking · 1.412 competidores",
                    onTitleClick = { clicks++ },
                    windowInsets = WindowInsets(0),
                )
            }
        }

        val block = compose.onNode(hasClickAction() and hasText("SENTADILLA"))
        block.assert(hasText("RANKING · 1.412 COMPETIDORES"))
        val touch = block.fetchSemanticsNode().touchBoundsInRoot
        assertTrue("alto táctil ${touch.height / DENSITY} dp", touch.height >= 48 * DENSITY - 0.5f)
        block.assert(
            SemanticsMatcher("onClickLabel") { it.config.getOrNull(SemanticsActions.OnClick)?.label == "ver todos los ejercicios" },
        )
        // Tocar arriba del overline (a 7 del borde de la cabecera de 56) también abre.
        compose.onRoot().performTouchInput { click(Offset(40.dp.toPx(), 7.dp.toPx())) }
        assertEquals(1, clicks)
    }

    @Test
    fun `la Compact sin onTitleClick no es pulsable`() {
        compose.setContent { HbTheme { HbHeader("Sentadilla", HbHeaderType.Compact, windowInsets = WindowInsets(0)) } }

        compose.onNodeWithText("SENTADILLA").assertHasNoClickAction()
    }

    // --- Sheet Header y hoja ---

    @Test
    fun `Cerrar de la cabecera de hoja es un boton que avisa y se toca en 48`() {
        var closed = 0
        compose.setContent { HbTheme { HbSheetHeader("Ordenar por", onClose = { closed++ }) } }

        compose.onNode(isHeading()).assertExists()
        compose.onNodeWithText("CERRAR").assert(hasRole(Role.Button)).assertTouchHeightIsEqualTo(48.dp).performClick()
        assertEquals(1, closed)
    }

    @Test
    fun `sin Show close no hay Cerrar`() {
        compose.setContent { HbTheme { HbSheetHeader("Ordenar por", showClose = false) } }

        compose.onAllNodesWithText("CERRAR").assertCountEquals(0)
    }

    private var dismissed = 0
    private var sheetVisible by mutableStateOf(true)

    @OptIn(ExperimentalMaterial3Api::class)
    private fun showSheet() {
        compose.setContent {
            HbTheme {
                if (sheetVisible) {
                    HbModalSheet(onDismissRequest = { dismissed++; sheetVisible = false }, title = "Ordenar por") {
                        Box(Modifier.testTag("option")) { HbOptionRow("HitPoints", selected = false, onClick = {}) }
                    }
                }
            }
        }
        compose.waitForIdle()
    }

    @Test
    fun `la hoja abre con titulo y Cerrar, y Cerrar la cierra y avisa una vez`() {
        showSheet()

        compose.onNodeWithText("ORDENAR POR").assertExists()
        compose.onNodeWithText("CERRAR").performClick()
        compose.waitForIdle()
        assertEquals(1, dismissed)
        compose.onAllNodesWithText("ORDENAR POR").assertCountEquals(0)
    }

    @Test
    fun `el asa de la hoja se anuncia y lleva la accion de cerrar de TalkBack`() {
        showSheet()

        compose.onNodeWithContentDescription("Asa")
            .assert(SemanticsMatcher.keyIsDefined(SemanticsActions.Dismiss))
            .performSemanticsAction(SemanticsActions.Dismiss)
        compose.waitForIdle()
        assertEquals(1, dismissed)
    }

    /** La ventana de la hoja (un `ComponentDialog` de M3) y sus iconos de las barras: `true` = oscuros. */
    private fun sheetBarsLight(): Pair<Boolean, Boolean> {
        val window = ShadowDialog.getLatestDialog().window!!
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        return controller.isAppearanceLightStatusBars to controller.isAppearanceLightNavigationBars
    }

    @OptIn(ExperimentalMaterial3Api::class)
    private fun showSheetIn(darkTheme: Boolean) {
        compose.setContent {
            HbTheme(darkTheme = darkTheme) {
                HbModalSheet(onDismissRequest = {}, title = "Ordenar por") {
                    HbOptionRow("HitPoints", selected = false, onClick = {})
                }
            }
        }
        compose.waitForIdle()
    }

    // F15.25: M3 los pone con el tema del sistema; la hoja los corrige con el de la app (Apariencia).
    @Test
    fun `la hoja pone los iconos de las barras con el tema oscuro de la app aunque el sistema este en claro`() {
        showSheetIn(darkTheme = true)
        assertEquals(false to false, sheetBarsLight())
    }

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun `la hoja pone los iconos de las barras con el tema claro de la app aunque el sistema este en oscuro`() {
        showSheetIn(darkTheme = false)
        assertEquals(true to true, sheetBarsLight())
    }

    @OptIn(ExperimentalComposeUiApi::class)
    @Test
    fun `los testTag de la hoja salen como resource-id con DEV_HOOKS`() {
        showSheet()

        val resourceIds = SemanticsMatcher.expectValue(SemanticsPropertiesAndroid.TestTagsAsResourceId, true)
        compose.onAllNodes(resourceIds and hasAnyDescendant(hasTestTag("option")), useUnmergedTree = true)
            .assertCountEquals(if (BuildConfig.DEV_HOOKS) 1 else 0)
    }

    // --- Barra inferior ---

    @Test
    fun `la barra tiene Ranking, Progreso y Perfil, marca la seleccionada y avisa al tocar`() {
        var selected by mutableStateOf(HbMainTab.Progress)
        compose.setContent { HbTheme { HbNavigationBar(selected = selected, onSelect = { selected = it }) } }

        val labels = listOf("RANKING", "PROGRESO", "PERFIL")
        labels.forEach { compose.onNodeWithText(it, useUnmergedTree = false).assert(hasRole(Role.Tab)) }
        compose.onNodeWithText("PROGRESO").assertIsSelected()
        compose.onNodeWithText("RANKING").assertIsNotSelected()

        compose.onNodeWithText("PERFIL").performClick()
        assertEquals(HbMainTab.Profile, selected)
        compose.onNodeWithText("PERFIL").assertIsSelected()
        compose.onNodeWithText("PROGRESO").assertIsNotSelected()
    }

    @Test
    fun `cada pestana anuncia su posicion de 3`() {
        compose.setContent { HbTheme { HbNavigationBar(selected = HbMainTab.Ranking, onSelect = {}) } }

        // CollectionInfo y CollectionItemInfo no tienen equals: se comparan sus campos.
        compose.onNode(
            SemanticsMatcher("grupo de 1 × 3") { node ->
                node.config.getOrNull(SemanticsProperties.CollectionInfo)?.let { it.rowCount == 1 && it.columnCount == 3 } == true
            },
        ).assertExists()
        listOf("RANKING", "PROGRESO", "PERFIL").forEachIndexed { index, label ->
            compose.onNodeWithText(label).assert(
                SemanticsMatcher("columna $index") { node ->
                    node.config.getOrNull(SemanticsProperties.CollectionItemInfo)
                        ?.let { it.rowIndex == 0 && it.columnIndex == index && it.columnSpan == 1 } == true
                },
            )
        }
    }

    @Test
    fun `las pestanas miden lo mismo y la barra 80 mas el inset`() {
        compose.setContent {
            HbTheme {
                Column {
                    HbNavigationBar(
                        selected = HbMainTab.Ranking,
                        onSelect = {},
                        modifier = Modifier.testTag("bar").width(390.dp),
                        windowInsets = WindowInsets(bottom = 16.dp),
                    )
                }
            }
        }

        compose.onNodeWithTag("bar").assertHeightIsEqualTo(96.dp)
        listOf("RANKING", "PROGRESO", "PERFIL").forEach { compose.onNodeWithText(it).assertWidthIsEqualTo(130.dp) }
    }

    // --- Barras del sistema ---

    private val controller get() = WindowCompat.getInsetsController(compose.activity.window, compose.activity.window.decorView)

    @Test
    fun `Default sigue el tema y Light pone iconos claros`() {
        var dark by mutableStateOf(false)
        var style by mutableStateOf(HbStatusBarStyle.Default)
        compose.setContent { HbTheme(darkTheme = dark) { HbSystemBars(style = style) } }

        compose.waitForIdle()
        assertTrue("claro: iconos oscuros", controller.isAppearanceLightStatusBars)
        assertTrue(controller.isAppearanceLightNavigationBars)

        style = HbStatusBarStyle.Light
        compose.waitForIdle()
        assertFalse("Light: iconos claros arriba", controller.isAppearanceLightStatusBars)
        assertTrue("la barra de abajo sigue el tema", controller.isAppearanceLightNavigationBars)

        style = HbStatusBarStyle.Default
        dark = true
        compose.waitForIdle()
        assertFalse(controller.isAppearanceLightStatusBars)
        assertFalse(controller.isAppearanceLightNavigationBars)
    }

    @Test
    fun `manda la ultima que entra, al salir vuelve la anterior y sin ninguna lo que habia`() {
        var first by mutableStateOf(false)
        var second by mutableStateOf(false)
        compose.runOnUiThread { controller.isAppearanceLightStatusBars = true }
        compose.setContent {
            HbTheme(darkTheme = false) {
                if (first) HbSystemBars(style = HbStatusBarStyle.Light)
                if (second) HbSystemBars(style = HbStatusBarStyle.Default)
            }
        }

        first = true
        compose.waitForIdle()
        assertFalse(controller.isAppearanceLightStatusBars)
        second = true
        compose.waitForIdle()
        assertTrue(controller.isAppearanceLightStatusBars)
        second = false
        compose.waitForIdle()
        assertFalse("vuelve la anterior", controller.isAppearanceLightStatusBars)
        first = false
        compose.waitForIdle()
        assertTrue("vuelve lo de antes de la primera", controller.isAppearanceLightStatusBars)
    }

    @Test
    fun `si sale primero la de debajo, sigue mandando la de encima`() {
        var outgoing by mutableStateOf(true)
        var incoming by mutableStateOf(false)
        compose.runOnUiThread {
            controller.isAppearanceLightStatusBars = false
            controller.isAppearanceLightNavigationBars = false
        }
        compose.setContent {
            HbTheme(darkTheme = false) {
                // Como en una transición: entra la nueva pantalla y después sale la anterior.
                if (outgoing) HbSystemBars()
                if (incoming) HbSystemBars(style = HbStatusBarStyle.Light)
            }
        }

        incoming = true
        compose.waitForIdle()
        outgoing = false
        compose.waitForIdle()
        assertFalse(controller.isAppearanceLightStatusBars)
        assertTrue("la barra de abajo de la nueva, no la de antes", controller.isAppearanceLightNavigationBars)
    }

    @Test
    fun `una que se queda encima manda aunque entre otra despues y al irse manda la otra`() {
        var splash by mutableStateOf(true)
        var incoming by mutableStateOf(false)
        compose.setContent {
            HbTheme(darkTheme = false) {
                // Como el splash: sigue pintado mientras la pantalla nueva entra con su fundido.
                if (splash) HbSystemBars(HbStatusBarStyle.Light, HbStatusBarStyle.Light, keepOnTop = true)
                if (incoming) HbSystemBars()
            }
        }

        compose.waitForIdle()
        assertFalse(controller.isAppearanceLightStatusBars)
        incoming = true
        compose.waitForIdle()
        assertFalse("sigue el splash", controller.isAppearanceLightStatusBars)
        assertFalse(controller.isAppearanceLightNavigationBars)
        splash = false
        compose.waitForIdle()
        assertTrue("la pantalla nueva", controller.isAppearanceLightStatusBars)
        assertTrue(controller.isAppearanceLightNavigationBars)
    }

    private companion object {
        const val DENSITY = 3f
    }
}
