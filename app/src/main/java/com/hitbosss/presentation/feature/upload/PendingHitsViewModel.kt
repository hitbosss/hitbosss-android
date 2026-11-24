package com.hitbosss.presentation.feature.upload

import android.util.Log
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hitbosss.R
import com.hitbosss.core.network.apiErrorCopy
import com.hitbosss.core.upload.PendingHit
import com.hitbosss.core.upload.PendingHitState
import com.hitbosss.core.upload.PendingHitStore
import com.hitbosss.core.upload.UploadScheduler
import com.hitbosss.core.upload.waitsForUser
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.MeasureSystem
import com.hitbosss.domain.model.Sport
import com.hitbosss.domain.model.Weight
import com.hitbosss.domain.model.WeightUnit
import com.hitbosss.domain.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject

/**
 * Por qué un Hit está en la lista, si no es simplemente «sin subir» (no dibujado: B6). [message] es el texto del motivo:
 * el del `errorCode` si tiene uno propio (A8: peso corporal, desglose, tamaño) o el de la notificación de la subida.
 */
sealed interface PendingHitIssue {
    @get:StringRes val message: Int

    /** Falta algo del usuario (`NeedsAction`) o falló sin arreglo automático (`Failed`): en rojo. */
    data class Error(@StringRes override val message: Int) : PendingHitIssue

    /** Lo canceló el usuario. */
    data object Cancelled : PendingHitIssue {
        override val message: Int get() = R.string.upload_notif_cancelled_title
    }
}

/** Una fila de Hits pendientes (UPL-14.2) y el visor de su vídeo (UPL-14.3). */
data class PendingHitRow(
    val clientHitId: String,
    val sport: Sport,
    val exercise: ExerciseId,
    val total: Weight,
    /** Fecha de grabación, Unix s (P34, propuesta: la de grabación). */
    val performedAt: Long,
    val issue: PendingHitIssue?,
    /** El vídeo local; `null` si no está (no se puede ver). */
    val video: File?,
    /** Segundo en el que empieza lo que se publicará (el inicio del recorte, si aún no se ha exportado). */
    val videoStart: Double = 0.0,
)

data class PendingHitsUiState(
    /** Leyendo el almacén por primera vez. */
    val loading: Boolean = true,
    /** El más reciente primero. */
    val hits: List<PendingHitRow> = emptyList(),
    /** Hit del Dialog «¿Borrar este Hit?» (UPL-14.4); `null` = cerrado. */
    val confirmDelete: String? = null,
    /** Hit cuyo vídeo se ve a pantalla completa (UPL-14.3); `null` = ninguno. */
    val playing: PendingHitRow? = null,
)

sealed interface PendingHitsAction {
    /** «Subir». */
    data class Upload(val clientHitId: String) : PendingHitsAction

    /** Papelera. */
    data class AskDelete(val clientHitId: String) : PendingHitsAction
    data object ConfirmDelete : PendingHitsAction
    data object DismissDelete : PendingHitsAction

    /** Tocar la fila. */
    data class Play(val clientHitId: String) : PendingHitsAction
    data object ClosePlayer : PendingHitsAction
}

sealed interface PendingHitsEvent {
    /** Un borrador de la 3.x: se revisa antes de subir (B38) en Revisar Hit (UPL-09.6). */
    data class OpenReview(val clientHitId: String) : PendingHitsEvent

    /** No se pudo encolar: sigue en la lista (Toast de error, B6). */
    data object UploadFailed : PendingHitsEvent
}

/**
 * Hits pendientes (UPL-14.2–14.5 = SET-05.1–05.3): los Hits locales de la cuenta que esperan al usuario
 * ([waitsForUser]: sin enviar, falta algo, fallidos o cancelados), del almacén ([PendingHitStore]); los que se están
 * subiendo no salen (propuesta de UPL-14.2: el progreso va en la notificación).
 *
 * - «Subir» ([UploadScheduler.retry]): mismo `clientHitId`; el Hit pasa a `Queued` y sale de la lista. Un borrador
 *   migrado de la 3.x abre antes Revisar Hit para completar los segmentos (B38).
 * - Borrar (tras el Dialog): [UploadScheduler.discard] borra vídeo y `meta` y, con `hitId`, cancela el pendiente en el
 *   servidor sin que el usuario espere; sigue aunque se salga de la pantalla.
 * - Al entrar, el barrido de Hits activos sin trabajo ([UploadScheduler.resumeOrphans]).
 */
