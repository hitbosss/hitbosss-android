package com.hitbosss.presentation.feature.upload

import android.content.Context
import android.media.MediaMetadataRetriever
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hitbosss.core.upload.PendingHit
import com.hitbosss.core.upload.PendingHitState
import com.hitbosss.core.upload.PendingHitStore
import com.hitbosss.core.upload.PendingLoad
import com.hitbosss.core.upload.PendingSegments
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.LoadType
import com.hitbosss.domain.model.MeasureSystem
import com.hitbosss.domain.model.Sport
import com.hitbosss.domain.model.Weight
import com.hitbosss.domain.model.WeightUnit
import com.hitbosss.domain.repository.AuthRepository
import com.hitbosss.presentation.designsystem.components.HbRecordState
import com.hitbosss.presentation.navigation.Routes
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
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
import java.util.UUID
import javax.inject.Inject
import kotlin.math.roundToLong

/** Permiso de cámara: sin saber aún (se está pidiendo), concedido o denegado (UPL-09.A1). */
enum class RecordPermission { Unknown, Granted, Denied }

/**
 * Paso de la grabación: la guía antes de empezar (UPL-09.3), la cámara en espera tras aceptar la guía (sin grabar
 * hasta que se pulsa el Botón grabar, F15.21), grabando los discos y la barra (UPL-09.4), grabando el levantamiento
 * (UPL-09.5) y terminando (parada pedida, esperando el fichero y guardándolo como borrador).
 */
enum class RecordStep { Guide, Ready, Plates, Lift, Finishing }

enum class CameraLens { Back, Front }

/**
 * Lo que pinta la grabación.
 *
 * @param total peso total del Hit en la unidad del usuario («Grabando discos y barra · 180 KG»).
 * @param elapsedSeconds segundos del vídeo grabados (píldora de tiempo del HUD).
 */
data class RecordHitUiState(
    val exercise: ExerciseId,
    val total: Weight,
    val permission: RecordPermission = RecordPermission.Unknown,
    val step: RecordStep = RecordStep.Guide,
    val elapsedSeconds: Long = 0,
    val lens: CameraLens = CameraLens.Back,
) {
    /** Estado del Botón grabar (ds-actions 1.04): empezar, pasar al levantamiento, terminar. */
    val buttonState: HbRecordState
        get() = when (step) {
            RecordStep.Guide, RecordStep.Ready -> HbRecordState.Start
            RecordStep.Plates -> HbRecordState.Lift
            RecordStep.Lift, RecordStep.Finishing -> HbRecordState.Stop
        }

    /** Grabando (hay un vídeo en curso que todavía no se ha pedido parar). */
    val recording: Boolean get() = step == RecordStep.Plates || step == RecordStep.Lift
}

sealed interface RecordHitAction {
    /**
     * Permisos de cámara y micrófono tal como están ahora. [afterRequest]: es la respuesta del diálogo del sistema
     * (si no, es la comprobación al abrir o al volver de Ajustes). [canAskAgain]: el sistema aún puede preguntar
     * por la cámara (si no, «Dar permiso» lleva a los ajustes de la app).
     */
    data class PermissionsChecked(
        val camera: Boolean,
        val microphone: Boolean,
        val canAskAgain: Boolean,
        val afterRequest: Boolean,
    ) : RecordHitAction

    /** «Dar permiso» (UPL-09.A1). */
    data object GrantPermission : RecordHitAction

    /** «Ahora no» (UPL-09.A1). */
    data object NotNow : RecordHitAction

    /** ← o atrás del sistema. */
    data object Back : RecordHitAction

    /** Botón de aceptar de la guía «Graba tu Hit»: la cierra y deja la cámara en espera, sin grabar (F15.21). */
    data object AcceptGuide : RecordHitAction

    /** Botón grabar: empezar, pasar al levantamiento o terminar según el paso. */
    data object RecordButton : RecordHitAction
    data object SwitchCamera : RecordHitAction

    /** Duración ya grabada, que da la cámara mientras graba. */
    data class RecordingProgress(val recordedNanos: Long) : RecordHitAction

    /**
     * La cámara ha cerrado el vídeo. [failed]: no hay vídeo que se pueda usar. [durationLimitReached]: lo cortó la
     * propia cámara al llegar al máximo.
     */
    data class RecordingFinalized(
        val file: File,
        val durationNanos: Long,
        val failed: Boolean = false,
        val durationLimitReached: Boolean = false,
    ) : RecordHitAction

    /** La app pasa a segundo plano grabando: se termina la grabación (la cámara se suelta). */
    data object Interrupted : RecordHitAction

    /** «Reintentar» del aviso de que no se pudo guardar el vídeo grabado. */
    data object RetrySave : RecordHitAction
}

sealed interface RecordHitEvent {
    data object RequestPermissions : RecordHitEvent
    data object OpenAppSettings : RecordHitEvent

