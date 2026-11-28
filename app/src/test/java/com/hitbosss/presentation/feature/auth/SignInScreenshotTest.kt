package com.hitbosss.presentation.feature.auth

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTextInput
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
import com.hitbosss.presentation.designsystem.components.HbMainTab
import com.hitbosss.presentation.designsystem.components.HbToastType
import com.hitbosss.presentation.designsystem.components.HbToastVisuals
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.HbWindow
import com.hitbosss.presentation.navigation.MainScaffold
import com.hitbosss.presentation.navigation.SessionExpiredDialog
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Iniciar sesión (Login/Flujo 02, y264): vacío (LOG-02.2, x1030), foco en el correo (02.3, x1540), relleno (02.4,
 * x2050), entrando (02.A, x3070), sin conexión con el Toast en el shell (02.B, x3580) y el error de credenciales
 * (LOG-03.A, Flujo 03 x520), «Contraseña cambiada» encima (LOG-08.10, Flujo 08 x5110) y la hoja de términos tras entrar
 * con Google con una cuenta sin ficha (LOG-07.3, Flujo 07 x1540; propuesta de LOG-04), 390 × 844 con los insets del
 * Figma Android (barra de estado de 40 y zona de gestos de 16), en claro y en oscuro. Con los datos de ejemplo del Figma.
 * También con la letra al 200 %.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SignInScreenshotTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    /** [screen]: la pantalla entera, para los diálogos (viven en otra ventana). */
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

    private fun signIn(state: SignInUiState) = capture { SignInScreen(state, onAction = {}) }

    private fun passwordChanged() =
        capture(screen = true) { SignInScreen(SignInUiState(passwordChanged = true), onAction = {}) }

    /**
     * 02.3: el campo del correo con el foco (borde de 2) mientras se escribe (el cursor queda al final); el reloj se para
     * para fijar el parpadeo del cursor.
     */
    private fun focused() = capture(
        before = {
            compose.onNodeWithTag(SignInTags.EMAIL).performTextInput("correodeprueba@gm")
            compose.waitForIdle()
            compose.mainClock.autoAdvance = false
        },
    ) {
        var state by remember { mutableStateOf(SignInUiState()) }
        SignInScreen(state, onAction = { if (it is SignInAction.EmailChanged) state = state.copy(email = it.value) })
    }

    /** 02.B: el Toast de la app (sin conexión, con «Reintentar») encima del botón, en el shell. */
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
            SignInScreen(SignInUiState(email = "rafabruto@gmail.com", password = "Contraseña"), onAction = {})
        }
    }

    @Test @Config(qualifiers = LIGHT)
    fun emptyLight() = signIn(SignInUiState())

    @Test @Config(qualifiers = DARK)
    fun emptyDark() = signIn(SignInUiState())

    // Letra del sistema al 130 % (F9.2): nada cortado.

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi", fontScale = 1.3f)
    fun empty130() = signIn(SignInUiState())

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi", fontScale = 1.3f)
    fun credentialsError130() = signIn(CREDENTIALS_ERROR)

    @Test @Config(qualifiers = LIGHT)
    fun focusedLight() = focused()

    @Test @Config(qualifiers = DARK)
    fun focusedDark() = focused()

    @Test @Config(qualifiers = LIGHT)
    fun filledLight() = signIn(FILLED)

    @Test @Config(qualifiers = DARK)
    fun filledDark() = signIn(FILLED)

    @Test @Config(qualifiers = LIGHT)
    fun submittingLight() = signIn(SUBMITTING)

    @Test @Config(qualifiers = DARK)
    fun submittingDark() = signIn(SUBMITTING)

    @Test @Config(qualifiers = LIGHT)
    fun offlineLight() = offline()

    @Test @Config(qualifiers = DARK)
    fun offlineDark() = offline()

    @Test @Config(qualifiers = LIGHT)
    fun credentialsErrorLight() = signIn(CREDENTIALS_ERROR)

    @Test @Config(qualifiers = DARK)
    fun credentialsErrorDark() = signIn(CREDENTIALS_ERROR)

    /** LOG-08.10 (Flujo 08 x5110): «Contraseña cambiada» encima del formulario vacío (otra ventana: pantalla entera). */
    @Test @Config(qualifiers = LIGHT)
    fun passwordChangedLight() = passwordChanged()

    @Test @Config(qualifiers = DARK)
    fun passwordChangedDark() = passwordChanged()

    /** Google con una cuenta sin ficha: la hoja «Términos y condiciones» encima (otra ventana: pantalla entera). */
    @Test @Config(qualifiers = LIGHT)
    fun googleTermsLight() = capture(screen = true) { SignInScreen(SignInUiState(termsSheet = true), onAction = {}) }

    @Test @Config(qualifiers = DARK)
    fun googleTermsDark() = capture(screen = true) { SignInScreen(SignInUiState(termsSheet = true), onAction = {}) }

    /** Login/Flujo 10.4: con la sesión caducada, el aviso en línea y el correo ya escrito (y la variante de Google). */
    @Test @Config(qualifiers = LIGHT)
    fun sessionExpiredLight() = signIn(SESSION_EXPIRED)

    @Test @Config(qualifiers = DARK)
    fun sessionExpiredDark() = signIn(SESSION_EXPIRED)

    @Test @Config(qualifiers = LIGHT)
    fun sessionExpiredGoogleLight() = signIn(SESSION_EXPIRED.copy(sessionExpired = SessionExpiredNotice.Google))

    @Test @Config(qualifiers = DARK)
    fun sessionExpiredGoogleDark() = signIn(SESSION_EXPIRED.copy(sessionExpired = SessionExpiredNotice.Google))

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi", fontScale = 1.3f)
    fun sessionExpired130() = signIn(SESSION_EXPIRED)

    /** Login/Flujo 10.3: el diálogo de la sesión caducada encima de la app (otra ventana: pantalla entera). */
    @Test @Config(qualifiers = LIGHT)
    fun sessionExpiredDialogLight() = sessionExpiredDialog()

    @Test @Config(qualifiers = DARK)
    fun sessionExpiredDialogDark() = sessionExpiredDialog()

    private fun sessionExpiredDialog() = capture(screen = true) {
        MainScaffold(
            selectedTab = HbMainTab.Ranking,
            onSelectTab = {},
            showUploadHit = true,
            onUploadHit = {},
            toastHostState = remember { SnackbarHostState() },
        ) {
            Box(Modifier.fillMaxSize().background(HbTheme.colors.bgCanvas))
        }
        SessionExpiredDialog(onSignIn = {})
    }

    @Test @Config(qualifiers = LIGHT)
    fun credentialsErrorLargeFont() = capture { HbFontScale(2f) { SignInScreen(CREDENTIALS_ERROR, onAction = {}) } }

    private companion object {
        const val LIGHT = "es-rES-w390dp-h844dp-xxhdpi"
        const val DARK = "es-rES-w390dp-h844dp-night-xxhdpi"

        /** 12 puntos en la contraseña, como en el Figma. */
        val FILLED = SignInUiState(email = "correodeprueba@gmail.com", password = "Contraseña12")
        val SUBMITTING = SignInUiState(email = "rafabruto@gmail.com", password = "Contraseña", submitting = true)
        val CREDENTIALS_ERROR = FILLED.copy(credentialsError = true)
        val SESSION_EXPIRED = SignInUiState(email = "marcos.vidal@email.com", sessionExpired = SessionExpiredNotice.Email)
    }
}
