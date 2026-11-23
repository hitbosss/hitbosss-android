package com.hitbosss.presentation.feature.ranking

import androidx.activity.ComponentActivity
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.remember
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import coil.Coil
import com.github.takahirom.roborazzi.captureRoboImage
import com.hitbosss.core.network.UiError
import com.hitbosss.domain.model.Gender
import com.hitbosss.domain.model.RankingQuery
import com.hitbosss.domain.model.RankingRow
import com.hitbosss.domain.model.RankingWindow
import com.hitbosss.domain.model.Sport
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.UserRef
import com.hitbosss.domain.model.Weight
import com.hitbosss.domain.model.WeightUnit
import com.hitbosss.presentation.designsystem.HbTestImages
import com.hitbosss.presentation.designsystem.components.HbMainTab
import com.hitbosss.presentation.designsystem.hbTestImageLoader
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.HbWindow
import com.hitbosss.presentation.navigation.MainScaffold
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Ranking (Ranking/Flujo 01 y 06, marcos de 390 × 844) dentro del shell (barra y FAB), con los insets del Figma Android
 * (barra de estado de 40 y zona de gestos de 16), en claro y en oscuro, con los datos de ejemplo del Figma:
 * 01.1 pantalla inicial (x520), 01.2 cargando (x1030), 01.3 vacío (x1540), 01.4 un único Hit con Hombre (x2560; sin la
 * barra compacta ni las franjas, F4.2b), 01.5 sin conexión (x3070), 01.6 error (x3580); Flujo 06: 06.1 = 01.1 (toque en
 * «Ver») y 06.2 la lista en tu fila (x1030; sin la barra compacta, F4.2b). Las fotos son la sintética de los tests.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class RankingScreenshotTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Before
    fun setUpCoil() = Coil.setImageLoader(hbTestImageLoader(ApplicationProvider.getApplicationContext()))

    @After
    fun resetCoil() = Coil.reset()

    private fun capture(state: RankingUiState) {
        compose.runOnUiThread { WindowCompat.setDecorFitsSystemWindows(compose.activity.window, false) }
        compose.setContent {
            HbTheme {
                HbWindow {
                    MainScaffold(
                        selectedTab = HbMainTab.Ranking,
                        onSelectTab = {},
                        showUploadHit = true,
                        onUploadHit = {},
                        toastHostState = remember { SnackbarHostState() },
                    ) {
                        RankingScreen(state = state, onAction = {})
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
        compose.onRoot().captureRoboImage()
    }

    // 01.1 (= 06.1)

    @Test @Config(qualifiers = LIGHT)
    fun initialLight() = capture(initial())

    @Test @Config(qualifiers = DARK)
    fun initialDark() = capture(initial())

    // 01.2

    @Test @Config(qualifiers = LIGHT)
    fun loadingLight() = capture(RankingUiState())

    @Test @Config(qualifiers = DARK)
    fun loadingDark() = capture(RankingUiState())

    // 01.3

    @Test @Config(qualifiers = LIGHT)
    fun emptyLight() = capture(RankingUiState(content = RankingContent.Empty, competitors = 0))

    @Test @Config(qualifiers = DARK)
    fun emptyDark() = capture(RankingUiState(content = RankingContent.Empty, competitors = 0))

    // 01.4

    @Test @Config(qualifiers = LIGHT)
    fun singleHitLight() = capture(singleHit())

    @Test @Config(qualifiers = DARK)
    fun singleHitDark() = capture(singleHit())

    // 01.5

    @Test @Config(qualifiers = LIGHT)
    fun offlineLight() = capture(error(offline = true))

    @Test @Config(qualifiers = DARK)
    fun offlineDark() = capture(error(offline = true))

    // 01.6

    @Test @Config(qualifiers = LIGHT)
    fun errorLight() = capture(error(offline = false))

    @Test @Config(qualifiers = DARK)
    fun errorDark() = capture(error(offline = false))

    // 06.2

    @Test @Config(qualifiers = LIGHT)
    fun myRowLight() = capture(myRow())

    @Test @Config(qualifiers = DARK)
    fun myRowDark() = capture(myRow())

    private companion object {
        const val LIGHT = "es-rES-w390dp-h844dp-xxhdpi"
        const val DARK = "es-rES-w390dp-h844dp-night-xxhdpi"

        /** Las filas de Ranking/Flujo 01 (r0c0, r1c0) y Flujo 06 (r0c1). */
        val FIGMA_ROWS = listOf(
            Triple("RAFABRUTO", "ES", 220.0 to 142.3),
            Triple("LUKA_BERG", "SE", 205.0 to 135.8),
            Triple("KUBA_NOWAK", "PL", 197.5 to 129.6),
            Triple("OWEN_LIFTS", "GB", 190.0 to 124.1),
            Triple("IKER_SOLA", "ES", 185.0 to 120.5),
            Triple("WADE_CARTER", "US", 180.0 to 117.9),
        )

        val ME = row(16, "MARCOS_VIDAL", "ES", 104.0, 76.9)

        fun row(position: Int, name: String, country: String, kg: Double, hp: Double, photo: Boolean = true) =
            RankingRow(
                position = position,
                user = UserRef(name.lowercase(), name, HbTestImages.PHOTO.takeIf { photo }, country),
                total = Weight(kg, WeightUnit.Kg),
                hitPoints = hp,
                levelWeight = null,
                levelHitPoints = null,
                hitId = position,
                hits = emptyList(),
            )

        fun initial(): RankingUiState {
            val rows = FIGMA_ROWS.mapIndexed { i, (name, country, figures) ->
                row(i + 1, name, country, figures.first, figures.second)
            }
            val window = RankingWindow(rows, start = 0, end = 50, total = 1412, limit = 50, me = ME)
            return RankingUiState(content = RankingContent.Rows(window), competitors = 1412)
        }

        fun singleHit(): RankingUiState {
            val rows = listOf(row(1, "ELI_BROOKS", "US", 55.0, 52.1))
            val window = RankingWindow(rows, start = 0, end = 1, total = 1, limit = 50, me = null)
            return RankingUiState(
                query = RankingQuery(Sport.Powerlifting, ExerciseId.Squat, gender = Gender.Male),
                content = RankingContent.Rows(window),
                competitors = 1412,
            )
        }

        fun error(offline: Boolean) = RankingUiState(
            content = RankingContent.Error(UiError(title = "", message = "", offline = offline)),
            competitors = 1412,
        )

        /** RNK-06.2: tu fila (#16) entre la 13 y la 18 y la lista llevada a la 13. */
        fun myRow(): RankingUiState {
            val figma = listOf(
                Triple("TIAGO_ALVES", "PT", 137.5 to 93.6),
                Triple("DIEGO_MORAN", "CL", 128.0 to 87.2),
                Triple("HUGO_LEROY", "BE", 115.0 to 81.5),
                Triple("MARCOS_VIDAL", "ES", 104.0 to 76.9),
                Triple("MATTEO_RUSSO", "CH", 96.0 to 73.8),
                Triple("ALBA_SERRA", "ES", 82.5 to 66.4),
                Triple("MARC_TORRES", "ES", 62.5 to 50.2),
            )
            val first = (1..12).map { row(it, "USER_$it", "ES", 300.0 - it, 200.0 - it) }
            val rows = first + figma.mapIndexed { i, (name, country, f) -> row(13 + i, name, country, f.first, f.second) }
            val window = RankingWindow(rows, start = 0, end = 50, total = 1412, limit = 50, me = ME)
            return RankingUiState(
                content = RankingContent.Rows(window),
                competitors = 1412,
                scrollRequest = RankingScrollRequest(index = 12, animate = false),
            )
        }
    }
}