    /** Empezar a grabar en [file]; sin audio si el micrófono está denegado (B41). */
    data class StartRecording(val file: File, val withAudio: Boolean) : RecordHitEvent
    data object StopRecording : RecordHitEvent

    /** El vídeo ya está guardado como borrador (`PendingHit` en `Draft`): a revisarlo. */
    data class Recorded(
        val clientHitId: String,
        val video: File,
        val exercise: ExerciseId,
        val total: Weight,
    ) : RecordHitEvent

    /** Aviso de B41 al cortar la grabación en el máximo; [maxSeconds] para el texto. */
    data class LimitReached(val maxSeconds: Long) : RecordHitEvent

    /**
     * No se pudo grabar o guardar el vídeo. [canRetry]: el vídeo está grabado y entero pero no se pudo guardar como
     * borrador; «Reintentar» lo vuelve a intentar ([RecordHitAction.RetrySave]).
     */
    data class Failed(val canRetry: Boolean = false) : RecordHitEvent
    data object Close : RecordHitEvent
}

/**
 * Grabar el Hit en dos pasos (upload.md UPL-09.3–09.5, 09.A1; B41, B55): un solo vídeo continuo. La guía se acepta
 * con su botón y deja la cámara en espera (F15.21); «Empezar grabación»
 * crea el `clientHitId` y fija `performedAt` (fecha de grabación, A11); «Pasar al levantamiento» marca el «Inicio»
 * (`liftStart`, segundo del vídeo) sin cortar, y no cuenta hasta llevar [MIN_PLATES_SECONDS] grabados (un doble toque
 * en «Empezar grabación» no salta los discos); «Terminar grabación» para. Con el vídeo cerrado se guarda **ya** en el
 * almacén local como `Draft` con su desglose y los segmentos (`weighInStart = 0`, `weighInEnd = liftStart`) y solo
 * entonces se pasa a revisar. Si no se llegó a marcar el levantamiento (corte por el máximo de 2:30), el borrador va
 * sin segmentos y los fija la revisión.
 *
 * La cámara (CameraX) la maneja la `Route`: este ViewModel le pide empezar o parar con eventos y recibe lo que pasa
 * como acciones.
 */
