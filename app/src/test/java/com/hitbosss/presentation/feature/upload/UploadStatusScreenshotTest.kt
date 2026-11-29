package com.hitbosss.presentation.feature.upload

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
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
import com.hitbosss.R
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.Level
import com.hitbosss.domain.model.Sport
import com.hitbosss.domain.model.Weight
import com.hitbosss.domain.model.WeightUnit
import com.hitbosss.presentation.designsystem.HbTestImages
import com.hitbosss.presentation.designsystem.components.HbMainTab
import com.hitbosss.presentation.designsystem.components.HbToastType
import com.hitbosss.presentation.designsystem.components.showHbToast
import com.hitbosss.presentation.designsystem.hbTestImageLoader
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.HbWindow
import com.hitbosss.presentation.feature.hit.HitDetailScreen
import com.hitbosss.presentation.feature.hit.StillHitVideo
import com.hitbosss.presentation.feature.hit.loaded
import com.hitbosss.presentation.feature.ranking.RankingContent
import com.hitbosss.presentation.feature.ranking.RankingScreen
import com.hitbosss.presentation.feature.ranking.RankingUiState
import com.hitbosss.presentation.feature.ranking.RankingScreenshotTest
import com.hitbosss.presentation.navigation.MainScaffold
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * La subida vista desde la app (Ranking/Flujo 09, marcos de 390 × 844, insets del Figma Android: barra de estado de 40 y
 * zona de gestos de 16) con los datos del Figma: el chip (ficha · Notificación de subida, columna Chip), 09.7 Ranking
 * subiendo (x4090), 09.8 Ver Hit subiendo (x4600), 09.A2 sin conexión (x8680), 09.A3 error (x9190) y 09.A4 cancelada
 * (x9700) como Toast; el modal «Hit publicado» 09.9 sobre Ver Hit (x5620) y sobre el Ranking desde la notificación
 * (x7660), y los fotogramas clave del Storyboard · Hit publicado (ANI-HP, con el reloj parado y avanzado a mano), sin
 * marca personal, con datos nulos (B17) y con «Quitar animaciones».
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class UploadStatusScreenshotTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Before
    fun setUpCoil() = Coil.setImageLoader(hbTestImageLoader(ApplicationProvider.getApplicationContext()))

    @After
    fun resetCoil() = Coil.reset()

    private enum class Background { Ranking, RankingAfterPublish, Hit }

    /** UPL-09.10: «Tu posición» ya en #9 con 180 KG (el texto del Figma; el dibujo aún pinta #16, Preguntas P3). */
    private fun afterPublish(): RankingUiState {
        val state = RankingScreenshotTest.initial()
        val window = (state.content as RankingContent.Rows).window
        val me = RankingScreenshotTest.row(9, "MARCOS_VIDAL", "ES", 180.0, 96.4)
        return state.copy(content = RankingContent.Rows(window.copy(me = me)))
    }

    private fun capture(
        background: Background = Background.Ranking,
        advanceMs: Long = 2_000,
        frozenClock: Boolean = false,
        overlay: @Composable (SnackbarHostState) -> Unit = {},
    ) {
        if (frozenClock) compose.mainClock.autoAdvance = false
        compose.runOnUiThread { WindowCompat.setDecorFitsSystemWindows(compose.activity.window, false) }
        compose.setContent {
            HbTheme {
                HbWindow {
                    val toasts = remember { SnackbarHostState() }
                    Box {
                        when (background) {
                            Background.Ranking, Background.RankingAfterPublish -> MainScaffold(
                                selectedTab = HbMainTab.Ranking,
                                onSelectTab = {},
                                showUploadHit = true,
                                onUploadHit = {},
                                toastHostState = toasts,
                            ) {
                                RankingScreen(
                                    state = if (background == Background.Ranking) RankingScreenshotTest.initial() else afterPublish(),
                                    onAction = {},
                                )
                            }
                            Background.Hit -> MainScaffold(
                                selectedTab = null,
                                onSelectTab = {},
                                showUploadHit = false,
                                onUploadHit = {},
                                toastHostState = toasts,
                            ) {
                                HitDetailScreen(
                                    state = loaded(),
                                    onAction = {},
                                    onBack = {},
                                    video = { _, start, _ -> remember(start) { StillHitVideo(progress = 0.33f) } },
                                )
                            }
                        }
                        overlay(toasts)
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
        compose.mainClock.advanceTimeBy(advanceMs)
        compose.waitForIdle()
        compose.onRoot().captureRoboImage()
    }

    /** Un aviso de la subida, como lo pone [UploadStatusHost]. */
    @Composable
    private fun Toast(type: HbToastType, message: Int, action: Boolean, toasts: SnackbarHostState) {
        val context = androidx.compose.ui.platform.LocalContext.current
        LaunchedEffect(Unit) {
            toasts.showHbToast(
                type,
                context.getString(message),
                actionLabel = if (action) context.getString(R.string.upload_notif_view) else null,
                icon = if (action) null else HbIcons.WifiOff,
            )
        }
    }

    private fun modal(hit: PublishedHitUi = FIGMA_HIT, reduceMotion: Boolean = false): @Composable (SnackbarHostState) -> Unit =
        { HbHitPublishedModal(hit, onViewRanking = {}, onShare = {}, onDismiss = {}, reduceMotion = reduceMotion) }

    /** Un fotograma del Storyboard: el reloj se para y se avanza hasta [ms] desde el primer frame del modal. */
    private fun frame(ms: Long) = capture(advanceMs = ms, frozenClock = true, overlay = modal())

    // Chip (ficha · Notificación de subida, columna Chip: Subiendo y Sin conexión)

    @Test @Config(qualifiers = CHIP_LIGHT)
    fun chipLight() = captureChips()

    @Test @Config(qualifiers = CHIP_DARK)
    fun chipDark() = captureChips()

    // Esperando el reintento con red (F5.fix-4, sin Figma): dos cuentas para ver que el ancho no cambia, y sin hora

    @Test @Config(qualifiers = CHIP_LIGHT)
    fun chipRetryingLight() = captureRetryingChips()

    @Test @Config(qualifiers = CHIP_DARK)
    fun chipRetryingDark() = captureRetryingChips()

    private fun captureChips() {
        compose.setContent {
            HbTheme {
                Column(
                    Modifier.background(HbTheme.colors.bgCanvas).padding(HbSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(HbSpacing.md),
                ) {
                    HbUploadChip(UploadChip(0.65f, waiting = false))
                    HbUploadChip(UploadChip(0.65f, waiting = true))
                    HbUploadChip(UploadChip(1f, waiting = false))
                }
            }
        }
        compose.onRoot().captureRoboImage()
    }

    // Forma corta (no cabe entera en la barra de estado: recorte centrado): «0:45», «1:15:00» y sin hora «…»

    @Test @Config(qualifiers = CHIP_LIGHT)
    fun chipRetryingCompactLight() = captureCompactChips()

    @Test @Config(qualifiers = CHIP_DARK)
    fun chipRetryingCompactDark() = captureCompactChips()

    private fun captureRetryingChips() {
        compose.setContent {
            HbTheme {
                Column(
                    Modifier.background(HbTheme.colors.bgCanvas).padding(HbSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(HbSpacing.md),
                ) {
                    HbUploadChip(UploadChip(1f, waiting = false, retrying = true, retryInSeconds = 45))
                    HbUploadChip(UploadChip(1f, waiting = false, retrying = true, retryInSeconds = 11))
                    HbUploadChip(UploadChip(1f, waiting = false, retrying = true))
                }
            }
        }
        compose.onRoot().captureRoboImage()
    }

    private fun captureCompactChips() {
        compose.setContent {
            HbTheme {
                Column(
                    Modifier.background(HbTheme.colors.bgCanvas).padding(HbSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(HbSpacing.md),
                ) {
                    HbUploadChip(UploadChip(1f, waiting = false, retrying = true, retryInSeconds = 45), compact = true)
                    HbUploadChip(UploadChip(1f, waiting = false, retrying = true, retryInSeconds = 4_500), compact = true)
                    HbUploadChip(UploadChip(1f, waiting = false, retrying = true), compact = true)
                }
            }
        }
        compose.onRoot().captureRoboImage()
    }

    // 09.7 Ranking con la subida en curso

    @Test @Config(qualifiers = LIGHT)
    fun uploadingRankingLight() = capture { UploadChipOverlay(UploadChip(0.65f, waiting = false)) }

    @Test @Config(qualifiers = DARK)
    fun uploadingRankingDark() = capture { UploadChipOverlay(UploadChip(0.65f, waiting = false)) }

    // 09.8 Seguir navegando (Ver Hit) con la subida al 90 %

    @Test @Config(qualifiers = LIGHT)
    fun uploadingHitLight() = capture(Background.Hit) { UploadChipOverlay(UploadChip(0.9f, waiting = false)) }

    @Test @Config(qualifiers = DARK)
    fun uploadingHitDark() = capture(Background.Hit) { UploadChipOverlay(UploadChip(0.9f, waiting = false)) }

    // Esperando el reintento con red (F5.fix-4, sin Figma): en la barra de estado, sobre el Ranking

    @Test @Config(qualifiers = LIGHT)
    fun retryingRankingLight() = capture {
        UploadChipOverlay(UploadChip(1f, waiting = false, retrying = true, retryInSeconds = 45))
    }

    @Test @Config(qualifiers = DARK)
    fun retryingRankingDark() = capture {
        UploadChipOverlay(UploadChip(1f, waiting = false, retrying = true, retryInSeconds = 45))
    }

    @Test @Config(qualifiers = LIGHT)
    fun retryingUnknownRankingLight() = capture { UploadChipOverlay(UploadChip(1f, waiting = false, retrying = true)) }

    @Test @Config(qualifiers = DARK)
    fun retryingUnknownRankingDark() = capture { UploadChipOverlay(UploadChip(1f, waiting = false, retrying = true)) }

    // 09.A2 Sin conexión: chip negro con el % congelado y aviso de pausa

    @Test @Config(qualifiers = LIGHT)
    fun pausedLight() = capture { toasts ->
        UploadChipOverlay(UploadChip(0.65f, waiting = true))
        Toast(HbToastType.Info, R.string.upload_toast_paused, action = false, toasts)
    }

    @Test @Config(qualifiers = DARK)
    fun pausedDark() = capture { toasts ->
        UploadChipOverlay(UploadChip(0.65f, waiting = true))
        Toast(HbToastType.Info, R.string.upload_toast_paused, action = false, toasts)
    }

    // 09.A3 No se pudo subir

    @Test @Config(qualifiers = LIGHT)
    fun failedLight() = capture { Toast(HbToastType.Error, R.string.upload_toast_failed, action = true, it) }

    @Test @Config(qualifiers = DARK)
    fun failedDark() = capture { Toast(HbToastType.Error, R.string.upload_toast_failed, action = true, it) }

    // 09.A4 Subida cancelada

    @Test @Config(qualifiers = LIGHT)
    fun cancelledLight() = capture { Toast(HbToastType.Info, R.string.upload_toast_cancelled, action = true, it) }

    @Test @Config(qualifiers = DARK)
    fun cancelledDark() = capture { Toast(HbToastType.Info, R.string.upload_toast_cancelled, action = true, it) }

    // 09.9 Hit publicado (composición final): sobre Ver Hit y sobre el Ranking (desde la notificación)

    @Test @Config(qualifiers = LIGHT)
    fun publishedOverHitLight() = capture(Background.Hit, advanceMs = 4_000, overlay = modal())

    @Test @Config(qualifiers = DARK)
    fun publishedOverHitDark() = capture(Background.Hit, advanceMs = 4_000, overlay = modal())

    @Test @Config(qualifiers = LIGHT)
    fun publishedOverRankingLight() = capture(advanceMs = 4_000, overlay = modal())

    @Test @Config(qualifiers = DARK)
    fun publishedOverRankingDark() = capture(advanceMs = 4_000, overlay = modal())

    // 09.10 Ranking tras publicar

    @Test @Config(qualifiers = LIGHT)
    fun rankingAfterPublishLight() = capture(Background.RankingAfterPublish)

    @Test @Config(qualifiers = DARK)
    fun rankingAfterPublishDark() = capture(Background.RankingAfterPublish)

    // Sin marca personal (nota 1, sin dibujo): sin sello, mejora ni resplandor

    @Test @Config(qualifiers = LIGHT)
    fun publishedNoRecordLight() = capture(
        advanceMs = 4_000,
        overlay = modal(FIGMA_HIT.copy(improvement = null, personalBest = false)),
    )

    // Datos nulos (B17, H5): no es el Hit que cuenta (sin puesto) y sin HitPoints ni nivel

    @Test @Config(qualifiers = LIGHT)
    fun publishedNullDataLight() = capture(
        advanceMs = 4_000,
        overlay = modal(
            FIGMA_HIT.copy(
                improvement = null,
                position = null,
                previousPosition = null,
                hitPoints = null,
                level = null,
                personalBest = false,
            ),
        ),
    )

    // Libras y nombre largo (sin dibujo)

    @Test @Config(qualifiers = LIGHT)
    fun publishedLbsLight() = capture(
        advanceMs = 4_000,
        overlay = modal(
            FIGMA_HIT.copy(
                username = "olaf_wisniewska_",
                total = Weight(402.5, WeightUnit.Lbs),
                improvement = Weight(15.0, WeightUnit.Lbs),
                position = 1_204,
                previousPosition = 1_317,
            ),
        ),
    )

    // F5.fix-5: el nivel y la acción nunca se cortan (a 360 dp y letra al 130 %). Sin Puesto (el caso visto en PRE: «INTERMEDI») y
    // con las tres columnas, con el nivel más largo («Principiante»; «Intermediate» en inglés).
    private fun narrow(level: Level, position: Boolean) = capture(
        advanceMs = 4_000,
        overlay = modal(
            FIGMA_HIT.copy(
                improvement = null,
                personalBest = false,
                position = if (position) 9 else null,
                previousPosition = if (position) 16 else null,
                hitPoints = 72.5,
                level = level,
            ),
        ),
    )

    @Test @Config(qualifiers = NARROW_LIGHT, fontScale = 1.3f)
    fun publishedNarrowIntermediateTwoColumnsLight() = narrow(Level.Intermediate, position = false)

    @Test @Config(qualifiers = NARROW_LIGHT, fontScale = 1.3f)
    fun publishedNarrowBeginnerTwoColumnsLight() = narrow(Level.Beginner, position = false)

    @Test @Config(qualifiers = NARROW_DARK, fontScale = 1.3f)
    fun publishedNarrowBeginnerTwoColumnsDark() = narrow(Level.Beginner, position = false)

    @Test @Config(qualifiers = NARROW_LIGHT, fontScale = 1.3f)
    fun publishedNarrowBeginnerThreeColumnsLight() = narrow(Level.Beginner, position = true)

    @Test @Config(qualifiers = NARROW_DARK, fontScale = 1.3f)
    fun publishedNarrowBeginnerThreeColumnsDark() = narrow(Level.Beginner, position = true)

    @Test @Config(qualifiers = NARROW_EN_LIGHT, fontScale = 1.3f)
    fun publishedNarrowIntermediateThreeColumnsEnLight() = narrow(Level.Intermediate, position = true)

    // Letra al 200 %: cifras al mínimo (60 %) y etiquetas o cifras partiendo línea en vez de desaparecer.
    @Test @Config(qualifiers = NARROW_LIGHT, fontScale = 2f)
    fun publishedNarrowBeginnerThreeColumnsHugeFontLight() = narrow(Level.Beginner, position = true)

    // «Quitar animaciones»: fundido de 220 ms ya compuesto, resplandor fijo

    @Test @Config(qualifiers = LIGHT)
    fun publishedReducedMotionLight() =
        capture(advanceMs = 300, frozenClock = true, overlay = modal(reduceMotion = true))

    // ANI-HP: fotogramas clave del Storyboard (02 a 12)

    @Test @Config(qualifiers = LIGHT)
    fun storyboard02ZoomStarts() = frame(300)

    @Test @Config(qualifiers = LIGHT)
    fun storyboard03ZoomIn() = frame(550)

    @Test @Config(qualifiers = LIGHT)
    fun storyboard04Counting() = frame(950)

    @Test @Config(qualifiers = LIGHT)
    fun storyboard05Counting() = frame(1_300)

    @Test @Config(qualifiers = LIGHT)
    fun storyboard06FullPace() = frame(1_750)

    @Test @Config(qualifiers = LIGHT)
    fun storyboard07AlmostThere() = frame(2_050)

    @Test @Config(qualifiers = LIGHT)
    fun storyboard08Impact() = frame(2_130)

    @Test @Config(qualifiers = LIGHT)
    fun storyboard09Hit() = frame(2_200)

    @Test @Config(qualifiers = LIGHT)
    fun storyboard10UnitAndSeal() = frame(2_420)

    @Test @Config(qualifiers = LIGHT)
    fun storyboard11ImprovementAndData() = frame(2_700)

    @Test @Config(qualifiers = LIGHT)
    fun storyboard12End() = frame(3_000)

    private companion object {
        const val LIGHT = "es-rES-w390dp-h844dp-xxhdpi"
        const val DARK = "es-rES-w390dp-h844dp-night-xxhdpi"
        const val NARROW_LIGHT = "es-rES-w360dp-h800dp-xxhdpi"
        const val NARROW_DARK = "es-rES-w360dp-h800dp-night-xxhdpi"
        const val NARROW_EN_LIGHT = "en-rUS-w360dp-h800dp-xxhdpi"
        const val CHIP_LIGHT = "es-rES-w200dp-h140dp-xxhdpi"
        const val CHIP_DARK = "es-rES-w200dp-h140dp-night-xxhdpi"

        /** El Hit del Flujo 09 y del Storyboard (nombre del Figma como `username`, H2). */
        val FIGMA_HIT = PublishedHitUi(
            key = "6F1C2B9E",
            clientHitId = "6F1C2B9E",
            hitId = 812,
            username = "marcos_vidal",
            profilePic = HbTestImages.PHOTO,
            sport = Sport.Powerlifting,
            exercise = ExerciseId.Squat,
            total = Weight(180.0, WeightUnit.Kg),
            improvement = Weight(7.5, WeightUnit.Kg),
            position = 9,
            previousPosition = 16,
            hitPoints = 96.4,
            level = Level.Advanced,
            personalBest = true,
        )
    }
}
