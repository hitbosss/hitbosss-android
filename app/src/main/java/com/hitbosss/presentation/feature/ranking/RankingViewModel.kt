package com.hitbosss.presentation.feature.ranking

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hitbosss.core.RefreshCoordinator
import com.hitbosss.core.RefreshReason
import com.hitbosss.core.network.UiError
import com.hitbosss.core.network.toApiError
import com.hitbosss.core.network.toUiError
import com.hitbosss.domain.model.AgeGroup
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.Gender
import com.hitbosss.domain.model.Level
import com.hitbosss.domain.model.Place
import com.hitbosss.domain.model.RankingOrder
import com.hitbosss.domain.model.RankingPage
import com.hitbosss.domain.model.RankingPaging
import com.hitbosss.domain.model.RankingQuery
import com.hitbosss.domain.model.RankingRow
import com.hitbosss.domain.model.RankingWindow
import com.hitbosss.domain.model.Sport
import com.hitbosss.domain.model.UserRef
import com.hitbosss.domain.repository.AuthRepository
import com.hitbosss.domain.repository.RankingPageRepository
import com.hitbosss.domain.repository.RankingRepository
import com.hitbosss.domain.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject

/** Lo que hay bajo los filtros (RNK-01.1–01.6). */
sealed interface RankingContent {
    /** Primera carga (RNK-01.2) o tras cambiar los filtros: skeleton de la lista. */
    data object Loading : RankingContent

    /** No se pudo cargar y no hay nada que enseñar: RNK-01.5 si [UiError.offline], si no RNK-01.6. */
    data class Error(val error: UiError) : RankingContent

    /** `total == 0` (RNK-01.3). */
    data object Empty : RankingContent

    /** El tramo cargado del ranking ([RankingWindow]: filas, `total` y `me`). */
    data class Rows(val window: RankingWindow) : RankingContent
}

/** Orden y filtros de los chips (RNK-04); los cambia cada hoja. Por defecto, kilos y sin filtros. */
data class RankingFilters(
    val order: RankingOrder = RankingOrder.Kg,
    val gender: Gender? = null,
    val levels: Set<Level> = emptySet(),
    val ages: Set<AgeGroup> = emptySet(),
    val place: Place = Place.World,
) {
    /** Algún filtro que crea otro ranking (Género, Nivel, Edad o Lugar; el orden no filtra): «Sin resultados». */
    val filtering: Boolean
        get() = gender != null || levels.isNotEmpty() || ages.isNotEmpty() || place != Place.World
}

/**
 * Selección múltiple de Nivel y Edad (RNK-04.6, RNK-04.8): marcar una opción no desmarca las demás y la opción neutra
 * ([option] `null`: «Todos los niveles», «Todas las edades») las desmarca todas. Sin ninguna marcada = la neutra.
 */
internal fun <T> Set<T>.toggled(option: T?): Set<T> = when (option) {
    null -> emptySet()
    in this -> this - option
    else -> this + option
}

/** Chip de la fila de filtros, en el orden del Figma. */
enum class RankingFilterChip { Order, Gender, Level, Age, Place }

/** Hoja abierta sobre el Ranking. */
enum class RankingSheet {
    /** «Todos los ejercicios» (RNK-03.2). */
    Exercises,

    /** «Ordenar por» (RNK-04.2): una opción, se cierra al elegir (B49). */
    Order,

    /** «Género» (RNK-04.4): una opción, se cierra al elegir. */
    Gender,

    /** «Nivel del levantamiento» (RNK-04.6): varias, se aplican al cerrar la hoja (B49). */
    Level,

    /** «Categoría de edad» (RNK-04.8): varias, se aplican al cerrar la hoja. */
    Age,

    /** «Localización» (RNK-04.10): una opción, se cierra al elegir; «Actual» pasa antes por el permiso. */
    Place,
}

/** Aviso (Dialog del DS) sobre el Ranking. */
enum class RankingDialog {
    /** Permiso de ubicación denegado al elegir «Actual» (RNK-04.10, paso 3): se mantiene el lugar anterior. */
    LocationPermissionDenied,

    /** `RANK_NEAR_NO_LOCATION` (paso 4): «Actual» sin ubicación guardada; se vuelve al lugar anterior. */
    NearNoLocation,
}

/** Página en camino por el scroll. */
enum class RankingPageDirection { Next, Previous }

/**
 * Llevar la lista a la fila [index] de la ventana («Ver», RNK-06.2): animado si ya estaba cargada; de golpe si se acaba
 * de cargar su página. La pantalla avisa con [RankingAction.ScrollHandled] cuando lo ha hecho.
 */
