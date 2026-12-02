package com.hitbosss.presentation.feature.settings

import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hitbosss.domain.model.Gender
import com.hitbosss.presentation.designsystem.theme.HbTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * Calculadora de HitPoints (SET-08.1) con su ViewModel y la ficha falsa de [SettingsFakeUsers] (82 kg, métrico): el
 * marcador cambia al escribir, el peso corporal está bloqueado con el interruptor encendido, apagarlo lo deja escribir y
 * fuera de rango sale el aviso; el Segmented cambia el género y la flecha vuelve.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
class CalculatorScreenTest {

    @get:Rule
    val compose = createComposeRule()

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun show(onBack: () -> Unit = {}): CalculatorViewModel {
        val vm = CalculatorViewModel(SettingsFakeAuth("u1"), SettingsFakeUsers())
        compose.setContent {
            val state by vm.state.collectAsStateWithLifecycle()
            HbTheme { CalculatorScreen(state = state, onAction = vm::onAction, onBack = onBack) }
        }
        return vm
    }

    @Test
    fun `el marcador se actualiza al escribir el peso levantado, sin boton`() {
        show()
        compose.onNodeWithTag(CALCULATOR_RESULT_TAG).assertContentDescriptionEquals("Tus HitPoints 0,00")

        compose.onNodeWithTag(CALCULATOR_LIFTED_TAG).performTextInput("200")

        // 82 kg y 200 kg, hombre: la misma fórmula que el servidor; sin nivel (F15.54).
        compose.onNodeWithTag(CALCULATOR_RESULT_TAG).assertContentDescriptionEquals("Tus HitPoints 134,47")
    }

    @Test
    fun `con el interruptor encendido el peso corporal esta bloqueado y apagado se escribe y valida`() {
        val vm = show()
        compose.onNodeWithTag(CALCULATOR_PROFILE_SWITCH_TAG).assertIsOn()
        compose.onNodeWithTag(CALCULATOR_BODY_TAG).assertIsNotEnabled()
        compose.onNodeWithText("82").assertExists()

        compose.onNodeWithTag(CALCULATOR_PROFILE_SWITCH_TAG).performClick()
        compose.onNodeWithTag(CALCULATOR_PROFILE_SWITCH_TAG).assertIsOff()
        compose.onNodeWithTag(CALCULATOR_BODY_TAG).assertIsEnabled()

        compose.onNodeWithTag(CALCULATOR_BODY_TAG).performTextReplacement("1200")
        compose.onNodeWithText("Introduce un peso entre 20 y 500 KG.").assertExists()
        assertEquals(true, vm.state.value.bodyWeightError)

        compose.onNodeWithTag(CALCULATOR_BODY_TAG).performTextReplacement("60,45")
        compose.onNodeWithTag(CALCULATOR_ERROR_TAG).assertDoesNotExist()
        compose.onNodeWithText("60,45").assertExists()
        assertEquals("60.45", vm.state.value.bodyWeightText)
    }

    @Test
    fun `el Segmented cambia el genero y la flecha vuelve`() {
        var back = 0
        val vm = show(onBack = { back++ })

        compose.onNodeWithText("Mujer", ignoreCase = true).performClick()
        assertEquals(Gender.Female, vm.state.value.gender)

        compose.onNodeWithContentDescription("Volver").performClick()
        assertEquals(1, back)
    }

    @Test
    fun `sin selector de ejercicio ni Tag de nivel y la nota dice que no hace falta elegir ejercicio`() {
        show()
        // 82 kg y 150 kg, hombre: 100,85 (con Sentadilla habría sido «Avanzado»; ya no hay nivel, F15.54).
        compose.onNodeWithTag(CALCULATOR_LIFTED_TAG).performTextInput("150")

        compose.onNodeWithTag(CALCULATOR_RESULT_TAG).assertContentDescriptionEquals("Tus HitPoints 100,85")
        compose.onNodeWithText("Sentadilla", ignoreCase = true).assertDoesNotExist()
        compose.onNodeWithText("Avanzado", ignoreCase = true).assertDoesNotExist()
        compose.onNodeWithText(
            "Puntuación justa: tiene en cuenta tu peso corporal y el peso que levantas. No hace falta elegir ejercicio.",
        ).assertExists()
    }

    @Test
    fun `peso levantado fuera de rango marca el bloque, sale el aviso y el marcador vuelve a 0,00`() {
        show()
        compose.onNodeWithTag(CALCULATOR_LIFTED_TAG).performTextInput("1200")

        compose.onNodeWithText("Introduce un peso entre 20 y 500 KG.").assertExists()
        compose.onNodeWithTag(CALCULATOR_RESULT_TAG).assertContentDescriptionEquals("Tus HitPoints 0,00")

        compose.onNodeWithTag(CALCULATOR_LIFTED_TAG).performTextReplacement("120")
        compose.onNodeWithTag(CALCULATOR_ERROR_TAG).assertDoesNotExist()
    }
}
