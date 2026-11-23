package com.hitbosss.presentation.feature.ranking

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.performScrollToIndex
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hitbosss.domain.model.AgeGroup
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.Gender
import com.hitbosss.domain.model.Level
import com.hitbosss.domain.model.Place
import com.hitbosss.domain.model.RankingOrder
import com.hitbosss.domain.model.RankingQuery
import com.hitbosss.domain.model.RankingRow
import com.hitbosss.domain.model.RankingWindow
import com.hitbosss.domain.model.Sport
import com.hitbosss.domain.model.UserRef
import com.hitbosss.domain.model.Weight
import com.hitbosss.domain.model.WeightUnit
import com.hitbosss.presentation.designsystem.theme.HbTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * Interacción del Ranking (pantalla pasiva): «Ver» pide tu puesto; la petición de scroll lleva la lista a tu fila y avisa
 * al terminar; el scroll avisa de las filas visibles (para pedir páginas); los chips piden su hoja; el carrusel cambia
 * de ejercicio; «Ver todos», la hoja y el título de la barra compacta; franjas solo con un género; hojas de filtro
 * (una opción cierra y aplica, varias marcan sin cerrar), texto de los chips activos y «Sin resultados»; hoja
 * Localización (contadores, Nacional sin país, «Actual»), avisos de ubicación y búsqueda. Atrás con la búsqueda abierta
 * y el permiso del sistema no se prueban aquí (e2e de F4).
 */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
class RankingScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private val actions = mutableListOf<RankingAction>()

    private fun row(position: Int, level: Level? = null) = RankingRow(
        position = position,
        user = UserRef("u$position", "USER_$position", null, "ES"),
        total = Weight(300.0 - position, WeightUnit.Kg),
        hitPoints = 100.0,
        levelWeight = level,
        levelHitPoints = level,
        hitId = position,
        hits = emptyList(),
    )

    private fun window(me: Int? = 40) = (1..50).map(::row).let { rows ->
        RankingWindow(rows, start = 0, end = 50, total = 130, limit = 50, me = me?.let(::row))
    }

    @Test
    fun `ver de tu posicion pide ir a tu fila`() {
        compose.setContent {
            HbTheme { RankingScreen(RankingUiState(content = RankingContent.Rows(window())), onAction = { actions += it }) }
        }

        compose.onNodeWithContentDescription(SEE).performClick()

        assertTrue(RankingAction.SeeMyPosition in actions)
    }

    @Test
    fun `la peticion de scroll lleva la lista a tu fila y avisa`() {
        // Tu fila en la lista (la tarjeta «Tu posición» también dice «USER_40», pero no «Puesto 40»).
        val myRow = hasContentDescription("Puesto 40, tú, USER_40", substring = true)
        var state by mutableStateOf(RankingUiState(content = RankingContent.Rows(window())))
        compose.setContent {
            HbTheme {
                RankingScreen(state, onAction = { action ->
                    actions += action
                    if (action == RankingAction.ScrollHandled) state = state.copy(scrollRequest = null)
                })
            }
        }
        compose.onNode(myRow).assertDoesNotExist()

        state = state.copy(scrollRequest = RankingScrollRequest(index = 39, animate = true))
        compose.waitForIdle()

        compose.onNode(myRow).assertIsDisplayed()
        assertTrue(RankingAction.ScrollHandled in actions)
    }

    @Test
    fun `al bajar avisa de las filas visibles`() {
        compose.setContent {
            HbTheme { RankingScreen(RankingUiState(content = RankingContent.Rows(window())), onAction = { actions += it }) }
        }

        compose.onNodeWithTag(RANKING_LIST_TAG).performScrollToIndex(45)
        compose.waitForIdle()

        val last = actions.filterIsInstance<RankingAction.ListScrolled>().last()
        assertTrue(last.lastVisibleIndex >= 45)
    }

    @Test
    fun `sin me no hay tu posicion y el chip abre su hoja`() {
        compose.setContent {
            HbTheme {
                RankingScreen(RankingUiState(content = RankingContent.Rows(window(me = null))), onAction = { actions += it })
            }
        }

        compose.onNodeWithContentDescription(SEE).assertDoesNotExist()
        compose.onNodeWithText("GÉNERO").performClick()

        assertEquals(RankingAction.OpenFilter(RankingFilterChip.Gender), actions.last())
    }

    private fun rows(query: RankingQuery = RankingQuery(Sport.Powerlifting, ExerciseId.Squat)) = RankingUiState(
        query = query,
        content = RankingContent.Rows(window()),
        competitorCounts = mapOf(RankingCarousel.default to 130),
    )

    @Test
    fun `ver todos del hero abre la hoja`() {
        compose.setContent { HbTheme { RankingScreen(rows(), onAction = { actions += it }) } }

        // El carrusel compone también las páginas vecinas, recortadas (sin área): la de la pantalla es la que se ve.
        val buttons = compose.onAllNodesWithText("VER TODOS")
        val shown = buttons.fetchSemanticsNodes().indexOfFirst { it.boundsInRoot.width > 0f }
        buttons[shown].performClick()

        assertTrue(RankingAction.SeeAllExercises in actions)
    }

    @Test
    fun `deslizar el carrusel cambia al ejercicio siguiente`() {
        compose.setContent { HbTheme { RankingScreen(rows(), onAction = { actions += it }) } }

        compose.onNodeWithTag(RANKING_CAROUSEL_TAG).performTouchInput { swipeLeft() }
        compose.waitForIdle()

        assertEquals(
            listOf(RankingAction.SelectExercise(RankingExercise(Sport.Powerlifting, ExerciseId.BenchPress))),
            actions.filterIsInstance<RankingAction.SelectExercise>(),
        )
    }

    @Test
    fun `elegir en la hoja cierra y pide ese ejercicio`() {
        compose.setContent {
            HbTheme { RankingScreen(rows().copy(sheet = RankingSheet.Exercises), onAction = { actions += it }) }
        }

        // El toque inyectado no llega a la ventana de la hoja en Robolectric: se usa la acción de TalkBack.
        compose.onNodeWithText("PESO MUERTO").performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()

        assertTrue(RankingAction.SelectExercise(RankingExercise(Sport.Powerlifting, ExerciseId.Deadlift)) in actions)
    }

    @Test
    fun `al subir la lista se cierra la cabecera y el titulo de la barra compacta abre la hoja`() {
        compose.setContent { HbTheme { RankingScreen(rows(), onAction = { actions += it }) } }
        compose.onNodeWithTag(RANKING_COMPACT_TAG).assertDoesNotExist()

        compose.onNodeWithTag(RANKING_LIST_TAG).performTouchInput { swipeUp() }
        compose.waitForIdle()

        val title = hasText("SENTADILLA") and hasAnyAncestor(hasTestTag(RANKING_COMPACT_TAG))
        compose.onNode(title).assertIsDisplayed().performClick()
        assertEquals(RankingAction.SeeAllExercises, actions.last())
    }

    @Test
    fun `las franjas de nivel solo salen con un genero elegido`() {
        val levels = (1..50).map { row(it, if (it <= 3) Level.Elite else Level.Advanced) }
        var state by mutableStateOf(
            RankingUiState(content = RankingContent.Rows(RankingWindow(levels, 0, 50, 130, 50, null))),
        )
        compose.setContent { HbTheme { RankingScreen(state, onAction = {}) } }
        compose.onNodeWithText("ÉLITE").assertDoesNotExist()

        state = state.copy(query = state.query.copy(gender = Gender.Female))
        compose.waitForIdle()

        compose.onNodeWithText("ÉLITE").assertIsDisplayed()
        compose.onNodeWithText("DESDE 120 KG").assertIsDisplayed()
    }

    // Hojas de filtro (RNK-04)

    @Test
    fun `los chips activos dicen la opcion elegida y con varias cuantas mas`() {
        val query = RankingQuery(
            Sport.Powerlifting,
            ExerciseId.Squat,
            order = RankingOrder.HitPoints,
            gender = Gender.Female,
            levels = setOf(Level.Advanced, Level.Elite),
        )
        compose.setContent { HbTheme { RankingScreen(rows(query), onAction = {}) } }

        compose.onNodeWithText("HITPOINTS").assertExists()
        compose.onNodeWithText("MUJER").assertExists()
        compose.onNodeWithText("ÉLITE +1").assertExists()
        compose.onNodeWithText("EDAD").assertExists()
        compose.onNodeWithText("ORDEN").assertDoesNotExist()
        compose.onNodeWithText("GÉNERO").assertDoesNotExist()
    }

    @Test
    fun `elegir en la hoja de orden la cierra y aplica`() {
        compose.setContent {
            HbTheme { RankingScreen(rows().copy(sheet = RankingSheet.Order), onAction = { actions += it }) }
        }

        compose.onNodeWithText("HITPOINTS").performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()

        assertEquals(RankingAction.ChangeFilters(RankingFilters(order = RankingOrder.HitPoints)), actions.last())
    }

    @Test
    fun `elegir mujer en la hoja de genero la cierra y aplica`() {
        compose.setContent {
            HbTheme { RankingScreen(rows().copy(sheet = RankingSheet.Gender), onAction = { actions += it }) }
        }

        compose.onNodeWithText("MUJER").performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()

        assertEquals(RankingAction.ChangeFilters(RankingFilters(gender = Gender.Female)), actions.last())
    }

    @Test
    fun `en la hoja de nivel tocar marca sin cerrar y con ambos no hay rangos`() {
        var state by mutableStateOf(rows().copy(sheet = RankingSheet.Level, draft = RankingFilters()))
        compose.setContent {
            HbTheme {
                RankingScreen(state, onAction = { action ->
                    actions += action
                    if (action is RankingAction.ToggleLevel) {
                        state = state.copy(draft = state.sheetFilters.copy(levels = state.sheetFilters.levels.toggled(action.level)))
                    }
                })
            }
        }
        compose.onNodeWithText("DESDE 170 KG").assertDoesNotExist()

        compose.onNodeWithText("AVANZADO").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("ÉLITE").performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()

        assertEquals(
            listOf(RankingAction.ToggleLevel(Level.Advanced), RankingAction.ToggleLevel(Level.Elite)),
            actions.filter { it !is RankingAction.ListScrolled },
        )
        compose.onNode(hasText("AVANZADO") and hasAnyAncestor(hasTestTag(RANKING_FILTER_SHEET_TAG))).assertIsDisplayed()
        // Casillas marcadas (selección múltiple) y «Todos los niveles» sin marcar.
        compose.onNode(hasText("AVANZADO").and(isToggleable())).assertIsOn()
        compose.onNode(hasText("TODOS LOS NIVELES").and(isToggleable())).assertIsOff()
    }

    @Test
    fun `con hombre la hoja de nivel trae los rangos de la tabla`() {
        val query = RankingQuery(Sport.Powerlifting, ExerciseId.Squat, gender = Gender.Male)
        compose.setContent {
            HbTheme {
                RankingScreen(rows(query).copy(sheet = RankingSheet.Level, draft = RankingFilters(gender = Gender.Male)), onAction = {})
            }
        }

        // La lista también tiene franjas («Élite · Desde 170 kg»): las opciones son las de la hoja.
        val inSheet = hasAnyAncestor(hasTestTag(RANKING_FILTER_SHEET_TAG))
        compose.onNode(hasText("DESDE 170 KG") and inSheet).assertExists()
        compose.onNode(hasText("140–169 KG") and inSheet).assertExists()
        compose.onNode(hasText("HASTA 59 KG") and inSheet).assertExists()
    }

    @Test
    fun `sin filas con filtros es sin resultados con los filtros activos`() {
        val query = RankingQuery(
            Sport.Powerlifting,
            ExerciseId.Squat,
            order = RankingOrder.HitPoints,
            gender = Gender.Female,
            levels = setOf(Level.Elite),
            ages = setOf(AgeGroup.Masters),
        )
        compose.setContent {
            HbTheme { RankingScreen(RankingUiState(query = query, content = RankingContent.Empty), onAction = {}) }
        }

        compose.onNodeWithText("SIN RESULTADOS").assertIsDisplayed()
        compose.onNodeWithText("Ningún Hit coincide con Mujer · Élite · Masters. Prueba a quitar algún filtro.")
            .assertIsDisplayed()
    }

    @Test
    fun `sin filas y sin filtros es todavia no hay hits`() {
        compose.setContent { HbTheme { RankingScreen(RankingUiState(content = RankingContent.Empty), onAction = {}) } }

        compose.onNodeWithText("TODAVÍA NO HAY HITS").assertIsDisplayed()
    }

    @Test
    fun `la hoja de lugar trae los contadores y el pais y elegir nacional la cierra y aplica`() {
        val state = rows().copy(
            sheet = RankingSheet.Place,
            placeCounts = mapOf(Place.World to 18492, Place.National to 2104),
            myCountry = "ES",
            myCountryLoaded = true,
        )
        compose.setContent { HbTheme { RankingScreen(state, onAction = { actions += it }) } }

        val inSheet = hasAnyAncestor(hasTestTag(RANKING_FILTER_SHEET_TAG))
        compose.onNode(hasText("18.492 COMPETIDORES") and inSheet).assertExists()
        compose.onNode(hasText("ESPAÑA · 2.104 COMPETIDORES") and inSheet).assertExists()
        compose.onNode(hasText("TU UBICACIÓN · RADIO DE 50 KM") and inSheet).assertExists()

        compose.onNode(hasText("NACIONAL") and inSheet).performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()

        assertEquals(RankingAction.ChangeFilters(RankingFilters(place = Place.National)), actions.last())
    }

    @Test
    fun `actual cierra la hoja y pide la ubicacion`() {
        compose.setContent { HbTheme { RankingScreen(rows().copy(sheet = RankingSheet.Place), onAction = { actions += it }) } }

        compose.onNodeWithText("ACTUAL").performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()

        assertEquals(RankingAction.SelectNear, actions.last())
    }

    @Test
    fun `sin pais en el perfil nacional esta deshabilitado con su aviso`() {
        val state = RankingUiState(
            content = RankingContent.Rows(window(me = null)),
            sheet = RankingSheet.Place,
            myCountry = null,
            myCountryLoaded = true,
        )
        compose.setContent { HbTheme { RankingScreen(state, onAction = { actions += it }) } }

        compose.onNode(hasText("NACIONAL") and hasAnyAncestor(hasTestTag(RANKING_FILTER_SHEET_TAG))).assertIsNotEnabled()
        compose.onNodeWithText("AÑADE TU PAÍS EN TU PERFIL").assertExists()
    }

    @Test
    fun `los chips de lugar dicen nacional o actual y sin resultados lo nombra`() {
        var state by mutableStateOf(rows(RankingQuery(Sport.Powerlifting, ExerciseId.Squat, place = Place.National)))
        compose.setContent { HbTheme { RankingScreen(state, onAction = {}) } }
        compose.onNodeWithText("NACIONAL").assertExists()
        compose.onNodeWithText("LUGAR").assertDoesNotExist()

        state = RankingUiState(
            query = RankingQuery(Sport.Powerlifting, ExerciseId.Squat, gender = Gender.Female, place = Place.Near),
            content = RankingContent.Empty,
        )
        compose.waitForIdle()
        compose.onNodeWithText("ACTUAL").assertExists()
        compose.onNodeWithText("Ningún Hit coincide con Mujer · Actual. Prueba a quitar algún filtro.").assertIsDisplayed()
    }

    @Test
    fun `los avisos de ubicacion se cierran con aceptar`() {
        var state by mutableStateOf(rows().copy(dialog = RankingDialog.LocationPermissionDenied))
        compose.setContent {
            HbTheme {
                RankingScreen(state, onAction = { action ->
                    actions += action
                    if (action == RankingAction.DismissDialog) state = state.copy(dialog = null)
                })
            }
        }
        compose.onNodeWithText("PERMISO DE UBICACIÓN NECESARIO").assertExists()

        compose.onNodeWithText("ACEPTAR").performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
        assertEquals(RankingAction.DismissDialog, actions.last())

        state = state.copy(dialog = RankingDialog.NearNoLocation)
        compose.waitForIdle()
        compose.onNodeWithText("GUARDA TU UBICACIÓN").assertExists()
        compose.onNodeWithText("Para ver quién levanta cerca de ti, guarda tu ubicación.").assertExists()
    }

    @Test
    fun `la lupa abre la busqueda bajo la barra compacta y escribir la pide`() {
        var state by mutableStateOf(rows())
        compose.setContent {
            HbTheme {
                RankingScreen(state, onAction = { action ->
                    actions += action
                    when (action) {
                        RankingAction.OpenSearch -> state = state.copy(searchOpen = !state.searchOpen)
                        is RankingAction.SearchChanged -> state = state.copy(searchText = action.text)
                        else -> Unit
                    }
                })
            }
        }
        compose.onNodeWithTag(RANKING_SEARCH_TAG).assertDoesNotExist()

        compose.onNodeWithContentDescription("Buscar competidor").performClick()
        compose.waitForIdle()

        compose.onNodeWithTag(RANKING_COMPACT_TAG).assertIsDisplayed()
        compose.onNodeWithTag(RANKING_SEARCH_TAG).assertIsDisplayed()
        compose.onNodeWithText("Buscar competidor").assertIsDisplayed()
        compose.onNodeWithTag(RANKING_SEARCH_TAG).performTextInput("raf")
        assertEquals(RankingAction.SearchChanged("raf"), actions.last { it !is RankingAction.ListScrolled })

        // La lupa de la barra compacta la cierra.
        compose.onNodeWithContentDescription("Cerrar búsqueda").performClick()
        compose.waitForIdle()
        assertEquals(RankingAction.OpenSearch, actions.last { it !is RankingAction.ListScrolled })
        compose.onNodeWithTag(RANKING_SEARCH_TAG).assertDoesNotExist()
    }

    @Test
    fun `sin coincidencias de la busqueda es sin resultados con lo buscado`() {
        val query = RankingQuery(Sport.Powerlifting, ExerciseId.Squat, q = "zzz")
        compose.setContent {
            HbTheme {
                RankingScreen(
                    RankingUiState(query = query, content = RankingContent.Empty, searchOpen = true, searchText = "zzz"),
                    onAction = {},
                )
            }
        }

        compose.onNodeWithText("SIN RESULTADOS").assertIsDisplayed()
        compose.onNodeWithText("Ningún competidor coincide con «zzz». Prueba con otro nombre.").assertIsDisplayed()
    }

    private companion object {
        /** «Ver» de Tu posición (su lectura de TalkBack). */
        const val SEE = "Ver tu puesto en la lista"
    }
}
