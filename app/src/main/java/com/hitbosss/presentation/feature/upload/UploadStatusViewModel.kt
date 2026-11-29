package com.hitbosss.presentation.feature.upload

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hitbosss.core.deeplink.AppLink
import com.hitbosss.core.di.DispatchersModule
import com.hitbosss.core.network.ConnectivityObserver
import com.hitbosss.core.upload.PendingHit
import com.hitbosss.core.upload.PendingHitState
import com.hitbosss.core.upload.PendingHitStore
import com.hitbosss.core.upload.UploadScheduler
import com.hitbosss.data.mapper.toDomain
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.HitDetail
import com.hitbosss.domain.model.HitStatus
import com.hitbosss.domain.model.Level
import com.hitbosss.domain.model.Sport
import com.hitbosss.domain.model.Weight
import com.hitbosss.domain.repository.AuthRepository
import com.hitbosss.domain.repository.HitRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Clock
import javax.inject.Inject
import javax.inject.Named

/**
 * Indicador de la subida en curso (UPL-09.7/09.8): progreso (0–1) y si espera a la red (chip negro, % congelado).
 * [retrying]: con red, espera al siguiente reintento (backoff) en vez de subir: «Reintentando en [retryInSeconds]», o
 * «Reintentando…» si no se sabe cuándo (`null`).
 */
data class UploadChip(
    val fraction: Float,
    val waiting: Boolean,
    val retrying: Boolean = false,
    val retryInSeconds: Long? = null,
)

/**
 * Lo que pinta el modal «Hit publicado» (UPL-09.9), del `HitDetail` que guardó la subida (o de `GET /v2/hits/{id}` si
 * se abre desde la notificación y ya no está). Huecos (B17): nombre = `username` (H2); sin la mejora de HitPoints (H1);
 * sin puesto si `position` es `null` (H5).
 *
 * @param improvement solo si es positiva (el tag «+7,5 kg»).
 * @param personalBest «Nueva marca personal» ([HitDetail.isNewPersonalHit], F15.18): sello, golpe y resplandor.
 * @param previousPosition solo si el Hit ha subido de puesto («↑ desde #16»).
 * @param level el de peso; si no lo hay, el de HitPoints (Preguntas P4).
 */
data class PublishedHitUi(
    val key: String,
    val clientHitId: String?,
    val hitId: Int,
    val username: String,
    val profilePic: String?,
    val sport: Sport,
    val exercise: ExerciseId,
    val total: Weight,
    val improvement: Weight?,
    val position: Int?,
    val previousPosition: Int?,
    val hitPoints: Double?,
    val level: Level?,
    val personalBest: Boolean,
)

data class UploadStatusUiState(
    /** `null` = no hay subida sin terminar (o el usuario no está en la app). */
    val chip: UploadChip? = null,
    /** El modal que se ve; `null` = ninguno. */
    val published: PublishedHitUi? = null,
)

sealed interface UploadStatusEvent {
    /** UPL-09.A2: sin conexión con una subida pendiente; sigue sola al volver la red. */
    data object Paused : UploadStatusEvent

    /** UPL-09.A3: «Ver» → Hits pendientes. */
    data object Failed : UploadStatusEvent

    /** UPL-09.A4: «Ver» → Hits pendientes. */
    data object Cancelled : UploadStatusEvent

    /** «Ver mi Hit en el ranking» (UPL-09.10): el Ranking de ese ejercicio. */
    data class ShowRanking(val sport: Sport, val exercise: ExerciseId) : UploadStatusEvent

    /** «Ver Hit» de un Hit que no se puede enseñar en el modal (no es del usuario o no se pudo leer): Ver Hit. */
    data class OpenHit(val hitId: Int) : UploadStatusEvent
}

