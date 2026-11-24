package com.hitbosss.presentation.feature.metrics

import androidx.activity.ComponentActivity
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.remember
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.hitbosss.core.network.UiError
import com.hitbosss.domain.model.BodyHistoryPoint
import com.hitbosss.domain.model.MeasureSystem
import com.hitbosss.presentation.designsystem.components.HbMainTab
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
 * Progreso › Físico › Estadísticas (Metricas/Fisico/Flujo 07 · F1 y Flujo 10 · F1, marco de 390 de ancho) en el shell,
 * desplazado hasta «ESTADÍSTICAS» como en el Figma, en claro y en oscuro: Evolución de peso en Semana con la línea de
 * objetivo (07.1/10.1) y las tarjetas de grasa y músculo (08.1, 09.1). Sin dibujo (B6): vista Mes, semana sin datos,
 * cargando, sin conexión y error de la sección.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ProgressStatsScreenshotTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    /** Viernes 12 de junio de 2026: la semana del 8 al 14. */
    private val today = LocalDate.of(2026, 6, 12)

    private fun at(day: LocalDate) = day.atTime(9, 0).toEpochSecond(ZoneOffset.UTC)

    private fun series(vararg values: Pair<LocalDate, Double>) =
        values.mapIndexed { i, (day, value) -> BodyHistoryPoint(i + 1L, value, at(day)) }

    private fun june(day: Int) = LocalDate.of(2026, 6, day)

    /** Lo del Figma: 72,6 · 70,6 · 70,6 · 71 de lunes a viernes (sin el miércoles) y una semana pasada algo más alta. */
    private val history = mapOf(
        GoalMetric.Weight to series(
            june(1) to 71.6, june(3) to 71.2, june(5) to 71.1,
            june(8) to 72.6, june(9) to 70.6, june(11) to 70.6, june(12) to 71.0,
        ),
        // Grasa en masa (con 70 kg: 18,6 % · 18,4 % · 18,1 %).
        GoalMetric.Fat to series(june(2) to 13.16, june(8) to 13.02, june(10) to 12.88, june(12) to 12.67),
        GoalMetric.Muscle to series(june(4) to 38.5, june(9) to 38.7, june(12) to 38.9),
    )

    private val data = PhysicalData(MeasureSystem.Metric, height = 178.0, weight = 70.0, fatMass = 13.02, muscle = 38.9)

    private val goals = PhysicalGoals(
        mapOf(
            GoalMetric.Weight to ActiveGoal(75.0, reached = false),
            GoalMetric.Fat to ActiveGoal(10.5, reached = false),
            GoalMetric.Muscle to ActiveGoal(42.0, reached = false),
        ),
    )

    private fun state(
        stats: PhysicalSection<PhysicalStats> = PhysicalSection.Ready(PhysicalStats(history, today, ZoneOffset.UTC)),
        ranges: Map<GoalMetric, EvolutionRange> = emptyMap(),
    ) = ProgressUiState(
        physical = PhysicalContent.Loaded(data, PhysicalSection.Ready(goals), stats),
        statsRanges = ranges,
    )

    private fun capture(state: ProgressUiState, page: Int = 0) {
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
                        ProgressScreen(state = state, onAction = {})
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
        scrollToStats()
        repeat(page) {
            val title = listOf("Evolución de peso", "Evolución de grasa")[it]
            compose.onNodeWithText(title, ignoreCase = true).performTouchInput { swipeLeft() }
            compose.mainClock.advanceTimeBy(2_000)
        }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage()
    }

    /**
     * Desplaza Físico hasta que el título «ESTADÍSTICAS» queda pegado bajo la cabecera (como los marcos 07 y 10). El
     * título empieza fuera de la vista: su posición sin recortar (`boundsInRoot` se recorta a la vista y daría 0).
     */
    private fun scrollToStats() {
        val scroller = compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange), useUnmergedTree = true)
        val top = scroller.fetchSemanticsNode().boundsInRoot.top
        val title = compose.onNodeWithText("Estadísticas", ignoreCase = true, useUnmergedTree = true)
            .fetchSemanticsNode().positionInRoot.y
        scroller.performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, title - top) }
        compose.mainClock.advanceTimeBy(1_000)
    }

    // Flujos 07–10 · Estadísticas

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun evolucionPeso() = capture(state())

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun evolucionPesoOscuro() = capture(state())

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun evolucionGrasa() = capture(state(), page = 1)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun evolucionGrasaOscuro() = capture(state(), page = 1)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun evolucionMusculo() = capture(state(), page = 2)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun evolucionMusculoOscuro() = capture(state(), page = 2)

    // Sin dibujo (B6)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun evolucionPesoMes() = capture(state(ranges = mapOf(GoalMetric.Weight to EvolutionRange.Month)))

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun evolucionPesoMesOscuro() = capture(state(ranges = mapOf(GoalMetric.Weight to EvolutionRange.Month)))

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun evolucionSinDatos() = capture(state(PhysicalSection.Ready(PhysicalStats(emptyMap(), today, ZoneOffset.UTC))))

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun estadisticasCargando() = capture(state(PhysicalSection.Loading))

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun estadisticasSinConexion() = capture(state(PhysicalSection.Error(UiError("Sin conexión", "Sin red", offline = true))))

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun estadisticasSinConexionOscuro() =
        capture(state(PhysicalSection.Error(UiError("Sin conexión", "Sin red", offline = true))))

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun estadisticasError() =
        capture(state(PhysicalSection.Error(UiError("Algo ha fallado", "Inténtalo de nuevo en unos segundos."))))
}
