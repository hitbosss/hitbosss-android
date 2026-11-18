package com.hitbosss.presentation.feature.auth

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.text.font.FontWeight
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import androidx.compose.ui.text.AnnotatedString
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * La hoja de los textos legales (desde la nota de Acceso y el pie de Iniciar sesión / Crear cuenta) enseña el texto entero:
 * se ve el principio debajo del título y se puede desplazar hasta la última frase.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
class LegalSheetTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `las condiciones de uso se ven desde el principio y se desplazan hasta el final`() =
        assertWholeText(
            sheet = LegalSheet.Terms,
            first = "Términos y condiciones de HitBosss",
            last = "se compromete a actuar con respeto, responsabilidad y honestidad.",
        )

    @Test
    fun `la politica de privacidad se ve desde el principio y se desplaza hasta el final`() =
        assertWholeText(
            sheet = LegalSheet.Privacy,
            first = "Política de privacidad de HitBosss",
            last = "su visibilidad pública se definirá en versiones posteriores.",
        )

    @Test
    fun `el texto con negritas conserva todo el texto y pone en negrita lo marcado`() {
        val parsed = "Antes **negrita** después **otra** fin".parseMarkdownBold()

        assertEquals("Antes negrita después otra fin", parsed.text)
        val bold = parsed.spanStyles.filter { it.item.fontWeight == FontWeight.SemiBold }
            .map { parsed.text.substring(it.start, it.end) }
        assertEquals(listOf("negrita", "otra"), bold)
    }

    private fun assertWholeText(sheet: LegalSheet, first: String, last: String) {
        compose.setContent { LegalSheetHost(sheet, onDismiss = {}) }
        compose.waitForIdle()

        val scroller = compose.onNode(hasScrollAction())
        val viewport = scroller.fetchSemanticsNode().boundsInRoot

        val start = compose.onNodeWithText(first, substring = true)
        start.assertExists("no está el principio del texto (cuerpo vacío)")
        start.assertIsDisplayed()
        val startBounds = start.fetchSemanticsNode().boundsInRoot
        assertTrue("el principio del texto no tiene altura: $startBounds", startBounds.height > 0f)
        assertTrue("el principio del texto no sale arriba: $startBounds en $viewport", startBounds.top < viewport.bottom)

        val range = scroller.fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange]
        assertTrue("el texto no se puede desplazar (máximo ${range.maxValue()})", range.maxValue() > 0f)

        // Desliza como el usuario hasta que no avance más.
        var previous = -1f
        var swipes = 0
        while (range.value() != previous && swipes++ < 200) {
            previous = range.value()
            scroller.performTouchInput { swipeUp() }
            compose.waitForIdle()
        }
        assertTrue("no llega al final: ${range.value()} de ${range.maxValue()}", range.value() == range.maxValue())

        val end = compose.onNodeWithText(last, substring = true)
        end.assertIsDisplayed()
        val endBounds = end.fetchSemanticsNode().boundsInRoot
        assertTrue("el final del texto no queda a la vista: $endBounds en $viewport", endBounds.bottom <= viewport.bottom)
    }

    private fun AnnotatedString.semiBold() = spanStyles.filter { it.item.fontWeight == FontWeight.SemiBold }.map { text.substring(it.start, it.end) }

    @Test
    fun `un doble asterisco suelto se queda tal cual y no invierte las negritas siguientes`() {
        val parsed = "tratados:** ID.\n- **Comentario** y **Manejo**".parseMarkdownBold()
        assertEquals("tratados:** ID.\n- Comentario y Manejo", parsed.text)
        assertEquals(listOf("Comentario", "Manejo"), parsed.semiBold())
    }

    @Test
    fun `la politica de privacidad solo deja el asterisco suelto de iOS y ninguna negrita de varias lineas`() {
        val parsed = LegalTexts.privacyPolicy.parseMarkdownBold()
        val bold = parsed.semiBold()
        assertTrue(bold.toString(), bold.none { '\n' in it })
        assertTrue("Comentario de contenido" in bold)
        assertTrue("Manejo de datos de actividad" in bold)
        assertEquals(listOf(parsed.text.indexOf("tratados:**") + 9), Regex("""\*\*""").findAll(parsed.text).map { it.range.first }.toList())
    }

    @Test
    fun `las condiciones no cambian`() {
        val parsed = LegalTexts.termsConditions.parseMarkdownBold()
        assertEquals(24, parsed.semiBold().size)
        assertTrue(parsed.semiBold().none { '\n' in it })
        assertTrue("**" !in parsed.text)
    }

    @Test
    fun `texto sin marcas y vacio`() {
        assertEquals("", "".parseMarkdownBold().text)
        assertEquals("a ** b", "a ** b".parseMarkdownBold().text)
        assertEquals("fin **", "fin **".parseMarkdownBold().text)
        assertEquals("**", "**".parseMarkdownBold().text)
    }
}
