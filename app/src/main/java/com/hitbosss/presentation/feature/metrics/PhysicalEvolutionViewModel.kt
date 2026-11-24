package com.hitbosss.presentation.feature.metrics

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hitbosss.R
import com.hitbosss.core.RefreshCoordinator
import com.hitbosss.core.network.UiError
import com.hitbosss.core.network.toUiError
import com.hitbosss.domain.model.MeasureSystem
import com.hitbosss.domain.repository.AuthRepository
import com.hitbosss.domain.repository.MetricsRepository
import com.hitbosss.domain.repository.UserRepository
import com.hitbosss.presentation.navigation.Routes
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

/** Detalle de evolución: cargando (Skeleton), error de la carga (Empty State) o cargado. */
sealed interface EvolutionContent {
    data object Loading : EvolutionContent
    data class Error(val error: UiError) : EvolutionContent

    /**
     * Todos los registros de la métrica en la unidad de la pantalla ([readings], la grasa en %), el objetivo activo
     * ([goal], `null` = sin línea) y lo que se pinta del período elegido ([summary]); [canGoBack] = hay registros antes
     * del período; [canGoForward] = el período ya ha terminado (no se va al futuro).
     */
    data class Loaded(
        val system: MeasureSystem,
        val readings: List<EvolutionReading>,
        val goal: Double?,
        val summary: EvolutionSummary,
        val canGoBack: Boolean,
        val canGoForward: Boolean,
    ) : EvolutionContent
}

data class PhysicalEvolutionUiState(
    val metric: GoalMetric,
    val range: EvolutionRange,
    val period: EvolutionPeriod,
    val content: EvolutionContent = EvolutionContent.Loading,
)

sealed interface PhysicalEvolutionAction {
    data object Back : PhysicalEvolutionAction
    data object Retry : PhysicalEvolutionAction

    /** «Semana | Mes | 6 meses | Año»: el período de ese rango que contiene hoy. */
    data class SelectRange(val range: EvolutionRange) : PhysicalEvolutionAction
    data object PreviousPeriod : PhysicalEvolutionAction
    data object NextPeriod : PhysicalEvolutionAction
}

/**
 * «Evolución de {métrica}» (metrics-physical.md MTF-10.2–10.4) sobre el API v1 (API·P18). Con el sistema de medida del
 * usuario (`personal-info`) pide a la vez todo el historial de la métrica (`history?range=all`: el API solo tiene
 * ventanas móviles y aquí van períodos de calendario, H4), su objetivo activo (`GET metrics/goals`; si falla, sin
 * línea de objetivo) y, en grasa, la composición y el historial de peso (cada masa pasa a % con el peso de ese día o
 * el anterior; sin él, con el último, B21). Abre en Mes con el período de hoy; la media, los registros y sus deltas
 * los calcula [Evolution]. Recarga en silencio cuando otra pantalla invalida las métricas ([RefreshCoordinator]).
 */
