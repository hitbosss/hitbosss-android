package com.hitbosss.presentation.feature.auth

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.hitbosss.R
import com.hitbosss.data.auth.GoogleAuthClient
import com.hitbosss.presentation.designsystem.components.HbAlert
import com.hitbosss.presentation.designsystem.components.HbAlertType
import com.hitbosss.presentation.designsystem.components.HbButton
import com.hitbosss.presentation.designsystem.components.HbButtonSize
import com.hitbosss.presentation.designsystem.components.HbButtonType
import com.hitbosss.presentation.designsystem.components.HbDialog
import com.hitbosss.presentation.designsystem.components.HbDialogType
import com.hitbosss.presentation.designsystem.components.HbHeader
import com.hitbosss.presentation.designsystem.components.HbHeaderType
import com.hitbosss.presentation.designsystem.components.HbSocialButton
import com.hitbosss.presentation.designsystem.components.HbSocialProvider
import com.hitbosss.presentation.designsystem.components.HbSystemBars
import com.hitbosss.presentation.designsystem.components.HbTextField
import com.hitbosss.presentation.designsystem.components.hbToastAnchor
import com.hitbosss.presentation.designsystem.components.rememberHbErrorToasts
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.feature.legal.LegalSheetHost
import kotlinx.coroutines.launch

/**
 * Iniciar sesión: conecta [SignInViewModel] con la pantalla, la navegación que pide, el selector de cuentas de Google
 * (Credential Manager, con el contexto de la actividad) y los Toast de error de la app.
 *
 * @param onOpenApp dentro (LOG-02.5): a Ranking.
 * @param onReturnToApp dentro con la cuenta cuya sesión caducó en mitad del uso: a la pantalla donde estaba (10.4).
 * @param onOpenCompleteProfile cuenta Firebase sin ficha (con Google, tras aceptar los términos en la hoja).
 * @param onRecoverPassword «¿Has olvidado tu contraseña?» (LOG-08.2), con el correo escrito.
 * @param onCreateAccount «Crear cuenta» del pie (LOG-05.2, sustituye a esta pantalla en la pila).
 */
@Composable
fun SignInRoute(
    onBack: () -> Unit,
    onOpenApp: () -> Unit,
    onReturnToApp: () -> Unit,
    onOpenCompleteProfile: () -> Unit,
    onRecoverPassword: (email: String) -> Unit,
    onCreateAccount: () -> Unit,
    viewModel: SignInViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val back by rememberUpdatedState(onBack)
    val openApp by rememberUpdatedState(onOpenApp)
    val returnToApp by rememberUpdatedState(onReturnToApp)
    val openCompleteProfile by rememberUpdatedState(onOpenCompleteProfile)
    val recoverPassword by rememberUpdatedState(onRecoverPassword)
    val createAccount by rememberUpdatedState(onCreateAccount)
    val context = LocalContext.current
    val googleClient = remember(context) { GoogleAuthClient(context) }
    val errors = rememberHbErrorToasts()
    // El selector de Google y los Toast viven lo que la pantalla (no solo mientras está STARTED: el selector la tapa).
    // Al irse la pantalla se cancelan: el Toast se quita y el selector cuenta como cancelado.
    val scope = rememberCoroutineScope()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(viewModel, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            viewModel.events.collect { event ->
                when (event) {
                    SignInEvent.OpenApp -> openApp()
                    SignInEvent.ReturnToApp -> returnToApp()
                    SignInEvent.OpenCompleteProfile -> openCompleteProfile()
                    is SignInEvent.OpenRecoverPassword -> recoverPassword(event.email)
                    SignInEvent.OpenSignUp -> createAccount()
                    SignInEvent.RequestGoogleToken -> scope.launch {
                        val token = googleClient.getGoogleIdToken(context.getString(R.string.default_web_client_id))
                        viewModel.onAction(SignInAction.GoogleToken(token))
                    }
                    is SignInEvent.ShowError -> scope.launch {
                        errors.show(
                            error = event.error,
                            onRetry = event.retry?.let { retry -> { viewModel.onAction(SignInAction.Retry(retry)) } },
                        )
                    }
                }
            }
        }
    }
    SignInScreen(
        state = state,
        onAction = { action -> if (action == SignInAction.Back) back() else viewModel.onAction(action) },
    )
    LegalSheetHost(state.legalSheet, onDismiss = { viewModel.onAction(SignInAction.CloseLegal) })
}

