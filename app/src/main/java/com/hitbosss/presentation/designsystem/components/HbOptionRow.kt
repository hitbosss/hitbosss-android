package com.hitbosss.presentation.designsystem.components

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.hitbosss.R
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.designsystem.theme.HbRadius
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme

/**
 * Opción de una hoja (filtros, «Elige el ejercicio») del DS (ds-forms.md 2.05): fila de 56 a todo el ancho, radio 12,
 * `[16] etiqueta (Label/L/Bold) / 4 / nota (Label/S/Medium) … check [16]`, con el texto centrado en vertical. Igual en
 * Android e iOS. Selección única (rol RadioButton, «seleccionado» para TalkBack); la lista va en un
 * `Column(Modifier.selectableGroup())` y la pantalla decide si la hoja se cierra al elegir. Con [multiple] (hojas de
 * varias opciones a la vez, Ranking RNK-04.6/04.8) el aspecto es el mismo y TalkBack la lee como casilla («marcada»).
 *
 * Default: `bg/subtle` con etiqueta `content/primary` y nota `content/secondary`. Selected: `bg/inverse` con texto
 * `content/inverse`/`content/inverse-secondary` y el check (`check`, 20 dp) en `content/inverse`. Pulsado: ripple. Foco
 * con teclado: anillo por fuera (radio 14 por fuera). Alto 56 (la tabla Light/Dark de la ficha dibuja 64: Preguntas 9).
 *
 * @param label en frase («Sentadilla»); se pinta en mayúsculas, igual que [note] («Powerhit»).
 * @param multiple la opción se marca y desmarca sin desmarcar las demás (rol Checkbox en vez de RadioButton).
 * @param enabled `false`: no se puede elegir y la etiqueta va en `content/disabled`; la nota sigue legible porque explica
 *   por qué (la ficha no dibuja este estado: «Nacional» sin país en el Ranking, B49).
 * @param interactionSource para observar o simular el foco (capturas); si es `null`, uno propio.
 */
@Composable
fun HbOptionRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    note: String? = null,
    multiple: Boolean = false,
    interactionSource: MutableInteractionSource? = null,
    enabled: Boolean = true,
) {
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    val c = HbTheme.colors
    val shape = RoundedCornerShape(HbRadius.sm)
    val labelColor = when {
        selected -> c.contentInverse
        enabled -> c.contentPrimary
        else -> c.contentDisabled
    }
    Row(
        modifier = modifier
            // Con foco se pinta encima de las opciones vecinas: pegadas, la siguiente taparía el borde del anillo.
            .zIndex(if (focused) 1f else 0f)
            .fillMaxWidth()
            .hbFocusRing(focused, shape)
            .clip(shape)
            .background(if (selected) c.bgInverse else c.bgSubtle, shape)
            .then(
                if (multiple) {
                    Modifier.toggleable(
                        value = selected,
                        enabled = enabled,
                        interactionSource = source,
                        indication = hbRipple(labelColor),
                        role = Role.Checkbox,
                        onValueChange = { onClick() },
                    )
                } else {
                    Modifier.selectable(
                        selected = selected,
                        enabled = enabled,
                        interactionSource = source,
                        indication = hbRipple(labelColor),
                        role = Role.RadioButton,
                        onClick = onClick,
                    )
                },
            )
            .heightIn(min = ROW_HEIGHT)
            .padding(horizontal = HbSpacing.md, vertical = HbSpacing.xs),
        horizontalArrangement = Arrangement.spacedBy(HbSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            HbText(label, HbTheme.type.labelLBold, color = labelColor)
            if (note != null) {
                Spacer(Modifier.height(HbSpacing.xs2))
                HbText(note, HbTheme.type.labelS, color = if (selected) c.contentInverseSecondary else c.contentSecondary)
            }
        }
        if (selected) {
            Icon(
                painter = painterResource(HbIcons.Check),
                contentDescription = null,
                modifier = Modifier.size(CHECK_SIZE),
                tint = c.contentInverse,
            )
        }
    }
}

/** Medidas de la hoja `Option Row`: alto y check (el glifo de `check` a 20 dp mide 13,6 × 9,8, como la hoja). */
private val ROW_HEIGHT = 56.dp
private val CHECK_SIZE = 20.dp

@Preview(name = "Claro", widthDp = 390)
@Preview(name = "Oscuro", widthDp = 390, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HbOptionRowPreview() {
    HbTheme {
        Column(
            Modifier.background(HbTheme.colors.bgCanvas).padding(HbSpacing.md).selectableGroup(),
            verticalArrangement = Arrangement.spacedBy(HbSpacing.xs),
        ) {
            var selected by remember { mutableIntStateOf(0) }
            listOf(R.string.common_male, R.string.common_female, R.string.common_all).forEachIndexed { i, label ->
                HbOptionRow(
                    label = stringResource(label),
                    selected = selected == i,
                    onClick = { selected = i },
                    note = if (i < 2) stringResource(R.string.common_description) else null,
                )
            }
        }
    }
}
