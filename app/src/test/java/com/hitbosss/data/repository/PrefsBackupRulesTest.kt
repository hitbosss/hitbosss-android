package com.hitbosss.data.repository

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element

/**
 * Preferencias que no entran en la copia de seguridad de Android ni en el paso a otro móvil:
 * - F15.57: la última página del Ranking; si no, al reinstalar se restaura y la primera apertura no es
 *   Powerhit · Sumatorio (F15.44). Comprobado también en el emulador con `bmgr backupnow` + `bmgr restore`
 *   (transporte local): antes de excluirla, el fichero volvía.
 * - F15.59: los tutoriales vistos; al reinstalar o cambiar de móvil vuelven a salir.
 */
class PrefsBackupRulesTest {

    private val prefsFiles = listOf(RankingPageRepositoryImpl.PREFS, TutorialRepositoryImpl.PREFS).map { "$it.xml" }

    @Test
    fun `backup_rules excluye la pagina del Ranking y los tutoriales`() {
        val root = parse("backup_rules.xml")
        for (file in prefsFiles) assertTrue("no excluye $file", excludesPrefs(root, file))
    }

    @Test
    fun `data_extraction_rules los excluye de la nube y del paso a otro movil`() {
        val root = parse("data_extraction_rules.xml")
        for (section in listOf("cloud-backup", "device-transfer")) {
            val node = root.getElementsByTagName(section).item(0) as Element?
            assertTrue("falta <$section>", node != null)
            for (file in prefsFiles) assertTrue("<$section> no excluye $file", excludesPrefs(node!!, file))
        }
    }

    private fun parse(name: String): Element =
        DocumentBuilderFactory.newInstance().newDocumentBuilder()
            .parse(File("src/main/res/xml/$name")).documentElement

    private fun excludesPrefs(parent: Element, file: String): Boolean {
        val excludes = parent.getElementsByTagName("exclude")
        return (0 until excludes.length).map { excludes.item(it) as Element }
            .any { it.getAttribute("domain") == "sharedpref" && it.getAttribute("path") == file }
    }
}
