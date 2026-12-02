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
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.LoadPart
import com.hitbosss.domain.model.LoadType
import com.hitbosss.domain.model.MeasureSystem
import com.hitbosss.domain.model.StrengthMark
import com.hitbosss.domain.model.Weight
import com.hitbosss.domain.model.WeightUnit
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
import java.util.Locale

/**
 * «Evolución · Sentadilla» de Fuerza (Metricas/Fuerza/Flujos 17 y 21–23, marcos de 390 × 844) con los insets del Figma
 * Android, en claro y en oscuro: arriba (17.1), desplazado hasta la lista (21.1), menú ⋯ (21.1), hoja «Registro» con
 * el desglose (21.3), hoja «Editar registro» con discos y barra (22.3), fila editada con su Toast, diálogo «¿Eliminar
 * este registro?» (23.1) y fila borrada con su Toast. Sin dibujo: menú de un Hit (solo «Ver registro»), hoja «Registro»
 * sin desglose conocido, Semana, 6 meses, Año y período sin marcas.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class StrengthRecordsScreenshotTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val zone = ZoneOffset.UTC
    private val today = LocalDate.of(2026, 6, 30)

    private fun day(m: Int, d: Int) = LocalDate.of(2026, m, d)

    /** Los registros de F21 (10–30 jun: 165, 170, 172,5, 175, 180) y los de antes del mes (12 en junio, como F23). */
    private fun marks(last: Double? = 180.0, hitOn15: Boolean = false) = listOfNotNull(
        day(5, 25) to 145.0, day(6, 1) to 150.0, day(6, 3) to 152.5, day(6, 4) to 155.0, day(6, 5) to 157.5,
        day(6, 6) to 160.0, day(6, 7) to 157.5, day(6, 8) to 160.0, day(6, 10) to 165.0, day(6, 15) to 170.0,
        day(6, 20) to 172.5, day(6, 25) to 175.0, last?.let { day(6, 30) to it },
    ).mapIndexed { i, (date, kg) ->
        val hit = hitOn15 && date == day(6, 15)
        StrengthMark(
            weightKg = kg,
            performedAt = date.atTime(9, 0).toEpochSecond(zone),
            isHit = hit,
            trainingId = if (hit) null else i + 1L,
            hitId = if (hit) 99 else null,
            // Registros con barra de 20 y el resto en discos (180 = 160 + 20, como F21).
            load = if (hit) null else listOf(
                LoadPart(LoadType.Bar, Weight(20.0, WeightUnit.Kg)),
                LoadPart(LoadType.Plates, Weight(kg - 20.0, WeightUnit.Kg)),
            ),
        )
    }

    /** Objetivo activo de la pantalla (por encima de todas las marcas: subir es verde). */
    private val GOAL = 185.0

    private fun summaryOf(list: List<StrengthMark>, range: EvolutionRange = EvolutionRange.Month, date: LocalDate = today) =
        StrengthEvolution.summary(list, EvolutionPeriod.containing(range, date), zone, TrendRule.strength(GOAL))

    /** La fila del 30 de junio (180 KG). */
    private val june30: StrengthRecord get() = summaryOf(marks()).records.first()

    private fun state(
        list: List<StrengthMark> = marks(),
        range: EvolutionRange = EvolutionRange.Month,
        date: LocalDate = today,
        menu: String? = null,
        viewing: StrengthRecord? = null,
        editing: StrengthRecordEditing? = null,
        deletion: StrengthRecord? = null,
    ): StrengthEvolutionUiState {
        val summary = summaryOf(list, range, date)
        return StrengthEvolutionUiState(
            exercise = ExerciseId.Squat,
            range = range,
            period = summary.period,
            content = StrengthDetailContent.Loaded(
                system = MeasureSystem.Metric,
                marks = list,
                goal = GOAL,
                summary = summary,
                canGoBack = true,
                canGoForward = false,
            ),
            menu = menu,
            viewing = viewing,
            editing = editing,
            deletion = deletion,
        )
    }

    /** Pinta [state], lo desplaza hasta el final si [scroll] y, después, abre lo que tenga encima y el Toast [toast]. */
    private fun capture(state: StrengthEvolutionUiState, scroll: Boolean = true, toast: String? = null, screen: Boolean = false) {
        val shown = mutableStateOf(state.copy(menu = null, viewing = null, editing = null, deletion = null))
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
                        StrengthEvolutionScreen(state = shown.value, onAction = {})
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
        if (scroll) {
            compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange), useUnmergedTree = true)
                .performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, 5_000f) }
            compose.mainClock.advanceTimeBy(1_000)
        }
        if (shown.value != state) {
            shown.value = state
            compose.mainClock.advanceTimeBy(2_000)
        }
        showToast.value = true
        compose.mainClock.advanceTimeBy(1_000)
        compose.waitForIdle()
        if (screen) captureScreenRoboImage() else compose.onRoot().captureRoboImage()
    }

    // Flujo 17 · Ver más detalles

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun detalle() = capture(state(), scroll = false)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun detalleOscuro() = capture(state(), scroll = false)

    // Flujo 21 · Ver un registro

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun lista() = capture(state())

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun listaOscuro() = capture(state())

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun menu() = capture(state(menu = june30.key), screen = true)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun menuOscuro() = capture(state(menu = june30.key), screen = true)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun hojaRegistro() = capture(state(viewing = june30), screen = true)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun hojaRegistroOscuro() = capture(state(viewing = june30), screen = true)

    // Flujo 22 · Editar un registro

    /** F22: los discos cambiados a 162,5 y el total recalculado a 182,5. */
    private val editing: StrengthRecordEditing
        get() = StrengthRecordEditing
            .open(june30, RecordBreakdown(plates = 160.0, bar = 20.0), ExerciseId.Squat, WeightUnit.Kg, Locale.forLanguageTag("es-ES"))
            .let { it.copy(form = it.form.copy(plates = "162,5")) }

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun hojaEditar() = capture(state(editing = editing), screen = true)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun hojaEditarOscuro() = capture(state(editing = editing), screen = true)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun registroActualizado() = capture(state(marks(last = 182.5)), toast = "Registro actualizado")

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun registroActualizadoOscuro() = capture(state(marks(last = 182.5)), toast = "Registro actualizado")

    // Flujo 23 · Eliminar un registro

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun dialogoEliminar() = capture(state(deletion = june30), screen = true)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun dialogoEliminarOscuro() = capture(state(deletion = june30), screen = true)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun registroEliminado() = capture(state(marks(last = null)), toast = "Registro eliminado")

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun registroEliminadoOscuro() = capture(state(marks(last = null)), toast = "Registro eliminado")

    // Sin dibujo

    /** Hoja «Registro» sin desglose conocido (un Hit, o la lista de registros falló): solo el total. */
    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun hojaRegistroSinDesglose() = capture(state(viewing = june30.copy(mark = june30.mark.copy(load = null))), screen = true)

    /** Menú de una fila Hit: solo «Ver registro» (P18). */
    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun menuHit() = capture(state(marks(hitOn15 = true), menu = "h99"), screen = true)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun semana() = capture(state(range = EvolutionRange.Week, date = day(6, 30)), scroll = false)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun seisMeses() = capture(state(range = EvolutionRange.HalfYear), scroll = false)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun anioOscuro() = capture(state(range = EvolutionRange.Year), scroll = false)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun periodoSinMarcas() = capture(state(range = EvolutionRange.Month, date = day(3, 15)))
}
