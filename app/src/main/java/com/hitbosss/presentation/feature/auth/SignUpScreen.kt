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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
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
import com.hitbosss.presentation.designsystem.components.HbButton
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
 * Crear cuenta: conecta [SignUpViewModel] con la pantalla, la navegación que pide, el selector de cuentas de Google
 * (Credential Manager, con el contexto de la actividad), los Toast de error de la app y la hoja de los textos legales.
 *
 * @param onOpenApp la cuenta de Google ya tenía ficha: a Ranking.
 * @param onOpenCompleteProfile cuenta creada (o de Google, aceptados los términos): a la ficha (LOG-05.5, LOG-07.4).
 * @param onSignIn «Iniciar sesión» del pie (LOG-02.2, sustituye a esta pantalla en la pila).
 */
@Composable
fun SignUpRoute(
    onBack: () -> Unit,
    onOpenApp: () -> Unit,
    onOpenCompleteProfile: () -> Unit,
    onSignIn: () -> Unit,
    viewModel: SignUpViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val back by rememberUpdatedState(onBack)
    val openApp by rememberUpdatedState(onOpenApp)
    val openCompleteProfile by rememberUpdatedState(onOpenCompleteProfile)
    val signIn by rememberUpdatedState(onSignIn)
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
                    SignUpEvent.OpenApp -> openApp()
                    SignUpEvent.OpenCompleteProfile -> openCompleteProfile()
                    SignUpEvent.OpenSignIn -> signIn()
                    SignUpEvent.RequestGoogleToken -> scope.launch {
                        val token = googleClient.getGoogleIdToken(context.getString(R.string.default_web_client_id))
                        viewModel.onAction(SignUpAction.GoogleToken(token))
                    }
                    is SignUpEvent.ShowError -> scope.launch {
                        errors.show(
                            error = event.error,
                            onRetry = event.retry?.let { retry -> { viewModel.onAction(SignUpAction.Retry(retry)) } },
                        )
                    }
                }
            }
        }
    }
    SignUpScreen(
        state = state,
        onAction = { action -> if (action == SignUpAction.Back) back() else viewModel.onAction(action) },
    )
    LegalSheetHost(state.legalSheet, onDismiss = { viewModel.onAction(SignUpAction.CloseLegal) })
}

/**
 * Crear cuenta (login.md LOG-05.2–05.5 y LOG-07.2–07.4; medido en Login/Flujo 05 x1030 y x2050): Header Nav, correo,
 * contraseña con sus reglas ([PasswordRulesField]), confirmación, las dos casillas ([ConsentCheckboxes]), divisor «o» y
 * «Registrarse con Google» (Apple no va en Android, B12) y, anclados abajo (encima del teclado), «Crear cuenta» y el pie
 * «¿Ya tienes cuenta? Iniciar sesión». Sigue el tema del sistema (el Figma solo la dibuja en claro).
 *
 * Los dos campos de contraseña llevan el ojo (`HbTextField(password = true)`, decisión de José). «Crear cuenta» se
 * activa solo con el formulario válido (B45) y gira mientras se crea (sin dibujo); lo demás no responde. Los Toast de
 * la app salen 30 por encima del botón, como en Iniciar sesión. Con Google y una cuenta sin ficha, la hoja «Términos y
 * condiciones» ([TermsSheet], LOG-07.3) encima.
 */
@Composable
fun SignUpScreen(state: SignUpUiState, onAction: (SignUpAction) -> Unit, modifier: Modifier = Modifier) {
    HbSystemBars()
    Column(
        modifier
            .fillMaxSize()
            .background(HbTheme.colors.bgCanvas)
            // Barra de navegación y teclado: el botón y el pie quedan encima.
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom)),
    ) {
        HbHeader(
            title = stringResource(R.string.auth_create_account),
            type = HbHeaderType.Nav,
            onBack = { onAction(SignUpAction.Back) },
        )
        SignUpForm(
            state = state,
            onAction = onAction,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = HbSpacing.screenHorizontal)
                .padding(top = HbSpacing.md, bottom = HbSpacing.md),
        )
        Column(
            Modifier
                .fillMaxWidth()
                .hbToastAnchor()
                .padding(top = AUTH_TOAST_EXTRA_GAP)
                .padding(horizontal = HbSpacing.screenHorizontal),
        ) {
            HbButton(
                text = stringResource(R.string.auth_create_account),
                onClick = { onAction(SignUpAction.Submit) },
                modifier = Modifier.fillMaxWidth(),
                enabled = state.canSubmit || state.submitting,
                loading = state.submitting,
            )
            AuthSwitchFooter(
                question = stringResource(R.string.auth_sign_up_have_account),
                action = stringResource(R.string.auth_sign_in),
                onAction = { onAction(SignUpAction.SignIn) },
            )
            Spacer(Modifier.height(HbSpacing.xs2))
        }
    }
    if (state.termsSheet) {
        TermsSheet(
            consent = state.consent,
            onPrivacyChange = { onAction(SignUpAction.PrivacyChanged(it)) },
            onTermsChange = { onAction(SignUpAction.TermsChanged(it)) },
            onOpenLegal = { onAction(SignUpAction.OpenLegal(it)) },
            onContinue = { onAction(SignUpAction.TermsContinue) },
            onDismiss = { onAction(SignUpAction.TermsClose) },
        )
    }
}

