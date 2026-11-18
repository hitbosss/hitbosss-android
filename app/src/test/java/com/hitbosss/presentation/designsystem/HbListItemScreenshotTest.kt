package com.hitbosss.presentation.designsystem

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.hitbosss.presentation.designsystem.components.HbBadge
import com.hitbosss.presentation.designsystem.components.HbBadgeValue
import com.hitbosss.presentation.designsystem.components.HbListItem
import com.hitbosss.presentation.designsystem.components.HbListItemType
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.designsystem.theme.HbBorder
import com.hitbosss.presentation.designsystem.theme.HbRadius
import com.hitbosss.presentation.designsystem.theme.HbTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * `HbListItem` con la disposición de sus fichas del Figma, para `/figma-check`:
 * - `Lists/Ficha · List Item`, sección 03 «Variantes»: X 180 Y 1505 W 765 H 180. Focus Off: Default en (193, 1517) y
 *   Destructive en (575, 1517); Focus On: (189, 1614) y (571, 1614) (la ficha mueve 4 a la izquierda las filas con foco;
 *   el anillo va por fuera y el contenido no se mueve).
 * - Misma ficha, sección 04 «Light / Dark»: tarjetas en X 80 / 812, Y 1924, W 708 H 206 (Default y Destructive en
 *   X 105, Y 1981 y 2049).
 * - Tarjetas de Ajustes (`Ajustes/Flujo 04`, primer marco): «Cuenta» X 536 Y 396 W 358 H 226 (nota y valores),
 *   «Competir» X 536 Y 674 W 358 H 58 (badge) y «Sesión» sin chevron, con Destructive. El contenedor (radio, borde y
 *   sombra) no es del DS (lo hace `settings.md`): aquí solo radio 16 y borde para enmarcar.
 * - «Cuenta» con foco de teclado en «Idioma» (el anillo no lo tapan las filas vecinas).
 * - Sin icono (Privacidad, Reglas), sin onClick y letra al 200 %.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HbListItemScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private fun capture(width: Int, height: Int, content: @Composable () -> Unit) {
        compose.setContent { HbSheet(width.dp, height.dp) { content() } }
        compose.onNodeWithTag(SHEET).captureRoboImage()
    }

    @Test @Config(qualifiers = LIGHT)
    fun variantsLight() = capture(765, 180) { Variants() }

    @Test @Config(qualifiers = DARK)
    fun variantsDark() = capture(765, 180) { Variants() }

    @Test @Config(qualifiers = LIGHT)
    fun cardLight() = capture(708, 206) { Card("Light") }

    @Test @Config(qualifiers = DARK)
    fun cardDark() = capture(708, 206) { Card("Dark") }

    @Test @Config(qualifiers = LIGHT)
    fun settingsAccountLight() = capture(358, 226) { SettingsAccount() }

    @Test @Config(qualifiers = DARK)
    fun settingsAccountDark() = capture(358, 226) { SettingsAccount() }

    @Test @Config(qualifiers = LIGHT)
    fun settingsAccountFocusedLight() = capture(358, 226) { SettingsAccount(focusedRow = 1) }

    @Test @Config(qualifiers = DARK)
    fun settingsAccountFocusedDark() = capture(358, 226) { SettingsAccount(focusedRow = 1) }

    @Test @Config(qualifiers = LIGHT)
    fun settingsOthersLight() = capture(390, 260) { SettingsOthers() }

    @Test @Config(qualifiers = DARK)
    fun settingsOthersDark() = capture(390, 260) { SettingsOthers() }

    @Test @Config(qualifiers = LIGHT)
    fun largeFontLight() = capture(390, 460) { HbFontScale(2f) { LargeFont() } }

    private companion object {
        const val LIGHT = "es-rES-w800dp-h844dp-xxhdpi"
        const val DARK = "es-rES-w800dp-h844dp-night-xxhdpi"
    }
}

private val ROW_WIDTH = 358.dp
private const val LABEL = "Editar perfil"

@Composable
private fun SheetRow(type: HbListItemType, focused: Boolean = false) {
    HbListItem(
        label = LABEL,
        onClick = {},
        modifier = Modifier.width(ROW_WIDTH),
        type = type,
        icon = painterResource(HbIcons.PersonFill),
        interactionSource = rememberShownInteraction(if (focused) Shown.Focused else Shown.Default),
    )
}

