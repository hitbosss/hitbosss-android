package com.hitbosss.data.repository

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element

/**
 * F15.57: la última página del Ranking no entra en la copia de seguridad de Android ni en el paso a otro móvil; si no,
 * al reinstalar se restaura y la primera apertura no es Powerhit · Sumatorio (F15.44). Comprobado también en el
 * emulador con `bmgr backupnow` + `bmgr restore` (transporte local): antes de excluirla, el fichero volvía.
 */
class RankingPageBackupRulesTest {

    private val prefsFile = "${RankingPageRepositoryImpl.PREFS}.xml"

    @Test
    fun `backup_rules excluye la pagina del Ranking`() {
        val root = parse("backup_rules.xml")
        assertTrue(excludesPrefs(root))
    }

    @Test
    fun `data_extraction_rules la excluye de la nube y del paso a otro movil`() {
        val root = parse("data_extraction_rules.xml")
        for (section in listOf("cloud-backup", "device-transfer")) {
            val node = root.getElementsByTagName(section).item(0) as Element?
            assertTrue("falta <$section>", node != null && excludesPrefs(node))
        }
    }

    private fun parse(name: String): Element =
        DocumentBuilderFactory.newInstance().newDocumentBuilder()
            .parse(File("src/main/res/xml/$name")).documentElement

    private fun excludesPrefs(parent: Element): Boolean {
        val excludes = parent.getElementsByTagName("exclude")
        return (0 until excludes.length).map { excludes.item(it) as Element }
            .any { it.getAttribute("domain") == "sharedpref" && it.getAttribute("path") == prefsFile }
    }
}
