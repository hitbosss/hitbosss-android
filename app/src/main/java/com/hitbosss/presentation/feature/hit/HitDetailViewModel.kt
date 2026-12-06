package com.hitbosss.presentation.feature.hit

import android.content.Context
import androidx.compose.ui.unit.IntRect
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hitbosss.core.RefreshCoordinator
import com.hitbosss.core.RefreshReason
import com.hitbosss.core.network.UiError
import com.hitbosss.core.network.toApiError
import com.hitbosss.core.network.toUiError
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.Gender
import com.hitbosss.domain.model.HitDetail
import com.hitbosss.domain.model.HitStatus
import com.hitbosss.domain.model.HitUser
import com.hitbosss.domain.model.LevelRange
import com.hitbosss.domain.model.LevelTable
import com.hitbosss.domain.model.RankingOrder
import com.hitbosss.domain.model.ReportReason
import com.hitbosss.domain.model.UserRef
import com.hitbosss.domain.repository.HitRepository
import com.hitbosss.domain.repository.UserRepository
import com.hitbosss.presentation.feature.link.LinkProblem
import com.hitbosss.presentation.feature.report.ReportFormState
import com.hitbosss.presentation.navigation.Routes
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Lo que pinta Ver Hit (RNK-07.1): las páginas del carrusel, la visible, la hoja abierta, la denuncia en curso y el aviso
 * de «no existe».
 *
 * @param pages una por cada HIT que cuenta del dueño (`ownerBests`, en su orden) si el abierto está entre ellos y hay más
 *   de uno; si no, solo el abierto (sin carrusel ni indicador). Antes de la primera respuesta, solo el abierto cargando.
 * @param currentPage la página visible: de ella salen la barra, las hojas y las acciones.
 */
data class HitDetailUiState(
    val pages: List<HitDetailPage> = emptyList(),
    val currentPage: Int = 0,
    val sheet: HitDetailSheet? = null,
    val report: ReportFormState = ReportFormState(),
    /** `HIT_NOT_FOUND` del HIT visible (borrado, ocultado o pendiente de otro): Dialog y, al cerrarlo, atrás. */
    val notFound: Boolean = false,
    /** Abierto por un enlace (`Routes.HitDetail.fromLink`): «Enlace no disponible» ([linkProblem], F15.7). */
    val fromLink: Boolean = false,
    /** Por enlace, `HIT_NOT_FOUND` del HIT abierto antes de verlo: «Hit no disponible» en vez del Dialog. */
    val linkUnavailable: Boolean = false,
    /** El HIT abierto ya llegó alguna vez: desde entonces, nada de «Enlace no disponible» a pantalla entera. */
    val seen: Boolean = false,
) {
    /**
     * Abierto por un enlace (Compartir · Flujo 18): el HIT no está → «Hit no disponible» (18.2) y, sin él y sin conexión,
     * «Sin conexión» con «Reintentar» (18.4). Cualquier otro caso, y desde la app, `null`: Ver Hit de siempre.
     */
    val linkProblem: LinkProblem?
        get() = when {
            !fromLink -> null
            linkUnavailable -> LinkProblem.Unavailable
            !seen && (content as? HitDetailContent.Error)?.error?.offline == true -> LinkProblem.Offline
            else -> null
        }

    /** Lo de la página visible. */
    val content: HitDetailContent get() = pages.getOrNull(currentPage)?.content ?: HitDetailContent.Loading

    /** Más de un HIT: se desliza entre ellos con el Page Indicator. */
    val isCarousel: Boolean get() = pages.size > 1

    /** El dueño (el mismo en todas las páginas): la barra no se vacía mientras carga la página visible. */
    val owner: HitUser?
        get() = (content as? HitDetailContent.Loaded)?.hit?.user
            ?: pages.firstNotNullOfOrNull { (it.content as? HitDetailContent.Loaded)?.hit?.user }
}

/** Una página de Ver Hit: el HIT [hitId] y lo que se sabe de él. Sin pedir todavía, [HitDetailContent.Loading]. */
data class HitDetailPage(val hitId: Int, val content: HitDetailContent = HitDetailContent.Loading)

sealed interface HitDetailContent {
    data object Loading : HitDetailContent

    /**
     * @param levelRange rango del nivel por kilos del HIT ([HitDetail.levelWeight]) en la unidad de su total, con los
     *   umbrales del género de su dueño («Desde 140 kg»); `null` mientras no se sabe el género, si no se pudo leer o sin
     *   nivel (pendiente).
     */
    data class Loaded(val hit: HitDetail, val levelRange: LevelRange? = null) : HitDetailContent

