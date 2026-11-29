package com.hitbosss.presentation.feature.profile

import android.content.Context
import androidx.compose.ui.unit.IntRect
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hitbosss.R
import com.hitbosss.core.RefreshCoordinator
import com.hitbosss.core.RefreshReason
import com.hitbosss.core.deeplink.AppLink
import com.hitbosss.core.network.UiError
import com.hitbosss.core.network.toApiError
import com.hitbosss.core.network.toUiError
import com.hitbosss.domain.model.ExerciseProgress
import com.hitbosss.domain.model.HitStatusFilter
import com.hitbosss.domain.model.HitSummary
import com.hitbosss.domain.model.Page
import com.hitbosss.domain.model.ProfileStats
import com.hitbosss.domain.model.ProfileTotals
import com.hitbosss.domain.model.ReportReason
import com.hitbosss.domain.model.Sport
import com.hitbosss.domain.model.UserRef
import com.hitbosss.domain.model.UserSummary
import com.hitbosss.domain.model.WeightUnit
import com.hitbosss.domain.repository.AuthRepository
import com.hitbosss.domain.repository.ProfileRepository
import com.hitbosss.presentation.feature.link.LinkProblem
import com.hitbosss.presentation.feature.report.ReportFormState
import com.hitbosss.presentation.navigation.Routes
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
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.scan
import kotlinx.coroutines.flow.stateIn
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
 * Pantalla desde la que se abre el perfil de otro: su nombre va junto a la flecha (Q22, «etiqueta = pantalla de
 * origen»). Sin origen (enlace, Métricas de la 3.x), sin etiqueta.
 */
enum class ProfileOrigin { Ranking, Hit }

/** Hojas del perfil de otro: Opciones (PRF-09.1), Compartir perfil por enlace (PRF-09.4) y Denunciar (PRF-09.2). */
enum class ProfileSheet { Options, Share, Report }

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

    /** `USER_NOT_FOUND` en el perfil de otro (nombre cambiado o cuenta borrada; también de sus Hits o progreso, H17). */
    data object NotFound : ProfileContent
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
 * @param ownRoute la pestaña Perfil o una ruta con el id de la sesión (`true`) o la ruta del perfil de otro (`false`):
 *   decide la cabecera mientras no hay datos; con datos manda `isOwn` del servidor (profile.md C1).
 * @param origin la pantalla de la que se viene (perfil de otro); `null` = sin etiqueta.
 * @param stacked la ficha está apilada en una pestaña (`Routes.UserProfile`, también la propia): lleva flecha atrás.
 * @param preview lo que el origen sabe del competidor (ranking, Ver Hit: id, usuario, foto, país; enlace: solo el
 *   usuario, con el id vacío): la cabecera mientras no hay datos o si la ficha no carga (H13).
 * @param refreshing «tirar para recargar» en curso (la ficha sigue a la vista).
 * @param sheet hoja abierta del perfil de otro.
 * @param report la denuncia en curso (PRF-09.2).
 * @param linkCopied «Copiar enlace» ya tocado en la hoja abierta: el botón dice «Enlace copiado» (PRF-09.4).
 * @param photoOpen visor de la foto (PRF-08.1).
 * @param fromLink abierta por un enlace (`Routes.UserProfile.fromLink`): «Enlace no disponible» ([linkProblem], F15.7).
 */
