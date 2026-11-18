package com.hitbosss.presentation.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.hitbosss.presentation.designsystem.components.HbBadge
import com.hitbosss.presentation.designsystem.components.HbBadgeColor
import com.hitbosss.presentation.designsystem.components.HbBadgeValue
import com.hitbosss.presentation.designsystem.components.HbButtonSize
import com.hitbosss.presentation.designsystem.components.HbButtonType
import com.hitbosss.presentation.designsystem.components.HbChip
import com.hitbosss.presentation.designsystem.components.HbIconButton
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.designsystem.theme.HbRadius
import com.hitbosss.presentation.designsystem.theme.HbTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * `HbBadge` y el badge de `HbIconButton`, para `/figma-check`:
 * - hoja `Tags and badges/Badge` (210 × 82): Count Brand e Inverse en X 33 / 81, Dot en X 129 / 169.
 * - `Ficha · Badge`, sección 03: X 150 Y 1235 W 100 H 100; sección 04 «Light / Dark»: X 80 / 812, Y 1574, W 708 H 98.
 * - fila de filtros de PRF-01.7 (`Perfil/Flujo 01`): X 3580 Y 605 W 390 H 52, con el botón de filtrar S y Badge «1».
 * - Sin dibujo (P5, P16): cifras de 2 y 3 caracteres, «99+», anillo sobre otro fondo, y el badge en L, M y S.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HbBadgeScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private fun capture(width: Int, height: Int, content: @Composable () -> Unit) {
        compose.setContent { HbSheet(width.dp, height.dp) { content() } }
        compose.onNodeWithTag(SHEET).captureRoboImage()
    }

    @Test @Config(qualifiers = LIGHT)
    fun sheetLight() = capture(210, 82) { Sheet() }

    @Test @Config(qualifiers = DARK)
    fun sheetDark() = capture(210, 82) { Sheet() }

    @Test @Config(qualifiers = LIGHT)
    fun variantsLight() = capture(100, 100) { Variants() }

    @Test @Config(qualifiers = DARK)
    fun variantsDark() = capture(100, 100) { Variants() }

    @Test @Config(qualifiers = LIGHT)
    fun cardLight() = capture(708, 98) { Card("Light") }

    @Test @Config(qualifiers = DARK)
    fun cardDark() = capture(708, 98) { Card("Dark") }

    @Test @Config(qualifiers = LIGHT)
    fun countsLight() = capture(360, 120) { Counts() }

    @Test @Config(qualifiers = DARK)
    fun countsDark() = capture(360, 120) { Counts() }

    @Test @Config(qualifiers = LIGHT)
    fun iconButtonLight() = capture(560, 200) { IconButtons() }

    @Test @Config(qualifiers = DARK)
    fun iconButtonDark() = capture(560, 200) { IconButtons() }

    @Test @Config(qualifiers = LIGHT)
    fun profileFilterRowLight() = capture(390, 52) { ProfileFilterRow() }

    @Test @Config(qualifiers = DARK)
    fun profileFilterRowDark() = capture(390, 52) { ProfileFilterRow() }

    private companion object {
        const val LIGHT = "es-rES-w720dp-h400dp-xxhdpi"
        const val DARK = "es-rES-w720dp-h400dp-night-xxhdpi"
    }
}

private val TWO = HbBadgeValue.Count(2)

@Composable
private fun Sheet() {
    At(33, 33) { HbBadge(TWO) }
    At(81, 33) { HbBadge(TWO, color = HbBadgeColor.Inverse) }
    At(129, 37) { HbBadge(HbBadgeValue.Dot) }
    At(169, 37) { HbBadge(HbBadgeValue.Dot, color = HbBadgeColor.Inverse) }
}

/** Sección 03: filas Brand e Inverse, columnas Count y Dot (posiciones medidas, relativas a X 150 Y 1235). */
@Composable
private fun Variants() {
    At(19, 12) { HbBadge(TWO) }
    At(59, 16) { HbBadge(HbBadgeValue.Dot) }
    At(28, 69) { HbBadge(TWO, color = HbBadgeColor.Inverse) }
    At(68, 73) { HbBadge(HbBadgeValue.Dot, color = HbBadgeColor.Inverse) }
}

@Composable
private fun Card(label: String) {
    Box {
        ThemeCard(708.dp, 98.dp, label)
        At(25, 57) { HbBadge(TWO) }
        At(53, 61) { HbBadge(HbBadgeValue.Dot) }
    }
}

/** Cifras de 1 a 3 caracteres (P16: píldora), «99+», y el anillo del color de otro fondo (`bg/subtle`). */
@Composable
private fun Counts() {
    val values = listOf(1, 9, 12, 99, 100, 1500)
    HbBadgeColor.entries.forEachIndexed { row, color ->
        values.forEachIndexed { i, n -> At(16 + i * 40, 16 + row * 32) { HbBadge(HbBadgeValue.Count(n), color = color) } }
        At(16 + values.size * 40, 20 + row * 32) { HbBadge(HbBadgeValue.Dot, color = color) }
    }
    val subtle = HbTheme.colors.bgSubtle
    At(16, 80) {
        Box(Modifier.size(328.dp, 32.dp).background(subtle, RoundedCornerShape(HbRadius.xs)))
    }
    At(24, 88) { HbBadge(HbBadgeValue.Count(3), ringColor = subtle) }
    At(56, 88) { HbBadge(HbBadgeValue.Count(120), ringColor = subtle) }
    At(96, 92) { HbBadge(HbBadgeValue.Dot, ringColor = subtle) }
}

/** El badge en L, M y S (P5: solo S está dibujado), con cifra, píldora y punto, sobre Secondary y Ghost. */
@Composable
private fun IconButtons() {
    val values = listOf(HbBadgeValue.Count(1), HbBadgeValue.Count(12), HbBadgeValue.Count(100), HbBadgeValue.Dot)
    val types = listOf(HbButtonType.Secondary, HbButtonType.Ghost)
    HbButtonSize.entries.forEachIndexed { s, size ->
        values.forEachIndexed { v, value ->
            types.forEachIndexed { t, type ->
                At(16 + v * 136 + t * 60, 16 + s * 64) {
                    HbIconButton(
                        icon = painterResource(HbIcons.NotificationsFill),
                        contentDescription = "Notificaciones",
                        onClick = {},
                        type = type,
                        size = size,
                        badge = value,
                    )
                }
            }
        }
    }
}

/** PRF-01.7: chips «Todos» (seleccionado), «En ranking», «Superados» y botón de filtrar S (Secondary) con Badge «1». */
@Composable
private fun ProfileFilterRow() {
    At(16, 8) { HbChip("Todos", {}, selected = true) }
    At(90, 8) { HbChip("En ranking", {}) }
    At(200, 8) { HbChip("Superados", {}) }
    At(342, 8) {
        // filter_list no está en HbIcons (lo añade la pantalla de perfil): List como sustituto del glifo.
        HbIconButton(
            icon = painterResource(HbIcons.List),
            contentDescription = "Filtrar, 1 activo",
            onClick = {},
            type = HbButtonType.Secondary,
            size = HbButtonSize.S,
            badge = HbBadgeValue.Count(1),
        )
    }
}