    data class Error(val error: UiError) : HitDetailContent
}

/** Hojas de Ver Hit: Comprobar peso (RNK-07.2) y la denuncia (H14). */
enum class HitDetailSheet { CheckWeight, Report }


sealed interface HitDetailAction {
    /** Vuelve a pedir el HIT de la página visible. */
    data object Retry : HitDetailAction

    /** El carrusel se ha quedado en la página [index]: se pide su HIT (y el de las vecinas) si aún no está. */
    data class PageChanged(val index: Int) : HitDetailAction

    /** «Ver perfil», avatar o nombre: la ficha del dueño del Hit (B48; la tuya si es tu Hit). */
    data object OpenProfile : HitDetailAction
    data object OpenCheckWeight : HitDetailAction

    /** Solo en un HIT ajeno (en el propio no se ofrece: `RANK_SELF_REPORT`). */
    data object OpenReport : HitDetailAction
    data object CloseSheet : HitDetailAction
    data class SelectReason(val reason: ReportReason) : HitDetailAction

    /** Comentario de «Otro motivo» (Q28); se corta en [ReportReason.COMMENT_MAX_LENGTH]. */
    data class ChangeReportComment(val text: String) : HitDetailAction
    data object SendReport : HitDetailAction
    data object DismissNotFound : HitDetailAction

    /** «Ir al ranking» o la flecha atrás de «Enlace no disponible» (F15.7; lo atiende la Route). */
    data object GoToRanking : HitDetailAction

    /** El ⋯ de tu Hit publicado: «Menú · Hit» bajo [anchor] ([OwnHitActionsViewModel]; lo atiende la Route). */
    data class OpenOwnOptions(val anchor: IntRect? = null) : HitDetailAction

    /** «Compartir»: el vídeo de Compartir Hit (ShareHitViewModel; lo atiende la Route). */
    data object Share : HitDetailAction
}

sealed interface HitDetailEvent {
    /** Volver atrás (tras el aviso de «no existe»). */
    data object Close : HitDetailEvent

    /** Toast de error (al denunciar). */
    data class ShowError(val error: UiError) : HitDetailEvent

    /** Toast «Denuncia enviada. Gracias por avisarnos.» (PRF-09.3). */
    data object ReportSent : HitDetailEvent

    /** Abrir la ficha del dueño del Hit (profile.md PRF-06.1) con lo que ya se sabe de él (cabecera de error, H13). */
    data class OpenProfile(val user: UserRef) : HitDetailEvent
}

/**
 * Ver Hit (ranking.md RNK-07.1, RNK-07.2, H14; carrusel de F13.2): carga el HIT de la ruta (`GET /v2/hits/{id}`, la
 * unidad del usuario) y, con los que cuentan de su dueño (`ownerBests` de esa primera respuesta, que manda: no se vuelve
 * a pedir el perfil; el abierto en la página de su ejercicio, [carouselIds]), abre el carrusel en su página si hay más de
 * una. Cada página pide su HIT al llegar a ella y de paso el de sus vecinas (las que asoman), nunca todas de golpe; lo
 * cargado se queda mientras vive la pantalla. Un HIT que ya no existe sale del carrusel ([removePage]).
 * El género del dueño (`GET /v2/users/{id}`, para el umbral del nivel) se pide una vez para todas; si falla, el pie va sin
 * umbral. Denunciar manda el motivo elegido y, con «Otro motivo», el comentario si lo hay (Q28), del HIT visible; en el
 * propio no se ofrece. Si un HIT cargado cambia (ocultado, mostrado o con otro «Inicio», [RefreshCoordinator.hit]) o el
 * sistema de medida ([RefreshReason.Units]: todos los cargados) se recarga en silencio: lo que se ve se queda hasta que
 * llega; un fallo que no sea `HIT_NOT_FOUND` no lo tapa.
 */
