package com.hitbosss.presentation.designsystem.components

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.zIndex
import androidx.compose.ui.unit.dp
import com.hitbosss.R
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme

/** Tipo de fila (ficha 5.01): Destructive para acciones que no se pueden deshacer (borrar la cuenta). */
enum class HbListItemType { Default, Destructive }

/**
 * Fila de lista del DS (ds-content.md 5.01): filas de Ajustes y listas de opciones, con icono, texto, nota, valor y
 * chevron opcionales. Alto 56 (también con nota), fondo `bg/surface`, sin radio (lo pone el contenedor):
 * `[16] icono 20 [12] etiqueta / nota … valor [12] chevron 20 [16]`, divisor inferior de 1 con 16 de margen a cada lado
 * (la última fila de un grupo va sin él).
 *
 * - Etiqueta Body/M SemiBold (`content/primary`; Destructive `content/error`), nota Body/S (`content/secondary`, 2
 *   por debajo), valor Body/M (`content/secondary`), chevron `content/tertiary`.
 * - Icono en `content/primary` en los dos tipos (la ficha; Ajustes lo pinta rojo en «Eliminar cuenta»: P7, A20).
 *   El glifo de Material Symbols se pinta a 24 dentro de la caja de 20 de la ficha (así mide 16, como en el Figma).
 * - Toda la fila es una zona (rol botón) con la etiqueta, la nota y el valor leídos juntos; icono y chevron son
 *   decorativos. Pulsado: ripple de M3. Foco con teclado: anillo de 2 por fuera (esquinas rectas salvo [shape]).
 *
 * @param onClick `null` = fila informativa (sin toque, sin foco).
 * @param trailing pieza a la derecha, donde el valor, a 8 del chevron (el Badge de «Hits pendientes»). No se anuncia
 *   sola: si dice algo (la cifra), dáselo en su semántica (`Modifier.semantics { contentDescription = … }`).
 * @param interactionSource para observar o simular el foco (capturas); si es `null`, uno propio.
 * @param shape forma del fondo, del pulsado y del anillo de foco: la primera y la última fila de una tarjeta redondeada
 *   (Ajustes) llevan las esquinas de la tarjeta, que así no tiene que recortar las filas (recortarlas cortaría el anillo,
 *   que va por fuera).
 * @param iconTint color del icono si no es `content/primary` (Ajustes pinta en `content/error` el de «Eliminar cuenta»,
 *   ds-content P7).
 */
@Composable
fun HbListItem(
    label: String,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    type: HbListItemType = HbListItemType.Default,
    icon: Painter? = null,
    note: String? = null,
    value: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    showChevron: Boolean = true,
    showDivider: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
    shape: Shape = RectangleShape,
    iconTint: Color? = null,
) {
    val colors = HbTheme.colors
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    val interaction = if (onClick != null) {
        Modifier.clickable(
            interactionSource = source,
            indication = hbRipple(colors.contentPrimary),
            role = Role.Button,
            onClick = onClick,
        )
    } else {
        Modifier.semantics(mergeDescendants = true) {}
    }
    val showFocus = focused && onClick != null
    Box(
        modifier = modifier
            // Con foco se pinta encima de las filas vecinas: si no, la siguiente tapa la mitad de abajo del anillo.
            .zIndex(if (showFocus) 1f else 0f)
            .fillMaxWidth()
            .hbFocusRing(showFocus, shape)
            .clipDrawing(shape)
            .background(colors.bgSurface)
            .then(interaction),
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = ROW_HEIGHT)
                .padding(horizontal = HbSpacing.md, vertical = HbSpacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                Box(Modifier.size(ICON_BOX), contentAlignment = Alignment.Center) {
                    Icon(
                        icon,
                        contentDescription = null,
                        modifier = Modifier.requiredSize(ICON_GLYPH),
                        tint = iconTint ?: colors.contentPrimary,
                    )
                }
                Spacer(Modifier.width(HbSpacing.sm))
            }
            Column(Modifier.weight(1f)) {
                HbText(
                    text = label,
                    style = HbTheme.type.bodyMSemiBold,
                    color = if (type == HbListItemType.Destructive) colors.contentError else colors.contentPrimary,
                )
                if (note != null) {
                    Spacer(Modifier.height(HbSpacing.xs3))
                    HbText(note, HbTheme.type.bodyS, color = colors.contentSecondary)
                }
            }
            if (value != null) {
                Spacer(Modifier.width(HbSpacing.sm))
                HbText(value, HbTheme.type.bodyM, color = colors.contentSecondary)
            }
            if (trailing != null) {
                Spacer(Modifier.width(HbSpacing.xs))
                trailing()
            }
            if (showChevron) {
                Spacer(Modifier.width(if (trailing != null) HbSpacing.xs else HbSpacing.sm))
                Icon(
                    painter = painterResource(HbIcons.ChevronForward),
                    contentDescription = null,
                    modifier = Modifier.size(ICON_BOX),
                    tint = colors.contentTertiary,
                )
            }
        }
        if (showDivider) {
            HbDivider(
                Modifier
                    .align(Alignment.BottomStart)
                    .padding(horizontal = HbSpacing.md),
            )
        }
    }
}

/**
 * Recorta solo lo que se pinta (fondo y pulsado) a [shape], sin tocar la zona táctil: `clip` también recorta el toque
 * por la forma y en las esquinas de la tarjeta no aporta nada.
 */
private fun Modifier.clipDrawing(shape: Shape): Modifier =
    if (shape == RectangleShape) this else drawWithContent {
        val path = Path().apply { addOutline(shape.createOutline(size, layoutDirection, this@drawWithContent)) }
        clipPath(path) { this@drawWithContent.drawContent() }
    }

/** Medidas de la ficha `List Item`: alto, caja del icono y del chevron (20) y glifo del icono a 24 (mide 16). */
private val ROW_HEIGHT = 56.dp
private val ICON_BOX = 20.dp
private val ICON_GLYPH = 24.dp

@Preview(name = "Claro", widthDp = 390)
@Preview(name = "Oscuro", widthDp = 390, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HbListItemPreview() {
    HbTheme {
        Column(Modifier.background(HbTheme.colors.bgCanvas).padding(HbSpacing.md)) {
            HbListItem(
                label = stringResource(R.string.common_edit),
                onClick = {},
                icon = painterResource(HbIcons.EditFill),
                note = stringResource(R.string.common_description),
            )
            HbListItem(
                label = stringResource(R.string.common_male),
                onClick = {},
                icon = painterResource(HbIcons.Language),
                value = stringResource(R.string.common_female),
            )
            HbListItem(
                label = stringResource(R.string.common_all),
                onClick = {},
                icon = painterResource(HbIcons.History),
                trailing = { HbBadge(HbBadgeValue.Count(3), ringColor = HbTheme.colors.bgSurface) },
            )
            HbListItem(
                label = stringResource(R.string.common_delete),
                onClick = {},
                type = HbListItemType.Destructive,
                icon = painterResource(HbIcons.DeleteFill),
                showChevron = false,
                showDivider = false,
            )
        }
    }
}
