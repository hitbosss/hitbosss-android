package com.hitbosss.presentation.feature.metrics

import androidx.activity.ComponentActivity
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.remember
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import com.hitbosss.core.network.UiError
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.MeasureSystem
import com.hitbosss.domain.model.StrengthStats
import com.hitbosss.domain.model.WeightUnit
import com.hitbosss.presentation.designsystem.components.HbMainTab
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.HbWindow
import com.hitbosss.presentation.navigation.MainScaffold
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Progreso › Fuerza (Metricas/Fuerza/Flujo 15 y 16, marcos de 390 de ancho) dentro de Progreso, en el shell con la barra
 * y los insets del Figma Android, en claro y en oscuro, con los datos del Figma (Press de banca: objetivo 125/135, 30 kg,
 * 0,25 kg/mes, +23 kg, 8 %, rival a 2 kg; la semana de 120 a 125): 15.1 (arriba y la pantalla entera en un lienzo alto,
 * para comparar las zonas desplazadas de F16 y F17), 15.2 (hoja «Elige el ejercicio»), 15.3 (vacío), 15.4 (cargando) y
 * 16.1 (las cinco hojas «i»). Sin dibujo (B6): sin conexión, error, secciones en error, sin objetivo, objetivo
 * alcanzado, #1, sin Hit, Mes e imperial.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class StrengthScreenshotTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val bench = StrengthUiState(exercise = ExerciseId.BenchPress, content = StrengthFixtures.loaded())
    private val error = UiError(title = "Algo ha fallado", message = "Inténtalo de nuevo en unos segundos.")

    private fun capture(state: StrengthUiState, sheet: Boolean = false) {
        compose.runOnUiThread { WindowCompat.setDecorFitsSystemWindows(compose.activity.window, false) }
        compose.setContent {
            HbTheme {
                HbWindow {
                    MainScaffold(
                        selectedTab = HbMainTab.Progress,
                        onSelectTab = {},
                        showUploadHit = false,
                        onUploadHit = {},
                        toastHostState = remember { SnackbarHostState() },
                    ) {
                        ProgressScreen(state = ProgressUiState(tab = ProgressTab.Strength), onAction = {}) { tabs ->
                            StrengthScreen(state = state, onAction = {}, tabs = tabs)
                        }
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
        if (sheet) captureScreenRoboImage() else compose.onRoot().captureRoboImage()
    }

    // Flujo 15 · Cambiar de ejercicio

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun principal() = capture(bench)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun principalOscuro() = capture(bench)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h2000dp-xxhdpi")
    fun principalEntera() = capture(bench)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h2000dp-night-xxhdpi")
    fun principalEnteraOscuro() = capture(bench)

    // Letra del sistema al 130 % (F9.2): nada cortado.

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi", fontScale = 1.3f)
    fun principal130() = capture(bench)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h2600dp-xxhdpi", fontScale = 1.3f)
    fun principalEntera130() = capture(bench)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun hojaEjercicio() = capture(bench.copy(exerciseSheet = true), sheet = true)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun hojaEjercicioOscuro() = capture(bench.copy(exerciseSheet = true), sheet = true)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun vacio() = capture(bench.copy(content = StrengthFixtures.loaded(marks = emptyList())))

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun vacioOscuro() = capture(bench.copy(content = StrengthFixtures.loaded(marks = emptyList())))

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun cargando() = capture(bench.copy(content = StrengthContent.Loading))

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun cargandoOscuro() = capture(bench.copy(content = StrengthContent.Loading))

    // Flujo 16 · Información de cada módulo

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun infoMejora() = capture(bench.copy(info = StrengthInfo.Improvement), sheet = true)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun infoMejoraOscuro() = capture(bench.copy(info = StrengthInfo.Improvement), sheet = true)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun infoRitmo() = capture(bench.copy(info = StrengthInfo.Rate), sheet = true)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun infoVentaja() = capture(bench.copy(info = StrengthInfo.Advantage), sheet = true)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun infoRanking() = capture(bench.copy(info = StrengthInfo.Ranking), sheet = true)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun infoRival() = capture(bench.copy(info = StrengthInfo.Rival), sheet = true)

    // Sin dibujo (B6)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun sinConexion() = capture(bench.copy(content = StrengthContent.Error(error.copy(offline = true))))

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun sinConexionOscuro() = capture(bench.copy(content = StrengthContent.Error(error.copy(offline = true))))

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun error() = capture(bench.copy(content = StrengthContent.Error(error)))

    @Test
    @Config(qualifiers = "es-rES-w390dp-h2000dp-xxhdpi")
    fun seccionesEnError() = capture(
        bench.copy(
            content = StrengthFixtures.loaded(
                goal = PhysicalSection.Error(error.copy(offline = true)),
                stats = PhysicalSection.Error(error),
                ranking = PhysicalSection.Loading,
            ),
        ),
    )

    @Test
    @Config(qualifiers = "es-rES-w390dp-h2000dp-night-xxhdpi")
    fun seccionesEnErrorOscuro() = capture(
        bench.copy(
            content = StrengthFixtures.loaded(
                goal = PhysicalSection.Error(error.copy(offline = true)),
                stats = PhysicalSection.Error(error),
                ranking = PhysicalSection.Loading,
            ),
        ),
    )

    /** Sin objetivo, sin datos competitivos aún (menos de 2 marcas: «—») y sin Hit (sin top % ni rival). */
    @Test
    @Config(qualifiers = "es-rES-w390dp-h2000dp-xxhdpi")
    fun sinObjetivoNiHit() = capture(
        bench.copy(
            content = StrengthFixtures.loaded(
                goal = PhysicalSection.Ready(null),
                stats = PhysicalSection.Ready(StrengthStats(null, null, null, null)),
                ranking = PhysicalSection.Ready(StrengthRanking(null, 300, null)),
            ),
        ),
    )

    /** Objetivo alcanzado, #1 (sin rival), ventaja negativa y la tarjeta en Mes. */
    @Test
    @Config(qualifiers = "es-rES-w390dp-h2000dp-xxhdpi")
    fun numeroUnoMes() = capture(
        bench.copy(
            range = StrengthRange.Month,
            content = StrengthFixtures.loaded(
                goal = PhysicalSection.Ready(StrengthFixtures.goal.copy(targetValue = 120.0, reached = true)),
                stats = PhysicalSection.Ready(StrengthStats(30.25, 1.5, -4.5, 100.0)),
                ranking = PhysicalSection.Ready(StrengthRanking(StrengthFixtures.row(1, "MARCOS_VIDAL", 125.0), 1, null)),
            ),
        ),
    )

    @Test
    @Config(qualifiers = "es-rES-w390dp-h2000dp-xxhdpi")
    fun imperial() = capture(
        bench.copy(
            content = StrengthFixtures.loaded(
                system = MeasureSystem.Imperial,
                marks = StrengthFixtures.marks.map { it.copy(weightKg = it.weightKg * 2.2) },
                goal = PhysicalSection.Ready(StrengthFixtures.goal.copy(targetValue = 297.62, currentValue = 275.58)),
                ranking = PhysicalSection.Ready(
                    StrengthRanking(
                        StrengthFixtures.row(23, "MARCOS_VIDAL", 275.58, unit = WeightUnit.Lbs),
                        300,
                        StrengthFixtures.row(22, "LASER", 279.99, country = "GB", unit = WeightUnit.Lbs),
                    ),
                ),
            ),
        ),
    )
}
