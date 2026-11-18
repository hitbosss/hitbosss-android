package com.hitbosss.presentation.designsystem.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onChildren
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.hitbosss.presentation.designsystem.theme.DarkHbColors
import org.junit.Assert.assertEquals
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hitbosss.presentation.designsystem.HbSheet
import com.hitbosss.presentation.designsystem.theme.LightHbColors
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs

/**
 * Comportamiento de los estados del DS (F1.8b): giro del Spinner (suelto y dentro de [HbButton]) con y sin «Quitar
 * animaciones» y su semántica; valor, porcentaje, relleno y animación de la Progress Bar; semántica, medidas y brillo
 * del Skeleton (también con «Quitar animaciones»); textos, lectura, acciones y medidas del Empty State. Se pinta la
 * vista raíz en un `Bitmap` con el reloj parado (`captureToImage` no termina con el reloj parado).
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
class HbStatesTest {

    /** Escala de animaciones del sistema: 0 = «Quitar animaciones». */
    private val motion = object : MotionDurationScale {
        override var scaleFactor = 1f
    }

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>(effectContext = motion)

    private fun drawRoot(): Bitmap {
        compose.waitForIdle()
        val root = compose.activity.findViewById<View>(android.R.id.content)
        return Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888).also { root.draw(Canvas(it)) }
    }

    private fun Bitmap.at(xDp: Float, yDp: Float): Int = getPixel((xDp * DENSITY).toInt(), (yDp * DENSITY).toInt())

    private fun bounds(tag: String): Rect = compose.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot

    private fun assertColor(message: String, expected: Int, actual: Int, tolerance: Int = 8) {
        val channels = listOf(16, 8, 0).map { shift ->
            abs((expected shr shift and 0xFF) - (actual shr shift and 0xFF))
        }
        val detail = "esperado %06X, pintado %06X".format(expected and 0xFFFFFF, actual and 0xFFFFFF)
        assertTrue("$message: $detail", channels.all { it <= tolerance })
    }

    // --- Spinner ---

    /** Spinner L de marca en (0, 0) del lienzo blanco, reloj parado; devuelve el color a las 10:30 tras [millis] ms. */
    private fun spinnerAtHalfPastTen(millis: Long): Int {
        compose.mainClock.autoAdvance = false
        compose.setContent { HbSheet(100.dp, 100.dp) { HbSpinner(size = HbSpinnerSize.L) } }
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeBy(millis)
        // Anillo de 40 con trazo de 3: radio 18,5 desde el centro (20, 20); las 10:30 caen en la pista en reposo.
        return drawRoot().at(20f - 18.5f * HALF_SQRT2, 20f - 18.5f * HALF_SQRT2)
    }

    private val brandTrack = LightHbColors.contentBrand.copy(alpha = 0.2f).compositeOver(Color.White).toArgb()
    private val brand = LightHbColors.contentBrand.toArgb()

    @Test
    fun `el spinner gira un cuarto de vuelta en 200 ms`() {
        assertColor("a las 10:30, tras 200 ms ya pasa el arco", brand, spinnerAtHalfPastTen(200))
    }

    @Test
    fun `en reposo el arco va de las 12 a las 9 y la pista ocupa el cuarto que falta`() {
        motion.scaleFactor = 0f
        assertColor("a las 10:30, la pista", brandTrack, spinnerAtHalfPastTen(0))
    }

    @Test
    fun `con Quitar animaciones el spinner no gira`() {
        motion.scaleFactor = 0f
        assertColor("a las 10:30 tras 200 ms sigue la pista", brandTrack, spinnerAtHalfPastTen(200))
    }

    @Test
    fun `con Quitar animaciones el spinner no gira en ningun frame`() {
        motion.scaleFactor = 0f
        compose.mainClock.autoAdvance = false
        compose.setContent { HbSheet(100.dp, 100.dp) { HbSpinner(size = HbSpinnerSize.L) } }
        repeat(60) { frame ->
            compose.mainClock.advanceTimeByFrame()
            val halfPastTen = drawRoot().at(20f - 18.5f * HALF_SQRT2, 20f - 18.5f * HALF_SQRT2)
            assertColor("frame ${frame + 1}", brandTrack, halfPastTen)
        }
    }

    /** Botón L cargando en el lienzo; color a las 10:30 de su spinner (20 de diámetro, trazo 2) tras [millis] ms. */
    private fun buttonSpinnerAtHalfPastTen(millis: Long): Int {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            HbSheet(390.dp, 100.dp) {
                Box(Modifier.padding(16.dp)) { HbButton("Grabar Hit", {}, Modifier.testTag("button"), loading = true) }
            }
        }
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeBy(millis)
        val bitmap = drawRoot()
        val center = bounds("button").center
        val radius = 9f * HALF_SQRT2
        return bitmap.at(center.x / DENSITY - radius, center.y / DENSITY - radius)
    }

    private val onBrandTrack = Color.White.copy(alpha = 0.2f).compositeOver(LightHbColors.bgBrand).toArgb()

    @Test
    fun `el spinner del boton cargando gira`() {
        assertColor("a las 10:30, tras 200 ms ya pasa el arco", Color.White.toArgb(), buttonSpinnerAtHalfPastTen(200))
    }

    @Test
    fun `con Quitar animaciones el spinner del boton cargando no gira`() {
        motion.scaleFactor = 0f
        assertColor("a las 10:30 tras 200 ms sigue la pista", onBrandTrack, buttonSpinnerAtHalfPastTen(200))
    }

    @Test
    fun `el spinner se anuncia como Cargando y progreso indeterminado y mide lo de su tamano`() {
        compose.setContent {
            HbSheet(200.dp, 100.dp) {
                Box { HbSpinner(Modifier.testTag("spinner"), size = HbSpinnerSize.S) }
            }
        }

        val indeterminate = ProgressBarRangeInfo.Indeterminate
        compose.onNodeWithTag("spinner")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.ContentDescription, listOf("Cargando")))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.ProgressBarRangeInfo, indeterminate))
            .assertWidthIsEqualTo(16.dp)
            .assertHeightIsEqualTo(16.dp)
    }

    @Test
    fun `apretado por el padre el spinner encoge como un circulo centrado, no como un ovalo`() {
        motion.scaleFactor = 0f
        compose.setContent {
            HbSheet(100.dp, 100.dp) { Box(Modifier.size(40.dp, 24.dp)) { HbSpinner(size = HbSpinnerSize.L) } }
        }

        val bitmap = drawRoot()
        // Círculo de 24 centrado en la caja de 40 × 24 (de x 8 a 32), trazo 3: a las 3 está el arco.
        assertColor("a las 3 del círculo de 24", brand, bitmap.at(30.5f, 12f))
        assertColor("donde llegaría un óvalo de 40", Color.White.toArgb(), bitmap.at(2f, 12f), tolerance = 2)
    }

    @Test
    fun `los tres tamanos del spinner miden 16, 24 y 40`() {
        compose.setContent {
            HbSheet(200.dp, 100.dp) {
                HbSpinnerSize.entries.forEachIndexed { i, size ->
                    Box(Modifier.padding(start = (i * 50).dp).width(48.dp)) {
                        HbSpinner(Modifier.testTag(size.name), size = size)
                    }
                }
            }
        }

        listOf(16.dp, 24.dp, 40.dp).zip(HbSpinnerSize.entries).forEach { (diameter, size) ->
            compose.onNodeWithTag(size.name).assertWidthIsEqualTo(diameter).assertHeightIsEqualTo(diameter)
        }
    }


    // --- Progress Bar ---

    private fun hasRange(current: Float) =
        SemanticsMatcher.expectValue(SemanticsProperties.ProgressBarRangeInfo, ProgressBarRangeInfo(current, 0f..1f))

    private fun hasState(state: String) = SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, state)

    @Test
    fun `la barra de progreso se anuncia con su valor y el porcentaje y mide 4 de alto`() {
        compose.setContent {
            HbSheet(390.dp, 40.dp) { HbProgressBar({ 0.25f }, Modifier.testTag("bar").width(358.dp)) }
        }

        compose.onNodeWithTag("bar")
            .assert(hasRange(0.25f))
            .assert(hasState("25 %"))
            .assertWidthIsEqualTo(358.dp)
            .assertHeightIsEqualTo(4.dp)
    }

    @Test
    fun `la barra anuncia el valor nuevo cuando cambia, aunque solo cambie lo que lee la lambda`() {
        var progress by mutableFloatStateOf(0.25f)
        compose.setContent { HbSheet(390.dp, 40.dp) { HbProgressBar({ progress }, Modifier.testTag("bar")) } }

        progress = 0.5f
        compose.waitForIdle()

        compose.onNodeWithTag("bar").assert(hasRange(0.5f)).assert(hasState("50 %"))
    }

    @Test
    fun `la barra recorta los valores fuera de 0 a 1`() {
        compose.setContent { HbSheet(390.dp, 40.dp) { HbProgressBar({ 1.5f }, Modifier.testTag("bar")) } }

        compose.onNodeWithTag("bar").assert(hasRange(1f)).assert(hasState("100 %"))
    }

    @Test
    fun `la barra trata un progreso NaN como 0 sin romper la semantica`() {
        compose.setContent { HbSheet(390.dp, 40.dp) { HbProgressBar({ Float.NaN }, Modifier.testTag("bar")) } }

        compose.onNodeWithTag("bar").assert(hasRange(0f)).assert(hasState("0 %"))
    }

    /** Barra de 358 en (16, 16); devuelve el color en el centro de su alto a [fraction] del ancho. */
    private fun Bitmap.bar(fraction: Float): Int = at(16f + 358f * fraction, 18f)

    private val muted = LightHbColors.bgMuted.toArgb()
    private val fill = LightHbColors.bgBrand.toArgb()

    @Test
    fun `el relleno ocupa la parte del valor desde la izquierda`() {
        compose.setContent {
            HbSheet(390.dp, 40.dp) { Box(Modifier.padding(16.dp)) { HbProgressBar({ 0.25f }, Modifier.width(358.dp)) } }
        }

        val bitmap = drawRoot()
        assertColor("dentro del 25 %", fill, bitmap.bar(0.24f))
        assertColor("pasado el 25 %", muted, bitmap.bar(0.26f))
    }

    @Test
    @Config(qualifiers = "ar-w390dp-h844dp-xxhdpi")
    fun `en RTL el relleno empieza por la derecha`() {
        compose.setContent {
            HbSheet(390.dp, 40.dp) { Box(Modifier.padding(16.dp)) { HbProgressBar({ 0.25f }, Modifier.width(358.dp)) } }
        }

        val bitmap = drawRoot()
        assertColor("el 25 % de la derecha", fill, bitmap.bar(0.76f))
        assertColor("antes del 75 %", muted, bitmap.bar(0.74f))
    }

    private fun barGoingFromZeroToOne(afterMillis: Long): Bitmap {
        var progress by mutableFloatStateOf(0f)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            HbSheet(390.dp, 40.dp) {
                Box(Modifier.padding(16.dp)) { HbProgressBar({ progress }, Modifier.width(358.dp)) }
            }
        }
        compose.mainClock.advanceTimeByFrame()
        progress = 1f
        // Entrega el cambio de estado (la lambda lo lee fuera de la composición) antes del frame siguiente.
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(afterMillis)
        return drawRoot()
    }

    @Test
    fun `el relleno llega al valor nuevo en 200 ms lineales`() {
        val halfway = barGoingFromZeroToOne(100)
        assertColor("a los 100 ms, el 30 % ya está", fill, halfway.bar(0.3f))
        assertColor("a los 100 ms, el 70 % aún no", muted, halfway.bar(0.7f))

        compose.mainClock.advanceTimeBy(200)
        assertColor("a los 300 ms, todo", fill, drawRoot().bar(0.98f))
    }

    @Test
    fun `con Quitar animaciones el relleno salta al valor nuevo`() {
        motion.scaleFactor = 0f
        assertColor("en el primer frame, todo", fill, barGoingFromZeroToOne(16).bar(0.98f))
    }

    // --- Skeleton ---

    @Test
    fun `el skeleton se lee como un solo Cargando y sus bloques no se leen`() {
        compose.setContent { HbSheet(390.dp, 300.dp) { HbSkeleton(HbSkeletonType.Card, Modifier.testTag("skeleton")) } }

        compose.onNodeWithTag("skeleton", useUnmergedTree = true)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.ContentDescription, listOf("Cargando")))
            .onChildren()
            .assertCountEquals(0)
    }

    @Test
    fun `los tipos de skeleton miden lo de la ficha a 358 de ancho y el Hero 200 a sangre`() {
        compose.setContent {
            HbSheet(390.dp, 700.dp) {
                Column {
                    HbSkeleton(HbSkeletonType.RankingRow, Modifier.testTag("row").width(358.dp))
                    HbSkeleton(HbSkeletonType.Hero, Modifier.testTag("hero"))
                    HbSkeleton(HbSkeletonType.Card, Modifier.testTag("card").width(358.dp))
                    HbSkeleton(HbSkeletonType.Text, Modifier.testTag("text").width(358.dp))
                }
            }
        }

        compose.onNodeWithTag("row").assertWidthIsEqualTo(358.dp).assertHeightIsEqualTo(64.dp)
        compose.onNodeWithTag("hero").assertWidthIsEqualTo(390.dp).assertHeightIsEqualTo(200.dp)
        compose.onNodeWithTag("card").assertWidthIsEqualTo(358.dp).assertHeightIsEqualTo(198.dp)
        compose.onNodeWithTag("text").assertWidthIsEqualTo(358.dp).assertHeightIsEqualTo(60.dp)
    }

    /** Fila ranking de 358 en (0, 0), reloj parado: pasa [frames] frames y devuelve la pantalla pintada en cada uno. */
    private fun rankingRowFrames(frames: Int, firstMillis: Long = 0): List<Bitmap> {
        compose.mainClock.autoAdvance = false
        compose.setContent { HbSheet(390.dp, 100.dp) { HbSkeleton(HbSkeletonType.RankingRow, Modifier.width(358.dp)) } }
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeBy(firstMillis)
        return List(frames) {
            drawRoot().also { compose.mainClock.advanceTimeByFrame() }
        }
    }

    /** Centro del avatar de la fila (círculo de 40 a 44, centrado en los 63 de encima del divisor). */
    private fun Bitmap.avatar(): Int = at(64f, 31.5f)

    @Test
    fun `el brillo cruza los bloques de izquierda a derecha`() {
        // Banda de 120 que va de -120 a 358 en 1,2 s: a los 300 ms está centrada cerca del avatar (x 64).
        val lit = rankingRowFrames(1, firstMillis = 300).single().avatar()
        val brighter = listOf(16, 8, 0).all { shift -> (lit shr shift and 0xFF) > (muted shr shift and 0xFF) + 4 }
        assertTrue("el avatar se aclara: %06X sobre %06X".format(lit and 0xFFFFFF, muted and 0xFFFFFF), brighter)
    }

    @Test
    fun `con Quitar animaciones los bloques se quedan sin brillo en todos los frames`() {
        motion.scaleFactor = 0f
        rankingRowFrames(90).forEachIndexed { i, frame ->
            listOf(24f to 31.5f, 64f to 31.5f, 150f to 22.5f, 320f to 22.5f).forEach { (x, y) ->
                assertColor("frame ${i + 1}, ($x, $y)", muted, frame.at(x, y), tolerance = 1)
            }
        }
    }

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun `el brillo solo ilumina los bloques, no los huecos de entre las lineas`() {
        compose.mainClock.autoAdvance = false
        compose.setContent { HbSheet(390.dp, 100.dp) { HbSkeleton(HbSkeletonType.Text, Modifier.width(358.dp)) } }
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeBy(300)
        val bitmap = drawRoot()

        // A los 300 ms la banda está centrada cerca de x 60: la línea 1 (y 0–12) se aclara y el hueco (y 12–24) no.
        val gap = bitmap.at(60f, 18f)
        assertColor("hueco entre líneas = bg/canvas", DarkHbColors.bgCanvas.toArgb(), gap, tolerance = 1)
        val line = bitmap.at(60f, 6f)
        val darkMuted = DarkHbColors.bgMuted.toArgb()
        assertTrue("la línea se aclara: %06X".format(line and 0xFFFFFF), (line and 0xFF) > (darkMuted and 0xFF) + 4)
    }

    // --- Empty State ---

    @Test
    fun `sin conexion lleva su texto, el titulo es encabezado, el emblema no se lee y Reintentar avisa`() {
        var retries = 0
        compose.setContent { HbSheet(390.dp, 600.dp) { HbEmptyStateDefaults.Offline(onRetry = { retries++ }) } }

        compose.onNodeWithText("SIN CONEXIÓN").assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
        compose.onNodeWithText(OFFLINE_MESSAGE).assertExists()
        compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.ContentDescription)).assertCountEquals(0)
        compose.onNodeWithText("REINTENTAR").performClick()
        assertEquals(1, retries)
    }

    @Test
    fun `el fantasma no se lee`() {
        compose.setContent {
            HbSheet(390.dp, 600.dp) {
                HbEmptyState(HbEmptyStateType.First, "Sé el primero", "El primer Hit marca el récord a batir.")
            }
        }

        listOf("1", "2", "3").forEach { compose.onAllNodesWithText(it).assertCountEquals(0) }
        compose.onNodeWithText("SÉ EL PRIMERO").assertExists()
    }

    private fun failsWithoutAction(type: HbEmptyStateType) {
        val error = runCatching {
            compose.setContent { HbSheet(390.dp, 600.dp) { HbEmptyState(type, "Título", "Mensaje") } }
        }.exceptionOrNull()
        assertTrue("$type sin acción: $error", error is IllegalArgumentException)
    }

    @Test
    fun `error no se puede pintar sin una accion`() = failsWithoutAction(HbEmptyStateType.Error)

    @Test
    fun `sin conexion no se puede pintar sin una accion`() = failsWithoutAction(HbEmptyStateType.Offline)

    @Test
    fun `con dos botones miden 262 x 44, el primario a 32 del mensaje y el secundario 8 por debajo`() {
        compose.setContent {
            HbSheet(390.dp, 700.dp) {
                Box(Modifier.padding(start = 16.dp).width(358.dp)) {
                    HbEmptyState(
                        type = HbEmptyStateType.Permission,
                        title = "Necesitamos tu cámara",
                        message = PERMISSION_MESSAGE,
                        primaryAction = HbEmptyAction("Dar permiso") {},
                        secondaryAction = HbEmptyAction("Ahora no") {},
                    )
                }
            }
        }

        val primary = compose.onNode(hasClickAction() and hasText("DAR PERMISO"))
        val secondary = compose.onNode(hasClickAction() and hasText("AHORA NO"))
        primary.assertWidthIsEqualTo(262.dp).assertHeightIsEqualTo(44.dp)
        secondary.assertWidthIsEqualTo(262.dp).assertHeightIsEqualTo(44.dp)
        // 40 de margen + emblema 106 + 23 + título 28 + 8 + mensaje de 2 líneas (40) + 32.
        val top = primary.fetchSemanticsNode().boundsInRoot
        assertEquals(277f, top.top / DENSITY, 0.5f)
        assertEquals(16f + (358f - 262f) / 2, top.left / DENSITY, 0.5f)
        assertEquals(277f + 44f + 8f, secondary.fetchSemanticsNode().boundsInRoot.top / DENSITY, 0.5f)
    }


    private companion object {
        const val DENSITY = 3f
        const val HALF_SQRT2 = 0.70710677f
        const val OFFLINE_MESSAGE = "Revisa tu conexión a internet. Te mostraremos los datos en cuanto vuelvas."
        const val PERMISSION_MESSAGE =
            "Para grabar un Hit, HitBosss necesita acceso a la cámara. Puedes cambiarlo en Ajustes."
    }
}
