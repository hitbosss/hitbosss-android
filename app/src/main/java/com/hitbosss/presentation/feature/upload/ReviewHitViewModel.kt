package com.hitbosss.presentation.feature.upload

import android.util.Log
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hitbosss.core.upload.PendingHit
import com.hitbosss.core.upload.PendingHitState
import com.hitbosss.core.upload.PendingHitStore
import com.hitbosss.core.upload.UploadNotificationPermission
import com.hitbosss.core.upload.UploadScheduler
import com.hitbosss.core.video.VideoInspector
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.LoadPart
import com.hitbosss.domain.model.LoadType
import com.hitbosss.domain.model.MeasureSystem
import com.hitbosss.domain.model.Sport
import com.hitbosss.domain.model.Weight
import com.hitbosss.domain.model.WeightUnit
import com.hitbosss.presentation.navigation.Routes
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject

/**
 * Revisar Hit (UPL-09.6). [timeline] es `null` mientras se lee el borrador y su vídeo; [frames], las miniaturas de la
 * tira (llegan después). Todo es local hasta publicar.
 */
data class ReviewHitUiState(
    val sport: Sport = Sport.Powerlifting,
    val exercise: ExerciseId = ExerciseId.Squat,
    val total: Weight = Weight(0.0, WeightUnit.Kg),
    val load: List<LoadPart> = emptyList(),
    val video: File? = null,
    val timeline: ReviewTimeline? = null,
    val frames: List<ImageBitmap> = emptyList(),
    /** Hoja «Comprobar peso» abierta (H11). */
    val checkWeight: Boolean = false,
    /** Guardando y encolando tras «Publicar Hit» (el botón no se puede volver a pulsar). */
    val publishing: Boolean = false,
)

sealed interface ReviewHitAction {
    /** Asa izquierda, en segundos de la grabación. */
    data class MoveTrimStart(val seconds: Double) : ReviewHitAction

    /** Asa derecha, en segundos de la grabación. */
    data class MoveTrimEnd(val seconds: Double) : ReviewHitAction

    /** Marcador rojo, en segundos de la grabación. */
    data class MoveLiftStart(val seconds: Double) : ReviewHitAction

    /** «−1s» (−1) y «+1s» (+1). */
    data class StepLiftStart(val direction: Int) : ReviewHitAction
    data object OpenCheckWeight : ReviewHitAction
    data object CloseSheet : ReviewHitAction
    data object Publish : ReviewHitAction

    /** El usuario ha contestado al permiso de notificaciones (lo conceda o no, B54). */
    data object NotificationsAnswered : ReviewHitAction
    data object Back : ReviewHitAction
}

sealed interface ReviewHitEvent {
    /** Pedir `POST_NOTIFICATIONS` (B54) y contestar con [ReviewHitAction.NotificationsAnswered]. */
    data object AskNotifications : ReviewHitEvent

    /** Encolado: vuelve al Ranking (UPL-09.7), sin Subir Hit, la cámara ni la revisión en la pila. */
    data object Published : ReviewHitEvent

    /** Atrás: el Hit sigue como borrador en Hits pendientes (P16, provisional). */
    data object Close : ReviewHitEvent

    /** No se pudo guardar o encolar: sigue en la revisión (y como borrador). */
    data object PublishFailed : ReviewHitEvent

    /** El borrador o su vídeo no se pueden leer: se cierra con un aviso (sigue en Hits pendientes si existe). */
    data object Unreadable : ReviewHitEvent
}

/**
 * Revisar Hit y publicar (UPL-09.6; B42, B54, B55): el borrador que dejó la grabación ([PendingHitStore], `Draft`)
 * con su vídeo local. Se puede publicar tal cual o mover el «Inicio» (marcador y ±1 s) y recortar ([ReviewTimeline]).
 *
 * «Publicar Hit» **no exporta** (lo hace el worker, F5.2a): guarda recorte y segmentos en el borrador, pide el permiso de
 * notificaciones la primera vez (B54), lo pasa a `Queued`, encola el trabajo y vuelve al Ranking al momento. Hasta
 * encolar sigue siendo `Draft` (se ve en Hits pendientes): si el encolado falla vuelve a `Draft` y se avisa, nunca se
 * queda en `Queued` sin trabajo.
 */
