package com.hitbosss.presentation.feature.profile

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hitbosss.R
import com.hitbosss.core.RefreshCoordinator
import com.hitbosss.core.network.UiError
import com.hitbosss.core.network.toUiError
import com.hitbosss.domain.model.ExerciseProgress
import com.hitbosss.domain.model.HitStatusFilter
import com.hitbosss.domain.model.HitSummary
import com.hitbosss.domain.model.Page
import com.hitbosss.domain.model.ProfileStats
import com.hitbosss.domain.model.ProfileTotals
import com.hitbosss.domain.model.Sport
import com.hitbosss.domain.model.UserSummary
import com.hitbosss.domain.model.WeightUnit
import com.hitbosss.domain.repository.AuthRepository
import com.hitbosss.domain.repository.ProfileRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Pestañas de la ficha (C2). */
enum class ProfileTab { Summary, Hits, Progress }

/** Chips de la pestaña Hits (PRF-01.3 Todos, 01.4 En ranking, 01.5 Superados). */
enum class HitsChip { All, Ranked, Beaten }

/** Segmentado «KG | HP» de la Ficha de estadísticas (PRF-01.1 / 01.2). */
enum class ProfileStatsMode { Weight, HitPoints }

/**
 * Lo cargado de una ficha: el perfil, sus totales (`ProfileStats`, B34) y el RK de cada disciplina (solo el propio;
 * `null` = sin puesto o no se pudo leer, se pinta «—»).
 */
data class ProfileData(
    val user: UserSummary,
    val totals: ProfileTotals,
    val positions: Map<Sport, Int?>,
)

sealed interface ProfileContent {
    data object Loading : ProfileContent
    data class Error(val error: UiError) : ProfileContent
    data class Loaded(val data: ProfileData) : ProfileContent
}

/**
 * Lo cargado de la pestaña Hits con el filtro de disciplina aplicado (los chips no piden nada: las dos secciones se
 * cargan siempre). Sin los ocultos del dueño (B35), ni en las listas ni en las cuentas.
 *
 * @param ranked «En ranking» (`status=ranked`, ≤ uno por ejercicio: una página), en orden de catálogo (como el Figma).
 * @param rankedCount su contador («En ranking · 9 Hits»): el `total` del servidor.
 * @param beaten «Superados» (`status=beaten`), los más recientes primero, página a página.
 * @param beatenCount su contador: el `total` del servidor menos los ocultos de esa disciplina.
 * @param beatenNextOffset `offset` de la siguiente página para el servidor (cuenta también los ocultos que se quitaron).
 * @param beatenServerTotal `total` del servidor de Superados (con ocultos): hay más mientras `nextOffset < total`.
 * @param sportCounts Hits de cada disciplina sin ocultos (hoja de filtro, «8 Hits», H6): sin filtro de chip.
 * @param loadingMore página siguiente de Superados en camino.
 */
data class HitsData(
    val ranked: List<HitSummary>,
    val rankedCount: Int,
    val beaten: List<HitSummary>,
    val beatenCount: Int,
    val beatenNextOffset: Int,
    val beatenServerTotal: Int,
    val sportCounts: Map<Sport, Int>,
    val loadingMore: Boolean = false,
) {
    /** Todos los Hits visibles del usuario, sin filtros (0 = usuario nuevo, PRF-01.8). */
    val totalCount: Int get() = sportCounts.values.sum()
    val canLoadMore: Boolean get() = beatenNextOffset < beatenServerTotal
}

sealed interface HitsContent {
    data object Loading : HitsContent
    data class Error(val error: UiError) : HitsContent
    data class Loaded(val data: HitsData) : HitsContent
}

/** Qué pinta la pestaña Hits con los datos, el chip y el filtro. */
sealed interface HitsView {
    /** PRF-01.8: sin Hits; sin chips ni botón de filtrar. */
    data object NewUser : HitsView

    /** PRF-01.9: la disciplina del filtro no tiene Hits; los chips y el filtro siguen. */
    data class NoResults(val sport: Sport) : HitsView

    /** PRF-01.3–01.5 y 01.7: las secciones del chip (una sección vacía se pinta con su «· 0 Hits»). */
    data class Sections(val showRanked: Boolean, val showBeaten: Boolean) : HitsView
}

