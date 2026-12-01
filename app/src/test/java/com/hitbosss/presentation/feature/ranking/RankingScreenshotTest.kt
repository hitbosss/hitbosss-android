package com.hitbosss.presentation.feature.ranking

import androidx.activity.ComponentActivity
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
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
import com.github.takahirom.roborazzi.captureScreenRoboImage
import com.hitbosss.core.network.UiError
import com.hitbosss.domain.model.AgeGroup
import com.hitbosss.domain.model.Gender
import com.hitbosss.domain.model.Level
import com.hitbosss.domain.model.Place
import com.hitbosss.domain.model.RankingOrder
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
import org.robolectric.shadows.ShadowDialog

/**
 * Ranking (Ranking/Flujos 01–06, marcos de 390 × 844) dentro del shell (barra y FAB), con los insets del Figma Android
 * (barra de estado de 40 y zona de gestos de 16), en claro y en oscuro, con los datos de ejemplo del Figma:
 * 01.1 pantalla inicial (= 02.2, 03.1, 06.1; x520), 01.2 cargando (x1030), 01.3 vacío (x1540), 01.4 un único Hit con
 * Hombre, barra compacta y niveles libres (x2560), 01.5 sin conexión (x3070), 01.6 error (x3580); Flujo 02: 02.1
 * Powerhit · Sumatorio (x520), 02.3 Press de banca (x1540; Q14), 02.4 Peso muerto (= 03.3; x2050); Flujo 03: 03.2 la hoja
 * (x1030); Flujo 04: 04.1 la fila de chips desplazada (x520), las hojas Ordenar por (04.2, x1030), Género (04.4,
 * x2050), Nivel (04.6, x3070; con Ambos y con Hombre) y Edad (04.8, x4090), los resultados HitPoints (04.3, x1540),
 * Mujer con la franja Élite (04.5, x2560), Avanzado (04.7, x3580) y Masters (04.9, x4600), la hoja Localización (04.10,
 * x5110; y sin país en el perfil, no dibujada), Nacional (04.11, x5620) y Sin resultados (04.12, x6640); Flujo 05: 05.1
 * barra compacta (x520), 05.5 la búsqueda abierta (x2560; y sin coincidencias, no dibujada), 05.3 y 05.4 la
 * lista desplazada (x1540, x2050) y la franja Avanzado empujando a Élite (05.2, sin dibujo: Q13); Flujo 06: 06.2 la
 * lista en tu fila con la barra compacta (x1030); Flujo 08: 08.2 el visor de la foto (x1030; y un puesto con anillo de
 * marca, no dibujado). Las fotos de las filas son la sintética de los tests; las del hero,
 * las del Figma.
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

    private fun capture(
        state: RankingUiState,
        collapsed: Boolean = false,
        firstItem: Int = 0,
        firstItemOffsetDp: Int = 0,
        sheet: Boolean = false,
        filtersScrollDp: Int = 0,
        dialog: Boolean = false,
    ) {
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
                        RankingScreen(
                            state = state,
                            onAction = {},
                            listState = rememberLazyListState(
                                firstItem,
                                with(LocalDensity.current) { firstItemOffsetDp.dp.roundToPx() },
                            ),
                            headerState = rememberRankingHeaderState(collapsed),
                            filtersScrollState = rememberScrollState(
                                if (filtersScrollDp == Int.MAX_VALUE) {
                                    Int.MAX_VALUE
                                } else {
                                    with(LocalDensity.current) { filtersScrollDp.dp.roundToPx() }
                                },
                            ),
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
        if (dialog) {
            // La ventana del visor (a sangre) con los mismos insets.
            compose.waitForIdle()
            val decor = ShadowDialog.getLatestDialog().window!!.decorView
            val density = decor.resources.displayMetrics.density
            val insets = WindowInsetsCompat.Builder()
                .setInsets(WindowInsetsCompat.Type.statusBars(), Insets.of(0, (40 * density).toInt(), 0, 0))
                .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, 0, (16 * density).toInt()))
                .build()
            compose.runOnUiThread { ViewCompat.dispatchApplyWindowInsets(decor, insets) }
        }
        compose.mainClock.advanceTimeBy(2_000)
        compose.waitForIdle()
        if (sheet || dialog) captureScreenRoboImage() else compose.onRoot().captureRoboImage()
    }

    // 01.1 (= 06.1)

    @Test @Config(qualifiers = LIGHT)
    fun initialLight() = capture(initial())

    @Test @Config(qualifiers = DARK)
    fun initialDark() = capture(initial())

    // Letra del sistema al 130 % (F9.2): nada cortado.

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi", fontScale = 1.3f)
    fun initial130() = capture(initial())

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi", fontScale = 1.3f)
    fun collapsedMyRow130() = capture(myRow())

    // 01.2

    @Test @Config(qualifiers = LIGHT)
    fun loadingLight() = capture(loading())

    @Test @Config(qualifiers = DARK)
    fun loadingDark() = capture(loading())

    // «Actual» leyendo la ubicación (sin dibujo, B6; F4.fix-3): hero y chips como estaban y la lista en skeleton.

    @Test @Config(qualifiers = LIGHT)
    fun locatingNearLight() = capture(initial().copy(locatingNear = true))

    @Test @Config(qualifiers = DARK)
    fun locatingNearDark() = capture(initial().copy(locatingNear = true))

    // 01.3

    @Test @Config(qualifiers = LIGHT)
    fun emptyLight() = capture(empty())

    @Test @Config(qualifiers = DARK)
    fun emptyDark() = capture(empty())

    // 01.4

    @Test @Config(qualifiers = LIGHT)
    fun singleHitLight() = capture(singleHit(), collapsed = true)

    @Test @Config(qualifiers = DARK)
    fun singleHitDark() = capture(singleHit(), collapsed = true)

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

    // 02.1

    @Test @Config(qualifiers = LIGHT)
    fun powerhitTotalLight() = capture(powerhitTotal())

    @Test @Config(qualifiers = DARK)
    fun powerhitTotalDark() = capture(powerhitTotal())

    // 02.3

    @Test @Config(qualifiers = LIGHT)
    fun benchLight() = capture(initial(ExerciseId.BenchPress))

    @Test @Config(qualifiers = DARK)
    fun benchDark() = capture(initial(ExerciseId.BenchPress))

    // 02.4 (= 03.3)

    @Test @Config(qualifiers = LIGHT)
    fun deadliftLight() = capture(initial(ExerciseId.Deadlift))

    @Test @Config(qualifiers = DARK)
    fun deadliftDark() = capture(initial(ExerciseId.Deadlift))

    // Hero · Los 12 ejercicios: las fotos que faltaban (Peso muerto sumo y CrossHIT).

    @Test @Config(qualifiers = LIGHT)
    fun sumoDeadliftLight() = capture(initial(ExerciseId.SumoDeadlift))

    @Test @Config(qualifiers = LIGHT)
    fun crosshitTotalLight() = capture(initial(ExerciseId.Official, Sport.Crossfit))

    @Test @Config(qualifiers = DARK)
    fun crosshitTotalDark() = capture(initial(ExerciseId.Official, Sport.Crossfit))

    @Test @Config(qualifiers = LIGHT)
    fun snatchLight() = capture(initial(ExerciseId.Snatch, Sport.Crossfit))

    @Test @Config(qualifiers = LIGHT)
    fun cleanLight() = capture(initial(ExerciseId.Clean, Sport.Crossfit))

    @Test @Config(qualifiers = LIGHT)
    fun cleanAndJerkLight() = capture(initial(ExerciseId.CleanAndJerk, Sport.Crossfit))

    // 03.2

    @Test @Config(qualifiers = LIGHT)
    fun exercisesSheetLight() = capture(initial().copy(sheet = RankingSheet.Exercises), sheet = true)

    @Test @Config(qualifiers = DARK)
    fun exercisesSheetDark() = capture(initial().copy(sheet = RankingSheet.Exercises), sheet = true)

    // 04.5

    @Test @Config(qualifiers = LIGHT)
    fun womenLight() = capture(women())

    @Test @Config(qualifiers = DARK)
    fun womenDark() = capture(women())

    // 04.1: la fila de chips desplazada hasta «Género» (el ancho de «Orden» y su hueco).

    @Test @Config(qualifiers = LIGHT)
    fun filtersScrolledLight() = capture(initial(), filtersScrollDp = 121)

    @Test @Config(qualifiers = DARK)
    fun filtersScrolledDark() = capture(initial(), filtersScrollDp = 121)

    // 04.2

    @Test @Config(qualifiers = LIGHT)
    fun orderSheetLight() = capture(initial().copy(sheet = RankingSheet.Order), sheet = true)

    @Test @Config(qualifiers = DARK)
    fun orderSheetDark() = capture(initial().copy(sheet = RankingSheet.Order), sheet = true)

    // 04.3

    @Test @Config(qualifiers = LIGHT)
    fun hitPointsLight() = capture(hitPoints())

    @Test @Config(qualifiers = DARK)
    fun hitPointsDark() = capture(hitPoints())

    // 04.4

    @Test @Config(qualifiers = LIGHT)
    fun genderSheetLight() = capture(initial().copy(sheet = RankingSheet.Gender), sheet = true)

    @Test @Config(qualifiers = DARK)
    fun genderSheetDark() = capture(initial().copy(sheet = RankingSheet.Gender), sheet = true)

    // 04.6: con Ambos, sin rangos (B37); con Hombre, los rangos de la tabla (los que dibuja el Figma).

    @Test @Config(qualifiers = LIGHT)
    fun levelSheetLight() = capture(levelSheet(gender = null), sheet = true)

    @Test @Config(qualifiers = DARK)
    fun levelSheetDark() = capture(levelSheet(gender = null), sheet = true)

    @Test @Config(qualifiers = LIGHT)
    fun levelSheetMenLight() = capture(levelSheet(gender = Gender.Male), sheet = true)

    @Test @Config(qualifiers = DARK)
    fun levelSheetMenDark() = capture(levelSheet(gender = Gender.Male), sheet = true)

    // 04.7

    @Test @Config(qualifiers = LIGHT)
    fun advancedLight() = capture(advanced())

    @Test @Config(qualifiers = DARK)
    fun advancedDark() = capture(advanced())

    // 04.8: la fila de chips al final (Edad y Lugar).

    @Test @Config(qualifiers = LIGHT)
    fun ageSheetLight() = capture(ageSheet(), sheet = true, filtersScrollDp = Int.MAX_VALUE)

    @Test @Config(qualifiers = DARK)
    fun ageSheetDark() = capture(ageSheet(), sheet = true, filtersScrollDp = Int.MAX_VALUE)

    // 04.9

    @Test @Config(qualifiers = LIGHT)
    fun mastersLight() = capture(masters(), filtersScrollDp = Int.MAX_VALUE)

    @Test @Config(qualifiers = DARK)
    fun mastersDark() = capture(masters(), filtersScrollDp = Int.MAX_VALUE)

    // 04.12: Mujer · Élite · Masters con la barra compacta.

    @Test @Config(qualifiers = LIGHT)
    fun noResultsLight() = capture(noResults(), collapsed = true)

    @Test @Config(qualifiers = DARK)
    fun noResultsDark() = capture(noResults(), collapsed = true)

    // 04.10: la fila de chips al final (Edad y Lugar).

    @Test @Config(qualifiers = LIGHT)
    fun placeSheetLight() = capture(placeSheet(), sheet = true, filtersScrollDp = Int.MAX_VALUE)

    @Test @Config(qualifiers = DARK)
    fun placeSheetDark() = capture(placeSheet(), sheet = true, filtersScrollDp = Int.MAX_VALUE)

    // 04.10 sin país en el perfil (B49; no dibujado).

    @Test @Config(qualifiers = LIGHT)
    fun placeSheetNoCountryLight() = capture(placeSheetNoCountry(), sheet = true, filtersScrollDp = Int.MAX_VALUE)

    @Test @Config(qualifiers = DARK)
    fun placeSheetNoCountryDark() = capture(placeSheetNoCountry(), sheet = true, filtersScrollDp = Int.MAX_VALUE)

    // 04.11

    @Test @Config(qualifiers = LIGHT)
    fun nationalLight() = capture(national(), filtersScrollDp = Int.MAX_VALUE)

    @Test @Config(qualifiers = DARK)
    fun nationalDark() = capture(national(), filtersScrollDp = Int.MAX_VALUE)

    // 05.5: el campo de búsqueda con el foco bajo la barra compacta.

    @Test @Config(qualifiers = LIGHT)
    fun searchLight() = capture(search(), collapsed = true)

    @Test @Config(qualifiers = DARK)
    fun searchDark() = capture(search(), collapsed = true)

    // 05.5 sin coincidencias (Q30; no dibujado).

    @Test @Config(qualifiers = LIGHT)
    fun searchNoResultsLight() = capture(searchNoResults(), collapsed = true)

    @Test @Config(qualifiers = DARK)
    fun searchNoResultsDark() = capture(searchNoResults(), collapsed = true)

    // 05.1

    @Test @Config(qualifiers = LIGHT)
    fun compactLight() = capture(initial(rows = 20), collapsed = true)

    @Test @Config(qualifiers = DARK)
    fun compactDark() = capture(initial(rows = 20), collapsed = true)

    // 05.3: la fila 8 arriba (el hueco de arriba y 7 filas de 65 por encima).

    @Test @Config(qualifiers = LIGHT)
    fun scrolledLight() = capture(initial(rows = 20), collapsed = true, firstItem = 8)

    @Test @Config(qualifiers = DARK)
    fun scrolledDark() = capture(initial(rows = 20), collapsed = true, firstItem = 8)

    // 05.4: la fila 13 arriba.

    @Test @Config(qualifiers = LIGHT)
    fun scrolledFurtherLight() = capture(initial(rows = 20), collapsed = true, firstItem = 13)

    @Test @Config(qualifiers = DARK)
    fun scrolledFurtherDark() = capture(initial(rows = 20), collapsed = true, firstItem = 13)

    // 05.2: franjas con Mujer; la de Avanzado (a 20 de arriba) empuja a la de Élite.

    @Test @Config(qualifiers = LIGHT)
    fun levelPushLight() = capture(women(), collapsed = true, firstItem = 6, firstItemOffsetDp = 45)

    @Test @Config(qualifiers = DARK)
    fun levelPushDark() = capture(women(), collapsed = true, firstItem = 6, firstItemOffsetDp = 45)

    // 08.2: visor de la foto de RAFABRUTO (puesto 1, anillo de oro), sobre 01.1 (x1030).

    @Test @Config(qualifiers = LIGHT)
    fun photoViewerLight() = capture(photoViewer(), dialog = true)

    @Test @Config(qualifiers = DARK)
    fun photoViewerDark() = capture(photoViewer(), dialog = true)

    // Sin dibujo: un puesto fuera del podio (anillo de marca), en HitPoints y sin país.

    @Test @Config(qualifiers = LIGHT)
    fun photoViewerBrandRingLight() = capture(photoViewerBrandRing(), dialog = true)

    @Test @Config(qualifiers = DARK)
    fun photoViewerBrandRingDark() = capture(photoViewerBrandRing(), dialog = true)

    internal companion object {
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

        /** Competidores de cada ranking (Flujo 03 r0c1). */
        val COUNTS = mapOf(
            RankingExercise(Sport.Powerlifting, ExerciseId.Official) to 874,
            RankingExercise(Sport.Powerlifting, ExerciseId.Squat) to 1412,
            RankingExercise(Sport.Powerlifting, ExerciseId.BenchPress) to 1248,
            RankingExercise(Sport.Powerlifting, ExerciseId.Deadlift) to 1586,
            RankingExercise(Sport.Powerlifting, ExerciseId.SumoDeadlift) to 982,
            RankingExercise(Sport.Crossfit, ExerciseId.Official) to 612,
            RankingExercise(Sport.Crossfit, ExerciseId.Snatch) to 744,
            RankingExercise(Sport.Crossfit, ExerciseId.Clean) to 801,
            RankingExercise(Sport.Crossfit, ExerciseId.CleanAndJerk) to 769,
        )

        /** Las filas de Flujo 05 después de las seis de Flujo 01 (r0c0–r0c2). */
        val MORE_ROWS = listOf(
            Triple("THEO_MARCHAND", "FR", 172.5 to 112.4),
            Triple("NICO_FERRARI", "IT", 165.0 to 109.3),
            Triple("PABLO_GIL", "MX", 160.0 to 105.7),
            Triple("LUCIA_MORA", "AR", 155.0 to 102.1),
            Triple("DANI_ROCA", "ES", 150.0 to 99.4),
            Triple("RAUL_CANO", "CO", 142.5 to 96.8),
            Triple("TIAGO_ALVES", "PT", 137.5 to 93.6),
            Triple("DIEGO_MORAN", "CL", 128.0 to 87.2),
            Triple("HUGO_LEROY", "BE", 115.0 to 81.5),
            Triple("MARCOS_VIDAL", "ES", 104.0 to 76.9),
            Triple("MATTEO_RUSSO", "CH", 96.0 to 73.8),
            Triple("ALBA_SERRA", "ES", 82.5 to 66.4),
            Triple("OLA_WISNIEWSKA", "PL", 70.0 to 60.2),
            Triple("MARC_TORRES", "ES", 62.5 to 50.2),
        )

        fun row(
            position: Int,
            name: String,
            country: String,
            kg: Double,
            hp: Double,
            photo: Boolean = true,
            level: Level? = null,
        ) = RankingRow(
            position = position,
            user = UserRef(name.lowercase(), name, HbTestImages.PHOTO.takeIf { photo }, country),
            total = Weight(kg, WeightUnit.Kg),
            hitPoints = hp,
            levelWeight = level,
            levelHitPoints = level,
            hitId = position,
            hits = emptyList(),
        )

        /** RNK-01.1 / RNK-02: las filas del Figma (sin foto PABLO_GIL y DANI_ROCA, como en Flujo 05). */
        fun initial(
            exercise: ExerciseId = ExerciseId.Squat,
            sport: Sport = Sport.Powerlifting,
            rows: Int = 6,
        ): RankingUiState {
            val list = (FIGMA_ROWS + MORE_ROWS).take(rows).mapIndexed { i, (name, country, figures) ->
                row(i + 1, name, country, figures.first, figures.second, photo = name != "PABLO_GIL" && name != "DANI_ROCA")
            }
            val window = RankingWindow(list, start = 0, end = 50, total = 1412, limit = 50, me = ME)
            return RankingUiState(
                query = RankingQuery(sport, exercise),
                content = RankingContent.Rows(window),
                competitorCounts = COUNTS,
            )
        }

        /** RNK-08.2: «RAFABRUTO», «ES · Élite · #1 en Sentadilla». */
        fun photoViewer(): RankingUiState {
            val state = initial()
            val shown = state.window!!.rows.first().copy(levelWeight = Level.Elite, levelHitPoints = Level.Elite)
            return state.copy(photo = shown)
        }

        /** Puesto 4 (anillo de marca), orden HitPoints (nivel por HitPoints) y sin país: «Avanzado · #4 en Sentadilla». */
        fun photoViewerBrandRing(): RankingUiState {
            val state = initial()
            val owen = state.window!!.rows[3]
            val shown = owen.copy(
                user = owen.user.copy(countryCode = null),
                levelWeight = Level.Elite,
                levelHitPoints = Level.Advanced,
            )
            return state.copy(query = state.query.copy(order = RankingOrder.HitPoints), photo = shown)
        }

        /** RNK-02.1: el sumatorio suma los tres levantamientos (Flujo 02 r0c0). */
        fun powerhitTotal(): RankingUiState {
            val figures = listOf(577.5 to 142.3, 205.0 to 135.8, 197.5 to 129.6, 190.0 to 124.1, 185.0 to 120.5)
            val list = FIGMA_ROWS.zip(figures).mapIndexed { i, (r, f) -> row(i + 1, r.first, r.second, f.first, f.second) }
            val window = RankingWindow(list, start = 0, end = 50, total = 874, limit = 50, me = ME)
            return RankingUiState(
                query = RankingQuery(Sport.Powerlifting, ExerciseId.Official),
                content = RankingContent.Rows(window),
                competitorCounts = COUNTS,
            )
        }

        /** RNK-01.2 en Sentadilla, como el Figma (la app abre en la última página vista, F15.43). */
        fun loading() = RankingUiState(query = RankingQuery(Sport.Powerlifting, ExerciseId.Squat))

        fun empty() = RankingUiState(
            query = RankingQuery(Sport.Powerlifting, ExerciseId.Squat),
            content = RankingContent.Empty,
            competitorCounts = COUNTS + (RankingExercise(Sport.Powerlifting, ExerciseId.Squat) to 0),
        )

        fun singleHit(): RankingUiState {
            val rows = listOf(row(1, "ELI_BROOKS", "US", 55.0, 52.1, level = Level.Beginner))
            val window = RankingWindow(rows, start = 0, end = 1, total = 1, limit = 50, me = null)
            return RankingUiState(
                query = RankingQuery(Sport.Powerlifting, ExerciseId.Squat, gender = Gender.Male),
                content = RankingContent.Rows(window),
                competitorCounts = COUNTS,
            )
        }

        /** RNK-04.5: mujeres de Sentadilla (Élite desde 120 kg; las 5 primeras de Flujo 04 r0c2–r0c3) y Avanzado. */
        fun women(): RankingUiState {
            val elite = listOf(
                Triple("ALBA_SERRA", "ES", 137.5 to 128.4),
                Triple("ANA_RIVAS", "SE", 132.5 to 124.6),
                Triple("GIA_MORETTI", "PL", 130.0 to 121.9),
                Triple("OLA_WISNIEWSKA", "GB", 127.5 to 119.3),
                Triple("LUCIA_MORA", "AR", 122.5 to 115.2),
            )
            val advanced = listOf(
                Triple("NORA_LIND", "SE", 117.5 to 111.0),
                Triple("EMMA_ROSSI", "IT", 112.5 to 106.4),
                Triple("SARA_VEGA", "ES", 105.0 to 99.8),
                Triple("LEA_MARTIN", "FR", 100.0 to 95.1),
                Triple("IRIS_COSTA", "PT", 95.0 to 90.3),
                Triple("MAYA_NOVAK", "PL", 92.5 to 88.0),
                Triple("ZOE_HART", "GB", 92.5 to 87.6),
                Triple("INES_PRATS", "ES", 91.0 to 86.9),
                Triple("KAJA_BERG", "SE", 90.0 to 86.1),
            )
            val rows = (elite.map { it to Level.Elite } + advanced.map { it to Level.Advanced })
                .mapIndexed { i, (r, level) -> row(i + 1, r.first, r.second, r.third.first, r.third.second, level = level) }
            val window = RankingWindow(rows, start = 0, end = 50, total = 312, limit = 50, me = ME)
            return RankingUiState(
                query = RankingQuery(Sport.Powerlifting, ExerciseId.Squat, gender = Gender.Female),
                content = RankingContent.Rows(window),
                competitorCounts = COUNTS,
            )
        }

        /** RNK-04.3: las filas de Flujo 04 r0c1–r0c2 por HitPoints. */
        fun hitPoints(): RankingUiState {
            val state = initial()
            return state.copy(query = state.query.copy(order = RankingOrder.HitPoints))
        }

        /** RNK-04.6: hoja de Nivel sin nada marcado (borrador = los filtros aplicados). */
        fun levelSheet(gender: Gender?): RankingUiState {
            val state = initial()
            val query = state.query.copy(gender = gender)
            val filters = RankingFilters(gender = gender)
            return state.copy(query = query, sheet = RankingSheet.Level, draft = filters)
        }

        /** RNK-04.7: Avanzado con puestos nuevos desde el 1 (Q9: el dibujo empieza en 8; mandan las notas y el API). */
        fun advanced(): RankingUiState {
            val list = MORE_ROWS.drop(1).take(5).mapIndexed { i, (name, country, figures) ->
                row(i + 1, name, country, figures.first, figures.second, photo = name != "PABLO_GIL" && name != "DANI_ROCA")
            }
            val window = RankingWindow(list, start = 0, end = 50, total = 214, limit = 50, me = ME)
            return RankingUiState(
                query = RankingQuery(Sport.Powerlifting, ExerciseId.Squat, levels = setOf(Level.Advanced)),
                content = RankingContent.Rows(window),
                competitorCounts = COUNTS,
            )
        }

        /** RNK-04.8: hoja de Edad sin nada marcado. */
        fun ageSheet() = initial().copy(sheet = RankingSheet.Age, draft = RankingFilters())

        /** RNK-04.9: Masters (Flujo 04 r0c5, sin la fila repetida del dibujo: Q9). */
        fun masters(): RankingUiState {
            val list = listOf(
                Triple("RAFABRUTO", "ES", 220.0 to 142.3),
                Triple("KUBA_NOWAK", "ES", 197.5 to 129.6),
                Triple("OWEN_LIFTS", "GB", 190.0 to 124.1),
                Triple("WADE_CARTER", "US", 180.0 to 116.2),
                Triple("THEO_MARCHAND", "FR", 172.5 to 112.4),
            ).mapIndexed { i, (name, country, figures) -> row(i + 1, name, country, figures.first, figures.second) }
            val window = RankingWindow(list, start = 0, end = 50, total = 186, limit = 50, me = ME)
            return RankingUiState(
                query = RankingQuery(Sport.Powerlifting, ExerciseId.Squat, ages = setOf(AgeGroup.Masters)),
                content = RankingContent.Rows(window),
                competitorCounts = COUNTS,
            )
        }

        /** RNK-04.12: ningún Hit de Mujer · Élite · Masters. */
        fun noResults() = RankingUiState(
            query = RankingQuery(
                Sport.Powerlifting,
                ExerciseId.Squat,
                gender = Gender.Female,
                levels = setOf(Level.Elite),
                ages = setOf(AgeGroup.Masters),
            ),
            content = RankingContent.Empty,
            competitorCounts = COUNTS,
        )

        /** RNK-04.10: Global (por defecto) con 18.492 y España con 2.104 (Flujo 04 r1c5). */
        fun placeSheet() = initial().copy(
            sheet = RankingSheet.Place,
            placeCounts = mapOf(Place.World to 18492, Place.National to 2104),
            myCountry = "ES",
            myCountryLoaded = true,
        )

        /** RNK-04.10 con el perfil sin país: Nacional deshabilitado con su aviso (B49). */
        fun placeSheetNoCountry(): RankingUiState {
            val state = initial()
            val window = state.window!!.copy(me = null)
            return state.copy(
                content = RankingContent.Rows(window),
                sheet = RankingSheet.Place,
                placeCounts = mapOf(Place.World to 18492),
                myCountry = null,
                myCountryLoaded = true,
            )
        }

        /** RNK-04.11: Nacional (España) con las filas de Flujo 04 r0c6 (Q9: el dibujo mezcla países; manda el API). */
        fun national(): RankingUiState {
            val state = initial()
            return state.copy(query = state.query.copy(place = Place.National), myCountry = "ES", myCountryLoaded = true)
        }

        /** RNK-05.5: búsqueda abierta sin texto, con la lista arriba (Flujo 05 r0c2). */
        fun search() = initial(rows = 20).copy(searchOpen = true)

        /** RNK-05.5 sin coincidencias («zzz»). */
        fun searchNoResults() = RankingUiState(
            query = RankingQuery(Sport.Powerlifting, ExerciseId.Squat, q = "zzz"),
            content = RankingContent.Empty,
            competitorCounts = COUNTS,
            searchOpen = true,
            searchText = "zzz",
        )

        fun error(offline: Boolean) = RankingUiState(
            query = RankingQuery(Sport.Powerlifting, ExerciseId.Squat),
            content = RankingContent.Error(UiError(title = "", message = "", offline = offline)),
            competitorCounts = COUNTS,
        )

        /** RNK-06.2: tu fila (#16) entre la 13 y la 18 y la lista llevada a la 13. */
        fun myRow(): RankingUiState {
            val state = initial(rows = 20)
            return state.copy(scrollRequest = RankingScrollRequest(index = 12, animate = false))
        }
    }
}