/**
 * Iniciar sesión (login.md LOG-02.2–02.5, 02.A, 02.B, LOG-03.A, LOG-04; medido en Login/Flujo 02 x1030): Header Nav,
 * correo y contraseña, «¿Has olvidado tu contraseña?», divisor «o», Google (Apple no va en Android, B12) y, anclados
 * abajo (encima del teclado), «Iniciar sesión» y el pie «¿No tienes cuenta? Crear cuenta». Sigue el tema del sistema
 * (el Figma solo la dibuja en claro).
 *
 * La contraseña lleva el ojo de mostrarla u ocultarla (`HbTextField(password = true)`; el Figma no lo dibuja).
 * Mientras entra (LOG-02.A) solo cambia el botón, como en el dibujo; el resto no responde ([SignInViewModel]). Los
 * Toast de la app salen 30 por encima del botón (LOG-02.B: el ancla queda 20 por encima del botón y el Toast va a 10
 * del ancla). Al llegar de cambiar la contraseña, el aviso «Contraseña cambiada» (LOG-08.10, Dialog del DS con un solo
 * botón). Con Google y una cuenta sin ficha, la hoja «Términos y condiciones» ([TermsSheet], LOG-07.3). Con la sesión
 * caducada (Login/Flujo 10.4), el aviso en línea «Tu sesión ha caducado» (Alert Info sin aspa) encima del correo, a 16
 * de la cabecera y a 16 del campo, con su variante de Google.
 */
@Composable
fun SignInScreen(state: SignInUiState, onAction: (SignInAction) -> Unit, modifier: Modifier = Modifier) {
    HbSystemBars()
    Column(
        modifier
            .fillMaxSize()
            .background(HbTheme.colors.bgCanvas)
            // Barra de navegación y teclado: el botón y el pie quedan encima.
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom)),
    ) {
        HbHeader(
            title = stringResource(R.string.auth_sign_in),
            type = HbHeaderType.Nav,
            onBack = { onAction(SignInAction.Back) },
        )
        SignInForm(
            state = state,
            onAction = onAction,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = HbSpacing.screenHorizontal)
                .padding(top = HbSpacing.md),
        )
        Column(
            Modifier
                .fillMaxWidth()
                .hbToastAnchor()
                .padding(top = AUTH_TOAST_EXTRA_GAP)
                .padding(horizontal = HbSpacing.screenHorizontal),
        ) {
            HbButton(
                text = stringResource(if (state.submitting) R.string.auth_sign_in_loading else R.string.auth_sign_in),
                onClick = { onAction(SignInAction.Submit) },
                modifier = Modifier.fillMaxWidth(),
                enabled = state.canSubmit,
            )
            AuthSwitchFooter(
                question = stringResource(R.string.auth_sign_in_no_account),
                action = stringResource(R.string.auth_create_account),
                onAction = { onAction(SignInAction.CreateAccount) },
            )
            Spacer(Modifier.height(HbSpacing.xs2))
        }
    }
    if (state.termsSheet) {
        TermsSheet(
            consent = state.consent,
            onPrivacyChange = { onAction(SignInAction.PrivacyChanged(it)) },
            onTermsChange = { onAction(SignInAction.TermsChanged(it)) },
            onOpenLegal = { onAction(SignInAction.OpenLegal(it)) },
            onContinue = { onAction(SignInAction.TermsContinue) },
            onDismiss = { onAction(SignInAction.TermsClose) },
        )
    }
    if (state.passwordChanged) {
        HbDialog(
            type = HbDialogType.Default,
            title = stringResource(R.string.auth_password_changed_title),
            message = stringResource(R.string.auth_password_changed_message),
            confirmText = stringResource(R.string.common_accept),
            onConfirm = { onAction(SignInAction.DismissPasswordChanged) },
            onDismissRequest = { onAction(SignInAction.DismissPasswordChanged) },
            dismissText = null,
        )
    }
}

