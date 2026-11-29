package com.hitbosss.presentation.designsystem.catalog

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import coil.Coil
import com.hitbosss.presentation.designsystem.hbTestImageLoader
import com.hitbosss.presentation.designsystem.theme.DarkHbColors
import com.hitbosss.presentation.designsystem.theme.LightHbColors
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Catálogo de depuración (F1.10): el intent que lo abre, el índice, que cada sección se compone entera (Column con
 * desplazamiento: se compone todo, también lo que no se ve) en claro y en oscuro, el selector de tema y las ventanas
 * aparte. Con «Quitar animaciones» para que el Spinner y el brillo del Skeleton no tengan la composición ocupada.
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
class HbCatalogTest {

    private val motion = object : MotionDurationScale {
        override var scaleFactor = 0f
    }

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>(effectContext = motion)

    @Before
    fun setUpCoil() = Coil.setImageLoader(hbTestImageLoader(ApplicationProvider.getApplicationContext()))

    @After
    fun resetCoil() = Coil.reset()

    private fun showCatalog() = compose.setContent { HbCatalogScreen() }

    private fun openSection(section: CatalogSection) {
        compose.onNodeWithTag(CatalogTags.section(section)).performScrollTo().performClick()
        compose.waitForIdle()
    }

    /**
     * Color del fondo del catálogo (esquina inferior izquierda, debajo del índice), con la vista raíz pintada en un
     * `Bitmap` (`captureToImage` se agota esperando un redibujado en Robolectric).
     */
    private fun canvasColor(): Int {
        compose.waitForIdle()
        val root = compose.activity.findViewById<View>(android.R.id.content)
        val bitmap = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888).also { root.draw(Canvas(it)) }
        return bitmap.getPixel(1, bitmap.height - 2)
    }

    @Test
    fun `el indice lista los diez grupos del Design System`() {
        showCatalog()
        CatalogSection.entries.forEach { compose.onNodeWithTag(CatalogTags.section(it)).assertExists() }
        compose.onNodeWithText("CATÁLOGO").assertExists()
    }

    @Test
    fun `cada seccion se compone entera y atras vuelve al indice en claro`() = openEverySection()

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun `cada seccion se compone entera y atras vuelve al indice en oscuro`() = openEverySection()

    private fun hasBackHandler(): Boolean {
        var enabled = false
        compose.activityRule.scenario.onActivity { enabled = it.onBackPressedDispatcher.hasEnabledCallbacks() }
        return enabled
    }

    private fun openEverySection() {
        showCatalog()
        // En el índice, atrás no lo atiende el catálogo: cierra la actividad.
        assertFalse(hasBackHandler())
        CatalogSection.entries.forEach { section ->
            openSection(section)
            assertTrue(hasBackHandler())
            compose.onNodeWithTag(CatalogTags.component(FIRST_COMPONENT.getValue(section))).assertExists()
            compose.onAllNodesWithTag(CatalogTags.section(section)).assertCountEquals(0)
            compose.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
            compose.waitForIdle()
            compose.onNodeWithTag(CatalogTags.section(section)).assertExists()
            assertFalse(hasBackHandler())
        }
    }

    @Test
    fun `el selector de tema fuerza claro u oscuro sobre el del sistema`() {
        showCatalog()
        assertEquals(LightHbColors.bgCanvas.toArgb(), canvasColor())
        compose.onNodeWithText("OSCURO").performClick()
        compose.waitForIdle()
        assertEquals(DarkHbColors.bgCanvas.toArgb(), canvasColor())
        compose.onNodeWithText("SISTEMA").performClick()
        compose.waitForIdle()
        assertEquals(LightHbColors.bgCanvas.toArgb(), canvasColor())
    }

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun `en el sistema oscuro Sistema es oscuro y Claro lo fuerza`() {
        showCatalog()
        assertEquals(DarkHbColors.bgCanvas.toArgb(), canvasColor())
        compose.onNodeWithText("CLARO").performClick()
        compose.waitForIdle()
        assertEquals(LightHbColors.bgCanvas.toArgb(), canvasColor())
    }

    @Test
    fun `el dialogo se abre desde Feedback y Cancelar lo cierra`() {
        showCatalog()
        openSection(CatalogSection.Feedback)
        compose.onNodeWithTag(CatalogTags.OPEN_DIALOG_DESTRUCTIVE).performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithText("¿DE VERDAD QUIERES ELIMINAR TU CUENTA?").assertExists()
        compose.onNodeWithText("CANCELAR").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("¿DE VERDAD QUIERES ELIMINAR TU CUENTA?").assertDoesNotExist()
    }

    @Test
    fun `el menu flotante se abre desde Feedback y una opcion lo cierra`() {
        showCatalog()
        openSection(CatalogSection.Feedback)
        compose.onNodeWithTag(CatalogTags.OPEN_FLOATING_MENU).performScrollTo().performClick()
        compose.waitForIdle()
        // Las dos tarjetas sueltas del catálogo y la del menú abierto.
        compose.onAllNodesWithText("Archivar").assertCountEquals(2)
        compose.onAllNodesWithText("Archivar")[1].performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
        compose.onAllNodesWithText("Archivar").assertCountEquals(1)
    }

    @Test
    fun `la hoja se abre desde Navigation y Cerrar la cierra`() {
        showCatalog()
        openSection(CatalogSection.Navigation)
        compose.onNodeWithTag(CatalogTags.OPEN_SHEET).performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithTag(CatalogTags.SHEET_CONTENT).assertExists()
        // La sección también pinta un Sheet Header con «Cerrar»: el de la hoja es el que cuelga de ella.
        compose.onNode(hasText("CERRAR") and hasAnyAncestor(hasTestTag(CatalogTags.SHEET))).performClick()
        compose.waitForIdle()
        compose.onNodeWithTag(CatalogTags.SHEET_CONTENT).assertDoesNotExist()
    }

    @Test
    fun `el visor se abre desde Cards y la X lo cierra`() {
        showCatalog()
        openSection(CatalogSection.Cards)
        compose.onNodeWithTag(CatalogTags.OPEN_VIEWER_RANKING).performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithText("OWEN_LIFTS").assertExists()
        compose.onNodeWithContentDescription("Cerrar").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("OWEN_LIFTS").assertDoesNotExist()
    }

    private companion object {
        /** Primer componente de cada sección (su `testTag` dice que la sección se ha pintado). */
        val FIRST_COMPONENT = mapOf(
            CatalogSection.Buttons to "Button",
            CatalogSection.ChipsAndTabs to "Chip",
            CatalogSection.TagsAndBadges to "Tag",
            CatalogSection.FormControls to "Text Field",
            CatalogSection.Lists to "Avatar",
            CatalogSection.Cards to "Stat",
            CatalogSection.Navigation to "Header",
            CatalogSection.Feedback to "Alert",
            CatalogSection.Ranking to "Ranking Card",
            CatalogSection.Brand to "Logo",
        )
    }
}