sealed interface ProgressContent {
    data object Loading : ProgressContent
    data class Error(val error: UiError) : ProgressContent

    /** Progreso por ejercicio tal como llega (los cálculos de C6, en `progressUi`). Vacía = sin marcas. */
    data class Loaded(val items: List<ExerciseProgress>) : ProgressContent
}

/**
 * @param ownRoute la pestaña Perfil (`true`) o la ruta del perfil de otro (`false`): decide la cabecera mientras no hay
 *   datos; con datos manda `isOwn` del servidor (profile.md C1).
 * @param refreshing «tirar para recargar» en curso (la ficha sigue a la vista).
 */
data class ProfileUiState(
    val ownRoute: Boolean = true,
    val content: ProfileContent = ProfileContent.Loading,
    val tab: ProfileTab = ProfileTab.Summary,
    val statsMode: ProfileStatsMode = ProfileStatsMode.Weight,
    val refreshing: Boolean = false,
    val hits: HitsContent? = null,
    val hitsChip: HitsChip = HitsChip.All,
    val sportFilter: Set<Sport> = emptySet(),
    val filterDraft: Set<Sport>? = null,
    val progress: ProgressContent? = null,
) {
    /** Ficha propia: acciones Compartir · Editar · Ajustes y tabla «Mejores marcas». */
    val isOwn: Boolean get() = (content as? ProfileContent.Loaded)?.data?.user?.isOwn ?: ownRoute

    /** Qué pinta la pestaña Hits; `null` mientras no hay datos (cargando o error). */
    val hitsView: HitsView?
        get() {
            val data = (hits as? HitsContent.Loaded)?.data ?: return null
            val single = sportFilter.singleOrNull()
            return when {
                data.totalCount == 0 -> HitsView.NewUser
                single != null && (data.sportCounts[single] ?: 0) == 0 -> HitsView.NoResults(single)
                else -> HitsView.Sections(
                    showRanked = hitsChip != HitsChip.Beaten,
                    showBeaten = hitsChip != HitsChip.Ranked,
                )
            }
        }
}

/**
 * Deporte de la petición para el filtro de disciplina (H7): una marcada → esa; ninguna o todas → sin `sport`.
 */
fun Set<Sport>.toSportParam(): Sport? = singleOrNull()

sealed interface ProfileAction {
    data class SelectTab(val tab: ProfileTab) : ProfileAction
    data class SelectStatsMode(val mode: ProfileStatsMode) : ProfileAction
    data object Refresh : ProfileAction
    data object Retry : ProfileAction

    /** La pantalla vuelve a verse (al volver a la pestaña): recarga en silencio si los datos son viejos. */
    data object Appear : ProfileAction

    // Pestaña Hits.
    data class SelectHitsChip(val chip: HitsChip) : ProfileAction
    data object OpenFilter : ProfileAction
    data class ToggleFilterSport(val sport: Sport) : ProfileAction
    data object ApplyFilter : ProfileAction
    data object ClearFilter : ProfileAction
    data object DismissFilter : ProfileAction
    /** Llegar al final de la lista sin que el usuario la mueva: no repite una página que falló. */
    data object LoadMoreHits : ProfileAction

    /** El usuario ha llegado al final desplazando la lista: pide la página siguiente aunque antes fallara. */
    data object RetryMoreHits : ProfileAction
    data object RetryHits : ProfileAction

    // Pestaña Progreso.
    data object RetryProgress : ProfileAction

    // Navegación: las resuelve la Route.
    data object Share : ProfileAction
    data object EditProfile : ProfileAction
    data object OpenSettings : ProfileAction
    data object Back : ProfileAction
    data class OpenSocial(val url: String) : ProfileAction

    /** Ver Hit (F4.4) desde una miniatura. */
    data class OpenHit(val hitId: Int) : ProfileAction
}

sealed interface ProfileEvent {
    /** Falló un refresco con la ficha ya cargada (B6: Toast de error). */
    data class ShowError(val error: UiError) : ProfileEvent
}

