package com.hitbosss.presentation.navigation

import app.cash.turbine.test
import com.hitbosss.core.SessionEvents
import com.hitbosss.domain.model.AuthUser
import com.hitbosss.domain.repository.AuthRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

/**
 * Sesión caducada (F2.3, A9): el aviso de [SessionEvents.expired] cierra la sesión y pide volver a Acceso **una vez**,
 * según dónde esté el usuario ([SessionArea]): en la app, sí; en Acceso o en la actualización obligatoria, nada; en el
 * splash, espera a su destino.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class SessionViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val events = SessionEvents()
    private val auth = FakeAuth()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private class FakeAuth : AuthRepository {
        var signOuts = 0
        override fun currentUser(): AuthUser? = null
        override suspend fun signInWithEmailPassword(email: String, password: String) = error("no usado")
        override suspend fun createUserWithEmailPassword(email: String, password: String) = error("no usado")
        override suspend fun sendPasswordReset(email: String) = error("no usado")
        override suspend fun confirmPasswordReset(code: String, newPassword: String) = error("no usado")
        override suspend fun verifyPasswordResetCode(code: String) = error("no usado")
        override suspend fun signInWithGoogle(googleIdToken: String) = error("no usado")
        override fun signOut() {
            signOuts++
        }
    }

    private fun viewModel(area: SessionArea? = null) = SessionViewModel(events, auth).also { vm ->
        dispatcher.scheduler.runCurrent() // empieza a escuchar
        area?.let(vm::onAreaChanged)
    }

    @Test
    fun `en la app una caducidad cierra la sesion y pide volver a Acceso`() = runTest {
        val vm = viewModel(SessionArea.Session)

        vm.leaveToAccess.test {
            events.sessionExpired()
            runCurrent()

            awaitItem()
            assertEquals(1, auth.signOuts)
            expectNoEvents()
        }
    }

    @Test
    fun `varios 401 a la vez cuentan como uno`() = runTest {
        val vm = viewModel(SessionArea.Session)

        vm.leaveToAccess.test {
            repeat(3) { events.sessionExpired() }
            runCurrent()
            awaitItem()

            // Los que llegan después, mientras la pantalla aún no ha salido de la app, tampoco repiten.
            events.sessionExpired()
            runCurrent()
            events.sessionExpired()
            runCurrent()

            expectNoEvents()
            assertEquals(1, auth.signOuts)
        }
    }

    @Test
    fun `en Acceso se ignora y no queda pendiente para la sesion siguiente`() = runTest {
        val vm = viewModel(SessionArea.Access)

        vm.leaveToAccess.test {
            events.sessionExpired()
            runCurrent()
            expectNoEvents()

            // Entra en la app: el aviso de antes no cierra la sesión nueva.
            vm.onAreaChanged(SessionArea.Session)
            runCurrent()
            expectNoEvents()
            assertEquals(0, auth.signOuts)
        }
    }

    @Test
    fun `en la actualizacion obligatoria no se sale de ella`() = runTest {
        val vm = viewModel(SessionArea.Blocking)

        vm.leaveToAccess.test {
            events.sessionExpired()
            runCurrent()

            expectNoEvents()
            assertEquals(0, auth.signOuts)
        }
    }

    @Test
    fun `durante el splash espera a su destino y si es la app sale`() = runTest {
        val vm = viewModel(SessionArea.Launch)

        vm.leaveToAccess.test {
            events.sessionExpired()
            runCurrent()
            expectNoEvents()
            assertEquals(0, auth.signOuts)

            vm.onAreaChanged(SessionArea.Session)
            runCurrent()
            awaitItem()
            assertEquals(1, auth.signOuts)
        }
    }

    @Test
    fun `antes de saber donde esta espera como en el splash`() = runTest {
        val vm = viewModel(area = null)

        vm.leaveToAccess.test {
            events.sessionExpired()
            runCurrent()
            expectNoEvents()

            vm.onAreaChanged(SessionArea.Session)
            awaitItem()
        }
    }

    @Test
    fun `durante el splash, si su destino es Acceso no hace nada`() = runTest {
        val vm = viewModel(SessionArea.Launch)

        vm.leaveToAccess.test {
            events.sessionExpired()
            runCurrent()
            vm.onAreaChanged(SessionArea.Access)
            vm.onAreaChanged(SessionArea.Session)
            runCurrent()

            expectNoEvents()
            assertEquals(0, auth.signOuts)
        }
    }

    @Test
    fun `tras volver a Acceso y entrar otra vez, una caducidad nueva vuelve a cerrar`() = runTest {
        val vm = viewModel(SessionArea.Session)

        vm.leaveToAccess.test {
            events.sessionExpired()
            runCurrent()
            awaitItem()

            vm.onAreaChanged(SessionArea.Access)
            vm.onAreaChanged(SessionArea.Session)
            events.sessionExpired()
            runCurrent()

            awaitItem()
            assertEquals(2, auth.signOuts)
        }
    }

    @Test
    fun `el aviso que llega sin nadie escuchando la salida se entrega despues`() = runTest {
        val vm = viewModel(SessionArea.Session)
        events.sessionExpired()
        runCurrent()

        // La actividad estaba parada: la sesión ya está cerrada y la salida espera a que se vuelva a escuchar.
        assertEquals(1, auth.signOuts)
        vm.leaveToAccess.test { awaitItem() }
    }
}
