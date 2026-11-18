package com.hitbosss.presentation.designsystem

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.hitbosss.presentation.designsystem.components.HbNavigationBarItem
import com.hitbosss.presentation.designsystem.icons.HbIcons
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * `HbNavigationBarItem` suelto (caja de 64 de ancho, sin fondo de barra), como en sus fichas del Figma, para
 * `/figma-check`:
 * - `Navigation/Tab Bar Item` (hoja): X 0 Y 0 W 600 H 130; Android activa en (33, 33), inactiva en (121, 33) y las dos
 *   con foco en (422, 33) y (510, 33) (anillo de 68 × 68). Icono `trophy` y «Ranking», como el Figma.
 * - `Navigation/Ficha · Tab Bar Item`, sección 04: tarjetas Light X 80 / Dark X 812, Y 1840, W 708 H 146; activa en
 *   (25, 57) e inactiva en (101, 57) de la tarjeta.
 * El icono activo es `content/brand` (la hoja lo pinta gris #808080; se sigue la Tab Bar, Preguntas 3).
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HbNavigationBarItemScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private fun capture(width: Int, height: Int, content: @Composable () -> Unit) {
        compose.setContent { HbSheet(width.dp, height.dp) { content() } }
        compose.onNodeWithTag(SHEET).captureRoboImage()
    }

    @Test @Config(qualifiers = LIGHT)
    fun variantsLight() = capture(600, 130) { Variants() }

    @Test @Config(qualifiers = DARK)
    fun variantsDark() = capture(600, 130) { Variants() }

    @Test @Config(qualifiers = LIGHT)
    fun cardLight() = capture(708, 146) { Box { ThemeCard(708.dp, 146.dp, "Android · Light"); Pair(25, 57) } }

    @Test @Config(qualifiers = DARK)
    fun cardDark() = capture(708, 146) { Box { ThemeCard(708.dp, 146.dp, "Android · Dark"); Pair(25, 57) } }

    private companion object {
        const val LIGHT = "es-rES-w720dp-h844dp-xxhdpi"
        const val DARK = "es-rES-w720dp-h844dp-night-xxhdpi"
    }
}

/** Una pestaña en una caja de 64 de ancho (el nodo mide 64 × 80) en (x, y). */
@Composable
private fun Item(x: Int, y: Int, selected: Boolean, shown: Shown = Shown.Default) {
    At(x, y) {
        Row(Modifier.width(64.dp)) {
            HbNavigationBarItem(
                selected = selected,
                onClick = {},
                icon = painterResource(HbIcons.TrophyFill),
                label = "Ranking",
                interactionSource = rememberShownInteraction(shown),
            )
        }
    }
}

@Composable
private fun Variants() {
    Item(33, 33, selected = true)
    Item(121, 33, selected = false)
    Item(422, 33, selected = true, shown = Shown.Focused)
    Item(510, 33, selected = false, shown = Shown.Focused)
}

@Composable
private fun Pair(x: Int, y: Int) {
    Item(x, y, selected = true)
    Item(x + 76, y, selected = false)
}
