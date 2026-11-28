package com.hitbosss.presentation.feature.hit

import android.content.Context
import androidx.compose.ui.graphics.asImageBitmap
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hitbosss.core.RefreshCoordinator
import com.hitbosss.core.di.IoDispatcher
import com.hitbosss.core.network.UiError
import com.hitbosss.core.network.toApiError
import com.hitbosss.core.network.toUiError
import com.hitbosss.core.upload.PendingSegments
import com.hitbosss.core.video.PublishedVideoDownloader
import com.hitbosss.core.video.VideoInspector
import com.hitbosss.core.video.VideoUnavailableException
import com.hitbosss.domain.model.HitDetail
import com.hitbosss.domain.model.Segments
import com.hitbosss.domain.repository.HitRepository
import com.hitbosss.domain.repository.ProfileRepository
import com.hitbosss.presentation.feature.upload.ReviewHitAction
import com.hitbosss.presentation.feature.upload.ReviewHitUiState
import com.hitbosss.presentation.feature.upload.ReviewTimeline
import com.hitbosss.presentation.navigation.Routes
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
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

sealed interface EditHitStartEvent {
    /** Guardado: Toast «Inicio del Hit guardado» y atrás. */
    data object Saved : EditHitStartEvent

    /** Atrás sin guardar. */
    data object Close : EditHitStartEvent

    /** No se pudo guardar: Toast de error y se sigue en la pantalla para reintentar. */
    data class SaveFailed(val error: UiError) : EditHitStartEvent

    /** No se pudo abrir (sin red, vídeo ilegible, no es tuyo o no está publicado): Toast de error y atrás. */
    data class LoadFailed(val error: UiError) : EditHitStartEvent

    /** `HIT_NOT_FOUND` al abrir o al guardar: Toast «Este Hit ya no existe» y atrás. */
    data object NotFound : EditHitStartEvent
}

/**
 * Editar inicio de un HIT propio publicado (B5, provisional; API·D12: solo se editan los segmentos): la revisión de
 * Revisar Hit (F5.5, [ReviewHitUiState] y [ReviewHitAction]) sobre el vídeo publicado, bajado a la caché. Lee el HIT
 * (`GET /v2/hits/{id}`) al crearse, baja su vídeo y pone el «Inicio» guardado (sin él, Hits antiguos B50, en medio);
 * si el vídeo da 403 (URL firmada caducada), relee el HIT y lo intenta una vez más. El vídeo publicado no cambia: no
 * hay recorte (las asas no se mueven) y «Cambiar el vídeo» no existe.
 *
 * «Guardar cambios» manda `PATCH /v2/hits/{id}` con `segments` (`weighInStart = 0`, `weighInEnd = liftStart`, B55) y,
 * bien, [RefreshCoordinator.onHitChanged] (Ver Hit, ranking y perfil recargan). La copia del vídeo se borra al salir.
 */
