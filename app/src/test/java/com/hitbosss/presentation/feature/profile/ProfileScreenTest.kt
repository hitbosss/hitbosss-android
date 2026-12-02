package com.hitbosss.presentation.feature.profile

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.remember
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.test.core.app.ApplicationProvider
import com.hitbosss.core.RefreshCoordinator
import com.hitbosss.domain.model.AuthUser
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.ExerciseProgress
import com.hitbosss.domain.model.HitDetail
import com.hitbosss.domain.model.HitRankStatus
import com.hitbosss.domain.model.HitStatusFilter
import com.hitbosss.domain.model.HitSummary
import com.hitbosss.domain.model.MeasureSystem
import com.hitbosss.domain.model.Page
import com.hitbosss.domain.model.ReportReason
import com.hitbosss.domain.model.Segments
import com.hitbosss.domain.model.UserSummary
import com.hitbosss.domain.repository.AuthRepository
import com.hitbosss.domain.repository.ProfileRepository
import java.io.IOException
import kotlinx.coroutines.channels.Channel
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.semantics.SemanticsActions
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hitbosss.core.network.UiError
import com.hitbosss.domain.model.Sport
import com.hitbosss.presentation.designsystem.components.LocalHbToastHostState
import com.hitbosss.presentation.designsystem.theme.HbTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * Mi ficha pasiva: qué acción manda cada toque (Compartir, Editar, Ajustes, KG/HP, pestañas, una red, Reintentar), que
 * «Mejores marcas» solo está en la mía y que el perfil de otro lleva volver en lugar de las acciones propias.
 */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
class ProfileScreenTest {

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

    private val loaded = ProfileUiState(content = ProfileContent.Loaded(ProfileFixtures.data()))

    @Test
    fun `la cabecera de mi ficha comparte, edita y abre Ajustes`() {
        show(loaded)

        compose.onNodeWithContentDescription("Compartir perfil").performClick()
        compose.onNodeWithContentDescription("Editar perfil").performClick()
        compose.onNodeWithContentDescription("Ajustes").performClick()

        assertEquals(listOf(ProfileAction.Share, ProfileAction.EditProfile, ProfileAction.OpenSettings), actions)
    }

    @Test
    fun `el segmentado pide HP y KG y las pestañas cambian de sección`() {
        show(loaded)

        compose.onNodeWithText("HP").performClick()
        compose.onNodeWithText("KG").performClick()
        compose.onNodeWithText("HITS").performClick()
        compose.onNodeWithText("PROGRESO").performClick()

        assertEquals(
            listOf(
                ProfileAction.SelectStatsMode(ProfileStatsMode.HitPoints),
                ProfileAction.SelectStatsMode(ProfileStatsMode.Weight),
                ProfileAction.SelectTab(ProfileTab.Hits),
                ProfileAction.SelectTab(ProfileTab.Progress),
            ),
            actions,
        )
    }

    @Test
    fun `una red abre su enlace`() {
        show(loaded)

        compose.onNodeWithContentDescription("Instagram de marcos_vidal").performClick()

        assertEquals(listOf(ProfileAction.OpenSocial("https://instagram.com/marcos_vidal")), actions)
    }

    @Test
    fun `Mejores marcas solo sale en mi ficha y el perfil de otro lleva volver`() {
        show(loaded)
        compose.onNodeWithText("MEJORES MARCAS").assertExists()
        compose.onAllNodesWithContentDescription("Volver").assertCountEquals(0)
    }

    @Test
    fun `mi ficha apilada sobre otra pestaña lleva volver ademas de sus acciones`() {
        show(loaded.copy(stacked = true))

        compose.onNodeWithContentDescription("Ajustes").assertExists()
        compose.onNodeWithContentDescription("Volver").performClick()

        assertEquals(listOf(ProfileAction.Back), actions)
    }

    @Test
    fun `el perfil de otro lleva volver y no tiene acciones propias ni Mejores marcas`() {
        val other = ProfileUiState(
            ownRoute = false,
            content = ProfileContent.Loaded(ProfileFixtures.data(ProfileFixtures.user(isOwn = false))),
        )
        show(other)

        compose.onAllNodesWithText("MEJORES MARCAS").assertCountEquals(0)
        compose.onAllNodesWithContentDescription("Ajustes").assertCountEquals(0)
        compose.onNodeWithContentDescription("Volver").performClick()

        assertEquals(listOf(ProfileAction.Back), actions)
    }