data class ProfileUiState(
    val ownRoute: Boolean = true,
    val origin: ProfileOrigin? = null,
    val stacked: Boolean = false,
    val preview: UserRef? = null,
    val content: ProfileContent = ProfileContent.Loading,
    val tab: ProfileTab = ProfileTab.Summary,
    val statsMode: ProfileStatsMode = ProfileStatsMode.Weight,
    val refreshing: Boolean = false,
    val hits: HitsContent? = null,
    val hitsChip: HitsChip = HitsChip.All,
    val sportFilter: Set<Sport> = emptySet(),
    val filterDraft: Set<Sport>? = null,
    val progress: ProgressContent? = null,
    val sheet: ProfileSheet? = null,
    val report: ReportFormState = ReportFormState(),
    val linkCopied: Boolean = false,
    val photoOpen: Boolean = false,
    val fromLink: Boolean = false,
) {
    /**
     * Abierta por un enlace (Perfil · Flujo 04): `USER_NOT_FOUND` → «Perfil no disponible» (04.2) y, sin la ficha y sin
     * conexión, «Sin conexión» con «Reintentar» (04.7). Cualquier otro caso, y desde la app, `null`: la ficha de siempre.
     */
    val linkProblem: LinkProblem?
        get() = when {
            !fromLink -> null
            content is ProfileContent.NotFound -> LinkProblem.Unavailable
            (content as? ProfileContent.Error)?.error?.offline == true -> LinkProblem.Offline
            else -> null
        }

    /**
     * Si la barra de pestañas va fuera: con «Enlace no disponible» ([linkProblem]) sí; mientras carga, como estaba
     * ([wasHidden]), para que no aparezca y desaparezca al abrir un enlace o al «Reintentar»; con la ficha a la vista, no.
     */
    fun tabBarHidden(wasHidden: Boolean): Boolean = if (content is ProfileContent.Loading) wasHidden else linkProblem != null

    /** Ficha propia: acciones Compartir · Editar · Ajustes y tabla «Mejores marcas». */
    val isOwn: Boolean get() = (content as? ProfileContent.Loaded)?.data?.user?.isOwn ?: ownRoute

    /** El competidor de la ficha: el cargado o, mientras no lo hay, lo que trajo el origen. */
    val shownUser: UserRef? get() = (content as? ProfileContent.Loaded)?.data?.user?.ref ?: preview

    /**
     * Los tres puntos (PRF-09.1): solo en el perfil de otro (en el tuyo no existen: así `USER_SELF_REPORT` no puede
     * ocurrir), con su id y su usuario conocidos y si sigue existiendo.
     */
    val canOpenOptions: Boolean
        get() = !isOwn && content !is ProfileContent.NotFound &&
            shownUser?.let { it.id.isNotBlank() && it.username.isNotBlank() } == true

    /** Enlace del perfil que se comparte o copia (PRF-09.4). */
    val profileLink: String? get() = shownUser?.username?.takeIf { it.isNotBlank() }?.let(AppLink::profileUrl)

    /** Foto del competidor para el visor (PRF-08.1); `null` = sin foto, tocar no abre nada (B8). */
    val photoUrl: String? get() = shownUser?.profilePic?.takeIf { it.isNotBlank() }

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

    // Perfil de otro: visor de la foto, opciones, compartir el enlace y denunciar.
    data object OpenPhoto : ProfileAction
    data object ClosePhoto : ProfileAction
    data object OpenOptions : ProfileAction

    /** «Compartir perfil» de Opciones: la hoja del enlace (PRF-09.4). */
    data object OpenShare : ProfileAction

    /** «Denunciar perfil» de Opciones: la hoja de motivos (PRF-09.2). */
    data object OpenReport : ProfileAction
    data object CloseSheet : ProfileAction

    /** «Compartir enlace» (o el icono del campo): la hoja de compartir del sistema. */
    data object ShareLink : ProfileAction

    /** «Copiar enlace»: al portapapeles; el botón pasa a «Enlace copiado» y la hoja sigue abierta. */
    data object CopyLink : ProfileAction
    data class SelectReportReason(val reason: ReportReason) : ProfileAction

    /** Comentario de «Otro motivo» (Q28); se corta en [ReportReason.COMMENT_MAX_LENGTH]. */
    data class ChangeReportComment(val text: String) : ProfileAction
    data object SendReport : ProfileAction

    // Navegación: las resuelve la Route.
    data object Share : ProfileAction
    data object EditProfile : ProfileAction
    data object OpenSettings : ProfileAction
    data object Back : ProfileAction

    /** «Ir al ranking» o la flecha atrás de «Enlace no disponible» (F15.7). */
    data object GoToRanking : ProfileAction
    data class OpenSocial(val url: String) : ProfileAction

    /** Ver Hit (F4.4) desde una miniatura. */
    data class OpenHit(val hitId: Int) : ProfileAction

    /** Mantener pulsada una miniatura de tu ficha: «Menú · Hit» sobre [anchor] (sus límites; lo atiende la Route). */
    data class OpenHitOptions(val hit: HitSummary, val anchor: IntRect? = null) : ProfileAction
}

sealed interface ProfileEvent {
    /** Falló un refresco con la ficha ya cargada o la denuncia (B6: Toast de error). */
    data class ShowError(val error: UiError) : ProfileEvent

    /** Toast «Denuncia enviada. Gracias por avisarnos.» (PRF-09.3). */
    data object ReportSent : ProfileEvent