@HiltViewModel
class PendingHitsViewModel @Inject constructor(
    private val store: PendingHitStore,
    private val scheduler: UploadScheduler,
    auth: AuthRepository,
) : ViewModel() {

    private val uid: String? = auth.currentUser()?.uid

    private val _state = MutableStateFlow(PendingHitsUiState(loading = uid != null))
    val state: StateFlow<PendingHitsUiState> = _state.asStateFlow()

    private val _events = Channel<PendingHitsEvent>(Channel.BUFFERED)
    val events: Flow<PendingHitsEvent> = _events.receiveAsFlow()

    /** Ficheros (leer el almacén en el barrido); se cambia en los tests. */
    internal var io: CoroutineDispatcher = Dispatchers.IO

    /** Los `meta` tal como están ahora (para decidir qué hace «Subir»). */
    private var stored: Map<String, PendingHit> = emptyMap()

    private var started = false

    /** Empieza a leer el almacén y hace el barrido (la `Route` lo llama al entrar; los tests, tras cambiar [io]). */
    fun start() {
        if (started) return
        started = true
        val uid = uid ?: return
        viewModelScope.launch {
            store.observe(uid)
                .map { list ->
                    val waiting = list.filter { it.state.waitsForUser }.sortedByDescending { it.performedAt }
                    waiting to waiting.map { it.toRow() }
                }
                .flowOn(io)
                .collect { (waiting, rows) ->
                    stored = waiting.associateBy { it.clientHitId }
                    _state.update { s ->
                        s.copy(
                            loading = false,
                            hits = rows,
                            confirmDelete = s.confirmDelete?.takeIf { id -> id in stored },
                            playing = s.playing?.let { p -> rows.firstOrNull { it.clientHitId == p.clientHitId } },
                        )
                    }
                }
        }
        viewModelScope.launch {
            runCatching { withContext(io) { scheduler.resumeOrphans(uid) } }
                .onFailure { Log.w(TAG, "No se pudo revisar la cola de subida: ${it.javaClass.simpleName}") }
        }
    }

    fun onAction(action: PendingHitsAction) {
        when (action) {
            is PendingHitsAction.Upload -> upload(action.clientHitId)
            is PendingHitsAction.AskDelete ->
                if (action.clientHitId in stored) _state.update { it.copy(confirmDelete = action.clientHitId) }
            PendingHitsAction.ConfirmDelete -> confirmDelete()
            PendingHitsAction.DismissDelete -> _state.update { it.copy(confirmDelete = null) }
            is PendingHitsAction.Play -> _state.update { s ->
                s.copy(playing = s.hits.firstOrNull { it.clientHitId == action.clientHitId && it.video != null })
            }
            PendingHitsAction.ClosePlayer -> _state.update { it.copy(playing = null) }
        }
    }

    private fun upload(clientHitId: String) {
        val hit = stored[clientHitId] ?: return
        if (hit.state == PendingHitState.Draft && hit.migrated) {
            _events.trySend(PendingHitsEvent.OpenReview(clientHitId))
            return
        }
        viewModelScope.launch {
            // Hasta encolar aunque se salga de la pantalla: a medias quedaría en `Queued` sin trabajo.
            val queued = withContext(NonCancellable) { runCatching { scheduler.retry(clientHitId) } }
            queued.onFailure {
                Log.w(TAG, "No se pudo reintentar la subida: ${it.javaClass.simpleName}")
                _events.trySend(PendingHitsEvent.UploadFailed)
            }
        }
    }

    private fun confirmDelete() {
        val clientHitId = _state.value.confirmDelete ?: return
        _state.update { it.copy(confirmDelete = null, playing = it.playing?.takeIf { p -> p.clientHitId != clientHitId }) }
        viewModelScope.launch {
            // En segundo plano y hasta el final (el `DELETE` del servidor puede tardar): la fila sale al borrar el `meta`.
            withContext(NonCancellable) {
                runCatching { scheduler.discard(clientHitId) }
                    .onFailure { Log.w(TAG, "No se pudo borrar el Hit: ${it.javaClass.simpleName}") }
            }
        }
    }

    private fun PendingHit.toRow(): PendingHitRow = PendingHitRow(
        clientHitId = clientHitId,
        sport = sportId ?: Sport.Powerlifting,
        exercise = exerciseId ?: ExerciseId.Squat,
        total = Weight(
            UploadWeights.sum(*load.map { it.weight }.toDoubleArray()),
            if (measureSystem == MeasureSystem.Imperial) WeightUnit.Lbs else WeightUnit.Kg,
        ),
        performedAt = performedAt,
        issue = issue(),
        video = store.videoFile(clientHitId).takeIf { it.exists() },
        videoStart = trim?.start ?: 0.0,
    )

    private companion object {
        const val TAG = "HitbosssUpload"
    }
}

/** El motivo que se enseña en la fila (A8: el texto propio del `errorCode` o, si no lo tiene, «No se pudo subir tu Hit»). */
internal fun PendingHit.issue(): PendingHitIssue? = when (state) {
    PendingHitState.NeedsAction, PendingHitState.Failed -> {
        val own = apiErrorCopy(lastError?.errorCode).message.takeIf { it != R.string.common_unexpected_error_msg }
        PendingHitIssue.Error(own ?: R.string.upload_notif_failed_title)
    }
    PendingHitState.Cancelled -> PendingHitIssue.Cancelled
    else -> null
}
