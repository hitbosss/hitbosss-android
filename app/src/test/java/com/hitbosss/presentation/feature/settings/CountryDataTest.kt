package com.hitbosss.presentation.feature.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

/**
 * Países de la ficha (login.md LOG-06.6/06.7): nombres en el idioma de la app con el código en mayúsculas para el API,
 * orden alfabético de ese idioma y el buscador sin distinguir mayúsculas ni tildes.
 */
class CountryDataTest {

    private val es = CountryData.countries(Locale.forLanguageTag("es"))
    private val en = CountryData.countries(Locale.ENGLISH)

    @Test
    fun `nombres en el idioma de la app y codigos en mayusculas`() {
        assertEquals("España", es.single { it.code == "ES" }.name)
        assertEquals("Spain", en.single { it.code == "ES" }.name)
        assertTrue(es.all { it.code.length == 2 && it.code == it.code.uppercase() })
        assertTrue(es.size > 200)
    }

    @Test
    fun `orden alfabetico del idioma con tildes y enie`() {
        val names = es.map { it.name }
        assertTrue(names.indexOf("Chile") < names.indexOf("Colombia"))
        assertTrue(names.indexOf("España") < names.indexOf("Estados Unidos"))
        // La tilde no manda al final (con el orden de los caracteres, «Bélgica» iría detrás de «Belice»).
        assertTrue(names.indexOf("Bélgica") < names.indexOf("Belice"))
    }

    @Test
    fun `el buscador no distingue mayusculas ni tildes y pone primero los que empiezan por lo escrito`() {
        val fra = CountryData.search(es, "fra")
        assertEquals("FR", fra.first().code)
        assertTrue(fra.all { it.name.lowercase().contains("fra") })

        assertEquals("ES", CountryData.search(es, "ESPANA").single().code)
        assertEquals("PE", CountryData.search(es, "perú").first().code)
        // Por código exacto, también.
        assertEquals("US", CountryData.search(es, "us").first().code)
    }

    @Test
    fun `vacio o sin coincidencias no da nada`() {
        assertTrue(CountryData.search(es, "").isEmpty())
        assertTrue(CountryData.search(es, "   ").isEmpty())
        assertTrue(CountryData.search(es, "zzzz").isEmpty())
    }
}
