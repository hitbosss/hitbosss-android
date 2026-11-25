package com.hitbosss.presentation.feature.auth

import androidx.activity.ComponentActivity
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import com.hitbosss.R
import com.hitbosss.presentation.designsystem.HbFontScale
import com.hitbosss.presentation.designsystem.components.HbToastType
import com.hitbosss.presentation.designsystem.components.HbToastVisuals
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.HbWindow
import com.hitbosss.presentation.navigation.MainScaffold
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Crear cuenta (Login/Flujo 05, y264): vacío (LOG-05.2, x1030), error de correo (05.3, x1540), error de contraseña con la
 * lista de requisitos y la contraseña visible con el ojo (05.4, x2050) y todo correcto (05.5, x2560); la hoja de términos
 * sin marcar y marcada (LOG-07.3/07.4, Flujo 07 x1540 y x2050; aquí sobre Crear cuenta, ver la nota de 07.4); y sin
 * dibujo: creando, sin conexión con el Toast en el shell, correo sin formato y que no coinciden. 390 × 844 con los insets
 * del Figma Android (barra de estado de 40 y zona de gestos de 16), en claro y en oscuro, con los datos del Figma. También
 * 05.4 con la letra al 200 %.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SignUpScreenshotTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    /** [screen]: la pantalla entera, para las hojas (viven en otra ventana). */
    @OptIn(ExperimentalRoborazziApi::class)
    private fun capture(before: () -> Unit = {}, screen: Boolean = false, content: @Composable () -> Unit) {
        compose.runOnUiThread { WindowCompat.setDecorFitsSystemWindows(compose.activity.window, false) }
        compose.setContent { HbTheme { HbWindow { content() } } }
        compose.runOnUiThread {
            val decor = compose.activity.window.decorView
            val density = decor.resources.displayMetrics.density
            val insets = WindowInsetsCompat.Builder()
                .setInsets(WindowInsetsCompat.Type.statusBars(), Insets.of(0, (40 * density).toInt(), 0, 0))
                .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, 0, (16 * density).toInt()))
                .build()
            ViewCompat.dispatchApplyWindowInsets(decor, insets)
        }
        compose.waitForIdle()
        before()
        if (screen) captureScreenRoboImage() else compose.onRoot().captureRoboImage()
    }

    private fun signUp(state: SignUpUiState) = capture { SignUpScreen(state, onAction = {}) }

    /** 05.4: la contraseña se ve en claro («Contraseña12»): el ojo del campo, tocado. */
    private fun passwordError() = capture(
        before = {
            compose.onAllNodesWithContentDescription("Mostrar contraseña")[0].performClick()
            compose.waitForIdle()
        },
    ) { SignUpScreen(PASSWORD_ERROR, onAction = {}) }

    private fun terms(consent: TermsConsent) =
        capture(screen = true) { SignUpScreen(SignUpUiState(termsSheet = true, consent = consent), onAction = {}) }

    /** Sin dibujo: el Toast de la app (sin conexión, con «Reintentar») encima del botón, en el shell. */
    private fun offline() = capture {
        val state = remember { SnackbarHostState() }
        val message = stringResource(R.string.err_offline_toast)
        val retry = stringResource(R.string.ds_empty_retry)
        LaunchedEffect(Unit) {
            state.showSnackbar(HbToastVisuals(HbToastType.Error, message, retry, duration = SnackbarDuration.Indefinite))
        }
        MainScaffold(
            selectedTab = null,
            onSelectTab = {},
            showUploadHit = false,
            onUploadHit = {},
            toastHostState = state,
        ) {
            SignUpScreen(CORRECT, onAction = {})
        }
    }

    @Test @Config(qualifiers = LIGHT)
    fun emptyLight() = signUp(SignUpUiState())

    @Test @Config(qualifiers = DARK)
    fun emptyDark() = signUp(SignUpUiState())

    // Letra del sistema al 130 % (F9.2): nada cortado.

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi", fontScale = 1.3f)
    fun empty130() = signUp(SignUpUiState())

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi", fontScale = 1.3f)
    fun passwordError130() = signUp(PASSWORD_ERROR)

    @Test @Config(qualifiers = LIGHT)
    fun emailErrorLight() = signUp(EMAIL_ERROR)

    @Test @Config(qualifiers = DARK)
    fun emailErrorDark() = signUp(EMAIL_ERROR)

    @Test @Config(qualifiers = LIGHT)
    fun passwordErrorLight() = passwordError()

    @Test @Config(qualifiers = DARK)
    fun passwordErrorDark() = passwordError()

    @Test @Config(qualifiers = LIGHT)
    fun correctLight() = signUp(CORRECT)

    @Test @Config(qualifiers = DARK)
    fun correctDark() = signUp(CORRECT)

    /** LOG-07.3: la hoja sin marcar («Continuar» deshabilitado, B45). */
    @Test @Config(qualifiers = LIGHT)
    fun termsSheetLight() = terms(TermsConsent())

    @Test @Config(qualifiers = DARK)
    fun termsSheetDark() = terms(TermsConsent())

    /** LOG-07.4: las dos marcadas. */
    @Test @Config(qualifiers = LIGHT)
    fun termsSheetAcceptedLight() = terms(TermsConsent(privacy = true, terms = true))

    @Test @Config(qualifiers = DARK)
    fun termsSheetAcceptedDark() = terms(TermsConsent(privacy = true, terms = true))

    @Test @Config(qualifiers = LIGHT)
    fun submittingLight() = signUp(CORRECT.copy(submitting = true))

    @Test @Config(qualifiers = DARK)
    fun submittingDark() = signUp(CORRECT.copy(submitting = true))

    @Test @Config(qualifiers = LIGHT)
    fun offlineLight() = offline()

    @Test @Config(qualifiers = DARK)
    fun offlineDark() = offline()

    /** Sin dibujo: el correo sin forma de correo (al salir del campo) y la confirmación que no coincide. */
    @Test @Config(qualifiers = LIGHT)
    fun validationLight() = signUp(VALIDATION)

    @Test @Config(qualifiers = DARK)
    fun validationDark() = signUp(VALIDATION)

    @Test @Config(qualifiers = LIGHT)
    fun passwordErrorLargeFont() = capture { HbFontScale(2f) { SignUpScreen(PASSWORD_ERROR, onAction = {}) } }

    private companion object {
        const val LIGHT = "es-rES-w390dp-h844dp-xxhdpi"
        const val DARK = "es-rES-w390dp-h844dp-night-xxhdpi"

        /** 05.3: con la contraseña aún vacía, como el dibujo. */
        val EMAIL_ERROR = SignUpUiState(email = "correodeprueba@gmail.com", emailRejected = true)

        /** 05.4: cumple los tres primeros y falla «Al menos un carácter especial». */
        val PASSWORD_ERROR = SignUpUiState(email = "correonuevo@gmail.com", password = "Contraseña12", passwordChecked = true)

        /** 05.5: 12 puntos en cada contraseña, como en el Figma (una válida de 12 caracteres), y las dos casillas. */
        val CORRECT = SignUpUiState(
            email = "correonuevo@gmail.com",
            password = "Contraseña1!",
            confirmation = "Contraseña1!",
            consent = TermsConsent(privacy = true, terms = true),
        )

        val VALIDATION = SignUpUiState(
            email = "correodeprueba@gmail",
            password = "Contraseña1!",
            confirmation = "Contraseña1",
            emailChecked = true,
            confirmationChecked = true,
        )
    }
}