/**
 * Campos, enlace, divisor y Google. Medidas de LOG-02.2 (cajas visibles): campos a 16 de la cabecera y 20 entre ellos;
 * «¿Has olvidado…?» (Link M, 36) a 16 del campo (a 12 del error en LOG-03.A), divisor a 12 y Google a 16. El Link
 * reserva su zona táctil de 48, que se descuenta de esos huecos.
 */
@Composable
private fun SignInForm(state: SignInUiState, onAction: (SignInAction) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier) {
        state.sessionExpired?.let { notice ->
            HbAlert(
                type = HbAlertType.Info,
                title = stringResource(R.string.auth_session_expired_title),
                message = stringResource(
                    when (notice) {
                        SessionExpiredNotice.Email -> R.string.auth_session_expired_alert_message
                        SessionExpiredNotice.Google -> R.string.auth_session_expired_alert_google
                    },
                ),
            )
            Spacer(Modifier.height(HbSpacing.md))
        }
        HbTextField(
            value = state.email,
            onValueChange = { onAction(SignInAction.EmailChanged(it)) },
            modifier = Modifier.testTag(SignInTags.EMAIL),
            label = stringResource(R.string.auth_email),
            placeholder = stringResource(R.string.auth_email_placeholder),
            keyboardOptions = KeyboardOptions(
                autoCorrectEnabled = false,
                keyboardType = KeyboardType.Email,
                imeAction = ImeAction.Next,
            ),
        )
        Spacer(Modifier.height(HbSpacing.lg))
        HbTextField(
            value = state.password,
            onValueChange = { onAction(SignInAction.PasswordChanged(it)) },
            modifier = Modifier.testTag(SignInTags.PASSWORD),
            label = stringResource(R.string.auth_password),
            placeholder = stringResource(R.string.auth_sign_in_password_placeholder),
            errorText = if (state.credentialsError) stringResource(R.string.auth_sign_in_error_credentials) else null,
            keyboardOptions = KeyboardOptions(
                autoCorrectEnabled = false,
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(
                onDone = {
                    defaultKeyboardAction(ImeAction.Done)
                    onAction(SignInAction.Submit)
                },
            ),
            password = true,
        )
        // LOG-03.A: con el error bajo la contraseña, el enlace queda a 12 del mensaje (el resto baja 24, medido).
        Spacer(Modifier.height((if (state.credentialsError) HbSpacing.sm else HbSpacing.md) - AUTH_LINK_TOUCH_INSET))
        HbButton(
            text = stringResource(R.string.auth_forgot_password),
            onClick = { onAction(SignInAction.ForgotPassword) },
            type = HbButtonType.Link,
            size = HbButtonSize.M,
        )
        Spacer(Modifier.height(HbSpacing.sm - AUTH_LINK_TOUCH_INSET))
        AuthOrDivider()
        Spacer(Modifier.height(HbSpacing.md))
        HbSocialButton(
            provider = HbSocialProvider.Google,
            onClick = { onAction(SignInAction.Google) },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** `testTag` de los campos (pruebas y `emu.py --id` en las builds con `DEV_HOOKS`). */
internal object SignInTags {
    const val EMAIL = "sign_in_email"
    const val PASSWORD = "sign_in_password"
}

@Preview(name = "Claro", widthDp = 390, heightDp = 844)
@Preview(name = "Oscuro", widthDp = 390, heightDp = 844, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun SignInScreenPreview() {
    HbTheme { SignInScreen(SignInUiState(), onAction = {}) }
}

@Preview(name = "Error de credenciales", widthDp = 390, heightDp = 844)
@Composable
private fun SignInScreenErrorPreview() {
    HbTheme {
        SignInScreen(
            SignInUiState(email = "correodeprueba@gmail.com", password = "Contraseña12", credentialsError = true),
            onAction = {},
        )
    }
}

@Preview(name = "Sesión caducada", widthDp = 390, heightDp = 844)
@Composable
private fun SignInScreenSessionExpiredPreview() {
    HbTheme {
        SignInScreen(
            SignInUiState(email = "marcos.vidal@email.com", sessionExpired = SessionExpiredNotice.Email),
            onAction = {},
        )
    }
}
