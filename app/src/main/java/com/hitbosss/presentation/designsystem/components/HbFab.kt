package com.hitbosss.presentation.designsystem.components

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.hitbosss.R
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.designsystem.theme.HbElevation
import com.hitbosss.presentation.designsystem.theme.HbRadius
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.hbElevation

/** Icon: cuadrado redondeado con el icono. Extended: icono + etiqueta. */
enum class HbFabType { Icon, Extended }

/**
 * Medidas de la hoja `FAB`: lado del Icon, alto del Extended (en L, 48 frente a 56, P7), radio, icono y padding del
 * Extended (inicio / fin).
 */
enum class HbFabSize(
    internal val side: Dp,
    internal val extendedHeight: Dp,
    internal val radius: Dp,
    internal val iconSize: Dp,
    internal val paddingStart: Dp,
    internal val paddingEnd: Dp,
) {
    L(56.dp, 48.dp, HbRadius.md, 24.dp, HbSpacing.md, HbSpacing.lg),
    M(40.dp, 40.dp, HbRadius.sm, 20.dp, HbSpacing.sm, HbSpacing.md),
    S(32.dp, 32.dp, HbRadius.xs, 16.dp, HbSpacing.xs, HbSpacing.sm),
}

/**
 * Botón de acción flotante «Subir Hit» (ds-actions.md 1.02, solo Android): `bg/brand` con icono y etiqueta
 * `content/on-brand` y sombra `Shadow/Floating`, en claro y oscuro. Lo coloca el `Scaffold` del shell (16 dp sobre
 * la barra y del borde derecho, B1).
 *
 * Pulsado (no dibujado, P6): `bg/brand-pressed` + ripple. Foco: anillo exterior. M y S reservan la zona táctil de 48.
 *
 * @param text etiqueta, visible solo en Extended (en mayúsculas por el estilo).
 * @param contentDescription etiqueta accesible del Icon; en Extended manda la etiqueta visible.
 */
@Composable
fun HbFab(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    type: HbFabType = HbFabType.Icon,
    size: HbFabSize = HbFabSize.L,
    icon: Painter = painterResource(HbIcons.Add),
    text: String = stringResource(R.string.ds_fab_upload_hit),
    contentDescription: String = text,
    interactionSource: MutableInteractionSource? = null,
) {
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val focused by source.collectIsFocusedAsState()
    val colors = HbTheme.colors
    val content = colors.contentOnBrand
    val shape = RoundedCornerShape(size.radius)
    val extended = type == HbFabType.Extended
    Box(
        modifier = modifier
            .then(if (size == HbFabSize.L) Modifier else Modifier.minimumInteractiveComponentSize())
            .hbFocusRing(focused, shape)
            .hbElevation(HbElevation.Floating, shape)
            .clip(shape)
            .background(if (pressed) colors.bgBrandPressed else colors.bgBrand, shape)
            .clickable(
                interactionSource = source,
                indication = hbRipple(content),
                role = Role.Button,
                onClick = onClick,
            )
            .then(
                if (extended) {
                    Modifier
                        .height(size.extendedHeight)
                        .padding(start = size.paddingStart, end = size.paddingEnd)
                } else {
                    Modifier
                        .semantics { this.contentDescription = contentDescription }
                        .size(size.side)
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(HbSpacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(painter = icon, contentDescription = null, modifier = Modifier.size(size.iconSize), tint = content)
            if (extended) {
                val style = if (size == HbFabSize.L) HbTheme.type.labelLBold else HbTheme.type.labelMBold
                HbText(text = text, style = style, color = content, maxLines = 1)
            }
        }
    }
}

@Preview(name = "Claro", widthDp = 420)
@Preview(name = "Oscuro", widthDp = 420, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HbFabPreview() {
    HbTheme {
        Row(
            Modifier.background(HbTheme.colors.bgCanvas).padding(HbSpacing.xl),
            horizontalArrangement = Arrangement.spacedBy(HbSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HbFabSize.entries.forEach { size ->
                HbFab(onClick = {}, type = HbFabType.Extended, size = size)
                HbFab(onClick = {}, size = size)
            }
        }
    }
}