@HiltViewModel
class HitDetailViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val hitRepository: HitRepository,
    private val userRepository: UserRepository,
    refreshCoordinator: RefreshCoordinator,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private val hitId: Int = checkNotNull(savedStateHandle.get<Int>(HIT_ID)) { "Ver Hit sin hitId" }

    private val fromLink = savedStateHandle.get<Boolean>(Routes.HitDetail.FROM_LINK) == true

    /** Enlace con un id que no vale (`hitbosss://hit/abc`, F15.18): «Enlace no disponible» sin pedir nada. */
    private val invalidLink = fromLink && hitId == Routes.HitDetail.INVALID_HIT_ID

    private val _state = MutableStateFlow(
        HitDetailUiState(
            pages = listOf(HitDetailPage(hitId)),
            fromLink = fromLink,
            linkUnavailable = invalidLink,
        ),
    )
    val state: StateFlow<HitDetailUiState> = _state.asStateFlow()

    private val _events = Channel<HitDetailEvent>(Channel.BUFFERED)
    val events: Flow<HitDetailEvent> = _events.receiveAsFlow()

    /** Carga en curso de cada HIT (por id). */
    private val loadJobs = mutableMapOf<Int, Job>()

    /** HITs ya pedidos alguna vez: las vecinas solo se piden si no lo están. */
    private val requested = mutableSetOf<Int>()

    /** Las páginas salen de la primera respuesta del HIT abierto; las recargas no las cambian. */
    private var pagesBuilt = false

    /** Género del dueño, solo si se pudo leer (`null` dentro = sin género: los umbrales de hombre). */
    private var ownerGender: Result<Gender?>? = null
    private var genderJob: Job? = null

    init {
        if (!invalidLink) load(hitId)
        viewModelScope.launch {
            refreshCoordinator.hit.collect { changed ->
                if (pageOf(changed)?.content is HitDetailContent.Loaded) load(changed, silent = true)
            }
        }
        // Otro sistema de medida: lo ya cargado se vuelve a pedir en silencio (sin mezclar kg y lbs entre páginas).
        viewModelScope.launch {
            refreshCoordinator.ranking.collect { reason ->
                if (reason == RefreshReason.Units) {
                    _state.value.pages.filter { it.content is HitDetailContent.Loaded }.forEach { load(it.hitId, silent = true) }
                }
            }
        }
    }

    fun onAction(action: HitDetailAction) {
        when (action) {
            HitDetailAction.Retry ->
                if (!invalidLink) _state.value.pages.getOrNull(_state.value.currentPage)?.let { load(it.hitId) }
            is HitDetailAction.PageChanged -> changePage(action.index)
            HitDetailAction.OpenProfile -> loadedHit()?.let { _events.trySend(HitDetailEvent.OpenProfile(it.user.ref)) }
            HitDetailAction.OpenCheckWeight -> if (loadedHit() != null) _state.update { it.copy(sheet = HitDetailSheet.CheckWeight) }
            HitDetailAction.OpenReport -> if (loadedHit()?.isOwn == false) {
                _state.update { it.copy(sheet = HitDetailSheet.Report, report = ReportFormState()) }
            }
            HitDetailAction.CloseSheet -> _state.update { it.copy(sheet = null) }
            is HitDetailAction.SelectReason -> _state.update { it.copy(report = it.report.select(action.reason)) }
            is HitDetailAction.ChangeReportComment -> _state.update { it.copy(report = it.report.withComment(action.text)) }
            HitDetailAction.SendReport -> sendReport()
            HitDetailAction.DismissNotFound -> {
                _state.update { it.copy(notFound = false) }
                _events.trySend(HitDetailEvent.Close)
            }
            is HitDetailAction.OpenOwnOptions, HitDetailAction.Share, HitDetailAction.GoToRanking -> Unit
        }
    }

    /** El HIT de la página visible, si ya está. */
    private fun loadedHit(): HitDetail? = (_state.value.content as? HitDetailContent.Loaded)?.hit

    private fun pageOf(id: Int): HitDetailPage? = _state.value.pages.firstOrNull { it.hitId == id }

    private fun changePage(index: Int) {
        val current = _state.value
        if (index == current.currentPage || index !in current.pages.indices) return
        // Sin hojas al cambiar de HIT: las de antes eran del otro.
        _state.update { it.copy(currentPage = index, sheet = null, report = ReportFormState()) }
        saveVisible()
        loadAround(index)
    }

    /**
     * El HIT visible, en el `SavedStateHandle` (tras matar el proceso, el carrusel vuelve a él). Los enlaces lo leen de la
     * entrada de la pila ([HitDetailRoute] lo copia allí): un enlace al HIT que ya se ve no apila otro Ver Hit.
     */
    private fun saveVisible() {
        _state.value.pages.getOrNull(_state.value.currentPage)?.let { savedStateHandle[VISIBLE_HIT_ID] = it.hitId }
    }

    /**
     * La página [index] se pide si no está cargada ni en camino (también la que falló: al volver a ella se reintenta);
     * sus vecinas, solo si nunca se pidieron.
     */
    private fun loadAround(index: Int) {
        val pages = _state.value.pages
        pages.getOrNull(index)?.let { page ->
            if (page.content !is HitDetailContent.Loaded && loadJobs[page.hitId]?.isActive != true) load(page.hitId)
        }
        listOf(index - 1, index + 1).mapNotNull { pages.getOrNull(it) }
            .filter { it.hitId !in requested }
            .forEach { load(it.hitId) }
    }

    /** [silent]: con el HIT a la vista, sin Skeleton y sin tapar lo que hay si falla. */
    private fun load(id: Int, silent: Boolean = false) {
        loadJobs[id]?.cancel()
        requested += id
        val previous = pageOf(id)?.content as? HitDetailContent.Loaded
        if (!silent || previous == null) setPage(id, HitDetailContent.Loading)
        loadJobs[id] = viewModelScope.launch {
            val result = hitRepository.getHit(id)
            // El repositorio atrapa también la cancelación: una carga vieja no pinta nada.
            ensureActive()
            result.fold(
                onSuccess = { hit ->
                    // El umbral del nivel no cambia si el nivel y la unidad son los mismos: no parpadea al recargar.
                    // Si el HIT trae el género de su dueño (API F6.27), sale con él; si no, del perfil (una llamada más).
                    val range = previous?.levelRange
                        ?.takeIf { previous.hit.levelWeight == hit.levelWeight && previous.hit.total.unit == hit.total.unit }
                        ?: hit.user.gender?.let { hit.levelRange(it) }
                        ?: ownerGender?.let { hit.levelRange(it.getOrNull()) }
                    val loaded = HitDetailContent.Loaded(hit, range)
                    if (!pagesBuilt && id == hitId) buildPages(loaded) else setPage(id, loaded)
                    if (hit.levelWeight != null && range == null && hit.user.gender == null) loadOwnerGender(hit.user.ref.id)
                },
                onFailure = { error ->
                    val apiError = error.toApiError()
                    when {
                        apiError?.errorCode == HIT_NOT_FOUND -> removePage(id)
                        silent && previous != null -> Unit
                        else -> setPage(id, HitDetailContent.Error(error.toUiError(context, apiError)))
                    }
                },
            )
        }
    }

    /**
     * Primera respuesta del HIT abierto: el carrusel por sus `ownerBests` (el orden del perfil). Si el abierto no está
     * entre ellos (superado, oculto o pendiente), ocupa la página de su ejercicio, como dice el contrato; si su ejercicio
     * no tiene página, la suya va en el orden de los ejercicios. Con una sola página, sin carrusel. Tras matar el proceso,
     * vuelve a la página que se veía.
     */
    private fun buildPages(opened: HitDetailContent.Loaded) {
        pagesBuilt = true
        _state.update { it.copy(seen = true) }
        val ids = carouselIds(opened.hit)
        if (ids.size < 2) {
            setPage(hitId, opened)
            return
        }
        val saved = savedStateHandle.get<Int>(VISIBLE_HIT_ID)?.let(ids::indexOf)?.takeIf { it >= 0 }
        val index = saved ?: ids.indexOf(hitId)
        _state.update { state ->
            state.copy(
                pages = ids.map { id -> if (id == hitId) HitDetailPage(id, opened) else HitDetailPage(id) },
                currentPage = index,
            )
        }
        saveVisible()
        loadAround(index)
    }

    /**
     * `HIT_NOT_FOUND` (borrado, ocultado por su dueño o pendiente de otro): la página sale del carrusel y se queda la
     * siguiente (o la anterior, si era la última). Ver Hit solo avisa (Dialog y atrás) cuando no queda otra; abierto por
     * un enlace y antes de verlo, «Hit no disponible» (F15.7).
     */
    private fun removePage(id: Int) {
        val current = _state.value
        val index = current.pages.indexOfFirst { it.hitId == id }
        if (index < 0) return
        if (current.pages.size == 1) {
            if (current.fromLink && !pagesBuilt) {
                _state.update { it.copy(linkUnavailable = true, sheet = null) }
            } else {
                _state.update { it.copy(notFound = true, sheet = null) }
            }
            return
        }
        loadJobs.remove(id)?.cancel()
        val pages = current.pages.filterIndexed { i, _ -> i != index }
        val visibleRemoved = index == current.currentPage
        val newCurrent = when {
            index < current.currentPage -> current.currentPage - 1
            else -> current.currentPage.coerceAtMost(pages.lastIndex)
        }
        _state.update {
            it.copy(
                pages = pages,
                currentPage = newCurrent,
                sheet = if (visibleRemoved) null else it.sheet,
                report = if (visibleRemoved) ReportFormState() else it.report,
            )
        }
        saveVisible()
        loadAround(newCurrent)
    }

    private fun setPage(id: Int, content: HitDetailContent) {
        _state.update { state ->
            state.copy(pages = state.pages.map { if (it.hitId == id) it.copy(content = content) else it })
        }
    }

    /** El género del dueño, una vez para todas las páginas; con él, el umbral de cada HIT cargado que no lo tenga. */
    private fun loadOwnerGender(ownerId: String) {
        if (ownerGender != null || genderJob?.isActive == true) return
        genderJob = viewModelScope.launch {
            val gender = userRepository.getUserGender(ownerId)
            ensureActive()
            if (gender.isFailure) return@launch
            ownerGender = gender
            val owner = gender.getOrNull()
            _state.update { state ->
                state.copy(
                    pages = state.pages.map { page ->
                        val loaded = page.content as? HitDetailContent.Loaded
                        if (loaded == null || loaded.levelRange != null) page
                        else page.copy(content = loaded.copy(levelRange = loaded.hit.levelRange(owner)))
                    },
                )
            }
        }
    }

    private fun sendReport() {
        val current = _state.value
        val reason = current.report.reason ?: return
        val target = loadedHit() ?: return
        if (current.report.sending || target.isOwn) return
        _state.update { it.copy(report = it.report.copy(sending = true)) }
        viewModelScope.launch {
            hitRepository.reportHit(target.hitId, reason, current.report.commentToSend).fold(
                onSuccess = {
                    _state.update { it.copy(sheet = null, report = ReportFormState()) }
                    _events.trySend(HitDetailEvent.ReportSent)
                },
                onFailure = { error ->
                    _state.update { it.copy(report = it.report.copy(sending = false)) }
                    _events.trySend(HitDetailEvent.ShowError(error.toUiError(context)))
                },
            )
        }
    }

    private companion object {
        /** Argumento de `Routes.HitDetail`. */
        const val HIT_ID = "hitId"
        const val HIT_NOT_FOUND = "HIT_NOT_FOUND"
    }
}