    @Test
    fun `con error Reintentar vuelve a pedir y Ajustes sigue a mano`() {
        show(ProfileUiState(content = ProfileContent.Error(UiError("Algo ha fallado", "Inténtalo de nuevo."))))

        compose.onNodeWithText("REINTENTAR").performClick()
        compose.onNodeWithContentDescription("Ajustes").performClick()

        assertEquals(listOf(ProfileAction.Retry, ProfileAction.OpenSettings), actions)
    }

    // Pestañas Hits y Progreso (F6.2b)

    private val hitsData = HitsData(
        ranked = ProfileFixtures.rankedHits(),
        rankedCount = 6,
        beaten = ProfileFixtures.beatenHits(),
        beatenCount = 3,
        beatenNextOffset = 3,
        sportCounts = mapOf(Sport.Powerlifting to 7, Sport.Crossfit to 2),
    )
    private val hits = loaded.copy(tab = ProfileTab.Hits, hits = HitsContent.Loaded(hitsData))

    @Test
    fun `los chips, el filtro y una miniatura mandan su acción`() {
        show(hits)

        compose.onNodeWithText("SUPERADOS").performClick()
        compose.onNodeWithContentDescription("Filtrar por disciplina").performClick()
        compose.onNodeWithContentDescription("Sentadilla, 215 KG, 28 jul 2026, En ranking").performClick()

        assertEquals(
            listOf(ProfileAction.SelectHitsChip(HitsChip.Beaten), ProfileAction.OpenFilter, ProfileAction.OpenHit(1)),
            actions,
        )
    }

    @Test
    fun `en mi ficha mantener pulsada una miniatura abre el menu de ese Hit y en la de otro no`() {
        show(hits)
        val thumb = compose.onNodeWithContentDescription("Sentadilla, 215 KG, 28 jul 2026, En ranking")
        thumb.assert(SemanticsMatcher("con pulsación larga «Opciones del Hit»") {
            SemanticsActions.OnLongClick in it.config && it.config[SemanticsActions.OnLongClick].label == "Opciones del Hit"
        })
        thumb.performSemanticsAction(SemanticsActions.OnLongClick)
        // Con el Hit (ejercicio, peso, si cuenta) y los límites de la miniatura, donde se abre el menú.
        val open = actions.single() as ProfileAction.OpenHitOptions
        assertEquals(1, open.hit.hitId)
        val anchor = checkNotNull(open.anchor)
        assertEquals(Math.round(thumb.fetchSemanticsNode().boundsInWindow.left), anchor.left)
    }

    @Test
    fun `en el perfil de otro las miniaturas no tienen pulsacion larga`() {
        val other = hits.copy(
            ownRoute = false,
            content = ProfileContent.Loaded(ProfileFixtures.data(ProfileFixtures.user(isOwn = false))),
        )
        show(other)
        compose.onNodeWithContentDescription("Sentadilla, 215 KG, 28 jul 2026, En ranking")
            .assert(SemanticsMatcher.keyNotDefined(SemanticsActions.OnLongClick))
    }

    @Test
    fun `con filtro el botón dice cuántas disciplinas hay activas`() {
        show(hits.copy(sportFilter = setOf(Sport.Crossfit)))

        compose.onNodeWithTag(PROFILE_HITS_FILTER_TAG).assert(
            androidx.compose.ui.test.SemanticsMatcher.expectValue(
                androidx.compose.ui.semantics.SemanticsProperties.StateDescription,
                "1 activa",
            ),
        )
    }

    @Test
    fun `la hoja de filtro marca disciplinas, dice sus Hits y aplica`() {
        show(hits.copy(filterDraft = setOf(Sport.Crossfit)))
        compose.mainClock.advanceTimeBy(1_000)
        compose.waitForIdle()

        // La hoja es otra ventana: se toca con la acción de la semántica (Robolectric no le inyecta toques).
        compose.onNodeWithText("POWERHIT").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("7 HITS").assertExists()
        compose.onNodeWithText("APLICAR FILTRO").performSemanticsAction(SemanticsActions.OnClick)
        compose.mainClock.advanceTimeBy(1_000)
        compose.waitForIdle()

        assertEquals(ProfileAction.ToggleFilterSport(Sport.Powerlifting), actions.first())
        assertTrue(ProfileAction.ApplyFilter in actions)
    }

