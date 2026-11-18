// Herramienta de desarrollo (A25): rótulos y datos de ejemplo, no textos de usuario.
@file:Suppress("HardCodedStringLiteral")

package com.hitbosss.presentation.designsystem.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import com.hitbosss.presentation.designsystem.components.HbCheckbox
import com.hitbosss.presentation.designsystem.components.HbExerciseSelector
import com.hitbosss.presentation.designsystem.components.HbOptionRow
import com.hitbosss.presentation.designsystem.components.HbRadioButton
import com.hitbosss.presentation.designsystem.components.HbSearchField
import com.hitbosss.presentation.designsystem.components.HbSwitch
import com.hitbosss.presentation.designsystem.components.HbTextField
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme

/** Form Controls (ds-forms.md): sin Stepper, que ninguna pantalla usa (F1.5). */
@Composable
internal fun CatalogFormControls() {
    CatalogComponent("Text Field") {
        CatalogVariant("Vacío con placeholder · con ayuda") {
            var email by remember { mutableStateOf("") }
            HbTextField(
                value = email,
                onValueChange = { email = it },
                label = "Correo electrónico",
                placeholder = "tucorreo@email.com",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            )
            var comment by remember { mutableStateOf("") }
            HbTextField(
                value = comment,
                onValueChange = { comment = it },
                label = "Comentario",
                placeholder = "Escribe un comentario…",
                helperText = "Visible para todos",
            )
        }
        CatalogVariant("Contraseña con icono final · error") {
            var password by remember { mutableStateOf("Contraseña12") }
            var visible by remember { mutableStateOf(false) }
            HbTextField(
                value = password,
                onValueChange = { password = it },
                label = "Contraseña",
                trailingIcon = painterResource(HbIcons.VisibilityFill),
                trailingIconContentDescription = if (visible) "Ocultar contraseña" else "Mostrar contraseña",
                onTrailingIconClick = { visible = !visible },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
            )
            var repeat by remember { mutableStateOf("Contraseña") }
            HbTextField(
                value = repeat,
                onValueChange = { repeat = it },
                label = "Repite la contraseña",
                errorText = "La contraseña no cumple los requisitos.",
                visualTransformation = PasswordVisualTransformation(),
            )
        }
        CatalogVariant("Deshabilitado · sin etiqueta visible") {
            HbTextField(value = "tucorreo@email.com", onValueChange = {}, label = "Correo electrónico", enabled = false)
            var text by remember { mutableStateOf("") }
            HbTextField(value = text, onValueChange = { text = it }, placeholder = "Tu contraseña",
                accessibilityLabel = "Contraseña")
        }
    }

    CatalogComponent("Search Field") {
        CatalogVariant("Vacío · con texto (aspa para borrar) · deshabilitado") {
            var empty by remember { mutableStateOf("") }
            HbSearchField(empty, onQueryChange = { empty = it }, placeholder = "Buscar ejercicio")
            var query by remember { mutableStateOf("Press banca") }
            HbSearchField(query, onQueryChange = { query = it }, placeholder = "Buscar ejercicio")
            HbSearchField("", onQueryChange = {}, placeholder = "Buscar ejercicio", enabled = false)
        }
    }

    CatalogComponent("Checkbox") {
        CatalogVariant("Toca para marcar · deshabilitados") {
            var terms by remember { mutableStateOf(false) }
            HbCheckbox(terms, onCheckedChange = { terms = it }, label = "Acepto los Términos y condiciones de uso")
            var notices by remember { mutableStateOf(true) }
            HbCheckbox(notices, onCheckedChange = { notices = it },
                label = "Acepto recibir avisos de mis Hits y de los rankings en los que compito")
            HbCheckbox(false, onCheckedChange = {}, label = "Acepto la Política de privacidad", enabled = false)
            HbCheckbox(true, onCheckedChange = {}, label = "Acepto la Política de privacidad", enabled = false)
        }
    }

    CatalogComponent("Radio") {
        CatalogVariant("Grupo · deshabilitados") {
            var selected by remember { mutableIntStateOf(0) }
            listOf("Hombre", "Mujer", "Ambos").forEachIndexed { i, label ->
                HbRadioButton(selected == i, onClick = { selected = i }, label = label)
            }
            HbRadioButton(false, onClick = {}, label = "Opción", enabled = false)
            HbRadioButton(true, onClick = {}, label = "Opción", enabled = false)
        }
    }

    CatalogComponent("Switch") {
        CatalogVariant("Toca para cambiar · deshabilitados") {
            Row(horizontalArrangement = Arrangement.spacedBy(HbSpacing.md), verticalAlignment = Alignment.CenterVertically) {
                var on by remember { mutableStateOf(true) }
                HbSwitch(on, onCheckedChange = { on = it })
                var off by remember { mutableStateOf(false) }
                HbSwitch(off, onCheckedChange = { off = it })
                HbSwitch(true, onCheckedChange = null, enabled = false)
                HbSwitch(false, onCheckedChange = null, enabled = false)
            }
        }
    }

    CatalogComponent("Option Row") {
        CatalogVariant("Elige uno · con detalle") {
            var selected by remember { mutableIntStateOf(0) }
            Column(verticalArrangement = Arrangement.spacedBy(HbSpacing.xs)) {
                listOf("Sentadilla", "Press banca", "Peso muerto", "Peso muerto sumo").forEachIndexed { i, label ->
                    HbOptionRow(label, selected = selected == i, onClick = { selected = i },
                        note = if (i == 0) "Powerhit" else null)
                }
            }
        }
    }

    CatalogComponent("Exercise Selector") {
        CatalogVariant("Ficha (a todo el ancho) · Subir Hit (flecha junto al nombre) · nombre largo") {
            HbExerciseSelector("Sentadilla", onClick = {})
            HbExerciseSelector("Press banca", onClick = {}, fillWidth = false)
            HbExerciseSelector("Press de banca inclinado con mancuernas", onClick = {})
            HbText(
                "La lista de ejercicios la abre cada pantalla (aquí no hace nada).",
                HbTheme.type.bodyS,
                color = HbTheme.colors.contentSecondary,
            )
        }
    }
}
