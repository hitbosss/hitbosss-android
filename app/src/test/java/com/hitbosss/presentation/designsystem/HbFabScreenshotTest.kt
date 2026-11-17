package com.hitbosss.presentation.designsystem

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.hitbosss.presentation.designsystem.components.HbFab
import com.hitbosss.presentation.designsystem.components.HbFabSize
import com.hitbosss.presentation.designsystem.components.HbFabType
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * `HbFab` con la disposición de su hoja y su ficha, para `/figma-check`:
 * - hoja `Buttons/FAB` (X 0 Y 0 W 1400 H 122): las 12 variantes en fila (Focus Off y On), centradas en y 61.
 * - `Ficha · FAB`, sección 04 «Android · Light / Dark»: tarjetas en X 79 / 811, Y 1963, W 710 H 140.
 * - Pulsado (no dibujado, P6), sin Figma.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HbFabScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private fun capture(width: Int, height: Int, content: @Composable () -> Unit) {
        compose.setContent { HbSheet(width.dp, height.dp) { content() } }
        compose.onNodeWithTag(SHEET).captureRoboImage()
    }

    @Test @Config(qualifiers = SHEET_Q)
    fun variantsLight() = capture(1400, 122) { Variants() }

    @Test @Config(qualifiers = SHEET_Q_NIGHT)
    fun variantsDark() = capture(1400, 122) { Variants() }

    @Test @Config(qualifiers = SHEET_Q)
    fun androidCardLight() = capture(710, 140) { AndroidCard("Android · Light") }

    @Test @Config(qualifiers = SHEET_Q_NIGHT)
    fun androidCardDark() = capture(710, 140) { AndroidCard("Android · Dark") }

    @Test @Config(qualifiers = SHEET_Q)
    fun pressedLight() = capture(400, 122) { Pressed() }

    @Test @Config(qualifiers = SHEET_Q_NIGHT)
    fun pressedDark() = capture(400, 122) { Pressed() }

    private companion object {
        const val SHEET_Q = "es-rES-w1400dp-h400dp-xxhdpi"
        const val SHEET_Q_NIGHT = "es-rES-w1400dp-h400dp-night-xxhdpi"
    }
}

/** Columna (x) de cada variante en la hoja, sin foco y con foco. */
private val VARIANTS = listOf(
    Triple(HbFabType.Extended, HbFabSize.L, 33 to 716),
    Triple(HbFabType.Icon, HbFabSize.L, 204 to 887),
    Triple(HbFabType.Extended, HbFabSize.M, 292 to 975),
    Triple(HbFabType.Extended, HbFabSize.S, 442 to 1125),
    Triple(HbFabType.Icon, HbFabSize.M, 580 to 1263),
    Triple(HbFabType.Icon, HbFabSize.S, 652 to 1335),
)

/** Centra verticalmente en una franja de [height] desde [y], en la x dada. */
@Composable
private fun CenteredAt(x: Int, y: Int, height: Int, content: @Composable () -> Unit) {
    Box(Modifier.offset(x.dp, y.dp).height(height.dp), contentAlignment = Alignment.CenterStart) { content() }
}

@Composable
private fun SheetFab(type: HbFabType, size: HbFabSize, shown: Shown) {
    HbFab(onClick = {}, type = type, size = size, interactionSource = rememberShownInteraction(shown))
}

@Composable
private fun Variants() {
    VARIANTS.forEach { (type, size, xs) ->
        CenteredAt(xs.first, 0, 122) { SheetFab(type, size, Shown.Default) }
        CenteredAt(xs.second, 0, 122) { SheetFab(type, size, Shown.Focused) }
    }
}

@Composable
private fun AndroidCard(label: String) {
    Box {
        ThemeCard(710.dp, 140.dp, label)
        At(26, 62) { SheetFab(HbFabType.Extended, HbFabSize.L, Shown.Default) }
        At(177, 58) { SheetFab(HbFabType.Icon, HbFabSize.L, Shown.Default) }
    }
}

@Composable
private fun Pressed() {
    CenteredAt(33, 0, 122) { SheetFab(HbFabType.Extended, HbFabSize.L, Shown.Pressed) }
    CenteredAt(204, 0, 122) { SheetFab(HbFabType.Icon, HbFabSize.L, Shown.Pressed) }
    CenteredAt(292, 0, 122) { SheetFab(HbFabType.Icon, HbFabSize.M, Shown.Pressed) }
}
