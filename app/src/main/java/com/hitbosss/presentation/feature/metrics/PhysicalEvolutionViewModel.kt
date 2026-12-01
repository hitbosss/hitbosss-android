package com.hitbosss.presentation.feature.metrics

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hitbosss.R
import com.hitbosss.core.RefreshCoordinator
import com.hitbosss.core.RefreshReason
import com.hitbosss.core.network.ApiError
import com.hitbosss.core.network.UiError
import com.hitbosss.core.network.toApiError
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
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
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
    /** Registro (por `id`) con el menú ⋮ abierto (MTF-11.2). */
    val menu: Long? = null,
    /** Hoja «Editar registro» abierta (MTF-11.3). */
    val edit: RecordEdit? = null,
    /** Diálogo «¿Eliminar este registro?» abierto para ese registro (MTF-12.3). */
    val deletion: EvolutionReading? = null,
)

sealed interface PhysicalEvolutionAction {
    data object Back : PhysicalEvolutionAction
    data object Retry : PhysicalEvolutionAction

    /** «Semana | Mes | 6 meses | Año»: el período de ese rango que contiene hoy. */
    data class SelectRange(val range: EvolutionRange) : PhysicalEvolutionAction
    data object PreviousPeriod : PhysicalEvolutionAction
    data object NextPeriod : PhysicalEvolutionAction

    /** ⋮ de una fila de «Registros» (MTF-11.2). */
    data class OpenMenu(val readingId: Long) : PhysicalEvolutionAction
    data object CloseMenu : PhysicalEvolutionAction

    /** «Editar» del menú: abre la hoja con el valor del registro (MTF-11.3). */
    data class EditRecord(val readingId: Long) : PhysicalEvolutionAction
    data class ChangeEditValue(val text: String) : PhysicalEvolutionAction
    data object CloseEdit : PhysicalEvolutionAction
    data object SaveEdit : PhysicalEvolutionAction

    /** «Reintentar» del aviso de error al editar ([PhysicalEvolutionEvent.UpdateFailed]). */
    data class RetryEdit(val update: RecordUpdate) : PhysicalEvolutionAction

    /** «Eliminar» del menú: abre el diálogo (MTF-12.3). */
    data class AskDelete(val readingId: Long) : PhysicalEvolutionAction
    data object DismissDelete : PhysicalEvolutionAction
    data object ConfirmDelete : PhysicalEvolutionAction

    /** «Reintentar» del aviso de error al borrar ([PhysicalEvolutionEvent.DeleteFailed]). */
    data class RetryDelete(val reading: EvolutionReading) : PhysicalEvolutionAction
}

sealed interface PhysicalEvolutionEvent {
    /** Toast de éxito «Registro actualizado» (MTF-11.4). */
    data object RecordUpdated : PhysicalEvolutionEvent

    /** Toast de éxito «Registro eliminado» (MTF-12.4). */
    data object RecordDeleted : PhysicalEvolutionEvent

    /** Toast de error al editar (no dibujado, B6); con «Reintentar» si [update] se puede repetir. */
    data class UpdateFailed(val error: UiError, val update: RecordUpdate?) : PhysicalEvolutionEvent

    /** Toast de error con «Reintentar» al borrar (no dibujado, B6). */
    data class DeleteFailed(val error: UiError, val reading: EvolutionReading) : PhysicalEvolutionEvent
}

