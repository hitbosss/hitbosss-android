package com.hitbosss.presentation.feature.metrics

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.onAllNodesWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hitbosss.domain.model.MeasureSystem
import com.hitbosss.presentation.designsystem.theme.HbTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Lo que la pantalla de Progreso manda al tocar: sub-pestaña, lápices, «Añadir medidas» del vacío y «Guardar». */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
class ProgressScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private val actions = mutableListOf<ProgressAction>()

    private fun show(state: ProgressUiState) {
        compose.setContent { HbTheme { ProgressScreen(state = state, onAction = { actions += it }) } }
        // La hoja sube animada.
        compose.mainClock.advanceTimeBy(1_000)
        compose.waitForIdle()
    }

    private val loaded = ProgressUiState(physical = PhysicalContent.Loaded(ProgressFixtures.measures))

    @Test
    fun `fuerza cambia de sub-pestana`() {
        show(loaded)
        compose.onNodeWithText("Fuerza", ignoreCase = true).performClick()
        assertEquals(listOf<ProgressAction>(ProgressAction.SelectTab(ProgressTab.Strength)), actions)
    }

    @Test
    fun `el lapiz de medidas abre su hoja`() {
        show(loaded)
        compose.onAllNodesWithContentDescription("Editar").onFirst().performClick()
        assertEquals(listOf<ProgressAction>(ProgressAction.OpenMeasures), actions)
    }

    @Test
    fun `el vacio abre la hoja de medidas`() {
        show(ProgressUiState(physical = PhysicalContent.Loaded(PhysicalData(MeasureSystem.Metric))))
        compose.onNodeWithText("Añadir medidas", ignoreCase = true).performClick()
        assertEquals(listOf<ProgressAction>(ProgressAction.OpenMeasures), actions)
    }

    @Test
    fun `guardar desactivado si los campos no valen`() {
        show(loaded.copy(sheet = PhysicalSheet.Measures("178", "300", canSave = false)))
        compose.onNodeWithText("Guardar", ignoreCase = true).assertIsNotEnabled()
    }

    @Test
    fun `historial de objetivos tiene zona tactil de 48 y despliega`() {
        show(loaded)
        // La sección que va debajo de Objetivos: así el carrusel queda a la vista.
        compose.onNodeWithText("Estadísticas", ignoreCase = true).performScrollTo()
        // Una por página del carrusel: la de peso es la que está colocada a la izquierda.
        val firstPage = SemanticsMatcher("en la primera página") { it.boundsInRoot.width > 0f && it.boundsInRoot.left < 100f }
        val row = compose.onNode(hasClickAction() and hasText("Historial de objetivos", ignoreCase = true) and firstPage)
        row.assertHeightIsAtLeast(48.dp)
        // A 2 px del borde de arriba de la zona de 48 (fuera de la fila de 32 que se ve) también despliega.
        row.performTouchInput { click(Offset(centerX, 2f)) }
        compose.waitForIdle()
        assertEquals(listOf<ProgressAction>(ProgressAction.ToggleGoalHistory(GoalMetric.Weight)), actions)
    }

    @Test
    fun `el error de objetivos reintenta solo los objetivos`() {
        val error = com.hitbosss.core.network.UiError("Sin conexión", "Sin red", offline = true)
        show(ProgressUiState(physical = PhysicalContent.Loaded(ProgressFixtures.measures, PhysicalSection.Error(error))))
        compose.onNodeWithText("Reintentar", ignoreCase = true).performScrollTo().performClick()
        assertEquals(listOf<ProgressAction>(ProgressAction.RetryGoals), actions)
    }

    @Test
    fun `el historial de objetivos anuncia si esta desplegado`() {
        show(loaded)
        compose.onNodeWithText("Estadísticas", ignoreCase = true).performScrollTo()
        compose.onAllNodes(hasClickAction() and hasText("Historial de objetivos", ignoreCase = true)).onFirst()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Plegado"))
    }

    @Test
    fun `mas detalles abre la evolucion de la metrica`() {
        show(loaded)
        compose.onAllNodesWithText("Más detalles", ignoreCase = true).onFirst().performScrollTo()
            .performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(listOf<ProgressAction>(ProgressAction.OpenEvolution(GoalMetric.Weight)), actions)
    }

    @Test
    fun `mes cambia la tarjeta de evolucion`() {
        show(loaded)
        compose.onAllNodesWithText("Mes", ignoreCase = true).onFirst().performScrollTo()
            .performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(listOf<ProgressAction>(ProgressAction.SelectStatsRange(GoalMetric.Weight, EvolutionRange.Month)), actions)
    }

    @Test
    fun `el error de estadisticas reintenta solo las estadisticas`() {
        val error = com.hitbosss.core.network.UiError("Sin conexión", "Sin red", offline = true)
        show(ProgressUiState(physical = PhysicalContent.Loaded(ProgressFixtures.measures, stats = PhysicalSection.Error(error))))
        compose.onNodeWithText("Reintentar", ignoreCase = true).performScrollTo().performClick()
        assertEquals(listOf<ProgressAction>(ProgressAction.RetryStats), actions)
    }

    @Test
    fun `guardar envia la accion`() {
        show(loaded.copy(sheet = PhysicalSheet.Measures("178", "70")))
        // La hoja es otra ventana: Robolectric no le inyecta toques, se usa la acción de la semántica.
        compose.onNodeWithText("Guardar", ignoreCase = true).performSemanticsAction(SemanticsActions.OnClick)
        assertTrue(ProgressAction.Save in actions)
    }
}