    /** Hoja de compartir del sistema con el enlace de [username] (PRF-09.4, `ACTION_SEND`). */
    data class ShareLink(val username: String, val url: String) : ProfileEvent

    /** Copiar [url] al portapapeles, con háptica de éxito y el aviso «Enlace copiado» (PRF-09.4). */
    data class CopyLink(val url: String) : ProfileEvent
}

/**
 * Mi ficha (profile.md PRF-01.1, 01.2) y la de otro competidor (PRF-06, 07, 08, 09; `Routes.UserProfile` por `userId` o
 * por `username` exacto, el enlace `hitbosss.app/<usuario>`). Carga `GET /v2/users/{id}` o
 * `GET /v2/users/by-username/{username}` (unidad del usuario, la decide el servidor; con el nombre, el id para Hits y
 * Progreso sale de la respuesta) y, en la propia, a la vez el RK de cada disciplina
 * (`ProfileRepository.getOwnOfficialPosition`, B34). Recarga al reintentar, al tirar, al volver a la pestaña si han
 * pasado [STALE_MS] y, solo la propia, cuando [RefreshCoordinator] invalida el perfil, según el motivo (F12.1): Hits →
 * todo (ficha, RK y pestañas abiertas); sistema de medida → la ficha y las pestañas abiertas (el RK no depende de la
 * unidad); peso, altura o datos de la ficha → solo la ficha; entrenamientos → solo la pestaña Progreso. Un motivo que
 * llega con la ficha cargándose no se pierde: al acabar se recarga con el más amplio de los que llegaron (Hits >
 * unidad > ficha). La ficha sale de la caché corta del repositorio (F12.2), que la señal ya ha vaciado; tirar la salta.
 *
 * Las pestañas Hits (PRF-01.3–01.9) y Progreso (PRF-02.1) se cargan la primera vez que se abren y se recargan con la
 * ficha (tirar, al publicar, datos viejos) si ya estaban cargadas. Hits: «En ranking» (una página) y «Superados»
 * (paginado, A21) con el deporte del filtro (H7), los contadores de cada disciplina (`limit=1`, H6) y, en la propia, los
 * ocultos (todas las páginas de `GET /v2/hits/hidden`) para quitarlos de las listas y las cuentas (B35).
 *
 * Perfil de otro: `USER_NOT_FOUND` de la ficha, sus Hits o su progreso (H17) → [ProfileContent.NotFound]. Los tres
 * puntos abren Opciones (Compartir el enlace, Denunciar con motivo y, con «Otro motivo», comentario: Q28); la denuncia
 * va a `POST /v2/users/{id}/report` y nunca se manda desde tu propia ficha (`USER_SELF_REPORT`).
 */
