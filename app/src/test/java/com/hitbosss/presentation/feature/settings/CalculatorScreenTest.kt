package com.hitbosss.presentation.feature.settings

import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertContentDescriptionContains
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hitbosss.domain.model.ExerciseId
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

        // 82 kg y 200 kg, hombre: la misma fórmula que el servidor (Élite en Sentadilla, el ejercicio inicial).
        compose.onNodeWithTag(CALCULATOR_RESULT_TAG).assertContentDescriptionEquals("Tus HitPoints 134,47, Élite")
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
    fun `el selector abre la hoja de Subir Hit, elegir cambia el ejercicio y el Tag de nivel sale con resultado`() {
        val vm = show()
        compose.onNodeWithTag(CALCULATOR_EXERCISE_TAG).assertContentDescriptionContains("Sentadilla")
        compose.onNodeWithTag(CALCULATOR_RESULT_TAG).assertContentDescriptionEquals("Tus HitPoints 0,00")

        // 82 kg y 150 kg, hombre: 100,85 HitPoints, Avanzado en Sentadilla (95 < x ≤ 110).
        compose.onNodeWithTag(CALCULATOR_LIFTED_TAG).performTextInput("150")
        // El Tag va dentro de la tarjeta, que se lee entera: «Tus HitPoints 100,85, Avanzado».
        compose.onNodeWithTag(CALCULATOR_RESULT_TAG).assertContentDescriptionEquals("Tus HitPoints 100,85, Avanzado")

        compose.onNodeWithTag(CALCULATOR_EXERCISE_TAG).performClick()
        assertEquals(true, vm.state.value.exerciseSheet)
        // El toque inyectado no llega a la ventana de la hoja en Robolectric: se usa la acción de TalkBack.
        compose.onNodeWithText("PESO MUERTO").performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()

        assertEquals(ExerciseId.Deadlift, vm.state.value.exercise)
        assertEquals(false, vm.state.value.exerciseSheet)
        compose.onNodeWithTag(CALCULATOR_EXERCISE_TAG).assertContentDescriptionContains("Peso muerto")
        // 100,85 en Peso muerto hombre (85 < x ≤ 105): Intermedio; el marcador no cambia.
        compose.onNodeWithTag(CALCULATOR_RESULT_TAG).assertContentDescriptionEquals("Tus HitPoints 100,85, Intermedio")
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
