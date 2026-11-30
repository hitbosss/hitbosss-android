package com.hitbosss.presentation.feature.upload

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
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
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.HbWindow
import com.hitbosss.presentation.navigation.MainScaffold
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Subir Hit (Ranking/Flujo 09 y 10, marcos de 390 × 844) en el shell sin barra, con los insets del Figma Android (barra
 * de estado de 40 y gestos de 16), en claro y oscuro, con los datos del Figma (sentadilla, récord 172,5 kg, 2 Hits sin
 * subir): 09.1, 09.2 (hoja), 10.1–10.5 (foco, escribir y cerrar el teclado: el teclado del sistema no sale en JVM),
 * 10.A1 (discos vacíos), 10.A2 (hoja de ayuda), 14.1 (aviso de pendientes; sin él, aparte), las seis tarjetas C1–C6,
 * libras, el aviso de B40 y el total por encima del tope (F15.17). Las teclas pasan por un reductor mínimo (texto y foco), sin ViewModel.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class UploadHitScreenshotTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun setScreen(initial: UploadHitUiState) {
        compose.runOnUiThread { WindowCompat.setDecorFitsSystemWindows(compose.activity.window, false) }
        compose.setContent {
            var state by remember { mutableStateOf(initial) }
            HbTheme {
                HbWindow {
                    MainScaffold(
                        selectedTab = null,
                        onSelectTab = {},
                        showUploadHit = false,
                        onUploadHit = {},
                        toastHostState = remember { SnackbarHostState() },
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
        settle()
    }

    private fun settle() {
        compose.mainClock.advanceTimeBy(2_000)
        compose.waitForIdle()
    }

    private fun capture(sheet: Boolean = false) {
        settle()
        if (sheet) captureScreenRoboImage() else compose.onRoot().captureRoboImage()
    }

    private fun field(tag: String) = compose.onNode(hasSetTextAction() and hasAnyAncestor(hasTestTag(tag)))

    // 09.1 (+ 14.1: el aviso de Hits pendientes)

    @Test @Config(qualifiers = LIGHT)
    fun uploadLight() { setScreen(figma()); capture() }

    @Test @Config(qualifiers = DARK)
    fun uploadDark() { setScreen(figma()); capture() }

    // Letra del sistema al 130 % (F9.2): nada cortado.

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi", fontScale = 1.3f)
    fun upload130() { setScreen(figma()); capture() }

    // Pantallas más anchas que el marco (411 y 448 dp): la foto de «Peso total» llega al borde derecho.

    @Test @Config(qualifiers = "es-rES-w411dp-h891dp-xxhdpi")
    fun upload411Light() { setScreen(figma()); capture() }

    @Test @Config(qualifiers = "es-rES-w448dp-h998dp-xxhdpi")
    fun upload448Light() { setScreen(figma()); capture() }

    @Test @Config(qualifiers = LIGHT)
    fun noPendingLight() { setScreen(figma(pendingCount = 0)); capture() }

    // 09.2

    @Test @Config(qualifiers = LIGHT)
    fun exerciseSheetLight() { setScreen(figma(sheet = UploadHitSheet.Exercise)); capture(sheet = true) }

    @Test @Config(qualifiers = DARK)
    fun exerciseSheetDark() { setScreen(figma(sheet = UploadHitSheet.Exercise)); capture(sheet = true) }

    // 10.1 foco en Discos, 10.2 escribiendo 170

    @Test @Config(qualifiers = LIGHT)
    fun focusPlatesLight() {
        setScreen(figma())
        compose.onNodeWithTag(UPLOAD_PLATES_TAG).performClick()
        capture()
    }

    @Test @Config(qualifiers = DARK)
    fun focusPlatesDark() {
        setScreen(figma())
        compose.onNodeWithTag(UPLOAD_PLATES_TAG).performClick()
        capture()
    }

    @Test @Config(qualifiers = LIGHT)
    fun typingPlatesLight() {
        setScreen(figma())
        compose.onNodeWithTag(UPLOAD_PLATES_TAG).performClick()
        field(UPLOAD_PLATES_TAG).performTextInput("170")
        capture()
    }

    // 10.3 foco en Barra («Siguiente»), 10.4 escribiendo 15, 10.5 teclado cerrado

    @Test @Config(qualifiers = LIGHT)
    fun focusBarLight() {
        setScreen(figma())
        compose.onNodeWithTag(UPLOAD_PLATES_TAG).performClick()
        field(UPLOAD_PLATES_TAG).performTextInput("170")
        field(UPLOAD_PLATES_TAG).performImeAction()
        capture()
    }

    @Test @Config(qualifiers = LIGHT)
    fun typingBarLight() {
        setScreen(figma(plates = "170"))
        compose.onNodeWithTag(UPLOAD_BAR_TAG).performClick()
        field(UPLOAD_BAR_TAG).performTextInput("15")
        capture()
    }

    @Test @Config(qualifiers = LIGHT)
    fun keyboardClosedLight() { setScreen(figma(plates = "170", bar = "15")); capture() }

    // 10.A1

    @Test @Config(qualifiers = LIGHT)
    fun platesErrorLight() { setScreen(figma(plates = "")); capture() }

    @Test @Config(qualifiers = DARK)
    fun platesErrorDark() { setScreen(figma(plates = "")); capture() }

    // F15.17 (sin Figma; como 10.A1): el total pasa del tope de 500 kg (los 5600 de F14.3).

    @Test @Config(qualifiers = LIGHT)
    fun overMaxLight() { setScreen(figma(plates = "5600")); capture() }

    @Test @Config(qualifiers = DARK)
    fun overMaxDark() { setScreen(figma(plates = "5600")); capture() }

    @Test @Config(qualifiers = LIGHT)
    fun overMaxPoundsLight() {
        setScreen(figma(plates = "1100", bar = "45", unit = WeightUnit.Lbs, record = Weight(380.0, WeightUnit.Lbs)))
        capture()
    }

    // 10.A2

    @Test @Config(qualifiers = LIGHT)
    fun weightHelpLight() { setScreen(figma(sheet = UploadHitSheet.WeightHelp)); capture(sheet = true) }

    @Test @Config(qualifiers = DARK)
    fun weightHelpDark() { setScreen(figma(sheet = UploadHitSheet.WeightHelp)); capture(sheet = true) }

    @Test @Config(qualifiers = LIGHT)
    fun weightHelpLbsLight() {
        setScreen(figma(sheet = UploadHitSheet.WeightHelp, unit = WeightUnit.Lbs))
        capture(sheet = true)
    }

    // Sin dibujo: libras y el aviso de peso corporal (B40)

    @Test @Config(qualifiers = LIGHT)
    fun poundsLight() {
        setScreen(figma(plates = "350", bar = "45", unit = WeightUnit.Lbs, record = Weight(380.0, WeightUnit.Lbs)))
        capture()
    }

    @Test @Config(qualifiers = LIGHT)
    fun bodyWeightRequiredLight() { setScreen(figma(bodyWeightRequired = true)); capture(sheet = true) }

    @Test @Config(qualifiers = DARK)
    fun bodyWeightRequiredDark() { setScreen(figma(bodyWeightRequired = true)); capture(sheet = true) }

    // C1–C6: la tarjeta con el récord de 172,5 kg (C4 sin récord; C5 con el récord en Avanzado).

    private fun cards() {
        val cases = listOf(
            figma(plates = "160"),
            figma(plates = "152,5"),
            figma(plates = "150"),
            figma(plates = "160", record = null),
            figma(plates = "170", record = Weight(160.0, WeightUnit.Kg)),
            figma(plates = "140"),
        )
        compose.setContent {
            HbTheme {
                Column(
                    Modifier
                        .fillMaxSize()
                        .background(HbTheme.colors.bgCanvas)
                        .padding(HbSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(HbSpacing.sm),
                ) {
                    cases.forEach { UploadTotalWeightCard(it) }
                }
            }
        }
        capture()
    }

    @Test @Config(qualifiers = CARDS_LIGHT)
    fun cardCasesLight() = cards()

    @Test @Config(qualifiers = CARDS_DARK)
    fun cardCasesDark() = cards()

    private companion object {
        const val LIGHT = "es-rES-w390dp-h844dp-xxhdpi"
        const val DARK = "es-rES-w390dp-h844dp-night-xxhdpi"
        const val CARDS_LIGHT = "es-rES-w390dp-h1440dp-xxhdpi"
        const val CARDS_DARK = "es-rES-w390dp-h1440dp-night-xxhdpi"

        /** El ejemplo del Figma: sentadilla, 160 + 20, récord 172,5 kg (Élite), 2 Hits sin subir. */
        fun figma(
            plates: String = "160",
            bar: String = "20",
            unit: WeightUnit = WeightUnit.Kg,
            record: Weight? = Weight(172.5, WeightUnit.Kg),
            pendingCount: Int = 2,
            sheet: UploadHitSheet? = null,
            bodyWeightRequired: Boolean = false,
        ) = UploadHitUiState(
            exercise = ExerciseId.Squat,
            unit = unit,
            plates = plates,
            bar = bar,
            user = UserSummary(
                ref = UserRef("u-marcos", "marcos_vidal", null, "ES"),
                gender = Gender.Male,
                weight = Weight(82.3, unit),
                age = 27,
                bests = listOfNotNull(
                    record?.let {
                        UserBest(Sport.Powerlifting, ExerciseId.Squat, 812, it, 101.4, 9, Level.Elite, Level.Advanced)
                    },
                ),
                isOwn = true,
            ),
            pendingCount = pendingCount,
            sheet = sheet,
            bodyWeightRequired = bodyWeightRequired,
        )
    }
}

/** Lo mínimo de [UploadHitViewModel] para las capturas: el texto de los campos, el foco y las hojas. */
internal fun UploadHitUiState.reduce(action: UploadHitAction): UploadHitUiState = when (action) {
    is UploadHitAction.ChangeWeight ->
        if (action.field == WeightField.Plates) copy(plates = action.text) else copy(bar = action.text)
    is UploadHitAction.FocusChanged -> when {
        action.focused -> copy(focused = action.field)
        focused == action.field -> copy(focused = null)
        else -> this
    }
    UploadHitAction.CloseSheet -> copy(sheet = null)
    UploadHitAction.OpenExercises -> copy(sheet = UploadHitSheet.Exercise)
    UploadHitAction.OpenWeightHelp -> copy(sheet = UploadHitSheet.WeightHelp)
    else -> this
}