/**
 * La subida vista desde la app (F5.6), en la raíz (01-architecture §3: por encima del `NavHost`): el indicador de la
 * subida en curso, los avisos (Toast) de pausa sin red, error y cancelada, y el modal «Hit publicado».
 *
 * - **Indicador**: hay un trabajo de subida sin terminar ([UploadScheduler.observeActivity]); el % es el del `PUT` en
 *   curso o el último visto (congelado mientras espera). Sin red, negro (UPL-NOT.2). Con red y esperando su reintento,
 *   la cuenta atrás hasta la próxima pasada, segundo a segundo.
 * - **Avisos**: pausa, una vez por corte con una subida pendiente; error y cancelada, cuando un Hit de la cuenta pasa
 *   de subiendo a `Failed`/`NeedsAction` o a `Cancelled` mientras la app lo ve. Solo con el usuario en la app.
 * - **Hit publicado**: el almacén guarda el `HitDetail` del publicado hasta que el usuario lo ha visto (A10). Se enseña
 *   el más antiguo de la cuenta cuando el usuario está en la app y se puede (no en la cámara); al cerrarlo se borra su
 *   copia (no vuelve a salir). Si se publicó con la app en segundo plano, sale al volver.
 * - **Barrido**: al entrar en la app con una cuenta, los Hits activos que se quedaron sin trabajo se vuelven a encolar.
 *
 * La pantalla le dice dónde está el usuario ([onLocationChanged]), como a `AppLinksViewModel`.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class UploadStatusViewModel @Inject constructor(
    private val store: PendingHitStore,
    private val scheduler: UploadScheduler,
    connectivity: ConnectivityObserver,
    private val auth: AuthRepository,
    private val hits: HitRepository,
    /** Hora para la cuenta atrás del reintento. */
    private val clock: Clock,
    /** Donde corre la cuenta atrás (su `delay`). */
    @Named(DispatchersModule.DEFAULT_DISPATCHER) private val timer: CoroutineDispatcher,
) : ViewModel() {

    private data class Location(val inApp: Boolean, val modalAllowed: Boolean)

    private val location = MutableStateFlow(Location(inApp = false, modalAllowed = false))
    private val uid = MutableStateFlow<String?>(null)
    private val displayed = MutableStateFlow<PublishedHitUi?>(null)

    /** Publicados de la cuenta aún sin ver, del más antiguo al más reciente. */
    private var candidates: List<PublishedHitUi> = emptyList()

    /** Pedidos desde la notificación («Ver Hit»): van antes que los del almacén. */
    private val requested = ArrayDeque<PublishedHitUi>()

    /** Ya cerrados en esta sesión: no se repiten aunque el almacén tarde en reflejar el borrado. */
    private val closed = mutableSetOf<String>()

    private val _events = Channel<UploadStatusEvent>(Channel.BUFFERED)
    val events: Flow<UploadStatusEvent> = _events.receiveAsFlow()

    /** Lecturas y borrados del almacén (ficheros). Se cambia en los tests. */
    internal var io: CoroutineDispatcher = Dispatchers.IO

    private var lastFraction = 0f
    private var resumedFor: String? = null
    private var pauseNotified = false

    /** El chip y, si espera su reintento con red, cuándo toca. */
    private data class ChipBase(val chip: UploadChip, val retryAt: Long?)

    private val chip: Flow<UploadChip?> =
        combine(scheduler.observeActivity(), connectivity.isOnline, location) { activity, online, location ->
            if (activity == null) {
                lastFraction = 0f
                pauseNotified = false
                return@combine null
            }
            activity.progress?.let { lastFraction = it.coerceIn(0f, 1f) }
            if (online) {
                pauseNotified = false
            } else if (!pauseNotified && location.inApp) {
                pauseNotified = true
                _events.trySend(UploadStatusEvent.Paused)
            }
            val retrying = online && !activity.running && activity.retrying
            ChipBase(
                UploadChip(lastFraction, waiting = !online, retrying = retrying),
                retryAt = activity.nextRunAt.takeIf { retrying },
            )
        }.flatMapLatest { base ->
            val at = base?.retryAt
            if (base == null || at == null) flowOf(base?.chip)
            else retryCountdown(at).map { base.chip.copy(retryInSeconds = it) }
        }

    /**
     * Segundos que faltan hasta [at] (hacia arriba: «0:01» hasta el final), uno por segundo; al llegar, `null`
     * («Reintentando…» hasta que la pasada arranque).
     */
    private fun retryCountdown(at: Long): Flow<Long?> = flow {
        while (true) {
            val left = at - clock.millis()
            if (left <= 0) {
                emit(null)
                return@flow
            }
            val seconds = (left + MS_PER_SECOND - 1) / MS_PER_SECOND
            emit(seconds)
            delay(left - (seconds - 1) * MS_PER_SECOND)
        }
    }.flowOn(timer)

    val state: StateFlow<UploadStatusUiState> =
        combine(chip, displayed, location) { chip, published, location ->
            UploadStatusUiState(
                chip = chip.takeIf { location.inApp },
                published = published.takeIf { location.modalAllowed },
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UploadStatusUiState())

    init {
        viewModelScope.launch {
            var previous: Map<String, PendingHitState>? = null
            uid.onEach { previous = null }
                .flatMapLatest { uid -> if (uid == null) flowOf(emptyList()) else store.observe(uid) }
                .collect { list ->
                    announceTransitions(previous, list)
                    previous = list.associate { it.clientHitId to it.state }
                    onStored(list)
                }
        }
    }

    /**
     * @param inApp el usuario está en la app (ni splash, ni Acceso, ni la ficha de competición).
     * @param modalAllowed se puede poner el modal encima (en la app y no grabando).
     */
    fun onLocationChanged(inApp: Boolean, modalAllowed: Boolean) {
        if (inApp) {
            uid.value = auth.currentUser()?.uid
            uid.value?.let(::resumeOrphans)
        } else {
            // Fuera de la app (Acceso, Iniciar sesión tras la sesión caducada…) las pasadas se saltan sin sesión: al
            // volver a entrar, aunque sea con la misma cuenta, se vuelven a recoger.
            resumedFor = null
        }
        location.value = Location(inApp, modalAllowed && inApp)
        pick()
    }

    /**
     * Al entrar en la app con una cuenta (una vez cada vez que se entra): los Hits activos que se quedaron sin trabajo se
     * vuelven a encolar ([UploadScheduler.resumeOrphans]; upload.md «Al arrancar la app»). Con la sesión caducada, la
     * pasada en curso se salta (sin sesión) y el Hit queda activo: al volver a entrar sigue subiéndose.
     */
    private fun resumeOrphans(uid: String) {
        if (uid == resumedFor) return
        resumedFor = uid
        viewModelScope.launch {
            runCatching { withContext(io) { scheduler.resumeOrphans(uid) } }
        }
    }

    /** «Ver Hit» de la notificación «Hit publicado». */
    fun onOpenPublished(link: AppLink.PublishedHit) {
        if (displayed.value?.hitId == link.hitId || requested.any { it.hitId == link.hitId }) return
        viewModelScope.launch {
            val stored = withContext(io) { link.clientHitId?.let(store::get) }
                ?.takeIf { it.uid == uid.value && it.state == PendingHitState.Published }
                ?.toPublishedUi()
            if (stored != null) {
                requested.addLast(stored)
                pick()
                return@launch
            }
            val detail = hits.getHit(link.hitId).getOrNull()
            if (detail != null && detail.isOwn && detail.status == HitStatus.Published) {
                requested.addLast(detail.toPublishedUi(key = "hit-${detail.hitId}", clientHitId = null))
                pick()
            } else {
                _events.send(UploadStatusEvent.OpenHit(link.hitId))
            }
        }
    }

    /**
     * Cierra el modal (ya visto: no vuelve a salir) y borra la copia que quedaba. Con [viewRanking] («Ver mi Hit en el
     * ranking»), lleva al Ranking de su ejercicio; atrás del sistema solo cierra (Preguntas P2).
     */
    fun onPublishedClosed(viewRanking: Boolean) {
        val hit = displayed.value ?: return
        closed += hit.key
        displayed.value = null
        hit.clientHitId?.let { id ->
            viewModelScope.launch(io) { if (store.get(id)?.state == PendingHitState.Published) store.delete(id) }
        }
        if (viewRanking) _events.trySend(UploadStatusEvent.ShowRanking(hit.sport, hit.exercise))
        pick()
    }

    private fun announceTransitions(previous: Map<String, PendingHitState>?, list: List<PendingHit>) {
        if (previous == null || !location.value.inApp) return
        for (hit in list) {
            val before = previous[hit.clientHitId] ?: continue
            if (before !in UPLOADING) continue
            when (hit.state) {
                PendingHitState.Failed, PendingHitState.NeedsAction -> _events.trySend(UploadStatusEvent.Failed)
                PendingHitState.Cancelled -> _events.trySend(UploadStatusEvent.Cancelled)
                else -> Unit
            }
        }
    }

    private fun onStored(list: List<PendingHit>) {
        val published = list.filter { it.state == PendingHitState.Published }.sortedBy { it.updatedAt }
        // Un publicado sin `HitDetail` (de antes de guardarlo) no tiene nada que enseñar: su copia ya no sirve.
        val useless = published.filter { it.published == null || it.toPublishedUi() == null }.map { it.clientHitId }
        if (useless.isNotEmpty()) viewModelScope.launch(io) { useless.forEach(store::delete) }
        candidates = published.mapNotNull { it.toPublishedUi() }
        pick()
    }

    /** Pone el siguiente modal si no hay ninguno y se puede. */
    private fun pick() {
        if (displayed.value != null || !location.value.modalAllowed) return
        val next = requested.removeFirstOrNull()
            ?: candidates.firstOrNull { it.key !in closed }
            ?: return
        displayed.value = next
    }

    private fun PendingHit.toPublishedUi(): PublishedHitUi? {
        val detail = published?.let { runCatching { it.toDomain() }.getOrNull() } ?: return null
        return detail.toPublishedUi(key = clientHitId, clientHitId = clientHitId)
    }

    private fun HitDetail.toPublishedUi(key: String, clientHitId: String?) = PublishedHitUi(
        key = key,
        clientHitId = clientHitId,
        hitId = hitId,
        username = user.ref.username,
        profilePic = user.ref.profilePic,
        sport = sport,
        exercise = exercise,
        total = total,
        improvement = improvement?.takeIf { it.value > 0 },
        position = position,
        previousPosition = previousPosition?.takeIf { position != null && it > position },
        hitPoints = hitPoints,
        level = levelWeight ?: levelHitPoints,
        personalBest = isNewPersonalHit,
    )

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
        const val MS_PER_SECOND = 1_000L

        /** Estados de una subida en marcha: si pasa de uno de estos a fallido o cancelado, se avisa. */
        val UPLOADING = setOf(
            PendingHitState.Queued,
            PendingHitState.Creating,
            PendingHitState.Uploading,
            PendingHitState.Completing,
        )
    }
}
