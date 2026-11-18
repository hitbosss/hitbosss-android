package com.hitbosss.presentation.navigation

import app.cash.turbine.test
import com.hitbosss.core.deeplink.AppLink
import com.hitbosss.core.deeplink.DeepLinkBus
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Cuándo se abre un enlace (F2.4, API·P3): solo con el usuario en la app ([AppLinksViewModel.onLocationChanged] con
 * `inApp`); sin sesión espera en la cola y se abre al entrar; si se sale de la sesión antes de abrirlo, se descarta
 * (no pasa a la sesión siguiente).
 */
class AppLinksViewModelTest {

    private val bus = DeepLinkBus()
    private val vm = AppLinksViewModel(bus)

    private val profile = AppLink.Profile("Marcos_82")

    @Test
    fun `un enlace no se abre hasta que el usuario esta en la app`() = runTest {
        vm.toOpen.test {
            assertNull(awaitItem())
            bus.post(profile)
            vm.onLocationChanged(SessionArea.Launch, inApp = false)
            expectNoEvents()

            vm.onLocationChanged(SessionArea.Session, inApp = true)
            assertEquals(profile, awaitItem())
        }
    }

    @Test
    fun `sin sesion el enlace espera en Acceso y se abre al entrar`() = runTest {
        vm.onLocationChanged(SessionArea.Launch, inApp = false)
        bus.post(profile)
        vm.onLocationChanged(SessionArea.Access, inApp = false) // bienvenida
        vm.onLocationChanged(SessionArea.Access, inApp = false) // iniciar sesión
        vm.onLocationChanged(SessionArea.Session, inApp = false) // ficha de competición
        assertEquals(profile, bus.pending.value)

        vm.toOpen.test {
            assertNull(awaitItem())
            vm.onLocationChanged(SessionArea.Session, inApp = true)
            assertEquals(profile, awaitItem())
        }
    }

    @Test
    fun `al salir de la sesion se descarta el enlace pendiente`() = runTest {
        vm.onLocationChanged(SessionArea.Session, inApp = false) // ficha de competición
        bus.post(profile)

        vm.onLocationChanged(SessionArea.Access, inApp = false) // cancela la ficha o cierra sesión

        assertNull(bus.pending.value)
        vm.toOpen.test {
            vm.onLocationChanged(SessionArea.Session, inApp = true) // otra sesión
            assertNull(awaitItem())
            expectNoEvents()
        }
    }

    @Test
    fun `del splash a Acceso el enlace se conserva`() {
        bus.post(profile)
        vm.onLocationChanged(SessionArea.Launch, inApp = false)
        vm.onLocationChanged(SessionArea.Access, inApp = false)

        assertEquals(profile, bus.pending.value)
    }

    @Test
    fun `tomar el enlace lo quita de la cola una sola vez`() {
        bus.post(profile)

        assertTrue(vm.take(profile))
        assertFalse(vm.take(profile))
        assertNull(bus.pending.value)
    }

    @Test
    fun `un enlace nuevo sustituye al pendiente y el viejo ya no se puede tomar`() {
        bus.post(profile)
        bus.post(AppLink.Hit(7))

        assertFalse(vm.take(profile))
        assertEquals(AppLink.Hit(7), bus.pending.value)
    }

    /** F3.5: quien ha olvidado la contraseña no tiene sesión; el enlace del correo se abre en Acceso. */
    @Test
    fun `el enlace de recuperar contrasena se abre en Acceso y los demas esperan`() = runTest {
        val reset = AppLink.ResetPassword("c0d3")
        vm.toOpen.test {
            assertNull(awaitItem())
            bus.post(profile)
            vm.onLocationChanged(SessionArea.Access, inApp = false, inAccess = true)
            expectNoEvents()

            bus.post(reset)
            assertEquals(reset, awaitItem())
        }
    }

    @Test
    fun `el enlace de recuperar contrasena espera a que acabe el fundido del splash`() = runTest {
        val reset = AppLink.ResetPassword("c0d3")
        bus.post(reset)
        vm.toOpen.test {
            assertNull(awaitItem())
            vm.onLocationChanged(SessionArea.Launch, inApp = false)
            vm.onLocationChanged(SessionArea.Access, inApp = false, inAccess = false) // fundido del splash
            expectNoEvents()

            vm.onLocationChanged(SessionArea.Access, inApp = false, inAccess = true)
            assertEquals(reset, awaitItem())
        }
    }

    /** No es de ninguna sesión: p. ej. llega en la ficha de competición, se cancela la ficha y se abre en Acceso. */
    @Test
    fun `al salir de la sesion el enlace de recuperar contrasena se conserva y se abre en Acceso`() = runTest {
        val reset = AppLink.ResetPassword("c0d3")
        vm.onLocationChanged(SessionArea.Session, inApp = false) // ficha de competición
        bus.post(reset)

        vm.onLocationChanged(SessionArea.Access, inApp = false, inAccess = true)

        assertEquals(reset, bus.pending.value)
        vm.toOpen.test { assertEquals(reset, awaitItem()) }
    }

    @Test
    fun `con sesion el enlace de recuperar contrasena se abre en la app`() = runTest {
        val reset = AppLink.ResetPassword("c0d3")
        vm.onLocationChanged(SessionArea.Session, inApp = true)
        vm.toOpen.test {
            assertNull(awaitItem())
            bus.post(reset)
            assertEquals(reset, awaitItem())
        }
    }

    @Test
    fun `publicar sin enlace no borra el pendiente`() {
        bus.post(profile)
        bus.post(null) // p. ej. el intent del icono de la app

        assertEquals(profile, bus.pending.value)
    }
}