/**
 * Campos, casillas, divisor y Google. Medidas de LOG-05.2 (cajas visibles): el correo a 16 de la cabecera; entre un
 * campo y la etiqueta del siguiente, 16, o 12 si el campo lleva línea de ayuda o error debajo (LOG-05.3: con el error del
 * correo el resto baja 24; LOG-05.4: la lista de requisitos, a 12 del error y a 12 de la confirmación); las casillas a 16
 * de la confirmación; el divisor a 12 de las casillas y Google a 12 del divisor.
 */
@Composable
private fun SignUpForm(state: SignUpUiState, onAction: (SignUpAction) -> Unit, modifier: Modifier = Modifier) {
    val emailError = when (state.emailError) {
        SignUpEmailError.Invalid -> stringResource(R.string.err_invalid_email)
        SignUpEmailError.Rejected -> stringResource(R.string.auth_sign_up_email_rejected)
        null -> null
    }
    // «Siguiente» de la contraseña va a la confirmación: el paso por defecto (el siguiente enfocable) sería el ojo del
    // propio campo con un teclado físico, y el Enter lo pulsaría.
    val confirmationFocus = remember { FocusRequester() }
    Column(modifier) {
        HbTextField(
            value = state.email,
            onValueChange = { onAction(SignUpAction.EmailChanged(it)) },
            modifier = Modifier
                .testTag(SignUpTags.EMAIL)
                .onFocusLost { onAction(SignUpAction.FieldLeft(SignUpField.Email)) },
            label = stringResource(R.string.auth_email),
            placeholder = stringResource(R.string.auth_email_placeholder),
            errorText = emailError,
            keyboardOptions = KeyboardOptions(
                autoCorrectEnabled = false,
                keyboardType = KeyboardType.Email,
                imeAction = ImeAction.Next,
            ),
        )
        Spacer(Modifier.height(if (emailError != null) HbSpacing.sm else HbSpacing.md))
        PasswordRulesField(
            value = state.password,
            onValueChange = { onAction(SignUpAction.PasswordChanged(it)) },
            label = stringResource(R.string.auth_password),
            placeholder = stringResource(R.string.auth_sign_up_password_placeholder),
            feedback = state.passwordFeedback,
            onFocusLost = { onAction(SignUpAction.FieldLeft(SignUpField.Password)) },
            modifier = Modifier.testTag(SignUpTags.PASSWORD),
            keyboardActions = KeyboardActions(onNext = { confirmationFocus.requestFocus() }),
        )
        Spacer(Modifier.height(HbSpacing.sm))
        HbTextField(
            value = state.confirmation,
            onValueChange = { onAction(SignUpAction.ConfirmationChanged(it)) },
            modifier = Modifier
                .testTag(SignUpTags.CONFIRMATION)
                .focusRequester(confirmationFocus)
                .onFocusLost { onAction(SignUpAction.FieldLeft(SignUpField.Confirmation)) },
            label = stringResource(R.string.auth_confirm_password),
            placeholder = stringResource(R.string.auth_sign_up_confirm_placeholder),
            errorText = if (state.mismatch) stringResource(R.string.auth_passwords_no_match) else null,
            keyboardOptions = KeyboardOptions(
                autoCorrectEnabled = false,
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(
                onDone = {
                    defaultKeyboardAction(ImeAction.Done)
                    onAction(SignUpAction.Submit)
                },
            ),
            password = true,
        )
        Spacer(Modifier.height(if (state.mismatch) HbSpacing.sm else HbSpacing.md))
        ConsentCheckboxes(
            consent = state.consent,
            onPrivacyChange = { onAction(SignUpAction.PrivacyChanged(it)) },
            onTermsChange = { onAction(SignUpAction.TermsChanged(it)) },
            onOpenLegal = { onAction(SignUpAction.OpenLegal(it)) },
        )
        Spacer(Modifier.height(HbSpacing.sm))
        AuthOrDivider()
        Spacer(Modifier.height(HbSpacing.sm))
        HbSocialButton(
            provider = HbSocialProvider.Google,
            onClick = { onAction(SignUpAction.Google) },
            modifier = Modifier.fillMaxWidth(),
            text = stringResource(R.string.auth_sign_up_google),
        )
    }
}

/** `testTag` de los campos (pruebas y `emu.py --id` en las builds con `DEV_HOOKS`). */
internal object SignUpTags {
    const val EMAIL = "sign_up_email"
    const val PASSWORD = "sign_up_password"
    const val CONFIRMATION = "sign_up_confirmation"
}

@Preview(name = "Claro", widthDp = 390, heightDp = 844)
@Preview(name = "Oscuro", widthDp = 390, heightDp = 844, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun SignUpScreenPreview() {
    HbTheme { SignUpScreen(SignUpUiState(), onAction = {}) }
}

@Preview(name = "Error de contraseña", widthDp = 390, heightDp = 844)
@Composable
private fun SignUpScreenPasswordErrorPreview() {
    HbTheme {
        SignUpScreen(
            SignUpUiState(email = "correonuevo@gmail.com", password = "Contraseña12", passwordChecked = true),
            onAction = {},
        )
    }
}
