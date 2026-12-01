package com.hitbosss.presentation.designsystem.components

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.hitbosss.R
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.designsystem.theme.HbRadius
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme

/**
 * Casilla con etiqueta del DS (ds-forms.md 2.02): `casilla 20 [12] etiqueta` (Body/S), alto 20. Toda la fila conmuta
 * (rol Checkbox y su estado para TalkBack); la casilla no tiene clic propio. Se dibuja propia: la de M3 mide 18 con
 * borde 2 y radio 2, sin configurar.
 *
 * Unchecked: `bg/surface` con borde 1,5 `border/strong` por dentro. Checked: `bg/inverse` con el check (`check`, 16 dp:
 * glifo 10,8 × 7,8) en `content/inverse`. Foco con teclado: anillo rectangular, sin redondeo, alrededor de casilla y
 * etiqueta (ficha, Preguntas 5).
 *
 * Zona táctil (Preguntas 6): no reserva 48 en el layout para conservar el paso de 32 de Crear cuenta; la amplía Compose
 * a 48 al tocar. Deshabilitado (la ficha no lo dibuja, Preguntas 7; F15.41): como el Radio deshabilitado, casilla
 * `bg/surface` con borde `border/default`, el check (si está marcada) en `content/disabled` y la etiqueta en
 * `content/disabled`.
 *
 * @param label texto de la opción («Acepto la Política de privacidad»), en frase.
 * @param interactionSource para observar o simular el foco (capturas); si es `null`, uno propio.
 */
@Composable
fun HbCheckbox(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
) {
    HbCheckbox(checked, onCheckedChange, AnnotatedString(label), modifier, enabled, interactionSource)
}

/**
 * [HbCheckbox] con la etiqueta como [AnnotatedString]: p. ej. con un enlace (`LinkAnnotation`) a un texto legal en
 * parte de la etiqueta («Acepto la [Política de privacidad]»). Tocar el enlace lo abre y no marca la casilla; tocar
 * el resto de la fila la marca. Los estilos del enlace (subrayado) los pone quien la llama; el color es el de la
 * etiqueta.
 */
@Composable
fun HbCheckbox(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    label: AnnotatedString,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
) {
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    val c = HbTheme.colors
    Row(
        modifier = modifier
            .hbFocusRing(focused, RectangleShape)
            .toggleable(
                value = checked,
                interactionSource = source,
                indication = hbRipple(c.contentPrimary),
                enabled = enabled,
                role = Role.Checkbox,
                onValueChange = onCheckedChange,
            ),
        horizontalArrangement = Arrangement.spacedBy(HbSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CheckboxBox(checked, enabled)
        HbText(
            text = label,
            style = HbTheme.type.bodyS,
            modifier = Modifier.weight(1f, fill = false),
            color = if (enabled) c.contentPrimary else c.contentDisabled,
        )
    }
}

/**
 * La casilla: 20 × 20, radio 4. Activa: sin marcar, `bg/surface` con borde 1,5 por dentro; marcada, rellena de
 * `bg/inverse` con el check. Deshabilitada: siempre `bg/surface` con borde `border/default` y el check en
 * `content/disabled` (rellena de gris, el check blanco casi no se veía).
 */
@Composable
private fun CheckboxBox(checked: Boolean, enabled: Boolean) {
    val c = HbTheme.colors
    val shape = RoundedCornerShape(HbRadius.xs2)
    val filled = checked && enabled
    val border = if (enabled) c.borderStrong else c.borderDefault
    Box(
        modifier = Modifier
            .size(BOX_SIZE)
            .background(if (filled) c.bgInverse else c.bgSurface, shape)
            .then(if (filled) Modifier else Modifier.border(BOX_BORDER, border, shape)),
        contentAlignment = Alignment.Center,
    ) {
        if (checked) {
            Icon(
                painter = painterResource(HbIcons.Check),
                contentDescription = null,
                modifier = Modifier.size(CHECK_SIZE),
                tint = if (enabled) c.contentInverse else c.contentDisabled,
            )
        }
    }
}

/** Medidas de la ficha `Checkbox`: casilla, borde y check (el glifo de `check` a 16 dp mide 10,8 × 7,8). */
private val BOX_SIZE = 20.dp
private val BOX_BORDER = 1.5.dp
private val CHECK_SIZE = 16.dp

@Preview(name = "Claro", widthDp = 320)
@Preview(name = "Oscuro", widthDp = 320, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HbCheckboxPreview() {
    HbTheme {
        Column(
            Modifier.background(HbTheme.colors.bgCanvas).padding(HbSpacing.md),
            verticalArrangement = Arrangement.spacedBy(HbSpacing.sm),
        ) {
            var checked by remember { mutableStateOf(false) }
            val label = stringResource(R.string.common_accept)
            HbCheckbox(checked, { checked = it }, label)
            HbCheckbox(true, {}, label)
            HbCheckbox(false, {}, label, enabled = false)
            HbCheckbox(true, {}, label, enabled = false)
        }
    }
}
