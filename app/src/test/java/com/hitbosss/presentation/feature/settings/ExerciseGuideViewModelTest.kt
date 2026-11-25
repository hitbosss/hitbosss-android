package com.hitbosss.presentation.feature.settings

import androidx.lifecycle.SavedStateHandle
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hitbosss.R
import com.hitbosss.domain.model.ExerciseId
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Guía de un ejercicio (F8.3b, SET-07.2): el ejercicio de la ruta, la columna de peso en el sistema del usuario, el
 * género inicial de la ficha (sin pisar el que ya eligió el usuario), sin ficha métrico y Masculino, los rangos como el
 * Figma con los umbrales de `TutorialThresholds` y el vídeo a pantalla completa.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class ExerciseGuideViewModelTest {

    /** La ficha llega cuando el test la completa (o falla). */
    private class Users(private val base: UserRepository = SettingsFakeUsers()) : UserRepository by base {
        val info = CompletableDeferred<Result<PersonalInfo>>()
        var calls = 0
        override suspend fun getPersonalInfo(userId: String): Result<PersonalInfo> {
            calls++
            return info.await()
        }
    }

    private val users = Users()

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(apiKey: String?, uid: String? = "u1") = ExerciseGuideViewModel(
        SavedStateHandle(apiKey?.let { mapOf("apiKey" to it) } ?: emptyMap()),
        SettingsFakeAuth(uid),
        users,
    )

    private fun info(system: String, gender: String) =
        Result.success(PersonalInfo(gender = gender, weight = Measurement(60.0, "kg"), measurementSystem = system))

    @Test
    fun `abre el ejercicio de la ruta y uno sin guia cae en Sentadilla`() {
        assertEquals(ExerciseId.Snatch, viewModel("snatch").state.value.guide.exercise)
        assertEquals(ExerciseId.Squat, viewModel("official").state.value.guide.exercise)
        assertEquals(ExerciseId.Squat, viewModel(null).state.value.guide.exercise)
    }

    @Test
    fun `mientras llega la ficha, metrico y Masculino con los rangos del Figma en kg`() {
        val state = viewModel("squat").state.value

        assertEquals(MeasureSystem.Metric, state.system)
        assertEquals(Gender.Male, state.gender)
        assertEquals(
            listOf(
                GuideThresholdRow(ThresholdLevel.Beginner, "0 – 59", "0 – 55"),
                GuideThresholdRow(ThresholdLevel.Noob, "60 – 99", "56 – 75"),
                GuideThresholdRow(ThresholdLevel.Intermediate, "100 – 139", "76 – 95"),
                GuideThresholdRow(ThresholdLevel.Advanced, "140 – 169", "96 – 110"),
                GuideThresholdRow(ThresholdLevel.Elite, "170+", "111+"),
            ),
            state.rows,
        )
    }

    @Test
    fun `con la ficha, la columna de peso va en su sistema y la tabla en su genero`() {
        val vm = viewModel("snatch")

        users.info.complete(info(system = "imperial", gender = "female"))

        val state = vm.state.value
        assertEquals(MeasureSystem.Imperial, state.system)
        assertEquals(Gender.Female, state.gender)
        assertEquals(GuideThresholdRow(ThresholdLevel.Beginner, "0 – 53", "0 – 26"), state.rows.first())
        assertEquals(GuideThresholdRow(ThresholdLevel.Elite, "154+", "71+"), state.rows.last())
    }

    @Test
    fun `el genero elegido no lo pisa la ficha que llega tarde`() {
        val vm = viewModel("squat")

        vm.onAction(ExerciseGuideAction.SelectGender(Gender.Female))
        users.info.complete(info(system = "imperial", gender = "male"))

        assertEquals(Gender.Female, vm.state.value.gender)
        assertEquals(MeasureSystem.Imperial, vm.state.value.system)
        assertEquals("0 – 75", vm.state.value.rows.first().weight)
    }

    @Test
    fun `sin ficha se queda en metrico y Masculino, y sin sesion ni la pide`() {
        val vm = viewModel("deadlift")
        users.info.complete(Result.failure(IOException("sin red")))
        assertEquals(MeasureSystem.Metric, vm.state.value.system)
        assertEquals(Gender.Male, vm.state.value.gender)

        val calls = users.calls
        viewModel("deadlift", uid = null)
        assertEquals(calls, users.calls)
    }

    @Test
    fun `el video se abre y se cierra`() {
        val vm = viewModel("clean")

        vm.onAction(ExerciseGuideAction.OpenVideo)
        assertTrue(vm.state.value.videoOpen)
        vm.onAction(ExerciseGuideAction.CloseVideo)
        assertFalse(vm.state.value.videoOpen)
    }

    @Test
    fun `cada ejercicio de la guia tiene umbrales, video y Snatch graba como Sentadilla`() {
        assertEquals(ExerciseId.entries.filter { it.sport != null }, ExerciseGuide.all.map { it.exercise })
        ExerciseGuide.all.forEach { guide ->
            assertEquals(5, guide.thresholds.maleRows.size)
            assertEquals(5, guide.thresholds.femaleRows.size)
            assertTrue(guide.videoUrl.endsWith(".mp4"))
        }
        assertEquals(R.array.settings_guide_squat_recording, ExerciseGuide.of("snatch").recording)
        assertEquals("170+", thresholdRange("170+"))
    }
}
