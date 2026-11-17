package com.hitbosss.presentation.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.hitbosss.presentation.designsystem.components.HbButton
import com.hitbosss.presentation.designsystem.components.HbButtonSize
import com.hitbosss.presentation.designsystem.components.HbButtonType
import com.hitbosss.presentation.designsystem.components.HbIconButton
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * `HbButton` y `HbIconButton` con la disposición de sus hojas del Figma, para `/figma-check`:
 * - hoja `Buttons/Button` (claro): con texto en X 0 Y 0 W 1290 H 1180 y solo icono en X 0 Y 1190 W 1290 H 962
 *   (columnas Default 32 · Pressed 232 · Disabled 432 · Focused 1162; L, M y S cada 64). Glass (solo iOS) no está.
 * - `Ficha · Button`, sección 04 «Android · Light / Dark»: tarjetas en X 79 / 811, Y 2976, W 710 H 180.
 * - «Grabar Hit →» de `Ranking/Flujo 09` (X 1046 Y 956 W 358 H 44), e iconos y carga (sin Figma: P3, P4).
 * Las versiones oscuras de las hojas se revisan contra los tokens oscuros (el Figma solo las dibuja en la sección 04).
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HbButtonScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private fun capture(width: Int, height: Int, content: @Composable () -> Unit) {
        compose.setContent { HbSheet(width.dp, height.dp) { content() } }
        compose.onNodeWithTag(SHEET).captureRoboImage()
    }

    @Test @Config(qualifiers = TEXT)
    fun textVariantsLight() = capture(1290, 1180) { TextVariants() }

    @Test @Config(qualifiers = TEXT_NIGHT)
    fun textVariantsDark() = capture(1290, 1180) { TextVariants() }

    @Test @Config(qualifiers = TEXT)
    fun iconVariantsLight() = capture(1290, 962) { IconVariants() }

    @Test @Config(qualifiers = TEXT_NIGHT)
    fun iconVariantsDark() = capture(1290, 962) { IconVariants() }

    @Test @Config(qualifiers = CARD)
    fun androidCardLight() = capture(710, 180) { AndroidCard("Android · Light") }

    @Test @Config(qualifiers = CARD_NIGHT)
    fun androidCardDark() = capture(710, 180) { AndroidCard("Android · Dark") }

    @Test @Config(qualifiers = CARD)
    fun grabarHitLight() = capture(358, 44) { GrabarHit() }

    @Test @Config(qualifiers = CARD_NIGHT)
    fun grabarHitDark() = capture(358, 44) { GrabarHit() }

    @Test @Config(qualifiers = CARD)
    fun iconsAndLoadingLight() = capture(700, 300) { IconsAndLoading() }

    @Test @Config(qualifiers = CARD_NIGHT)
    fun iconsAndLoadingDark() = capture(700, 300) { IconsAndLoading() }

    private companion object {
        const val TEXT = "es-rES-w1290dp-h1200dp-xxhdpi"
        const val TEXT_NIGHT = "es-rES-w1290dp-h1200dp-night-xxhdpi"
        const val CARD = "es-rES-w720dp-h400dp-xxhdpi"
        const val CARD_NIGHT = "es-rES-w720dp-h400dp-night-xxhdpi"
    }
}

private const val LABEL = "Button"

/** Columnas de estado de la hoja. */
private val STATE_X = listOf(Shown.Default to 32, Shown.Pressed to 232, Shown.Disabled to 432, Shown.Focused to 1162)

/** Fila de L de cada tipo en la hoja (M y S van 64 y 128 más abajo). */
private val TEXT_ROWS = listOf(
    HbButtonType.Primary to 32,
    HbButtonType.Secondary to 224,
    HbButtonType.Tertiary to 416,
    HbButtonType.Link to 608,
    HbButtonType.Destructive to 800,
    HbButtonType.Ghost to 996,
)

/** Igual, para solo icono; relativo al marco (Y 1190 de la hoja). */
private val ICON_ROWS = listOf(
    HbButtonType.Primary to 26,
    HbButtonType.Secondary to 218,
    HbButtonType.Tertiary to 410,
    HbButtonType.Ghost to 586,
    HbButtonType.Destructive to 778,
)

private const val SIZE_STEP = 64

@Composable
private fun SheetButton(type: HbButtonType, size: HbButtonSize, shown: Shown) {
    HbButton(
        text = LABEL,
        onClick = {},
        type = type,
        size = size,
        enabled = shown != Shown.Disabled,
        interactionSource = rememberShownInteraction(shown),
    )
}

@Composable
private fun SheetIconButton(type: HbButtonType, size: HbButtonSize, shown: Shown) {
    HbIconButton(
        icon = painterResource(HbIcons.Add),
        contentDescription = LABEL,
        onClick = {},
        type = type,
        size = size,
        enabled = shown != Shown.Disabled,
        interactionSource = rememberShownInteraction(shown),
    )
}