@HiltViewModel
class RecordHitViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val store: PendingHitStore,
    authRepository: AuthRepository,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private val exercise = ExerciseId.fromApi(savedStateHandle.get<String>(Routes.RecordHit.EXERCISE))
        ?.takeIf { it != ExerciseId.Official } ?: ExerciseId.Squat
    private val unit = WeightUnit.fromApi(savedStateHandle.get<String>(Routes.RecordHit.UNIT)) ?: WeightUnit.Kg
    private val bar = savedStateHandle.get<String>(Routes.RecordHit.BAR)?.toDoubleOrNull() ?: 0.0
    private val plates = savedStateHandle.get<String>(Routes.RecordHit.PLATES)?.toDoubleOrNull() ?: 0.0

    /** Registro que este Hit convierte en Hit (UPL-13.1): va al pendiente y de ahí a `POST /v2/hits`. */
    private val trainingId = savedStateHandle.get<Long>(Routes.RecordHit.TRAINING_ID)?.takeIf { it > 0 }
    private val uid: String? = authRepository.currentUser()?.uid

    private val _state = MutableStateFlow(
        RecordHitUiState(exercise = exercise, total = Weight(UploadWeights.sum(plates, bar), unit)),
    )
    val state: StateFlow<RecordHitUiState> = _state.asStateFlow()

    private val _events = Channel<RecordHitEvent>(Channel.BUFFERED)
    val events: Flow<RecordHitEvent> = _events.receiveAsFlow()

    /** Unix s; se cambia en los tests. */
    internal var clock: () -> Long = { System.currentTimeMillis() / 1000 }

    /** Ficheros (mover el vídeo, escribir el `meta`); se cambia en los tests. */
    internal var io: CoroutineDispatcher = Dispatchers.IO

    private var askedPermissions = false
    private var canAskAgain = true
    private var withAudio = true

    private var clientHitId: String? = null
    private var performedAt: Long = 0
    private var recordedNanos: Long = 0
    private var liftStartNanos: Long? = null
    private var limitReached = false

    /** Vídeo grabado y entero que no se pudo guardar como borrador: se reintenta con «Reintentar» y no se borra. */
    private var unsaved: UnsavedRecording? = null

    private class UnsavedRecording(val hit: PendingHit, val video: File, val limit: Boolean, val total: Weight)

    /**
     * Si un fichero de `recordings/` es un vídeo cerrado (tiene duración). Se cambia en los tests (Robolectric no lee
     * vídeos).
     */
    internal var isPlayable: (File) -> Boolean = ::hasDuration

    fun onAction(action: RecordHitAction) {
        when (action) {
            is RecordHitAction.PermissionsChecked -> permissionsChecked(action)
            RecordHitAction.GrantPermission ->
                _events.trySend(if (canAskAgain) RecordHitEvent.RequestPermissions else RecordHitEvent.OpenAppSettings)
            RecordHitAction.NotNow -> _events.trySend(RecordHitEvent.Close)
            RecordHitAction.Back -> back()
            RecordHitAction.AcceptGuide -> _state.update {
                if (it.step == RecordStep.Guide) it.copy(step = RecordStep.Ready) else it
            }
            RecordHitAction.RecordButton -> recordButton()
            RecordHitAction.SwitchCamera -> _state.update {
                it.copy(lens = if (it.lens == CameraLens.Back) CameraLens.Front else CameraLens.Back)
            }
            is RecordHitAction.RecordingProgress -> progress(action.recordedNanos)
            is RecordHitAction.RecordingFinalized -> finalized(action)
            RecordHitAction.Interrupted -> if (_state.value.recording) finish()
            RecordHitAction.RetrySave -> if (!_state.value.recording) unsaved?.let(::save)
        }
    }

    private fun permissionsChecked(action: RecordHitAction.PermissionsChecked) {
        if (_state.value.permission == RecordPermission.Granted) return
        canAskAgain = action.canAskAgain
        when {
            // Cámara y micrófono, o la cámara tras haber preguntado ya (sin micrófono se graba sin audio, B41).
            action.camera && (action.microphone || action.afterRequest || askedPermissions) -> {
                withAudio = action.microphone
                _state.update { it.copy(permission = RecordPermission.Granted) }
            }
            // Los dos juntos, la primera vez que hace falta (UPL-09.A1 «Android»).
            !action.afterRequest && !askedPermissions -> {
                askedPermissions = true
                _events.trySend(RecordHitEvent.RequestPermissions)
            }
            else -> _state.update { it.copy(permission = RecordPermission.Denied) }
        }
    }

    private fun back() {
        val s = _state.value
        when {
            // ← grabando (sin dibujo, Preguntas P16): se termina como «Terminar grabación»: el vídeo no se pierde.
            s.recording -> finish()
            s.step == RecordStep.Finishing -> Unit
            else -> _events.trySend(RecordHitEvent.Close)
        }
    }

    private fun recordButton() {
        val s = _state.value
        if (s.permission != RecordPermission.Granted) return
        when (s.step) {
            // La guía no graba: se acepta con su botón y la grabación empieza con el Botón grabar (F15.21).
            RecordStep.Guide -> Unit
            RecordStep.Ready -> start()
            RecordStep.Plates -> {
                // Hasta que la cámara graba de verdad y pasa el pesaje mínimo, el toque no cuenta (F5.fix-6).
                if (recordedNanos < MIN_PLATES_SECONDS * NANOS_PER_SECOND) return
                liftStartNanos = recordedNanos
                _state.update { it.copy(step = RecordStep.Lift) }
            }
            RecordStep.Lift -> finish()
            RecordStep.Finishing -> Unit
        }
    }

    private fun start() {
        val id = UUID.randomUUID().toString()
        clientHitId = id
        performedAt = clock()
        recordedNanos = 0
        liftStartNanos = null
        limitReached = false
        _state.update { it.copy(step = RecordStep.Plates, elapsedSeconds = 0) }
        _events.trySend(RecordHitEvent.StartRecording(recordingFile(id), withAudio))
    }

    private fun progress(nanos: Long) {
        if (!_state.value.recording) return
        recordedNanos = nanos
        _state.update { it.copy(elapsedSeconds = nanos / NANOS_PER_SECOND) }
        if (nanos >= MAX_SECONDS * NANOS_PER_SECOND) {
            limitReached = true
            finish()
        }
    }

    private fun finish() {
        _state.update { it.copy(step = RecordStep.Finishing) }
        _events.trySend(RecordHitEvent.StopRecording)
    }

    private fun finalized(action: RecordHitAction.RecordingFinalized) {
        val s = _state.value
        val id = clientHitId
        if (s.step == RecordStep.Guide || s.step == RecordStep.Ready || id == null) return
        clientHitId = null
        val usable = !action.failed && action.file.length() > 0
        if (!usable) {
            action.file.delete()
            failed()
            return
        }
        if (uid == null) {
            // Sin sesión no hay dueño para el borrador (no debería pasar, P3): el vídeo se queda en recordings/.
            failed()
            return
        }
        save(UnsavedRecording(draft(id, uid, action.durationNanos), action.file, limitReached || action.durationLimitReached, s.total))
    }

    /**
     * Guarda el borrador y pasa a revisarlo. Sin cancelar aunque la pantalla se cierre a mitad (`NonCancellable`): el
     * vídeo no se queda a medio mover. Si falla, el vídeo sigue en recordings/ y se puede reintentar.
     */
    private fun save(recording: UnsavedRecording) {
        unsaved = recording
        viewModelScope.launch {
            val saved = withContext(NonCancellable + io) { saveDraft(recording.hit, recording.video) }
            if (!saved) {
                failed(canRetry = true)
                return@launch
            }
            unsaved = null
            val id = recording.hit.clientHitId
            if (recording.limit) _events.trySend(RecordHitEvent.LimitReached(MAX_SECONDS))
            _events.trySend(RecordHitEvent.Recorded(id, store.videoFile(id), exercise, recording.total))
        }
    }

    /** Vuelve a la cámara en espera (la guía ya se aceptó): otra grabación empieza con el Botón grabar. */
    private fun failed(canRetry: Boolean = false) {
        _state.update { it.copy(step = RecordStep.Ready, elapsedSeconds = 0) }
        _events.trySend(RecordHitEvent.Failed(canRetry))
    }

    private fun draft(id: String, uid: String, durationNanos: Long): PendingHit {
        val duration = seconds(maxOf(durationNanos, recordedNanos))
        // B55: lo anterior al levantamiento es el pesaje. A11: weighInStart ≤ weighInEnd ≤ liftStart ≤ duración.
        val segments = liftStartNanos?.let { mark ->
            val liftStart = seconds(mark).coerceAtMost(duration)
            PendingSegments(weighInStart = 0.0, weighInEnd = liftStart, liftStart = liftStart)
        }
        return PendingHit(
            clientHitId = id,
            uid = uid,
            sport = (exercise.sport ?: Sport.Powerlifting).apiName,
            exercise = exercise.apiName,
            unit = unit.measureSystem.apiName,
            load = listOf(
                PendingLoad(LoadType.Bar.apiName, bar),
                PendingLoad(LoadType.Plates.apiName, plates),
            ),
            performedAt = performedAt,
            segments = segments,
            trainingId = trainingId,
            state = PendingHitState.Draft,
            createdAt = clock(),
        )
    }

    /**
     * [PendingHitStore.create] mueve el vídeo y después escribe el `meta`: si lo segundo falla (disco lleno), el vídeo
     * vuelve a donde estaba y no queda una carpeta sin `meta` (nadie la listaría).
     */
    private fun saveDraft(hit: PendingHit, video: File): Boolean = try {
        store.create(hit, video)
        true
    } catch (e: Exception) {
        val moved = store.videoFile(hit.clientHitId)
        if (!video.exists() && moved.exists()) runCatching { PendingHitStore.moveVideo(moved, video) }
        if (!moved.exists()) store.delete(hit.clientHitId)
        false
    }

    /**
     * Donde graba la cámara: `filesDir/recordings/` (no la caché: el sistema la vacía y un fichero movido desde ella
     * seguiría contando como caché). Al terminar se mueve al almacén. Al empezar otra grabación se borra de aquí solo
     * lo que no es un vídeo cerrado (lo que dejó a medias un proceso que murió grabando: no se puede reproducir). Un
     * vídeo cerrado que no llegó a borrador (guardado fallido, pantalla cerrada antes de que la cámara lo entregara)
     * no se borra nunca.
     */
    private fun recordingFile(id: String): File {
        val dir = File(context.filesDir, RECORDINGS_DIR).apply { mkdirs() }
        val file = File(dir, "$id.mp4")
        val keep = unsaved?.video
        viewModelScope.launch(io) {
            dir.listFiles()?.filter { it != file && it != keep && !isPlayable(it) }?.forEach { it.delete() }
        }
        return file
    }

    companion object {
        /** Duración máxima (B41): 2:30, como la 3.x. */
        const val MAX_SECONDS = 150L

        /**
         * Pesaje mínimo antes de poder pasar al levantamiento (F5.fix-6): «Empezar grabación» y «Pasar al
         * levantamiento» están en el mismo sitio y un doble toque, o un toque mientras arranca la cámara, marcaría el
         * «Inicio» en 0:00.
         */
        const val MIN_PLATES_SECONDS = 2L
        private const val NANOS_PER_SECOND = 1_000_000_000L
        private const val RECORDINGS_DIR = "recordings"

        private fun hasDuration(file: File): Boolean = runCatching {
            MediaMetadataRetriever().run {
                try {
                    setDataSource(file.absolutePath)
                    (extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L) > 0L
                } finally {
                    release()
                }
            }
        }.getOrDefault(false)

        /** Segundos con milésimas. */
        private fun seconds(nanos: Long): Double = (nanos / 1_000_000.0).roundToLong() / 1000.0
    }
}

private val WeightUnit.measureSystem: MeasureSystem
    get() = when (this) {
        WeightUnit.Kg -> MeasureSystem.Metric
        WeightUnit.Lbs -> MeasureSystem.Imperial
    }