@HiltViewModel
class ReviewHitViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val store: PendingHitStore,
    private val scheduler: UploadScheduler,
    private val inspector: VideoInspector,
    private val notifications: UploadNotificationPermission,
) : ViewModel() {

    private val clientHitId: String = savedStateHandle.get<String>(Routes.ReviewHit.CLIENT_HIT_ID).orEmpty()

    private val _state = MutableStateFlow(ReviewHitUiState())
    val state: StateFlow<ReviewHitUiState> = _state.asStateFlow()

    private val _events = Channel<ReviewHitEvent>(Channel.BUFFERED)
    val events: Flow<ReviewHitEvent> = _events.receiveAsFlow()

    /** Ficheros (leer y escribir el `meta`, leer el vídeo); se cambia en los tests. */
    internal var io: CoroutineDispatcher = Dispatchers.IO

    private var started = false

    /** Lee el borrador y el vídeo (la `Route` lo llama al entrar; los tests, tras cambiar [io]). */
    fun start() {
        if (started) return
        started = true
        viewModelScope.launch {
            val loaded = withContext(io) {
                val hit = store.get(clientHitId) ?: return@withContext null
                val video = store.videoFile(clientHitId)
                val duration = inspector.durationSeconds(video) ?: return@withContext null
                Triple(hit, video, duration)
            }
            if (loaded == null) {
                _events.trySend(ReviewHitEvent.Unreadable)
                return@launch
            }
            val (hit, video, duration) = loaded
            _state.update {
                it.copy(
                    sport = hit.sportId ?: Sport.Powerlifting,
                    exercise = hit.exerciseId ?: ExerciseId.Squat,
                    total = hit.total(),
                    load = hit.loadParts(),
                    video = video,
                    timeline = ReviewTimeline.initial(duration, hit.trim, hit.segments),
                )
            }
            val frames = withContext(io) {
                runCatching { inspector.frames(video, FRAME_COUNT, FRAME_WIDTH, FRAME_HEIGHT) }.getOrDefault(emptyList())
            }
            _state.update { it.copy(frames = frames.map { bitmap -> bitmap.asImageBitmap() }) }
        }
    }

    fun onAction(action: ReviewHitAction) {
        when (action) {
            is ReviewHitAction.MoveTrimStart -> updateTimeline { it.withTrimStart(action.seconds) }
            is ReviewHitAction.MoveTrimEnd -> updateTimeline { it.withTrimEnd(action.seconds) }
            is ReviewHitAction.MoveLiftStart -> updateTimeline { it.withLiftStart(action.seconds) }
            is ReviewHitAction.StepLiftStart ->
                updateTimeline { it.withLiftStart(it.liftStart + action.direction * ReviewTimeline.STEP_SECONDS) }
            ReviewHitAction.OpenCheckWeight -> _state.update { it.copy(checkWeight = it.timeline != null) }
            ReviewHitAction.CloseSheet -> _state.update { it.copy(checkWeight = false) }
            ReviewHitAction.Publish -> publish()
            ReviewHitAction.NotificationsAnswered -> if (_state.value.publishing) queueAndEnqueue()
            ReviewHitAction.Back -> back()
        }
    }

    private fun updateTimeline(transform: (ReviewTimeline) -> ReviewTimeline) {
        if (_state.value.publishing) return
        _state.update { s -> s.timeline?.let { s.copy(timeline = transform(it)) } ?: s }
    }

    /** Guarda recorte y segmentos (aún `Draft`) y, tras el permiso si toca, encola. */
    private fun publish() {
        val s = _state.value
        val timeline = s.timeline ?: return
        if (s.publishing) return
        _state.update { it.copy(publishing = true, checkWeight = false) }
        viewModelScope.launch {
            val saved = withContext(NonCancellable + io) { saveEdits(timeline) }
            if (!saved) {
                fail()
                return@launch
            }
            val ask = runCatching { notifications.shouldAsk() }.getOrDefault(false)
            if (ask) {
                runCatching { notifications.markAsked() }
                _events.trySend(ReviewHitEvent.AskNotifications)
            } else {
                queueAndEnqueue()
            }
        }
    }

    /** `Queued` y al worker. Si no se puede encolar, vuelve a `Draft` (sigue en Hits pendientes) y se avisa. */
    private fun queueAndEnqueue() {
        viewModelScope.launch {
            val queued = withContext(NonCancellable + io) {
                runCatching { store.update(clientHitId) { it.copy(state = PendingHitState.Queued) } != null }.getOrDefault(false)
            }
            if (!queued) {
                fail()
                return@launch
            }
            val enqueued = runCatching { scheduler.enqueue(clientHitId) }
                .onFailure { Log.w(TAG, "No se pudo encolar la subida: ${it.javaClass.simpleName}") }
                .isSuccess
            if (enqueued) {
                _events.trySend(ReviewHitEvent.Published)
                return@launch
            }
            withContext(NonCancellable + io) {
                runCatching { store.update(clientHitId) { it.copy(state = PendingHitState.Draft) } }
            }
            fail()
        }
    }

    private fun fail() {
        _state.update { it.copy(publishing = false) }
        _events.trySend(ReviewHitEvent.PublishFailed)
    }

    /** Atrás: se guardan los ajustes en el borrador (sin publicar) y se sale. */
    private fun back() {
        if (_state.value.publishing) return
        val timeline = _state.value.timeline
        viewModelScope.launch {
            if (timeline != null) withContext(NonCancellable + io) { saveEdits(timeline) }
            _events.trySend(ReviewHitEvent.Close)
        }
    }

    /** Recorte (segundos de la grabación) y segmentos (del vídeo recortado) en el borrador; el estado no cambia. */
    private fun saveEdits(timeline: ReviewTimeline): Boolean = runCatching {
        store.update(clientHitId) { it.copy(trim = timeline.trim, segments = timeline.segments) } != null
    }.getOrDefault(false)

    private companion object {
        const val TAG = "HitbosssUpload"
        const val FRAME_COUNT = 8
        const val FRAME_WIDTH = 120
        const val FRAME_HEIGHT = 200
    }
}

private fun PendingHit.unitOrKg(): WeightUnit = when (measureSystem) {
    MeasureSystem.Imperial -> WeightUnit.Lbs
    else -> WeightUnit.Kg
}

private fun PendingHit.loadParts(): List<LoadPart> =
    load.map { LoadPart(LoadType.fromApi(it.type), Weight(it.weight, unitOrKg())) }

/** El total que se verá publicado: la suma del desglose (el servidor hace la misma, API·P11). */
private fun PendingHit.total(): Weight = Weight(UploadWeights.sum(*load.map { it.weight }.toDoubleArray()), unitOrKg())
