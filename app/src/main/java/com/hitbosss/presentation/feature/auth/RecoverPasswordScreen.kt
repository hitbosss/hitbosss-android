package com.hitbosss.presentation.feature.auth

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.hitbosss.R
import com.hitbosss.presentation.designsystem.components.HbButton
import com.hitbosss.presentation.designsystem.components.HbDialog
import com.hitbosss.presentation.designsystem.components.HbDialogType
import com.hitbosss.presentation.designsystem.components.HbHeader
import com.hitbosss.presentation.designsystem.components.HbHeaderType
import com.hitbosss.presentation.designsystem.components.HbSystemBars
import com.hitbosss.presentation.designsystem.components.HbTextField
import com.hitbosss.presentation.designsystem.components.hbToastAnchor
import com.hitbosss.presentation.designsystem.components.rememberHbErrorToasts
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme
import kotlinx.coroutines.launch

/**
 * «Confirma tu correo»: conecta [RecoverPasswordViewModel] con la pantalla, la vuelta atrás y los Toast de error.
 *
 * @param onBack la flecha y «Aceptar» del aviso de enlace enviado: vuelve a Iniciar sesión.
 */
@Composable
fun RecoverPasswordRoute(onBack: () -> Unit, viewModel: RecoverPasswordViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val back by rememberUpdatedState(onBack)
    val errors = rememberHbErrorToasts()
    // Los Toast viven lo que la pantalla: al irse se quitan.
    val scope = rememberCoroutineScope()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(viewModel, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            viewModel.events.collect { event ->
                when (event) {
                    is RecoverPasswordEvent.ShowError -> scope.launch {
                        errors.show(
                            error = event.error,
                            onRetry = if (event.retry) ({ viewModel.onAction(RecoverPasswordAction.Retry) }) else null,
                        )
                    }
                }
            }
        }
    }
    RecoverPasswordScreen(
        state = state,
        onAction = { action ->
            when (action) {
                RecoverPasswordAction.Back, RecoverPasswordAction.SentAccepted -> back()
                else -> viewModel.onAction(action)
            }
        },
    )
}

/**
 * «Confirma tu correo» (login.md LOG-08.2/08.3; medido en Login/Flujo 08 x1030): [RecoverPasswordLayout] con el correo y
 * «Restaurar contraseña». Sigue el tema del sistema (el Figma solo la dibuja en claro).
 *
 * Sin dibujo: mientras se pide el correo, el botón en carga (Button del DS); el formato del correo mal, error bajo el
 * campo; enviado, el aviso «Revisa tu correo» (Dialog del DS con un solo botón, como «Contraseña cambiada» de LOG-08.10).
 */
