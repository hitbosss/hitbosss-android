package com.hitbosss.presentation.feature.whatsnew

import app.cash.turbine.test
import com.hitbosss.core.deeplink.AppLink
import com.hitbosss.core.deeplink.DeepLinkBus
import com.hitbosss.domain.model.WhatsNew
import com.hitbosss.domain.repository.WhatsNewRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

/**
 * Novedades sobre el Ranking (LOG-09): se enseña la pendiente hasta cerrarla (y entonces queda vista), y un enlace por
 * abrir va antes.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class WhatsNewViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    /** Lo guardado en el móvil: lo comparten los ViewModels de un mismo test (arranques distintos). */
    private class FakeWhatsNew(private var pending: WhatsNew?) : WhatsNewRepository {
        var markedSeen = 0
        override fun recordInstall() = Unit
        override fun pending(): WhatsNew? = pending
        override fun markSeen() {
            markedSeen++
            pending = null
        }
    }

    private val bus = DeepLinkBus()

    @Test
    fun `ensena la pendiente y al cerrarla queda vista y no vuelve`() = runTest {
        val repository = FakeWhatsNew(WhatsNew.Progress)
        val vm = WhatsNewViewModel(repository, bus)
        assertEquals(WhatsNew.Progress, vm.state.value)

        vm.onDismiss()
        advanceUntilIdle()

        assertNull(vm.state.value)
        assertEquals(1, repository.markedSeen)
        assertNull(WhatsNewViewModel(repository, bus).state.value)
    }

    @Test
    fun `sin novedad pendiente no ensena nada ni marca nada`() = runTest {
        val repository = FakeWhatsNew(null)
        val vm = WhatsNewViewModel(repository, bus)

        vm.onDismiss()
        advanceUntilIdle()

        assertNull(vm.state.value)
        assertEquals(0, repository.markedSeen)
    }

    @Test
    fun `un doble toque en Aceptar la marca una vez`() = runTest {
        val repository = FakeWhatsNew(WhatsNew.Progress)
        val vm = WhatsNewViewModel(repository, bus)

        vm.onDismiss()
        vm.onDismiss()

        assertEquals(1, repository.markedSeen)
    }

    @Test
    fun `con un enlace por abrir espera y sale cuando el enlace se ha abierto`() = runTest {
        bus.post(AppLink.Profile("marcos_82"))
        val repository = FakeWhatsNew(WhatsNew.Progress)
        val vm = WhatsNewViewModel(repository, bus)

        vm.state.test {
            assertNull(awaitItem())
            bus.take(AppLink.Profile("marcos_82"))
            assertEquals(WhatsNew.Progress, awaitItem())
        }
        assertEquals(0, repository.markedSeen)
    }

    @Test
    fun `un enlace que llega con el aviso abierto lo quita sin marcarlo y vuelve despues`() = runTest {
        val repository = FakeWhatsNew(WhatsNew.Progress)
        val vm = WhatsNewViewModel(repository, bus)

        vm.state.test {
            assertEquals(WhatsNew.Progress, awaitItem())
            bus.post(AppLink.PendingHits)
            assertNull(awaitItem())
            bus.take(AppLink.PendingHits)
            assertEquals(WhatsNew.Progress, awaitItem())
        }
        assertEquals(0, repository.markedSeen)
    }
}