/**
 * Mi ficha (profile.md PRF-01.1, 01.2) y, hasta F6.3, la ficha de otro competidor (ruta con `userId`). Carga
 * `GET /v2/users/{id}` (unidad del usuario, la decide el servidor) y, en la propia, a la vez el RK de cada disciplina
 * (`ProfileRepository.getOwnOfficialPosition`, B34). Recarga al reintentar, al tirar, al publicar un Hit (solo la propia,
 * [RefreshCoordinator]) y al volver a la pestaña si han pasado [STALE_MS]; una recarga en curso no se repite.
 *
 * Las pestañas Hits (PRF-01.3–01.9) y Progreso (PRF-02.1) se cargan la primera vez que se abren y se recargan con la
 * ficha (tirar, al publicar, datos viejos) si ya estaban cargadas. Hits: «En ranking» (una página) y «Superados»
 * (paginado, A21) con el deporte del filtro (H7), los contadores de cada disciplina (`limit=1`, H6) y, en la propia, los
 * ocultos (todas las páginas de `GET /v2/hits/hidden`) para quitarlos de las listas y las cuentas (B35).
 */
@HiltViewModel
class ProfileViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val profileRepository: ProfileRepository,
    authRepository: AuthRepository,
    refreshCoordinator: RefreshCoordinator,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    /** `userId` de `Routes.UserProfile`; sin él, la pestaña Perfil (el usuario de la sesión). */
    private val routeUserId: String? = savedStateHandle.get<String>(USER_ID)
    private val sessionUid: String? = authRepository.currentUser()?.uid
    private val userId: String? = routeUserId ?: sessionUid

    /** Los ocultos solo son del usuario de la sesión: en la ficha de otro no se descuentan. */
    private val ownHits: Boolean = routeUserId == null || routeUserId == sessionUid

    private val _state = MutableStateFlow(ProfileUiState(ownRoute = routeUserId == null))
    val state: StateFlow<ProfileUiState> = _state.asStateFlow()

    private val _events = Channel<ProfileEvent>(Channel.BUFFERED)
    val events: Flow<ProfileEvent> = _events.receiveAsFlow()

    private var loadJob: Job? = null
    private var lastLoadedAt = 0L
    private var hitsJob: Job? = null
    private var progressJob: Job? = null

    /** Ocultos del dueño (todas las páginas) y contadores por disciplina de la última carga completa de Hits. */
    private var hidden: List<HitSummary> = emptyList()

    /** `offset` de Superados cuya página falló: no se repite sin una acción del usuario (ver [loadMoreHits]). */
    private var failedBeatenOffset: Int? = null

    init {
        load(Reload.Full)
        if (routeUserId == null) {
            viewModelScope.launch { refreshCoordinator.profile.collect { load(Reload.Silent) } }
        }
    }

    fun onAction(action: ProfileAction) {
        when (action) {
            is ProfileAction.SelectTab -> {
                failedBeatenOffset = null
                _state.update { it.copy(tab = action.tab) }
                when (action.tab) {
                    ProfileTab.Hits -> if (_state.value.hits == null) loadHits(Reload.Full)
                    ProfileTab.Progress -> if (_state.value.progress == null) loadProgress(Reload.Full)
                    ProfileTab.Summary -> Unit
                }
            }
            is ProfileAction.SelectStatsMode -> _state.update { it.copy(statsMode = action.mode) }
            is ProfileAction.SelectHitsChip -> {
                failedBeatenOffset = null
                _state.update { it.copy(hitsChip = action.chip) }
            }
            ProfileAction.OpenFilter -> _state.update { it.copy(filterDraft = it.sportFilter) }
            is ProfileAction.ToggleFilterSport -> _state.update { state ->
                val draft = state.filterDraft ?: return@update state
                state.copy(filterDraft = if (action.sport in draft) draft - action.sport else draft + action.sport)
            }
            ProfileAction.ApplyFilter -> applyFilter(_state.value.filterDraft ?: _state.value.sportFilter)
            ProfileAction.ClearFilter -> applyFilter(emptySet())
            ProfileAction.DismissFilter -> _state.update { it.copy(filterDraft = null) }
            ProfileAction.LoadMoreHits -> loadMoreHits(userInitiated = false)
            ProfileAction.RetryMoreHits -> loadMoreHits(userInitiated = true)
            ProfileAction.RetryHits -> loadHits(Reload.Full)
            ProfileAction.RetryProgress -> loadProgress(Reload.Full)
            ProfileAction.Refresh -> load(Reload.Pull)
            ProfileAction.Retry -> load(Reload.Full)
            ProfileAction.Appear ->
                if (System.currentTimeMillis() - lastLoadedAt > STALE_MS) load(Reload.Silent)
            ProfileAction.Share, ProfileAction.EditProfile, ProfileAction.OpenSettings, ProfileAction.Back,
            is ProfileAction.OpenSocial, is ProfileAction.OpenHit -> Unit
        }
    }

    private enum class Reload { Full, Pull, Silent }

    private fun load(reload: Reload) {
        if (loadJob?.isActive == true) {
            if (reload != Reload.Full) return
            loadJob?.cancel()
        }
        val uid = userId
        if (uid.isNullOrBlank()) {
            val error = UiError(context.getString(R.string.common_unexpected_error), context.getString(R.string.err_no_session))
            _state.update { it.copy(content = ProfileContent.Error(error)) }
            return
        }
        lastLoadedAt = System.currentTimeMillis()
        // Las pestañas ya abiertas se recargan con la ficha (en silencio: sus fallos no tapan lo que se ve).
        val tabReload = if (reload == Reload.Full) Reload.Full else Reload.Silent
        if (_state.value.hits != null) loadHits(tabReload)
        if (_state.value.progress != null) loadProgress(tabReload)
        when (reload) {
            Reload.Full -> _state.update { it.copy(content = ProfileContent.Loading, refreshing = false) }
            Reload.Pull -> _state.update { it.copy(refreshing = true) }
            Reload.Silent -> Unit
        }
        loadJob = viewModelScope.launch {
            val result = fetch(uid)
            ensureActive()
            result.onSuccess { data ->
                _state.update { it.copy(content = ProfileContent.Loaded(data), refreshing = false) }
            }.onFailure { failure ->
                val error = failure.toUiError(context)
                val hasData = _state.value.content is ProfileContent.Loaded
                _state.update { if (hasData) it.copy(refreshing = false) else it.copy(content = ProfileContent.Error(error), refreshing = false) }
                // Con la ficha a la vista, solo se avisa si lo pidió el usuario (tirar); el refresco silencioso calla.
                if (hasData && reload == Reload.Pull) _events.trySend(ProfileEvent.ShowError(error))
            }
        }
    }

    /** Perfil y, en la propia, los RK a la vez; un RK que falla queda `null` (no tumba la ficha). */
    private suspend fun fetch(uid: String): Result<ProfileData> = coroutineScope {
        val early: Map<Sport, Deferred<Int?>>? = if (routeUserId == null) positionsAsync() else null
        profileRepository.getUser(uid).map { user ->
            val positions = when {
                !user.isOwn -> emptyMap()
                early != null -> early.mapValues { it.value.await() }
                // Mi ficha abierta desde una ruta de perfil (ranking, enlace): el servidor dice que es mía.
                else -> positionsAsync().mapValues { it.value.await() }
            }
            ProfileData(user, ProfileStats.totals(user.bests, user.weightUnit()), positions)
        }.onFailure { early?.values?.forEach { it.cancel() } }
    }

    /**
     * Carga completa de la pestaña Hits: ocultos (solo la propia), contadores por disciplina y las dos secciones con el
     * filtro aplicado. [Reload.Full] enseña el Skeleton; [Reload.Silent] deja lo que hay y, si falla, no avisa.
     */
    private fun loadHits(reload: Reload) {
        val uid = userId?.takeIf { it.isNotBlank() } ?: return
        hitsJob?.cancel()
        failedBeatenOffset = null
        if (reload == Reload.Full || _state.value.hits !is HitsContent.Loaded) {
            _state.update { it.copy(hits = HitsContent.Loading) }
        }
        val filter = _state.value.sportFilter
        hitsJob = viewModelScope.launch {
            val result = runCatching {
                coroutineScope {
                    val hiddenAsync = async { if (ownHits) allHidden().getOrThrow() else emptyList() }
                    val countsAsync = Sport.entries.map { sport ->
                        async { sport to profileRepository.countUserHits(uid, sport, HitStatusFilter.All).getOrThrow() }
                    }
                    val pages = async { sectionPages(uid, filter.toSportParam()) }
                    val newHidden = hiddenAsync.await()
                    val counts = countsAsync.awaitAll().associate { (sport, total) ->
                        sport to ProfileStats.visibleCount(total, ProfileStats.hiddenCount(newHidden, sport))
                    }
                    newHidden to hitsData(pages.await(), filter.toSportParam(), newHidden, counts)
                }
            }
            ensureActive()
            result.onSuccess { (newHidden, data) ->
                hidden = newHidden
                _state.update { it.copy(hits = HitsContent.Loaded(data)) }
            }.onFailure { failure ->
                _state.update { state ->
                    when (val hits = state.hits) {
                        // Recarga silenciosa que falla: se queda lo que había (y se suelta una página que se cortó).
                        is HitsContent.Loaded -> state.copy(hits = HitsContent.Loaded(hits.data.copy(loadingMore = false)))
                        else -> state.copy(hits = HitsContent.Error(failure.toUiError(context)))
                    }
                }
            }
        }
    }

    /** Primera página de «En ranking» y de «Superados» de [sport], a la vez. */
    private suspend fun sectionPages(uid: String, sport: Sport?): SectionPages = coroutineScope {
        val ranked = async { profileRepository.listUserHits(uid, sport, HitStatusFilter.Ranked).getOrThrow() }
        val beaten = async { profileRepository.listUserHits(uid, sport, HitStatusFilter.Beaten).getOrThrow() }
        SectionPages(ranked.await(), beaten.await())
    }

    /** Todas las páginas de los ocultos (`GET /v2/hits/hidden` no filtra por deporte; B35). */
    private suspend fun allHidden(): Result<List<HitSummary>> = runCatching {
        val all = mutableListOf<HitSummary>()
        var offset = 0
        do {
            val page: Page<HitSummary> = profileRepository.listHiddenHits(offset = offset).getOrThrow()
            all += page.items
            offset += page.items.size
        } while (page.items.isNotEmpty() && offset < page.total)
        all
    }

    /**
     * Aplica el filtro de disciplina de la hoja (y la cierra): si cambia el deporte de la petición, recarga las secciones
     * con los ocultos y los contadores que ya hay (Skeleton mientras); si no (p. ej. de nada a las dos), no pide nada.
     */
    private fun applyFilter(filter: Set<Sport>) {
        failedBeatenOffset = null
        val before = _state.value.sportFilter.toSportParam()
        _state.update { it.copy(sportFilter = filter, filterDraft = null) }
        val loaded = (_state.value.hits as? HitsContent.Loaded)?.data
        if (loaded == null) {
            loadHits(Reload.Full)
            return
        }
        val sport = filter.toSportParam()
        if (sport == before) return
        val uid = userId ?: return
        hitsJob?.cancel()
        _state.update { it.copy(hits = HitsContent.Loading) }
        hitsJob = viewModelScope.launch {
            val result = runCatching { hitsData(sectionPages(uid, sport), sport, hidden, loaded.sportCounts) }
            ensureActive()
            result.onSuccess { data -> _state.update { it.copy(hits = HitsContent.Loaded(data)) } }
                .onFailure { failure -> _state.update { it.copy(hits = HitsContent.Error(failure.toUiError(context))) } }
        }
    }

    /**
     * Siguiente página de «Superados» (A21). Si una página solo trae ocultos, pide la siguiente hasta que haya algo que
     * enseñar o se acaben (la lista no crecería y el scroll no volvería a pedir). Un Hit repetido (se publicó otro entre
     * páginas y se corrieron los `offset`) no se pinta dos veces.
     *
     * Si falla, su `offset` queda en [failedBeatenOffset] y ningún [ProfileAction.LoadMoreHits] (llegar al final sin que
     * el usuario mueva la lista, p. ej. porque un elemento aparece o desaparece) lo vuelve a pedir: así no hay bucle de
     * peticiones (A21). Se reintenta de verdad solo con una acción del usuario: desplazar la lista hasta el final
     * ([ProfileAction.RetryMoreHits]), tirar para recargar o cualquier recarga de la pestaña, o cambiar de chip, pestaña o
     * filtro.
     */
    private fun loadMoreHits(userInitiated: Boolean) {
        val data = (_state.value.hits as? HitsContent.Loaded)?.data ?: return
        if (data.loadingMore || !data.canLoadMore || hitsJob?.isActive == true) return
        if (!userInitiated && data.beatenNextOffset == failedBeatenOffset) return
        failedBeatenOffset = null
        val requestedOffset = data.beatenNextOffset
        val uid = userId ?: return
        val sport = _state.value.sportFilter.toSportParam()
        _state.update { it.copy(hits = HitsContent.Loaded(data.copy(loadingMore = true))) }
        hitsJob = viewModelScope.launch {
            val result = runCatching {
                var offset = data.beatenNextOffset
                var total = data.beatenServerTotal
                val added = mutableListOf<HitSummary>()
                while (offset < total && added.isEmpty()) {
                    val page = profileRepository.listUserHits(uid, sport, HitStatusFilter.Beaten, offset = offset).getOrThrow()
                    if (page.items.isEmpty()) {
                        total = offset
                        break
                    }
                    offset += page.items.size
                    total = page.total
                    added += ProfileStats.withoutHidden(page.items)
                }
                Triple(added, offset, total)
            }
            ensureActive()
            val current = (_state.value.hits as? HitsContent.Loaded)?.data ?: return@launch
            result.onSuccess { (added, offset, total) ->
                val beaten = (current.beaten + added).distinctBy { it.hitId }
                val next = current.copy(
                    beaten = beaten,
                    beatenNextOffset = offset,
                    beatenServerTotal = total,
                    loadingMore = false,
                )
                _state.update { it.copy(hits = HitsContent.Loaded(next)) }
            }.onFailure {
                failedBeatenOffset = requestedOffset
                _state.update { it.copy(hits = HitsContent.Loaded(current.copy(loadingMore = false))) }
            }
        }
    }

    /** Pestaña Progreso (`GET /v2/users/{id}/progress`): como [loadHits], Skeleton solo en la carga completa. */
    private fun loadProgress(reload: Reload) {
        val uid = userId?.takeIf { it.isNotBlank() } ?: return
        progressJob?.cancel()
        if (reload == Reload.Full || _state.value.progress !is ProgressContent.Loaded) {
            _state.update { it.copy(progress = ProgressContent.Loading) }
        }
        progressJob = viewModelScope.launch {
            val result = profileRepository.getUserProgress(uid)
            ensureActive()
            result.onSuccess { items -> _state.update { it.copy(progress = ProgressContent.Loaded(items)) } }
                .onFailure { failure ->
                    if (_state.value.progress !is ProgressContent.Loaded) {
                        _state.update { it.copy(progress = ProgressContent.Error(failure.toUiError(context))) }
                    }
                }
        }
    }

    private fun kotlinx.coroutines.CoroutineScope.positionsAsync(): Map<Sport, Deferred<Int?>> =
        Sport.entries.associateWith { sport -> async { profileRepository.getOwnOfficialPosition(sport).getOrNull() } }

    companion object {
        const val USER_ID = "userId"

        /** Datos viejos al volver a la pestaña (como la 3.x). */
        const val STALE_MS = 5 * 60 * 1000L
    }
}

