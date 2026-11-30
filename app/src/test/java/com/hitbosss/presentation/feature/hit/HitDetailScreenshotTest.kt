package com.hitbosss.presentation.feature.hit

import androidx.activity.ComponentActivity
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.roundToIntRect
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
import com.hitbosss.domain.model.HitStatus
import com.hitbosss.domain.model.ReportReason
import com.hitbosss.domain.model.Segments
import com.hitbosss.presentation.designsystem.hbTestImageLoader
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.HbWindow
import com.hitbosss.presentation.feature.report.ReportFormState
import com.hitbosss.presentation.navigation.MainScaffold
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Ver Hit (Ranking/Flujo 07, marcos de 390 × 844) en el shell, sin barra de pestañas, con los insets del Figma Android
 * (barra de estado de 40 y zona de gestos de 16), en claro y en oscuro, con los datos del Figma y un fotograma fijo del
 * vídeo ([StillHitVideo]): 07.1 Ver Hit (x520; parado, con la barra a un tercio), 07.2 Comprobar peso (x1030), tu Hit
 * (06.3: sin «Denunciar»), un Hit antiguo sin segmentos (`{0, 0, 0}`: Comprobar peso sin etiqueta del tramo, B50) y los
 * estados sin dibujo (B6): cargando, error, pendiente propio (sin vídeo), la hoja de denuncia y «no existe». Con varios
 * Hits que cuentan (F13.2), el carrusel: en medio (las dos vecinas), en la primera página y con la visible cargando.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HitDetailScreenshotTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Before
    fun setUpCoil() = Coil.setImageLoader(hbTestImageLoader(ApplicationProvider.getApplicationContext()))

    @After
    fun resetCoil() = Coil.reset()

    private var ownState by mutableStateOf<OwnHitActionsUiState?>(null)

    private fun capture(
        state: HitDetailUiState,
        own: OwnHitActionsUiState? = null,
        video: () -> StillHitVideo = { StillHitVideo(progress = 0.33f) },
    ) {
        val sheet = state.sheet != null || state.notFound || own != null
        compose.runOnUiThread { WindowCompat.setDecorFitsSystemWindows(compose.activity.window, false) }
        compose.setContent {
            HbTheme {
                HbWindow {
                    MainScaffold(
                        selectedTab = null,
                        onSelectTab = {},
                        showUploadHit = false,
                        onUploadHit = {},
                        toastHostState = remember { SnackbarHostState() },
                    ) {
                        HitDetailScreen(
                            state = state,
                            onAction = {},
                            onBack = {},
                            video = { _, start, _ -> remember(start) { video() } },
                        )
                        ownState?.let { OwnHitActionsSheets(state = it, onAction = {}) }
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
        if (own != null) {
            // El menú, bajo el ⋯ real (como al tocarlo).
            val anchor = own.menu?.let { compose.onNodeWithTag(OWN_HIT_MENU_TAG).fetchSemanticsNode().boundsInWindow.roundToIntRect() }
            ownState = own.copy(menuAnchor = anchor)
            compose.mainClock.advanceTimeBy(1_000)
            compose.waitForIdle()
        }
        if (sheet) captureScreenRoboImage() else compose.onRoot().captureRoboImage()
    }

    // 07.1

    @Test @Config(qualifiers = LIGHT)
    fun hitLight() = capture(loaded())

    @Test @Config(qualifiers = DARK)
    fun hitDark() = capture(loaded())

    // Letra del sistema al 130 % (F9.2): nada cortado.

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi", fontScale = 1.3f)
    fun hit130() = capture(loaded())

    // HitPoints de 4 cifras con 2 decimales (F15.37, «1.024,50»): al 130 % y al 200 % las dos cifras encogen para caber
    // con las etiquetas enteras; al 200 % con cifras normales, igual.
    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi", fontScale = 1.3f)
    fun hitWideHitPoints130() = capture(loaded(figmaHit().copy(hitPoints = 1024.5)))

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi", fontScale = 2f)
    fun hitWideHitPoints200() = capture(loaded(figmaHit().copy(hitPoints = 1024.5)))

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi", fontScale = 2f)
    fun hit200() = capture(loaded())

    // Letra al 200 % (F15.38): nada cortado (barra que crece, pie con el umbral debajo, cifras a la misma altura). En una
    // pantalla alta para ver la tarjeta entera (a 844 de alto, scroll); la tarjeta mide igual (306).

    @Test
    @Config(qualifiers = "es-rES-w390dp-h1500dp-xxhdpi", fontScale = 2f)
    fun hit200Whole() = capture(loaded())

    @Test
    @Config(qualifiers = "es-rES-w390dp-h1500dp-night-xxhdpi", fontScale = 2f)
    fun hit200WholeDark() = capture(loaded())

    @Test
    @Config(qualifiers = "es-rES-w360dp-h1500dp-xxhdpi", fontScale = 2f)
    fun hit200Whole360() = capture(loaded())

    @Test
    @Config(qualifiers = "en-rUS-w390dp-h1500dp-xxhdpi", fontScale = 2f)
    fun hit200WholeEn() = capture(loaded())

    @Test
    @Config(qualifiers = "en-rUS-w360dp-h1500dp-xxhdpi", fontScale = 2f)
    fun hit200WholeEn360() = capture(loaded())

    // Letra normal con un nombre de 16 caracteres en tu Hit a 360 (F15.38): barra de 52, nombre con «…» y «Ver perfil» y
    // el ⋯ en la misma fila.
    @Test
    @Config(qualifiers = "es-rES-w360dp-h800dp-xxhdpi")
    fun ownLongName360Light() = capture(
        loaded(figmaHit(isOwn = true).let { it.copy(user = it.user.copy(ref = it.user.ref.copy(username = "powerlifter_2026"))) }),
    )

    // 07.1 con el carrusel de los Hits que cuentan del dueño (F13.2): vecinas e indicador

    @Test @Config(qualifiers = LIGHT)
    fun carouselLight() = capture(carousel())

    @Test @Config(qualifiers = DARK)
    fun carouselDark() = capture(carousel())

    @Test @Config(qualifiers = LIGHT)
    fun carouselFirstLight() = capture(carousel(currentPage = 0))

    // Alto de pantalla (F15.24): móvil alto (411 × 919, como un 1080 × 2400) y bajo (360 × 640)

    @Test @Config(qualifiers = TALL)
    fun carouselTallLight() = capture(carousel())

    @Test @Config(qualifiers = TALL_DARK)
    fun carouselTallDark() = capture(carousel())

    @Test @Config(qualifiers = TALL)
    fun hitTallLight() = capture(loaded())

    @Test @Config(qualifiers = SHORT)
    fun carouselShortLight() = capture(carousel())

    @Test @Config(qualifiers = SHORT)
    fun hitShortLight() = capture(loaded())

    // Sin dibujo (B6): la página visible cargando y la vecina con error

    @Test @Config(qualifiers = LIGHT)
    fun carouselLoadingLight() = capture(
        carousel(contents = mapOf(812 to HitDetailContent.Loading, 808 to HitDetailContent.Error(OFFLINE))),
    )

    @Test @Config(qualifiers = DARK)
    fun carouselLoadingDark() = capture(
        carousel(contents = mapOf(812 to HitDetailContent.Loading, 808 to HitDetailContent.Error(OFFLINE))),
    )

    // 07.1 reproduciendo (sin play)

    @Test @Config(qualifiers = LIGHT)
    fun playingLight() = capture(loaded()) { StillHitVideo(playing = true, progress = 0.6f) }

    // 06.3: tu Hit, sin «Denunciar»; con el ⋯ de gestionar (F6.4, B5: sin dibujo)

    @Test @Config(qualifiers = LIGHT)
    fun ownHitLight() = capture(loaded(figmaHit(isOwn = true)))

    @Test @Config(qualifiers = DARK)
    fun ownHitDark() = capture(loaded(figmaHit(isOwn = true)))

    // Perfil · Flujos 11–13 desde el ⋯ de Ver Hit: «Menú · Hit» (en el perfil y archivado) y el Dialog Destructive de
    // eliminar (el Hit del Figma de Ver Hit es el que cuenta en el ranking: con la frase del ranking).

    @Test @Config(qualifiers = LIGHT)
    fun ownMenuLight() = capture(loaded(figmaHit(isOwn = true)), own = OwnHitActionsUiState(menu = ownTarget(812, hidden = false)))

    @Test @Config(qualifiers = DARK)
    fun ownMenuDark() = capture(loaded(figmaHit(isOwn = true)), own = OwnHitActionsUiState(menu = ownTarget(812, hidden = false)))

    @Test @Config(qualifiers = LIGHT)
    fun ownMenuHiddenLight() =
        capture(loaded(figmaHit(isOwn = true)), own = OwnHitActionsUiState(menu = ownTarget(812, hidden = true)))

    @Test @Config(qualifiers = LIGHT)
    fun ownDeleteLight() =
        capture(loaded(figmaHit(isOwn = true)), own = OwnHitActionsUiState(confirmDelete = figmaHit(isOwn = true).toOwnHitTarget()))

    @Test @Config(qualifiers = DARK)
    fun ownDeleteDark() =
        capture(loaded(figmaHit(isOwn = true)), own = OwnHitActionsUiState(confirmDelete = figmaHit(isOwn = true).toOwnHitTarget()))

    // 07.2

    @Test @Config(qualifiers = LIGHT)
    fun checkWeightLight() = capture(loaded(sheet = HitDetailSheet.CheckWeight))

    @Test @Config(qualifiers = DARK)
    fun checkWeightDark() = capture(loaded(sheet = HitDetailSheet.CheckWeight))

    // Hit antiguo sin segmentos: Ver Hit desde 0 y Comprobar peso sin etiqueta del tramo (B50)

    @Test @Config(qualifiers = LIGHT)
    fun oldHitLight() = capture(loaded(figmaHit(segments = NO_SEGMENTS)))

    @Test @Config(qualifiers = LIGHT)
    fun oldHitCheckWeightLight() = capture(loaded(figmaHit(segments = NO_SEGMENTS), sheet = HitDetailSheet.CheckWeight))

    @Test @Config(qualifiers = DARK)
    fun oldHitCheckWeightDark() = capture(loaded(figmaHit(segments = NO_SEGMENTS), sheet = HitDetailSheet.CheckWeight))

    // Sin dibujo (B6)

    @Test @Config(qualifiers = LIGHT)
    fun loadingLight() = capture(HitDetailUiState())

    @Test @Config(qualifiers = DARK)
    fun loadingDark() = capture(HitDetailUiState())

    @Test @Config(qualifiers = LIGHT)
    fun errorLight() = capture(single(HitDetailContent.Error(OFFLINE)))

    @Test @Config(qualifiers = DARK)
    fun errorDark() = capture(single(HitDetailContent.Error(OFFLINE)))

    @Test @Config(qualifiers = LIGHT)
    fun pendingLight() = capture(loaded(figmaHit(isOwn = true, status = HitStatus.Pending)))

    @Test @Config(qualifiers = LIGHT)
    fun videoLoadingLight() = capture(loaded()) { StillHitVideo(isLoading = true) }

    @Test @Config(qualifiers = LIGHT)
    fun videoErrorLight() = capture(loaded()) { StillHitVideo(failed = true) }

    @Test @Config(qualifiers = LIGHT)
    fun reportLight() = capture(loaded(sheet = HitDetailSheet.Report))

    @Test @Config(qualifiers = DARK)
    fun reportDark() = capture(loaded(sheet = HitDetailSheet.Report))

    @Test @Config(qualifiers = LIGHT)
    fun reportSelectedLight() =
        capture(loaded(sheet = HitDetailSheet.Report, report = ReportFormState(reason = ReportReason.InappropriateContent)))

    // «Otro motivo» con el comentario opcional (Q28, sin dibujo)

    @Test @Config(qualifiers = LIGHT)
    fun reportOtherLight() =
        capture(loaded(sheet = HitDetailSheet.Report, report = ReportFormState(reason = ReportReason.Other)))

    @Test @Config(qualifiers = DARK)
    fun reportOtherDark() =
        capture(loaded(sheet = HitDetailSheet.Report, report = ReportFormState(reason = ReportReason.Other)))

    @Test @Config(qualifiers = LIGHT)
    fun reportOtherCommentLight() = capture(loaded(sheet = HitDetailSheet.Report, report = OTHER_WITH_COMMENT))

    @Test @Config(qualifiers = DARK)
    fun reportOtherCommentDark() = capture(loaded(sheet = HitDetailSheet.Report, report = OTHER_WITH_COMMENT))

    @Test @Config(qualifiers = LIGHT)
    fun notFoundLight() = capture(HitDetailUiState(notFound = true))

    private companion object {
        const val LIGHT = "es-rES-w390dp-h844dp-xxhdpi"
        const val DARK = "es-rES-w390dp-h844dp-night-xxhdpi"
        const val TALL = "es-rES-w411dp-h919dp-xxhdpi"
        const val TALL_DARK = "es-rES-w411dp-h919dp-night-xxhdpi"
        const val SHORT = "es-rES-w360dp-h640dp-xxhdpi"
        val NO_SEGMENTS = Segments(0.0, 0.0, 0.0)
        val OTHER_WITH_COMMENT = ReportFormState(reason = ReportReason.Other, comment = "El vídeo no es suyo")
        val OFFLINE = UiError(
            title = "Sin conexión",
            message = "Revisa tu conexión a internet. Te mostraremos los datos en cuanto vuelvas.",
            offline = true,
        )
    }
}
