package com.hitbosss.presentation.feature.settings

import androidx.activity.ComponentActivity
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import com.hitbosss.R
import com.hitbosss.core.network.UiError
import com.hitbosss.presentation.designsystem.components.HbToastType
import com.hitbosss.presentation.designsystem.components.HbToastVisuals
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.HbWindow
import com.hitbosss.presentation.feature.auth.UsernameStatus
import com.hitbosss.presentation.navigation.MainScaffold
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Editar perfil (Ajustes/Flujo 01) con los insets del Figma Android (barra de estado de 40 y gestos de 16), en claro y
 * oscuro, con los datos del Figma (marcos_vidal; Instagram y TikTok; Hombre; 14/03/1999; ES):
 * - SET-01.1 entera (marco largo x1030) y en 390 × 844; foto nueva elegida (x2560: anillo y «Cambiar foto»; la foto
 *   del Figma no se puede igualar, salen las iniciales); red añadida con el foco (x3580); Validación (x5620); Error de
 *   guardado con el Toast (x6130, Ajustes 01.8); Ajustes 04.1 sin redes y 04.5 con 4 (aviso en línea); Ajustes 01.7
 *   «Necesitamos tu cámara»;
 * - Ajustes 02 «Eliminar tu foto» (F15.15): con foto (02.2, también al 130 %), quitada (02.3), salir sin guardar (02.5) y
 *   error al guardar (02.6);
 * - SET-01.2 «Foto principal» (x1540), SET-01.4 «Añadir red social» (x3070; con las 9 redes del API), SET-01.5 «¿Salir sin guardar?» (x4090);
 * - sin dibujo: la hoja de país, cargando y el error de carga.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class EditProfileScreenshotTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val figma = editProfilePreviewState()

    private fun capture(state: EditProfileUiState, screen: Boolean = false, toast: Boolean = false) {
        compose.runOnUiThread { WindowCompat.setDecorFitsSystemWindows(compose.activity.window, false) }
        compose.setContent {
            HbTheme {
                HbWindow {
                    if (toast) {
                        val host = remember { SnackbarHostState() }
                        val message = stringResource(R.string.err_save_profile)
                        val retry = stringResource(R.string.ds_empty_retry)
                        LaunchedEffect(Unit) {
                            host.showSnackbar(HbToastVisuals(HbToastType.Error, message, retry, duration = SnackbarDuration.Indefinite))
                        }
                        MainScaffold(
                            selectedTab = null,
                            onSelectTab = {},
                            showUploadHit = false,
                            onUploadHit = {},
                            toastHostState = host,
                        ) { EditProfileScreen(state, onAction = {}) }
                    } else {
                        EditProfileScreen(state, onAction = {})
                    }
                }
            }
        }
        compose.runOnUiThread {
            val decor = compose.activity.window.decorView
            val density = decor.resources.displayMetrics.density
            val insets = WindowInsetsCompat.Builder()
                .setInsets(WindowInsetsCompat.Type.statusBars(), Insets.of(0, (40 * density).toInt(), 0, 0))
                .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, 0, (16 * density).toInt()))
                .build()
            ViewCompat.dispatchApplyWindowInsets(decor, insets)
        }
        compose.mainClock.advanceTimeBy(2_000)
        compose.waitForIdle()
        if (screen) captureScreenRoboImage() else compose.onRoot().captureRoboImage()
    }

    private val newPhoto = figma.copy(newPhoto = "/sin/foto.jpg")
    private val facebookAdded = newPhoto.copy(
        form = figma.form.copy(socials = figma.form.socials + SocialField(SocialPlatform.Facebook, "")),
        focusSocial = SocialPlatform.Facebook,
    )
    /** Ajustes 04.5: Instagram, TikTok, Facebook sin rellenar y YouTube. */
    private val fourSocials = figma.copy(
        form = figma.form.copy(
            socials = figma.form.socials + listOf(
                SocialField(SocialPlatform.Facebook, ""),
                SocialField(SocialPlatform.YouTube, "marcos_vidal"),
            ),
        ),
    )

    /** Ajustes 02.2: foto guardada (no carga en el test: salen las iniciales, como con la foto nueva). */
    private val withPhoto = figma.copy(photoUrl = "https://cdn/profilePic.jpg")

    /** Ajustes 02.3: «Eliminar foto» tocado, sin guardar. */
    private val photoRemoved = withPhoto.copy(removePhoto = true)

    /** Ajustes 04.1. */
    private val noSocials = figma.copy(form = figma.form.copy(socials = emptyList()))
    private val invalid = figma.copy(
        form = figma.form.copy(username = "rafabruto"),
        usernameStatus = UsernameStatus.Invalid,
    )

    // SET-01.1

    @Test @Config(qualifiers = LONG_LIGHT)
    fun formLongLight() = capture(figma)

    @Test @Config(qualifiers = LONG_DARK)
    fun formLongDark() = capture(figma)

    // Letra del sistema al 130 % (F9.2): nada cortado.

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi", fontScale = 1.3f)
    fun form130() = capture(figma)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h1600dp-xxhdpi", fontScale = 1.3f)
    fun formLong130() = capture(figma)

    @Test @Config(qualifiers = LIGHT)
    fun formLight() = capture(figma)

    @Test @Config(qualifiers = DARK)
    fun formDark() = capture(figma)

    @Test @Config(qualifiers = LIGHT)
    fun newPhotoLight() = capture(newPhoto)

    @Test @Config(qualifiers = DARK)
    fun newPhotoDark() = capture(newPhoto)

    @Test @Config(qualifiers = LIGHT)
    fun socialAddedLight() = capture(facebookAdded)

    @Test @Config(qualifiers = DARK)
    fun socialAddedDark() = capture(facebookAdded)

    // Ajustes 02 (SET-N02, F15.15): con foto guardada «Cambiar foto» y el enlace rojo «Eliminar foto» (02.2); tras tocarlo,
    // iniciales y «Añadir foto» (02.3); «¿Salir sin guardar?» (02.5) y el error al guardar con «Reintentar» (02.6).

    @Test @Config(qualifiers = LIGHT)
    fun withPhotoLight() = capture(withPhoto)

    @Test @Config(qualifiers = DARK)
    fun withPhotoDark() = capture(withPhoto)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi", fontScale = 1.3f)
    fun withPhoto130() = capture(withPhoto)

    @Test @Config(qualifiers = LIGHT)
    fun photoRemovedLight() = capture(photoRemoved)

    @Test @Config(qualifiers = DARK)
    fun photoRemovedDark() = capture(photoRemoved)

    @Test @Config(qualifiers = LIGHT)
    fun photoRemovedLeaveLight() = capture(photoRemoved.copy(leaveDialog = true), screen = true)

    @Test @Config(qualifiers = DARK)
    fun photoRemovedLeaveDark() = capture(photoRemoved.copy(leaveDialog = true), screen = true)

    @Test @Config(qualifiers = LIGHT)
    fun photoRemovedSaveErrorLight() = capture(photoRemoved, toast = true)

    @Test @Config(qualifiers = DARK)
    fun photoRemovedSaveErrorDark() = capture(photoRemoved, toast = true)

    // Ajustes 04.5: con 4 redes (el tope) ni «Añadir red social» ni ayuda; el aviso en línea.

    @Test @Config(qualifiers = LONG_LIGHT)
    fun fourSocialsLongLight() = capture(fourSocials)

    @Test @Config(qualifiers = LONG_DARK)
    fun fourSocialsLongDark() = capture(fourSocials)

    // Ajustes 04.1: sin redes, «0 de 4» y la otra ayuda.

    @Test @Config(qualifiers = LONG_LIGHT)
    fun noSocialsLongLight() = capture(noSocials)

    @Test @Config(qualifiers = LONG_DARK)
    fun noSocialsLongDark() = capture(noSocials)

    // Ajustes 01.7: «Necesitamos tu cámara».

    @Test @Config(qualifiers = LIGHT)
    fun cameraPermissionLight() = capture(figma.copy(cameraPermission = true))

    @Test @Config(qualifiers = DARK)
    fun cameraPermissionDark() = capture(figma.copy(cameraPermission = true))

    @Test @Config(qualifiers = LIGHT)
    fun invalidLight() = capture(invalid)

    @Test @Config(qualifiers = DARK)
    fun invalidDark() = capture(invalid)

    @Test @Config(qualifiers = LIGHT)
    fun saveErrorLight() = capture(figma, toast = true)

    @Test @Config(qualifiers = DARK)
    fun saveErrorDark() = capture(figma, toast = true)

    // SET-01.2

    @Test @Config(qualifiers = LIGHT)
    fun photoSheetLight() = capture(figma.copy(sheet = EditProfileSheet.Photo), screen = true)

    @Test @Config(qualifiers = DARK)
    fun photoSheetDark() = capture(figma.copy(sheet = EditProfileSheet.Photo), screen = true)

    // SET-01.4

    @Test @Config(qualifiers = LIGHT)
    fun socialSheetLight() = capture(newPhoto.copy(sheet = EditProfileSheet.Social), screen = true)

    @Test @Config(qualifiers = DARK)
    fun socialSheetDark() = capture(newPhoto.copy(sheet = EditProfileSheet.Social), screen = true)

    // SET-01.5

    @Test @Config(qualifiers = LIGHT)
    fun leaveLight() = capture(newPhoto.copy(leaveDialog = true), screen = true)

    @Test @Config(qualifiers = DARK)
    fun leaveDark() = capture(newPhoto.copy(leaveDialog = true), screen = true)

    // Sin dibujo

    @Test @Config(qualifiers = LIGHT)
    fun countrySheetLight() = capture(countrySheet, screen = true)

    @Test @Config(qualifiers = DARK)
    fun countrySheetDark() = capture(countrySheet, screen = true)

    @Test @Config(qualifiers = LIGHT)
    fun loadingLight() = capture(EditProfileUiState())

    @Test @Config(qualifiers = DARK)
    fun loadingDark() = capture(EditProfileUiState())

    @Test @Config(qualifiers = LIGHT)
    fun loadErrorLight() = capture(loadError)

    @Test @Config(qualifiers = DARK)
    fun loadErrorDark() = capture(loadError)

    private val countrySheet = figma.copy(
        sheet = EditProfileSheet.Country,
        countries = CountryData.countries(java.util.Locale.forLanguageTag("es")),
    )

    private val loadError = EditProfileUiState(
        loading = false,
        loadError = UiError(title = "Sin conexión", message = "Revisa tu conexión e inténtalo de nuevo.", offline = true),
    )

    private companion object {
        const val LIGHT = "es-rES-w390dp-h844dp-xxhdpi"
        const val DARK = "es-rES-w390dp-h844dp-night-xxhdpi"
        const val LONG_LIGHT = "es-rES-w390dp-h1215dp-xxhdpi"
        const val LONG_DARK = "es-rES-w390dp-h1215dp-night-xxhdpi"
    }
}
