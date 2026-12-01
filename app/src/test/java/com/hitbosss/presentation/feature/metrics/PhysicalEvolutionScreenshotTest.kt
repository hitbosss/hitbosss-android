package com.hitbosss.presentation.feature.metrics

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.hitbosss.core.network.UiError
import com.hitbosss.domain.model.MeasureSystem
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.HbWindow
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate
import java.time.ZoneOffset

/**
 * «Evolución de peso» (Metricas/Fisico/Flujo 10 · F2–F4, marcos de 390 × 844) con los insets del Figma Android (barra
 * de estado de 40, gestos de 16), en claro y en oscuro: Mes «Junio 2026» (10.2), 6 meses «Enero – junio 2026» (10.3) y
 * Año «2026» (10.4). Sin dibujo (B6): 6 meses que cruzan de año, Semana, período sin registros, grasa, cargando y sin conexión.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PhysicalEvolutionScreenshotTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val today = LocalDate.of(2026, 6, 30)

    private fun day(m: Int, d: Int) = LocalDate.of(2026, m, d)

    /** Los registros del Figma (30, 25, 20, 15 y 10 de junio, con sus deltas) y algunos de antes. */
    private val readings = listOf(
        day(1, 12) to 74.2, day(2, 9) to 73.8, day(3, 16) to 73.1, day(4, 20) to 72.9, day(5, 18) to 72.8,
        day(5, 28) to 72.6, day(6, 1) to 72.4, day(6, 5) to 72.1, day(6, 10) to 71.4, day(6, 15) to 71.0,
        day(6, 20) to 70.8, day(6, 25) to 70.6, day(6, 30) to 70.4,
    ).mapIndexed { i, (date, value) ->
        EvolutionReading(i + 1L, value, date.atTime(9, 0).toEpochSecond(ZoneOffset.UTC), date)
    }

    private fun state(
        range: EvolutionRange,
        metric: GoalMetric = GoalMetric.Weight,
        list: List<EvolutionReading> = readings,
        goal: Double? = 75.0,
        period: EvolutionPeriod = EvolutionPeriod.containing(range, today),
    ) = PhysicalEvolutionUiState(
        metric = metric,
        range = range,
        period = period,
        content = EvolutionContent.Loaded(
            system = MeasureSystem.Metric,
            readings = list,
            goal = goal,
            summary = Evolution.summary(list, period, TrendRule.physical(metric, goal)),
            canGoBack = list.any { it.date.isBefore(period.start) },
            canGoForward = period.end.isBefore(today),
        ),
    )

    private fun capture(state: PhysicalEvolutionUiState) {
        compose.runOnUiThread { WindowCompat.setDecorFitsSystemWindows(compose.activity.window, false) }
        compose.setContent { HbTheme { HbWindow { PhysicalEvolutionScreen(state = state, onAction = {}) } } }
        compose.runOnUiThread {
            val decor = compose.activity.window.decorView
            val density = decor.resources.displayMetrics.density
            val insets = WindowInsetsCompat.Builder()
                .setInsets(WindowInsetsCompat.Type.statusBars(), Insets.of(0, (40 * density).toInt(), 0, 0))
                .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, 0, (16 * density).toInt()))
                .build()
            ViewCompat.dispatchApplyWindowInsets(decor, insets)
        }
        compose.mainClock.advanceTimeBy(1_000)
        compose.waitForIdle()
        compose.onRoot().captureRoboImage()
    }

    // Flujo 10 · Ver más detalles

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun mes() = capture(state(EvolutionRange.Month))

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun mesOscuro() = capture(state(EvolutionRange.Month))

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun seisMeses() = capture(state(EvolutionRange.HalfYear))

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun seisMesesOscuro() = capture(state(EvolutionRange.HalfYear))

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun anio() = capture(state(EvolutionRange.Year))

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun anioOscuro() = capture(state(EvolutionRange.Year))

    // Sin dibujo (B6)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun seisMesesCruzaAnio() = capture(
        state(EvolutionRange.HalfYear, period = EvolutionPeriod.containing(EvolutionRange.HalfYear, LocalDate.of(2026, 3, 15))),
    )

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun semana() = capture(state(EvolutionRange.Week))

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun periodoSinRegistros() =
        capture(state(EvolutionRange.Month, period = EvolutionPeriod.containing(EvolutionRange.Month, today).shift(-12)))

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun periodoSinRegistrosOscuro() =
        capture(state(EvolutionRange.Month, period = EvolutionPeriod.containing(EvolutionRange.Month, today).shift(-12)))

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun grasaSinObjetivo() = capture(
        state(
            EvolutionRange.Month,
            metric = GoalMetric.Fat,
            list = readings.map { it.copy(value = it.value / 4) },
            goal = null,
        ),
    )

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun cargando() = capture(
        PhysicalEvolutionUiState(GoalMetric.Weight, EvolutionRange.Month, EvolutionPeriod.containing(EvolutionRange.Month, today)),
    )

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun sinConexion() = capture(
        PhysicalEvolutionUiState(
            GoalMetric.Weight,
            EvolutionRange.Month,
            EvolutionPeriod.containing(EvolutionRange.Month, today),
            EvolutionContent.Error(UiError("Sin conexión", "Sin red", offline = true)),
        ),
    )
}
