package com.hitbosss.presentation.feature.metrics

import androidx.activity.ComponentActivity
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performSemanticsAction
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import com.hitbosss.domain.model.MeasureSystem
import com.hitbosss.presentation.designsystem.components.HbToastType
import com.hitbosss.presentation.designsystem.components.showHbToast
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
 * Registros de «Evolución de peso» (Metricas/Fisico/Flujos 11 y 12, marcos de 390 × 844) con los insets del Figma
 * Android, desplazado hasta la lista como en el Figma, en claro y en oscuro: lista (11.1), menú ⋮ (11.2), hoja «Editar
 * registro de peso» (11.3), fila editada con su Toast (11.4), diálogo «¿Eliminar este registro?» (12.3) y fila borrada
 * con su Toast (12.4). Sin dibujo: la hoja de editar grasa (B21, en %).
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PhysicalRecordsScreenshotTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val today = LocalDate.of(2026, 6, 30)

    private fun day(m: Int, d: Int) = LocalDate.of(2026, m, d)

    /** Los registros del Figma (30, 25, 20, 15 y 10 de junio, con sus deltas) y algunos de antes. */
    private fun readings(last: Double? = 70.4) = listOfNotNull(
        day(1, 12) to 74.2, day(2, 9) to 73.8, day(3, 16) to 73.1, day(4, 20) to 72.9, day(5, 18) to 72.8,
        day(5, 28) to 72.6, day(6, 1) to 72.4, day(6, 5) to 72.1, day(6, 10) to 71.4, day(6, 15) to 71.0,
        day(6, 20) to 70.8, day(6, 25) to 70.6, last?.let { day(6, 30) to it },
    ).mapIndexed { i, (date, value) ->
        EvolutionReading(i + 1L, value, date.atTime(9, 0).toEpochSecond(ZoneOffset.UTC), date)
    }

    /** El registro del 30 de junio (70,4 KG). */
    private val june30 = readings().last()

    private fun state(
        list: List<EvolutionReading> = readings(),
        metric: GoalMetric = GoalMetric.Weight,
        menu: Long? = null,
        edit: RecordEdit? = null,
        deletion: EvolutionReading? = null,
    ): PhysicalEvolutionUiState {
        val period = EvolutionPeriod.containing(EvolutionRange.Month, today)
        return PhysicalEvolutionUiState(
            metric = metric,
            range = EvolutionRange.Month,
            period = period,
            content = EvolutionContent.Loaded(
                system = MeasureSystem.Metric,
                readings = list,
                goal = 75.0,
                summary = Evolution.summary(list, period, TrendRule.physical(metric, 75.0)),
                canGoBack = true,
                canGoForward = false,
            ),
            menu = menu,
            edit = edit,
            deletion = deletion,
        )
    }

    /**
     * Pinta [state] en el shell (sin barra: pantalla apilada), lo desplaza hasta el final y, después, abre lo que
     * tenga encima (menú, hoja, diálogo: con ellos abiertos el gesto no llegaría) y el Toast [toast].
     */
    private fun capture(state: PhysicalEvolutionUiState, toast: String? = null, screen: Boolean = false) {
        val shown = mutableStateOf(state.copy(menu = null, edit = null, deletion = null))
        val showToast = mutableStateOf(false)
        compose.runOnUiThread { WindowCompat.setDecorFitsSystemWindows(compose.activity.window, false) }
        compose.setContent {
            HbTheme {
                HbWindow {
                    val toasts = remember { SnackbarHostState() }
                    if (toast != null && showToast.value) {
                        LaunchedEffect(Unit) { toasts.showHbToast(HbToastType.Success, toast) }
                    }
                    MainScaffold(
                        selectedTab = null,
                        onSelectTab = {},
                        showUploadHit = false,
                        onUploadHit = {},
                        toastHostState = toasts,
                    ) {
                        PhysicalEvolutionScreen(state = shown.value, onAction = {})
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
        compose.mainClock.advanceTimeBy(1_000)
        compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange), useUnmergedTree = true)
            .performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, 5_000f) }
        compose.mainClock.advanceTimeBy(1_000)
        if (shown.value != state) {
            shown.value = state
            compose.mainClock.advanceTimeBy(2_000)
        }
        showToast.value = true
        compose.mainClock.advanceTimeBy(1_000)
        compose.waitForIdle()
        if (screen) captureScreenRoboImage() else compose.onRoot().captureRoboImage()
    }

    // Flujo 11 · Editar un registro de peso

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun lista() = capture(state())

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun listaOscuro() = capture(state())

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun menu() = capture(state(menu = june30.id), screen = true)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun menuOscuro() = capture(state(menu = june30.id), screen = true)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun hojaEditar() = capture(state(edit = RecordEdit(june30, "70,4")), screen = true)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun hojaEditarOscuro() = capture(state(edit = RecordEdit(june30, "70,4")), screen = true)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun registroActualizado() = capture(state(readings(last = 70.2)), toast = "Registro actualizado")

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun registroActualizadoOscuro() = capture(state(readings(last = 70.2)), toast = "Registro actualizado")

    // Flujo 12 · Eliminar un registro de peso

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun dialogoEliminar() = capture(state(deletion = june30), screen = true)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun dialogoEliminarOscuro() = capture(state(deletion = june30), screen = true)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun registroEliminado() = capture(state(readings(last = null)), toast = "Registro eliminado")

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun registroEliminadoOscuro() = capture(state(readings(last = null)), toast = "Registro eliminado")

    // Sin dibujo

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun hojaEditarGrasa() = capture(
        state(readings().map { it.copy(value = it.value / 4) }, metric = GoalMetric.Fat, edit = RecordEdit(june30.copy(value = 17.6), "17,6")),
        screen = true,
    )
}
