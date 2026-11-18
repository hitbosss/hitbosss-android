package com.hitbosss.presentation.designsystem.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.ComponentDialog
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.AccessibilityManager
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.SemanticsPropertiesAndroid
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertTouchHeightIsEqualTo
import androidx.compose.ui.test.assertTouchWidthIsEqualTo
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hitbosss.BuildConfig
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.LightHbColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Comportamiento de los avisos del DS (F1.8a): Alert (lectura, aspa, medidas), Toast y su host (acción, cola, plazos de B31
 * y de accesibilidad, anuncio, medidas, posición sobre la barra de pestañas, la barra del sistema, el teclado y la zona
 * de apoyo de una pantalla, F3.1) y
 * Dialog (botones, atrás, velo, medidas, ventana, testTags y «Quitar animaciones»).
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
class HbNoticesTest {

    /** Escala de animaciones del sistema: 0 = «Quitar animaciones». */
    private val motion = object : MotionDurationScale {
        override var scaleFactor = 1f
    }

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>(effectContext = motion)

    private fun hasRole(role: Role) = SemanticsMatcher.expectValue(SemanticsProperties.Role, role)

    private val politeLiveRegion = SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite)

    private fun bounds(tag: String): Rect = compose.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot

    /** Color en (x, y) dp de la vista raíz pintada en un `Bitmap`. */
    private fun pixelAt(xDp: Float, yDp: Float): Int {
        compose.waitForIdle()
        val root = compose.activity.findViewById<View>(android.R.id.content)
        val bitmap = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888).also { root.draw(Canvas(it)) }
        return bitmap.getPixel((xDp * DENSITY).toInt(), (yDp * DENSITY).toInt())
    }

    private fun assertColor(expected: Int, actual: Int, tolerance: Int = 6) {
        val channels = listOf(16, 8, 0).map { shift -> abs((expected shr shift and 0xFF) - (actual shr shift and 0xFF)) }
        assertTrue("esperado %08X, pintado %08X".format(expected, actual), channels.all { it <= tolerance })
    }

    // --- Alert ---

    private var closed = 0

    @Test
    fun `el aviso lee titulo y mensaje juntos sin mover el foco y el aspa es un boton Cerrar`() {
        compose.setContent {
            HbTheme {
                HbAlert(HbAlertType.Success, "Hit verificado", message = MESSAGE, onClose = { closed++ })
            }
        }

        compose.onNodeWithText("Hit verificado").assert(hasText(MESSAGE)).assert(politeLiveRegion)
        compose.onNodeWithContentDescription("Cerrar").assert(hasRole(Role.Button)).performClick()
        assertEquals(1, closed)
    }

    @Test
    fun `sin onClose el aviso no tiene aspa`() {
        compose.setContent { HbTheme { HbAlert(HbAlertType.Info, "IMC bajo", message = MESSAGE) } }

        compose.onNodeWithText("IMC bajo").assertExists()
        compose.onNodeWithContentDescription("Cerrar").assertDoesNotExist()
    }

    @Test
    fun `el aviso mide 74 con dos lineas y el aspa se toca en 48 centrada a 26 del borde derecho y 22 del superior`() {
        compose.setContent {
            HbTheme {
                Box(Modifier.padding(16.dp)) {
                    HbAlert(
                        type = HbAlertType.Error,
                        title = "Hit verificado",
                        modifier = Modifier.testTag("alert").width(358.dp),
                        message = MESSAGE,
                        onClose = {},
                    )
                }
            }
        }

        compose.onNodeWithTag("alert").assertHeightIsEqualTo(74.dp)
        val alert = bounds("alert")
        val close = compose.onNodeWithContentDescription("Cerrar")
            .assertTouchWidthIsEqualTo(48.dp)
            .assertTouchHeightIsEqualTo(48.dp)
            .fetchSemanticsNode().boundsInRoot
        assertEquals(alert.right - 26 * DENSITY, close.center.x, 1f)
        assertEquals(alert.top + 22 * DENSITY, close.center.y, 1f)
    }

    @Test
    fun `un aviso de solo titulo mide 44, icono de 20 y 12 arriba y abajo, aunque lleve aspa`() {
        compose.setContent {
            HbTheme {
                Box(Modifier.padding(16.dp)) {
                    HbAlert(HbAlertType.Warning, "Revisa el peso", Modifier.testTag("alert").width(358.dp), onClose = {})
                }
            }
        }

        compose.onNodeWithTag("alert").assertHeightIsEqualTo(44.dp)
    }

    @Test
    fun `el aspa del aviso va en content secondary`() {
        compose.setContent {
            HbTheme {
                Box(Modifier.padding(16.dp)) {
                    HbAlert(HbAlertType.Success, "Hit verificado", Modifier.width(358.dp), message = MESSAGE, onClose = {})
                }
            }
        }

        // Cruce de las dos líneas del aspa (su centro): 16 + 358 − 26, 16 + 22.
        assertColor(LightHbColors.contentSecondary.toArgb(), pixelAt(348f, 38f))
    }

    // --- Toast ---

    private var result: SnackbarResult? = null

    /** Host abajo en una pantalla vacía, sin insets, y un Toast en cola. */
    private fun showToast(
        visuals: HbToastVisuals,
        accessibility: AccessibilityManager? = null,
        windowInsets: WindowInsets = WindowInsets(0),
    ) {
        compose.setContent {
            HbTheme {
                val state = remember { SnackbarHostState() }
                LaunchedEffect(Unit) { result = state.showSnackbar(visuals) }
                val content = @Composable {
                    Box(Modifier.fillMaxSize()) {
                        HbToastHost(state, Modifier.align(Alignment.BottomCenter), windowInsets = windowInsets)
                    }
                }
                if (accessibility != null) {
                    CompositionLocalProvider(LocalAccessibilityManager provides accessibility, content = content)
                } else {
                    content()
                }
            }
        }
    }

    /** El Toast que se ve (la caja con el anuncio que pone `SnackbarHost`), en px de la raíz. */
    private fun toastBounds(): Rect =
        compose.onNode(politeLiveRegion, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot

    @Test
    fun `tocar la accion del toast la ejecuta, lo cierra y showHbToast devuelve ActionPerformed`() {
        compose.setContent {
            HbTheme {
                val state = remember { SnackbarHostState() }
                LaunchedEffect(Unit) {
                    result = state.showHbToast(HbToastType.Error, "No se ha podido subir el vídeo", actionLabel = "Reintentar")
                }
                Box(Modifier.fillMaxSize()) { HbToastHost(state, Modifier.align(Alignment.BottomCenter)) }
            }
        }

        compose.onNodeWithText("REINTENTAR").assert(hasRole(Role.Button)).assertTouchHeightIsEqualTo(48.dp).performClick()
        compose.waitForIdle()
        assertEquals(SnackbarResult.ActionPerformed, result)
        compose.onNodeWithText("No se ha podido subir el vídeo").assertDoesNotExist()
    }

    @Test
    fun `el toast sin accion se va a los 4 s`() {
        compose.mainClock.autoAdvance = false
        showToast(HbToastVisuals(HbToastType.Success, "Registro actualizado"))

        compose.mainClock.advanceTimeBy(100)
        compose.onNodeWithText("Registro actualizado").assertExists()
        compose.mainClock.advanceTimeBy(3_800)
        compose.onNodeWithText("Registro actualizado").assertExists()
        compose.mainClock.advanceTimeBy(1_000)
        compose.onNodeWithText("Registro actualizado").assertDoesNotExist()
        assertEquals(SnackbarResult.Dismissed, result)
    }

    @Test
    fun `el toast con accion se va a los 8 s y no a los 10 de M3`() {
        compose.mainClock.autoAdvance = false
        showToast(HbToastVisuals(HbToastType.Error, "No se ha podido guardar el peso", actionLabel = "Reintentar"))

        compose.mainClock.advanceTimeBy(7_900)
        compose.onNodeWithText("No se ha podido guardar el peso").assertExists()
        compose.mainClock.advanceTimeBy(1_000)
        compose.onNodeWithText("No se ha podido guardar el peso").assertDoesNotExist()
    }

    @Test
    fun `el toast espera el tiempo de lectura de accesibilidad si es mayor`() {
        val askedForControls = mutableListOf<Boolean>()
        val accessibility = object : AccessibilityManager {
            override fun calculateRecommendedTimeoutMillis(
                originalTimeoutMillis: Long,
                containsIcons: Boolean,
                containsText: Boolean,
                containsControls: Boolean,
            ): Long {
                askedForControls += containsControls
                return maxOf(originalTimeoutMillis, 20_000L)
            }
        }
        compose.mainClock.autoAdvance = false
        showToast(HbToastVisuals(HbToastType.Error, "No se ha podido guardar el peso", actionLabel = "Reintentar"), accessibility)

        compose.mainClock.advanceTimeBy(19_000)
        compose.onNodeWithText("No se ha podido guardar el peso").assertExists()
        compose.mainClock.advanceTimeBy(2_000)
        compose.onNodeWithText("No se ha podido guardar el peso").assertDoesNotExist()
        assertTrue("con acción pide el tiempo de un aviso con controles", askedForControls.all { it } && askedForControls.isNotEmpty())
    }

    @Test
    fun `un toast sin plazo se queda hasta que se toca la accion`() {
        compose.mainClock.autoAdvance = false
        showToast(
            HbToastVisuals(HbToastType.Info, "Sin conexión", actionLabel = "OK", duration = SnackbarDuration.Indefinite),
        )

        compose.mainClock.advanceTimeBy(60_000)
        compose.onNodeWithText("Sin conexión").assertExists()
    }

    @Test
    fun `el toast se anuncia sin mover el foco`() {
        showToast(HbToastVisuals(HbToastType.Success, "Hit publicado en el ranking", duration = SnackbarDuration.Indefinite))

        compose.onNode(politeLiveRegion and hasAnyDescendant(hasText("Hit publicado en el ranking")), useUnmergedTree = true)
            .assertExists()
    }

    @Test
    fun `el toast mide 48 con una o dos lineas y crece con tres`() {
        compose.setContent {
            HbTheme {
                Column {
                    HbToastContent(HbToastType.Success, "Registro actualizado", Modifier.testTag("one").width(358.dp))
                    HbToastContent(
                        type = HbToastType.Error,
                        message = "No se ha podido subir el vídeo",
                        modifier = Modifier.testTag("two").width(358.dp),
                        actionLabel = "Reintentar",
                    )
                    HbToastContent(
                        type = HbToastType.Error,
                        message = "No se ha podido eliminar la cuenta. Inténtalo más tarde o escríbenos desde Soporte",
                        modifier = Modifier.testTag("three").width(358.dp),
                        actionLabel = "Reintentar",
                    )
                }
            }
        }

        compose.onNodeWithTag("one").assertHeightIsEqualTo(48.dp)
        compose.onNodeWithTag("two").assertHeightIsEqualTo(48.dp)
        compose.onNodeWithTag("three").assertHeightIsEqualTo(68.dp)
    }

    @Test
    fun `el mensaje empieza a 52, la accion acaba a 20 del borde y la franja es del color del tipo`() {
        compose.setContent {
            HbTheme {
                Column {
                    HbToastContent(HbToastType.Success, "Hit publicado en el ranking", Modifier.testTag("toast").width(358.dp), actionLabel = "Ver")
                    HbToastContent(HbToastType.Error, "Error", Modifier.width(358.dp))
                    HbToastContent(HbToastType.Info, "Info", Modifier.width(358.dp), icon = HbIcons.WifiOff)
                }
            }
        }

        val toast = bounds("toast")
        val message = compose.onNodeWithText("Hit publicado en el ranking").fetchSemanticsNode().boundsInRoot
        val action = compose.onNodeWithText("VER", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        assertEquals(toast.left + 52 * DENSITY, message.left, 1f)
        assertEquals(toast.right - 20 * DENSITY, action.right, 3f)
        assertColor(LightHbColors.contentSuccess.toArgb(), pixelAt(2f, 24f))
        assertColor(LightHbColors.bgError.toArgb(), pixelAt(2f, 72f))
        assertColor(LightHbColors.bgBrand.toArgb(), pixelAt(2f, 120f))
        assertColor(LightHbColors.bgInverse.toArgb(), pixelAt(10f, 24f))
    }

    @Test
    fun `sin barra el toast queda 10 por encima de la barra del sistema y a 16 de los lados`() {
        showToast(
            HbToastVisuals(HbToastType.Success, "Registro actualizado", duration = SnackbarDuration.Indefinite),
            windowInsets = WindowInsets(bottom = 34.dp),
        )

        val toast = toastBounds()
        assertEquals((844 - 34 - 10) * DENSITY, toast.bottom, 1f)
        assertEquals(16 * DENSITY, toast.left, 1f)
        assertEquals(358 * DENSITY, toast.width, 1f)
    }

    @Test
    fun `con el teclado abierto el toast sube por encima del teclado`() {
        showToast(
            HbToastVisuals(HbToastType.Success, "Registro actualizado", duration = SnackbarDuration.Indefinite),
            windowInsets = WindowInsets(bottom = 300.dp),
        )

        assertEquals((844 - 300 - 10) * DENSITY, toastBounds().bottom, 1f)
    }

    /** `Scaffold` con la barra de pestañas (80 + 16 de gestos) y el host en su hueco, con [hostInsets]. */
    private fun showToastOverTabBar(hostInsets: WindowInsets) {
        compose.setContent {
            HbTheme {
                val state = remember { SnackbarHostState() }
                LaunchedEffect(Unit) {
                    state.showSnackbar(
                        HbToastVisuals(HbToastType.Error, "No se ha podido guardar el peso", duration = SnackbarDuration.Indefinite),
                    )
                }
                Scaffold(
                    bottomBar = {
                        HbNavigationBar(
                            selected = HbMainTab.Progress,
                            onSelect = {},
                            modifier = Modifier.testTag("bar"),
                            windowInsets = WindowInsets(bottom = 16.dp),
                        )
                    },
                    snackbarHost = { HbToastHost(state, windowInsets = hostInsets) },
                    contentWindowInsets = WindowInsets(bottom = 16.dp),
                ) { padding -> Box(Modifier.padding(padding)) }
            }
        }
        compose.waitForIdle()
    }

    @Test
    fun `en el Scaffold el toast queda 10 por encima de la barra de pestanas sin volver a sumar la barra del sistema`() {
        showToastOverTabBar(hostInsets = WindowInsets(bottom = 16.dp))

        assertEquals(bounds("bar").top - 10 * DENSITY, toastBounds().bottom, 1f)
    }

    @Test
    fun `en el Scaffold con el teclado mas alto que la barra el toast sube por encima del teclado`() {
        showToastOverTabBar(hostInsets = WindowInsets(bottom = 300.dp))

        assertEquals((844 - 300 - 10) * DENSITY, toastBounds().bottom, 1f)
    }

    /**
     * `Scaffold` sin barra (como el shell en Acceso) con una zona de apoyo de 136 a 32 del borde inferior
     * ([hbToastAnchor], la de los botones de LOG-01.2) mientras [anchorShown], y el host con la barra del sistema de 16.
     */
    private fun showToastAboveAnchor(anchorShown: () -> Boolean) {
        compose.setContent {
            HbTheme {
                val anchors = remember { HbToastAnchors() }
                val state = remember { SnackbarHostState() }
                LaunchedEffect(Unit) {
                    state.showSnackbar(
                        HbToastVisuals(HbToastType.Info, "Tu sesión ha expirado", duration = SnackbarDuration.Indefinite),
                    )
                }
                CompositionLocalProvider(LocalHbToastAnchors provides anchors) {
                    Scaffold(
                        snackbarHost = {
                            HbToastHost(state, windowInsets = WindowInsets(bottom = 16.dp).union(anchors.insets))
                        },
                        contentWindowInsets = WindowInsets(0),
                    ) { padding ->
                        Box(Modifier.fillMaxSize().padding(padding)) {
                            if (anchorShown()) {
                                Box(
                                    Modifier
                                        .align(Alignment.BottomCenter)
                                        .padding(bottom = 32.dp)
                                        .fillMaxWidth()
                                        .height(136.dp)
                                        .testTag("anchor")
                                        .hbToastAnchor(),
                                )
                            }
                        }
                    }
                }
            }
        }
        compose.waitForIdle()
    }

    @Test
    fun `con una zona de apoyo el toast queda 10 por encima de ella y sin ella vuelve sobre la barra del sistema`() {
        var anchorShown by mutableStateOf(true)
        showToastAboveAnchor { anchorShown }

        assertEquals(bounds("anchor").top - 10 * DENSITY, toastBounds().bottom, 1f)
        assertEquals((844 - 32 - 136 - 10) * DENSITY, toastBounds().bottom, 1f)

        anchorShown = false
        compose.waitForIdle()
        assertEquals((844 - 16 - 10) * DENSITY, toastBounds().bottom, 1f)
    }

    /** Fuera del shell (capturas de una pantalla suelta) no hay [LocalHbToastAnchors]: no falla. */
    @Test
    fun `sin el shell la zona de apoyo no hace nada`() {
        compose.setContent {
            HbTheme {
                Box(Modifier.fillMaxSize()) {
                    Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(100.dp).hbToastAnchor())
                }
            }
        }
        compose.waitForIdle()
    }

    @Test
    fun `dos toast seguidos salen de uno en uno y los 4 s del segundo cuentan desde que aparece`() {
        val results = mutableListOf<Pair<String, SnackbarResult>>()
        compose.mainClock.autoAdvance = false
        compose.setContent {
            HbTheme {
                val state = remember { SnackbarHostState() }
                LaunchedEffect(Unit) {
                    launch { results += "primero" to state.showHbToast(HbToastType.Success, "Registro actualizado") }
                    launch { results += "segundo" to state.showHbToast(HbToastType.Success, "Enlace copiado") }
                }
                Box(Modifier.fillMaxSize()) { HbToastHost(state, Modifier.align(Alignment.BottomCenter)) }
            }
        }

        compose.mainClock.advanceTimeBy(100)
        compose.onNodeWithText("Registro actualizado").assertExists()
        compose.onNodeWithText("Enlace copiado").assertDoesNotExist()
        // El primero se va a los 4 s y entra el segundo.
        compose.mainClock.advanceTimeBy(4_800)
        compose.onNodeWithText("Registro actualizado").assertDoesNotExist()
        compose.onNodeWithText("Enlace copiado").assertExists()
        // A los 7,9 s desde el principio el segundo lleva menos de 4 s en pantalla.
        compose.mainClock.advanceTimeBy(3_000)
        compose.onNodeWithText("Enlace copiado").assertExists()
        compose.mainClock.advanceTimeBy(1_000)
        compose.onNodeWithText("Enlace copiado").assertDoesNotExist()
        assertEquals(listOf("primero" to SnackbarResult.Dismissed, "segundo" to SnackbarResult.Dismissed), results)
    }

    @Test
    fun `un doble toque en la accion no falla y devuelve ActionPerformed`() {
        val results = mutableListOf<SnackbarResult>()
        compose.setContent {
            HbTheme {
                val state = remember { SnackbarHostState() }
                LaunchedEffect(Unit) {
                    results += state.showHbToast(HbToastType.Error, "No se ha podido subir el vídeo", actionLabel = "Reintentar")
                }
                Box(Modifier.fillMaxSize()) { HbToastHost(state, Modifier.align(Alignment.BottomCenter)) }
            }
        }

        compose.onNodeWithText("REINTENTAR").performTouchInput {
            click()
            advanceEventTime(100)
            click()
        }
        compose.waitForIdle()
        assertEquals(listOf(SnackbarResult.ActionPerformed), results)
    }

    /** Toast en una pantalla apaisada de 480 × 320 con la barra de 3 botones (48) a la derecha. */
    private fun showToastBesideSideNavigationBar(inScaffold: Boolean) {
        val sideBar = WindowInsets(right = 48.dp)
        compose.setContent {
            HbTheme {
                val state = remember { SnackbarHostState() }
                LaunchedEffect(Unit) {
                    state.showSnackbar(
                        HbToastVisuals(HbToastType.Success, "Registro actualizado", duration = SnackbarDuration.Indefinite),
                    )
                }
                if (inScaffold) {
                    Scaffold(
                        snackbarHost = { HbToastHost(state, windowInsets = sideBar) },
                        contentWindowInsets = sideBar,
                    ) { padding -> Box(Modifier.padding(padding)) }
                } else {
                    Box(Modifier.fillMaxSize()) {
                        HbToastHost(state, Modifier.align(Alignment.BottomCenter), windowInsets = sideBar)
                    }
                }
            }
        }
        compose.waitForIdle()
    }

    @Test
    @Config(qualifiers = "es-rES-w480dp-h320dp-xxhdpi")
    fun `en apaisado el toast se aparta una vez de la barra lateral del sistema`() {
        showToastBesideSideNavigationBar(inScaffold = false)

        val toast = toastBounds()
        assertEquals(16 * DENSITY, toast.left, 1f)
        assertEquals((480 - 48 - 16) * DENSITY, toast.right, 1f)
    }

    @Test
    @Config(qualifiers = "es-rES-w480dp-h320dp-xxhdpi")
    fun `en apaisado dentro de un Scaffold que ya lo aparta de la barra lateral no se aparta dos veces`() {
        showToastBesideSideNavigationBar(inScaffold = true)

        // A 16 de la barra lateral, no a 48 + 48 + 16. El `Scaffold` de M3 coloca el hueco del snackbar centrado en todo
        // el ancho y luego lo corre el inset izquierdo (aquí, 24 a cada lado del hueco de 432): a la izquierda quedan 40.
        val toast = toastBounds()
        assertEquals((480 - 48 - 16) * DENSITY, toast.right, 1f)
        assertTrue("a 16 o más del borde izquierdo (${toast.left / DENSITY} dp)", toast.left >= 16 * DENSITY - 1f)
    }

    @Test
    @Config(qualifiers = "es-rES-w800dp-h1280dp-xxhdpi")
    fun `en pantallas anchas el toast mide como mucho 448`() {
        showToast(HbToastVisuals(HbToastType.Success, "Registro actualizado", duration = SnackbarDuration.Indefinite))

        val toast = toastBounds()
        assertEquals(448 * DENSITY, toast.width, 1f)
        assertEquals(400 * DENSITY, toast.center.x, 1f)
    }

    // --- Dialog ---

    private var confirmed = 0
    private var dismissRequests = 0
    private var cancelled = 0

    private fun showDialog(
        type: HbDialogType = HbDialogType.Default,
        dismissText: String? = "Cancelar",
        separateCancel: Boolean = false,
        message: String = DIALOG_MESSAGE,
    ) {
        compose.setContent {
            HbTheme {
                HbDialog(
                    type = type,
                    title = "¿Quieres cerrar sesión?",
                    message = message,
                    confirmText = if (type == HbDialogType.Destructive) "Eliminar" else "Confirmar",
                    onConfirm = { confirmed++ },
                    onDismissRequest = { dismissRequests++ },
                    modifier = Modifier.testTag("dialog"),
                    dismissText = dismissText,
                    onDismiss = if (separateCancel) ({ cancelled++ }) else ({ dismissRequests++ }),
                )
            }
        }
        compose.waitForIdle()
    }

    private val dialogWindow get() = ShadowDialog.getLatestDialog().window!!

    @Test
    fun `el dialogo pinta el titulo en mayusculas y el mensaje, y cada boton avisa`() {
        showDialog()

        compose.onNodeWithText("¿QUIERES CERRAR SESIÓN?").assertExists()
        compose.onNodeWithText(DIALOG_MESSAGE).assertExists()
        compose.onNodeWithText("CONFIRMAR").assert(hasRole(Role.Button)).performClick()
        compose.onNodeWithText("CANCELAR").assert(hasRole(Role.Button)).performClick()
        assertEquals(1, confirmed)
        assertEquals(1, dismissRequests)
    }

    @Test
    fun `Cancelar llama a onDismiss si es distinto de onDismissRequest`() {
        showDialog(separateCancel = true)

        compose.onNodeWithText("CANCELAR").performClick()
        assertEquals(1, cancelled)
        assertEquals(0, dismissRequests)
    }

    @Test
    fun `atras cierra el dialogo`() {
        showDialog(HbDialogType.Destructive)

        compose.runOnUiThread { (ShadowDialog.getLatestDialog() as ComponentDialog).onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
        assertEquals(1, dismissRequests)
    }

    @Test
    fun `tocar el velo cierra el Default`() {
        showDialog(HbDialogType.Default)

        compose.onNode(isDialog()).performTouchInput { click(Offset(30f, 30f)) }
        assertEquals(1, dismissRequests)
    }

    @Test
    fun `tocar el velo no cierra el Destructive`() {
        showDialog(HbDialogType.Destructive)

        compose.onNode(isDialog()).performTouchInput { click(Offset(30f, 30f)) }
        assertEquals(0, dismissRequests)
    }

    @Test
    fun `tocar la tarjeta fuera de los botones no cierra el dialogo`() {
        showDialog(HbDialogType.Default)

        compose.onNodeWithText(DIALOG_MESSAGE).performClick()
        compose.onNodeWithTag("dialog").performTouchInput { click(Offset(10f, 10f)) }
        assertEquals(0, dismissRequests)
        assertEquals(0, confirmed)
    }

    @Test
    fun `la tarjeta mide 326 x 172 en Default y 326 x 216 en Destructive, centrada, y anuncia el titulo`() {
        showDialog(HbDialogType.Default)

        val paneTitle = SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, "¿Quieres cerrar sesión?")
        compose.onNodeWithTag("dialog").assert(paneTitle).assertWidthIsEqualTo(326.dp).assertHeightIsEqualTo(172.dp)
        val card = bounds("dialog")
        assertEquals(32 * DENSITY, card.left, 1f)
        assertEquals(336 * DENSITY, card.top, 1f)
    }

    @Test
    fun `la tarjeta Destructive mide 216 con el icono`() {
        showDialog(HbDialogType.Destructive)

        compose.onNodeWithTag("dialog").assertWidthIsEqualTo(326.dp).assertHeightIsEqualTo(216.dp)
    }

    @Test
    @Config(qualifiers = "es-rES-w800dp-h1280dp-xhdpi")
    fun `en pantallas anchas la tarjeta mide como mucho 360`() {
        showDialog()

        compose.onNodeWithTag("dialog").assertWidthIsEqualTo(360.dp)
    }

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi", fontScale = 2f)
    fun `con letra al 200 por cien y texto largo los botones siguen dentro de la tarjeta y el texto se desplaza`() {
        showDialog(HbDialogType.Destructive, message = LONG_DIALOG_MESSAGE)

        val card = bounds("dialog")
        assertTrue("la tarjeta cabe en la pantalla: $card", card.top >= 0f && card.bottom <= 844 * DENSITY)
        listOf("CANCELAR", "ELIMINAR").forEach { label ->
            val button = compose.onNodeWithText(label).fetchSemanticsNode().boundsInRoot
            assertTrue("$label dentro de la tarjeta: $button en $card", card.contains(button.topLeft) && card.contains(button.bottomRight))
        }
        // Las etiquetas no caben en media tarjeta: apilados a todo el ancho, la acción arriba y las zonas de 48 sin pisarse.
        val confirm = compose.onNodeWithText("ELIMINAR").assertWidthIsEqualTo(278.dp).fetchSemanticsNode().boundsInRoot
        val cancel = compose.onNodeWithText("CANCELAR").assertWidthIsEqualTo(278.dp).assertTouchHeightIsEqualTo(48.dp)
            .fetchSemanticsNode().boundsInRoot
        assertEquals(12 * DENSITY, cancel.top - confirm.bottom, 1f)
        val scrollable = compose.onNode(
            SemanticsMatcher.keyIsDefined(SemanticsActions.ScrollBy) and hasAnyDescendant(hasText(LONG_DIALOG_MESSAGE)),
            useUnmergedTree = true,
        ).fetchSemanticsNode()
        val range = scrollable.config[SemanticsProperties.VerticalScrollAxisRange]
        assertTrue("el texto no cabe y se desplaza (máximo ${range.maxValue()})", range.maxValue() > 0f)
    }

    @Test
    fun `los dos botones miden lo mismo con 8 entre ellos y se tocan en 48`() {
        showDialog()

        val cancel = compose.onNodeWithText("CANCELAR").assertWidthIsEqualTo(135.dp).assertHeightIsEqualTo(36.dp)
            .assertTouchHeightIsEqualTo(48.dp).fetchSemanticsNode().boundsInRoot
        val confirm = compose.onNodeWithText("CONFIRMAR").assertWidthIsEqualTo(135.dp)
            .assertTouchHeightIsEqualTo(48.dp).fetchSemanticsNode().boundsInRoot
        assertEquals(8 * DENSITY, confirm.left - cancel.right, 1f)
    }

    @Test
    fun `con un solo boton la accion ocupa todo el ancho`() {
        showDialog(dismissText = null)

        compose.onNodeWithText("CANCELAR").assertDoesNotExist()
        compose.onNodeWithText("CONFIRMAR").assertWidthIsEqualTo(278.dp)
    }

    @Test
    fun `la ventana del dialogo no tiene el velo del sistema y sus iconos siguen el tema`() {
        showDialog()

        assertEquals(0f, dialogWindow.attributes.dimAmount)
        val controller = WindowCompat.getInsetsController(dialogWindow, dialogWindow.decorView)
        assertTrue("claro: iconos oscuros", controller.isAppearanceLightStatusBars)
    }

    @OptIn(ExperimentalComposeUiApi::class)
    @Test
    fun `los testTag del dialogo salen como resource-id con DEV_HOOKS`() {
        showDialog()

        val resourceIds = SemanticsMatcher.expectValue(SemanticsPropertiesAndroid.TestTagsAsResourceId, true)
        compose.onAllNodes(resourceIds and hasAnyDescendant(hasTestTag("dialog")), useUnmergedTree = true)
            .assertCountEquals(if (BuildConfig.DEV_HOOKS) 1 else 0)
    }

    /** Opacidad del velo en (10, 10) dp, con la ventana del diálogo (sin fondo) pintada en un `Bitmap`. */
    private fun veloAlpha(): Int {
        val decor = dialogWindow.decorView
        val bitmap = Bitmap.createBitmap(decor.width, decor.height, Bitmap.Config.ARGB_8888)
        decor.draw(Canvas(bitmap))
        return bitmap.getPixel((10 * DENSITY).toInt(), (10 * DENSITY).toInt()) ushr 24
    }

    @Test
    fun `el velo entra con un fundido`() {
        compose.mainClock.autoAdvance = false
        showDialog()

        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeByFrame()
        val entering = veloAlpha()
        compose.mainClock.advanceTimeBy(1_000)
        val settled = veloAlpha()
        assertEquals("velo final = 56 %", 143, settled, 2)
        assertTrue("a los dos frames aún entra ($entering de $settled)", entering < settled * 0.6)
    }

    @Test
    fun `con Quitar animaciones el velo sale entero desde el primer frame`() {
        motion.scaleFactor = 0f
        compose.mainClock.autoAdvance = false
        showDialog()

        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeByFrame()
        assertEquals(143, veloAlpha(), 2)
    }

    private fun assertEquals(message: String, expected: Int, actual: Int, tolerance: Int) =
        assertTrue("$message: esperado $expected, pintado $actual", abs(expected - actual) <= tolerance)

    private fun assertEquals(expected: Int, actual: Int, tolerance: Int) = assertEquals("", expected, actual, tolerance)

    private companion object {
        const val DENSITY = 3f
        const val MESSAGE = "Tu levantamiento ya cuenta en el ranking global."
        const val DIALOG_MESSAGE = "Si mantienes tu sesión iniciada, podrás consultar el ranking más rápido."
        const val LONG_DIALOG_MESSAGE = "Se borrarán tu perfil, tus Hits y tu posición en el ranking. Esta acción " +
            "no se puede deshacer. Si solo quieres descansar, puedes cerrar sesión y volver cuando quieras: tus " +
            "marcas seguirán aquí esperándote. Si sigues adelante, perderás también el historial de progreso, las " +
            "fotos de tus registros y los objetivos que hayas marcado."
    }
}