@Composable
private fun TextVariants() {
    TEXT_ROWS.forEach { (type, y) ->
        HbButtonSize.entries.forEachIndexed { i, size ->
            STATE_X.forEach { (shown, x) -> At(x, y + i * SIZE_STEP) { SheetButton(type, size, shown) } }
        }
    }
}

@Composable
private fun IconVariants() {
    ICON_ROWS.forEach { (type, y) ->
        HbButtonSize.entries.forEachIndexed { i, size ->
            STATE_X.forEach { (shown, x) -> At(x, y + i * SIZE_STEP) { SheetIconButton(type, size, shown) } }
        }
    }
}

/** Sección 04 de la ficha: dos filas con una muestra de cada tipo (posiciones medidas en el PDF). */
@Composable
private fun AndroidCard(label: String) {
    Box {
        ThemeCard(710.dp, 180.dp, label)
        At(26, 58) { SheetButton(HbButtonType.Primary, HbButtonSize.L, Shown.Default) }
        At(137, 58) { SheetButton(HbButtonType.Primary, HbButtonSize.L, Shown.Pressed) }
        At(248, 58) { SheetButton(HbButtonType.Primary, HbButtonSize.L, Shown.Disabled) }
        At(359, 58) { SheetButton(HbButtonType.Primary, HbButtonSize.L, Shown.Focused) }
        At(470, 62) { SheetButton(HbButtonType.Secondary, HbButtonSize.M, Shown.Default) }
        At(565, 62) { SheetButton(HbButtonType.Tertiary, HbButtonSize.M, Shown.Default) }
        At(26, 116) { SheetButton(HbButtonType.Destructive, HbButtonSize.M, Shown.Default) }
        At(121, 116) { SheetButton(HbButtonType.Link, HbButtonSize.M, Shown.Default) }
        At(184, 116) { SheetButton(HbButtonType.Ghost, HbButtonSize.M, Shown.Default) }
        At(279, 114) { SheetIconButton(HbButtonType.Primary, HbButtonSize.M, Shown.Default) }
    }
}

/** «Grabar Hit →» de Ranking/Flujo 09: Primary L a ancho completo (358) con `videocam` y `arrow_forward`. */
@Composable
private fun GrabarHit() {
    HbButton(
        text = "Grabar Hit",
        onClick = {},
        modifier = Modifier.width(358.dp),
        leadingIcon = painterResource(HbIcons.VideocamFill),
        trailingIcon = painterResource(HbIcons.ArrowForward),
    )
}

/** Iconos en los tres tamaños (P4: 20/20/16) y el estado Cargando (P3) en cada tipo con fondo. */
@Composable
private fun IconsAndLoading() {
    val types = listOf(HbButtonType.Primary, HbButtonType.Secondary, HbButtonType.Tertiary, HbButtonType.Destructive)
    HbButtonSize.entries.forEachIndexed { i, size ->
        At(16, 16 + i * 52) {
            HbButton(
                text = "Grabar Hit",
                onClick = {},
                size = size,
                leadingIcon = painterResource(HbIcons.VideocamFill),
                trailingIcon = painterResource(HbIcons.ArrowForward),
            )
        }
        types.forEachIndexed { j, type ->
            At(232 + j * 112, 16 + i * 52) {
                HbButton(text = LABEL, onClick = {}, type = type, size = size, loading = true)
            }
        }
    }
    At(16, 180) {
        HbButton(
            text = "Grabar Hit",
            onClick = {},
            modifier = Modifier.width(358.dp),
            leadingIcon = painterResource(HbIcons.VideocamFill),
            loading = true,
        )
    }
    At(16, 236) { GhostAndLinkWithIcons() }
}

/** Ghost y Link con icono (las pantallas los usan en barras y cabeceras). */
@Composable
private fun GhostAndLinkWithIcons() {
    Row(horizontalArrangement = Arrangement.spacedBy(HbSpacing.md), verticalAlignment = Alignment.CenterVertically) {
        HbButton(
            text = "Ver todos",
            onClick = {},
            type = HbButtonType.Link,
            trailingIcon = painterResource(HbIcons.ChevronForward),
        )
        HbButton(
            text = "Filtrar",
            onClick = {},
            type = HbButtonType.Ghost,
            size = HbButtonSize.M,
            leadingIcon = painterResource(HbIcons.SwapVert),
        )
        HbIconButton(
            icon = painterResource(HbIcons.MoreVert),
            contentDescription = LABEL,
            onClick = {},
            type = HbButtonType.Ghost,
            size = HbButtonSize.L,
        )
    }
}
