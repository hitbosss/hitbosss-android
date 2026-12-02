package com.hitbosss.presentation.feature.metrics

import androidx.activity.ComponentActivity
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.roundToIntRect
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performSemanticsAction
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import coil.Coil
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import com.hitbosss.core.network.UiError
import com.hitbosss.domain.model.MeasureSystem
import com.hitbosss.domain.model.ProgressPhoto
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
import java.time.LocalDate
import java.time.ZoneOffset

/**
 * Progreso › Físico › Evolución visual (Metricas/Fisico/Flujos 13 y 14, marcos de 390 de ancho) en el shell, con la
 * página desplazada como en el Figma, en claro y en oscuro: 13.1/14.1 (Individual), 13.2 (hoja «Añadir foto de
 * progreso»), 13.4 (la foto nueva del 15 jun 2026), 13.5 (sin fotos, dentro de la tarjeta), 14.2 (Comparado: primera y
 * última), 14.3 (con la miniatura del 14 dic 2025) y 13.6 con la cámara («Necesitamos tu cámara»). 13.3 (hoja «Galería») no se hace: es el selector del sistema (B23).
 * Sin dibujo (B6): subiendo, una sola foto (sin «Individual | Comparado»), sección cargando, sin conexión y con error.
 * Las fotos son la imagen sintética de los tests (sin red). Sin Figma (D9, como iOS): el menú de una foto (Individual,
 * subiendo y Comparado), el diálogo «¿Eliminar esta foto?» y la hoja «Reemplazar foto».
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ProgressPhotosScreenshotTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Before
    fun setUp() = Coil.setImageLoader(hbTestImageLoader(compose.activity))

    @After
    fun tearDown() = Coil.reset()

    private val data = PhysicalData(MeasureSystem.Metric, height = 178.0, weight = 81.2, fatMass = 14.4536, muscle = 38.9)

    private fun noon(y: Int, m: Int, d: Int) = LocalDate.of(y, m, d).atTime(12, 0).toEpochSecond(ZoneOffset.UTC)

    private fun photo(id: Long, takenAt: Long) = ProgressPhoto(id, HbTestImages.PHOTO, takenAt, 81.2, 14.4536, 38.9)

    /** Las 6 del Figma (6 pasos en el Page Indicator, 6 miniaturas): de 12 oct 2025 a 28 feb 2026. */
    private val six = listOf(
        photo(1, noon(2025, 10, 12)),
        photo(2, noon(2025, 11, 9)),
        photo(3, noon(2025, 12, 14)),
        photo(4, noon(2026, 1, 11)),
        photo(5, noon(2026, 2, 1)),
        photo(6, noon(2026, 2, 28)),
    )

    /** «Hoy» fijo para la tarjeta de Estadísticas, que por defecto toma `LocalDate.now()` (F15.20). */
    private val stats = PhysicalSection.Ready(PhysicalStats(today = LocalDate.of(2026, 11, 25), zone = ZoneOffset.UTC))

    private fun state(
        photos: PhysicalSection<PhysicalPhotos> = PhysicalSection.Ready(PhysicalPhotos(six)),
        view: PhotoView = PhotoView(),
        sheet: PhysicalSheet? = null,
        uploading: Boolean = false,
    ) = ProgressUiState(
        physical = PhysicalContent.Loaded(data, stats = stats, photos = photos),
        sheet = sheet,
        photoView = view,
        uploadingPhoto = uploading,
    )

    /**
     * [titleTop]: dónde queda el texto «EVOLUCIÓN VISUAL» desde arriba del marco (188 en el Flujo 13 y en 14.1; 206 en
     * 14.2 y 14.3, que están menos desplazados); `null`, sin desplazar (13.6, que no tiene la sección).
     */
    private fun capture(
        state: ProgressUiState,
        titleTop: Int? = FLOW_13_TITLE_TOP,
        screen: Boolean = false,
        menuOn: String? = null,
    ) {
        val shown = mutableStateOf(state.copy(sheet = null, photoDeletion = null))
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
        titleTop?.let { scrollToVisual(it) }
        // El menú se ancla a la foto ya desplazada (sus límites en la ventana, como al mantenerla pulsada).
        val target = menuOn?.let { description ->
            val bounds = compose.onAllNodesWithContentDescription(description)[0].fetchSemanticsNode().boundsInWindow
            val photo = (state.physical as PhysicalContent.Loaded).photos.let { (it as PhysicalSection.Ready).value.photos }.last()
            state.copy(photoMenu = PhotoMenu(photo, bounds.roundToIntRect()))
        } ?: state
        if (shown.value != target) {
            shown.value = target
            compose.mainClock.advanceTimeBy(2_000)
        }
        compose.waitForIdle()
        if (screen) captureScreenRoboImage() else compose.onRoot().captureRoboImage()
    }

    /** Desplaza Físico hasta que el título «EVOLUCIÓN VISUAL» queda a [titleTop] dp de arriba (como en el marco; fuera de la vista `boundsInRoot` sale recortado: se usa la posición). */
    private fun scrollToVisual(titleTop: Int) {
        val density = compose.activity.resources.displayMetrics.density
        val scroller = compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange), useUnmergedTree = true)
        val title = compose.onNodeWithText("Evolución visual", ignoreCase = true, useUnmergedTree = true)
            .fetchSemanticsNode().positionInRoot.y
        scroller.performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, title - titleTop * density) }
        compose.mainClock.advanceTimeBy(1_000)
    }

    // Flujo 13 · Subir una foto (y 14.1)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun individual() = capture(state())

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun individualOscuro() = capture(state())

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun hojaAnadirFoto() = capture(state(sheet = PhysicalSheet.AddPhoto), screen = true)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun hojaAnadirFotoOscuro() = capture(state(sheet = PhysicalSheet.AddPhoto), screen = true)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun fotoNueva() = capture(state(PhysicalSection.Ready(PhysicalPhotos(six + photo(7, noon(2026, 6, 15))))))

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun sinFotos() = capture(state(PhysicalSection.Ready(PhysicalPhotos())))

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun sinFotosOscuro() = capture(state(PhysicalSection.Ready(PhysicalPhotos())))

    /** 13.6 con la cámara (B23: la galería no pide permiso): «Necesitamos tu cámara» bajo el selector. */
    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun permisoCamara() = capture(state().copy(cameraPermission = true), titleTop = null)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun permisoCamaraOscuro() = capture(state().copy(cameraPermission = true), titleTop = null)

    // Flujo 14 · Comparar una foto con otra

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun comparado() = capture(state(view = PhotoView(PhotoMode.Compare)), FLOW_14_TITLE_TOP)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun comparadoOscuro() = capture(state(view = PhotoView(PhotoMode.Compare)), FLOW_14_TITLE_TOP)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun comparadoOtraMiniatura() = capture(state(view = PhotoView(PhotoMode.Compare, left = 2)), FLOW_14_TITLE_TOP)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun comparadoOtraMiniaturaOscuro() = capture(state(view = PhotoView(PhotoMode.Compare, left = 2)), FLOW_14_TITLE_TOP)

    // Sin dibujo (B6)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun subiendo() = capture(state(uploading = true))

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun unaFoto() = capture(state(PhysicalSection.Ready(PhysicalPhotos(six.take(1)))))

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun fotosCargando() = capture(state(PhysicalSection.Loading))

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun fotosSinConexion() = capture(state(PhysicalSection.Error(UiError("Sin conexión", "Sin red", offline = true))))

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun fotosSinConexionOscuro() = capture(state(PhysicalSection.Error(UiError("Sin conexión", "Sin red", offline = true))))

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun fotosError() =
        capture(state(PhysicalSection.Error(UiError("Algo ha fallado", "Inténtalo de nuevo en unos segundos."))))

    // Reemplazar y borrar una foto (D9, sin Figma: menú con la tarjeta de «Menú · Hit», Dialog Destructive y la hoja)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun menuFoto() = capture(state(), screen = true, menuOn = LAST_PHOTO)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun menuFotoOscuro() = capture(state(), screen = true, menuOn = LAST_PHOTO)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun menuFotoSubiendo() = capture(state(uploading = true), screen = true, menuOn = LAST_PHOTO)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun menuFotoComparado() =
        capture(state(view = PhotoView(PhotoMode.Compare)), FLOW_14_TITLE_TOP, screen = true, menuOn = LAST_PHOTO)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun dialogoEliminarFoto() = capture(state().copy(photoDeletion = six.last()), screen = true)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun dialogoEliminarFotoOscuro() = capture(state().copy(photoDeletion = six.last()), screen = true)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun hojaReemplazarFoto() = capture(state(sheet = PhysicalSheet.ReplacePhoto(six.last())), screen = true)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun hojaReemplazarFotoOscuro() = capture(state(sheet = PhysicalSheet.ReplacePhoto(six.last())), screen = true)

    private companion object {
        const val LAST_PHOTO = "Foto del 28 feb 2026"
        const val FLOW_13_TITLE_TOP = 188
        const val FLOW_14_TITLE_TOP = 206
    }
}
