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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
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
 * Campo de búsqueda del DS (ds-forms.md 3.07): cápsula de 56 (alto de la barra de búsqueda de M3) a todo el ancho,
 * `[16] lupa 24 [12] texto … Borrar 24 [16]`. No es el `SearchBar` de M3 (que se expande y lleva elevación): es un
 * `BasicTextField` con la cápsula en su `decorationBox`; el `modifier` del llamador va al nodo editable.
 *
 * Estados: Default `bg/subtle`; Focused al escribir `bg/canvas` con borde 2 **azul** `border/focus` por dentro (el
 * contenido no se mueve); Filled (con texto) aparece Borrar, que vacía el campo; Disabled con lupa, texto y placeholder
 * en `content/disabled` y sin Borrar. Teclado de una línea con la acción Buscar.
 *
 * @param placeholder «Buscar ejercicio», «Buscar país»…
 * @param onSearch al pulsar la acción Buscar del teclado; la búsqueda en vivo la hace la pantalla con [onQueryChange].
 * @param clearContentDescription etiqueta accesible de Borrar.
 * @param interactionSource para observar o simular el foco (capturas); si es `null`, uno propio.
 */
@Composable
fun HbSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onSearch: ((String) -> Unit)? = null,
    clearContentDescription: String = stringResource(R.string.ds_search_clear),
    interactionSource: MutableInteractionSource? = null,
) {
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    val c = HbTheme.colors
    val type = HbTheme.type
    val shape = HbRadius.full
    BasicTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier.fillMaxWidth(),
        enabled = enabled,
        textStyle = type.bodyL.style.copy(color = if (enabled) c.contentPrimary else c.contentDisabled),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { onSearch?.invoke(query) }),
        singleLine = true,
        interactionSource = source,
        cursorBrush = SolidColor(c.contentBrand),
        decorationBox = { innerTextField ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = SEARCH_HEIGHT)
                    .clip(shape)
                    .background(if (focused) c.bgCanvas else c.bgSubtle, shape)
                    .then(if (focused) Modifier.border(HbBorder.thick, c.borderFocus, shape) else Modifier)
                    .padding(start = HbSpacing.md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painter = painterResource(HbIcons.Search),
                    contentDescription = null,
                    modifier = Modifier.size(FIELD_ICON),
                    tint = if (enabled) c.contentSecondary else c.contentDisabled,
                )
                Spacer(Modifier.width(HbSpacing.sm))
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (query.isEmpty()) {
                        HbText(
                            text = placeholder,
                            style = type.bodyL,
                            color = if (enabled) c.contentTertiary else c.contentDisabled,
                            maxLines = 1,
                        )
                    }
                    innerTextField()
                }
                // Deshabilitado no se puede borrar: sin Borrar (Disabled con texto no está dibujado).
                if (query.isNotEmpty() && enabled) {
                    HbFieldIconButton(
                        icon = painterResource(HbIcons.Close),
                        contentDescription = clearContentDescription,
                        tint = c.contentSecondary,
                        onClick = { onQueryChange("") },
                    )
                    // Borrar a 16 del borde: su zona de 48 deja 12 entre el icono y el borde de la zona.
                    Spacer(Modifier.width(HbSpacing.md - (FIELD_ICON_SLOT - FIELD_ICON) / 2))
                } else {
                    Spacer(Modifier.width(HbSpacing.md))
                }
            }
        },
    )
}

/** Alto de la hoja `Search Field` (Android). */
private val SEARCH_HEIGHT = 56.dp

@Preview(name = "Claro", widthDp = 390)
@Preview(name = "Oscuro", widthDp = 390, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HbSearchFieldPreview() {
    HbTheme {
        Column(
            Modifier.background(HbTheme.colors.bgCanvas).padding(HbSpacing.md),
            verticalArrangement = Arrangement.spacedBy(HbSpacing.sm),
        ) {
            var query by remember { mutableStateOf("") }
            val hint = stringResource(R.string.common_select)
            HbSearchField(query, { query = it }, hint)
            HbSearchField(stringResource(R.string.common_description), {}, hint)
            HbSearchField("", {}, hint, enabled = false)
        }
    }
}