/**
 * «Evolución de {métrica}» (metrics-physical.md MTF-10.2–10.4) sobre el API v1 (API·P18). Con el sistema de medida del
 * usuario (`personal-info`) pide a la vez todo el historial de la métrica (`history?range=all`: el API solo tiene
 * ventanas móviles y aquí van períodos de calendario, H4), su objetivo activo (`GET metrics/goals`; si falla, sin
 * línea de objetivo) y, en grasa, la composición y el historial de peso (cada masa pasa a % con el peso de ese día o
 * el anterior; sin él, con el último, B21). Abre en Mes con el período de hoy; la media, los registros y sus deltas
 * los calcula [Evolution]. Recarga en silencio cuando otra pantalla invalida las métricas ([RefreshCoordinator]).
 *
 * Registros (MTF-11.x, 12.x): el ⋮ de una fila abre «Editar» / «Eliminar». Editar cambia solo el valor (B22; la grasa,
 * escrita en %, va en masa con el peso de ese día o anterior, B21) con `PATCH …/points/{id}`; eliminar, tras el
 * diálogo, `DELETE …/points/{id}` (`MET_POINT_NOT_FOUND` = ya no estaba: borrado). Bien: la fila cambia o sale al
 * momento, Toast de éxito y se invalidan las métricas (recargan este detalle y Físico). Mal: Toast con «Reintentar».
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

    private val _events = Channel<PhysicalEvolutionEvent>(Channel.BUFFERED)
    val events: Flow<PhysicalEvolutionEvent> = _events.receiveAsFlow()

    private var loadJob: Job? = null

    /** Registros de peso y peso actual de la última carga: con ellos se pasa a masa la grasa de un registro (B21). */
    private var weights: List<EvolutionReading> = emptyList()
    private var currentWeight: Double? = null

    /** Ediciones y borrados en vuelo (por `id` del registro): un «Reintentar» del mismo no manda otro. */
    private val inFlight = mutableSetOf<Long>()

    /** Idioma de los textos (separador decimal del campo). */
    private val locale: Locale get() = Locale.forLanguageTag(context.getString(R.string.ds_language_tag))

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
            is PhysicalEvolutionAction.OpenMenu ->
                if (reading(action.readingId) != null) _state.update { it.copy(menu = action.readingId) }
            PhysicalEvolutionAction.CloseMenu -> _state.update { it.copy(menu = null) }
            is PhysicalEvolutionAction.EditRecord -> openEdit(action.readingId)
            is PhysicalEvolutionAction.ChangeEditValue -> changeEdit(action.text)
            PhysicalEvolutionAction.CloseEdit -> _state.update { if (it.edit?.saving == true) it else it.copy(edit = null) }
            PhysicalEvolutionAction.SaveEdit -> saveEdit()
            is PhysicalEvolutionAction.RetryEdit -> sendUpdate(action.update, fromSheet = false)
            is PhysicalEvolutionAction.AskDelete -> reading(action.readingId)?.let { reading ->
                _state.update { it.copy(menu = null, deletion = reading) }
            }
            PhysicalEvolutionAction.DismissDelete -> _state.update { it.copy(deletion = null) }
            PhysicalEvolutionAction.ConfirmDelete -> _state.value.deletion?.let { reading ->
                _state.update { it.copy(deletion = null) }
                delete(reading)
            }
            is PhysicalEvolutionAction.RetryDelete -> delete(action.reading)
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
            summary = Evolution.summary(readings, period, TrendRule.physical(metric, goal)),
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
            result.onSuccess { (system, readings, goal, weightReadings, weight) ->
                weights = weightReadings
                currentWeight = weight
                _state.update { state ->
                    // El menú de un registro que ya no está se cierra.
                    val menu = state.menu?.takeIf { id -> readings.any { it.id == id } }
                    state.copy(content = loaded(system, readings, goal, state.period), menu = menu)
                }
            }.onFailure { failure ->
                if (!silent || loaded == null) _state.update { it.copy(content = EvolutionContent.Error(failure.toUiError(context))) }
            }
        }
    }

    private data class Fetched(
        val system: MeasureSystem,
        val readings: List<EvolutionReading>,
        val goal: Double?,
        val weights: List<EvolutionReading>,
        val currentWeight: Double?,
    )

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
        Result.success(Fetched(system, readings, target, Evolution.readings(weightHistory, zone), data.weight))
    }

    // Registros

    private fun reading(id: Long): EvolutionReading? = loaded?.readings?.firstOrNull { it.id == id }

    private fun openEdit(id: Long) {
        val reading = reading(id) ?: return
        _state.update {
            it.copy(menu = null, edit = RecordEdit(reading, MetricInput.format(reading.value, locale)).validated())
        }
    }

    private fun changeEdit(text: String) = _state.update { state ->
        val edit = state.edit ?: return@update state
        if (edit.saving) state else state.copy(edit = edit.copy(value = MetricInput.sanitize(text) ?: edit.value).validated())
    }

    /** Lo que se manda al API desde el campo (la grasa en masa con el peso de ese día, B21) o `null` si no vale. */
    private fun RecordEdit.apiValue(): Double? {
        val system = loaded?.system ?: return null
        val weight = if (metric == GoalMetric.Fat) Evolution.weightOn(reading.date, weights, currentWeight) else null
        return MetricField.apiValue(metric, value, system, weight)
    }

    private fun RecordEdit.validated() = copy(canSave = apiValue() != null)

    /** Sin cambios (la cifra que se pinta), la hoja se cierra sin llamar al API. */
    private fun saveEdit() {
        val edit = _state.value.edit ?: return
        if (edit.saving) return
        val apiValue = edit.apiValue() ?: return
        val shown = MetricInput.parse(edit.value) ?: return
        if (shown == MetricInput.parse(MetricInput.format(edit.reading.value, locale))) {
            _state.update { it.copy(edit = null) }
            return
        }
        sendUpdate(RecordUpdate(edit.reading.id, apiValue, shown), fromSheet = true)
    }

    /**
     * `PATCH …/points/{id}` (desde la hoja, con su botón cargando, o desde «Reintentar»). Bien: la hoja se cierra, la
     * fila y la gráfica pintan el valor nuevo, Toast «Registro actualizado» (MTF-11.4) y se invalidan las métricas.
     * Mal: la hoja se cierra y sale el aviso (con «Reintentar», salvo si el registro ya no existe: entonces se recarga).
     */
    private fun sendUpdate(update: RecordUpdate, fromSheet: Boolean) {
        val system = loaded?.system ?: return
        if (update.readingId in inFlight) return
        inFlight += update.readingId
        if (fromSheet) _state.update { it.copy(edit = it.edit?.copy(saving = true)) }
        viewModelScope.launch {
            val result = metricsRepository.updateBodyPoint(metric.apiKey, update.readingId, update.apiValue, system.apiName)
            if (fromSheet) _state.update { it.copy(edit = null) }
            result.onSuccess {
                replaceReadings { readings -> readings.map { if (it.id == update.readingId) it.copy(value = update.shownValue) else it } }
                _events.trySend(PhysicalEvolutionEvent.RecordUpdated)
                onBodyChanged()
            }.onFailure { failure ->
                val apiError = failure.toApiError()
                val gone = apiError.isPointNotFound()
                _events.trySend(PhysicalEvolutionEvent.UpdateFailed(failure.toUiError(context, apiError), update.takeIf { !gone }))
                // El registro ya no está (lo borró otro dispositivo): cambia lo mismo que al guardarlo bien.
                if (gone) onBodyChanged()
            }
        }.invokeOnCompletion { inFlight -= update.readingId }
    }

    /**
     * `DELETE …/points/{id}`. Bien (o `MET_POINT_NOT_FOUND`: ya no estaba): la fila sale de la lista y de la gráfica,
     * «Registros» baja, Toast «Registro eliminado» (MTF-12.4) y se invalidan las métricas. Mal: todo sigue igual y sale
     * el aviso con «Reintentar».
     */
    private fun delete(reading: EvolutionReading) {
        if (reading.id in inFlight) return
        inFlight += reading.id
        viewModelScope.launch {
            val result = metricsRepository.deleteBodyPoint(metric.apiKey, reading.id)
            val apiError = result.exceptionOrNull()?.toApiError()
            if (result.isSuccess || apiError.isPointNotFound()) {
                replaceReadings { readings -> readings.filterNot { it.id == reading.id } }
                _events.trySend(PhysicalEvolutionEvent.RecordDeleted)
                onBodyChanged()
            } else {
                val error = result.exceptionOrNull()!!.toUiError(context, apiError)
                _events.trySend(PhysicalEvolutionEvent.DeleteFailed(error, reading))
            }
        }.invokeOnCompletion { inFlight -= reading.id }
    }

    /**
     * Métricas y, si es el peso, la ficha del perfil ([RefreshReason.Body]): como en `ProgressViewModel.send`, se avisa
     * con lo que sale en la cabecera del perfil (peso y altura). La altura no tiene detalle de evolución ([GoalMetric]:
     * peso, grasa y músculo), así que aquí solo puede ser el peso.
     */
    private fun onBodyChanged() {
        refreshCoordinator.invalidateMetrics()
        if (metric == GoalMetric.Weight) refreshCoordinator.invalidateProfile(RefreshReason.Body)
    }

    /** Cambia los registros a la vista y recalcula el período (media, lista, gráfica, flechas). */
    private fun replaceReadings(change: (List<EvolutionReading>) -> List<EvolutionReading>) = _state.update { state ->
        val loaded = state.content as? EvolutionContent.Loaded ?: return@update state
        state.copy(content = loaded(loaded.system, change(loaded.readings), loaded.goal, state.period))
    }

    private fun ApiError?.isPointNotFound(): Boolean = this?.errorCode == POINT_NOT_FOUND || this?.code == POINT_NOT_FOUND_CODE

    companion object {
        /** El detalle abre en Mes (MTF-10.2). */
        val DEFAULT_RANGE = EvolutionRange.Month

        /** Todo el historial (H4): se agrupa en la app. */
        const val HISTORY_RANGE = "all"

        /** El registro que se edita o borra ya no existe (404). */
        private const val POINT_NOT_FOUND = "MET_POINT_NOT_FOUND"
        private const val POINT_NOT_FOUND_CODE = 6007
    }
}
