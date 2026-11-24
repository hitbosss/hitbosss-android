package com.hitbosss.presentation.feature.profile

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import coil.Coil
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import com.hitbosss.domain.model.ProfileStats
import com.hitbosss.domain.model.UserSummary
import com.hitbosss.domain.model.WeightUnit
import com.hitbosss.presentation.designsystem.HbTestImages
import com.hitbosss.presentation.designsystem.components.HbMainTab
import com.hitbosss.presentation.designsystem.components.HbToastType
import com.hitbosss.presentation.designsystem.components.showHbToast
import com.hitbosss.presentation.designsystem.hbTestImageLoader
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.HbWindow
import com.hitbosss.presentation.navigation.MainScaffold
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Compartir tu perfil con el cromo (Perfil/Flujo 03, marcos x1030/1540/2050/4090 y casos x520/1030) sobre tu ficha, con
 * los insets del Figma Android, en claro y en oscuro: 03.1 la hoja, 03.2 guardando, 03.3 guardado con su aviso, 03.4
 * error al guardar, 03.5 enlace copiado, 03.7 sin Hits y 03.8 sin foto (03.6 es la hoja del sistema). Y el PNG del cromo
 * a 1080 × 1920 (lienzo de 360 × 640 a xxhdpi): con foto, sin Hits y sin foto. La foto es la sintética de los tests.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ProfileCardScreenshotTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Before
    fun setUpCoil() = Coil.setImageLoader(hbTestImageLoader(ApplicationProvider.getApplicationContext()))

    @After
    fun resetCoil() = Coil.reset()

    private val withPhoto = ProfileFixtures.user().let { it.copy(ref = it.ref.copy(profilePic = HbTestImages.PHOTO)) }
    private val noHits = withPhoto.copy(bests = emptyList())
    private val noPhoto = ProfileFixtures.user()
    private val sheet = ProfileCardUiState(username = "marcos_vidal")

    private fun capture(
        user: UserSummary = withPhoto,
        state: ProfileCardUiState = sheet,
        toast: Pair<HbToastType, String>? = null,
    ) {
        val profile = ProfileUiState(content = ProfileContent.Loaded(ProfileFixtures.data(user)))
        compose.runOnUiThread { WindowCompat.setDecorFitsSystemWindows(compose.activity.window, false) }
        compose.setContent {
            HbTheme {
                HbWindow {
                    MainScaffold(
                        selectedTab = HbMainTab.Profile,
                        onSelectTab = {},
                        showUploadHit = false,
                        onUploadHit = {},
                        toastHostState = remember { SnackbarHostState() },
                    ) {
                        ProfileScreen(state = profile, onAction = {})
                    }
                    val toasts = remember { SnackbarHostState() }
                    if (toast != null) LaunchedEffect(Unit) { toasts.showHbToast(toast.first, toast.second) }
                    ProfileCardSheet(
                        state = state,
                        card = profileCardContent(user, ProfileStats.totals(user.bests, WeightUnit.Kg)),
                        toasts = toasts,
                        onAction = {},
                    )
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
        captureScreenRoboImage()
    }

    // 03.1

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun hoja() = capture()

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun hojaOscuro() = capture()

    // 03.2

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun guardando() = capture(state = sheet.copy(save = CardSaveState.Saving))

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun guardandoOscuro() = capture(state = sheet.copy(save = CardSaveState.Saving))

    // 03.3

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun guardado() = capture(state = sheet.copy(save = CardSaveState.Saved), toast = HbToastType.Success to SAVED)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun guardadoOscuro() = capture(state = sheet.copy(save = CardSaveState.Saved), toast = HbToastType.Success to SAVED)

    // 03.4

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun errorAlGuardar() = capture(toast = HbToastType.Error to SAVE_ERROR)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun errorAlGuardarOscuro() = capture(toast = HbToastType.Error to SAVE_ERROR)

    // 03.5 (el aviso solo sale hasta Android 12, Q20)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun enlaceCopiado() = capture(state = sheet.copy(linkCopied = true), toast = HbToastType.Success to COPIED)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun enlaceCopiadoOscuro() = capture(state = sheet.copy(linkCopied = true), toast = HbToastType.Success to COPIED)

    // 03.7

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun sinHits() = capture(user = noHits)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun sinHitsOscuro() = capture(user = noHits)

    // 03.8

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun sinFoto() = capture(user = noPhoto)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun sinFotoOscuro() = capture(user = noPhoto)

    // El PNG (C8): 360 × 640 a xxhdpi = 1080 × 1920.

    private fun card(user: UserSummary) {
        compose.setContent {
            HbTheme {
                HbProfileCard(
                    profileCardContent(user, ProfileStats.totals(user.bests, WeightUnit.Kg)),
                    Modifier.fillMaxSize(),
                    export = true,
                )
            }
        }
        compose.mainClock.advanceTimeBy(1_000)
        compose.waitForIdle()
        compose.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "es-rES-w360dp-h640dp-xxhdpi")
    fun cromo() = card(withPhoto)

    @Test
    @Config(qualifiers = "es-rES-w360dp-h640dp-xxhdpi")
    fun cromoSinHits() = card(noHits)

    @Test
    @Config(qualifiers = "es-rES-w360dp-h640dp-xxhdpi")
    fun cromoSinFoto() = card(noPhoto)

    private companion object {
        const val SAVED = "Cromo guardado en la galería"
        const val SAVE_ERROR = "No se pudo guardar. Reinténtalo"
        const val COPIED = "Enlace copiado"
    }
}
