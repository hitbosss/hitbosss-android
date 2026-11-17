package com.hitbosss.presentation.designsystem.theme

import android.content.res.Configuration
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.LastBaseline
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.getAlignmentLinePosition
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.Locale

/**
 * `HbText` ocupa el interlineado del estilo (como el Figma) aunque la fuente sea más alta, y pone las mayúsculas del
 * estilo con el idioma con el que se resolvieron los recursos (es/en), no con el del sistema: con el sistema en turco
 * y los textos en español, «i» tiene que salir «I», no «İ».
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE) // medidas de texto reales (con LEGACY, Robolectric las inventa)
@Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
class HbTextTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `pinta en mayusculas un estilo con allCaps y deja igual uno sin allCaps`() {
        compose.setContent {
            HbTheme {
                HbText(text = "Subir Hit", style = HbTheme.type.labelLBold)
                HbText(text = "Sube tu Hit y compite.", style = HbTheme.type.bodyM)
            }
        }

        compose.onNodeWithText("SUBIR HIT").assertIsDisplayed()
        compose.onNodeWithText("Sube tu Hit y compite.").assertIsDisplayed()
    }

    @Test
    fun `el idioma de los recursos es el espanol con el sistema en espanol`() {
        var locale: Locale? = null
        compose.setContent { locale = hbResourceLocale() }

        compose.waitForIdle()
        assertEquals("es", locale?.language)
    }

    @Test
    @Config(qualifiers = "en-rUS-w390dp-h844dp-xxhdpi")
    fun `el idioma de los recursos es el ingles con el sistema en ingles`() {
        var locale: Locale? = null
        compose.setContent { locale = hbResourceLocale() }

        compose.waitForIdle()
        assertEquals("en", locale?.language)
    }

    @Test
    @Config(qualifiers = "tr-rTR-w390dp-h844dp-xxhdpi")
    fun `usa el idioma de los recursos y no el del sistema cuando el sistema esta en un idioma sin traduccion`() {
        // Sin values-tr, los recursos salen de values/ (español); el Locale por defecto sigue siendo el turco.
        assertEquals("tr", Locale.getDefault().language)
        var locale: Locale? = null
        compose.setContent {
            locale = hbResourceLocale()
            HbTheme { HbText(text = "Hip thrust: dominio", style = HbTheme.type.titleL) }
        }

        compose.onNodeWithText("HIP THRUST: DOMINIO").assertIsDisplayed()
        assertEquals("es", locale?.language)
    }

    @Test
    fun `ocupa el interlineado del estilo aunque la fuente sea mas alta que la linea`() {
        // Saira Condensed mide 1,574 em (ascent 1,135 + descent 0,439): a 48 sp son 75,6 dp, la línea es de 48.
        compose.setContent {
            HbTheme {
                Column {
                    HbText("Sentadilla", HbTheme.type.displayXl, Modifier.testTag("displayXl"))
                    HbText("Marcos Vidal", HbTheme.type.titleM, Modifier.testTag("titleM"))
                    HbText("162,5", HbTheme.type.figureS, Modifier.testTag("figureS"))
                    HbText("Sube tu Hit", HbTheme.type.bodyL, Modifier.testTag("bodyL"))
                    HbText("Subir Hit", HbTheme.type.labelS, Modifier.testTag("labelS"))
                    HbText(
                        "Sentadilla Sentadilla Sentadilla",
                        HbTheme.type.titleL,
                        Modifier.width(120.dp).testTag("titleL3"),
                    )
                }
            }
        }

        compose.onNodeWithTag("displayXl").assertHeightIsEqualTo(48.dp)
        compose.onNodeWithTag("titleM").assertHeightIsEqualTo(24.dp)
        compose.onNodeWithTag("figureS").assertHeightIsEqualTo(20.dp)
        compose.onNodeWithTag("bodyL").assertHeightIsEqualTo(24.dp)
        compose.onNodeWithTag("labelS").assertHeightIsEqualTo(16.dp)
        compose.onNodeWithTag("titleL3").assertHeightIsEqualTo(84.dp)
    }

    private fun baseline(tag: String): Float =
        compose.onNodeWithTag(tag).getAlignmentLinePosition(FirstBaseline).value

    @Test
    fun `mantiene la linea base del Figma dentro de una caja de alto fijo`() {
        compose.setContent {
            HbTheme {
                Column {
                    HbText("Sentadilla", HbTheme.type.displayXl, Modifier.testTag("displayLibre"))
                    Box(Modifier.height(48.dp)) {
                        HbText("Sentadilla", HbTheme.type.displayXl, Modifier.testTag("displayEnCaja"))
                    }
                    Box(Modifier.height(100.dp)) {
                        HbText("Sentadilla", HbTheme.type.displayXl, Modifier.fillMaxHeight().testTag("displayAlto"))
                    }
                }
            }
        }

        // Línea base en la caja de 48 del Figma: ascent 1,135 × 48 − (75,6 − 48) / 2 ≈ 40,7 dp.
        assertEquals(40.7f, baseline("displayLibre"), 0.5f)
        compose.onNodeWithTag("displayEnCaja").assertHeightIsEqualTo(48.dp)
        assertEquals(baseline("displayLibre"), baseline("displayEnCaja"), 0.4f)
        compose.onNodeWithTag("displayAlto").assertHeightIsEqualTo(100.dp)
        assertEquals(baseline("displayLibre"), baseline("displayAlto"), 0.4f)
    }

    @Test
    fun `mantiene la linea base en una caja mas alta que la linea y mas baja que la fuente`() {
        compose.setContent {
            HbTheme {
                Column {
                    HbText("162,5", HbTheme.type.figureM, Modifier.testTag("figuraLibre"))
                    Box(Modifier.height(28.dp)) {
                        HbText("162,5", HbTheme.type.figureM, Modifier.testTag("figuraEnCaja"))
                    }
                }
            }
        }

        // Figure/M (20/24, la fuente mide 31,5): 1,135 × 20 − (31,5 − 24) / 2 ≈ 19,0 dp.
        assertEquals(19.0f, baseline("figuraLibre"), 0.5f)
        assertEquals(baseline("figuraLibre"), baseline("figuraEnCaja"), 0.4f)
    }

    @Test
    fun `una fila con altura intrinseca mide el interlineado del estilo`() {
        compose.setContent {
            HbTheme {
                Row(Modifier.height(IntrinsicSize.Min).testTag("fila")) {
                    HbText("Sentadilla", HbTheme.type.displayXl)
                    Box(Modifier.width(1.dp).fillMaxHeight())
                }
            }
        }

        compose.onNodeWithTag("fila").assertHeightIsEqualTo(48.dp)
    }

    /** Tamaño de letra del sistema con escalado no lineal (Android 14+), como en Ajustes › Tamaño de fuente. */
    @Composable
    private fun FontScale(scale: Float, content: @Composable () -> Unit) {
        val context = LocalContext.current
        val density = remember(scale) {
            val config = Configuration(context.resources.configuration).apply { fontScale = scale }
            Density(context.createConfigurationContext(config))
        }
        CompositionLocalProvider(LocalDensity provides density, content = content)
    }

    private fun assertLineBox(tag: String, lines: Int) {
        assertTrue("$tag: hacen falta 3 líneas o más (hay $lines)", lines >= 3)
        val node = compose.onNodeWithTag(tag)
        val first = node.getAlignmentLinePosition(FirstBaseline).value
        val last = node.getAlignmentLinePosition(LastBaseline).value
        val pitch = (last - first) / (lines - 1)
        val height = node.fetchSemanticsNode().size.height / compose.density.density
        assertEquals("$tag: alto = líneas × interlineado", lines * pitch, height, 0.4f)
        assertTrue("$tag: la última línea base queda dentro ($last de $height)", last < height)
    }

    private fun assertScaledLineBoxes(scale: Float) {
        val lines = mutableMapOf<String, Int>()
        val text = "Sube tu Hit y compite en el ranking global con tu mejor sentadilla"
        compose.setContent {
            FontScale(scale) {
                HbTheme {
                    Column {
                        listOf(
                            "bodyM" to HbTheme.type.bodyM,
                            "titleM" to HbTheme.type.titleM,
                            "labelS" to HbTheme.type.labelS,
                        ).forEach { (tag, style) ->
                            HbText(
                                text,
                                style,
                                Modifier.width(140.dp).testTag(tag),
                                onTextLayout = { lines[tag] = it.lineCount },
                            )
                        }
                    }
                }
            }
        }
        compose.waitForIdle()
        assertEquals(3, lines.size)
        lines.forEach { (tag, count) -> assertLineBox(tag, count) }
    }

    // Ventana alta: a 200 % los tres textos no caben en 844 dp y la Column le daría al último solo lo que sobra.
    @Test
    @Config(qualifiers = "es-rES-w390dp-h2000dp-xxhdpi")
    fun `con la letra del sistema al 200 por cien el alto es lineas por interlineado`() = assertScaledLineBoxes(2f)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h2000dp-xxhdpi")
    fun `con la letra del sistema al 130 por cien el alto es lineas por interlineado`() = assertScaledLineBoxes(1.3f)
}