/** Primera página de cada sección de la pestaña Hits. */
private class SectionPages(val ranked: Page<HitSummary>, val beaten: Page<HitSummary>)

/**
 * Las secciones sin los ocultos (B35): fuera de las listas y, en «Superados» (llegan como `beaten`), de la cuenta, con los
 * ocultos de [sport] (todos si es `null`). «En ranking» en orden de catálogo.
 */
private fun hitsData(pages: SectionPages, sport: Sport?, hidden: List<HitSummary>, counts: Map<Sport, Int>) = HitsData(
    ranked = ProfileStats.withoutHidden(pages.ranked.items).sortedBy { it.exercise.ordinal },
    rankedCount = pages.ranked.total,
    beaten = ProfileStats.withoutHidden(pages.beaten.items),
    beatenCount = ProfileStats.visibleCount(pages.beaten.total, ProfileStats.hiddenCount(hidden, sport)),
    beatenNextOffset = pages.beaten.offset + pages.beaten.items.size,
    beatenServerTotal = pages.beaten.total,
    sportCounts = counts,
)

/** Unidad de los totales: la de los `bests` (la de la petición) o, sin marcas, la del peso del usuario. */
private fun UserSummary.weightUnit(): WeightUnit = bests.firstOrNull()?.total?.unit ?: weight?.unit ?: WeightUnit.Kg