data class RankingScrollRequest(val index: Int, val animate: Boolean)

/**
 * Lo que pinta el Ranking.
 *
 * @param query lo que se pide al servidor (deporte, ejercicio, orden, filtros y búsqueda).
 * @param competitorCounts «{n} competidores» de cada ranking del carrusel y de «Todos los ejercicios»: competidores
 *   **sin filtros** (Q24), de `/summary`; falta mientras no ha llegado (sin cifra; hero en skeleton si además carga).
 * @param refreshing pull-to-refresh en curso.
 * @param loadingPage página siguiente o anterior en camino (spinner al final de la lista con [RankingPageDirection.Next]).
 * @param sheet hoja abierta.
 * @param draft lo marcado en la hoja de Nivel o de Edad abierta, que se aplica al cerrarla (B49); `null` sin ella.
 * @param searchOpen campo de búsqueda abierto bajo la barra compacta (RNK-05.5).
 * @param searchText lo escrito; llega a [RankingQuery.q] tras el *debounce* (A21).
 * @param placeCounts competidores del ejercicio activo en Global y Nacional con el resto de filtros (hoja Localización,
 *   H3); falta mientras no ha llegado.
 * @param myCountry país del perfil propio (Nacional, RNK-04.11); `null` si no tiene o aún no se sabe ([myCountryLoaded]).
 * @param dialog aviso abierto.
 * @param photo fila cuya foto se ve en el visor (RNK-08.2); solo filas con foto (B8).
 * @param locatingNear «Actual» leyendo la ubicación (hasta [LOCATION_TIMEOUT_MS]): la lista va en skeleton (no dibujado,
 *   B6) y la de antes se queda debajo por si se cancela o falla guardar.
 */
data class RankingUiState(
    val query: RankingQuery = RankingQuery(RankingCarousel.default.sport, RankingCarousel.default.exercise),
    val content: RankingContent = RankingContent.Loading,
    val competitorCounts: Map<RankingExercise, Int> = emptyMap(),
    val refreshing: Boolean = false,
    val loadingPage: RankingPageDirection? = null,
    val scrollRequest: RankingScrollRequest? = null,
    val sheet: RankingSheet? = null,
    val draft: RankingFilters? = null,
    val searchOpen: Boolean = false,
    val searchText: String = "",
    val placeCounts: Map<Place, Int> = emptyMap(),
    val myCountry: String? = null,
    val myCountryLoaded: Boolean = false,
    val dialog: RankingDialog? = null,
    val photo: RankingRow? = null,
    val locatingNear: Boolean = false,
) {
    /** Ranking activo (página del carrusel). */
    val exercise: RankingExercise get() = query.rankingExercise

    /** Competidores del ranking activo, sin filtros; `null` mientras no se sabe. */
    val competitors: Int? get() = competitorCounts[exercise]

    val filters: RankingFilters
        get() = RankingFilters(query.order, query.gender, query.levels, query.ages, query.place)

    val window: RankingWindow? get() = (content as? RankingContent.Rows)?.window

    /** Lo que marca la hoja abierta: el borrador de Nivel o Edad o, si no, los filtros aplicados. */
    val sheetFilters: RankingFilters get() = draft ?: filters

    /** «Tu posición»: solo con filas y si compites con estos filtros (B46). */
    val me: RankingRow? get() = window?.me

    /** Hay una búsqueda aplicada (`q`): «Sin resultados» habla de ella (RNK-05.5). */
    val searching: Boolean get() = !query.q.isNullOrBlank()

    /** País del usuario para Nacional: el del perfil o, mientras no llega, el de su fila. */
    val countryCode: String? get() = myCountry ?: me?.user?.countryCode?.takeIf { it.isNotBlank() }

    /** «Nacional» se puede elegir salvo que el perfil no tenga país (B49: deshabilitado con aviso). */
    val nationalAvailable: Boolean get() = !myCountryLoaded || countryCode != null

    /** Chip activo (negro): su filtro no es el valor por defecto. */
    fun isActive(chip: RankingFilterChip): Boolean = when (chip) {
        RankingFilterChip.Order -> query.order != RankingOrder.Kg
        RankingFilterChip.Gender -> query.gender != null
        RankingFilterChip.Level -> query.levels.isNotEmpty()
        RankingFilterChip.Age -> query.ages.isNotEmpty()
        RankingFilterChip.Place -> query.place != Place.World
    }
}

/** Lo que hace el usuario en el Ranking. */
sealed interface RankingAction {
    /** «Reintentar» del estado de error o sin conexión. */
    data object Retry : RankingAction

