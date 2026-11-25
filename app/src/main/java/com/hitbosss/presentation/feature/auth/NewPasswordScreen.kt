package com.hitbosss.presentation.feature.auth

import android.content.res.Configuration
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.hitbosss.R
import com.hitbosss.presentation.designsystem.components.HbDialog
import com.hitbosss.presentation.designsystem.components.HbDialogType
import com.hitbosss.presentation.designsystem.components.HbTextField
import com.hitbosss.presentation.designsystem.components.rememberHbErrorToasts
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbTheme
import kotlinx.coroutines.launch

/**
 * «Crea una nueva contraseña»: conecta [NewPasswordViewModel] con la pantalla, la navegación que pide y los Toast de
 * error.
 *
 * @param onBack la flecha y, si la sesión del móvil es de otra cuenta, «Aceptar» del aviso «Contraseña cambiada».
 * @param onPasswordChanged cambiada: a Iniciar sesión con «Contraseña cambiada» (LOG-08.10) y el correo de la cuenta.
 * @param onRequestNewLink «Pedir otro enlace» del aviso de enlace caducado: a «Confirma tu correo».
 */
@Composable
fun NewPasswordRoute(
    onBack: () -> Unit,
    onPasswordChanged: (email: String) -> Unit,
    onRequestNewLink: () -> Unit,
    viewModel: NewPasswordViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val back by rememberUpdatedState(onBack)
    val passwordChanged by rememberUpdatedState(onPasswordChanged)
    val requestNewLink by rememberUpdatedState(onRequestNewLink)
    val errors = rememberHbErrorToasts()
    // Los Toast viven lo que la pantalla: al irse se quitan.
    val scope = rememberCoroutineScope()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(viewModel, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            viewModel.events.collect { event ->
                when (event) {
                    is NewPasswordEvent.PasswordChanged -> passwordChanged(event.email)
                    NewPasswordEvent.Close -> back()
                    NewPasswordEvent.OpenRecoverPassword -> requestNewLink()
                    is NewPasswordEvent.ShowError -> scope.launch {
                        errors.show(
                            error = event.error,
                            onRetry = if (event.retry) ({ viewModel.onAction(NewPasswordAction.Retry) }) else null,
                        )
                    }
                }
            }
        }
    }
    NewPasswordScreen(
        state = state,
        onAction = { action -> if (action == NewPasswordAction.Back) back() else viewModel.onAction(action) },
    )
}

/**
 * «Crea una nueva contraseña» (login.md LOG-08.8/08.9; medido en Login/Flujo 08 x4090): [RecoverPasswordLayout] con la
 * nueva contraseña y su confirmación y «Restaurar contraseña». Los dos campos llevan el ojo de mostrar la contraseña
 * (`HbTextField(password = true)`; sin dibujo, como en Iniciar sesión). La nueva contraseña lleva las reglas de Crear
 * cuenta ([PasswordRulesField]: la ayuda y, al salir sin cumplirlas, el error y la lista de LOG-05.4; propuesta de
 * login.md), así que la confirmación queda 24 más abajo que en el dibujo.
 *
 * Sin dibujo: el botón en carga mientras se comprueba el enlace al abrir y mientras se cambia; no coinciden, bajo el
 * segundo (al salir de él, al escribir tanto como la contraseña o con «Hecho»); enlace caducado o ya usado, aviso con «Pedir otro
 * enlace» (Dialog del DS con un solo botón). Si la sesión del móvil es de otra cuenta, «Contraseña cambiada» (LOG-08.10)
 * sale aquí, con un texto propio (la sesión abierta no cambia). Con el enlace comprobado, «Cuenta: {correo}» bajo el
 * texto (Body/M, el correo en SemiBold y `content/primary`; provisional, GA-DESIGN): un correo largo baja de línea.
 * Mientras se comprueba, su hueco (una línea) queda reservado para que los campos no salten al aparecer.
 */
