package com.hitbosss.presentation.designsystem.components

import android.content.res.Configuration
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.hitbosss.R
import com.hitbosss.presentation.designsystem.theme.HbBorder
import com.hitbosss.presentation.designsystem.theme.HbRadius
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme

/**
 * Opción de selección única del DS (ds-forms.md 3.06): fila de 48 de alto (la zona táctil) con
 * `[8] aro 20 en caja 24 [12] etiqueta (Body/M) [16]`. Toda la fila selecciona (rol RadioButton, «seleccionado» para
 * TalkBack); las opciones van en un `Column(Modifier.selectableGroup())`.
 *
 * Aro de 2 en `border/strong`; seleccionado, aro y punto de 10 en `border/brand` (rojo de marca en claro y oscuro).
 * Disabled: aro `border/default`, punto `content/disabled` y etiqueta `content/disabled` (dos colores, como la hoja: por
 * eso no es el `RadioButton` de M3). Foco con teclado: anillo por fuera de la fila (radio 16, 18 por fuera).
 *
 * @param label texto de la opción, en frase.
 * @param interactionSource para observar o simular el foco (capturas); si es `null`, uno propio.
 */
@Composable
fun HbRadioButton(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
) {
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    val c = HbTheme.colors
    val shape = RoundedCornerShape(HbRadius.md)
    val ringColor = when {
        !enabled -> c.borderDefault
        selected -> c.borderBrand
        else -> c.borderStrong
    }
    val dotColor = if (enabled) c.borderBrand else c.contentDisabled
    Row(
        modifier = modifier
            .hbFocusRing(focused, shape)
            .clip(shape)
            .selectable(
                selected = selected,
                interactionSource = source,
                indication = hbRipple(c.contentPrimary),
                enabled = enabled,
                role = Role.RadioButton,
                onClick = onClick,
            )
            .heightIn(min = ROW_HEIGHT)
            .padding(start = HbSpacing.xs, end = HbSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(Modifier.size(RADIO_BOX)) {
            val stroke = HbBorder.thick.toPx()
            drawCircle(ringColor, radius = (RING_DIAMETER.toPx() - stroke) / 2, style = Stroke(stroke))
            if (selected) drawCircle(dotColor, radius = DOT_DIAMETER.toPx() / 2)
        }
        Spacer(Modifier.width(HbSpacing.sm))
        HbText(label, HbTheme.type.bodyM, color = if (enabled) c.contentPrimary else c.contentDisabled)
    }
}

/** Medidas de la ficha `Radio`: alto de la fila, caja del aro, aro (exterior) y punto. */
private val ROW_HEIGHT = 48.dp
private val RADIO_BOX = 24.dp
private val RING_DIAMETER = 20.dp
private val DOT_DIAMETER = 10.dp

@Preview(name = "Claro", widthDp = 320)
@Preview(name = "Oscuro", widthDp = 320, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HbRadioButtonPreview() {
    HbTheme {
        Column(Modifier.background(HbTheme.colors.bgCanvas).padding(HbSpacing.md).selectableGroup()) {
            var selected by remember { mutableIntStateOf(0) }
            listOf(R.string.common_male, R.string.common_female).forEachIndexed { i, label ->
                HbRadioButton(selected == i, { selected = i }, stringResource(label))
            }
            HbRadioButton(false, {}, stringResource(R.string.common_all), enabled = false)
            HbRadioButton(true, {}, stringResource(R.string.common_all), enabled = false)
        }
    }
}
