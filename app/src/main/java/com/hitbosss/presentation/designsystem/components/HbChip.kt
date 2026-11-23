package com.hitbosss.presentation.designsystem.components

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.hitbosss.R
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.designsystem.theme.HbBorder
import com.hitbosss.presentation.designsystem.theme.HbRadius
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme

/**
 * Chip de filtro (ds-actions.md 3.01): «Orden», «Género», «Nivel», «Edad»… Alto 36, radio 8 y ancho del contenido:
 * `[12] icono 14 [8] etiqueta [8] flecha 16 [12]` (sin icono o sin flecha se quita la pieza y su hueco). Etiqueta
 * Label/M/SemiBold en mayúsculas por el estilo.
 *
 * Estados: Default `bg/subtle`; Pressed `bg/muted` + ripple; Selected `bg/inverse` con contenido `content/inverse`
 * (pulsado, solo ripple: P9); Disabled transparente con borde 1 `border/default` y contenido `content/disabled`, que
 * ignora Selected (P9). Como en el Figma, el borde de Disabled va por dentro y suma 1 de padding por lado (115 de ancho
 * frente a 113). Foco: anillo exterior ([hbFocusRing]), que tapa el borde. Reserva la zona táctil de 48 dp.
 *
 * Selected lo decide la pantalla (filtro activo ≠ valor por defecto) y se anuncia como seleccionado. Con [dropdown]
 * la pantalla abre el selector al tocar y el rol es «lista desplegable».
 *
 * @param text en frase («Orden»); se pinta en mayúsculas.
 * @param leadingIcon `painterResource(HbIcons.X)`, a 14 dp (p. ej. `SwapVert` en «Orden»).
 * @param leadingContent sustituye al icono inicial sin teñirlo («Icon start swap» de la ficha): p. ej. la bandera
 *   ([HbFlag]) de Lugar = Nacional en el Ranking (RNK-04.11). Gana a [leadingIcon].
 * @param dropdown pinta la flecha `keyboard_arrow_down` de 16 dp: el chip abre un selector.
 * @param interactionSource para observar o simular pulsado y foco (capturas); si es `null`, uno propio.
 */
@Composable
fun HbChip(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    enabled: Boolean = true,
    leadingIcon: Painter? = null,
    dropdown: Boolean = false,
    interactionSource: MutableInteractionSource? = null,
    leadingContent: (@Composable () -> Unit)? = null,
) {
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val focused by source.collectIsFocusedAsState()
    val colors = hbChipColors(selected, enabled, pressed)
    val shape = RoundedCornerShape(HbRadius.xs)
    val border = colors.border?.takeIf { !focused }
    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .hbFocusRing(focused, shape)
            .clip(shape)
            .background(colors.container, shape)
            .then(if (border != null) Modifier.border(HbBorder.thin, border, shape) else Modifier)
            .clickable(
                interactionSource = source,
                indication = hbRipple(colors.label),
                enabled = enabled,
                role = if (dropdown) Role.DropdownList else Role.Button,
                onClick = onClick,
            )
            .semantics { this.selected = selected }
            .height(CHIP_HEIGHT)
            .padding(horizontal = if (enabled) HbSpacing.sm else HbSpacing.sm + HbBorder.thin),
        horizontalArrangement = Arrangement.spacedBy(HbSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leadingContent != null) {
            leadingContent()
        } else {
            leadingIcon?.let {
                Icon(painter = it, contentDescription = null, modifier = Modifier.size(CHIP_ICON), tint = colors.icon)
            }
        }
        HbText(text = text, style = HbTheme.type.labelMSemiBold, color = colors.label, maxLines = 1)
        if (dropdown) {
            Icon(
                painter = painterResource(HbIcons.KeyboardArrowDown),
                contentDescription = null,
                modifier = Modifier.size(CHIP_ARROW),
                tint = colors.label,
            )
        }
    }
}

/** Colores de un chip en un estado: contenedor, icono inicial, etiqueta y flecha, y borde (solo Disabled). */
@Immutable
private data class HbChipColors(val container: Color, val icon: Color, val label: Color, val border: Color?)

/** Tabla «Color por estado» de la spec (medida en la ficha). */
@Composable
@ReadOnlyComposable
private fun hbChipColors(selected: Boolean, enabled: Boolean, pressed: Boolean): HbChipColors {
    val c = HbTheme.colors
    return when {
        !enabled -> HbChipColors(Color.Transparent, c.contentDisabled, c.contentDisabled, c.borderDefault)
        selected -> HbChipColors(c.bgInverse, c.contentInverse, c.contentInverse, null)
        pressed -> HbChipColors(c.bgMuted, c.contentSecondary, c.contentPrimary, null)
        else -> HbChipColors(c.bgSubtle, c.contentSecondary, c.contentPrimary, null)
    }
}

/** Medidas de la hoja `Chip`: alto, icono inicial y flecha. */
private val CHIP_HEIGHT = 36.dp
private val CHIP_ICON = 14.dp
private val CHIP_ARROW = 16.dp

@Preview(name = "Claro", widthDp = 520)
@Preview(name = "Oscuro", widthDp = 520, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HbChipPreview() {
    HbTheme {
        Column(
            Modifier.background(HbTheme.colors.bgCanvas).padding(HbSpacing.md),
            verticalArrangement = Arrangement.spacedBy(HbSpacing.xs),
        ) {
            val label = stringResource(R.string.common_continue)
            val icon = painterResource(HbIcons.SwapVert)
            Row(horizontalArrangement = Arrangement.spacedBy(HbSpacing.sm)) {
                HbChip(label, {}, leadingIcon = icon, dropdown = true)
                HbChip(label, {}, leadingIcon = icon, dropdown = true, selected = true)
                HbChip(label, {}, leadingIcon = icon, dropdown = true, enabled = false)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(HbSpacing.sm)) {
                HbChip(label, {}, selected = true)
                HbChip(label, {})
                HbChip(label, {}, dropdown = true)
            }
        }
    }
}