@Composable
fun NewPasswordScreen(state: NewPasswordUiState, onAction: (NewPasswordAction) -> Unit, modifier: Modifier = Modifier) {
    // «Siguiente» de la nueva contraseña va a la confirmación (con un teclado físico iría al ojo del propio campo).
    val confirmationFocus = remember { FocusRequester() }
    RecoverPasswordLayout(
        title = stringResource(R.string.auth_new_password_title),
        message = stringResource(R.string.auth_new_password_message),
        submitText = stringResource(R.string.auth_recover_submit),
        canSubmit = state.canSubmit,
        submitting = state.busy,
        onSubmit = { onAction(NewPasswordAction.Submit) },
        onBack = { onAction(NewPasswordAction.Back) },
        modifier = modifier,
        detail = state.accountEmail?.let { accountLine(it) },
        reserveDetail = state.reservesAccountLine,
    ) {
        PasswordRulesField(
            value = state.password,
            onValueChange = { onAction(NewPasswordAction.PasswordChanged(it)) },
            label = stringResource(R.string.auth_new_password),
            placeholder = stringResource(R.string.auth_new_password_placeholder),
            feedback = state.passwordFeedback,
            onFocusLost = { onAction(NewPasswordAction.FieldLeft(NewPasswordField.Password)) },
            modifier = Modifier.testTag(RecoverPasswordTags.NEW_PASSWORD),
            keyboardActions = KeyboardActions(onNext = { confirmationFocus.requestFocus() }),
        )
        Spacer(Modifier.height(FIELD_GAP_AFTER_SUPPORT))
        HbTextField(
            value = state.confirmation,
            onValueChange = { onAction(NewPasswordAction.ConfirmationChanged(it)) },
            modifier = Modifier
                .testTag(RecoverPasswordTags.CONFIRMATION)
                .focusRequester(confirmationFocus)
                .onFocusLost { onAction(NewPasswordAction.FieldLeft(NewPasswordField.Confirmation)) },
            label = stringResource(R.string.auth_new_password_confirm),
            placeholder = stringResource(R.string.auth_new_password_confirm_placeholder),
            errorText = if (state.mismatch) stringResource(R.string.auth_passwords_no_match) else null,
            keyboardOptions = KeyboardOptions(
                autoCorrectEnabled = false,
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(
                onDone = {
                    defaultKeyboardAction(ImeAction.Done)
                    onAction(NewPasswordAction.Submit)
                },
            ),
            password = true,
        )
    }
    if (state.linkExpired) {
        HbDialog(
            type = HbDialogType.Default,
            title = stringResource(R.string.auth_link_expired_title),
            message = stringResource(R.string.auth_link_expired_message),
            confirmText = stringResource(R.string.auth_link_expired_action),
            onConfirm = { onAction(NewPasswordAction.RequestNewLink) },
            onDismissRequest = { onAction(NewPasswordAction.DismissLinkExpired) },
            dismissText = null,
        )
    }
    if (state.changedKeepingSession) {
        HbDialog(
            type = HbDialogType.Default,
            title = stringResource(R.string.auth_password_changed_title),
            message = stringResource(R.string.auth_password_changed_other_account_message, state.accountEmail.orEmpty()),
            confirmText = stringResource(R.string.common_accept),
            onConfirm = { onAction(NewPasswordAction.DismissPasswordChanged) },
            onDismissRequest = { onAction(NewPasswordAction.DismissPasswordChanged) },
            dismissText = null,
        )
    }
}

/** «Cuenta: {correo}», con el correo destacado (SemiBold, `content/primary`). */
@Composable
private fun accountLine(email: String): AnnotatedString {
    val text = stringResource(R.string.auth_new_password_account, email)
    val emphasis = HbTheme.type.bodyMSemiBold.style.toSpanStyle().copy(color = HbTheme.colors.contentPrimary)
    return buildAnnotatedString {
        append(text)
        val start = text.lastIndexOf(email)
        if (start >= 0) addStyle(emphasis, start, start + email.length)
    }
}

/**
 * LOG-08.8: del borde del primer campo a la etiqueta del segundo hay 28 (8 más que en Iniciar sesión, medido). Con la
 * ayuda de las reglas debajo (sin dibujo aquí), 24 desde la ayuda: 4 menos, como en Crear cuenta (16 → 12, LOG-05.2).
 */
private val FIELD_GAP_AFTER_SUPPORT = HbSpacing.xl

@Preview(name = "Claro", widthDp = 390, heightDp = 844)
@Preview(name = "Oscuro", widthDp = 390, heightDp = 844, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun NewPasswordScreenPreview() {
    HbTheme {
        NewPasswordScreen(
            NewPasswordUiState(accountEmail = "correodeprueba@gmail.com", password = "Contraseña12"),
            onAction = {},
        )
    }
}
