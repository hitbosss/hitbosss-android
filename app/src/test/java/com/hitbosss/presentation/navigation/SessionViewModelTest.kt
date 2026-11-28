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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Sesión caducada en mitad del uso (Login/Flujo 10.3, A9): el aviso de [SessionEvents.expired] abre el diálogo **una
 * vez**, según dónde esté el usuario ([SessionArea]): en la app, sí; en Acceso o en la actualización obligatoria, nada;
 * en el splash, espera a su destino. «Iniciar sesión» cierra la sesión y pide Iniciar sesión con la cuenta que tenía.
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
        var user: AuthUser? = AuthUser(uid = "u1", email = "marcos.vidal@email.com", displayName = null, photoUrl = null)
        override fun currentUser(): AuthUser? = user
        override suspend fun signInWithEmailPassword(email: String, password: String) = error("no usado")
        override suspend fun createUserWithEmailPassword(email: String, password: String) = error("no usado")
        override suspend fun sendPasswordReset(email: String) = error("no usado")
        override suspend fun confirmPasswordReset(code: String, newPassword: String) = error("no usado")
        override suspend fun verifyPasswordResetCode(code: String) = error("no usado")
        override suspend fun signInWithGoogle(googleIdToken: String) = error("no usado")
        override fun signOut() {
            signOuts++
            user = null
        }
    }

    private var now = 1_000_000L

    private fun viewModel(area: SessionArea? = null) = SessionViewModel(events, auth).also { vm ->
        vm.clock = { now }
        dispatcher.scheduler.runCurrent() // empieza a escuchar
        area?.let(vm::onAreaChanged)
    }

    private val account = ExpiredSession(uid = "u1", email = "marcos.vidal@email.com", google = false)

    @Test
    fun `en la app una caducidad abre el dialogo sin cerrar aun la sesion`() = runTest {
        val vm = viewModel(SessionArea.Session)

        vm.openSignIn.test {
            events.sessionExpired()
            runCurrent()

            assertTrue(vm.dialog.value)
            assertEquals(0, auth.signOuts)
            expectNoEvents()
        }
    }

    @Test
    fun `iniciar sesion del dialogo cierra la sesion y pide iniciar sesion con la cuenta`() = runTest {
        val vm = viewModel(SessionArea.Session)
        events.sessionExpired()
        runCurrent()

        vm.openSignIn.test {
            vm.onSignInFromDialog()

            assertEquals(account, awaitItem())
            assertFalse(vm.dialog.value)
            assertEquals(1, auth.signOuts)
            // Un segundo toque (o uno que llega tarde) no repite.
            vm.onSignInFromDialog()
            expectNoEvents()
            assertEquals(1, auth.signOuts)
        }
    }

    @Test
    fun `con google la cuenta lo dice`() = runTest {
        auth.user = auth.user!!.copy(google = true)
        val vm = viewModel(SessionArea.Session)
        events.sessionExpired()
        runCurrent()

        vm.openSignIn.test {
            vm.onSignInFromDialog()
            assertEquals(account.copy(google = true), awaitItem())
        }
    }

    @Test
    fun `si firebase ya cerro la sesion se usa la cuenta apuntada al entrar en la app`() = runTest {
        val vm = viewModel(SessionArea.Session)
        auth.user = null // Firebase cierra la sesión él solo al rechazar el token
        events.sessionExpired()
        runCurrent()

        vm.openSignIn.test {
            vm.onSignInFromDialog()
            assertEquals(account, awaitItem())
        }
    }

    @Test
    fun `varios 401 a la vez cuentan como uno`() = runTest {
        val vm = viewModel(SessionArea.Session)

        vm.openSignIn.test {
            repeat(3) { events.sessionExpired() }
            runCurrent()
            vm.onSignInFromDialog()
            awaitItem()

            // Los que llegan después, mientras la pantalla aún no ha salido de la app, tampoco repiten.
            events.sessionExpired()
            runCurrent()
            assertFalse(vm.dialog.value)
            expectNoEvents()
            assertEquals(1, auth.signOuts)
        }
    }

    @Test
    fun `en Acceso se ignora y no queda pendiente para la sesion siguiente`() = runTest {
        val vm = viewModel(SessionArea.Access)

        events.sessionExpired()
        runCurrent()
        assertFalse(vm.dialog.value)

        // Entra en la app: el aviso de antes no abre el diálogo en la sesión nueva.
        vm.onAreaChanged(SessionArea.Session)
        runCurrent()
        assertFalse(vm.dialog.value)
        assertEquals(0, auth.signOuts)
    }

    @Test
    fun `en la actualizacion obligatoria no se sale de ella`() = runTest {
        val vm = viewModel(SessionArea.Blocking)

        events.sessionExpired()
        runCurrent()

        assertFalse(vm.dialog.value)
        assertEquals(0, auth.signOuts)
    }

    @Test
    fun `durante el splash espera a su destino y si es la app abre el dialogo`() = runTest {
        val vm = viewModel(SessionArea.Launch)

        events.sessionExpired()
        runCurrent()
        assertFalse(vm.dialog.value)

        vm.onAreaChanged(SessionArea.Session)
        runCurrent()
        assertTrue(vm.dialog.value)
    }

    @Test
    fun `antes de saber donde esta espera como en el splash`() = runTest {
        val vm = viewModel(area = null)

        events.sessionExpired()
        runCurrent()
        assertFalse(vm.dialog.value)

        vm.onAreaChanged(SessionArea.Session)
        assertTrue(vm.dialog.value)
    }

    @Test
    fun `durante el splash, si su destino es Acceso no hace nada`() = runTest {
        val vm = viewModel(SessionArea.Launch)

        events.sessionExpired()
        runCurrent()
        vm.onAreaChanged(SessionArea.Access)
        vm.onAreaChanged(SessionArea.Session)
        runCurrent()

        assertFalse(vm.dialog.value)
        assertEquals(0, auth.signOuts)
    }

    @Test
    fun `tras volver a entrar, una caducidad nueva vuelve a abrir el dialogo`() = runTest {
        val vm = viewModel(SessionArea.Session)

        vm.openSignIn.test {
            events.sessionExpired()
            runCurrent()
            vm.onSignInFromDialog()
            awaitItem()

            vm.onAreaChanged(SessionArea.Access) // Iniciar sesión
            auth.user = AuthUser(uid = "u1", email = "marcos.vidal@email.com", displayName = null, photoUrl = null)
            vm.onAreaChanged(SessionArea.Session)
            now += SessionViewModel.REENTRY_GRACE_MS // pasada la ventana de los 401 de antes
            events.sessionExpired()
            runCurrent()
            assertTrue(vm.dialog.value)

            vm.onSignInFromDialog()
            awaitItem()
            assertEquals(2, auth.signOuts)
        }
    }

    /** Una petición que salió sin sesión (estando en Iniciar sesión) vuelve con 401 justo después de volver a entrar. */
    @Test
    fun `tras volver a entrar un 401 de antes no reabre el dialogo, pero uno posterior si`() = runTest {
        val vm = viewModel(SessionArea.Session)
        events.sessionExpired()
        runCurrent()
        vm.onSignInFromDialog()
        vm.onAreaChanged(SessionArea.Access)
        auth.user = AuthUser(uid = "u1", email = "marcos.vidal@email.com", displayName = null, photoUrl = null)
        vm.onAreaChanged(SessionArea.Session)

        now += SessionViewModel.REENTRY_GRACE_MS - 1
        events.sessionExpired()
        runCurrent()
        assertFalse(vm.dialog.value)

        now += 1
        events.sessionExpired()
        runCurrent()
        assertTrue(vm.dialog.value)
    }

    @Test
    fun `al entrar en la app sin venir del dialogo no hay ventana`() = runTest {
        val vm = viewModel(SessionArea.Launch)
        vm.onAreaChanged(SessionArea.Session)

        events.sessionExpired()
        runCurrent()

        assertTrue(vm.dialog.value)
    }

    @Test
    fun `grabando el dialogo espera y sale al dejar de grabar`() = runTest {
        val vm = viewModel()
        vm.onAreaChanged(SessionArea.Session, dialogAllowed = false)

        events.sessionExpired()
        runCurrent()
        assertFalse(vm.dialog.value)

        vm.onAreaChanged(SessionArea.Session, dialogAllowed = true)
        assertTrue(vm.dialog.value)
    }

    @Test
    fun `sin cuenta apuntada pide iniciar sesion sin uid`() = runTest {
        auth.user = null
        val vm = viewModel(SessionArea.Session)
        events.sessionExpired()
        runCurrent()

        vm.openSignIn.test {
            vm.onSignInFromDialog()
            assertEquals(ExpiredSession(uid = null, email = "", google = false), awaitItem())
        }
    }

    @Test
    fun `la peticion que llega sin nadie escuchando se entrega despues`() = runTest {
        val vm = viewModel(SessionArea.Session)
        events.sessionExpired()
        runCurrent()
        vm.onSignInFromDialog()

        // La actividad estaba parada: la sesión ya está cerrada y la navegación espera a que se vuelva a escuchar.
        assertEquals(1, auth.signOuts)
        vm.openSignIn.test { assertEquals(account, awaitItem()) }
    }
}