@HiltViewModel
class EditHitStartViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val hitRepository: HitRepository,
    private val profileRepository: ProfileRepository,
    private val downloader: PublishedVideoDownloader,
    private val inspector: VideoInspector,
    private val refreshCoordinator: RefreshCoordinator,
    @ApplicationContext private val context: Context,
    @IoDispatcher private val io: CoroutineDispatcher,
) : ViewModel() {

    private val hitId: Int = checkNotNull(savedStateHandle.get<Int>(Routes.EditHitStart.HIT_ID)) { "Editar inicio sin hitId" }

    private val _state = MutableStateFlow(ReviewHitUiState())
    val state: StateFlow<ReviewHitUiState> = _state.asStateFlow()

    private val _events = Channel<EditHitStartEvent>(Channel.BUFFERED)
    val events: Flow<EditHitStartEvent> = _events.receiveAsFlow()

    /** La copia local del vídeo publicado (una por HIT; se reemplaza al volver a abrir). */
    private val videoFile = File(File(context.cacheDir, CACHE_DIR), "$hitId.mp4")

    init {
        load()
    }

    /** Lee el HIT y baja su vídeo (al crearse el ViewModel). */
    private fun load() {
        viewModelScope.launch {
            val hit = readHit() ?: return@launch
            if (!hit.isEditable()) {
                _events.trySend(EditHitStartEvent.LoadFailed(IllegalStateException("Hit no editable").toUiError(context)))
                return@launch
            }
            // El título de la previsualización mientras baja el vídeo.
            _state.update { it.copy(sport = hit.sport, exercise = hit.exercise, total = hit.total, load = hit.load) }
            var current = hit
            var duration = downloadAndInspect(current)
            val unavailable = duration.exceptionOrNull() as? VideoUnavailableException
            if (unavailable?.isForbidden == true) {
                // La URL firmada caducó: se relee el HIT (su `videoUrl` vigente) y se reintenta una sola vez.
                current = readHit() ?: return@launch
                if (!current.isEditable()) {
                    _events.trySend(EditHitStartEvent.LoadFailed(unavailable.toUiError(context)))
                    return@launch
                }
                duration = downloadAndInspect(current)
            }
            val seconds = duration.getOrElse { failure ->
                _events.trySend(EditHitStartEvent.LoadFailed(failure.toUiError(context)))
                return@launch
            }
            _state.update {
                it.copy(
                    video = videoFile,
                    timeline = ReviewTimeline.initial(seconds, trim = null, segments = current.savedStart()),
                )
            }
            val frames = withContext(io) {
                runCatching { inspector.frames(videoFile, FRAME_COUNT, FRAME_WIDTH, FRAME_HEIGHT) }.getOrDefault(emptyList())
            }
            _state.update { it.copy(frames = frames.map { bitmap -> bitmap.asImageBitmap() }) }
        }
    }

    /** `GET /v2/hits/{id}`; si falla, manda el evento (`NotFound` o `LoadFailed`) y `null`. */
    private suspend fun readHit(): HitDetail? = hitRepository.getHit(hitId).getOrElse { failure ->
        val apiError = failure.toApiError()
        if (apiError?.errorCode == OwnHitActionsViewModel.HIT_NOT_FOUND) {
            refreshCoordinator.onHitChanged(hitId)
            _events.trySend(EditHitStartEvent.NotFound)
        } else {
            _events.trySend(EditHitStartEvent.LoadFailed(failure.toUiError(context, apiError)))
        }
        null
    }

    private fun HitDetail.isEditable() = canManage && !videoUrl.isNullOrBlank()

    /** Baja el vídeo de [hit] y lee su duración (segundos). */
    private suspend fun downloadAndInspect(hit: HitDetail): Result<Double> = withContext(io) {
        runCatching {
            downloader.download(checkNotNull(hit.videoUrl), videoFile)
            // Un vídeo ilegible no es «sin conexión»: error genérico.
            inspector.durationSeconds(videoFile) ?: throw IllegalStateException("No se pudo leer la duración")
        }
    }

    fun onAction(action: ReviewHitAction) {
        when (action) {
            // El vídeo publicado no se recorta (cambiarlo es otro flujo, fuera de la 4.0).
            is ReviewHitAction.MoveTrimStart, is ReviewHitAction.MoveTrimEnd -> Unit
            is ReviewHitAction.MoveLiftStart -> updateTimeline { it.withLiftStart(action.seconds) }
            is ReviewHitAction.StepLiftStart ->
                updateTimeline { it.withLiftStart(it.liftStart + action.direction * ReviewTimeline.STEP_SECONDS) }
            ReviewHitAction.OpenCheckWeight -> _state.update { it.copy(checkWeight = it.timeline != null) }
            ReviewHitAction.CloseSheet -> _state.update { it.copy(checkWeight = false) }
            ReviewHitAction.Publish -> save()
            ReviewHitAction.NotificationsAnswered -> Unit
            ReviewHitAction.Back -> if (!_state.value.publishing) _events.trySend(EditHitStartEvent.Close)
        }
    }

    private fun updateTimeline(transform: (ReviewTimeline) -> ReviewTimeline) {
        if (_state.value.publishing) return
        _state.update { s -> s.timeline?.let { s.copy(timeline = transform(it)) } ?: s }
    }

    private fun save() {
        val s = _state.value
        val timeline = s.timeline ?: return
        if (s.publishing) return
        _state.update { it.copy(publishing = true, checkWeight = false) }
        val segments = timeline.segments.let { Segments(it.weighInStart, it.weighInEnd, it.liftStart) }
        viewModelScope.launch {
            profileRepository.editHit(hitId, segments).fold(
                onSuccess = {
                    refreshCoordinator.onHitChanged(hitId)
                    _events.trySend(EditHitStartEvent.Saved)
                },
                onFailure = { failure ->
                    _state.update { it.copy(publishing = false) }
                    val apiError = failure.toApiError()
                    if (apiError?.errorCode == OwnHitActionsViewModel.HIT_NOT_FOUND) {
                        refreshCoordinator.onHitChanged(hitId)
                        _events.trySend(EditHitStartEvent.NotFound)
                    } else {
                        _events.trySend(EditHitStartEvent.SaveFailed(failure.toUiError(context, apiError)))
                    }
                },
            )
        }
    }

    override fun onCleared() {
        // Solo una copia en la caché del sistema: si no se borra aquí, la limpia Android.
        runCatching { videoFile.delete() }
    }

    private companion object {
        const val CACHE_DIR = "edit-hit"
        const val FRAME_COUNT = 8
        const val FRAME_WIDTH = 120
        const val FRAME_HEIGHT = 200
    }
}

/**
 * El «Inicio» guardado como segmentos de la revisión (sin recorte, en segundos del vídeo publicado); `null` en los
 * Hits antiguos sin segmentos (`{0, 0, 0}`, B50): la revisión lo pone en medio.
 */
private fun HitDetail.savedStart(): PendingSegments? =
    segments.takeIf { it.liftStart > 0.0 }?.let { PendingSegments(it.weighInStart, it.weighInEnd, it.liftStart) }
