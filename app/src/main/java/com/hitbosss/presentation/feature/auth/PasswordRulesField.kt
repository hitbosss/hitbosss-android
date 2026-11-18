package com.hitbosss.presentation.feature.auth

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusEventModifierNode
import androidx.compose.ui.focus.FocusState
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.hitbosss.R
import com.hitbosss.presentation.designsystem.components.HbTextField
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme

/**
 * Campo de una contraseña nueva con sus reglas (login.md LOG-05.2/05.4/05.5; también en «Crea una nueva contraseña»):
 * `HbTextField(password = true)` (con el ojo) y debajo, según [feedback], la ayuda gris «Mínimo 8 caracteres…» o el
 * error «La contraseña no cumple los requisitos.» y, en lugar de la ayuda, la lista de requisitos
 * ([PasswordRequirementsList]) a 12 del error.
 *
 * @param modifier va al campo editable (`testTag`).
 * @param onFocusLost el usuario sale del campo (para enseñar la lista a partir de entonces, [passwordFeedback]).
 */
@Composable
internal fun PasswordRulesField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    feedback: PasswordFeedback,
    onFocusLost: () -> Unit,
    modifier: Modifier = Modifier,
    imeAction: ImeAction = ImeAction.Next,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
) {
    Column {
        HbTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = modifier.onFocusLost(onFocusLost),
            label = label,
            placeholder = placeholder,
            helperText = stringResource(R.string.auth_password_rules_hint),
            errorText = if (feedback == PasswordFeedback.Hint) null else stringResource(R.string.auth_password_rules_error),
            keyboardOptions = KeyboardOptions(
                autoCorrectEnabled = false,
                keyboardType = KeyboardType.Password,
                imeAction = imeAction,
            ),
            keyboardActions = keyboardActions,
            password = true,
        )
        if (feedback is PasswordFeedback.Requirements) {
            Spacer(Modifier.height(HbSpacing.sm))
            PasswordRequirementsList(feedback.met)
        }
    }
}

/**
 * LOG-05.4: «Debe contener:» (Body/S SemiBold) y los cuatro requisitos en líneas de 16 a 8 una de otra: icono de 16
 * (`check` en `content/success` si se cumple; `error` en `content/error` si no) y a 8 el texto (Body/S) del mismo color.
 * Cada fila se lee como una sola, con su estado («Cumplido» / «Pendiente»), no solo con el color.
 */
@Composable
internal fun PasswordRequirementsList(met: Set<PasswordRequirement>, modifier: Modifier = Modifier) {
    val c = HbTheme.colors
    Column(modifier, verticalArrangement = Arrangement.spacedBy(HbSpacing.xs)) {
        HbText(stringResource(R.string.auth_password_rules_title), HbTheme.type.bodySSemiBold)
        PasswordRequirement.entries.forEach { requirement ->
            val ok = requirement in met
            val state = stringResource(if (ok) R.string.auth_password_rule_met else R.string.auth_password_rule_unmet)
            val color = if (ok) c.contentSuccess else c.contentError
            Row(
                Modifier.semantics(mergeDescendants = true) { stateDescription = state },
                horizontalArrangement = Arrangement.spacedBy(HbSpacing.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painter = painterResource(if (ok) HbIcons.Check else HbIcons.Error),
                    contentDescription = null,
                    modifier = Modifier.size(REQUIREMENT_ICON),
                    tint = color,
                )
                HbText(stringResource(requirement.label), HbTheme.type.bodyS, color = color)
            }
        }
    }
}

private val PasswordRequirement.label: Int
    get() = when (this) {
        PasswordRequirement.Length -> R.string.auth_password_rule_length
        PasswordRequirement.Case -> R.string.auth_password_rule_case
        PasswordRequirement.Number -> R.string.auth_password_rule_number
        PasswordRequirement.Special -> R.string.auth_password_rule_special
    }

/**
 * Llama a [onLost] cuando el campo pierde el foco que tenía (no al componerse sin foco). El `HbTextField` pone el
 * `modifier` en su nodo editable, que es el que tiene el foco.
 */
internal fun Modifier.onFocusLost(onLost: () -> Unit): Modifier = this.then(FocusLostElement(onLost))

// Clase normal, no `data class`: el `copy()` generado devuelve un Modifier y rompe el detector de lint de Compose.
private class FocusLostElement(private val onLost: () -> Unit) : ModifierNodeElement<FocusLostNode>() {
    override fun create() = FocusLostNode(onLost)

    override fun update(node: FocusLostNode) {
        node.onLost = onLost
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "onFocusLost"
    }

    override fun equals(other: Any?) = other is FocusLostElement && other.onLost === onLost

    override fun hashCode() = onLost.hashCode()
}

private class FocusLostNode(var onLost: () -> Unit) : Modifier.Node(), FocusEventModifierNode {
    private var focused = false

    override fun onFocusEvent(focusState: FocusState) {
        if (focused && !focusState.isFocused) onLost()
        focused = focusState.isFocused
    }
}

/** Icono de cada requisito (el de error del Text Field mide lo mismo). */
private val REQUIREMENT_ICON = 16.dp

@Preview(name = "Claro", widthDp = 390)
@Preview(name = "Oscuro", widthDp = 390, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun PasswordRulesFieldPreview() {
    HbTheme {
        Column(Modifier.background(HbTheme.colors.bgCanvas).padding(HbSpacing.md)) {
            PasswordRulesField(
                value = "Contraseña12",
                onValueChange = {},
                label = stringResource(R.string.auth_password),
                placeholder = stringResource(R.string.auth_sign_up_password_placeholder),
                feedback = passwordFeedback("Contraseña12", checked = true, rejected = false),
                onFocusLost = {},
            )
        }
    }
}
