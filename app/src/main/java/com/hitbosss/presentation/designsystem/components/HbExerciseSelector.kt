package com.hitbosss.presentation.designsystem.components

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.hitbosss.R
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.designsystem.theme.HbRadius
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme

/**
 * Selector del ejercicio de la pantalla (Subir Hit) del DS (ds-forms.md 3.08): el nombre en Display/M y la flecha
 * `keyboard_arrow_down`, que abre la hoja «Elige el ejercicio». Si el nombre no cabe salta a dos líneas (el alto crece);
 * no se corta con «…» salvo que tampoco quepa en dos.
 *
 * Dos disposiciones (B44): con [fillWidth] la de la ficha, 56 de alto a todo el ancho, `[16] nombre … flecha [16]`;
 * sin él, la de Subir Hit (UPL-09.1): el nombre empieza en el margen de la pantalla, sin padding, la flecha va justo
 * detrás (10 del nombre al glifo) y el alto es la zona táctil de 48 (lo que cabe entre la cabecera y «Cómo grabar tu
 * Hit» en esa pantalla).
 *
 * Pulsado: fondo `bg/pressed` (en vez del ripple, como la ficha). Foco con teclado: anillo por fuera (radio 18 por
 * fuera). TalkBack anuncia el ejercicio (sin las mayúsculas del estilo), «botón» y la acción «elegir el ejercicio».
 *
 * @param exerciseName nombre localizado en frase («Press de banca»); se pinta en mayúsculas.
 * @param interactionSource para observar o simular pulsado y foco (capturas); si es `null`, uno propio.
 */
@Composable
fun HbExerciseSelector(
    exerciseName: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    fillWidth: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
) {
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val focused by source.collectIsFocusedAsState()
    val c = HbTheme.colors
    val shape = RoundedCornerShape(HbRadius.md)
    val actionLabel = stringResource(R.string.ds_exercise_selector_action)
    Row(
        modifier = modifier
            .then(if (fillWidth) Modifier.fillMaxWidth() else Modifier)
            .hbFocusRing(focused, shape)
            .clip(shape)
            .background(if (pressed) c.bgPressed else Color.Transparent, shape)
            .clickable(
                interactionSource = source,
                indication = null,
                role = Role.Button,
                onClickLabel = actionLabel,
                onClick = onClick,
            )
            .semantics { contentDescription = exerciseName }
            .heightIn(min = if (fillWidth) FILL_HEIGHT else INLINE_HEIGHT)
            .padding(
                horizontal = if (fillWidth) HbSpacing.md else HbSpacing.none,
                vertical = if (fillWidth) HbSpacing.sm else HbSpacing.xs,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HbText(
            text = exerciseName,
            style = HbTheme.type.displayM,
            modifier = Modifier.weight(1f, fill = fillWidth),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (!fillWidth) Spacer(Modifier.width(HbSpacing.xs2))
        Icon(
            painter = painterResource(HbIcons.KeyboardArrowDown),
            contentDescription = null,
            modifier = Modifier.size(ARROW_SIZE),
            tint = c.contentPrimary,
        )
    }
}

/** Medidas: alto de la ficha (56), alto de la disposición de Subir Hit (zona táctil) y flecha (glifo 12 × 7). */
private val FILL_HEIGHT = 56.dp
private val INLINE_HEIGHT = 48.dp
private val ARROW_SIZE = 24.dp

@Preview(name = "Claro", widthDp = 390)
@Preview(name = "Oscuro", widthDp = 390, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HbExerciseSelectorPreview() {
    HbTheme {
        Column(
            Modifier.background(HbTheme.colors.bgCanvas).padding(HbSpacing.md),
            verticalArrangement = Arrangement.spacedBy(HbSpacing.sm),
        ) {
            val name = stringResource(R.string.common_description)
            HbExerciseSelector(name, {})
            HbExerciseSelector(name, {}, fillWidth = false)
        }
    }
}