    @Test
    fun `sin Hits no hay chips ni filtro`() {
        show(loaded.copy(tab = ProfileTab.Hits, hits = HitsContent.Loaded(hitsData.copy(ranked = emptyList(), rankedCount = 0, beaten = emptyList(), beatenCount = 0, sportCounts = emptyMap()))))

        compose.onNodeWithText("AÚN NO TIENES HITS").assertExists()
        compose.onAllNodesWithContentDescription("Filtrar por disciplina").assertCountEquals(0)
    }

    @Test
    fun `una disciplina sin Hits dice cuál y deja el filtro`() {
        val crossfitless = hitsData.copy(sportCounts = mapOf(Sport.Powerlifting to 7, Sport.Crossfit to 0))
        show(loaded.copy(tab = ProfileTab.Hits, hits = HitsContent.Loaded(crossfitless), sportFilter = setOf(Sport.Crossfit)))

        compose.onNodeWithText("NO TIENES HITS DE CROSSHIT").assertExists()
        compose.onNodeWithContentDescription("Filtrar por disciplina").assertExists()
    }

    @Test
    fun `el error de una pestaña reintenta esa pestaña`() {
        val error = UiError("Algo ha fallado", "Inténtalo de nuevo.")
        show(loaded.copy(tab = ProfileTab.Progress, progress = ProgressContent.Error(error)))

        compose.onNodeWithText("REINTENTAR").performClick()

        assertEquals(listOf(ProfileAction.RetryProgress), actions)
    }

    @Test
    fun `Progreso pinta la mejora total y una fila por ejercicio`() {
        show(loaded.copy(tab = ProfileTab.Progress, progress = ProgressContent.Loaded(ProfileFixtures.progressItems)))

        compose.onNodeWithText("+315").assertExists()
        compose.onNodeWithText("POWERHIT").assertExists()
        compose.onNodeWithText("CROSSHIT").assertExists()
        compose.onNodeWithText("OBJETIVO").assertExists()
        compose.onNodeWithContentDescription("Sentadilla: inicio 150 kg, actual 227,5 kg, mejora de 77,5 kg, objetivo 260 kg")
            .assertExists()
        compose.onNodeWithContentDescription(
            "Press de banca: inicio 115 kg, actual 140 kg, mejora de 25 kg, objetivo 130 kg cumplido",
        ).assertExists()
        compose.onNodeWithContentDescription("Peso muerto sumo: inicio 185 kg, actual 242,5 kg, mejora de 57,5 kg").assertExists()
    }

    // Paginación de Superados con el ViewModel de verdad (A21): sin bucle si una página falla.

    /**
     * Superados hasta [beatenTotal]: la primera página de [firstPage] y las demás de 3. Las páginas a partir de
     * `offset` > 0 fallan con [failMore] y no responden hasta que el test suelta un permiso en [permits] (así la pantalla
     * llega a ver `loadingMore` entre fotogramas).
     */
    private class PagingProfiles(
        private val beatenTotal: Int,
        private val failMore: Boolean,
        private val firstPage: Int = PAGE,
    ) : ProfileRepository {
        val beatenOffsets = mutableListOf<Int>()
        val permits = Channel<Unit>(Channel.UNLIMITED)

        private fun beaten(offset: Int) = (offset until minOf(offset + if (offset == 0) firstPage else PAGE, beatenTotal)).map {
            ProfileFixtures.hit(500 + it, ExerciseId.Squat, 100.0, 1_700_000_000L - it * 60, HitRankStatus.Beaten)
        }

        override suspend fun listUserHits(
            userId: String,
            sport: Sport?,
            status: HitStatusFilter,
            offset: Int,
            limit: Int,
            unit: MeasureSystem?,
        ): Result<Page<HitSummary>> = when (status) {
            HitStatusFilter.Beaten -> {
                beatenOffsets += offset
                if (offset > 0) permits.receive()
                if (failMore && offset > 0) Result.failure(IOException("sin red"))
                else Result.success(Page(beaten(offset), beatenTotal, offset, limit))
            }
            else -> Result.success(Page(emptyList(), 0, offset, limit))
        }

        override suspend fun countUserHits(userId: String, sport: Sport?, status: HitStatusFilter): Result<Int> =
            Result.success(if (sport == Sport.Powerlifting) beatenTotal else 0)

        override suspend fun listHiddenHits(offset: Int, limit: Int, unit: MeasureSystem?): Result<Page<HitSummary>> =
            Result.success(Page(emptyList(), 0, offset, limit))

        override suspend fun getUser(userId: String, unit: MeasureSystem?): Result<UserSummary> =
            Result.success(ProfileFixtures.user())

        override suspend fun getUserProgress(userId: String, unit: MeasureSystem?): Result<List<ExerciseProgress>> =
            Result.success(emptyList())
        override suspend fun reportUser(userId: String, reason: ReportReason, comment: String?): Result<Unit> = error("no usado")
        override suspend fun setHitVisibility(hitId: Int, hidden: Boolean): Result<Boolean> = error("no usado")
        override suspend fun editHit(hitId: Int, segments: Segments, unit: MeasureSystem?): Result<HitDetail> = error("no usado")
        override suspend fun deleteHit(hitId: Int): Result<Unit> = error("no usado")

        companion object {
            const val PAGE = 3
        }
    }

