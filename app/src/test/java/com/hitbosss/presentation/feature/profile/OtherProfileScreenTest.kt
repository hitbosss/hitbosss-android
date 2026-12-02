package com.hitbosss.presentation.feature.profile

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.semantics.SemanticsActions
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hitbosss.core.network.UiError
import com.hitbosss.domain.model.ReportReason
import com.hitbosss.domain.model.Sport
import com.hitbosss.domain.model.UserRef
import com.hitbosss.presentation.designsystem.components.LocalHbToastHostState
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.feature.report.ReportFormState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * Perfil de otro pasivo (PRF-06.1, 06.3, 06.4, 07.1, 08.1, 09.1–09.4): la etiqueta del origen, los tres puntos, la foto,
 * las hojas de Opciones, Compartir y Denunciar, los textos en tercera persona (Q21), el vacío, el error con la cabecera
 * de reserva (H13) y «ya no existe».
 */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
class OtherProfileScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private val actions = mutableListOf<ProfileAction>()

    private fun show(state: ProfileUiState) {
        compose.setContent {
            HbTheme {
                CompositionLocalProvider(LocalHbToastHostState provides remember { SnackbarHostState() }) {
                    ProfileScreen(state = state, onAction = { actions += it })
                }
            }
        }
    }

    /** La hoja es otra ventana: se deja abrir y se toca con la acción de la semántica (Robolectric no le inyecta toques). */
    private fun settleSheet() {
        compose.mainClock.advanceTimeBy(1_000)
        compose.waitForIdle()
    }

    private val jorgeRef = UserRef("uid-jorge", "Jorge_Ruiz", "https://cdn.test/jorge.jpg", "ES")
    private val jorge = ProfileFixtures.user(isOwn = false, id = "uid-jorge").copy(ref = jorgeRef)
    private val other = ProfileUiState(
        ownRoute = false,
        origin = ProfileOrigin.Ranking,
        preview = jorgeRef,
        content = ProfileContent.Loaded(ProfileFixtures.data(jorge)),
    )

    @Test
    fun `la cabecera lleva la etiqueta del origen, los tres puntos y la foto abre el visor`() {
        show(other)

        compose.onNodeWithText("RANKING").assertExists()
        compose.onNodeWithContentDescription("Opciones del perfil").performClick()
        compose.onNodeWithContentDescription("Ver foto de Jorge_Ruiz").performClick()

        assertEquals(listOf(ProfileAction.OpenOptions, ProfileAction.OpenPhoto), actions)
    }

    @Test
    fun `sin origen no hay etiqueta`() {
        show(other.copy(origin = null))
        compose.onAllNodesWithText("RANKING").assertCountEquals(0)
        compose.onAllNodesWithText("HIT").assertCountEquals(0)
    }

    @Test
    fun `desde Ver Hit la etiqueta dice Hit`() {
        show(other.copy(origin = ProfileOrigin.Hit))
        compose.onNodeWithText("HIT").assertExists()
    }

    @Test
    fun `opciones lleva a compartir y a denunciar`() {
        show(other.copy(sheet = ProfileSheet.Options))
        settleSheet()

        compose.onNodeWithText("OPCIONES DEL PERFIL").assertExists()
        compose.onNodeWithTag("profile_options_share").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithTag("profile_options_report").performSemanticsAction(SemanticsActions.OnClick)

        assertEquals(listOf(ProfileAction.OpenShare, ProfileAction.OpenReport), actions)
    }

    @Test
    fun `compartir enseña el enlace, comparte y copia, y tras copiar el boton lo dice`() {
        show(other.copy(sheet = ProfileSheet.Share))
        settleSheet()

        compose.onNodeWithText("10.0.2.2:3001/api/deeplink/profile/uid-jorge").assertExists()
        compose.onNodeWithTag("profile_share_link").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithContentDescription("Compartir enlace").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithTag("profile_share_copy").performSemanticsAction(SemanticsActions.OnClick)

        assertEquals(listOf(ProfileAction.ShareLink, ProfileAction.ShareLink, ProfileAction.CopyLink), actions)
    }

    @Test
    fun `tras copiar el boton dice Enlace copiado`() {
        show(other.copy(sheet = ProfileSheet.Share, linkCopied = true))
        settleSheet()
        compose.onNodeWithText("ENLACE COPIADO").assertExists()
    }

    @Test
    fun `la denuncia del perfil elige motivo y envia`() {
        show(other.copy(sheet = ProfileSheet.Report, report = ReportFormState(reason = ReportReason.Spam)))
        settleSheet()

        compose.onNodeWithText("DENUNCIAR PERFIL").assertExists()
        compose.onNodeWithTag("report_reason_other").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithTag("report_send").performSemanticsAction(SemanticsActions.OnClick)

        assertEquals(listOf(ProfileAction.SelectReportReason(ReportReason.Other), ProfileAction.SendReport), actions)
    }

    @Test
    fun `sin marcas el Resumen dice Todavia sin Hits con su usuario`() {
        show(other.copy(content = ProfileContent.Loaded(ProfileFixtures.data(jorge.copy(bests = emptyList(), officialPositions = emptyMap())))))

        compose.onNodeWithText("TODAVÍA SIN HITS").assertExists()
        compose.onNodeWithText("Cuando Jorge_Ruiz suba su primer Hit lo verás aquí.").assertExists()
        compose.onAllNodesWithText("ESTADÍSTICAS").assertCountEquals(0)
    }

    @Test
    fun `Hits y Progreso van en tercera persona`() {
        val hitsData = HitsData(
            ranked = ProfileFixtures.rankedHits(),
            rankedCount = 6,
            beaten = ProfileFixtures.beatenHits(),
            beatenCount = 3,
            beatenNextOffset = 3,
            sportCounts = mapOf(Sport.Powerlifting to 7, Sport.Crossfit to 2),
        )
        show(other.copy(tab = ProfileTab.Hits, hits = HitsContent.Loaded(hitsData)))
        compose.onNodeWithText("Su mejor marca en cada ejercicio. Son las que puntúan.").assertExists()
        compose.onAllNodesWithText("Tu mejor marca en cada ejercicio. Son las que puntúan.").assertCountEquals(0)
    }

    @Test
    fun `Progreso de otro dice su mejora`() {
        show(other.copy(tab = ProfileTab.Progress, progress = ProgressContent.Loaded(ProfileFixtures.progressItems)))
        compose.onNodeWithText("MEJORA TOTAL DESDE SU PRIMER HIT").assertExists()
        compose.onNodeWithText("SU MEJORA").assertExists()
        // Con objetivos (son públicos), la leyenda los explica.
        compose.onNodeWithText("OBJETIVO").assertExists()
    }

    @Test
    @Config(qualifiers = "es-rES-w390dp-h2400dp-xxhdpi")
    fun `Progreso de otro sin objetivos tiene leyenda y columna Objetivo con guion, como el Figma`() {
        show(other.copy(tab = ProfileTab.Progress, progress = ProgressContent.Loaded(ProfileFixtures.progressItemsWithoutGoals)))
        // 08.2 (.fig del 2026-12-02): Inicio · Actual · Objetivo siempre; sin objetivo, «-».
        compose.onAllNodesWithText("OBJETIVO", useUnmergedTree = true).assertCountEquals(1 + ProfileFixtures.progressItemsWithoutGoals.size)
        compose.onAllNodesWithText("-", useUnmergedTree = true).assertCountEquals(ProfileFixtures.progressItemsWithoutGoals.size)
        compose.onNodeWithContentDescription("Sentadilla: inicio 150 kg, actual 227,5 kg, mejora de 77,5 kg").assertExists()
    }

    @Test
    fun `con error se queda la cabecera del origen y Reintentar vuelve a pedir`() {
        show(other.copy(content = ProfileContent.Error(UiError("Algo ha fallado", "x"))))

        compose.onNodeWithText("JORGE_RUIZ").assertExists()
        compose.onNodeWithText("NO SE HA PODIDO CARGAR").assertExists()
        compose.onNodeWithText("REINTENTAR").performClick()

        assertEquals(listOf(ProfileAction.Retry), actions)
    }

    @Test
    fun `ya no existe enseña el aviso, sin tres puntos ni pestañas`() {
        show(other.copy(content = ProfileContent.NotFound))

        compose.onNodeWithText("ESTE PERFIL YA NO EXISTE").assertExists()
        compose.onAllNodesWithContentDescription("Opciones del perfil").assertCountEquals(0)
        compose.onAllNodesWithText("RESUMEN").assertCountEquals(0)
        compose.onNodeWithContentDescription("Volver").performClick()
        assertEquals(listOf(ProfileAction.Back), actions)
    }
}
