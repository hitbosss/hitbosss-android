package com.hitbosss.presentation.feature.metrics

import androidx.activity.ComponentActivity
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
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
import com.github.takahirom.roborazzi.captureScreenRoboImage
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
 * «Añadir registro» desde Estadísticas (Metricas/Fisico/Flujos 07–09, marco de 390 de ancho) en el shell, desplazado
 * hasta «ESTADÍSTICAS», en claro y en oscuro: hoja vacía con la fecha de hoy (07.2, 08.2, 09.2), con el valor escrito y
 * el campo enfocado (07.3, 08.3, 09.3) y el punto nuevo en la gráfica (07.4).
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ProgressRecordsScreenshotTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun june(day: Int) = LocalDate.of(2026, 6, day)

    /** El día de las hojas del Figma: lunes 15 de junio de 2026. */
    private val sheetDay = june(15)

    private fun at(day: LocalDate) = day.atTime(9, 0).toEpochSecond(ZoneOffset.UTC)

    private fun series(vararg values: Pair<LocalDate, Double>) =
        values.mapIndexed { i, (day, value) -> BodyHistoryPoint(i + 1L, value, at(day)) }

    /** Lo de ProgressStatsScreenshotTest (semana del 8 al 14 de junio). */
    private val history = mapOf(
        GoalMetric.Weight to series(
            june(1) to 71.6, june(3) to 71.2, june(5) to 71.1,
            june(8) to 72.6, june(9) to 70.6, june(11) to 70.6, june(12) to 71.0,
        ),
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
        sheet: PhysicalSheet? = null,
        stats: PhysicalStats = PhysicalStats(history, june(12), ZoneOffset.UTC),
    ) = ProgressUiState(
        physical = PhysicalContent.Loaded(data, PhysicalSection.Ready(goals), PhysicalSection.Ready(stats)),
        sheet = sheet,
    )

    private fun capture(state: ProgressUiState, page: Int = 0, screen: Boolean = false, focused: String? = null) {
        // La hoja se abre después de desplazar y colocar el carrusel (con ella abierta, el gesto no llegaría).
        val shown = mutableStateOf(state.copy(sheet = null))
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
        scrollToStats()
        repeat(page) {
            val title = listOf("Evolución de peso", "Evolución de grasa")[it]
            compose.onNodeWithText(title, ignoreCase = true).performTouchInput { swipeLeft() }
            compose.mainClock.advanceTimeBy(2_000)
        }
        if (shown.value != state) {
            shown.value = state
            compose.mainClock.advanceTimeBy(2_000)
        }
        focused?.let {
            compose.onNode(hasSetTextAction() and hasText(it)).performSemanticsAction(SemanticsActions.RequestFocus)
            compose.mainClock.advanceTimeBy(1_000)
        }
        compose.waitForIdle()
        if (screen) captureScreenRoboImage() else compose.onRoot().captureRoboImage()
    }

    /** Desplaza Físico hasta que el título «ESTADÍSTICAS» queda pegado bajo la cabecera (como los marcos 07–09). */
    private fun scrollToStats() {
        val scroller = compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange), useUnmergedTree = true)
        val top = scroller.fetchSemanticsNode().boundsInRoot.top
        val title = compose.onNodeWithText("Estadísticas", ignoreCase = true, useUnmergedTree = true)
            .fetchSemanticsNode().positionInRoot.y
        scroller.performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, title - top) }
        compose.mainClock.advanceTimeBy(1_000)
    }

    private fun sheet(metric: GoalMetric, value: String = "") =
        PhysicalSheet.Record(metric, value, sheetDay, canSave = value.isNotEmpty())

    // Flujo 07 · Añadir un registro de peso

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun hojaRegistroPeso() = capture(state(sheet(GoalMetric.Weight)), screen = true)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun hojaRegistroPesoOscuro() = capture(state(sheet(GoalMetric.Weight)), screen = true)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun hojaRegistroPesoEscrito() = capture(state(sheet(GoalMetric.Weight, "72,4")), screen = true, focused = "72,4")

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun hojaRegistroPesoEscritoOscuro() = capture(state(sheet(GoalMetric.Weight, "72,4")), screen = true, focused = "72,4")

    /** 07.4: el domingo 14 con 72,4 (el punto que añade la hoja). */
    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun puntoNuevo() = capture(state(stats = statsWithNewPoint()))

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun puntoNuevoOscuro() = capture(state(stats = statsWithNewPoint()))

    private fun statsWithNewPoint(): PhysicalStats {
        val weight = history.getValue(GoalMetric.Weight)
        val added = weight + BodyHistoryPoint(weight.size + 1L, 72.4, at(june(14)))
        return PhysicalStats(history + (GoalMetric.Weight to added), june(14), ZoneOffset.UTC)
    }

    // Flujos 08 y 09 · grasa (en %, B21) y músculo

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun hojaRegistroGrasa() = capture(state(sheet(GoalMetric.Fat)), page = 1, screen = true)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun hojaRegistroGrasaEscrito() =
        capture(state(sheet(GoalMetric.Fat, "17,2")), page = 1, screen = true, focused = "17,2")

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun hojaRegistroMusculo() = capture(state(sheet(GoalMetric.Muscle)), page = 2, screen = true)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun hojaRegistroMusculoEscrito() =
        capture(state(sheet(GoalMetric.Muscle, "39,1")), page = 2, screen = true, focused = "39,1")
}