@Composable
fun RecoverPasswordScreen(
    state: RecoverPasswordUiState,
    onAction: (RecoverPasswordAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    RecoverPasswordLayout(
        title = stringResource(R.string.auth_recover_email_title),
        message = stringResource(R.string.auth_recover_email_message),
        submitText = stringResource(R.string.auth_recover_submit),
        canSubmit = state.canSubmit,
        submitting = state.sending,
        onSubmit = { onAction(RecoverPasswordAction.Submit) },
        onBack = { onAction(RecoverPasswordAction.Back) },
        modifier = modifier,
    ) {
        HbTextField(
            value = state.email,
            onValueChange = { onAction(RecoverPasswordAction.EmailChanged(it)) },
            modifier = Modifier.testTag(RecoverPasswordTags.EMAIL),
            label = stringResource(R.string.auth_email),
            placeholder = stringResource(R.string.auth_email_placeholder),
            errorText = if (state.invalidEmail) stringResource(R.string.err_invalid_email) else null,
            keyboardOptions = KeyboardOptions(
                autoCorrectEnabled = false,
                keyboardType = KeyboardType.Email,
                imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(
                onDone = {
                    defaultKeyboardAction(ImeAction.Done)
                    onAction(RecoverPasswordAction.Submit)
                },
            ),
        )
    }
    state.sentTo?.let { email ->
        HbDialog(
            type = HbDialogType.Default,
            title = stringResource(R.string.auth_recover_sent_title),
            message = stringResource(R.string.auth_recover_sent_message, email),
            confirmText = stringResource(R.string.common_accept),
            onConfirm = { onAction(RecoverPasswordAction.SentAccepted) },
            onDismissRequest = { onAction(RecoverPasswordAction.SentAccepted) },
            dismissText = null,
        )
    }
}

/**
 * Lo común de Recuperar contraseña (login.md LOG-08; medido en Login/Flujo 08 x1030 y x4090): Header Nav «Recuperar
 * contraseña», el título (Title/L) a 24 de la cabecera, el texto (Body/M, `content/secondary`) a 8 y los campos ([content])
 * a 24 del texto; y, anclado abajo (encima del teclado), el botón principal (768–812 en el Figma), con los Toast de la app
 * 30 por encima, como en Iniciar sesión (LOG-02.B). El botón gira mientras se envía o se comprueba ([submitting], Button
 * del DS en carga). [detail]: una línea más bajo el texto, a 8 (sin dibujo); con [reserveDetail] y sin [detail], su
 * hueco (una línea) queda guardado.
 */
@Composable
internal fun RecoverPasswordLayout(
    title: String,
    message: String,
    submitText: String,
    canSubmit: Boolean,
    submitting: Boolean,
    onSubmit: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    detail: AnnotatedString? = null,
    reserveDetail: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    HbSystemBars()
    Column(
        modifier
            .fillMaxSize()
            .background(HbTheme.colors.bgCanvas)
            // Barra de navegación y teclado: el botón queda encima.
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom)),
    ) {
        HbHeader(title = stringResource(R.string.auth_recover_title), type = HbHeaderType.Nav, onBack = onBack)
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = HbSpacing.screenHorizontal)
                .padding(top = HbSpacing.xl, bottom = HbSpacing.md),
        ) {
            HbText(title, HbTheme.type.titleL)
            Spacer(Modifier.height(HbSpacing.xs))
            HbText(message, HbTheme.type.bodyM, color = HbTheme.colors.contentSecondary)
            if (detail != null || reserveDetail) {
                Spacer(Modifier.height(HbSpacing.xs))
                // Sin la línea todavía, un texto vacío del mismo estilo guarda su alto (una línea). Sin semántica: en Compose
                // 1.7 un texto vacío es un nodo que TalkBack enfoca en silencio.
                HbText(
                    detail ?: AnnotatedString(""),
                    HbTheme.type.bodyM,
                    modifier = if (detail == null) Modifier.clearAndSetSemantics {} else Modifier,
                    color = HbTheme.colors.contentSecondary,
                )
            }
            Spacer(Modifier.height(HbSpacing.xl))
            content()
        }
        Column(
            Modifier
                .fillMaxWidth()
                .hbToastAnchor()
                .padding(top = TOAST_EXTRA_GAP)
                .padding(horizontal = HbSpacing.screenHorizontal)
                .padding(bottom = HbSpacing.md),
        ) {
            HbButton(
                text = submitText,
                onClick = onSubmit,
                modifier = Modifier.fillMaxWidth(),
                enabled = canSubmit || submitting,
                loading = submitting,
            )
        }
    }
}

/** `testTag` de los campos (pruebas y `emu.py --id` en las builds con `DEV_HOOKS`). */
internal object RecoverPasswordTags {
    const val EMAIL = "recover_password_email"
    const val NEW_PASSWORD = "new_password"
    const val CONFIRMATION = "new_password_confirmation"
}

/** Como en Iniciar sesión (LOG-02.B): el Toast queda a 30 del botón, 20 más que los 10 que deja el host. */
private val TOAST_EXTRA_GAP = HbSpacing.lg

@Preview(name = "Claro", widthDp = 390, heightDp = 844)
@Preview(name = "Oscuro", widthDp = 390, heightDp = 844, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun RecoverPasswordScreenPreview() {
    HbTheme { RecoverPasswordScreen(RecoverPasswordUiState(email = "correodeprueba@gmail.com"), onAction = {}) }
}