    /** Pull-to-refresh: recarga desde el puesto 1 con la misma query. */
    data object Refresh : RankingAction

    /** Filas visibles (índices en la ventana): pide la página siguiente o la anterior si hace falta. */
    data class ListScrolled(val firstVisibleIndex: Int, val lastVisibleIndex: Int) : RankingAction

    /** «Reintentar» del Toast de una página que falló. */
    data class RetryPage(val direction: RankingPageDirection) : RankingAction

    /** «Ver» de «Tu posición» (RNK-06). */
    data object SeeMyPosition : RankingAction

    /** La pantalla ya hizo el [RankingUiState.scrollRequest]. */
    data object ScrollHandled : RankingAction

    /**
     * Opción de una hoja de una sola opción (Orden, Género): cierra la hoja y, si cambia algo, ranking nuevo desde el
     * puesto 1 (B49).
     */
    data class ChangeFilters(val filters: RankingFilters) : RankingAction

    /** Chip tocado: abre su hoja. */
    data class OpenFilter(val chip: RankingFilterChip) : RankingAction

    /** Opción de la hoja de Nivel: marca o desmarca [level]; `null` = «Todos los niveles». Se aplica al cerrar. */
    data class ToggleLevel(val level: Level?) : RankingAction

    /** Opción de la hoja de Edad: marca o desmarca [age]; `null` = «Todas las edades». Se aplica al cerrar. */
    data class ToggleAge(val age: AgeGroup?) : RankingAction

    /** Lupa del header (RNK-05.5): abre el campo de búsqueda o, si ya está abierto, lo cierra (como [CloseSearch]). */
    data object OpenSearch : RankingAction

    /** Atrás con la búsqueda abierta: la cierra, borra `q` y recarga. */
    data object CloseSearch : RankingAction

    /** Texto del campo de búsqueda; se aplica tras 400 ms sin escribir (A21). */
    data class SearchChanged(val text: String) : RankingAction

    /** «Actual» en la hoja Localización: cierra la hoja y pide el permiso de ubicación ([RankingEvent]). */
    data object SelectNear : RankingAction

    /** Respuesta al permiso de ubicación (o ya concedido): con él, guarda la ubicación y pide `place=near`. */
    data class LocationPermissionResult(val granted: Boolean) : RankingAction

    /** Cierra el aviso. */
    data object DismissDialog : RankingAction

    /** «Ver todos» del hero o título de la barra compacta: abre «Todos los ejercicios» (RNK-03.2). */
    data object SeeAllExercises : RankingAction

    /**
     * Página del carrusel asentada ([swiped]) u opción de «Todos los ejercicios» (RNK-02, RNK-03.3). Con [swiped], la
     * petición espera [CAROUSEL_SETTLE_MS] por si llega otro deslizamiento.
     */
    data class SelectExercise(val exercise: RankingExercise, val swiped: Boolean = false) : RankingAction

    /**
     * La hoja abierta se ha cerrado sin elegir («Cerrar», velo, deslizar o atrás). En Nivel y Edad aplica lo marcado
     * (B49).
     */
    data object DismissSheet : RankingAction

    /** Fila tocada: Ver Hit (RNK-07.1) de su Hit ([openHitId]). */
    data class OpenHit(val row: RankingRow) : RankingAction

    /** Foto de una fila tocada: abre el visor (RNK-08.2); sin foto no abre nada (B8). */
    data class OpenPhoto(val row: RankingRow) : RankingAction

    /** Visor cerrado (X, deslizar o atrás). */
    data object ClosePhoto : RankingAction

    /** «Ver perfil» del visor: cierra el visor y abre la ficha del competidor (RNK-08.2 → profile.md PRF-06.1). */
    data object ViewProfile : RankingAction
}

/**
 * El Hit que abre una fila (B48): en un ejercicio, el que cuenta; en `official` (sin `hitId`), el primero de los que
 * suman (H15). `null` si la fila no trae ninguno (no abre nada).
 */
internal val RankingRow.openHitId: Int?
    get() = hitId ?: hits.firstOrNull()?.hitId

/** Un solo uso. */
sealed interface RankingEvent {
    /** Toast de error con la lista ya en pantalla (RNK-01.5 «con datos guardados»); [retry] para «Reintentar». */
    data class ShowError(val error: UiError, val retry: RankingAction?) : RankingEvent

    /** Pedir el permiso de ubicación (aproximada basta) y responder con [RankingAction.LocationPermissionResult]. */
    data object RequestLocationPermission : RankingEvent

    /** Abrir Ver Hit (RNK-07.1). */
    data class OpenHit(val hitId: Int) : RankingEvent

