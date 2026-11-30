package com.hitbosss.presentation.feature.hit

import com.hitbosss.presentation.feature.report.ReportFormState
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.assertCountEquals
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hitbosss.domain.model.HitStatus
import com.hitbosss.domain.model.ReportReason
import com.hitbosss.presentation.designsystem.components.LocalHbToastHostState
import com.hitbosss.presentation.designsystem.theme.HbTheme
import androidx.compose.runtime.CompositionLocalProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.text.TextLayoutResult
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import com.hitbosss.domain.model.Weight
import com.hitbosss.domain.model.WeightUnit

/**
 * Ver Hit pasiva: qué acción manda cada toque (Peso, Denunciar, play, atrás, «no existe»), que «Denunciar» no está en
 * tu Hit, que el vídeo arranca donde toca (Ver Hit en `liftStart` y en bucle; Comprobar peso de 0 a `liftStart` sin
 * bucle, F15.22), que abrir una hoja pausa el vídeo de la tarjeta y la hoja de denuncia (botón deshabilitado sin motivo, B45).
 */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
class HitDetailScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private val actions = mutableListOf<HitDetailAction>()
    private val videos = mutableListOf<Triple<String, HitClip, Boolean>>()
    private val main = StillHitVideo()
    private val players = mutableMapOf<String, StillHitVideo>()
    private var backs = 0

    private fun show(initial: HitDetailUiState): (HitDetailUiState) -> Unit {
        var state by mutableStateOf(initial)
        compose.setContent {
            HbTheme {
                CompositionLocalProvider(LocalHbToastHostState provides remember { SnackbarHostState() }) {
                    HitDetailScreen(
                        state = state,
                        onAction = { actions += it },
                        onBack = { backs++ },
                        video = { url, start, loop ->
                            remember(url, start, loop) {
                                videos += Triple(url, start, loop)
                                if (loop) players.getOrPut(url) { if (url == MAIN_URL) main else StillHitVideo() } else StillHitVideo()
                            }
                        },
                    )
                }
            }
        }
        return { state = it }
    }

    @Test
    fun `Peso abre Comprobar peso y Denunciar la denuncia en un Hit ajeno`() {
        show(loaded())

        compose.onNodeWithTag("hit_action_weight").performClick()
        compose.onNodeWithTag("hit_action_report").performClick()
        compose.onNodeWithTag("hit_back").performClick()
        compose.onNodeWithTag("hit_view_profile").performClick()

        assertEquals(listOf(HitDetailAction.OpenCheckWeight, HitDetailAction.OpenReport, HitDetailAction.OpenProfile), actions)
        assertEquals(1, backs)
    }

    @Test
    fun `el menu de gestion solo esta en tu Hit publicado y manda su accion`() {
        val set = show(loaded())
        compose.onNodeWithTag(OWN_HIT_MENU_TAG).assertDoesNotExist()

        set(loaded(figmaHit(isOwn = true, status = HitStatus.Pending)))
        compose.onNodeWithTag(OWN_HIT_MENU_TAG).assertDoesNotExist()

        set(loaded(figmaHit(isOwn = true)))
        compose.onNodeWithContentDescription("Opciones del Hit").performClick()
        // Con los límites del ⋯ (el menú se abre bajo él).
        val open = actions.single() as HitDetailAction.OpenOwnOptions
        assertNotNull(open.anchor)
    }

    @Test
    fun `Compartir manda su accion, tambien en tu Hit`() {
        val set = show(loaded())
        compose.onNodeWithTag("hit_action_share").performClick()

        set(loaded(figmaHit(isOwn = true)))
        compose.onNodeWithTag("hit_action_share").performClick()
        assertEquals(listOf<HitDetailAction>(HitDetailAction.Share, HitDetailAction.Share), actions)
    }

    @Test
    fun `un Hit pendiente no se puede compartir`() {
        show(loaded(figmaHit(isOwn = true, status = HitStatus.Pending)))
        compose.onNodeWithTag("hit_action_share").assertDoesNotExist()
    }

    @Test
    fun `en tu Hit no se ofrece Denunciar`() {
        show(loaded(figmaHit(isOwn = true)))

        compose.onNodeWithTag("hit_action_weight").assertExists()
        compose.onNodeWithTag("hit_action_report").assertDoesNotExist()
    }

    @Test
    fun `el video de Ver Hit empieza en liftStart en bucle y el play lo arranca`() {
        show(loaded())

        assertEquals(listOf(Triple("https://cdn.test/v.mp4", HitClip(11.0), true)), videos)
        compose.onNodeWithTag("hit_play").performClick()
        assertEquals(1, main.toggles)
        // Reproduciendo, sin botón de play.
        compose.onNodeWithTag("hit_play").assertDoesNotExist()
    }

    @Test
    fun `los HitPoints de la tarjeta salen con 2 decimales`() {
        // F15.37: como iOS y la Calculadora (90.2 → «90,20»).
        show(loaded())

        compose.onNodeWithContentDescription("HitPoints: 90,20 HP").assertExists()
    }

    /**
     * Las etiquetas de las cifras («Peso levantado», «HitPoints») se ven enteras con HitPoints de 4 cifras y letra al
     * 130 % y al 200 % (F15.37), en español y en inglés, con la letra real (`GraphicsMode.NATIVE`).
     */
    @Test @GraphicsMode(GraphicsMode.Mode.NATIVE) @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi", fontScale = 1.3f)
    fun `las etiquetas de las cifras no se cortan al 130 por ciento`() = assertFigureLabelsFit()

    @Test @GraphicsMode(GraphicsMode.Mode.NATIVE) @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi", fontScale = 2f)
    fun `las etiquetas de las cifras no se cortan al 200 por ciento`() = assertFigureLabelsFit()

    @Test @GraphicsMode(GraphicsMode.Mode.NATIVE) @Config(qualifiers = "en-rUS-w360dp-h800dp-xxhdpi", fontScale = 2f)
    fun `las etiquetas de las cifras no se cortan en ingles a 360 y 200 por ciento`() = assertFigureLabelsFit()

    private fun assertFigureLabelsFit() {
        val update = show(loaded(figmaHit().copy(hitPoints = 1024.5)))
        for (hit in listOf(figmaHit().copy(hitPoints = 1024.5), figmaHit(), figmaHit().copy(total = Weight(1250.5, WeightUnit.Lbs)))) {
            update(loaded(hit))
            compose.waitForIdle()
            for (tag in listOf(HIT_FIGURE_WEIGHT_TAG, HIT_FIGURE_POINTS_TAG)) {
                compose.onNodeWithTag(tag).assert(SemanticsMatcher.expectValue(HitFigureLabelFits, true))
            }
        }
    }

    /**
     * Con la letra al 200 % (F15.38) todo texto de Ver Hit se ve entero: nada recortado por su caja ni por la de su padre
     * (barra de 52 de alto, pie), y lo que tiene espacios parte por palabras (el nombre de usuario no tiene). En una
     * pantalla alta, para que el scroll no recorte nada. Y las dos cifras a la misma altura aunque solo una etiqueta parta.
     */
    @Test @GraphicsMode(GraphicsMode.Mode.NATIVE) @Config(qualifiers = "es-rES-w390dp-h1400dp-xxhdpi", fontScale = 2f)
    fun `al 200 por ciento ningun texto se corta en espanol a 390`() = assertTextsWhole()

    @Test @GraphicsMode(GraphicsMode.Mode.NATIVE) @Config(qualifiers = "es-rES-w360dp-h1400dp-xxhdpi", fontScale = 2f)
    fun `al 200 por ciento ningun texto se corta en espanol a 360`() = assertTextsWhole()

    @Test @GraphicsMode(GraphicsMode.Mode.NATIVE) @Config(qualifiers = "en-rUS-w390dp-h1400dp-xxhdpi", fontScale = 2f)
    fun `al 200 por ciento ningun texto se corta en ingles a 390`() = assertTextsWhole()

    @Test @GraphicsMode(GraphicsMode.Mode.NATIVE) @Config(qualifiers = "en-rUS-w360dp-h1400dp-xxhdpi", fontScale = 2f)
    fun `al 200 por ciento ningun texto se corta en ingles a 360`() = assertTextsWhole()

    private fun assertTextsWhole() {
        val update = show(loaded())
        for (hit in listOf(figmaHit(), figmaHit().copy(hitPoints = 1024.5))) {
            update(loaded(hit))
            compose.waitForIdle()
            val nodes = compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Text), useUnmergedTree = true)
                .fetchSemanticsNodes()
            assertTrue(nodes.size >= 5)
            for (node in nodes) {
                val layouts = mutableListOf<TextLayoutResult>()
                node.config[SemanticsActions.GetTextLayoutResult].action!!.invoke(layouts)
                val layout = layouts.single()
                val text = layout.layoutInput.text.text
                // El ancho de `hasVisualOverflow` no sirve aquí: la acción de semántica maqueta con todo el ancho libre.
                assertFalse("«$text» cortado por líneas", layout.didOverflowHeight)
                for (line in 0 until layout.lineCount) {
                    assertFalse("«$text» con puntos suspensivos", layout.isLineEllipsized(line))
                    assertTrue("«$text» se sale de su caja", layout.getLineRight(line) - layout.getLineLeft(line) <= node.size.width + 1f)
                }
                assertEquals("«$text» recortado en alto", node.size.height.toFloat(), node.boundsInRoot.height, 1f)
                assertEquals("«$text» recortado en ancho", node.size.width.toFloat(), node.boundsInRoot.width, 1f)
                if (' ' in text) {
                    for (line in 0 until layout.lineCount - 1) {
                        val end = layout.getLineEnd(line)
                        assertTrue("«$text» parte una palabra", text[end - 1] == ' ' || text[end] == ' ')
                    }
                }
            }
            val weight = compose.onNodeWithTag(HIT_FIGURE_WEIGHT_TAG).fetchSemanticsNode().boundsInRoot
            val points = compose.onNodeWithTag(HIT_FIGURE_POINTS_TAG).fetchSemanticsNode().boundsInRoot
            assertEquals("cifras a distinta altura", weight.bottom, points.bottom, 0.5f)
        }
    }

    /**
     * Con la letra normal la barra es la de 52 del Figma aunque el nombre sea largo (F15.38): «Ver perfil» y el ⋯ (tu
     * Hit) siguen en la fila del nombre, que sale en una línea con «…», a 360 de ancho.
     */
    @Test @GraphicsMode(GraphicsMode.Mode.NATIVE) @Config(qualifiers = "es-rES-w360dp-h800dp-xxhdpi")
    fun `al 100 por ciento un nombre largo no saca Ver perfil de la barra de 52`() {
        show(loaded(longNameHit()))
        compose.waitForIdle()

        val back = compose.onNodeWithTag("hit_back").fetchSemanticsNode().boundsInRoot
        val bar = with(compose.density) { 52.dp.toPx() }
        for (tag in listOf("hit_view_profile", OWN_HIT_MENU_TAG)) {
            val bounds = compose.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot
            assertEquals("$tag en la fila del nombre", back.center.y, bounds.center.y, 1f)
            assertTrue("$tag dentro de la barra de 52", bounds.bottom <= bar + 1f)
        }
        val name = compose.onNodeWithText(LONG_NAME.uppercase()).fetchSemanticsNode()
        val layouts = mutableListOf<TextLayoutResult>()
        name.config[SemanticsActions.GetTextLayoutResult].action!!.invoke(layouts)
        assertEquals(1, layouts.single().lineCount)
        assertTrue(name.boundsInRoot.bottom <= bar + 1f)
    }

    private fun longNameHit() = figmaHit(isOwn = true).let {
        it.copy(user = it.user.copy(ref = it.user.ref.copy(username = LONG_NAME)))
    }

    @Test
    fun `un Hit pendiente sin video no crea reproductor ni pinta play`() {
        show(loaded(figmaHit(isOwn = true, status = HitStatus.Pending)))

        assertTrue(videos.isEmpty())
        compose.onNodeWithTag("hit_play").assertDoesNotExist()
    }

    @Test
    fun `Comprobar peso reproduce desde 0 hasta el ejercicio sin bucle y pausa el de la tarjeta`() {
        val update = show(loaded())
        main.toggle()

        update(loaded(sheet = HitDetailSheet.CheckWeight))
        compose.waitForIdle()

        assertEquals(Triple("https://cdn.test/v.mp4", HitClip(0.0, 11.0), false), videos.last())
        assertEquals(1, main.pauses)
        compose.onNodeWithText("0:02 – 0:08").assertExists()
    }

    @Test
    fun `el velo de TUT-03 pausa el video de la tarjeta`() {
        var tutorial by mutableStateOf(false)
        compose.setContent {
            HbTheme {
                CompositionLocalProvider(LocalHbToastHostState provides remember { SnackbarHostState() }) {
                    HitDetailScreen(
                        state = loaded(),
                        onAction = {},
                        onBack = {},
                        video = { _, _, _ -> main },
                        tutorialShowing = tutorial,
                    )
                }
            }
        }
        main.toggle()
        compose.waitForIdle()
        assertEquals(0, main.pauses)

        tutorial = true
        compose.waitForIdle()

        assertEquals(1, main.pauses)
    }

    @Test
    fun `un Hit antiguo sin segmentos no lleva etiqueta del tramo`() {
        show(loaded(figmaHit(segments = com.hitbosss.domain.model.Segments(0.0, 0.0, 0.0)), sheet = HitDetailSheet.CheckWeight))
        compose.waitForIdle()

        // Ver Hit desde 0 y Comprobar peso el vídeo entero.
        assertEquals(listOf(HitClip(0.0), HitClip(0.0)), videos.map { it.second })
        compose.onNodeWithText("0:00 – 0:00").assertDoesNotExist()
        compose.onNodeWithContentDescription("Peso total", substring = true).assertExists()
    }

    @Test
    fun `la denuncia no se envia sin motivo y manda el motivo tocado`() {
        val update = show(loaded(sheet = HitDetailSheet.Report))
        compose.waitForIdle()

        compose.onNodeWithTag("report_send").assertIsNotEnabled()
        compose.onNodeWithTag("report_reason_spam").performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(HitDetailAction.SelectReason(ReportReason.Spam), actions.last())

        update(loaded(sheet = HitDetailSheet.Report, report = ReportFormState(reason = ReportReason.Spam)))
        compose.waitForIdle()
        compose.onNodeWithTag("report_send").assertIsEnabled().performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(HitDetailAction.SendReport, actions.last())
    }

    @Test
    fun `el comentario solo aparece con otro motivo y manda lo escrito`() {
        val update = show(loaded(sheet = HitDetailSheet.Report, report = ReportFormState(reason = ReportReason.Spam)))
        compose.waitForIdle()
        compose.onNodeWithTag("report_comment").assertDoesNotExist()

        update(loaded(sheet = HitDetailSheet.Report, report = ReportFormState(reason = ReportReason.Other)))
        compose.waitForIdle()
        compose.onNodeWithText("COMENTARIO (OPCIONAL)").assertExists()
        compose.onNodeWithText("0/1000").assertExists()
        compose.onNodeWithTag("report_comment").performTextInput("No es suyo")
        assertEquals(HitDetailAction.ChangeReportComment("No es suyo"), actions.last())

        update(
            loaded(
                sheet = HitDetailSheet.Report,
                report = ReportFormState(reason = ReportReason.Other, comment = "No es suyo", sending = true),
            ),
        )
        compose.waitForIdle()
        compose.onNodeWithText("10/1000").assertExists()
        compose.onNodeWithTag("report_comment").assertIsNotEnabled()
    }

    @Test
    fun `el aviso de no existe se cierra con Aceptar`() {
        show(HitDetailUiState(notFound = true))

        compose.onNodeWithText("ACEPTAR").performClick()

        assertEquals(listOf<HitDetailAction>(HitDetailAction.DismissNotFound), actions)
    }

    @Test
    fun `Reintentar en el error vuelve a cargar`() {
        show(
            single(HitDetailContent.Error(com.hitbosss.core.network.UiError("Algo ha fallado", "Inténtalo de nuevo"))),
        )

        compose.onNodeWithText("REINTENTAR").performClick()

        assertEquals(listOf<HitDetailAction>(HitDetailAction.Retry), actions)
    }

    // ── Carrusel (F13.2) ──────────────────────────────────────────────────────────────────────────────────────────

    @Test
    fun `con un solo Hit no hay carrusel ni indicador`() {
        show(loaded())

        compose.onNodeWithTag("hit_pager").assertDoesNotExist()
        compose.onNodeWithTag("hit_page_indicator").assertDoesNotExist()
    }

    @Test
    fun `en el carrusel solo la pagina visible tiene reproductor y acciones y las vecinas van sin video`() {
        show(carousel())

        compose.onNodeWithTag("hit_page_indicator").assertExists()
        compose.onNodeWithContentDescription("2 de 3").assertExists()
        assertEquals(listOf(Triple(MAIN_URL, HitClip(11.0), true)), videos)
        // Una sola tarjeta con acciones (las vecinas no se leen ni se tocan).
        compose.onAllNodesWithTag("hit_action_weight").assertCountEquals(1)
        compose.onNodeWithTag("hit_action_weight").performClick()
        assertEquals(listOf<HitDetailAction>(HitDetailAction.OpenCheckWeight), actions.filterNot { it is HitDetailAction.PageChanged })
    }

    @Test
    fun `deslizar avisa de la pagina y el video de la anterior se pausa`() {
        val set = show(carousel())
        main.toggle()

        compose.onNodeWithTag("hit_pager").performTouchInput { swipeLeft() }
        compose.waitForIdle()
        // Solo la página en la que se asienta (no las de a mitad del arrastre).
        assertEquals(listOf(HitDetailAction.PageChanged(1), HitDetailAction.PageChanged(2)), actions.filterIsInstance<HitDetailAction.PageChanged>())
        assertEquals(listOf(MAIN_URL), videos.map { it.first })

        set(carousel(currentPage = 2))
        compose.waitForIdle()

        assertEquals(1, main.pauses)
        assertEquals(Triple("https://cdn.test/deadlift.mp4", HitClip(11.0), true), videos.last())
        compose.onNodeWithContentDescription("3 de 3").assertExists()
    }

    @Test
    fun `si el ViewModel cambia la pagina visible el carrusel salta a ella`() {
        val set = show(carousel())

        // Se quitó el 805 (ya no existe): quedan Sentadilla y Peso muerto y se ve el Peso muerto.
        val removed = carousel(currentPage = 2).let { it.copy(pages = it.pages.drop(1), currentPage = 1) }
        set(removed)
        compose.waitForIdle()

        compose.onNodeWithContentDescription("2 de 2").assertExists()
        assertEquals(Triple("https://cdn.test/deadlift.mp4", HitClip(11.0), true), videos.last())
        assertEquals(HitDetailAction.PageChanged(1), actions.filterIsInstance<HitDetailAction.PageChanged>().last())
    }

    private companion object {
        const val MAIN_URL = "https://cdn.test/v.mp4"
        /** 16 caracteres, sin espacios (como un nombre de usuario). */
        const val LONG_NAME = "powerlifter_2026"
    }
}