    private class Session : AuthRepository {
        override fun currentUser() = AuthUser("uid-marcos", null, null, null)
        override suspend fun signInWithEmailPassword(email: String, password: String) = error("no usado")
        override suspend fun createUserWithEmailPassword(email: String, password: String) = error("no usado")
        override suspend fun sendPasswordReset(email: String) = error("no usado")
        override suspend fun signInWithGoogle(googleIdToken: String) = error("no usado")
        override fun signOut() = Unit
    }

    /** La pestaña Hits con el ViewModel y [profiles]; con pocos Hits, el final de la lista ya se ve. */
    private fun showPaging(profiles: PagingProfiles, answer: Boolean = true): LazyListState {
        val vm = ProfileViewModel(SavedStateHandle(), profiles, Session(), RefreshCoordinator(), ApplicationProvider.getApplicationContext())
        vm.onAction(ProfileAction.SelectTab(ProfileTab.Hits))
        lateinit var listState: LazyListState
        compose.setContent {
            HbTheme {
                CompositionLocalProvider(LocalHbToastHostState provides remember { SnackbarHostState() }) {
                    val state by vm.state.collectAsStateWithLifecycle()
                    listState = rememberLazyListState()
                    ProfileScreen(state = state, onAction = vm::onAction, listState = listState)
                }
            }
        }
        compose.mainClock.advanceTimeBy(1_000)
        compose.waitForIdle()
        if (answer) answerPages(profiles)
        return listState
    }

    /** Cinco respuestas, una por vuelta, con fotogramas entre medias. */
    private fun answerPages(profiles: PagingProfiles) {
        repeat(5) {
            profiles.permits.trySend(Unit)
            compose.mainClock.advanceTimeBy(1_000)
            compose.waitForIdle()
        }
    }

    @Test
    fun `con la lista larga casi al final, la página que falla no se repite aunque cambie el pie`() {
        // 30 Hits: la primera página trae 24 (8 filas, el final queda fuera de la pantalla) y las demás fallan.
        val profiles = PagingProfiles(beatenTotal = 30, failMore = true, firstPage = 24)
        val listState = showPaging(profiles, answer = false)
        assertEquals(listOf(0), profiles.beatenOffsets)
        compose.runOnIdle {
            val info = listState.layoutInfo
            assertTrue((info.visibleItemsInfo.lastOrNull()?.index ?: -1) < info.totalItemsCount - 3)
        }

        // Sin gesto del usuario: la lista baja poco a poco y se para en cuanto se pide la página siguiente, que es
        // cuando el último visible llega a `totalItemsCount - 3` (sin pasarse: así, si el pie cambiara, la condición
        // «al final» saltaría sola).
        var reached = false
        repeat(400) {
            if (reached) return@repeat
            compose.runOnIdle { listState.dispatchRawDelta(STEP_PX) }
            compose.waitForIdle()
            reached = profiles.beatenOffsets.size > 1
        }
        assertTrue(reached)
        answerPages(profiles)

        assertEquals(listOf(0, 24), profiles.beatenOffsets)
    }

    @Test
    fun `si falla la página siguiente de Superados al final de la lista no se vuelve a pedir sola`() {
        val profiles = PagingProfiles(beatenTotal = 9, failMore = true)
        showPaging(profiles)

        assertEquals(listOf(0, 3), profiles.beatenOffsets)
    }

    @Test
    fun `al llegar una página y seguir al final se pide la siguiente hasta acabar`() {
        val profiles = PagingProfiles(beatenTotal = 9, failMore = false)
        showPaging(profiles)

        assertEquals(listOf(0, 3, 6), profiles.beatenOffsets)
    }

    private companion object {
        /** Paso del desplazamiento programático (sin gesto) del test de la lista larga. */
        const val STEP_PX = 20f
    }
}
