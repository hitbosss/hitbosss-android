package com.hitbosss.presentation.designsystem.components

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.hitbosss.R
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.designsystem.theme.HbBorder
import com.hitbosss.presentation.designsystem.theme.HbRadius
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme

/** Estado visual del Text Field (ficha 2.01), derivado de `enabled`, `errorText` y el foco. */
private enum class HbFieldState { Default, Focused, Error, Disabled }

/**
 * Campo de texto del DS (ds-forms.md 2.01): etiqueta opcional, campo de 48 (radio 12, borde por dentro), icono final
 * opcional y ayuda o error debajo: `etiqueta 16 · 12 · campo 48 · 12 · ayuda 16`. Ocupa el ancho del contenedor. Una
 * línea; si el texto no cabe, se desplaza en horizontal. No es el `OutlinedTextField` de M3 (la etiqueta va fuera y no
 * flota): es un `BasicTextField` con la etiqueta, el campo y la ayuda en su `decorationBox`, así que tocar cualquier
 * punto del componente da el foco y el `modifier` del llamador va al nodo editable.
 *
 * Estados: Default (borde 1 `border/strong`), Focused al escribir (borde 2 `border/inverse`), Error (borde 2
 * `border/error`; manda sobre el foco) y Disabled (fondo `bg/disabled`, borde 1 `border/default`). El texto empieza
 * siempre a 17 (16 + borde) y no salta al enfocar. El error va con icono y mensaje, nunca solo con el color, y sustituye
 * a la ayuda; se expone a TalkBack como error del campo (que TalkBack anuncia al cambiar). La ayuda o el error van en un
 * nodo propio que no se funde en el campo (TalkBack lo lee justo después).
 *
 * @param label en frase («Comentario»); se pinta en mayúsculas. Si es `null`, hace falta [accessibilityLabel].
 * @param errorText distinto de `null` → estado Error con este mensaje.
 * @param trailingIcon `painterResource(HbIcons.X)` (p. ej. `SendFill` en el comentario), 24 dp a 12 del borde.
 * @param onTrailingIconClick si no es `null`, el icono es un botón de 48 dp con [trailingIconContentDescription].
 * @param interactionSource para observar o simular el foco (capturas); si es `null`, uno propio.
 * @param password campo de contraseña: puntos y, como icono final, el ojo de mostrarla u ocultarla (`visibility` /
 *   `visibility_off` de contorno; «Mostrar contraseña» / «Ocultar contraseña»). El Figma no lo dibuja (ds-forms P16):
 *   provisional. Mostrarla no cambia lo escrito ni el cursor y no se guarda (al recrear la pantalla vuelve a ocultarse).
 *   No admite [trailingIcon] ni [visualTransformation] propios. Con un teclado físico el ojo recibe foco: si el campo
 *   lleva «Siguiente», el llamador manda el foco al campo siguiente en `onNext` (`FocusRequester`), o iría al ojo.
 * @param readOnly el texto se puede seleccionar pero no cambiar (el enlace de Compartir perfil, PRF-09.4); el aspecto es
 *   el de siempre.
 */
@Composable
fun HbTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String? = null,
    helperText: String? = null,
    errorText: String? = null,
    enabled: Boolean = true,
    trailingIcon: Painter? = null,
    trailingIconContentDescription: String? = null,
    onTrailingIconClick: (() -> Unit)? = null,
    accessibilityLabel: String? = label,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    interactionSource: MutableInteractionSource? = null,
    password: Boolean = false,
    readOnly: Boolean = false,
) {
    require(label != null || accessibilityLabel != null) { "Sin etiqueta visible hace falta accessibilityLabel" }
    require(onTrailingIconClick == null || (trailingIcon != null && trailingIconContentDescription != null)) {
        "Un icono final que actúa necesita icono y trailingIconContentDescription"
    }
    require(!password || (trailingIcon == null && visualTransformation == VisualTransformation.None)) {
        "Un campo de contraseña pone su propio ojo y sus puntos"
    }
    if (password) {
        var shown by remember { mutableStateOf(false) }
        HbTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = modifier,
            label = label,
            placeholder = placeholder,
            helperText = helperText,
            errorText = errorText,
            enabled = enabled,
            trailingIcon = painterResource(if (shown) HbIcons.VisibilityOff else HbIcons.Visibility),
            trailingIconContentDescription = stringResource(if (shown) R.string.ds_password_hide else R.string.ds_password_show),
            onTrailingIconClick = { shown = !shown },
            accessibilityLabel = accessibilityLabel,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            visualTransformation = if (shown) VisualTransformation.None else PasswordVisualTransformation(),
            interactionSource = interactionSource,
        )
        return
    }
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    val state = when {
        !enabled -> HbFieldState.Disabled
        errorText != null -> HbFieldState.Error
        focused -> HbFieldState.Focused
        else -> HbFieldState.Default
    }
    val colors = hbFieldColors(state)
    val shape = RoundedCornerShape(HbRadius.sm)
    val type = HbTheme.type
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier
            .fillMaxWidth()
            .semantics {
                if (errorText != null) error(errorText)
                if (label == null && accessibilityLabel != null) contentDescription = accessibilityLabel
            },
        enabled = enabled,
        readOnly = readOnly,
        textStyle = type.bodyM.style.copy(color = colors.value),
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        singleLine = true,
        visualTransformation = visualTransformation,
        interactionSource = source,
        cursorBrush = SolidColor(HbTheme.colors.contentBrand),
        decorationBox = { innerTextField ->
            Column {
                if (label != null) {
                    HbText(label, type.labelSSemiBold, color = colors.label)
                    Spacer(Modifier.height(HbSpacing.sm))
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = FIELD_HEIGHT)
                        .clip(shape)
                        .background(colors.container, shape)
                        .border(colors.borderWidth, colors.border, shape)
                        .padding(start = TEXT_START),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = if (trailingIcon == null) TEXT_START else HbSpacing.none),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        if (value.isEmpty() && placeholder != null) {
                            HbText(placeholder, type.bodyM, color = colors.placeholder, maxLines = 1)
                        }
                        innerTextField()
                    }
                    if (trailingIcon != null) {
                        if (onTrailingIconClick != null) {
                            HbFieldIconButton(
                                icon = trailingIcon,
                                contentDescription = trailingIconContentDescription.orEmpty(),
                                tint = colors.icon,
                                enabled = enabled,
                                onClick = onTrailingIconClick,
                            )
                        } else {
                            Box(Modifier.size(FIELD_ICON_SLOT), contentAlignment = Alignment.Center) {
                                Icon(
                                    painter = trailingIcon,
                                    contentDescription = trailingIconContentDescription,
                                    modifier = Modifier.size(FIELD_ICON),
                                    tint = colors.icon,
                                )
                            }
                        }
                    }
                }
                val support = errorText ?: helperText
                if (support != null) {
                    Spacer(Modifier.height(HbSpacing.sm))
                    // La ayuda o el error es un nodo propio (no se funde en el campo), el siguiente al recorrer.
                    // Fundida, TalkBack leía del campo solo el texto y la etiqueta y la ayuda se perdía (comprobado
                    // en el emulador, F10.3); el error no se lee dos veces (texto hijo + `error`). Sin región viva:
                    // TalkBack ya anuncia el cambio de `error` del campo, tenga o no el foco (p. ej. el error de
                    // credenciales tras «Iniciar sesión»).
                    Row(
                        modifier = Modifier.semantics(mergeDescendants = true) {},
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (errorText != null) {
                            Icon(
                                painter = painterResource(HbIcons.Error),
                                contentDescription = null,
                                modifier = Modifier.size(ERROR_ICON),
                                tint = colors.support,
                            )
                            Spacer(Modifier.width(HbSpacing.xs2))
                        }
                        HbText(support, type.bodyS, color = colors.support)
                    }
                }
            }
        },
    )
}

