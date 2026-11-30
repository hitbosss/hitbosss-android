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
import com.hitbosss.core.network.UiError
import com.hitbosss.domain.model.GoalHistoryEntry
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
 * Progreso › Físico › Objetivos (Metricas/Fisico/Flujos 03–06, marcos de 390 de ancho) en el shell, con la página
 * desplazada hasta «OBJETIVOS» como en el Figma, en claro y en oscuro: 03.1/03.4 (peso 70/75), 04.4 (grasa 18,6/15 %),
 * 05.4 (músculo 38,9/42), las hojas de 03.2/03.3 (y grasa y músculo escritas), 03.5 (sin objetivos), 06.2 (historial
 * desplegado), 06.3 (diálogo) y 06.4 (sin la fila borrada). Sin dibujo (B6): historial cargando, objetivo alcanzado.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ProgressGoalsScreenshotTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    /** Lo del Figma: 70 kg, 18,6 % de grasa (13,02 kg) y 38,9 kg de músculo. */
    private val data = PhysicalData(MeasureSystem.Metric, height = 178.0, weight = 70.0, fatMass = 13.02, muscle = 38.9)

    private val active = mapOf(
        GoalMetric.Weight to ActiveGoal(75.0, reached = false),
        GoalMetric.Fat to ActiveGoal(10.5, reached = false),
        GoalMetric.Muscle to ActiveGoal(42.0, reached = false),
    )

    /**
     * «Hoy» fijo para la tarjeta de Estadísticas (debajo de Objetivos), que por defecto toma `LocalDate.now()`: las
     * capturas se grabaron con la semana del 23 al 29 de noviembre de 2026.
     */
    private val stats = PhysicalSection.Ready(PhysicalStats(today = LocalDate.of(2026, 11, 25), zone = ZoneOffset.UTC))

    private fun noon(y: Int, m: Int, d: Int) = LocalDate.of(y, m, d).atTime(12, 0).toEpochSecond(ZoneOffset.UTC)

    private val history = listOf(
        GoalHistoryEntry(3, 75.0, noon(2026, 3, 1), null, null),
        GoalHistoryEntry(2, 72.0, noon(2025, 11, 1), noon(2026, 2, 15), true),
        GoalHistoryEntry(1, 70.0, noon(2025, 6, 1), noon(2025, 9, 30), true),
    )

    private fun state(goals: PhysicalGoals = PhysicalGoals(active), sheet: PhysicalSheet? = null) =
        ProgressUiState(physical = PhysicalContent.Loaded(data, PhysicalSection.Ready(goals), stats), sheet = sheet)

    private val expanded = PhysicalGoals(active, mapOf(GoalMetric.Weight to GoalHistoryState.Loaded(history)))

    private fun capture(
        state: ProgressUiState,
        page: Int = 0,
        screen: Boolean = false,
        focused: String? = null,
    ) {
        // La hoja y el diálogo se abren después de desplazar y colocar el carrusel (con ellos abiertos, el gesto no
        // llegaría a la pantalla).
        val shown = mutableStateOf(state.copy(sheet = null, goalDeletion = null))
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
        scrollToGoals()
        repeat(page) {
            val title = listOf("Objetivo de peso", "Objetivo de grasa")[it]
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

    /** Desplaza Físico hasta que el título «OBJETIVOS» queda pegado bajo la cabecera (como los marcos 03–06). */
    private fun scrollToGoals() {
        val scroller = compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange), useUnmergedTree = true)
        val top = scroller.fetchSemanticsNode().boundsInRoot.top
        val title = compose.onNodeWithText("Objetivos", ignoreCase = true, useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot.top
        scroller.performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, title - top) }
        compose.mainClock.advanceTimeBy(1_000)
    }

    // Flujos 03–05 · Añadir un objetivo

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun objetivoPeso() = capture(state())

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun objetivoPesoOscuro() = capture(state())

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun objetivoGrasa() = capture(state(), page = 1)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun objetivoGrasaOscuro() = capture(state(), page = 1)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun objetivoMusculo() = capture(state(), page = 2)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun objetivoMusculoOscuro() = capture(state(), page = 2)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun hojaObjetivoPeso() = capture(state(sheet = PhysicalSheet.Goal(GoalMetric.Weight, "")), screen = true)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun hojaObjetivoPesoOscuro() = capture(state(sheet = PhysicalSheet.Goal(GoalMetric.Weight, "")), screen = true)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun hojaObjetivoPesoEscrita() =
        capture(state(sheet = PhysicalSheet.Goal(GoalMetric.Weight, "75", canSave = true)), screen = true, focused = "75")

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun hojaObjetivoGrasaEscrita() =
        capture(state(sheet = PhysicalSheet.Goal(GoalMetric.Fat, "15", canSave = true)), page = 1, screen = true, focused = "15")

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun hojaObjetivoMusculoEscrita() =
        capture(state(sheet = PhysicalSheet.Goal(GoalMetric.Muscle, "42", canSave = true)), page = 2, screen = true, focused = "42")

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun sinObjetivos() = capture(state(PhysicalGoals()))

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun sinObjetivosOscuro() = capture(state(PhysicalGoals()))

    // Flujo 06 · Eliminar un objetivo

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun historial() = capture(state(expanded))

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun historialOscuro() = capture(state(expanded))

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun dialogoEliminar() =
        capture(state(expanded).copy(goalDeletion = GoalDeletion(GoalMetric.Weight, 3, active = true)), screen = true)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun dialogoEliminarOscuro() =
        capture(state(expanded).copy(goalDeletion = GoalDeletion(GoalMetric.Weight, 3, active = true)), screen = true)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun historialSinBorrado() = capture(
        state(PhysicalGoals(active, mapOf(GoalMetric.Weight to GoalHistoryState.Loaded(history.take(2))))),
    )

    // Sin dibujo (B6)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun historialCargando() =
        capture(state(PhysicalGoals(active, mapOf(GoalMetric.Weight to GoalHistoryState.Loading))))

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun objetivosSinConexion() = capture(
        ProgressUiState(physical = PhysicalContent.Loaded(data, PhysicalSection.Error(UiError("Sin conexión", "Sin red", offline = true)), stats)),
    )

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun objetivosSinConexionOscuro() = capture(
        ProgressUiState(physical = PhysicalContent.Loaded(data, PhysicalSection.Error(UiError("Sin conexión", "Sin red", offline = true)), stats)),
    )

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun objetivosError() = capture(
        ProgressUiState(physical = PhysicalContent.Loaded(data, PhysicalSection.Error(UiError("Algo ha fallado", "Inténtalo de nuevo en unos segundos.")), stats)),
    )

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun objetivosCargando() = capture(ProgressUiState(physical = PhysicalContent.Loaded(data, PhysicalSection.Loading, stats)))

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun objetivoAlcanzado() =
        capture(state(PhysicalGoals(active + (GoalMetric.Weight to ActiveGoal(68.0, reached = true)))))
}
