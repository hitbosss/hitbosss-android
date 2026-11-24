package com.hitbosss.presentation.feature.profile

import androidx.activity.ComponentActivity
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.remember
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
import com.hitbosss.core.network.UiError
import com.hitbosss.presentation.designsystem.HbTestImages
import com.hitbosss.presentation.designsystem.components.HbMainTab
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
 * Mi ficha (Perfil/Flujo 01 y 04, marco x520 de 390 de ancho) en el shell con la barra (Perfil seleccionado), con los
 * insets del Figma Android (barra de estado de 40 y zona de gestos de 16), en claro y en oscuro, con los datos del Figma
 * sin StreetHIT (B3; totales con la regla de Official, B34): 01.1 Resumen en KG, 01.2 en HP, 04.1 (el mismo punto de
 * partida, para tocar el engranaje), la ficha entera en un lienzo alto (el marco del Figma mide 1.510 sin la barra) y
 * los estados sin dibujo (B6, Q6): cargando, error, sin marcas y el perfil de otro competidor hasta F6.3. La foto es la
 * sintética de los tests.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ProfileScreenshotTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Before
    fun setUpCoil() = Coil.setImageLoader(hbTestImageLoader(ApplicationProvider.getApplicationContext()))

    @After
    fun resetCoil() = Coil.reset()

    private val user = ProfileFixtures.user().let { it.copy(ref = it.ref.copy(profilePic = HbTestImages.PHOTO)) }
    private val loaded = ProfileUiState(content = ProfileContent.Loaded(ProfileFixtures.data(user)))
    private val error = UiError(title = "Algo ha fallado", message = "Inténtalo de nuevo en unos segundos.")

    private fun capture(state: ProfileUiState) {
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
                        ProfileScreen(state = state, onAction = {})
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
        compose.onRoot().captureRoboImage()
    }

    // 01.1

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun resumenKg() = capture(loaded)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun resumenKgOscuro() = capture(loaded)

    /** La ficha entera: el marco PRF-01.1 mide 1.510 hasta la barra; con ella, 1.600. */
    @Test
    @Config(qualifiers = "es-rES-w390dp-h1600dp-xxhdpi")
    fun resumenKgEntera() = capture(loaded)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h1600dp-night-xxhdpi")
    fun resumenKgEnteraOscuro() = capture(loaded)

    // 01.2

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun resumenHp() = capture(loaded.copy(statsMode = ProfileStatsMode.HitPoints))

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun resumenHpOscuro() = capture(loaded.copy(statsMode = ProfileStatsMode.HitPoints))

    // 04.1 (el punto de partida de Ir a Ajustes: la misma ficha)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun irAAjustes() = capture(loaded)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun irAAjustesOscuro() = capture(loaded)

    // Sin dibujo (B6, Q6)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun cargando() = capture(ProfileUiState())

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun cargandoOscuro() = capture(ProfileUiState())

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun error() = capture(ProfileUiState(content = ProfileContent.Error(error)))

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun errorOscuro() = capture(ProfileUiState(content = ProfileContent.Error(error)))

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun sinConexion() = capture(ProfileUiState(content = ProfileContent.Error(error.copy(offline = true))))

    private val newUser = ProfileFixtures.user(bests = emptyList()).let {
        it.copy(ref = it.ref.copy(countryCode = null), height = null, socialNetworks = emptyList())
    }
    private val empty = ProfileUiState(content = ProfileContent.Loaded(ProfileFixtures.data(newUser, positions = emptyMap())))

    @Test
    @Config(qualifiers = "es-rES-w390dp-h1600dp-xxhdpi")
    fun sinMarcas() = capture(empty)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h1600dp-night-xxhdpi")
    fun sinMarcasOscuro() = capture(empty)

    private val other = ProfileUiState(
        ownRoute = false,
        content = ProfileContent.Loaded(ProfileFixtures.data(ProfileFixtures.user(isOwn = false), positions = emptyMap())),
    )

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun perfilDeOtro() = capture(other)
}
