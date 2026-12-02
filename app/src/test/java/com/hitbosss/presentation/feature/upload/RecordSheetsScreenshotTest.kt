package com.hitbosss.presentation.feature.upload

import androidx.activity.ComponentActivity
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.hitbosss.domain.model.Gender
import com.hitbosss.domain.model.Level
import com.hitbosss.domain.model.Sport
import com.hitbosss.domain.model.UserBest
import com.hitbosss.domain.model.UserRef
import com.hitbosss.domain.model.UserSummary
import com.hitbosss.domain.model.Weight
import com.hitbosss.domain.model.WeightUnit
import com.hitbosss.presentation.designsystem.components.HbToastType
import com.hitbosss.presentation.designsystem.components.showHbToast
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.HbWindow
import com.hitbosss.presentation.feature.metrics.StrengthRecordEditing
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
 * Registros desde Subir Hit (Ranking/Flujos 11–13, marcos de 390 × 844) sobre Subir Hit en el shell sin barra, con los
 * insets del Figma Android, en claro y oscuro, con los datos del Figma (sentadilla 160 + 20 = 180 kg, 30 jun 2026,
 * marca previa 172,5): 11.1 «Registro guardado» (y las otras etiquetas, P30, y sin «Editar» si no hay id, B19), 12.1
 * «Editar registro» (discos y barra, como Evolución, F15.52) y su error, y 12.2 Subir Hit con el Toast «Registro
 * actualizado». 13.1 es Subir Hit tal cual (`UploadHitScreenshotTest.uploadLight`). El selector de fecha no se captura:
 * Robolectric compone su ventana debajo de la de la hoja (se revisa en el emulador).
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class RecordSheetsScreenshotTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun setScreen(initial: UploadHitUiState, toast: String? = null) {
        compose.runOnUiThread { WindowCompat.setDecorFitsSystemWindows(compose.activity.window, false) }
        compose.setContent {
            var state by remember { mutableStateOf(initial) }
            val toasts = remember { SnackbarHostState() }
            if (toast != null) LaunchedEffect(Unit) { toasts.showHbToast(HbToastType.Success, toast) }
            HbTheme {
                HbWindow {
                    MainScaffold(
                        selectedTab = null,
                        onSelectTab = {},
                        showUploadHit = false,
                        onUploadHit = {},
                        toastHostState = toasts,
                    ) {
                        UploadHitScreen(
                            state = state,
                            onAction = { action -> state = state.reduce(action) },
                            onClose = {},
                            onHowToRecord = {},
                            onPendingHits = {},
                        )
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
        compose.waitForIdle()
    }

    private fun capture(sheet: Boolean = true) {
        compose.mainClock.advanceTimeBy(1_000)
        compose.waitForIdle()
        if (sheet) captureScreenRoboImage() else compose.onRoot().captureRoboImage()
    }

    // 11.1

    @Test @Config(qualifiers = LIGHT)
    fun savedLight() { setScreen(figma(UploadHitSheet.RecordSaved)); capture() }

    @Test @Config(qualifiers = DARK)
    fun savedDark() { setScreen(figma(UploadHitSheet.RecordSaved)); capture() }

    @Test @Config(qualifiers = LIGHT)
    fun savedEqualLight() { setScreen(figma(UploadHitSheet.RecordSaved, mark = RecordMark.Equal)); capture() }

    @Test @Config(qualifiers = LIGHT)
    fun savedFirstLight() { setScreen(figma(UploadHitSheet.RecordSaved, mark = RecordMark.First)); capture() }

    @Test @Config(qualifiers = LIGHT)
    fun savedNoIdLight() { setScreen(figma(UploadHitSheet.RecordSaved, trainingId = null, mark = null)); capture() }

    // 12.1

    @Test @Config(qualifiers = LIGHT)
    fun editLight() { setScreen(figma(UploadHitSheet.EditRecord)); capture() }

    @Test @Config(qualifiers = DARK)
    fun editDark() { setScreen(figma(UploadHitSheet.EditRecord)); capture() }

    // F15.17 (sin Figma): total por encima del tope, Discos en error y «Guardar cambios» desactivado.

    @Test @Config(qualifiers = LIGHT)
    fun editOverMaxLight() { setScreen(figma(UploadHitSheet.EditRecord, editPlates = "5600")); capture() }

    @Test @Config(qualifiers = DARK)
    fun editOverMaxDark() { setScreen(figma(UploadHitSheet.EditRecord, editPlates = "5600")); capture() }

    @Test @Config(qualifiers = LIGHT)
    fun editErrorLight() {
        setScreen(figma(UploadHitSheet.EditRecord, editError = "Sin conexión. Revisa tu conexión a internet."))
        capture()
    }

    // 12.2

    @Test @Config(qualifiers = LIGHT)
    fun updatedToastLight() { setScreen(figma(null), toast = "Registro actualizado"); capture(sheet = false) }

    @Test @Config(qualifiers = DARK)
    fun updatedToastDark() { setScreen(figma(null), toast = "Registro actualizado"); capture(sheet = false) }

    private companion object {
        const val LIGHT = "es-rES-w390dp-h844dp-xxhdpi"
        const val DARK = "es-rES-w390dp-h844dp-night-xxhdpi"

        private val kg = WeightUnit.Kg
        private val JUNE_30: LocalDate = LocalDate.of(2026, 6, 30)

        /** El ejemplo del Figma: sentadilla 160 + 20 = 180 kg guardado el 30 jun 2026, +7,5 sobre 172,5. */
        fun figma(
            sheet: UploadHitSheet?,
            mark: RecordMark? = RecordMark.NewBest(Weight(7.5, kg)),
            trainingId: Long? = 31,
            editError: String? = null,
            editPlates: String = "160",
        ): UploadHitUiState {
            val record = SavedRecord(
                exercise = ExerciseId.Squat,
                plates = Weight(160.0, kg),
                bar = Weight(20.0, kg),
                total = Weight(180.0, kg),
                performedAt = JUNE_30.atTime(10, 30).atZone(ZoneId.systemDefault()).toEpochSecond(),
                trainingId = trainingId,
                mark = mark,
            )
            return UploadHitUiState(
                exercise = ExerciseId.Squat,
                unit = kg,
                plates = "160",
                bar = "20",
                user = UserSummary(
                    ref = UserRef("u-marcos", "marcos_vidal", null, "ES"),
                    gender = Gender.Male,
                    weight = Weight(82.3, kg),
                    age = 27,
                    bests = listOf(UserBest(Sport.Powerlifting, ExerciseId.Squat, 812, Weight(172.5, kg), 101.4, 9, Level.Elite, Level.Advanced)),
                    isOwn = true,
                ),
                pendingCount = 2,
                sheet = sheet,
                savedRecord = record.takeIf { sheet != null },
                recordEdit = StrengthRecordEditing.open(record, Locale.forLanguageTag("es-ES"))
                    ?.let { it.copy(form = it.form.copy(plates = editPlates), error = editError) }
                    ?.takeIf { sheet == UploadHitSheet.EditRecord },
            )
        }
    }
}