/** Clave del HIT visible de Ver Hit en el `SavedStateHandle` (del ViewModel y de la entrada de la pila). */
const val VISIBLE_HIT_ID = "visibleHitId"

/**
 * Los ids del carrusel de [opened]: sus `ownerBests` en orden y, si no está entre ellos, él en la página de su ejercicio
 * (en su lugar) o, si su ejercicio no tiene página, en el orden de los ejercicios ([ExerciseId]).
 */
internal fun carouselIds(opened: HitDetail): List<Int> {
    val bests = opened.ownerBests.distinctBy { it.hitId }
    if (bests.any { it.hitId == opened.hitId }) return bests.map { it.hitId }
    val same = bests.indexOfFirst { it.exercise == opened.exercise }
    if (same >= 0) return bests.mapIndexed { i, best -> if (i == same) opened.hitId else best.hitId }
    val after = bests.indexOfFirst { it.exercise.ordinal > opened.exercise.ordinal }
    val ids = bests.map { it.hitId }.toMutableList()
    ids.add(if (after < 0) ids.size else after, opened.hitId)
    return ids
}

/** Tu Hit publicado: lleva el ⋯ con Ocultar/Mostrar, Editar inicio y Eliminar (B5). Un pendiente, no. */
val HitDetail.canManage: Boolean get() = isOwn && status == HitStatus.Published

/**
 * Rango del nivel por kilos del HIT para el pie de Ver Hit (B18, `LevelTable`), en la unidad de su total y con los
 * umbrales del género del dueño (sin género, los de hombre, como el servidor). `null` sin nivel.
 */
internal fun HitDetail.levelRange(ownerGender: Gender?): LevelRange? {
    val level = levelWeight ?: return null
    return LevelTable.ranges(sport, exercise, ownerGender ?: Gender.Male, RankingOrder.Kg, total.unit)
        .firstOrNull { it.level == level }
}
