package com.hitbosss.core

import com.hitbosss.domain.model.MeasureSystem
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** [MeasureSystemStore]: solo un cambio de un sistema ya sabido a otro avisa a las pantallas (y vacía las cachés). */
@OptIn(ExperimentalCoroutinesApi::class)
class MeasureSystemStoreTest {

    private val refresh = RefreshCoordinator()
    private val store = MeasureSystemStore(refresh)

    @Test
    fun `saberlo por primera vez, repetirlo o un null no avisan`() = runTest(UnconfinedTestDispatcher()) {
        val signals = mutableListOf<String>()
        backgroundScope.launch { refresh.ranking.collect { signals += "ranking:$it" } }
        backgroundScope.launch { refresh.profile.collect { signals += "profile:$it" } }
        backgroundScope.launch { refresh.metrics.collect { signals += "metrics" } }

        assertFalse(store.update(MeasureSystem.Metric))
        assertFalse(store.update(MeasureSystem.Metric))
        assertFalse(store.update(null))

        assertEquals(MeasureSystem.Metric, store.current)
        assertTrue(signals.isEmpty())
    }

    @Test
    fun `cambiar de uno sabido a otro avisa una vez y vacia las caches`() = runTest(UnconfinedTestDispatcher()) {
        val signals = mutableListOf<String>()
        backgroundScope.launch { refresh.ranking.collect { signals += "ranking:$it" } }
        backgroundScope.launch { refresh.profile.collect { signals += "profile:$it" } }
        backgroundScope.launch { refresh.metrics.collect { signals += "metrics" } }
        var cleared = 0
        refresh.clearWithRanking { cleared++ }
        store.update(MeasureSystem.Metric)

        assertTrue(store.update(MeasureSystem.Imperial))

        assertEquals(MeasureSystem.Imperial, store.current)
        assertEquals(listOf("ranking:Units", "profile:Units", "metrics"), signals)
        assertEquals(1, cleared)
    }

    @Test
    fun `cambiar de sesion lo olvida sin avisar`() = runTest(UnconfinedTestDispatcher()) {
        store.update(MeasureSystem.Imperial)
        refresh.onSessionChanged()
        assertNull(store.current)
        assertFalse(store.update(MeasureSystem.Metric))
    }
}
