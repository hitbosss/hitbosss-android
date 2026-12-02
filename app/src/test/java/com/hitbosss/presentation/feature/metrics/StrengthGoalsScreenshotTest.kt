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
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.Weight
import com.hitbosss.domain.model.WeightUnit
import com.hitbosss.presentation.designsystem.components.HbMainTab
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.HbWindow
import com.hitbosss.presentation.feature.upload.RecordMark
import com.hitbosss.presentation.feature.upload.SavedRecord
import com.hitbosss.presentation.navigation.MainScaffold
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale

/**
 * Objetivos y registros de Progreso › Fuerza (Metricas/Fuerza/Flujos 18–20, marcos de 390 × 844) en el shell, en claro y
 * en oscuro, con los datos del Figma (Press de banca, 125/135): hoja «Objetivo · Press de banca» vacía y con 140 (18.1),
 * objetivo nuevo 125/140 (18.2), historial desplegado (19.1), diálogo «¿Eliminar este objetivo?» y resultado (19.2), hoja
 * «Nuevo registro» vacía y con 160 + 20 en Sentadilla (20.1), «Registro guardado» con «Nueva marca personal · +7,5 KG»
 * (20.2) y «Editar registro» desde ella (22.1, B20).
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class StrengthGoalsScreenshotTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val bench = StrengthUiState(exercise = ExerciseId.BenchPress, content = StrengthFixtures.loaded())
    private val history = bench.copy(goalHistory = GoalHistoryState.Loaded(StrengthFixtures.history))

    private val june15 = LocalDate.of(2026, 6, 15)
    private val june30 = LocalDate.of(2026, 6, 30)

    private fun form(exercise: ExerciseId = ExerciseId.BenchPress, plates: String = "", date: LocalDate = june15) =
        NewRecordForm(exercise = exercise, unit = WeightUnit.Kg, plates = plates, bar = "20", date = date)

    private val saved = SavedRecord(
        exercise = ExerciseId.Squat,
        plates = Weight(160.0, WeightUnit.Kg),
        bar = Weight(20.0, WeightUnit.Kg),
        total = Weight(180.0, WeightUnit.Kg),
        performedAt = june30.atTime(12, 0).atZone(ZoneId.systemDefault()).toEpochSecond(),
        trainingId = 77,
        mark = RecordMark.NewBest(Weight(7.5, WeightUnit.Kg)),
    )

    /** «Editar» del registro guardado (MTS-22.1 desde 20.2, F15.52): discos cambiados a 162,5 (182,5 en total). */
    private val savedEditing: StrengthRecordEditing
        get() = StrengthRecordEditing.open(saved, Locale.forLanguageTag("es-ES"))!!
            .let { it.copy(form = it.form.copy(plates = "162,5")) }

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

    // Flujo 18 · Añadir un objetivo de fuerza

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun hojaObjetivo() = capture(bench.copy(sheet = StrengthSheet.Goal()), sheet = true)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun hojaObjetivoOscuro() = capture(bench.copy(sheet = StrengthSheet.Goal()), sheet = true)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun hojaObjetivoEscrita() = capture(bench.copy(sheet = StrengthSheet.Goal("140")), sheet = true)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun objetivoNuevo() = capture(
        bench.copy(content = StrengthFixtures.loaded(goal = PhysicalSection.Ready(StrengthFixtures.goal.copy(targetValue = 140.0)))),
    )

    // Flujo 19 · Eliminar un objetivo de fuerza

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun historial() = capture(history)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun historialOscuro() = capture(history)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun dialogoEliminarObjetivo() = capture(history.copy(goalDeletion = StrengthGoalDeletion(2, active = true)), sheet = true)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun dialogoEliminarObjetivoOscuro() =
        capture(history.copy(goalDeletion = StrengthGoalDeletion(2, active = true)), sheet = true)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun historialTrasBorrar() = capture(bench.copy(goalHistory = GoalHistoryState.Loaded(StrengthFixtures.history.take(1))))

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun historialCargando() = capture(bench.copy(goalHistory = GoalHistoryState.Loading))

    // Flujo 20 · Añadir un registro desde Progreso

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun hojaNuevoRegistro() = capture(bench.copy(sheet = StrengthSheet.NewRecord(form())), sheet = true)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun hojaNuevoRegistroOscuro() = capture(bench.copy(sheet = StrengthSheet.NewRecord(form())), sheet = true)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun hojaNuevoRegistroEscrita() =
        capture(bench.copy(sheet = StrengthSheet.NewRecord(form(ExerciseId.Squat, plates = "160", date = june30))), sheet = true)

    // F15.17 (sin Figma): por encima del tope del Hit, Discos en error y «Guardar registro» desactivado.

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun hojaNuevoRegistroTope() =
        capture(bench.copy(sheet = StrengthSheet.NewRecord(form(ExerciseId.Squat, plates = "5600", date = june30))), sheet = true)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun hojaNuevoRegistroTopeOscuro() =
        capture(bench.copy(sheet = StrengthSheet.NewRecord(form(ExerciseId.Squat, plates = "5600", date = june30))), sheet = true)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun registroGuardado() = capture(bench.copy(sheet = StrengthSheet.Saved(saved)), sheet = true)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun registroGuardadoOscuro() = capture(bench.copy(sheet = StrengthSheet.Saved(saved)), sheet = true)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun hojaEditarGuardado() = capture(bench.copy(sheet = StrengthSheet.Edit(savedEditing)), sheet = true)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun hojaEditarGuardadoOscuro() = capture(bench.copy(sheet = StrengthSheet.Edit(savedEditing)), sheet = true)
}
