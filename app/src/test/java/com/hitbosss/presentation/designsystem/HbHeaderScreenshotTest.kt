package com.hitbosss.presentation.designsystem

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.size
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.hitbosss.presentation.designsystem.components.HbBadgeValue
import com.hitbosss.presentation.designsystem.components.HbHeader
import com.hitbosss.presentation.designsystem.components.HbHeaderAction
import com.hitbosss.presentation.designsystem.components.HbHeaderType
import com.hitbosss.presentation.designsystem.components.HbSearchField
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * `HbHeader` con la disposición de sus fichas del Figma, para `/figma-check`:
 * - `Navigation/Header` (hoja, solo las variantes Android): X 0 Y 0 W 456 H 245; Large en (33, 33), Nav en (33, 105) y
 *   Compact en (33, 173), de 390 de ancho, con «Ranking», la lupa y la campana con badge «2».
 * - `Navigation/Ficha · Header`, sección 04: tarjetas Light X 80 / Dark X 812, Y 1965, W 708 H 270; las tres desde
 *   (25, 57), (25, 125) y (25, 189) de la tarjeta.
 * - Uso real (Ranking/Flujo 05 · RNK-05.5, X 2560 Y 264 W 390 H 200): Compact con overline, una acción y el campo de
 *   búsqueda debajo, con 40 de barra de estado (el fondo llega por detrás).
 * - Sin dibujo: Large sin acciones, Nav con un título largo (se corta con «…») y una sola acción, Compact sin overline
 *   ni chevron; el bloque pulsable de la Compact con foco de teclado (anillo de radio 4 alrededor del bloque de 48).
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HbHeaderScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private fun capture(width: Int, height: Int, content: @Composable () -> Unit) {
        compose.setContent { HbSheet(width.dp, height.dp) { content() } }
        compose.onNodeWithTag(SHEET).captureRoboImage()
    }

    @Test @Config(qualifiers = LIGHT)
    fun variantsLight() = capture(456, 245) { Variants(33, 33, gap = 16) }

    @Test @Config(qualifiers = DARK)
    fun variantsDark() = capture(456, 245) { Variants(33, 33, gap = 16) }

    @Test @Config(qualifiers = LIGHT)
    fun cardLight() = capture(708, 270) { Box { ThemeCard(708.dp, 270.dp, "Android · Light"); Variants(25, 57, gap = 12) } }

    @Test @Config(qualifiers = DARK)
    fun cardDark() = capture(708, 270) { Box { ThemeCard(708.dp, 270.dp, "Android · Dark"); Variants(25, 57, gap = 12) } }

    @Test @Config(qualifiers = LIGHT)
    fun searchLight() = capture(390, 200) { RankingSearch() }

    @Test @Config(qualifiers = DARK)
    fun searchDark() = capture(390, 200) { RankingSearch() }

    @Test @Config(qualifiers = LIGHT)
    fun compactFocusLight() = captureFocused()

    @Test @Config(qualifiers = DARK)
    fun compactFocusDark() = captureFocused()

    /** La Compact de Ranking con el foco de teclado en el bloque sección + ejercicio (Tab desde un punto de partida). */
    @OptIn(ExperimentalTestApi::class, ExperimentalComposeUiApi::class)
    private fun captureFocused() {
        val start = FocusRequester()
        lateinit var inputMode: InputModeManager
        compose.setContent {
            inputMode = LocalInputModeManager.current
            HbSheet(390.dp, 72.dp) {
                // Tab sin nada enfocado falla en Compose 1.7 («Invalid rect»): punto de partida enfocable.
                Box(Modifier.size(1.dp).focusRequester(start).focusable())
                At(0, 8) {
                    HbHeader(
                        title = "Sentadilla",
                        type = HbHeaderType.Compact,
                        overline = "Ranking · 1.412 competidores",
                        onTitleClick = {},
                        actions = listOf(HbHeaderAction(painterResource(HbIcons.Search), "Buscar", {})),
                        windowInsets = WindowInsets(0),
                    )
                }
            }
        }
        compose.runOnIdle {
            inputMode.requestInputMode(InputMode.Keyboard)
            start.requestFocus()
        }
        compose.onRoot().performKeyInput { pressKey(Key.Tab) }
        compose.waitForIdle()
        compose.onNodeWithTag(SHEET).captureRoboImage()
    }

    @Test @Config(qualifiers = LIGHT)
    fun undrawnLight() = capture(390, 200) { Undrawn() }

    @Test @Config(qualifiers = DARK)
    fun undrawnDark() = capture(390, 200) { Undrawn() }

    private companion object {
        const val LIGHT = "es-rES-w720dp-h844dp-xxhdpi"
        const val DARK = "es-rES-w720dp-h844dp-night-xxhdpi"
    }
}

@Composable
private fun actions(badge: Int = 2) = listOf(
    HbHeaderAction(painterResource(HbIcons.Search), "Buscar", {}),
    HbHeaderAction(painterResource(HbIcons.NotificationsFill), "Notificaciones, $badge sin leer", {}, HbBadgeValue.Count(badge)),
)

/** Large (56), Nav (52) y Compact (56) uno debajo de otro, separados [gap] (16 en la hoja, 12 en la tarjeta). */
@Composable
private fun Variants(x: Int, y: Int, gap: Int) {
    val noInsets = WindowInsets(0)
    At(x, y) {
        HbHeader("Ranking", HbHeaderType.Large, Modifier.width(390.dp), actions = actions(), windowInsets = noInsets)
    }
    At(x, y + 56 + gap) {
        HbHeader("Ranking", HbHeaderType.Nav, Modifier.width(390.dp), onBack = {}, actions = actions(), windowInsets = noInsets)
    }
    At(x, y + 56 + 52 + 2 * gap) {
        HbHeader(
            title = "Ranking",
            type = HbHeaderType.Compact,
            modifier = Modifier.width(390.dp),
            overline = "Ranking",
            onTitleClick = {},
            actions = actions(),
            windowInsets = noInsets,
        )
    }
}

/** RNK-05.5: Compact de Ranking con la lupa y el Search Field oscuro debajo, bajo una barra de estado de 40. */
@Composable
private fun RankingSearch() {
    HbHeader(
        title = "Sentadilla",
        type = HbHeaderType.Compact,
        overline = "Ranking · 1.412 competidores",
        onTitleClick = {},
        actions = listOf(HbHeaderAction(painterResource(HbIcons.Search), "Buscar", {})),
        windowInsets = WindowInsets(top = 40.dp),
    ) {
        HbSearchField(
            query = "",
            onQueryChange = {},
            placeholder = "Buscar competidor",
            modifier = Modifier.padding(start = HbSpacing.md, end = HbSpacing.md, top = HbSpacing.xs, bottom = HbSpacing.xl3),
        )
    }
}

@Composable
private fun Undrawn() {
    val noInsets = WindowInsets(0)
    Column(verticalArrangement = Arrangement.spacedBy(HbSpacing.xs)) {
        HbHeader("Progreso", HbHeaderType.Large, windowInsets = noInsets)
        HbHeader(
            title = "Política de privacidad y condiciones de uso",
            type = HbHeaderType.Nav,
            onBack = {},
            actions = listOf(HbHeaderAction(painterResource(HbIcons.Search), "Buscar", {})),
            windowInsets = noInsets,
        )
        HbHeader("Sentadilla", HbHeaderType.Compact, actions = actions(badge = 120), windowInsets = noInsets)
    }
}
