package com.hitbosss.core.media

import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/** Limpieza de `files/shared/` (F15.13d): fuera lo de más de 24 h; lo reciente (lo que se está compartiendo) se queda. */
class PruneShareDirTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val now = 1_800_000_000_000L
    private val hour = 60 * 60 * 1_000L

    private fun file(dir: File, name: String, ageMs: Long) =
        File(dir, name).apply { writeText(name); setLastModified(now - ageMs) }

    @Test
    fun `borra lo de mas de 24 h y deja lo reciente`() {
        val dir = folder.newFolder("shared")
        file(dir, "hitbosss-hit-1-epic.mp4", 25 * hour)
        file(dir, "hitbosss-hit-2-card-dark.png", 48 * hour)
        file(dir, "hitbosss-hit-3-clean-a.mp4", 23 * hour)
        file(dir, "hitbosss-cromo-marcos_vidal.png", 1 * hour)

        AndroidImageExporter.pruneShareDir(dir, now)

        assertEquals(listOf("hitbosss-cromo-marcos_vidal.png", "hitbosss-hit-3-clean-a.mp4"), dir.list()!!.sorted())
    }

    @Test
    fun `sin carpeta no falla`() {
        AndroidImageExporter.pruneShareDir(File(folder.root, "no-existe"), now)
    }
}
