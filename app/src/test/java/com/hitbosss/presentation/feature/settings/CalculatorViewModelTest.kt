package com.hitbosss.presentation.feature.settings

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hitbosss.domain.model.Gender
import com.hitbosss.domain.model.MeasureSystem
import com.hitbosss.domain.model.Measurement
import com.hitbosss.domain.model.PersonalInfo
import com.hitbosss.domain.repository.UserRepository
import java.io.IOException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Calculadora de HitPoints (F8.3c, SET-08.1): el valor real de la fórmula con los datos del Figma (el «412» del dibujo es
 * de ejemplo), cálculo en vivo, peso del perfil bloqueado o a mano, validación 20–500 kg (44–1102 lb), imperial, el
 * género inicial de la ficha sin pisar el elegido y la ficha que falta o falla.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class CalculatorViewModelTest {

    /** La ficha llega cuando el test la completa (o falla). */
    private class Users(private val base: UserRepository = SettingsFakeUsers()) : UserRepository by base {
        val info = CompletableDeferred<Result<PersonalInfo>>()
        override suspend fun getPersonalInfo(userId: String): Result<PersonalInfo> = info.await()
    }

    private val users = Users()

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(uid: String? = "u1") = CalculatorViewModel(SettingsFakeAuth(uid), users)

    private fun info(weight: Double = 60.45, unit: String = "kg", system: String = "metric", gender: String = "male") =
        Result.success(PersonalInfo(gender = gender, weight = Measurement(weight, unit), measurementSystem = system))

    private fun CalculatorViewModel.lift(text: String) = onAction(CalculatorAction.LiftedWeightChanged(text))

    @Test
    fun `con los datos del Figma la formula da 101,65 y no el 412 de ejemplo`() {
        val vm = viewModel()
        users.info.complete(info())

        vm.lift("120")

        assertEquals(101.65, vm.state.value.hitPoints!!, 0.0)
        assertNotEquals(412.0, vm.state.value.hitPoints!!, 0.5)
    }

    @Test
    fun `inicial con el peso del perfil bloqueado y sin peso levantado, marcador a 0`() {
        val vm = viewModel()
        assertTrue(vm.state.value.useProfileWeight)
        assertTrue(vm.state.value.profileLoading)

        users.info.complete(info())
        val state = vm.state.value

        assertTrue(state.useProfileWeight)
        assertEquals("60.45", state.bodyWeightText)
        assertEquals("", state.liftedWeight)
        assertNull(state.hitPoints)
        assertFalse(state.bodyWeightError)
    }

    @Test
    fun `recalcula a cada pulsacion y con el genero`() {
        val vm = viewModel()
        users.info.complete(info())

        vm.lift("1")
        val one = vm.state.value.hitPoints!!
        vm.lift("12")
        val twelve = vm.state.value.hitPoints!!
        vm.lift("120")
        assertTrue(one < twelve && twelve < vm.state.value.hitPoints!!)

        vm.onAction(CalculatorAction.SelectGender(Gender.Female))
        assertEquals(133.02, vm.state.value.hitPoints!!, 0.0)

        vm.lift("")
        assertNull(vm.state.value.hitPoints)
    }

    @Test
    fun `el bloque acepta coma o punto, una sola vez, 4 cifras y 2 decimales`() {
        val vm = viewModel()
        users.info.complete(info())

        vm.lift("120,5")
        assertEquals("120.5", vm.state.value.liftedWeight)
        vm.lift("120.5.")
        assertEquals("120.5", vm.state.value.liftedWeight)
        vm.lift("120.555")
        assertEquals("120.5", vm.state.value.liftedWeight)
        vm.lift("12000")
        assertEquals("120.5", vm.state.value.liftedWeight)
        vm.lift("12-")
        assertEquals("120.5", vm.state.value.liftedWeight)
        vm.lift(",")
        assertEquals(".", vm.state.value.liftedWeight)
        assertNull(vm.state.value.hitPoints)
    }

    @Test
    fun `con el interruptor encendido el peso corporal no se puede escribir`() {
        val vm = viewModel()
        users.info.complete(info())

        vm.onAction(CalculatorAction.BodyWeightChanged("90"))

        assertEquals("60.45", vm.state.value.bodyWeightText)
    }

    @Test
    fun `al apagarlo queda el peso del perfil para retocarlo y al encenderlo vuelve el del perfil`() {
        val vm = viewModel()
        users.info.complete(info())
        vm.lift("120")

        vm.onAction(CalculatorAction.SetUseProfileWeight(false))
        assertFalse(vm.state.value.useProfileWeight)
        assertEquals("60.45", vm.state.value.bodyWeightText)

        vm.onAction(CalculatorAction.BodyWeightChanged("80"))
        assertEquals(81.92, vm.state.value.hitPoints!!, 0.0)

        vm.onAction(CalculatorAction.SetUseProfileWeight(true))
        assertEquals("60.45", vm.state.value.bodyWeightText)
        assertEquals(101.65, vm.state.value.hitPoints!!, 0.0)
    }

    @Test
    fun `peso corporal fuera de 20 a 500 kg marca el error y el marcador vuelve a 0`() {
        val vm = viewModel()
        users.info.complete(info())
        vm.lift("120")
        vm.onAction(CalculatorAction.SetUseProfileWeight(false))

        vm.onAction(CalculatorAction.BodyWeightChanged("1200"))
        assertTrue(vm.state.value.bodyWeightError)
        assertNull(vm.state.value.hitPoints)

        vm.onAction(CalculatorAction.BodyWeightChanged("19.99"))
        assertTrue(vm.state.value.bodyWeightError)

        vm.onAction(CalculatorAction.BodyWeightChanged("20"))
        assertFalse(vm.state.value.bodyWeightError)
        vm.onAction(CalculatorAction.BodyWeightChanged("500"))
        assertFalse(vm.state.value.bodyWeightError)
        assertEquals(20.0..500.0, vm.state.value.bodyWeightRange)

        vm.onAction(CalculatorAction.BodyWeightChanged(""))
        assertFalse(vm.state.value.bodyWeightError)
        assertNull(vm.state.value.hitPoints)
    }

    @Test
    fun `si la formula da un resultado negativo dentro del rango, el marcador se queda a 0`() {
        val vm = viewModel()
        users.info.complete(info())
        vm.onAction(CalculatorAction.SetUseProfileWeight(false))

        vm.onAction(CalculatorAction.BodyWeightChanged("300"))
        vm.lift("200")
        assertFalse(vm.state.value.bodyWeightError)
        assertNull(vm.state.value.hitPoints)

        vm.onAction(CalculatorAction.SelectGender(Gender.Female))
        vm.onAction(CalculatorAction.BodyWeightChanged("250"))
        vm.lift("100")
        assertFalse(vm.state.value.bodyWeightError)
        assertNull(vm.state.value.hitPoints)
    }

    @Test
    fun `en imperial pinta libras, valida 44 a 1102 lb y calcula en kg`() {
        val vm = viewModel()
        users.info.complete(info(weight = 133.27, unit = "lbs", system = "imperial"))
        val state = vm.state.value
        assertEquals(MeasureSystem.Imperial, state.system)
        assertEquals("133.27", state.bodyWeightText)
        assertEquals(44.0..1102.0, state.bodyWeightRange)

        vm.lift("264.55")
        assertEquals(101.65, vm.state.value.hitPoints!!, 0.0)

        vm.onAction(CalculatorAction.SetUseProfileWeight(false))
        vm.onAction(CalculatorAction.BodyWeightChanged("43"))
        assertTrue(vm.state.value.bodyWeightError)
        vm.onAction(CalculatorAction.BodyWeightChanged("1102"))
        assertFalse(vm.state.value.bodyWeightError)
    }

    @Test
    fun `un peso de la ficha en otra unidad se pasa a la del sistema`() {
        val vm = viewModel()
        users.info.complete(info(weight = 60.45, unit = "kg", system = "imperial"))

        assertEquals("133.27", vm.state.value.bodyWeightText)
    }

    @Test
    fun `sin peso en la ficha el interruptor se apaga y no se puede encender`() {
        val vm = viewModel()
        users.info.complete(info(weight = 0.0))

        assertFalse(vm.state.value.useProfileWeight)
        assertFalse(vm.state.value.canUseProfileWeight)
        vm.onAction(CalculatorAction.SetUseProfileWeight(true))
        assertFalse(vm.state.value.useProfileWeight)

        vm.onAction(CalculatorAction.BodyWeightChanged("60,45"))
        vm.lift("120")
        assertEquals(101.65, vm.state.value.hitPoints!!, 0.0)
    }

    @Test
    fun `sin ficha (sin red o sin sesion) metrico, Hombre y a mano`() {
        val vm = viewModel()
        users.info.complete(Result.failure(IOException("sin red")))
        with(vm.state.value) {
            assertFalse(profileLoading)
            assertFalse(useProfileWeight)
            assertEquals(MeasureSystem.Metric, system)
            assertEquals(Gender.Male, gender)
        }

        val noSession = viewModel(uid = null)
        assertFalse(noSession.state.value.useProfileWeight)
        assertFalse(noSession.state.value.profileLoading)
    }

    @Test
    fun `el genero de la ficha es el inicial salvo que el usuario ya haya elegido`() {
        val vm = viewModel()
        users.info.complete(info(gender = "female"))
        assertEquals(Gender.Female, vm.state.value.gender)

        val chosen = Users()
        val vm2 = CalculatorViewModel(SettingsFakeAuth("u1"), chosen)
        vm2.onAction(CalculatorAction.SelectGender(Gender.Male))
        chosen.info.complete(info(gender = "female"))
        assertEquals(Gender.Male, vm2.state.value.gender)
    }

    @Test
    fun `si el usuario apago el interruptor antes de llegar la ficha, se queda apagado`() {
        val vm = viewModel()
        vm.onAction(CalculatorAction.SetUseProfileWeight(false))
        vm.onAction(CalculatorAction.BodyWeightChanged("75"))

        users.info.complete(info())

        assertFalse(vm.state.value.useProfileWeight)
        assertEquals("75", vm.state.value.bodyWeightText)
        assertEquals(60.45, vm.state.value.profileWeight!!, 0.0)
    }
}
