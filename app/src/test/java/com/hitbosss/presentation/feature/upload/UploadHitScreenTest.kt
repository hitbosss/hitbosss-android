package com.hitbosss.presentation.feature.upload

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.WeightUnit
import com.hitbosss.presentation.designsystem.theme.HbTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Subir Hit pasiva: qué acción manda cada toque, el botón desactivado con el error y el aviso de pendientes. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "es-rES-w390dp-h844dp")
class UploadHitScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private val actions = mutableListOf<UploadHitAction>()
    private var pendingClicks = 0
    private var howToClicks = 0
    private var closes = 0

    private fun setScreen(state: UploadHitUiState) {
        compose.setContent {
            HbTheme {
                UploadHitScreen(
                    state = state,
                    onAction = { actions += it },
                    onClose = { closes++ },
                    onHowToRecord = { howToClicks++ },
                    onPendingHits = { pendingClicks++ },
                )
            }
        }
    }

    private fun state(plates: String = "160", pendingCount: Int = 2, sheet: UploadHitSheet? = null) =
        UploadHitUiState(exercise = ExerciseId.Squat, plates = plates, bar = "20", pendingCount = pendingCount, sheet = sheet)

    @Test
    fun `cada toque manda su accion o su navegacion`() {
        setScreen(state())

        compose.onNodeWithTag(UPLOAD_EXERCISE_TAG).performClick()
        compose.onNodeWithTag(UPLOAD_INFO_TAG).performClick()
        compose.onNodeWithTag(UPLOAD_RECORD_TAG).performClick()
        compose.onNodeWithTag(UPLOAD_SAVE_RECORD_TAG).performClick()
        compose.onNodeWithTag(UPLOAD_PENDING_TAG).performClick()
        compose.onNodeWithTag(UPLOAD_HOW_TO_TAG).performClick()
        compose.onNodeWithTag(UPLOAD_CLOSE_TAG).performClick()

        assertEquals(
            listOf(UploadHitAction.OpenExercises, UploadHitAction.OpenWeightHelp, UploadHitAction.Record, UploadHitAction.SaveAsRecord),
            actions,
        )
        assertEquals(1, pendingClicks)
        assertEquals(1, howToClicks)
        assertEquals(1, closes)
    }

    @Test
    fun `con los discos vacios Grabar Hit esta desactivado y sale el error`() {
        setScreen(state(plates = ""))

        compose.onNodeWithTag(UPLOAD_RECORD_TAG).assertIsNotEnabled()
        compose.onNodeWithText("Añade el peso de los discos").assertExists()
        compose.onNodeWithTag(UPLOAD_RECORD_TAG).performClick()
        assertTrue(actions.none { it == UploadHitAction.Record })
    }

    @Test
    fun `Discos y Barra tienen nombre y valor para TalkBack y la accion de tocar (F15-17)`() {
        setScreen(state(plates = "172,5"))

        compose.onNodeWithTag(UPLOAD_PLATES_TAG)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.ContentDescription, listOf("Discos")))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "172,5 kilos"))
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Error))
            .assertHasClickAction()
        compose.onNodeWithTag(UPLOAD_BAR_TAG)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.ContentDescription, listOf("Barra")))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "20 kilos"))
        // Un solo nodo por tile: ni la capa del toque ni el texto de dentro salen aparte.
        compose.onAllNodesWithContentDescription("Discos").assertCountEquals(1)
        compose.onAllNodesWithText("Discos").assertCountEquals(0)

        // La acción de TalkBack (doble toque) da el foco al campo.
        compose.onNodeWithTag(UPLOAD_PLATES_TAG).performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
        assertEquals(UploadHitAction.FocusChanged(WeightField.Plates, focused = true), actions.last())
        // Con el foco, el campo de texto dice también la unidad.
        compose.onNode(hasSetTextAction() and hasAnyAncestor(hasTestTag(UPLOAD_PLATES_TAG)))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.ContentDescription, listOf("Discos")))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "172,5 kilos"))
    }

    @Test
    fun `vacios dicen 0 y en libras, libras`() {
        setScreen(state(plates = "").copy(unit = WeightUnit.Lbs, bar = "45"))

        compose.onNodeWithTag(UPLOAD_PLATES_TAG)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "0 libras"))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Error, "Añade el peso de los discos"))
        compose.onNodeWithTag(UPLOAD_BAR_TAG)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "45 libras"))
    }

    @Test
    fun `por encima del tope sale el error en los dos tiles y Grabar Hit no avanza (F15-17)`() {
        setScreen(state(plates = "5600"))

        compose.onNodeWithText("El peso total no puede pasar de 500 kg").assertExists()
        listOf(UPLOAD_PLATES_TAG, UPLOAD_BAR_TAG).forEach { tag ->
            compose.onNodeWithTag(tag)
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.Error, "El peso total no puede pasar de 500 kg"))
        }
        compose.onNodeWithTag(UPLOAD_RECORD_TAG).assertIsNotEnabled()
        compose.onNodeWithTag(UPLOAD_SAVE_RECORD_TAG).assertIsNotEnabled()
        compose.onNodeWithTag(UPLOAD_RECORD_TAG).performClick()
        compose.onNodeWithTag(UPLOAD_SAVE_RECORD_TAG).performClick()
        assertTrue(actions.none { it == UploadHitAction.Record || it == UploadHitAction.SaveAsRecord })
    }

    @Test
    fun `sin Hits sin subir no hay aviso`() {
        setScreen(state(pendingCount = 0))
        compose.onNodeWithTag(UPLOAD_PENDING_TAG).assertDoesNotExist()
    }

    @Test
    fun `un Hit sin subir va en singular`() {
        setScreen(state(pendingCount = 1))
        compose.onNodeWithText("Tienes 1 Hit sin subir en").assertExists()
    }

    @Test
    fun `tocar el tile de Discos le da el foco`() {
        setScreen(state())

        compose.onNodeWithTag(UPLOAD_PLATES_TAG).performClick()

        assertEquals(UploadHitAction.FocusChanged(WeightField.Plates, focused = true), actions.last())
    }

    @Test
    fun `elegir un ejercicio en la hoja lo manda y no hay Streethit`() {
        setScreen(state(sheet = UploadHitSheet.Exercise))

        compose.onNodeWithText("DOMINADA").assertDoesNotExist()
        // El toque inyectado no llega a la ventana de la hoja en Robolectric: se usa la acción de TalkBack.
        compose.onNodeWithText("PESO MUERTO").performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()

        assertTrue(UploadHitAction.SelectExercise(ExerciseId.Deadlift) in actions)
    }

    @Test
    fun `los enlaces pequeños tienen 48 de zona tactil y la parte de fuera tambien responde`() {
        setScreen(state())

        listOf(UPLOAD_HOW_TO_TAG, UPLOAD_PENDING_TAG).forEach { tag ->
            compose.onNodeWithTag(tag).assertHeightIsAtLeast(48.dp)
            // Un toque a 2 px del borde de arriba: fuera de lo que se ve (20 y 16 de alto), dentro de la zona de 48.
            compose.onNodeWithTag(tag).performTouchInput { click(Offset(centerX, 2f)) }
        }

        assertEquals(1, howToClicks)
        assertEquals(1, pendingClicks)
    }

    @Test
    fun `la zona tactil de la i mide 48x48 y no pisa el tile de Barra`() {
        setScreen(state())

        // Los límites que ve TalkBack (los de toque, con la ampliación mínima de Compose incluida).
        val info = compose.onNodeWithTag(UPLOAD_INFO_TAG).fetchSemanticsNode().touchBoundsInRoot
        val bar = compose.onNodeWithTag(UPLOAD_BAR_TAG).fetchSemanticsNode().touchBoundsInRoot
        val px48 = with(compose.density) { 48.dp.toPx() }
        assertEquals("ancho de la zona de la «i»", px48, info.width, 1f)
        assertEquals("alto de la zona de la «i»", px48, info.height, 1f)
        assertTrue("la «i» acaba donde empiezan los tiles: ${info.bottom} > ${bar.top}", info.bottom <= bar.top + 0.5f)

        // Un toque en el borde de abajo de la zona (fuera de lo que se ve) abre la ayuda.
        compose.onRoot().performTouchInput { click(Offset(info.center.x, info.bottom - 2f)) }
        assertEquals(listOf<UploadHitAction>(UploadHitAction.OpenWeightHelp), actions)
    }

    @Test
    fun `con Barra enfocada un toque en su borde de arriba bajo la i no abre la ayuda`() {
        setScreen(state())
        compose.onNodeWithTag(UPLOAD_BAR_TAG).performClick()
        compose.waitForIdle()
        actions.clear()

        val info = compose.onNodeWithTag(UPLOAD_INFO_TAG).fetchSemanticsNode().touchBoundsInRoot
        val bar = compose.onNodeWithTag(UPLOAD_BAR_TAG).fetchSemanticsNode().touchBoundsInRoot
        val y = bar.top + with(compose.density) { 2.dp.toPx() }
        compose.onRoot().performTouchInput { click(Offset(info.center.x.coerceAtMost(bar.right - 1f), y)) }
        compose.waitForIdle()

        assertTrue("el toque en el tile de Barra no abre la ayuda: $actions", UploadHitAction.OpenWeightHelp !in actions)
    }

    @Test
    fun `la zona de Guardar como registro no pisa Grabar Hit`() {
        setScreen(state())

        val record = compose.onNodeWithTag(UPLOAD_RECORD_TAG).getUnclippedBoundsInRoot()
        // Zona táctil real de «Guardar como registro» (la que ve TalkBack) frente al borde visible de «Grabar Hit».
        val zoneTop = with(compose.density) {
            compose.onNodeWithTag(UPLOAD_SAVE_RECORD_TAG).fetchSemanticsNode().touchBoundsInRoot.top.toDp()
        }
        assertTrue("la zona de «Guardar como registro» empieza bajo «Grabar Hit»: $zoneTop < ${record.bottom}", zoneTop >= record.bottom)
    }
}