    /** Abrir la ficha del competidor (PRF-06.1) con lo que da su fila (cabecera de error, profile.md H13). */
    data class OpenProfile(val user: UserRef) : RankingEvent
}

/**
 * Ranking v2 (ranking.md RNK-01, RNK-06; «Paginación y carga incremental»). La app no ordena, filtra ni numera: pinta
 * la [RankingWindow] de lo que devuelve el servidor.
 *
 * - **Cargas que sustituyen la ventana** ([loadJob]): la primera, reintentar, pull-to-refresh, la de
 *   [RefreshCoordinator] (tras publicar un Hit), filtros nuevos y la página de tu puesto de «Ver». Cada una cancela la
 *   anterior y la página en camino; tras la llamada, `ensureActive()` (el `runCatching` del repositorio también atrapa
 *   la cancelación: sin esto, una respuesta cancelada se pintaría como error o entraría en la ventana nueva).
 * - **Páginas por scroll** ([pageJob]): una sola en camino; si falla, Toast con «Reintentar» sin vaciar la lista y no
 *   se vuelve a pedir sola hasta que se toque (límite de 50 peticiones/min, H19).
 * - **«Ver»**: si tu fila está cargada, se va a ella; si no, se sustituye la ventana por la página de tu puesto
 *   ([RankingPaging.pageOffsetOf]) y la lista crece hacia arriba y hacia abajo. Con una búsqueda activa y tu fila
 *   fuera de los resultados, se quita la búsqueda (los offsets con `q` no son puestos; no dibujado). Mientras la
 *   pantalla no ha llevado la lista a tu fila, el scroll no pide páginas (llegaría la ventana nueva con la lista aún
 *   arriba y pediría la anterior sin que nadie suba).
 * - **Competidores** (hero, barra compacta y «Todos los ejercicios»): `/summary` de los dos deportes **sin filtros**
 *   (Q24: el Figma mantiene la cifra en todos los estados filtrados), al entrar y en cada recarga; una página del
 *   ranking sin filtros ni búsqueda trae la misma cifra y la actualiza.
 * - **Cambiar de ejercicio** (carrusel u hoja): ranking nuevo desde el puesto 1 con los mismos filtros (Q34). La
 *   página se guarda y al abrir la app se vuelve a ella; la primera vez, Powerhit · Sumatorio (F15.43, F15.44). Los filtros no.
 * - **Hojas de filtro** (RNK-04, B49): Orden y Género se cierran al elegir; Nivel y Edad guardan lo marcado en
 *   [RankingUiState.draft] y lo aplican al cerrar la hoja. Todos los filtros van juntos en la misma petición (AND) y
 *   cada cambio es un ranking nuevo desde el puesto 1.
 * - **Localización** (RNK-04.10, H3, H12, H13, B49): al abrir la hoja, competidores de Global y Nacional con el resto de
 *   filtros (`/summary` por lugar, 2 peticiones; se guardan mientras no cambien los filtros) y, una vez, el país del
 *   perfil (sin país, Nacional deshabilitado). «Actual»: permiso de ubicación → se lee la ubicación y se guarda en el
 *   perfil (v1 `PATCH personal-info`; el servidor la redondea) cada vez que se elige → `place=near`. Permiso denegado:
 *   aviso y se queda el lugar anterior. Sin poder leer la ubicación se pide igual (vale la guardada antes); si el
 *   servidor responde `RANK_NEAR_NO_LOCATION`, aviso y vuelta al lugar anterior. Si falla guardar, Toast y nada más.
 * - **Búsqueda** (RNK-05.5, A21, H19): lo escrito llega a `q` tras 400 ms sin escribir (cada búsqueda nueva cancela la
 *   petición anterior al lanzarse); borrar el texto quita `q` sin esperar. Cerrar el campo borra `q` y recarga. Cambiar
 *   de ejercicio o de filtros conserva la búsqueda.
 */
