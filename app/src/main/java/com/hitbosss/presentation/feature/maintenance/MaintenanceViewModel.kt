package com.hitbosss.presentation.feature.maintenance

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hitbosss.core.RefreshCoordinator
import com.hitbosss.core.network.MaintenanceMonitor
import com.hitbosss.core.upload.UploadScheduler
import com.hitbosss.domain.model.Maintenance
import com.hitbosss.domain.repository.AuthRepository
import com.hitbosss.domain.repository.ConfigRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.Clock
import javax.inject.Inject
import kotlin.time.Duration.Companion.seconds

/**
 * Pantalla de mantenimiento (Login/Flujo 10.2) encima de toda la app.
 *
 * @param visible el API está en mantenimiento ([MaintenanceMonitor]).
 * @param returnAt hora prevista de vuelta (Unix s), solo si aún no ha pasado; `null` = el mensaje sin hora.
 */
data class MaintenanceUiState(val visible: Boolean = false, val returnAt: Long? = null)

/**
 * La pantalla de mantenimiento: se ve mientras [MaintenanceMonitor] diga que el API está en mantenimiento. Con la
 * pantalla a la vista ([onStart]–[onStop]) vuelve a consultar `GET /config` cada [RETRY_INTERVAL] (Figma: «reintenta
 * solo cada 60 s mientras la pantalla está abierta»); «Reintentar» consulta ya y vuelve a contar. Al volver del segundo
 * plano consulta enseguida. Es `/config` ([ConfigRepository]) quien apaga el monitor.
 *
 * Al terminar, la app entra sola: el splash sigue con su decisión (`LaunchViewModel`), lo que quedó abierto recarga
 * ([RefreshCoordinator.onMaintenanceEnded]) y los Hits que esperaban por el mantenimiento se relanzan ya
 * ([UploadScheduler.resumeAfterMaintenance]).
 */
@HiltViewModel
class MaintenanceViewModel @Inject constructor(
    private val monitor: MaintenanceMonitor,
    private val config: ConfigRepository,
    private val scheduler: UploadScheduler,
    private val auth: AuthRepository,
    private val refresh: RefreshCoordinator,
    private val clock: Clock,
) : ViewModel() {

    private val _state = MutableStateFlow(monitor.state.value.toUiState())
    val state: StateFlow<MaintenanceUiState> = _state.asStateFlow()

    private var started = false
    private var stoppedOnce = false
    private var poll: Job? = null
    private var checking = false

    init {
        viewModelScope.launch {
            var previous = monitor.state.value
            monitor.state.collect { now ->
                _state.value = now.toUiState()
                if (previous != null && now == null) onEnded()
                previous = now
                updatePolling(checkNow = false)
            }
        }
    }

    /** La pantalla está a la vista (la app en primer plano). */
    fun onStart() {
        started = true
        // Al volver del segundo plano: la última consulta puede ser de hace mucho.
        updatePolling(checkNow = stoppedOnce)
    }

    /** La app pasa a segundo plano: no se consulta. */
    fun onStop() {
        started = false
        stoppedOnce = true
        updatePolling(checkNow = false)
    }

    /** «Reintentar»: consulta ya y la cuenta de 60 s empieza de nuevo. Un toque con la consulta en vuelo no hace nada. */
    fun onRetry() {
        if (!monitor.isActive || checking) return
        poll?.cancel()
        poll = viewModelScope.launch { pollLoop(checkFirst = true) }
    }

    private fun updatePolling(checkNow: Boolean) {
        val shouldPoll = started && monitor.isActive
        when {
            !shouldPoll -> {
                poll?.cancel()
                poll = null
            }
            checkNow -> {
                poll?.cancel()
                poll = viewModelScope.launch { pollLoop(checkFirst = true) }
            }
            poll?.isActive != true -> poll = viewModelScope.launch { pollLoop(checkFirst = false) }
        }
    }

    private suspend fun pollLoop(checkFirst: Boolean) {
        if (checkFirst) check()
        while (true) {
            delay(RETRY_INTERVAL)
            check()
        }
    }

    /** `GET /config`: si ya no hay mantenimiento, el repositorio apaga el monitor. Un fallo deja la pantalla. */
    private suspend fun check() {
        checking = true
        try {
            config.getConfig()
        } finally {
            checking = false
            // La hora de vuelta que ya ha pasado deja de mostrarse aunque el monitor no cambie.
            _state.value = monitor.state.value.toUiState()
        }
    }

    private fun onEnded() {
        refresh.onMaintenanceEnded()
        val uid = auth.currentUser()?.uid ?: return
        viewModelScope.launch {
            try {
                scheduler.resumeAfterMaintenance(uid)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Si no se pueden relanzar, siguen con su backoff (no se pierde nada).
            }
        }
    }

    private fun Maintenance?.toUiState() = MaintenanceUiState(
        visible = this != null,
        returnAt = this?.until?.takeIf { it > clock.millis() / MS_PER_SECOND },
    )

    companion object {
        /** Figma 10.2: «reintenta solo cada 60 s mientras la pantalla está abierta». */
        val RETRY_INTERVAL = 60.seconds
        private const val MS_PER_SECOND = 1000L
    }
}
