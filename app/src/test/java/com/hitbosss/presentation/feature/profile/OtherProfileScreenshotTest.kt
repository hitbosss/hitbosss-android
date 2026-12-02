package com.hitbosss.presentation.feature.profile

import androidx.activity.ComponentActivity
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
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
import com.github.takahirom.roborazzi.captureScreenRoboImage
import com.hitbosss.core.network.UiError
import com.hitbosss.domain.model.Height
import com.hitbosss.domain.model.HeightUnit
import com.hitbosss.domain.model.ReportReason
import com.hitbosss.domain.model.UserRef
import com.hitbosss.domain.model.Weight
import com.hitbosss.domain.model.WeightUnit
import com.hitbosss.presentation.designsystem.HbTestImages
import com.hitbosss.presentation.designsystem.components.HbMainTab
import com.hitbosss.presentation.designsystem.components.HbToastType
import com.hitbosss.presentation.designsystem.components.showHbToast
import com.hitbosss.presentation.designsystem.hbTestImageLoader
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.HbWindow
import com.hitbosss.presentation.feature.report.ReportFormState
import com.hitbosss.presentation.navigation.MainScaffold
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Perfil de otro competidor (Perfil/Flujos 06–09, marcos de 390 de ancho) apilado en la pestaña Ranking (la barra con
 * Ranking seleccionado, como el Figma), con los insets del Figma Android, en claro y en oscuro: 06.1 sin cara a cara
 * (B4), 06.3 sin Hits, 06.4 error con la cabecera del origen (H13), 07.1 Progreso en tercera persona, 08.1 el visor de
 * la foto, 09.1 Opciones, 09.2 Denunciar (con «Contenido inapropiado», como el Figma), 09.3 Denuncia enviada (Toast),
 * 09.4 Compartir (y Enlace copiado) y «ya no existe» (sin dibujo, Q30). Datos del Figma («jorge_ruiz», 88,6 kg, 1,78 m,
 * 31 años) con las marcas de los tests sin StreetHIT; la foto es la sintética de los tests.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class OtherProfileScreenshotTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Before
    fun setUpCoil() = Coil.setImageLoader(hbTestImageLoader(ApplicationProvider.getApplicationContext()))

    @After
    fun resetCoil() = Coil.reset()

    private val jorgeRef = UserRef("uid-jorge", "jorge_ruiz", HbTestImages.PHOTO, "ES")
    private val jorge = ProfileFixtures.user(isOwn = false, id = "uid-jorge").copy(
        ref = jorgeRef,
        weight = Weight(88.6, WeightUnit.Kg),
        height = Height(178, HeightUnit.Cm),
        age = 31,
    )
    private val other = ProfileUiState(
        ownRoute = false,
        origin = ProfileOrigin.Ranking,
        preview = jorgeRef,
        content = ProfileContent.Loaded(ProfileFixtures.data(jorge)),
    )

    private fun capture(state: ProfileUiState, screen: Boolean = false, toast: String? = null) {
        compose.runOnUiThread { WindowCompat.setDecorFitsSystemWindows(compose.activity.window, false) }
        compose.setContent {
            HbTheme {
                HbWindow {
                    val toasts = remember { SnackbarHostState() }
                    if (toast != null) LaunchedEffect(Unit) { toasts.showHbToast(HbToastType.Success, toast) }
                    // Lo que pinta `AppShell` en `Routes.UserProfile` apilada en Ranking: su barra, sin FAB (AppShellTest).
                    MainScaffold(
                        selectedTab = HbMainTab.Ranking,
                        onSelectTab = {},
                        showUploadHit = false,
                        onUploadHit = {},
                        toastHostState = toasts,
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
        if (screen) captureScreenRoboImage() else compose.onRoot().captureRoboImage()
    }

    // 06.1 (sin cara a cara, B4)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun resumen() = capture(other)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun resumenOscuro() = capture(other)

    // Letra del sistema al 130 % (F9.2): nada cortado.

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi", fontScale = 1.3f)
    fun resumen130() = capture(other)

    // 06.3

    private val noHits = other.copy(content = ProfileContent.Loaded(ProfileFixtures.data(jorge.copy(bests = emptyList(), officialPositions = emptyMap()))))

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun sinHits() = capture(noHits)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun sinHitsOscuro() = capture(noHits)

    // 06.4 (cabecera con lo que trajo el ranking, H13)

    private val error = other.copy(content = ProfileContent.Error(UiError("Algo ha fallado", "Inténtalo de nuevo.")))

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun error() = capture(error)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun errorOscuro() = capture(error)

    // 07.1

    private val progress = other.copy(tab = ProfileTab.Progress, progress = ProgressContent.Loaded(ProfileFixtures.progressItems))

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun progreso() = capture(progress)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun progresoOscuro() = capture(progress)

    /** Otro sin ningún objetivo: la leyenda y la columna Objetivo siguen, con «-» en todas (08.2, .fig del 2026-12-02; entera). */
    private val progressWithoutGoals =
        other.copy(tab = ProfileTab.Progress, progress = ProgressContent.Loaded(ProfileFixtures.progressItemsWithoutGoals))

    @Test
    @Config(qualifiers = "es-rES-w390dp-h1400dp-xxhdpi")
    fun progresoSinObjetivosEntera() = capture(progressWithoutGoals)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h1400dp-night-xxhdpi")
    fun progresoSinObjetivosEnteraOscuro() = capture(progressWithoutGoals)

    /** 08.2 del .fig del 2026-12-02: objetivos públicos (API F6.21) y «-» donde no hay, en tercera persona (entera). */
    @Test
    @Config(qualifiers = "es-rES-w390dp-h1400dp-xxhdpi")
    fun progresoEntera() = capture(progress)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h1400dp-night-xxhdpi")
    fun progresoEnteraOscuro() = capture(progress)

    // 08.1

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun visorFoto() = capture(other.copy(photoOpen = true), screen = true)

    // 09.1

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun opciones() = capture(other.copy(sheet = ProfileSheet.Options), screen = true)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun opcionesOscuro() = capture(other.copy(sheet = ProfileSheet.Options), screen = true)

    // 09.2

    private val report = other.copy(sheet = ProfileSheet.Report, report = ReportFormState(reason = ReportReason.InappropriateContent))

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun denunciar() = capture(report, screen = true)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun denunciarOscuro() = capture(report, screen = true)

    // 09.3

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun denunciaEnviada() = capture(other, toast = "Denuncia enviada. Gracias por avisarnos.")

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun denunciaEnviadaOscuro() = capture(other, toast = "Denuncia enviada. Gracias por avisarnos.")

    // 09.4

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun compartir() = capture(other.copy(sheet = ProfileSheet.Share), screen = true)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun compartirOscuro() = capture(other.copy(sheet = ProfileSheet.Share), screen = true)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun enlaceCopiado() = capture(other.copy(sheet = ProfileSheet.Share, linkCopied = true), screen = true, toast = "Enlace copiado")

    // Sin dibujo (Q30)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun noExiste() = capture(other.copy(content = ProfileContent.NotFound))

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun noExisteOscuro() = capture(other.copy(content = ProfileContent.NotFound))
}
