package com.hitbosss.presentation.feature.upload

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.ReceiveTurbine
import app.cash.turbine.test
import com.hitbosss.core.upload.PendingHitState
import com.hitbosss.core.upload.PendingHitStore
import com.hitbosss.core.upload.PendingLoad
import com.hitbosss.core.upload.PendingSegments
import com.hitbosss.domain.model.AuthUser
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.Weight
import com.hitbosss.domain.model.WeightUnit
import com.hitbosss.domain.repository.AuthRepository
import com.hitbosss.presentation.designsystem.components.HbRecordState
import com.hitbosss.presentation.navigation.Routes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * Grabar el Hit en dos pasos (UPL-09.3–09.5, 09.A1; B41, B55): permisos (cámara y micrófono juntos, denegado →
 * «Necesitamos tu cámara», micrófono denegado → sin audio), secuencia del Botón grabar, segundo del «Inicio», corte a
 * las 2:30 y el borrador (`Draft`) guardado con desglose y segmentos antes de ir a revisar.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class RecordHitViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val store = PendingHitStore(context)

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        File(context.filesDir, PendingHitStore.DIR).deleteRecursively()
        File(context.filesDir, "recordings").deleteRecursively()
    }

    private class Session(private val uid: String?) : AuthRepository {
        override fun currentUser() = uid?.let { AuthUser(it, null, null, null) }
        override suspend fun signInWithEmailPassword(email: String, password: String) = error("no")
        override suspend fun createUserWithEmailPassword(email: String, password: String) = error("no")
        override suspend fun sendPasswordReset(email: String) = error("no")
        override suspend fun signInWithGoogle(googleIdToken: String) = error("no")
        override fun signOut() = Unit
    }

    private fun viewModel(
        uid: String? = UID,
        unit: String = "kg",
        bar: Double = 20.0,
        plates: Double = 160.0,
        trainingId: Long? = null,
    ) =
        RecordHitViewModel(
            SavedStateHandle(
                mapOf(
                    Routes.RecordHit.EXERCISE to "squat",
                    Routes.RecordHit.UNIT to unit,
                    Routes.RecordHit.BAR to bar.toString(),
                    Routes.RecordHit.PLATES to plates.toString(),
                ) + listOfNotNull(trainingId?.let { Routes.RecordHit.TRAINING_ID to it }),
            ),
            store,
            Session(uid),
            context,
        ).apply {
            clock = { NOW }
            io = dispatcher
            // Robolectric no lee vídeos: aquí «vídeo cerrado» = fichero con algo dentro.
            isPlayable = { it.length() > 0 }
        }

    private fun granted(microphone: Boolean = true) =
        RecordHitAction.PermissionsChecked(camera = true, microphone = microphone, canAskAgain = true, afterRequest = false)

    private fun seconds(s: Double) = (s * 1_000_000_000).toLong()

    /**
     * Acepta la guía si está a la vista, empieza a grabar y devuelve el fichero que pidió a la cámara (con algo dentro,
     * como si hubiera grabado).
     */
    private suspend fun ReceiveTurbine<RecordHitEvent>.startRecording(vm: RecordHitViewModel): File {
        if (vm.state.value.step == RecordStep.Guide) vm.onAction(RecordHitAction.AcceptGuide)
        vm.onAction(RecordHitAction.RecordButton)
        val start = awaitItem() as RecordHitEvent.StartRecording
        start.file.parentFile?.mkdirs()
        start.file.writeBytes(ByteArray(64) { it.toByte() })
        return start.file
    }

    @Test
    fun `al entrar sin permisos pide camara y microfono juntos una sola vez`() = runTest(dispatcher) {
        val vm = viewModel()
        vm.events.test {
            vm.onAction(RecordHitAction.PermissionsChecked(false, false, canAskAgain = true, afterRequest = false))
            assertEquals(RecordHitEvent.RequestPermissions, awaitItem())
            assertEquals(RecordPermission.Unknown, vm.state.value.permission)

            // ON_RESUME tras el diálogo (llega después de la respuesta): no se vuelve a preguntar.
            vm.onAction(RecordHitAction.PermissionsChecked(false, false, canAskAgain = true, afterRequest = true))
            vm.onAction(RecordHitAction.PermissionsChecked(false, false, canAskAgain = true, afterRequest = false))
            expectNoEvents()
        }
        assertEquals(RecordPermission.Denied, vm.state.value.permission)
    }

    @Test
    fun `camara denegada muestra Necesitamos tu camara y Dar permiso pregunta o abre Ajustes`() = runTest(dispatcher) {
        val vm = viewModel()
        vm.events.test {
            vm.onAction(RecordHitAction.PermissionsChecked(false, false, canAskAgain = true, afterRequest = false))
            awaitItem()
            vm.onAction(RecordHitAction.PermissionsChecked(false, false, canAskAgain = true, afterRequest = true))
            assertEquals(RecordPermission.Denied, vm.state.value.permission)

            vm.onAction(RecordHitAction.GrantPermission)
            assertEquals(RecordHitEvent.RequestPermissions, awaitItem())

            // Denegado para siempre: el sistema ya no pregunta.
            vm.onAction(RecordHitAction.PermissionsChecked(false, false, canAskAgain = false, afterRequest = true))
            vm.onAction(RecordHitAction.GrantPermission)
            assertEquals(RecordHitEvent.OpenAppSettings, awaitItem())

            // Al volver de Ajustes con el permiso: la guía.
            vm.onAction(RecordHitAction.PermissionsChecked(true, true, canAskAgain = false, afterRequest = false))
            assertEquals(RecordPermission.Granted, vm.state.value.permission)
            assertEquals(RecordStep.Guide, vm.state.value.step)

            vm.onAction(RecordHitAction.AcceptGuide)
            vm.onAction(RecordHitAction.RecordButton)
            assertTrue((awaitItem() as RecordHitEvent.StartRecording).withAudio)
        }
    }

    @Test
    fun `Ahora no vuelve a Subir Hit`() = runTest(dispatcher) {
        val vm = viewModel()
        vm.events.test {
            vm.onAction(RecordHitAction.NotNow)
            assertEquals(RecordHitEvent.Close, awaitItem())
        }
    }

    @Test
    fun `con el microfono denegado se graba sin audio`() = runTest(dispatcher) {
        val vm = viewModel()
        vm.events.test {
            vm.onAction(granted(microphone = false))
            assertEquals(RecordHitEvent.RequestPermissions, awaitItem())
            vm.onAction(
                RecordHitAction.PermissionsChecked(camera = true, microphone = false, canAskAgain = false, afterRequest = true),
            )
            assertEquals(RecordPermission.Granted, vm.state.value.permission)

            vm.onAction(RecordHitAction.AcceptGuide)
            vm.onAction(RecordHitAction.RecordButton)
            assertFalse((awaitItem() as RecordHitEvent.StartRecording).withAudio)
        }
    }

    @Test
    fun `el boton pasa por empezar, pasar al levantamiento y terminar sin cortar el video`() = runTest(dispatcher) {
        val vm = viewModel()
        vm.onAction(granted())
        assertEquals(HbRecordState.Start, vm.state.value.buttonState)
        assertEquals(Weight(180.0, WeightUnit.Kg), vm.state.value.total)

        vm.events.test {
            startRecording(vm)
            assertEquals(RecordStep.Plates, vm.state.value.step)
            assertEquals(HbRecordState.Lift, vm.state.value.buttonState)

            vm.onAction(RecordHitAction.RecordingProgress(seconds(9.4)))
            assertEquals(9L, vm.state.value.elapsedSeconds)

            vm.onAction(RecordHitAction.RecordButton)
            assertEquals(RecordStep.Lift, vm.state.value.step)
            assertEquals(HbRecordState.Stop, vm.state.value.buttonState)
            expectNoEvents() // pasar al levantamiento no para la cámara

            vm.onAction(RecordHitAction.RecordButton)
            assertEquals(RecordStep.Finishing, vm.state.value.step)
            assertEquals(RecordHitEvent.StopRecording, awaitItem())

            // Terminando: más toques no hacen nada.
            vm.onAction(RecordHitAction.RecordButton)
            vm.onAction(RecordHitAction.Back)
            expectNoEvents()
        }
    }

    @Test
    fun `aceptar la guia deja la camara en espera sin grabar y REC empieza el paso de los discos`() =
        runTest(dispatcher) {
            val vm = viewModel()
            vm.onAction(granted())
            vm.events.test {
                assertEquals(RecordStep.Guide, vm.state.value.step)
                // En la guía el Botón grabar no está: un toque no graba.
                vm.onAction(RecordHitAction.RecordButton)
                assertEquals(RecordStep.Guide, vm.state.value.step)

                vm.onAction(RecordHitAction.AcceptGuide)
                assertEquals(RecordStep.Ready, vm.state.value.step)
                assertFalse(vm.state.value.recording)
                assertEquals(HbRecordState.Start, vm.state.value.buttonState)
                advanceUntilIdle()
                expectNoEvents() // en espera: la cámara no empieza a grabar sola

                // Aceptar otra vez no cambia nada.
                vm.onAction(RecordHitAction.AcceptGuide)
                assertEquals(RecordStep.Ready, vm.state.value.step)
                expectNoEvents()

                vm.onAction(RecordHitAction.RecordButton)
                assertTrue(awaitItem() is RecordHitEvent.StartRecording)
                assertEquals(RecordStep.Plates, vm.state.value.step)
                assertTrue(vm.state.value.recording)
            }
        }

    @Test
    fun `atras con la camara en espera vuelve a Subir Hit sin grabar`() = runTest(dispatcher) {
        val vm = viewModel()
        vm.onAction(granted())
        vm.onAction(RecordHitAction.AcceptGuide)
        vm.events.test {
            vm.onAction(RecordHitAction.Back)
            assertEquals(RecordHitEvent.Close, awaitItem())
        }
    }

    @Test
    fun `un doble toque en Empezar grabacion sigue en el paso de los discos`() = runTest(dispatcher) {
        val vm = viewModel()
        vm.onAction(granted())
        vm.events.test {
            startRecording(vm)
            vm.onAction(RecordHitAction.RecordButton) // segundo toque del doble toque, la cámara aún no graba
            assertEquals(RecordStep.Plates, vm.state.value.step)
            assertEquals(HbRecordState.Lift, vm.state.value.buttonState)
            expectNoEvents()
        }
    }

    @Test
    fun `antes del primer progreso de la camara Pasar al levantamiento no hace nada`() = runTest(dispatcher) {
        val vm = viewModel()
        vm.onAction(granted())
        vm.events.test {
            startRecording(vm)
            repeat(3) { vm.onAction(RecordHitAction.RecordButton) }
            assertEquals(RecordStep.Plates, vm.state.value.step)
            expectNoEvents()
        }
    }

    @Test
    fun `antes del minimo de pesaje sigue en los discos y a los 2 s pasa al levantamiento`() = runTest(dispatcher) {
        val vm = viewModel()
        vm.onAction(granted())
        vm.events.test {
            val file = startRecording(vm)
            vm.onAction(RecordHitAction.RecordingProgress(seconds(1.9)))
            vm.onAction(RecordHitAction.RecordButton)
            assertEquals(RecordStep.Plates, vm.state.value.step)

            vm.onAction(RecordHitAction.RecordingProgress(seconds(RecordHitViewModel.MIN_PLATES_SECONDS.toDouble())))
            vm.onAction(RecordHitAction.RecordButton)
            assertEquals(RecordStep.Lift, vm.state.value.step)
            expectNoEvents()

            vm.onAction(RecordHitAction.RecordingProgress(seconds(4.0)))
            vm.onAction(RecordHitAction.RecordButton)
            assertEquals(RecordHitEvent.StopRecording, awaitItem())
            vm.onAction(RecordHitAction.RecordingFinalized(file, seconds(4.0)))
            advanceUntilIdle()
            val hit = store.get((awaitItem() as RecordHitEvent.Recorded).clientHitId)!!
            assertEquals(PendingSegments(weighInStart = 0.0, weighInEnd = 2.0, liftStart = 2.0), hit.segments)
        }
    }

    @Test
    fun `tocar muchas veces seguidas nunca deja los segmentos en 0 0 0`() = runTest(dispatcher) {
        val vm = viewModel()
        vm.onAction(granted())
        vm.events.test {
            val file = startRecording(vm)
            // Toques sin parar mientras la cámara arranca y graba: solo cuenta el primero tras el mínimo de pesaje.
            repeat(3) { vm.onAction(RecordHitAction.RecordButton) }
            vm.onAction(RecordHitAction.RecordingProgress(seconds(0.5)))
            repeat(3) { vm.onAction(RecordHitAction.RecordButton) }
            assertEquals(RecordStep.Plates, vm.state.value.step)
            vm.onAction(RecordHitAction.RecordingProgress(seconds(2.1)))
            vm.onAction(RecordHitAction.RecordButton)
            vm.onAction(RecordHitAction.RecordButton)
            assertEquals(RecordHitEvent.StopRecording, awaitItem())
            vm.onAction(RecordHitAction.RecordingFinalized(file, seconds(2.2)))
            advanceUntilIdle()
            val segments = store.get((awaitItem() as RecordHitEvent.Recorded).clientHitId)!!.segments!!
            assertEquals(2.1, segments.liftStart, 0.0)
            assertTrue(segments.weighInEnd > 0.0)
        }
    }

    @Test
    fun `al terminar guarda el borrador con desglose, fecha de grabacion y el segundo marcado antes de revisar`() =
        runTest(dispatcher) {
            val vm = viewModel()
            vm.onAction(granted())
            vm.events.test {
                val file = startRecording(vm)
                vm.onAction(RecordHitAction.RecordingProgress(seconds(2.5)))
                vm.onAction(RecordHitAction.RecordButton) // «Inicio» en 2,5 s
                vm.onAction(RecordHitAction.RecordingProgress(seconds(4.9)))
                vm.onAction(RecordHitAction.RecordButton)
                assertEquals(RecordHitEvent.StopRecording, awaitItem())

                vm.onAction(RecordHitAction.RecordingFinalized(file, seconds(5.0)))
                advanceUntilIdle()

                val recorded = awaitItem() as RecordHitEvent.Recorded
                assertEquals(ExerciseId.Squat, recorded.exercise)
                assertEquals(Weight(180.0, WeightUnit.Kg), recorded.total)
                val hit = store.get(recorded.clientHitId)
                assertNotNull(hit)
                hit!!
                assertEquals(PendingHitState.Draft, hit.state)
                assertEquals(UID, hit.uid)
                assertEquals("powerlifting", hit.sport)
                assertEquals("squat", hit.exercise)
                assertEquals("metric", hit.unit)
                assertEquals(listOf(PendingLoad("bar", 20.0), PendingLoad("plates", 160.0)), hit.load)
                assertEquals(NOW, hit.performedAt)
                assertEquals(PendingSegments(weighInStart = 0.0, weighInEnd = 2.5, liftStart = 2.5), hit.segments)
                // Un Hit normal no sustituye a ningún registro.
                assertNull(hit.trainingId)
                // El vídeo está ya en el almacén (se movió, no se copió).
                assertEquals(store.videoFile(recorded.clientHitId), recorded.video)
                assertTrue(recorded.video.exists())
                assertFalse(file.exists())
            }
        }

    @Test
    fun `al convertir un registro en Hit su trainingId queda en el pendiente (UPL-13-1)`() = runTest(dispatcher) {
        val vm = viewModel(trainingId = 31)
        vm.onAction(granted())
        vm.events.test {
            val file = startRecording(vm)
            vm.onAction(RecordHitAction.RecordingProgress(seconds(2.0)))
            vm.onAction(RecordHitAction.RecordButton)
            vm.onAction(RecordHitAction.RecordButton)
            awaitItem()
            vm.onAction(RecordHitAction.RecordingFinalized(file, seconds(3.0)))
            advanceUntilIdle()
            val hit = store.get((awaitItem() as RecordHitEvent.Recorded).clientHitId)!!
            assertEquals(31L, hit.trainingId)
        }
    }

    @Test
    fun `en libras guarda la unidad imperial`() = runTest(dispatcher) {
        val vm = viewModel(unit = "lbs", bar = 45.0, plates = 350.0)
        vm.onAction(granted())
        vm.events.test {
            val file = startRecording(vm)
            vm.onAction(RecordHitAction.RecordingProgress(seconds(2.0)))
            vm.onAction(RecordHitAction.RecordButton)
            vm.onAction(RecordHitAction.RecordButton)
            awaitItem()
            vm.onAction(RecordHitAction.RecordingFinalized(file, seconds(3.0)))
            advanceUntilIdle()
            val hit = store.get((awaitItem() as RecordHitEvent.Recorded).clientHitId)!!
            assertEquals("imperial", hit.unit)
            assertEquals(listOf(PendingLoad("bar", 45.0), PendingLoad("plates", 350.0)), hit.load)
            assertEquals(PendingSegments(0.0, 2.0, 2.0), hit.segments)
        }
    }

    @Test
    fun `a las 2 30 corta la grabacion, avisa y guarda sin segmentos si no se marco el levantamiento`() =
        runTest(dispatcher) {
            val vm = viewModel()
            vm.onAction(granted())
            vm.events.test {
                val file = startRecording(vm)
                vm.onAction(RecordHitAction.RecordingProgress(seconds(149.9)))
                assertEquals(RecordStep.Plates, vm.state.value.step)

                vm.onAction(RecordHitAction.RecordingProgress(seconds(150.0)))
                assertEquals(RecordStep.Finishing, vm.state.value.step)
                assertEquals(RecordHitEvent.StopRecording, awaitItem())

                vm.onAction(RecordHitAction.RecordingFinalized(file, seconds(150.0)))
                advanceUntilIdle()
                assertEquals(RecordHitEvent.LimitReached(150), awaitItem())
                val hit = store.get((awaitItem() as RecordHitEvent.Recorded).clientHitId)!!
                assertNull(hit.segments)
            }
        }

    @Test
    fun `si la camara corta por el maximo tambien avisa`() = runTest(dispatcher) {
        val vm = viewModel()
        vm.onAction(granted())
        vm.events.test {
            val file = startRecording(vm)
            vm.onAction(RecordHitAction.RecordingProgress(seconds(3.0)))
            vm.onAction(RecordHitAction.RecordButton)
            vm.onAction(RecordHitAction.RecordingFinalized(file, seconds(150.0), durationLimitReached = true))
            advanceUntilIdle()
            assertEquals(RecordHitEvent.LimitReached(150), awaitItem())
            val hit = store.get((awaitItem() as RecordHitEvent.Recorded).clientHitId)!!
            assertEquals(3.0, hit.segments!!.liftStart, 0.0)
        }
    }

    @Test
    fun `atras grabando termina la grabacion y el video no se pierde`() = runTest(dispatcher) {
        val vm = viewModel()
        vm.onAction(granted())
        vm.events.test {
            val file = startRecording(vm)
            vm.onAction(RecordHitAction.Back)
            assertEquals(RecordHitEvent.StopRecording, awaitItem())
            vm.onAction(RecordHitAction.RecordingFinalized(file, seconds(1.0)))
            advanceUntilIdle()
            assertTrue(awaitItem() is RecordHitEvent.Recorded)
        }
    }

    @Test
    fun `atras en la guia vuelve a Subir Hit`() = runTest(dispatcher) {
        val vm = viewModel()
        vm.onAction(granted())
        vm.events.test {
            vm.onAction(RecordHitAction.Back)
            assertEquals(RecordHitEvent.Close, awaitItem())
        }
    }

    @Test
    fun `pasar a segundo plano grabando termina la grabacion`() = runTest(dispatcher) {
        val vm = viewModel()
        vm.onAction(granted())
        vm.events.test {
            startRecording(vm)
            vm.onAction(RecordHitAction.Interrupted)
            assertEquals(RecordHitEvent.StopRecording, awaitItem())
            assertEquals(RecordStep.Finishing, vm.state.value.step)
        }
    }

    @Test
    fun `si la camara no deja video vuelve a la camara en espera con un aviso y no guarda nada`() = runTest(dispatcher) {
        val vm = viewModel()
        vm.onAction(granted())
        vm.events.test {
            val file = startRecording(vm)
            vm.onAction(RecordHitAction.RecordingFinalized(file, 0, failed = true))
            assertEquals(RecordHitEvent.Failed(canRetry = false), awaitItem())
            assertEquals(RecordStep.Ready, vm.state.value.step)
            assertTrue(store.list(UID).isEmpty())
        }
    }

    @Test
    fun `si no se puede guardar el borrador el video no se borra y Reintentar lo guarda`() = runTest(dispatcher) {
        val vm = viewModel()
        vm.onAction(granted())
        // El almacén no se puede crear: en su sitio hay un fichero.
        val pending = File(context.filesDir, PendingHitStore.DIR)
        pending.deleteRecursively()
        pending.writeText("x")
        vm.events.test {
            val first = startRecording(vm)
            vm.onAction(RecordHitAction.RecordingProgress(seconds(2.0)))
            vm.onAction(RecordHitAction.RecordButton)
            vm.onAction(RecordHitAction.RecordButton)
            assertEquals(RecordHitEvent.StopRecording, awaitItem())
            vm.onAction(RecordHitAction.RecordingFinalized(first, seconds(5.0)))
            advanceUntilIdle()
            assertEquals(RecordHitEvent.Failed(canRetry = true), awaitItem())
            assertEquals(RecordStep.Ready, vm.state.value.step)
            assertTrue(first.exists())

            // Otra grabación: el barrido de recordings/ borra lo que no es vídeo (un resto vacío), no el grabado.
            val stale = File(first.parentFile, "muerto.mp4").apply { writeBytes(ByteArray(0)) }
            val second = startRecording(vm)
            advanceUntilIdle()
            assertTrue(first.exists())
            assertTrue(second.exists())
            assertFalse(stale.exists())
            vm.onAction(RecordHitAction.Back)
            assertEquals(RecordHitEvent.StopRecording, awaitItem())
            vm.onAction(RecordHitAction.RecordingFinalized(second, seconds(1.0)))
            advanceUntilIdle()
            assertEquals(RecordHitEvent.Failed(canRetry = true), awaitItem())

            // Ya se puede guardar: «Reintentar» guarda el último que falló y pasa a revisarlo.
            pending.delete()
            vm.onAction(RecordHitAction.RetrySave)
            advanceUntilIdle()
            val recorded = awaitItem() as RecordHitEvent.Recorded
            assertNotNull(store.get(recorded.clientHitId))
            assertFalse(second.exists())
            // El primero sigue en recordings/: nunca se borra un vídeo cerrado.
            assertTrue(first.exists())
        }
    }

    @Test
    fun `cambiar de camara alterna la lente`() {
        val vm = viewModel()
        vm.onAction(RecordHitAction.SwitchCamera)
        assertEquals(CameraLens.Front, vm.state.value.lens)
        vm.onAction(RecordHitAction.SwitchCamera)
        assertEquals(CameraLens.Back, vm.state.value.lens)
    }

    private companion object {
        const val UID = "uid-1"
        const val NOW = 1_763_900_000L
    }
}
