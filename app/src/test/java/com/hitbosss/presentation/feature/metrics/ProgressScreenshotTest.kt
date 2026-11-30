package com.hitbosss.presentation.feature.metrics

import androidx.activity.ComponentActivity
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import com.hitbosss.R
import com.hitbosss.core.network.UiError
import com.hitbosss.domain.model.MeasureSystem
import com.hitbosss.presentation.designsystem.components.HbMainTab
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
import java.time.LocalDate
import java.time.ZoneOffset

/**
 * Progreso › Físico (Metricas/Fisico/Flujo 01 y 02, marcos de 390 de ancho) en el shell con la barra (Progreso
 * seleccionado) y los insets del Figma Android (barra de estado de 40, gestos de 16), en claro y en oscuro, con los
 * datos del Figma: 01.1 (IMC bajo), 01.2 y 01.3 (hoja de Medidas), 01.4 (IMC saludable), 01.5 (vacío), 01.6 (aviso al
 * fallar el peso), 02.1 (Composición, la 2.ª del carrusel), 02.2 y 02.3 (hoja de Composición) y 02.4 (actualizada).
 * Sin dibujo (B6): cargando, sin conexión, error, imperial, Fuerza seleccionada (su contenido 3.x no se pinta aquí) y la
 * pantalla entera con las cuatro secciones en un lienzo alto.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ProgressScreenshotTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    /** «Hoy» fijo para la tarjeta de Estadísticas, que por defecto toma `LocalDate.now()` (F15.20). */
    private val stats = PhysicalSection.Ready(PhysicalStats(today = LocalDate.of(2026, 11, 25), zone = ZoneOffset.UTC))

    private fun loaded(data: PhysicalData) = ProgressUiState(physical = PhysicalContent.Loaded(data, stats = stats))

    private val measures = loaded(ProgressFixtures.measures)
    private val healthy = loaded(ProgressFixtures.measures.copy(weight = 70.0))
    private val composition = loaded(ProgressFixtures.composition)
    private val compositionUpdated = loaded(ProgressFixtures.composition.copy(fatMass = 81.2 * 0.169, muscle = 39.4))
    private val empty = loaded(PhysicalData(MeasureSystem.Metric))
    private val error = UiError(title = "Algo ha fallado", message = "Inténtalo de nuevo en unos segundos.")

    private fun capture(
        state: ProgressUiState,
        sheet: Boolean = false,
        saveError: Boolean = false,
        secondCard: Boolean = false,
        focused: String? = null,
    ) {
        // La hoja se abre después de colocar el carrusel (con ella abierta, el gesto no llegaría a la pantalla).
        val shown = mutableStateOf(if (secondCard) state.copy(sheet = null) else state)
        compose.runOnUiThread { WindowCompat.setDecorFitsSystemWindows(compose.activity.window, false) }
        compose.setContent {
            HbTheme {
                HbWindow {
                    val toasts = remember { SnackbarHostState() }
                    if (saveError) {
                        val message = stringResource(R.string.metrics_save_weight_error)
                        val retry = stringResource(R.string.ds_empty_retry)
                        LaunchedEffect(Unit) {
                            toasts.showSnackbar(HbToastVisuals(HbToastType.Error, message, retry, duration = SnackbarDuration.Indefinite))
                        }
                    }
                    MainScaffold(
                        selectedTab = HbMainTab.Progress,
                        onSelectTab = {},
                        showUploadHit = false,
                        onUploadHit = {},
                        toastHostState = toasts,
                    ) {
                        ProgressScreen(state = shown.value, onAction = {})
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
        if (secondCard) {
            compose.onNodeWithText("Medidas corporales", ignoreCase = true).performTouchInput { swipeLeft() }
            compose.mainClock.advanceTimeBy(2_000)
            shown.value = state
            compose.mainClock.advanceTimeBy(2_000)
        }
        // El campo que se está escribiendo (MTF-01.3, 02.3), enfocado como en el Figma.
        focused?.let {
            compose.onNode(hasSetTextAction() and hasText(it)).performSemanticsAction(SemanticsActions.RequestFocus)
            compose.mainClock.advanceTimeBy(1_000)
        }
        compose.waitForIdle()
        if (sheet) captureScreenRoboImage() else compose.onRoot().captureRoboImage()
    }

    // Flujo 01 · Actualizar peso

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun medidasImcBajo() = capture(measures)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun medidasImcBajoOscuro() = capture(measures)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun hojaMedidas() = capture(measures.copy(sheet = PhysicalSheet.Measures("178", "51")), sheet = true)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun hojaMedidasOscuro() = capture(measures.copy(sheet = PhysicalSheet.Measures("178", "51")), sheet = true)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun hojaMedidasEscrita() = capture(measures.copy(sheet = PhysicalSheet.Measures("178", "70")), sheet = true, focused = "70")

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun hojaMedidasGuardando() =
        capture(measures.copy(sheet = PhysicalSheet.Measures("178", "70", saving = true)), sheet = true)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun hojaMedidasFueraDeLimites() =
        capture(measures.copy(sheet = PhysicalSheet.Measures("178", "300", canSave = false)), sheet = true)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun medidasImcSaludable() = capture(healthy)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun medidasImcSaludableOscuro() = capture(healthy)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun vacio() = capture(empty)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun vacioOscuro() = capture(empty)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun errorAlGuardarPeso() = capture(measures, saveError = true)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun errorAlGuardarPesoOscuro() = capture(measures, saveError = true)

    // Flujo 02 · Actualizar músculo y grasa

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun composicion() = capture(composition, secondCard = true)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun composicionOscuro() = capture(composition, secondCard = true)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun hojaComposicion() = capture(composition.copy(sheet = PhysicalSheet.Composition("17,8", "38,9")), sheet = true)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun hojaComposicionOscuro() =
        capture(composition.copy(sheet = PhysicalSheet.Composition("17,8", "38,9")), sheet = true)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun hojaComposicionEscrita() =
        capture(
            composition.copy(sheet = PhysicalSheet.Composition("16,9", "39,4")),
            sheet = true,
            secondCard = true,
            focused = "39,4",
        )

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun composicionActualizada() = capture(compositionUpdated, secondCard = true)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun composicionActualizadaOscuro() = capture(compositionUpdated, secondCard = true)

    // Sin dibujo (B6)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun cargando() = capture(ProgressUiState())

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun cargandoOscuro() = capture(ProgressUiState())

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun sinConexion() = capture(ProgressUiState(physical = PhysicalContent.Error(error.copy(offline = true))))

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun sinConexionOscuro() = capture(ProgressUiState(physical = PhysicalContent.Error(error.copy(offline = true))))

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun error() = capture(ProgressUiState(physical = PhysicalContent.Error(error)))

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun imperialSinAltura() = capture(
        loaded(PhysicalData(MeasureSystem.Imperial, height = null, weight = 179.0, fatMass = 31.9, muscle = 85.8)),
    )

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun hojaMedidasImperial() = capture(
        loaded(PhysicalData(MeasureSystem.Imperial, height = 70.0, weight = 179.0))
            .copy(sheet = PhysicalSheet.Measures("70", "179")),
        sheet = true,
    )

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun fuerzaSeleccionada() = capture(measures.copy(tab = ProgressTab.Strength))

    @Test
    @Config(qualifiers = "es-rES-w390dp-h1100dp-xxhdpi")
    fun fisicoEntero() = capture(measures)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h1100dp-night-xxhdpi")
    fun fisicoEnteroOscuro() = capture(measures)

    // Letra del sistema al 130 % (F9.2): nada cortado.

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi", fontScale = 1.3f)
    fun fisico130() = capture(measures)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h1450dp-xxhdpi", fontScale = 1.3f)
    fun fisicoEntero130() = capture(measures)
}
