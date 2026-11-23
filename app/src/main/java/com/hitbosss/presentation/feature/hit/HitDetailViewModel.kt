package com.hitbosss.presentation.feature.hit

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hitbosss.core.network.UiError
import com.hitbosss.core.network.toApiError
import com.hitbosss.core.network.toUiError
import com.hitbosss.domain.model.Gender
import com.hitbosss.domain.model.HitDetail
import com.hitbosss.domain.model.LevelRange
import com.hitbosss.domain.model.LevelTable
import com.hitbosss.domain.model.RankingOrder
import com.hitbosss.domain.model.ReportReason
import com.hitbosss.domain.repository.HitRepository
import com.hitbosss.domain.repository.UserRepository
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
    val report: HitReportState = HitReportState(),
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

/**
 * Hoja de denuncia: el motivo elegido (ninguno al abrirla), el comentario opcional de «Otro motivo» (Q28; se conserva
 * si se cambia de motivo, pero solo se envía con «Otro motivo») y si se está enviando.
 */
data class HitReportState(val reason: ReportReason? = null, val comment: String = "", val sending: Boolean = false) {
    /** Lo que se envía como `comment`: con «Otro motivo» y texto, sin espacios en los extremos; si no, nada. */
    val commentToSend: String?
        get() = comment.trim().takeIf { reason == ReportReason.Other && it.isNotEmpty() }
}

sealed interface HitDetailAction {
    data object Retry : HitDetailAction

    /** «Ver perfil», avatar o nombre: el perfil ajeno llega en F6.3; hasta entonces no navega. */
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
}

sealed interface HitDetailEvent {
    /** Volver atrás (tras el aviso de «no existe»). */
    data object Close : HitDetailEvent

    /** Toast de error (al denunciar). */
    data class ShowError(val error: UiError) : HitDetailEvent

    /** Toast «Denuncia enviada. Gracias por avisarnos.» (PRF-09.3). */
    data object ReportSent : HitDetailEvent
}

/**
 * Ver Hit (ranking.md RNK-07.1, RNK-07.2, H14): carga el HIT de la ruta (`GET /v2/hits/{id}`, la unidad del usuario) y,
 * después, el género de su dueño (`GET /v2/users/{id}`) para el umbral de su nivel; si eso falla, el pie va sin umbral.
 * Denunciar manda el motivo elegido y, con «Otro motivo», el comentario si lo hay (Q28); en el HIT propio no se ofrece.
 */
@HiltViewModel
class HitDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val hitRepository: HitRepository,
    private val userRepository: UserRepository,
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
    }

    fun onAction(action: HitDetailAction) {
        when (action) {
            HitDetailAction.Retry -> load()
            HitDetailAction.OpenProfile -> Unit
            HitDetailAction.OpenCheckWeight -> if (loadedHit() != null) _state.update { it.copy(sheet = HitDetailSheet.CheckWeight) }
            HitDetailAction.OpenReport -> if (loadedHit()?.isOwn == false) {
                _state.update { it.copy(sheet = HitDetailSheet.Report, report = HitReportState()) }
            }
            HitDetailAction.CloseSheet -> _state.update { it.copy(sheet = null) }
            is HitDetailAction.SelectReason -> _state.update {
                if (it.report.sending) it else it.copy(report = it.report.copy(reason = action.reason))
            }
            is HitDetailAction.ChangeReportComment -> _state.update {
                if (it.report.sending) it else it.copy(report = it.report.copy(comment = action.text.take(ReportReason.COMMENT_MAX_LENGTH)))
            }
            HitDetailAction.SendReport -> sendReport()
            HitDetailAction.DismissNotFound -> {
                _state.update { it.copy(notFound = false) }
                _events.trySend(HitDetailEvent.Close)
            }
        }
    }

    private fun loadedHit(): HitDetail? = (_state.value.content as? HitDetailContent.Loaded)?.hit

    private fun load() {
        loadJob?.cancel()
        _state.update { it.copy(content = HitDetailContent.Loading) }
        loadJob = viewModelScope.launch {
            val result = hitRepository.getHit(hitId)
            // El repositorio atrapa también la cancelación: una carga vieja no pinta nada.
            ensureActive()
            result.fold(
                onSuccess = { hit ->
                    _state.update { it.copy(content = HitDetailContent.Loaded(hit)) }
                    if (hit.levelWeight != null) loadLevelRange(hit)
                },
                onFailure = { error ->
                    val apiError = error.toApiError()
                    if (apiError?.errorCode == HIT_NOT_FOUND) {
                        _state.update { it.copy(notFound = true) }
                    } else {
                        _state.update { it.copy(content = HitDetailContent.Error(error.toUiError(context, apiError))) }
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
                    _state.update { it.copy(sheet = null, report = HitReportState()) }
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

/**
 * Rango del nivel por kilos del HIT para el pie de Ver Hit (B18, `LevelTable`), en la unidad de su total y con los
 * umbrales del género del dueño (sin género, los de hombre, como el servidor). `null` sin nivel.
 */
internal fun HitDetail.levelRange(ownerGender: Gender?): LevelRange? {
    val level = levelWeight ?: return null
    return LevelTable.ranges(sport, exercise, ownerGender ?: Gender.Male, RankingOrder.Kg, total.unit)
        .firstOrNull { it.level == level }
}
