package com.hitbosss.presentation.feature.hit

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hitbosss.core.RefreshCoordinator
import com.hitbosss.core.network.UiError
import com.hitbosss.core.network.toApiError
import com.hitbosss.core.network.toUiError
import com.hitbosss.domain.model.Gender
import com.hitbosss.domain.model.HitDetail
import com.hitbosss.domain.model.HitStatus
import com.hitbosss.domain.model.LevelRange
import com.hitbosss.domain.model.LevelTable
import com.hitbosss.domain.model.RankingOrder
import com.hitbosss.domain.model.ReportReason
import com.hitbosss.domain.model.UserRef
import com.hitbosss.domain.repository.HitRepository
import com.hitbosss.domain.repository.UserRepository
import com.hitbosss.presentation.feature.report.ReportFormState
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Lo que pinta Ver Hit (RNK-07.1): el HIT, la hoja abierta, la denuncia en curso y el aviso de «no existe». */
data class HitDetailUiState(
    val content: HitDetailContent = HitDetailContent.Loading,
    val sheet: HitDetailSheet? = null,
    val report: ReportFormState = ReportFormState(),
    /** `HIT_NOT_FOUND` (borrado, ocultado o pendiente de otro): Dialog y, al cerrarlo, atrás. */
    val notFound: Boolean = false,
)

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
    data object Retry : HitDetailAction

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

    /** El ⋯ de tu Hit publicado ([OwnHitActionsViewModel]; lo atiende la Route). */
    data object OpenOwnOptions : HitDetailAction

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
 * Ver Hit (ranking.md RNK-07.1, RNK-07.2, H14): carga el HIT de la ruta (`GET /v2/hits/{id}`, la unidad del usuario) y,
 * después, el género de su dueño (`GET /v2/users/{id}`) para el umbral de su nivel; si eso falla, el pie va sin umbral.
 * Denunciar manda el motivo elegido y, con «Otro motivo», el comentario si lo hay (Q28); en el HIT propio no se ofrece.
 * Si el HIT cambia (ocultado, mostrado o con otro «Inicio», [RefreshCoordinator.hit]) se recarga en silencio: lo que se
 * ve se queda hasta que llega; un fallo que no sea `HIT_NOT_FOUND` no lo tapa.
 */
@HiltViewModel
class HitDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val hitRepository: HitRepository,
    private val userRepository: UserRepository,
    refreshCoordinator: RefreshCoordinator,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private val hitId: Int = checkNotNull(savedStateHandle.get<Int>(HIT_ID)) { "Ver Hit sin hitId" }

    private val _state = MutableStateFlow(HitDetailUiState())
    val state: StateFlow<HitDetailUiState> = _state.asStateFlow()

    private val _events = Channel<HitDetailEvent>(Channel.BUFFERED)
    val events: Flow<HitDetailEvent> = _events.receiveAsFlow()

    private var loadJob: Job? = null

    init {
        load()
        viewModelScope.launch {
            refreshCoordinator.hit.collect { changed -> if (changed == hitId) load(silent = true) }
        }
    }

    fun onAction(action: HitDetailAction) {
        when (action) {
            HitDetailAction.Retry -> load()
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
            HitDetailAction.OpenOwnOptions, HitDetailAction.Share -> Unit
        }
    }

    private fun loadedHit(): HitDetail? = (_state.value.content as? HitDetailContent.Loaded)?.hit

    /** [silent]: con el HIT a la vista, sin Skeleton y sin tapar lo que hay si falla. */
    private fun load(silent: Boolean = false) {
        loadJob?.cancel()
        val previous = _state.value.content as? HitDetailContent.Loaded
        if (!silent || previous == null) _state.update { it.copy(content = HitDetailContent.Loading) }
        loadJob = viewModelScope.launch {
            val result = hitRepository.getHit(hitId)
            // El repositorio atrapa también la cancelación: una carga vieja no pinta nada.
            ensureActive()
            result.fold(
                onSuccess = { hit ->
                    // El umbral del nivel no cambia si el nivel es el mismo: no parpadea al recargar.
                    val range = previous?.levelRange?.takeIf { previous.hit.levelWeight == hit.levelWeight }
                    _state.update { it.copy(content = HitDetailContent.Loaded(hit, range)) }
                    if (hit.levelWeight != null && range == null) loadLevelRange(hit)
                },
                onFailure = { error ->
                    val apiError = error.toApiError()
                    when {
                        apiError?.errorCode == HIT_NOT_FOUND -> _state.update { it.copy(notFound = true, sheet = null) }
                        silent && previous != null -> Unit
                        else -> _state.update { it.copy(content = HitDetailContent.Error(error.toUiError(context, apiError))) }
                    }
                },
            )
        }
    }

    private suspend fun loadLevelRange(hit: HitDetail) {
        val gender = userRepository.getUserGender(hit.user.ref.id)
        currentCoroutineContext().ensureActive()
        gender.onSuccess { owner ->
            _state.update { state ->
                val loaded = state.content as? HitDetailContent.Loaded ?: return@update state
                state.copy(content = loaded.copy(levelRange = hit.levelRange(owner)))
            }
        }
    }

    private fun sendReport() {
        val current = _state.value
        val reason = current.report.reason ?: return
        if (current.report.sending || loadedHit()?.isOwn != false) return
        _state.update { it.copy(report = it.report.copy(sending = true)) }
        viewModelScope.launch {
            hitRepository.reportHit(hitId, reason, current.report.commentToSend).fold(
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