@HiltViewModel
class PhysicalEvolutionViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val metricsRepository: MetricsRepository,
    private val userRepository: UserRepository,
    private val authRepository: AuthRepository,
    private val refreshCoordinator: RefreshCoordinator,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private val metric: GoalMetric = savedStateHandle.get<String>(Routes.PhysicalEvolution.METRIC)
        ?.let { key -> GoalMetric.entries.firstOrNull { it.apiKey == key } } ?: GoalMetric.Weight

    private val zone: ZoneId = ZoneId.systemDefault()
    private val today: LocalDate get() = LocalDate.now(zone)

    private val _state = MutableStateFlow(
        PhysicalEvolutionUiState(metric, DEFAULT_RANGE, EvolutionPeriod.containing(DEFAULT_RANGE, today)),
    )
    val state: StateFlow<PhysicalEvolutionUiState> = _state.asStateFlow()

    private var loadJob: Job? = null

    init {
        load(silent = false)
        viewModelScope.launch { refreshCoordinator.metrics.collect { load(silent = true) } }
    }

    fun onAction(action: PhysicalEvolutionAction) {
        when (action) {
            PhysicalEvolutionAction.Back -> Unit
            PhysicalEvolutionAction.Retry -> load(silent = false)
            is PhysicalEvolutionAction.SelectRange -> showPeriod(EvolutionPeriod.containing(action.range, today))
            PhysicalEvolutionAction.PreviousPeriod -> loaded?.takeIf { it.canGoBack }?.let { showPeriod(_state.value.period.shift(-1)) }
            PhysicalEvolutionAction.NextPeriod -> loaded?.takeIf { it.canGoForward }?.let { showPeriod(_state.value.period.shift(1)) }
        }
    }

    private val loaded: EvolutionContent.Loaded? get() = _state.value.content as? EvolutionContent.Loaded

    private fun showPeriod(period: EvolutionPeriod) = _state.update { state ->
        val content = (state.content as? EvolutionContent.Loaded)?.let { loaded(it.system, it.readings, it.goal, period) }
        state.copy(range = period.range, period = period, content = content ?: state.content)
    }

    private fun loaded(system: MeasureSystem, readings: List<EvolutionReading>, goal: Double?, period: EvolutionPeriod) =
        EvolutionContent.Loaded(
            system = system,
            readings = readings,
            goal = goal,
            summary = Evolution.summary(readings, period),
            canGoBack = readings.any { it.date.isBefore(period.start) },
            canGoForward = period.end.isBefore(today),
        )

    /** [silent]: sin pasar por «cargando» y, si falla con datos a la vista, sin quitarlos. */
    private fun load(silent: Boolean) {
        loadJob?.cancel()
        val uid = authRepository.currentUser()?.uid
        if (uid == null) {
            val error = UiError(context.getString(R.string.common_unexpected_error), context.getString(R.string.err_no_session))
            _state.update { it.copy(content = EvolutionContent.Error(error)) }
            return
        }
        if (!silent) _state.update { it.copy(content = EvolutionContent.Loading) }
        loadJob = viewModelScope.launch {
            val result = fetch(uid)
            ensureActive()
            result.onSuccess { (system, readings, goal) ->
                _state.update { it.copy(content = loaded(system, readings, goal, it.period)) }
            }.onFailure { failure ->
                if (!silent || loaded == null) _state.update { it.copy(content = EvolutionContent.Error(failure.toUiError(context))) }
            }
        }
    }

    private data class Fetched(val system: MeasureSystem, val readings: List<EvolutionReading>, val goal: Double?)

    private suspend fun fetch(uid: String): Result<Fetched> = coroutineScope {
        val info = userRepository.getPersonalInfo(uid).getOrElse { return@coroutineScope Result.failure(it) }
        val system = MeasureSystem.fromApi(info.measurementSystem) ?: MeasureSystem.Metric
        val history = async { metricsRepository.getBodyCompositionHistory(metric.apiKey, HISTORY_RANGE, system.apiName) }
        val goal = async { metricsRepository.getGoal(metric.apiKey, system.apiName) }
        val composition = if (metric == GoalMetric.Fat) async { metricsRepository.getBodyComposition(system.apiName) } else null
        val weights = if (metric == GoalMetric.Fat) {
            async { metricsRepository.getBodyCompositionHistory(GoalMetric.Weight.apiKey, HISTORY_RANGE, system.apiName) }
        } else {
            null
        }
        val points = history.await().getOrElse { return@coroutineScope Result.failure(it) }
        val data = PhysicalData.of(
            info,
            composition?.await()?.getOrElse { return@coroutineScope Result.failure(it) },
            system,
        )
        // Sin el historial de peso, la grasa cae al último peso (no tumba el detalle).
        val weightHistory = weights?.await()?.getOrNull().orEmpty()
        val readings = Evolution.readingsOf(metric, points, weightHistory, data.weight, zone)
        val target = goal.await().getOrNull()?.let { data.shownValue(metric, it.targetValue) }
        Result.success(Fetched(system, readings, target))
    }

    companion object {
        /** El detalle abre en Mes (MTF-10.2). */
        val DEFAULT_RANGE = EvolutionRange.Month

        /** Todo el historial (H4): se agrupa en la app. */
        const val HISTORY_RANGE = "all"
    }
}
