package com.hitbosss.presentation.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.hitbosss.presentation.designsystem.components.HbSearchField
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * `HbSearchField` con la disposición de sus fichas del Figma, para `/figma-check`:
 * - hoja `Form Controls/Search Field`, solo Android: X 0 Y 0 W 788 H 184 (Default 24,24 · Focused 406,24 · Filled
 *   24,104 · Disabled 406,104; las filas de iOS, Y 184 y 264, no se hacen).
 * - `Ficha · Search Field`, sección 04 «Android · Light / Dark»: tarjetas en X 80 / 812, Y 2034, W 708 H 342; los
 *   cuatro estados en X 25, cada 68 desde Y 57.
 * - Combinaciones sin dibujo (Focused con texto, Disabled con texto, texto largo) y letra al 200 %.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HbSearchFieldScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private fun capture(width: Int, height: Int, content: @Composable () -> Unit) {
        compose.setContent { HbSheet(width.dp, height.dp) { content() } }
        compose.onNodeWithTag(SHEET).captureRoboImage()
    }

    @Test @Config(qualifiers = WIDE)
    fun sheetLight() = capture(788, 184) { Sheet() }

    @Test @Config(qualifiers = WIDE_NIGHT)
    fun sheetDark() = capture(788, 184) { Sheet() }

    @Test @Config(qualifiers = WIDE)
    fun androidCardLight() = capture(708, 342) { AndroidCard("Android · Light") }

    @Test @Config(qualifiers = WIDE_NIGHT)
    fun androidCardDark() = capture(708, 342) { AndroidCard("Android · Dark") }

    @Test @Config(qualifiers = WIDE)
    fun contentLight() = capture(390, 232) { Content() }

    @Test @Config(qualifiers = WIDE_NIGHT)
    fun contentDark() = capture(390, 232) { Content() }

    @Test @Config(qualifiers = WIDE)
    fun largeFontLight() = capture(390, 320) { HbFontScale(2f) { Content() } }

    private companion object {
        const val WIDE = "es-rES-w800dp-h600dp-xxhdpi"
        const val WIDE_NIGHT = "es-rES-w800dp-h600dp-night-xxhdpi"
    }
}

private const val PLACEHOLDER = "Buscar ejercicio"
private const val QUERY = "Press de banca"
private val FIELD_WIDTH = 358.dp

private enum class SearchState { Default, Focused, Filled, Disabled }

@Composable
private fun SheetSearch(state: SearchState) {
    HbSearchField(
        query = if (state == SearchState.Filled) QUERY else "",
        onQueryChange = {},
        placeholder = PLACEHOLDER,
        modifier = Modifier.width(FIELD_WIDTH),
        enabled = state != SearchState.Disabled,
        interactionSource = rememberShownInteraction(if (state == SearchState.Focused) Shown.Focused else Shown.Default),
    )
}

@Composable
private fun Sheet() {
    At(24, 24) { SheetSearch(SearchState.Default) }
    At(406, 24) { SheetSearch(SearchState.Focused) }
    At(24, 104) { SheetSearch(SearchState.Filled) }
    At(406, 104) { SheetSearch(SearchState.Disabled) }
}

@Composable
private fun AndroidCard(label: String) {
    Box {
        ThemeCard(708.dp, 342.dp, label)
        SearchState.entries.forEachIndexed { i, state -> At(25, 57 + i * 68) { SheetSearch(state) } }
    }
}

/** Sin dibujo propio: Focused con texto, Disabled con texto y un texto que no cabe. */
@Composable
private fun Content() {
    Column(Modifier.padding(HbSpacing.md), verticalArrangement = Arrangement.spacedBy(HbSpacing.sm)) {
        HbSearchField(
            query = QUERY,
            onQueryChange = {},
            placeholder = PLACEHOLDER,
            modifier = Modifier.width(FIELD_WIDTH),
            interactionSource = rememberShownInteraction(Shown.Focused),
        )
        HbSearchField(QUERY, {}, PLACEHOLDER, Modifier.width(FIELD_WIDTH), enabled = false)
        HbSearchField("Press de banca inclinado con mancuernas", {}, PLACEHOLDER, Modifier.width(FIELD_WIDTH))
    }
}