@HiltViewModel
class ProfileViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val profileRepository: ProfileRepository,
    authRepository: AuthRepository,
    refreshCoordinator: RefreshCoordinator,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    /** `userId` o `username` de `Routes.UserProfile`; sin ninguno, la pestaña Perfil (el usuario de la sesión). */
    private val routeUserId: String? = savedStateHandle.get<String>(Routes.UserProfile.USER_ID)?.takeIf { it.isNotBlank() }
    private val routeUsername: String? = savedStateHandle.get<String>(Routes.UserProfile.USERNAME)?.takeIf { it.isNotBlank() }
    private val profileRoute: Boolean = routeUserId != null || routeUsername != null
    private val sessionUid: String? = authRepository.currentUser()?.uid

    /** Id de la ficha: el de la ruta, el de la sesión o, abierta por nombre, el que trae la primera carga. */
    private var userId: String? = routeUserId ?: if (profileRoute) null else sessionUid

    /** Los ocultos solo son del usuario de la sesión: en la ficha de otro no se descuentan. */
    private val ownHits: Boolean get() = !profileRoute || (userId != null && userId == sessionUid)

    private val _state = MutableStateFlow(
        ProfileUiState(
            ownRoute = !profileRoute || (routeUserId != null && routeUserId == sessionUid),
            origin = savedStateHandle.get<String>(Routes.UserProfile.ORIGIN)
                ?.let { name -> ProfileOrigin.entries.firstOrNull { it.name == name } },
            stacked = profileRoute,
            fromLink = savedStateHandle.get<Boolean>(Routes.UserProfile.FROM_LINK) == true,
            preview = if (profileRoute) {
                UserRef(
                    id = routeUserId.orEmpty(),
                    username = routeUsername.orEmpty(),
                    profilePic = savedStateHandle.get<String>(Routes.UserProfile.PROFILE_PIC)?.takeIf { it.isNotBlank() },
                    countryCode = savedStateHandle.get<String>(Routes.UserProfile.COUNTRY_CODE)?.takeIf { it.isNotBlank() },
                )
            } else {
                null
            },
        ),
    )
    val state: StateFlow<ProfileUiState> = _state.asStateFlow()

    /**
     * Barra de pestañas fuera (F15.7, [ProfileUiState.tabBarHidden]): abierta por un enlace, empieza sin barra y no sale
     * hasta que se ve la ficha (ni al cargar ni al «Reintentar» de «Enlace no disponible»).
     */
    val tabBarHidden: StateFlow<Boolean> = _state
        .scan(_state.value.fromLink) { hidden, state -> state.tabBarHidden(hidden) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, _state.value.fromLink)

    private val _events = Channel<ProfileEvent>(Channel.BUFFERED)
    val events: Flow<ProfileEvent> = _events.receiveAsFlow()

    private var loadJob: Job? = null
    private var lastLoadedAt = 0L

    /** Motivo que llegó con la ficha cargándose: al acabar se recarga con él (el más amplio si llegaron varios). */
    private var pendingReason: RefreshReason? = null
    private var hitsJob: Job? = null
    private var progressJob: Job? = null

    /** Ocultos del dueño (todas las páginas) y contadores por disciplina de la última carga completa de Hits. */
    private var hidden: List<HitSummary> = emptyList()

    /** `offset` de Superados cuya página falló: no se repite sin una acción del usuario (ver [loadMoreHits]). */
    private var failedBeatenOffset: Int? = null

    init {
        load(Reload.Full)
        // La ficha propia se recarga con el motivo, también apilada (enlace, tu Hit); la de otro, no. Una recarga en
        // curso no se repite ([load]).
        viewModelScope.launch {
            refreshCoordinator.profile.collect { reason -> if (!profileRoute || _state.value.isOwn) onInvalidated(reason) }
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
            ProfileAction.Refresh -> {
                profileRepository.forgetCachedUsers()
                load(Reload.Pull)
            }
            ProfileAction.Retry -> load(Reload.Full)
            ProfileAction.Appear ->
                if (System.currentTimeMillis() - lastLoadedAt > STALE_MS) load(Reload.Silent)
            ProfileAction.OpenPhoto -> if (_state.value.photoUrl != null) _state.update { it.copy(photoOpen = true) }
            ProfileAction.ClosePhoto -> _state.update { it.copy(photoOpen = false) }
            ProfileAction.OpenOptions -> openSheet(ProfileSheet.Options)
            ProfileAction.OpenShare -> openSheet(ProfileSheet.Share)
            ProfileAction.OpenReport -> openSheet(ProfileSheet.Report)
            ProfileAction.CloseSheet -> _state.update { it.copy(sheet = null) }
            ProfileAction.ShareLink -> {
                val state = _state.value
                val username = state.shownUser?.username ?: return
                val url = state.profileLink ?: return
                _events.trySend(ProfileEvent.ShareLink(username, url))
            }
            ProfileAction.CopyLink -> {
                val url = _state.value.profileLink ?: return
                _state.update { it.copy(linkCopied = true) }
                _events.trySend(ProfileEvent.CopyLink(url))
            }
            is ProfileAction.SelectReportReason -> _state.update { it.copy(report = it.report.select(action.reason)) }
            is ProfileAction.ChangeReportComment -> _state.update { it.copy(report = it.report.withComment(action.text)) }
            ProfileAction.SendReport -> sendReport()
            ProfileAction.Share, ProfileAction.EditProfile, ProfileAction.OpenSettings, ProfileAction.Back,
            ProfileAction.GoToRanking,
            is ProfileAction.OpenSocial, is ProfileAction.OpenHit, is ProfileAction.OpenHitOptions -> Unit
        }
    }

    /** Hojas del perfil de otro: solo con los tres puntos a mano ([ProfileUiState.canOpenOptions]). */
    private fun openSheet(sheet: ProfileSheet) {
        if (!_state.value.canOpenOptions) return
        _state.update { state ->
            when (sheet) {
                ProfileSheet.Options -> state.copy(sheet = sheet)
                ProfileSheet.Share -> state.copy(sheet = sheet, linkCopied = false)
                ProfileSheet.Report -> state.copy(sheet = sheet, report = ReportFormState())
            }
        }
    }

    /**
     * «Enviar denuncia» (PRF-09.2): el motivo y, con «Otro motivo», el comentario si lo hay. Bien → se cierra la hoja y
     * Toast «Denuncia enviada» (PRF-09.3); `USER_NOT_FOUND` → «ya no existe»; otro fallo → Toast de error con la hoja
     * abierta para reintentar (Q28). Nunca contra tu propia ficha (`USER_SELF_REPORT`).
     */
    private fun sendReport() {
        val state = _state.value
        val reason = state.report.reason ?: return
        val target = state.shownUser?.id?.takeIf { it.isNotBlank() } ?: return
        if (state.report.sending || state.sheet != ProfileSheet.Report || !state.canOpenOptions || target == sessionUid) return
        _state.update { it.copy(report = it.report.copy(sending = true)) }
        viewModelScope.launch {
            profileRepository.reportUser(target, reason, state.report.commentToSend).fold(
                onSuccess = {
                    _state.update { it.copy(sheet = null, report = ReportFormState()) }
                    _events.trySend(ProfileEvent.ReportSent)
                },
                onFailure = { failure ->
                    val error = failure.uiErrorOrNotFound() ?: return@fold showNotFound()
                    _state.update { it.copy(report = it.report.copy(sending = false)) }
                    _events.trySend(ProfileEvent.ShowError(error))
                },
            )
        }
    }

    /**
     * El fallo para pintarlo, leído una sola vez (el `errorBody` no se puede leer dos), o `null` si es `USER_NOT_FOUND`
     * en el perfil de otro (H17; en el propio es un error más).
     */
    private fun Throwable.uiErrorOrNotFound(): UiError? {
        val apiError = toApiError()
        return if (profileRoute && apiError?.errorCode == USER_NOT_FOUND) null else toUiError(context, apiError)
    }

    /** El competidor ya no existe: fuera las hojas, el visor y las pestañas cargadas; se para lo que esté en camino. */
    private fun showNotFound() {
        hitsJob?.cancel()
        progressJob?.cancel()
        _state.update {
            it.copy(
                content = ProfileContent.NotFound,
                refreshing = false,
                sheet = null,
                report = ReportFormState(),
                photoOpen = false,
                hits = null,
                progress = null,
            )
        }
    }

    private enum class Reload { Full, Pull, Silent }

    /** Solo lo que depende del [reason]: los RK, de los Hits; las pestañas, de los Hits o de la unidad. */
    private fun onInvalidated(reason: RefreshReason) {
        if (reason == RefreshReason.Trainings) {
            // Solo cambian las marcas de la pestaña Progreso (si está abierta); se reinicia aunque vaya una carga.
            if (_state.value.progress != null) loadProgress(Reload.Silent)
            return
        }
        if (loadJob?.isActive == true) {
            pendingReason = widest(pendingReason, reason)
            return
        }
        val positions = (_state.value.content as? ProfileContent.Loaded)?.data?.positions
        when (reason) {
            RefreshReason.Hits -> load(Reload.Silent)
            RefreshReason.Units -> load(Reload.Silent, knownPositions = positions)
            RefreshReason.Info, RefreshReason.Body -> load(Reload.Silent, tabs = false, knownPositions = positions)
            RefreshReason.Trainings -> Unit
        }
    }

    /** Hits lo recarga todo; la unidad, ficha y pestañas; ficha, peso y altura, solo la ficha. */
    private fun widest(pending: RefreshReason?, reason: RefreshReason): RefreshReason = when {
        pending == null -> reason
        pending == RefreshReason.Hits || reason == RefreshReason.Hits -> RefreshReason.Hits
        pending == RefreshReason.Units || reason == RefreshReason.Units -> RefreshReason.Units
        else -> reason
    }

    /**
     * Carga la ficha y, con [tabs], recarga las pestañas ya abiertas. Con [knownPositions] (los RK de la ficha a la
     * vista) no se vuelven a pedir.
     */
    private fun load(reload: Reload, tabs: Boolean = true, knownPositions: Map<Sport, Int?>? = null) {
        if (loadJob?.isActive == true) {
            if (reload != Reload.Full) return
            loadJob?.cancel()
        }
        val uid = userId
        if (uid.isNullOrBlank() && routeUsername == null) {
            val error = UiError(context.getString(R.string.common_unexpected_error), context.getString(R.string.err_no_session))
            _state.update { it.copy(content = ProfileContent.Error(error)) }
            return
        }
        lastLoadedAt = System.currentTimeMillis()
        // Una carga de todo que empieza ahora ya incluye cualquier motivo pendiente.
        if (tabs && knownPositions == null) pendingReason = null
        // Las pestañas ya abiertas se recargan con la ficha (en silencio: sus fallos no tapan lo que se ve).
        val tabReload = if (reload == Reload.Full) Reload.Full else Reload.Silent
        if (tabs && _state.value.hits != null) loadHits(tabReload)
        if (tabs && _state.value.progress != null) loadProgress(tabReload)
        when (reload) {
            Reload.Full -> _state.update { it.copy(content = ProfileContent.Loading, refreshing = false) }
            Reload.Pull -> _state.update { it.copy(refreshing = true) }
            Reload.Silent -> Unit
        }
        loadJob = viewModelScope.launch {
            val result = fetch(uid, knownPositions)
            ensureActive()
            result.onSuccess { data ->
                _state.update { it.copy(content = ProfileContent.Loaded(data), refreshing = false) }
                if (userId == null) {
                    // Abierta por nombre: con el id ya se puede cargar la pestaña que estuviera abierta.
                    userId = data.user.ref.id
                    when (_state.value.tab) {
                        ProfileTab.Hits -> if (_state.value.hits == null) loadHits(Reload.Full)
                        ProfileTab.Progress -> if (_state.value.progress == null) loadProgress(Reload.Full)
                        ProfileTab.Summary -> Unit
                    }
                }
            }.onFailure { failure ->
                val error = failure.uiErrorOrNotFound() ?: return@onFailure showNotFound()
                val hasData = _state.value.content is ProfileContent.Loaded
                _state.update { if (hasData) it.copy(refreshing = false) else it.copy(content = ProfileContent.Error(error), refreshing = false) }
                // Con la ficha a la vista, solo se avisa si lo pidió el usuario (tirar); el refresco silencioso calla.
                if (hasData && reload == Reload.Pull) _events.trySend(ProfileEvent.ShowError(error))
            }
            pendingReason?.let { reason ->
                pendingReason = null
                loadJob = null
                onInvalidated(reason)
            }
        }
    }

    /**
     * Perfil (por [uid] o, sin él, por el nombre de la ruta) y, en la propia, los RK a la vez ([knownPositions] si ya
     * se saben); un RK que falla queda `null` (no tumba la ficha).
     */
    private suspend fun fetch(uid: String?, knownPositions: Map<Sport, Int?>?): Result<ProfileData> = coroutineScope {
        val early = if (!profileRoute && knownPositions == null) positionsAsync() else null
        val result = if (uid.isNullOrBlank()) {
            profileRepository.getUserByUsername(checkNotNull(routeUsername))
        } else {
            profileRepository.getUser(uid)
        }
        result.map { user ->
            val positions = when {
                !user.isOwn -> emptyMap()
                knownPositions != null -> knownPositions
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
                val error = failure.uiErrorOrNotFound() ?: return@onFailure showNotFound()
                _state.update { state ->
                    when (val hits = state.hits) {
                        // Recarga silenciosa que falla: se queda lo que había (y se suelta una página que se cortó).
                        is HitsContent.Loaded -> state.copy(hits = HitsContent.Loaded(hits.data.copy(loadingMore = false)))
                        else -> state.copy(hits = HitsContent.Error(error))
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
                .onFailure { failure ->
                    val error = failure.uiErrorOrNotFound() ?: return@onFailure showNotFound()
                    _state.update { it.copy(hits = HitsContent.Error(error)) }
                }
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
                    val error = failure.uiErrorOrNotFound() ?: return@onFailure showNotFound()
                    if (_state.value.progress !is ProgressContent.Loaded) {
                        _state.update { it.copy(progress = ProgressContent.Error(error)) }
                    }
                }
        }
    }

    private fun kotlinx.coroutines.CoroutineScope.positionsAsync(): Map<Sport, Deferred<Int?>> =
        Sport.entries.associateWith { sport -> async { profileRepository.getOwnOfficialPosition(sport).getOrNull() } }

    companion object {
        private const val USER_NOT_FOUND = "USER_NOT_FOUND"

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