@HiltViewModel
class RankingViewModel @Inject constructor(
    private val repository: RankingRepository,
    refreshCoordinator: RefreshCoordinator,
    @ApplicationContext private val context: Context,
    private val userRepository: UserRepository,
    private val authRepository: AuthRepository,
    private val locationService: RankingLocationService,
    private val pageRepository: RankingPageRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(
        RankingCarousel.initial(pageRepository.lastPage()?.let { (sport, exercise) -> RankingExercise(sport, exercise) })
            .let { page -> RankingUiState(query = RankingQuery(page.sport, page.exercise)) },
    )
    val state: StateFlow<RankingUiState> = _state.asStateFlow()

    private val _events = Channel<RankingEvent>(Channel.BUFFERED)
    val events: Flow<RankingEvent> = _events.receiveAsFlow()

    private var loadJob: Job? = null
    private var pageJob: Job? = null
    private var summaryJob: Job? = null
    private var searchJob: Job? = null
    private var placeCountsJob: Job? = null
    private var countryJob: Job? = null
    private var nearJob: Job? = null

    /** Filtros (sin lugar ni búsqueda) de los que son [RankingUiState.placeCounts]. */
    private var placeCountsQuery: RankingQuery? = null

    /** Lugar al que se vuelve si «Actual» no tiene ubicación guardada. */
    private var placeBeforeNear: Place = Place.World

    /** Una página por scroll falló: no se pide otra sola hasta «Reintentar» o una carga nueva. */
    private var pagingBlocked = false

    init {
        reload(Reload.Initial)
        // Los competidores sin filtros solo cambian con los Hits (no con la unidad ni con la ficha).
        viewModelScope.launch {
            refreshCoordinator.ranking.collect { reason -> reload(Reload.Silent, competitors = reason == RefreshReason.Hits) }
        }
    }

    fun onAction(action: RankingAction) {
        when (action) {
            RankingAction.Retry -> reload(Reload.Initial)
            RankingAction.Refresh -> {
                // Tirar pide lo último, no las páginas en caché del repositorio (F12.2).
                repository.forgetCachedPages()
                reload(Reload.Refresh)
            }
            is RankingAction.ListScrolled -> onScrolled(action.firstVisibleIndex, action.lastVisibleIndex)
            is RankingAction.RetryPage -> {
                pagingBlocked = false
                loadPage(action.direction)
            }
            RankingAction.SeeMyPosition -> seeMyPosition()
            RankingAction.ScrollHandled -> _state.update { it.copy(scrollRequest = null) }
            is RankingAction.ChangeFilters -> {
                _state.update { it.copy(sheet = null, draft = null) }
                changeFilters(action.filters)
            }
            is RankingAction.OpenFilter -> openFilter(action.chip)
            is RankingAction.ToggleLevel -> _state.update { state ->
                val draft = state.draft ?: return@update state
                state.copy(draft = draft.copy(levels = draft.levels.toggled(action.level)))
            }
            is RankingAction.ToggleAge -> _state.update { state ->
                val draft = state.draft ?: return@update state
                state.copy(draft = draft.copy(ages = draft.ages.toggled(action.age)))
            }
            RankingAction.SeeAllExercises -> _state.update { it.copy(sheet = RankingSheet.Exercises) }
            is RankingAction.SelectExercise -> selectExercise(action.exercise, action.swiped)
            RankingAction.DismissSheet -> {
                val draft = _state.value.draft
                _state.update { it.copy(sheet = null, draft = null) }
                if (draft != null) changeFilters(draft)
            }
            RankingAction.OpenSearch ->
                if (_state.value.searchOpen) closeSearch() else _state.update { it.copy(searchOpen = true) }
            RankingAction.CloseSearch -> closeSearch()
            is RankingAction.SearchChanged -> onSearchChanged(action.text)
            RankingAction.SelectNear -> {
                _state.update { it.copy(sheet = null, draft = null) }
                _events.trySend(RankingEvent.RequestLocationPermission)
            }
            is RankingAction.LocationPermissionResult ->
                if (action.granted) useCurrentLocation() else _state.update { it.copy(dialog = RankingDialog.LocationPermissionDenied) }
            RankingAction.DismissDialog -> _state.update { it.copy(dialog = null) }
            is RankingAction.OpenHit -> action.row.openHitId?.let { _events.trySend(RankingEvent.OpenHit(it)) }
            is RankingAction.OpenPhoto ->
                if (!action.row.user.profilePic.isNullOrBlank()) _state.update { it.copy(photo = action.row) }
            RankingAction.ClosePhoto -> _state.update { it.copy(photo = null) }
            RankingAction.ViewProfile -> {
                val row = _state.value.photo ?: return
                _state.update { it.copy(photo = null) }
                _events.trySend(RankingEvent.OpenProfile(row.user))
            }
        }
    }

    private enum class Reload {
        /** Al entrar y con «Reintentar»: skeleton si no hay filas. */
        Initial,

        /** Pull-to-refresh: indicador; si falla con filas, Toast. */
        Refresh,

        /** Tras publicar un Hit o cambiar la unidad o la ficha: sin indicador ni Toast. */
        Silent,
    }

    /** Con [competitors], también `/summary` de cada deporte. */
    private fun reload(kind: Reload, competitors: Boolean = true) {
        if (competitors) loadCompetitors()
        val hadRows = _state.value.window != null
        _state.update {
            it.copy(
                content = if (kind == Reload.Initial && !hadRows) RankingContent.Loading else it.content,
                refreshing = kind == Reload.Refresh,
            )
        }
        replaceWindow(offset = 0) { result ->
            result.fold(
                onSuccess = { page -> showPage(page) },
                onFailure = { error -> onReloadFailed(error, kind) },
            )
        }
    }

    private fun openFilter(chip: RankingFilterChip) {
        val sheet = when (chip) {
            RankingFilterChip.Order -> RankingSheet.Order
            RankingFilterChip.Gender -> RankingSheet.Gender
            RankingFilterChip.Level -> RankingSheet.Level
            RankingFilterChip.Age -> RankingSheet.Age
            RankingFilterChip.Place -> RankingSheet.Place
        }
        if (sheet == RankingSheet.Place) {
            loadMyCountry()
            loadPlaceCounts()
        }
        val multiple = sheet == RankingSheet.Level || sheet == RankingSheet.Age
        _state.update { it.copy(sheet = sheet, draft = if (multiple) it.filters else null) }
    }

    private fun changeFilters(filters: RankingFilters) {
        cancelNear() // Lo que elige el usuario manda sobre un «Actual» a medias.
        val query = _state.value.query.copy(
            order = filters.order,
            gender = filters.gender,
            levels = filters.levels,
            ages = filters.ages,
            place = filters.place,
        )
        changeQuery(query)
    }

    /**
     * Con [swiped] (carrusel), la petición espera [CAROUSEL_SETTLE_MS]: un deslizamiento más dentro de ese tiempo la
     * cancela antes de salir, y pasar rápido por varios ejercicios pide solo el último.
     */
    private fun selectExercise(exercise: RankingExercise, swiped: Boolean) {
        cancelNear()
        // La página que se ve, para volver a ella al abrir la app (F15.43).
        if (exercise in RankingCarousel.pages) pageRepository.saveLastPage(exercise.sport, exercise.exercise)
        _state.update { it.copy(sheet = null) }
        changeQuery(
            _state.value.query.copy(sport = exercise.sport, exercise = exercise.exercise),
            delayMs = if (swiped) CAROUSEL_SETTLE_MS else 0L,
        )
    }

    /**
     * Ranking nuevo con puestos nuevos: se descarta la lista y se pide desde el puesto 1 («Paginación…»). Con [force],
     * aunque la query no cambie (otra vez «Actual» con la ubicación recién guardada). La petición sale tras [delayMs].
     */
    private fun changeQuery(query: RankingQuery, force: Boolean = false, delayMs: Long = 0L) {
        if (query == _state.value.query && !force) return
        _state.update { it.copy(query = query, content = RankingContent.Loading, refreshing = false) }
        replaceWindow(offset = 0, delayMs = delayMs) { result ->
            result.fold(
                onSuccess = { page -> showPage(page) },
                onFailure = { error -> onReloadFailed(error, Reload.Initial) },
            )
        }
    }

    private fun seeMyPosition() {
        val state = _state.value
        val window = state.window ?: return
        val me = window.me ?: return
        window.indexOfUser(me.user.id)?.let { index ->
            _state.update { it.copy(scrollRequest = RankingScrollRequest(index, animate = true)) }
            return
        }
        if (!state.query.q.isNullOrBlank()) {
            searchJob?.cancel()
            _state.update { it.copy(query = it.query.copy(q = null), searchOpen = false, searchText = "") }
        }
        replaceWindow(offset = RankingPaging.pageOffsetOf(me.position)) { result ->
            result.fold(
                onSuccess = { page ->
                    showPage(page)
                    val loaded = _state.value.window ?: return@fold
                    val myId = (page.me ?: me).user.id
                    val position = (page.me ?: me).position
                    val index = loaded.indexOfUser(myId)
                        ?: loaded.rows.indexOfFirst { it.position >= position }.takeIf { it >= 0 }
                        ?: 0
                    _state.update { it.copy(scrollRequest = RankingScrollRequest(index, animate = false)) }
                },
                onFailure = { error ->
                    _events.trySend(RankingEvent.ShowError(error.toUiError(context), RankingAction.SeeMyPosition))
                },
            )
        }
    }

    /**
     * Pide la página de [offset] con la query actual (tras [delayMs]) y la entrega a [onResult] si nadie la ha cancelado
     * antes.
     */
    private fun replaceWindow(offset: Int, delayMs: Long = 0L, onResult: (Result<RankingPage>) -> Unit) {
        loadJob?.cancel()
        pageJob?.cancel()
        pagingBlocked = false
        _state.update { it.copy(loadingPage = null) }
        val query = _state.value.query
        loadJob = viewModelScope.launch {
            if (delayMs > 0) delay(delayMs)
            val result = repository.getRankingPage(query, offset = offset)
            ensureActive()
            onResult(result)
            _state.update { it.copy(refreshing = false) }
        }
    }

    /** Competidores sin filtros de cada ranking: `/summary` de cada deporte (H19: 2 peticiones por recarga). */
    private fun loadCompetitors() {
        summaryJob?.cancel()
        summaryJob = viewModelScope.launch {
            val counts = Sport.entries.map { sport ->
                async { sport to repository.getRankingSummary(RankingQuery(sport, ExerciseId.Official)) }
            }.awaitAll()
            ensureActive()
            val loaded = counts.flatMap { (sport, result) ->
                result.getOrNull().orEmpty().map { RankingExercise(sport, it.exercise) to it.total }
            }
            // Si falla, se queda la cifra que hubiera (o ninguna): el hero no muestra error.
            _state.update { it.copy(competitorCounts = it.competitorCounts + loaded) }
        }
    }

    private fun showPage(page: RankingPage) {
        val window = RankingWindow.of(page)
        _state.update {
            // Sin filtros ni búsqueda, el `total` de la página es la cifra del hero (y llega aunque falle /summary).
            val unfiltered = it.filters == RankingFilters() && it.query.q.isNullOrBlank()
            it.copy(
                content = if (window.total == 0) RankingContent.Empty else RankingContent.Rows(window),
                competitorCounts = if (unfiltered) it.competitorCounts + (it.exercise to window.total) else it.competitorCounts,
                scrollRequest = null,
            )
        }
    }

    private fun onReloadFailed(throwable: Throwable, kind: Reload) {
        val apiError = throwable.toApiError()
        if (apiError?.errorCode == NEAR_NO_LOCATION && _state.value.query.place == Place.Near) {
            _state.update { it.copy(dialog = RankingDialog.NearNoLocation) }
            changeFilters(_state.value.filters.copy(place = placeBeforeNear))
            return
        }
        val error = throwable.toUiError(context, apiError)
        if (_state.value.window != null) {
            // Con la lista en pantalla se queda (RNK-01.5 «con datos guardados»).
            if (kind == Reload.Refresh) _events.trySend(RankingEvent.ShowError(error, RankingAction.Refresh))
        } else if (kind != Reload.Silent || _state.value.content !is RankingContent.Empty) {
            _state.update { it.copy(content = RankingContent.Error(error)) }
        }
    }

    private fun onSearchChanged(text: String) {
        _state.update { it.copy(searchText = text) }
        searchJob?.cancel()
        val q = text.trim().takeIf { it.isNotEmpty() }
        if (q == null) {
            changeQuery(_state.value.query.copy(q = null))
            return
        }
        searchJob = viewModelScope.launch {
            delay(SEARCH_DEBOUNCE_MS)
            changeQuery(_state.value.query.copy(q = q))
        }
    }

    private fun closeSearch() {
        searchJob?.cancel()
        _state.update { it.copy(searchOpen = false, searchText = "") }
        changeQuery(_state.value.query.copy(q = null))
    }

    /** País del perfil propio, una vez (Nacional: nombre, bandera y si se puede elegir). Si falla, se queda sin saber. */
    private fun loadMyCountry() {
        if (_state.value.myCountryLoaded || countryJob?.isActive == true) return
        val uid = authRepository.currentUser()?.uid ?: return
        countryJob = viewModelScope.launch {
            userRepository.getUser(uid).onSuccess { user ->
                val country = user.ref.countryCode?.trim()?.uppercase()?.takeIf { it.isNotEmpty() }
                _state.update { it.copy(myCountry = country, myCountryLoaded = true) }
            }
        }
    }

    /** Competidores de Global y Nacional para la hoja Localización (H3), si no los hay ya para estos filtros. */
    private fun loadPlaceCounts() {
        val base = _state.value.query.copy(place = Place.World, q = null)
        if (base == placeCountsQuery && (placeCountsJob?.isActive == true || _state.value.placeCounts.isNotEmpty())) return
        placeCountsQuery = base
        placeCountsJob?.cancel()
        _state.update { it.copy(placeCounts = emptyMap()) }
        val places = listOfNotNull(Place.World, Place.National.takeIf { _state.value.nationalAvailable })
        placeCountsJob = viewModelScope.launch {
            val results = places.map { place -> async { place to repository.getRankingSummary(base.copy(place = place)) } }
                .awaitAll()
            ensureActive()
            val counts = results.mapNotNull { (place, result) ->
                result.getOrNull()?.let { items -> place to (items.firstOrNull { it.exercise == base.exercise }?.total ?: 0) }
            }.toMap()
            _state.update { it.copy(placeCounts = counts) }
        }
    }

    private fun cancelNear() {
        nearJob?.cancel()
        _state.update { it.copy(locatingNear = false) }
    }

    /**
     * «Actual» con permiso: lee la ubicación (como mucho [LOCATION_TIMEOUT_MS], con la lista en skeleton), la guarda en
     * el perfil y pide el ranking de cerca. Sin ubicación (no se pudo leer o no llegó a tiempo) se pide igual: el
     * servidor usa la guardada o responde `RANK_NEAR_NO_LOCATION` ([onReloadFailed]).
     */
    private fun useCurrentLocation() {
        nearJob?.cancel()
        _state.update { it.copy(locatingNear = true) }
        nearJob = viewModelScope.launch {
            val location = withTimeoutOrNull(LOCATION_TIMEOUT_MS) { locationService.currentLocation() }
            val uid = authRepository.currentUser()?.uid
            if (location != null && uid != null) {
                val fields = mapOf("latitude" to location.latitude.toString(), "longitude" to location.longitude.toString())
                val saved = userRepository.updateProfile(uid, fields, null, null)
                ensureActive()
                saved.exceptionOrNull()?.let { error ->
                    _state.update { it.copy(locatingNear = false) }
                    _events.trySend(
                        RankingEvent.ShowError(error.toUiError(context), RankingAction.LocationPermissionResult(granted = true)),
                    )
                    return@launch
                }
                // Las páginas de Cerca en caché son de la ubicación anterior (F12.fix-1).
                repository.forgetCachedPages()
            }
            val filters = _state.value.filters
            if (filters.place != Place.Near) placeBeforeNear = filters.place
            val query = _state.value.query.copy(place = Place.Near)
            _state.update { it.copy(locatingNear = false) }
            changeQuery(query, force = true)
        }
    }

    private fun onScrolled(first: Int, last: Int) {
        if (pagingBlocked || loadJob?.isActive == true || pageJob?.isActive == true) return
        // Con «Ver» a medias las filas visibles son las de antes del salto (Hallazgos F4.2a).
        if (_state.value.scrollRequest != null) return
        val window = _state.value.window ?: return
        when {
            window.shouldLoadNext(last) -> loadPage(RankingPageDirection.Next)
            window.shouldLoadPrevious(first) -> loadPage(RankingPageDirection.Previous)
        }
    }

    private fun loadPage(direction: RankingPageDirection) {
        if (loadJob?.isActive == true || pageJob?.isActive == true) return
        val window = _state.value.window ?: return
        val offset = when (direction) {
            RankingPageDirection.Next -> window.nextOffset
            RankingPageDirection.Previous -> window.previousOffset
        } ?: return
        val query = _state.value.query
        _state.update { it.copy(loadingPage = direction) }
        pageJob = viewModelScope.launch {
            val result = repository.getRankingPage(query, offset = offset)
            ensureActive()
            result.fold(
                onSuccess = { page ->
                    _state.update { state ->
                        val current = state.window ?: return@update state.copy(loadingPage = null)
                        val grown = when (direction) {
                            RankingPageDirection.Next -> current.append(page)
                            RankingPageDirection.Previous -> current.prepend(page)
                        }
                        state.copy(content = RankingContent.Rows(grown), loadingPage = null)
                    }
                },
                onFailure = { error ->
                    pagingBlocked = true
                    _state.update { it.copy(loadingPage = null) }
                    _events.trySend(
                        RankingEvent.ShowError(error.toUiError(context), RankingAction.RetryPage(direction)),
                    )
                },
            )
        }
    }
}

/**
 * Lo más que se espera a la ubicación de «Actual» (F4.fix-3): después se pide near con la guardada. El servicio ya
 * acepta una ubicación reciente del sistema, así que lo normal es que llegue mucho antes.
 */
internal const val LOCATION_TIMEOUT_MS = 10_000L

/** Espera sin escribir antes de buscar (A21; límite de 50 peticiones/min, H19). */
internal const val SEARCH_DEBOUNCE_MS = 400L

/** Espera tras asentarse una página del carrusel antes de pedir su ranking (F12.1). */
internal const val CAROUSEL_SETTLE_MS = 300L

/** «Actual» sin ubicación guardada (409). */
private const val NEAR_NO_LOCATION = "RANK_NEAR_NO_LOCATION"