/**
 * Botón de icono de 48 dp de los campos (icono final del Text Field, Borrar del Search Field): icono de 24 centrado,
 * ripple en círculo y anillo de foco con teclado.
 */
@Composable
internal fun HbFieldIconButton(
    icon: Painter,
    contentDescription: String,
    tint: Color,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    val source = remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    Box(
        modifier = Modifier
            .size(FIELD_ICON_SLOT)
            .hbFocusRing(focused, CircleShape)
            .clip(CircleShape)
            .clickable(
                interactionSource = source,
                indication = hbRipple(tint),
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Icon(painter = icon, contentDescription = null, modifier = Modifier.size(FIELD_ICON), tint = tint)
    }
}

/** Colores de un estado: fondo, borde (y su grosor), valor, placeholder, etiqueta, icono final y ayuda o error. */
@Immutable
private data class HbFieldColors(
    val container: Color,
    val border: Color,
    val borderWidth: Dp,
    val value: Color,
    val placeholder: Color,
    val label: Color,
    val icon: Color,
    val support: Color,
)

/**
 * Tabla «Colores por estado» de la spec. El icono final sigue en `content/primary` también en Disabled, como lo pinta
 * la ficha en claro y en oscuro (ds-forms.md, Preguntas 3).
 */
@Composable
@ReadOnlyComposable
private fun hbFieldColors(state: HbFieldState): HbFieldColors {
    val c = HbTheme.colors
    val enabled = state != HbFieldState.Disabled
    return HbFieldColors(
        container = if (enabled) c.bgSurface else c.bgDisabled,
        border = when (state) {
            HbFieldState.Default -> c.borderStrong
            HbFieldState.Focused -> c.borderInverse
            HbFieldState.Error -> c.borderError
            HbFieldState.Disabled -> c.borderDefault
        },
        borderWidth = if (state == HbFieldState.Focused || state == HbFieldState.Error) HbBorder.thick else HbBorder.thin,
        value = if (enabled) c.contentPrimary else c.contentDisabled,
        placeholder = if (enabled) c.contentTertiary else c.contentDisabled,
        label = if (enabled) c.contentSecondary else c.contentDisabled,
        icon = c.contentPrimary,
        support = if (state == HbFieldState.Error) c.contentError else c.contentTertiary,
    )
}

/** Medidas de la hoja `Text Field`: alto del campo, inicio del texto (16 + borde), icono final y su zona, icono de error. */
private val FIELD_HEIGHT = 48.dp
private val TEXT_START = HbSpacing.md + HbBorder.thin
internal val FIELD_ICON = 24.dp
internal val FIELD_ICON_SLOT = 48.dp
private val ERROR_ICON = 16.dp

@Preview(name = "Claro", widthDp = 390)
@Preview(name = "Oscuro", widthDp = 390, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HbTextFieldPreview() {
    HbTheme {
        Column(
            Modifier.background(HbTheme.colors.bgCanvas).padding(HbSpacing.md),
            verticalArrangement = Arrangement.spacedBy(HbSpacing.lg),
        ) {
            var text by remember { mutableStateOf("") }
            val label = stringResource(R.string.common_description)
            val hint = stringResource(R.string.common_select)
            val send = painterResource(HbIcons.SendFill)
            HbTextField(text, { text = it }, label = label, placeholder = hint, helperText = label, trailingIcon = send)
            HbTextField(hint, {}, label = label, errorText = label, trailingIcon = send)
            HbTextField("", {}, label = label, placeholder = hint, helperText = label, trailingIcon = send, enabled = false)
        }
    }
}