/**
 * `HbCatalog.open`: solo con el extra, y entonces pone el catálogo como contenido de la actividad. La actividad se
 * destruye al final: una composición viva de un test deja su `Recomposer` con trabajo pendiente y los tests de Compose
 * que vienen después no llegan a estar «idle».
 */
@RunWith(AndroidJUnit4::class)
class HbCatalogOpenTest {

    private val controller = Robolectric.buildActivity(ComponentActivity::class.java)

    @After
    fun destroyActivity() {
        controller.pause().stop().destroy()
        shadowOf(Looper.getMainLooper()).idle()
    }

    private fun content(activity: ComponentActivity): ViewGroup = activity.findViewById(android.R.id.content)

    @Test
    fun `sin el extra no hace nada`() {
        val activity = controller.setup().get()
        assertFalse(HbCatalog.open(activity, Intent(Intent.ACTION_MAIN)))
        assertFalse(HbCatalog.open(activity, null))
        assertFalse(HbCatalog.open(activity, Intent(Intent.ACTION_MAIN).putExtra(HbCatalog.EXTRA_OPEN, false)))
        assertEquals(0, content(activity).childCount)
    }

    @Test
    fun `con el extra pone el catalogo como contenido`() {
        val activity = controller.setup().get()
        assertTrue(HbCatalog.open(activity, Intent(Intent.ACTION_MAIN).putExtra(HbCatalog.EXTRA_OPEN, true)))
        shadowOf(Looper.getMainLooper()).idle()
        assertTrue(content(activity).getChildAt(0) is ComposeView)
    }
}
