package com.hitbosss.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Qué novedad toca según la versión instalada y la vista (LOG-09, B16). */
class WhatsNewTest {

    @Test
    fun `quien viene de la 3x sin nada guardado ve la de la 4_0`() {
        assertEquals(WhatsNew.Progress, WhatsNew.pending(installedVersion = "4.0.0", seenVersion = WhatsNew.NONE_SEEN))
    }

    @Test
    fun `quien salta de la 3x a una 4_0 posterior tambien la ve`() {
        assertEquals(WhatsNew.Progress, WhatsNew.pending(installedVersion = "4.0.2", seenVersion = "3.0.2"))
    }

    @Test
    fun `ya vista o instalada con ella no vuelve a salir`() {
        assertNull(WhatsNew.pending(installedVersion = "4.0.0", seenVersion = "4.0.0"))
        assertNull(WhatsNew.pending(installedVersion = "4.0.1", seenVersion = "4.0.0"))
        assertNull(WhatsNew.pending(installedVersion = "4.1", seenVersion = "4.0.3"))
    }

    @Test
    fun `una version anterior a la novedad no la ve aunque no haya visto nada`() {
        assertNull(WhatsNew.pending(installedVersion = "3.0.2", seenVersion = WhatsNew.NONE_SEEN))
    }

    @Test
    fun `de varias pendientes sale solo la mas nueva que ya esta instalada`() {
        val versions = listOf("4.2.0", "4.0.0", "4.3.0", "4.1.0")
        assertEquals("4.2.0", WhatsNew.pendingVersion("4.2.5", "4.0.0", versions))
        assertEquals("4.1.0", WhatsNew.pendingVersion("4.1.0", WhatsNew.NONE_SEEN, versions))
        assertEquals("4.3.0", WhatsNew.pendingVersion("5", "4.2.0", versions))
        assertNull(WhatsNew.pendingVersion("4.3.0", "4.3.0", versions))
        assertNull(WhatsNew.pendingVersion("4.0.9", "4.0.0", versions))
    }

    @Test
    fun `cada version del catalogo tiene una sola novedad`() {
        val versions = WhatsNew.entries.map { it.version }
        assertEquals(versions.distinct(), versions)
    }
}
