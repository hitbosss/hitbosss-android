package com.hitbosss.presentation.feature.legal

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hitbosss.presentation.designsystem.theme.HbTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * El documento legal (SET-02.2/02.3), también abierto desde Login ([LegalSheetHost]): enseña el texto entero en el idioma
 * de la app (se ve el principio y se puede desplazar hasta la última frase) y la flecha lo cierra.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
class LegalDocumentScreenTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `las condiciones de uso se ven desde el principio y se desplazan hasta el final`() =
        assertWholeText(
            sheet = LegalSheet.Terms,
            first = "Al descargar, acceder o utilizar la aplicación HitBosss",
            last = "se compromete a actuar con respeto, responsabilidad y honestidad.",
        )

    @Test
    fun `la politica de privacidad se ve desde el principio y se desplaza hasta el final`() =
        assertWholeText(
            sheet = LegalSheet.Privacy,
            first = "Fecha de entrada en vigor: 1 de septiembre de 2025",
            last = "su visibilidad pública se definirá en versiones posteriores.",
        )

    @Test
    @Config(qualifiers = "en-rUS-w390dp-h844dp-xxhdpi")
    fun `con la app en ingles el texto es el ingles de iOS`() =
        assertWholeText(
            sheet = LegalSheet.Privacy,
            first = "Effective date: 1st September, 2025",
            last = "This Policy will be updated if new options are implemented.",
        )

    @Test
    fun `la flecha atras cierra el documento abierto desde Login`() {
        var dismissed = 0
        compose.setContent { HbTheme { LegalSheetHost(LegalSheet.Terms, onDismiss = { dismissed++ }) } }

        compose.onNodeWithContentDescription("Volver").performClick()

        assertEquals(1, dismissed)
    }

    @Test
    fun `sin documento no se pinta nada`() {
        compose.setContent { HbTheme { LegalSheetHost(null, onDismiss = {}) } }

        compose.onNodeWithText("Términos y condiciones de uso", substring = true, ignoreCase = true).assertDoesNotExist()
    }

    private fun assertWholeText(sheet: LegalSheet, first: String, last: String) {
        compose.setContent { HbTheme { LegalSheetHost(sheet, onDismiss = {}) } }
        compose.waitForIdle()

        val scroller = compose.onNode(hasScrollAction())
        val viewport = scroller.fetchSemanticsNode().boundsInRoot

        val start = compose.onNodeWithText(first, substring = true)
        start.assertIsDisplayed()
        val startBounds = start.fetchSemanticsNode().boundsInRoot
        assertTrue("el principio del texto no tiene altura: $startBounds", startBounds.height > 0f)
        assertTrue("el principio del texto no sale arriba: $startBounds en $viewport", startBounds.top < viewport.bottom)

        val range = scroller.fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange]
        assertTrue("el texto no se puede desplazar (máximo ${range.maxValue()})", range.maxValue() > 0f)

        // Desliza como el usuario hasta que no avance más.
        var previous = -1f
        var swipes = 0
        while (range.value() != previous && swipes++ < 300) {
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
}
