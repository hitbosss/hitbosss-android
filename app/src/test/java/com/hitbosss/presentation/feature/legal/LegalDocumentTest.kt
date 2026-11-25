package com.hitbosss.presentation.feature.legal

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.font.FontWeight
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/** Markdown en línea de los textos legales y los textos generados desde iOS (B28). */
class LegalDocumentTest {

    private fun AnnotatedString.semiBold() =
        spanStyles.filter { it.item.fontWeight == FontWeight.SemiBold }.map { text.substring(it.start, it.end) }

    private fun AnnotatedString.links() =
        getLinkAnnotations(0, length).map { text.substring(it.start, it.end) to (it.item as LinkAnnotation.Url).url }

    @Test
    fun `las negritas conservan todo el texto y ponen en negrita lo marcado`() {
        val parsed = "Antes **negrita** después **otra** fin".parseLegalMarkdown()

        assertEquals("Antes negrita después otra fin", parsed.text)
        assertEquals(listOf("negrita", "otra"), parsed.semiBold())
    }

    @Test
    fun `un doble asterisco suelto se queda tal cual y no invierte las negritas siguientes`() {
        val parsed = "tratados:** ID.\n• **Comentario** y **Manejo**".parseLegalMarkdown()

        assertEquals("tratados:** ID.\n• Comentario y Manejo", parsed.text)
        assertEquals(listOf("Comentario", "Manejo"), parsed.semiBold())
    }

    @Test
    fun `los enlaces de markdown pintan su texto y llevan la url`() {
        val parsed = "Irlanda – [Política](https://example.com/p) – **Nota** [Opt-out](https://example.com/o?hl=es)"
            .parseLegalMarkdown()

        assertEquals("Irlanda – Política – Nota Opt-out", parsed.text)
        assertEquals(
            listOf("Política" to "https://example.com/p", "Opt-out" to "https://example.com/o?hl=es"),
            parsed.links(),
        )
        assertEquals(listOf("Nota"), parsed.semiBold())
    }

    @Test
    fun `texto sin marcas y vacio`() {
        assertEquals("", "".parseLegalMarkdown().text)
        assertEquals("a ** b", "a ** b".parseLegalMarkdown().text)
        assertEquals("fin **", "fin **".parseLegalMarkdown().text)
        assertEquals("**", "**".parseLegalMarkdown().text)
        assertEquals("[sin url]", "[sin url]".parseLegalMarkdown().text)
    }

    @Test
    fun `el documento sale en ingles con recursos en ingles y en espanol con cualquier otro idioma`() {
        assertSame(LegalTexts.privacyPolicyEn, LegalSheet.Privacy.document("en"))
        assertSame(LegalTexts.termsEn, LegalSheet.Terms.document("en"))
        assertSame(LegalTexts.privacyPolicyEs, LegalSheet.Privacy.document("es"))
        assertSame(LegalTexts.termsEs, LegalSheet.Terms.document("fr"))
    }

    @Test
    fun `los cuatro textos traen fecha, introduccion y las 12 secciones numeradas`() {
        val all = listOf(LegalTexts.privacyPolicyEs, LegalTexts.privacyPolicyEn, LegalTexts.termsEs, LegalTexts.termsEn)
        all.forEach { doc ->
            assertTrue(doc.effectiveDate, "2025" in doc.effectiveDate)
            assertTrue(doc.intro.isNotBlank())
            assertEquals((1..12).toList(), doc.sections.map { it.heading.substringBefore('.').toInt() })
            assertTrue(doc.sections.none { it.body.isBlank() })
            // Sin las marcas de iOS que no se pintan: viñetas «- », citas «> » ni sangría común.
            doc.sections.forEach { section ->
                val lines = section.body.lines()
                assertFalse(section.heading, lines.any { it.trimStart().startsWith("- ") || it.trimStart().startsWith("> ") })
                assertTrue(section.heading, lines.any { !it.startsWith(" ") })
            }
        }
    }

    @Test
    fun `el texto completo de la politica en espanol llega hasta su ultima frase`() {
        val doc = LegalTexts.privacyPolicyEs
        assertEquals("1. Responsable del tratamiento de los datos", doc.sections.first().heading)
        assertTrue(doc.sections.last().body.endsWith("su visibilidad pública se definirá en versiones posteriores."))
        // El único `**` que queda pintado es el suelto de iOS («tratados:** ID»); ninguna negrita de varias líneas.
        val rendered = doc.sections.map { it.body.parseLegalMarkdown() }
        assertEquals(1, rendered.sumOf { Regex("""\*\*""").findAll(it.text).count() })
        assertTrue(rendered.flatMap { it.semiBold() }.none { '\n' in it })
        assertTrue(rendered.flatMap { it.links() }.any { it.second == "https://policies.google.com/privacy" })
    }

    @Test
    fun `los terminos en espanol e ingles llegan hasta su ultima frase sin marcas sueltas`() {
        listOf(
            LegalTexts.termsEs to "se compromete a actuar con respeto, responsabilidad y honestidad.",
            LegalTexts.termsEn to "undertakes to act with respect, responsibility and honesty.",
        ).forEach { (doc, last) ->
            assertTrue(doc.sections.last().body.endsWith(last))
            val rendered = doc.sections.map { it.body.parseLegalMarkdown() } + doc.intro.parseLegalMarkdown()
            assertTrue(rendered.none { "**" in it.text })
        }
    }
}
