package com.hitbosss.presentation.feature.metrics

import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hitbosss.domain.model.MeasureSystem
import com.hitbosss.presentation.designsystem.theme.HbTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate

/** Lo que manda «Evolución de {métrica}» al tocar: atrás, rango y flechas (desactivadas según el período). */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
class PhysicalEvolutionScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private val actions = mutableListOf<PhysicalEvolutionAction>()

    private fun show(canGoBack: Boolean, canGoForward: Boolean) {
        val period = EvolutionPeriod.containing(EvolutionRange.Month, LocalDate.of(2026, 6, 30))
        val reading = EvolutionReading(1, 70.4, 0, LocalDate.of(2026, 6, 30))
        val state = PhysicalEvolutionUiState(
            GoalMetric.Weight,
            EvolutionRange.Month,
            period,
            EvolutionContent.Loaded(
                MeasureSystem.Metric, listOf(reading), 75.0,
                Evolution.summary(listOf(reading), period, TrendRule.physical(GoalMetric.Weight, 75.0)), canGoBack, canGoForward,
            ),
        )
        compose.setContent { HbTheme { PhysicalEvolutionScreen(state, onAction = { actions += it }) } }
    }

    @Test
    fun `atras, rango y flechas mandan su accion`() {
        show(canGoBack = true, canGoForward = true)
        compose.onNodeWithContentDescription("Volver").performClick()
        compose.onNodeWithText("Año", ignoreCase = true).performClick()
        compose.onNodeWithContentDescription("Período anterior").performClick()
        compose.onNodeWithContentDescription("Período siguiente").performClick()
        assertEquals(
            listOf(
                PhysicalEvolutionAction.Back,
                PhysicalEvolutionAction.SelectRange(EvolutionRange.Year),
                PhysicalEvolutionAction.PreviousPeriod,
                PhysicalEvolutionAction.NextPeriod,
            ),
            actions,
        )
    }

    @Test
    fun `sin registros antes ni periodo siguiente las flechas estan desactivadas`() {
        show(canGoBack = false, canGoForward = false)
        compose.onNodeWithContentDescription("Período anterior").assertIsNotEnabled()
        compose.onNodeWithContentDescription("Período siguiente").assertIsNotEnabled()
        compose.onNodeWithText("Junio 2026", ignoreCase = true).assertExists()
    }

    @Test
    fun `la grafica se anuncia con un resumen`() {
        show(canGoBack = true, canGoForward = false)
        compose.onNodeWithContentDescription("Período anterior").assertIsEnabled()
        compose.onNodeWithContentDescription("Peso de 70,4 a 70,4 kg. Objetivo: 75 kg").assertExists()
    }
}