@Composable
private fun Variants() {
    At(13, 12) { SheetRow(HbListItemType.Default) }
    At(395, 12) { SheetRow(HbListItemType.Destructive) }
    At(9, 109) { SheetRow(HbListItemType.Default, focused = true) }
    At(391, 109) { SheetRow(HbListItemType.Destructive, focused = true) }
}

@Composable
private fun Card(label: String) {
    Box {
        ThemeCard(708.dp, 206.dp, label)
        At(25, 57) { SheetRow(HbListItemType.Default) }
        At(25, 125) { SheetRow(HbListItemType.Destructive) }
    }
}

/** Marco de las tarjetas de Ajustes (no es del DS): borde de 1 por fuera de las filas, radio 16. */
@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(HbRadius.md)
    Column(
        Modifier
            .width(ROW_WIDTH)
            .border(HbBorder.thin, HbTheme.colors.borderDefault, shape)
            .padding(HbBorder.thin)
            .clip(shape),
    ) { content() }
}

/**
 * SET-00.1, grupo «Cuenta»: nota, dos valores y la última fila sin divisor. Con [focusedRow], esa fila con foco de
 * teclado: el anillo se ve entero arriba y abajo, encima de las filas vecinas (a los lados lo recorta la tarjeta).
 */
@Composable
private fun SettingsAccount(focusedRow: Int? = null) {
    @Composable
    fun focus(row: Int) = rememberShownInteraction(if (row == focusedRow) Shown.Focused else Shown.Default)
    SettingsCard {
        HbListItem(
            label = "Editar perfil",
            onClick = {},
            icon = painterResource(HbIcons.EditFill),
            note = "Foto, usuario, redes y datos personales",
            interactionSource = focus(0),
        )
        HbListItem("Idioma", {}, icon = painterResource(HbIcons.Language), value = "Español", interactionSource = focus(1))
        HbListItem(
            label = "Sistema de medida",
            onClick = {},
            icon = painterResource(HbIcons.WeightFill),
            value = "Métrico",
            interactionSource = focus(2),
        )
        HbListItem(
            label = "Privacidad y seguridad",
            onClick = {},
            icon = painterResource(HbIcons.LockFill),
            showDivider = false,
            interactionSource = focus(3),
        )
    }
}

/** «Hits pendientes» con badge, «Sesión» sin chevron (Destructive) y una tarjeta sin iconos ni toque. */
@Composable
private fun SettingsOthers() {
    Column(Modifier.padding(start = 16.dp, top = 16.dp)) {
        SettingsCard {
            HbListItem(
                label = "Hits pendientes",
                onClick = {},
                icon = painterResource(HbIcons.History),
                trailing = { HbBadge(HbBadgeValue.Count(3), ringColor = HbTheme.colors.bgSurface) },
                showDivider = false,
            )
        }
        Box(Modifier.padding(top = 12.dp)) {
            SettingsCard {
                HbListItem("Cerrar sesión", {}, icon = painterResource(HbIcons.Logout), showChevron = false)
                HbListItem(
                    label = "Eliminar cuenta",
                    onClick = {},
                    type = HbListItemType.Destructive,
                    icon = painterResource(HbIcons.DeleteFill),
                    showChevron = false,
                    showDivider = false,
                )
            }
        }
        Box(Modifier.padding(top = 12.dp)) {
            SettingsCard {
                HbListItem("Perfil privado", onClick = null, value = "Activado", showChevron = false, showDivider = false)
            }
        }
    }
}

@Composable
private fun LargeFont() {
    Column(Modifier.padding(start = 16.dp, top = 16.dp)) {
        SettingsCard {
            HbListItem(
                label = "Editar perfil",
                onClick = {},
                icon = painterResource(HbIcons.EditFill),
                note = "Foto, usuario, redes y datos personales",
            )
            HbListItem("Sistema de medida", {}, icon = painterResource(HbIcons.WeightFill), value = "Métrico")
            HbListItem(
                label = "Hits pendientes",
                onClick = {},
                icon = painterResource(HbIcons.History),
                trailing = { HbBadge(HbBadgeValue.Count(3), ringColor = HbTheme.colors.bgSurface) },
            )
            HbListItem(
                label = "Eliminar cuenta",
                onClick = {},
                type = HbListItemType.Destructive,
                icon = painterResource(HbIcons.DeleteFill),
                showChevron = false,
                showDivider = false,
            )
        }
    }
}
