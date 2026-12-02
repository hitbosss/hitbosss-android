package com.hitbosss.presentation.feature.metrics

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hitbosss.R
import com.hitbosss.core.RefreshCoordinator
import com.hitbosss.core.network.ApiError
import com.hitbosss.core.network.UiError
import com.hitbosss.core.network.toApiError
import com.hitbosss.core.network.toUiError
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.LoadPart
import com.hitbosss.domain.model.LoadType
import com.hitbosss.domain.model.MeasureSystem
import com.hitbosss.domain.model.StrengthMark
import com.hitbosss.domain.model.Weight
import com.hitbosss.domain.model.WeightUnit
import com.hitbosss.domain.repository.AuthRepository
import com.hitbosss.domain.repository.MetricsRepository
import com.hitbosss.domain.repository.UserRepository
import com.hitbosss.presentation.feature.upload.SavedRecord
import com.hitbosss.presentation.feature.upload.UploadWeights
import com.hitbosss.presentation.feature.upload.WeightField
import com.hitbosss.presentation.feature.upload.sumOf
import com.hitbosss.presentation.feature.upload.weightUnit
import com.hitbosss.presentation.navigation.Routes
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import javax.inject.Inject
import kotlin.math.abs

/** Detalle de Fuerza: cargando (Skeleton), error de la carga (Empty State) o cargado. */
sealed interface StrengthDetailContent {
    data object Loading : StrengthDetailContent
    data class Error(val error: UiError) : StrengthDetailContent

    /**
     * Todas las marcas del ejercicio ([marks], registros y Hits), el objetivo activo ([goal], `null` = sin línea) y lo
     * que se pinta del período elegido ([summary]); [canGoBack] = hay marcas antes del período; [canGoForward] = el
     * período ya ha terminado (no se va al futuro).
     */
    data class Loaded(
        val system: MeasureSystem,
        val marks: List<StrengthMark>,
        val goal: Double?,
        val summary: StrengthEvolutionSummary,
        val canGoBack: Boolean,
        val canGoForward: Boolean,
    ) : StrengthDetailContent
}

/**
 * Hoja «Editar registro» con discos y barra (F15.48 y F15.52): la de la lista de registros (MTS-22.1/22.3) y la del
 * registro recién guardado (Subir Hit UPL-12.1 y Progreso › Fuerza MTS-20.2 → 22.1). Es el formulario de «Nuevo
 * registro» ([NewRecordForm]: discos, barra y fecha) del registro [trainingId] (fecha [performedAt], segundos Unix) con
 * su desglose ([original], el que se precargó como [initialPlates] y [initialBar]); el ejercicio no se cambia (B20, el
 * API lo ignora). [error] = el del último guardado fallido, si quien la usa lo pinta en la hoja.
 *
 * Solo se redondea (como en Subir Hit) el campo que el usuario cambió; el que sigue como se precargó manda el valor
 * original: cambiar solo la fecha no cambia los pesos. Se guarda con total > 0 y discos ≥ 0 (un registro solo de barra
 * vale), sin pasar el tope del Hit.
 */
data class StrengthRecordEditing(
    val trainingId: Long,
    val performedAt: Long,
    val form: NewRecordForm,
    val original: RecordBreakdown,
    val initialPlates: String,
    val initialBar: String,
    val error: String? = null,
) {
    private val platesEdited: Boolean get() = form.plates != initialPlates
    private val barEdited: Boolean get() = form.bar != initialBar

    /** Discos que se mandan. */
    val plates: Double get() = if (platesEdited) UploadWeights.round(form.platesValue, form.unit) else original.plates

    /** Barra que se manda. */
    val bar: Double get() = if (barEdited) UploadWeights.round(form.barValue, form.unit) else original.bar

    /** Total que se manda (discos + barra); `null` si no es > 0. */
    val total: Double? get() = UploadWeights.sum(plates, bar).takeIf { it > 0.0 }

    /** Total de la caja mientras se escribe (sin redondear lo escrito); «—» sin total. */
    val shownTotal: Double?
        get() = UploadWeights.sum(
            if (platesEdited) form.platesValue else original.plates,
            if (barEdited) form.barValue else original.bar,
        ).takeIf { it > 0.0 }

    val overMax: Boolean get() = (total ?: 0.0) > UploadWeights.maxTotal(form.unit)

    /** «Guardar cambios» activo: total > 0, sin pasar el tope y sin otro guardado en curso. */
    val canSave: Boolean get() = total != null && !overMax && !form.saving

    /**
     * El `PATCH` de «Guardar cambios»: discos y barra (redondeado solo lo que se cambió), total = su suma, `load` y, si
     * cambió el día, ese día a la misma hora del registro. `null` si no se puede guardar ([canSave]) o si no cambia nada
     * (mismo desglose y mismo día: la hoja se cierra sin llamar al API).
     */
    fun update(zone: ZoneId = ZoneId.systemDefault()): StrengthRecordUpdate? {
        if (!canSave) return null
        val total = total ?: return null
        val at = Instant.ofEpochSecond(performedAt).atZone(zone)
        val newAt = form.date.takeIf { it != at.toLocalDate() }?.atTime(at.toLocalTime())?.atZone(zone)?.toEpochSecond()
        if (plates == original.plates && bar == original.bar && newAt == null) return null
        val load = listOf(LoadPart(LoadType.Bar, Weight(bar, form.unit)), LoadPart(LoadType.Plates, Weight(plates, form.unit)))
        return StrengthRecordUpdate(trainingId, total, newAt, load)
    }

    companion object {
        /**
         * La hoja para el registro [trainingId] de la fecha [performedAt] (segundos Unix, su día en [zone]) con su
         * desglose [breakdown] (en [unit]).
         */
        fun open(
            trainingId: Long,
            performedAt: Long,
            breakdown: RecordBreakdown,
            exercise: ExerciseId,
            unit: WeightUnit,
            locale: Locale,
            date: LocalDate = Instant.ofEpochSecond(performedAt).atZone(ZoneId.systemDefault()).toLocalDate(),
        ): StrengthRecordEditing {
            val plates = UploadWeights.format(breakdown.plates, locale)
            val bar = UploadWeights.format(breakdown.bar, locale)
            val form = NewRecordForm(exercise = exercise, unit = unit, plates = plates, bar = bar, date = date)
            return StrengthRecordEditing(trainingId, performedAt, form, breakdown, plates, bar)
        }

        /** La hoja para una fila de la lista de registros (con id) con su desglose [breakdown] y su día. */
        fun open(record: StrengthRecord, breakdown: RecordBreakdown, exercise: ExerciseId, unit: WeightUnit, locale: Locale):
            StrengthRecordEditing =
            open(requireNotNull(record.mark.trainingId), record.mark.performedAt, breakdown, exercise, unit, locale, record.date)

        /** La hoja para el registro recién guardado (Subir Hit y Progreso › Fuerza); `null` sin id (B19: sin «Editar»). */
        fun open(record: SavedRecord, locale: Locale): StrengthRecordEditing? {
            val trainingId = record.trainingId ?: return null
            val breakdown = RecordBreakdown(plates = record.plates.value, bar = record.bar.value)
            return open(trainingId, record.performedAt, breakdown, record.exercise, record.total.unit, locale)
        }
    }
}

/**
 * Un `PATCH metrics/strength/trainings/{id}`: el total ([weight], en la unidad del usuario), su desglose ([load], misma
 * unidad; el API lo guarda y manda sobre el total) y, si cambió el día, la fecha nueva ([performedAt], segundos Unix).
 */
data class StrengthRecordUpdate(
    val trainingId: Long,
    val weight: Double,
    val performedAt: Long?,
    val load: List<LoadPart>? = null,
)

/** Discos y barra de un registro, en su unidad. */
data class RecordBreakdown(val plates: Double, val bar: Double)

/**
 * Desglose de [StrengthMark.load] (discos y barra); `null` si no se conoce: sin `load`, vacío o con partes que no suman
 * el total (más allá del redondeo de libras, A19). La hoja «Registro» enseña entonces solo el total y «Editar» vuelve a
 * pedir la lista de registros.
 */
val StrengthMark.knownBreakdown: RecordBreakdown?
    get() {
        val parts = load?.takeIf { it.isNotEmpty() } ?: return null
        val breakdown = RecordBreakdown(plates = parts.sumOf(LoadType.Plates), bar = parts.sumOf(LoadType.Bar))
        return breakdown.takeIf { abs(UploadWeights.sum(it.plates, it.bar) - weightKg) < LOAD_TOLERANCE }
    }

/** Diferencia admitida entre la suma del desglose y el total (el API convierte cada parte a libras con 2 decimales). */
private const val LOAD_TOLERANCE = 0.05

data class StrengthEvolutionUiState(
    val exercise: ExerciseId,
    val range: EvolutionRange,
    val period: EvolutionPeriod,
    val content: StrengthDetailContent = StrengthDetailContent.Loading,
    /** Fila (por [StrengthRecord.key]) con el menú ⋯ abierto (MTS-21.1). */
    val menu: String? = null,
    /** Hoja «Registro» (MTS-21.2) abierta para esa fila. */
    val viewing: StrengthRecord? = null,
    val editing: StrengthRecordEditing? = null,
    /** Diálogo «¿Eliminar este registro?» (MTS-23.1) abierto para esa fila. */
    val deletion: StrengthRecord? = null,
)

sealed interface StrengthEvolutionAction {
    data object Back : StrengthEvolutionAction
    data object Retry : StrengthEvolutionAction

    /** «Semana | Mes | 6 meses | Año»: el período de ese rango que contiene hoy. */
    data class SelectRange(val range: EvolutionRange) : StrengthEvolutionAction
    data object PreviousPeriod : StrengthEvolutionAction
    data object NextPeriod : StrengthEvolutionAction

    data class OpenMenu(val key: String) : StrengthEvolutionAction
    data object CloseMenu : StrengthEvolutionAction

    /** «Ver registro» (MTS-21.2). */
    data class ViewRecord(val key: String) : StrengthEvolutionAction
    data object CloseView : StrengthEvolutionAction

    /** «Editar» (MTS-22.1): solo en registros (un Hit no se edita aquí). */
    data class EditRecord(val key: String) : StrengthEvolutionAction
    data class ChangeEditWeight(val field: WeightField, val text: String) : StrengthEvolutionAction
    data object OpenEditDate : StrengthEvolutionAction
    data object CloseEditDate : StrengthEvolutionAction
    data class SelectEditDate(val date: LocalDate) : StrengthEvolutionAction
    data object SaveEdit : StrengthEvolutionAction
    data object CloseEdit : StrengthEvolutionAction

    /** «Reintentar» del aviso de error al editar. */
    data class RetryEdit(val update: StrengthRecordUpdate) : StrengthEvolutionAction

    /** «Eliminar» (MTS-23.1): solo en registros. */
    data class AskDelete(val key: String) : StrengthEvolutionAction
    data object DismissDelete : StrengthEvolutionAction
    data object ConfirmDelete : StrengthEvolutionAction

    /** «Reintentar» del aviso de error al borrar. */
    data class RetryDelete(val trainingId: Long) : StrengthEvolutionAction
}

sealed interface StrengthEvolutionEvent {
    /** Toast de éxito «Registro actualizado» (MTS-22.1). */
    data object RecordUpdated : StrengthEvolutionEvent

    /** Toast de éxito «Registro eliminado» (MTS-23.1). */
    data object RecordDeleted : StrengthEvolutionEvent

    /** Toast de error al editar (no dibujado, B6); con «Reintentar» si [update] se puede repetir. */
    data class UpdateFailed(val error: UiError, val update: StrengthRecordUpdate?) : StrengthEvolutionEvent

    /** «Editar» de un registro cuyo desglose no se pudo leer (ni al volver a pedirlo): Toast de error, sin hoja. */
    data class EditUnavailable(val error: UiError) : StrengthEvolutionEvent

    /** Toast de error con «Reintentar» al borrar (no dibujado, B6). */
    data class DeleteFailed(val error: UiError, val trainingId: Long) : StrengthEvolutionEvent
}

/**
 * «Evolución · {ejercicio}» (metrics-strength.md MTS-17.1, 21.x–23.1) sobre el API v1 de Métricas (API·P18). Con el
 * sistema de medida del usuario (`personal-info`) pide a la vez toda la evolución del ejercicio
 * (`evolution?range=all`, H10: los períodos de calendario se agrupan en la app con [StrengthEvolution]), su objetivo
 * (`…/goal`; si falla, sin línea) y sus registros (`…/trainings?range=all`: el desglose de cada uno, que la evolución
 * no trae; si falla, sin desglose). Abre en Mes con el período de hoy. Recarga en silencio cuando otra pantalla
 * invalida las métricas.
 *
 * Cada fila lleva su ⋯ (MTS-21.1): «Ver registro» (discos, barra y total; sin desglose conocido, solo el total) y, en
 * los registros, «Editar» (discos, barra y fecha, MTS-22.3: `PATCH …/trainings/{id}` con `weight` y `load`, para que el
 * API no vuelva al desglose por defecto; sin desglose conocido se vuelve a pedir y, si no llega, Toast de error) y
 * «Eliminar» (diálogo y `DELETE
 * …/trainings/{id}`; `MET_TRAINING_NOT_FOUND` = ya no estaba: borrado). En un Hit solo «Ver registro»: sus kilos
 * cuentan en el ranking y no se cambian desde aquí (P18). Bien: la fila cambia o sale al momento, Toast de éxito y se
 * invalidan las métricas (recarga este detalle y Fuerza). Mal: Toast con «Reintentar».
 */
@HiltViewModel
class StrengthEvolutionViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val metricsRepository: MetricsRepository,
    private val userRepository: UserRepository,
    private val authRepository: AuthRepository,
    private val refreshCoordinator: RefreshCoordinator,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private val exercise: ExerciseId = ExerciseId.fromApi(savedStateHandle.get<String>(Routes.StrengthEvolution.EXERCISE))
        ?.takeIf { it.sport != null } ?: StrengthUiState.DEFAULT_EXERCISE

    private val zone: ZoneId = ZoneId.systemDefault()
    private val today: LocalDate get() = LocalDate.now(zone)

    private val _state = MutableStateFlow(
        StrengthEvolutionUiState(exercise, DEFAULT_RANGE, EvolutionPeriod.containing(DEFAULT_RANGE, today)),
    )
    val state: StateFlow<StrengthEvolutionUiState> = _state.asStateFlow()

    private val _events = Channel<StrengthEvolutionEvent>(Channel.BUFFERED)
    val events: Flow<StrengthEvolutionEvent> = _events.receiveAsFlow()

    private var loadJob: Job? = null

    /** Ediciones y borrados en vuelo (por id del registro): un «Reintentar» del mismo no manda otro. */
    private val inFlight = mutableSetOf<Long>()

    /** Registros cuyo desglose se está volviendo a pedir para «Editar». */
    private val loadsInFlight = mutableSetOf<Long>()

    /** Idioma de los textos (separador decimal del campo). */
    private val locale: Locale get() = Locale.forLanguageTag(context.getString(R.string.ds_language_tag))

    init {
        load(silent = false)
        viewModelScope.launch { refreshCoordinator.metrics.collect { load(silent = true) } }
    }

    fun onAction(action: StrengthEvolutionAction) {
        when (action) {
            StrengthEvolutionAction.Back -> Unit
            StrengthEvolutionAction.Retry -> load(silent = false)
            is StrengthEvolutionAction.SelectRange -> showPeriod(EvolutionPeriod.containing(action.range, today))
            StrengthEvolutionAction.PreviousPeriod ->
                loaded?.takeIf { it.canGoBack }?.let { showPeriod(_state.value.period.shift(-1)) }
            StrengthEvolutionAction.NextPeriod ->
                loaded?.takeIf { it.canGoForward }?.let { showPeriod(_state.value.period.shift(1)) }
            is StrengthEvolutionAction.OpenMenu -> if (record(action.key) != null) _state.update { it.copy(menu = action.key) }
            StrengthEvolutionAction.CloseMenu -> _state.update { it.copy(menu = null) }
            is StrengthEvolutionAction.ViewRecord -> record(action.key)?.let { record ->
                _state.update { it.copy(menu = null, viewing = record) }
            }
            StrengthEvolutionAction.CloseView -> _state.update { it.copy(viewing = null) }
            is StrengthEvolutionAction.EditRecord -> openEdit(action.key)
            is StrengthEvolutionAction.ChangeEditWeight -> UploadWeights.sanitize(action.text)?.let { clean ->
                updateEdit { if (action.field == WeightField.Plates) it.copy(plates = clean) else it.copy(bar = clean) }
            }
            StrengthEvolutionAction.OpenEditDate -> updateEdit { it.copy(datePicker = true) }
            StrengthEvolutionAction.CloseEditDate -> updateEdit { it.copy(datePicker = false) }
            is StrengthEvolutionAction.SelectEditDate -> updateEdit { it.copy(date = action.date, datePicker = false) }
            StrengthEvolutionAction.SaveEdit -> saveEdit()
            StrengthEvolutionAction.CloseEdit ->
                _state.update { if (it.editing?.form?.saving == true) it else it.copy(editing = null) }
            is StrengthEvolutionAction.RetryEdit -> sendUpdate(action.update, fromSheet = false)
            is StrengthEvolutionAction.AskDelete -> record(action.key)?.takeIf { it.mark.trainingId != null }?.let { record ->
                _state.update { it.copy(menu = null, deletion = record) }
            }
            StrengthEvolutionAction.DismissDelete -> _state.update { it.copy(deletion = null) }
            StrengthEvolutionAction.ConfirmDelete -> _state.value.deletion?.mark?.trainingId?.let { id ->
                _state.update { it.copy(deletion = null) }
                delete(id)
            }
            is StrengthEvolutionAction.RetryDelete -> delete(action.trainingId)
        }
    }

    private val loaded: StrengthDetailContent.Loaded? get() = _state.value.content as? StrengthDetailContent.Loaded

    private fun showPeriod(period: EvolutionPeriod) = _state.update { state ->
        val content = (state.content as? StrengthDetailContent.Loaded)?.let { loaded(it.system, it.marks, it.goal, period) }
        state.copy(range = period.range, period = period, content = content ?: state.content, menu = null)
    }

    private fun loaded(system: MeasureSystem, marks: List<StrengthMark>, goal: Double?, period: EvolutionPeriod) =
        StrengthDetailContent.Loaded(
            system = system,
            marks = marks,
            goal = goal,
            summary = StrengthEvolution.summary(marks, period, zone, TrendRule.strength(goal)),
            canGoBack = marks.any { Instant.ofEpochSecond(it.performedAt).atZone(zone).toLocalDate().isBefore(period.start) },
            canGoForward = period.end.isBefore(today),
        )

    /** [silent]: sin pasar por «cargando» y, si falla con datos a la vista, sin quitarlos. */
    private fun load(silent: Boolean) {
        loadJob?.cancel()
        val uid = authRepository.currentUser()?.uid
        if (uid == null) {
            val error = UiError(context.getString(R.string.common_unexpected_error), context.getString(R.string.err_no_session))
            _state.update { it.copy(content = StrengthDetailContent.Error(error)) }
            return
        }
        if (!silent) _state.update { it.copy(content = StrengthDetailContent.Loading) }
        loadJob = viewModelScope.launch {
            val result = fetch(uid)
            ensureActive()
            result.onSuccess { (system, marks, goal) ->
                _state.update { state ->
                    // El menú de una fila que ya no está se cierra.
                    val menu = state.menu?.takeIf { key -> marks.any { it.key == key } }
                    state.copy(content = loaded(system, marks, goal, state.period), menu = menu)
                }
            }.onFailure { failure ->
                if (!silent || loaded == null) {
                    _state.update { it.copy(content = StrengthDetailContent.Error(failure.toUiError(context))) }
                }
            }
        }
    }

    private data class Fetched(val system: MeasureSystem, val marks: List<StrengthMark>, val goal: Double?)

    private suspend fun fetch(uid: String): Result<Fetched> = coroutineScope {
        val info = userRepository.getPersonalInfo(uid).getOrElse { return@coroutineScope Result.failure(it) }
        val system = MeasureSystem.fromApi(info.measurementSystem) ?: MeasureSystem.Metric
        val evolution = async { metricsRepository.getStrengthEvolution(exercise.apiName, EVOLUTION_RANGE, system.apiName) }
        val goal = async { metricsRepository.getStrengthGoal(exercise.apiName, system.apiName) }
        val trainings = async { metricsRepository.getStrengthTrainings(exercise.apiName, EVOLUTION_RANGE, system.apiName) }
        val marks = evolution.await().getOrElse { return@coroutineScope Result.failure(it) }
        // El desglose de cada registro sale de la lista de registros; si falla, sin desglose (solo el total).
        val loads = trainings.await().getOrNull()
            ?.mapNotNull { training -> training.trainingId?.let { id -> training.load?.let { id to it } } }?.toMap().orEmpty()
        val withLoads = marks.map { mark -> mark.trainingId?.let(loads::get)?.let { mark.copy(load = it) } ?: mark }
        Result.success(Fetched(system, withLoads, goal.await().getOrNull()?.targetValue))
    }

    // Registros

    private fun record(key: String): StrengthRecord? = loaded?.summary?.records?.firstOrNull { it.key == key }

    /**
     * «Editar» con los discos, la barra y la fecha del registro. Sin desglose conocido (falló la lista de registros al
     * cargar), se vuelve a pedir; si sigue sin saberse, Toast de error y no se abre la hoja (no se parte del desglose
     * por defecto, que cambiaría el guardado al cambiar solo la fecha).
     */
    private fun openEdit(key: String) {
        val record = record(key) ?: return
        val trainingId = record.mark.trainingId ?: return
        val system = loaded?.system ?: return
        _state.update { it.copy(menu = null) }
        record.mark.knownBreakdown?.let { breakdown ->
            _state.update { it.copy(editing = StrengthRecordEditing.open(record, breakdown, exercise, system.weightUnit, locale)) }
            return
        }
        if (!loadsInFlight.add(trainingId)) return
        viewModelScope.launch {
            val result = metricsRepository.getStrengthTrainings(exercise.apiName, EVOLUTION_RANGE, system.apiName)
            val load = result.getOrNull()?.firstOrNull { it.trainingId == trainingId }?.load
            if (load != null) replaceMarks { marks -> marks.map { if (it.trainingId == trainingId) it.copy(load = load) else it } }
            val current = record(key)
            val breakdown = current?.mark?.knownBreakdown
            if (current == null || breakdown == null) {
                val error = result.exceptionOrNull()?.toUiError(context) ?: UiError(
                    context.getString(R.string.common_unexpected_error),
                    context.getString(R.string.common_unexpected_error_msg),
                )
                _events.trySend(StrengthEvolutionEvent.EditUnavailable(error))
                return@launch
            }
            _state.update { state ->
                if (state.editing != null || state.viewing != null || state.deletion != null) return@update state
                state.copy(editing = StrengthRecordEditing.open(current, breakdown, exercise, system.weightUnit, locale))
            }
        }.invokeOnCompletion { loadsInFlight -= trainingId }
    }

    private fun updateEdit(change: (NewRecordForm) -> NewRecordForm) = _state.update { state ->
        val editing = state.editing ?: return@update state
        if (editing.form.saving) state else state.copy(editing = editing.copy(form = change(editing.form)))
    }

    /**
     * «Guardar cambios» ([StrengthRecordEditing.update]): discos y barra (redondeado solo lo que se cambió) y total = su
     * suma. Sin cambios (mismo desglose y mismo día), la hoja se cierra sin llamar al API.
     */
    private fun saveEdit() {
        val editing = _state.value.editing ?: return
        if (!editing.canSave) return
        val update = editing.update(zone)
        if (update == null) {
            _state.update { it.copy(editing = null) }
            return
        }
        sendUpdate(update, fromSheet = true)
    }

    /**
     * `PATCH …/trainings/{id}` (desde la hoja, con su botón cargando, o desde «Reintentar»). Bien: la hoja se cierra, la
     * fila y la gráfica pintan el total nuevo, Toast «Registro actualizado» y se invalidan las métricas. Mal: la hoja se
     * cierra y sale el aviso (con «Reintentar», salvo si el registro ya no existe: entonces se recarga
     * como tras un cambio, métricas y la pestaña Progreso del perfil).
     */
    private fun sendUpdate(update: StrengthRecordUpdate, fromSheet: Boolean) {
        val system = loaded?.system ?: return
        if (update.trainingId in inFlight) return
        inFlight += update.trainingId
        if (fromSheet) _state.update { s -> s.copy(editing = s.editing?.let { it.copy(form = it.form.copy(saving = true)) }) }
        viewModelScope.launch {
            val result =
                metricsRepository.updateTraining(update.trainingId, update.weight, system.apiName, update.performedAt, update.load)
            if (fromSheet) _state.update { it.copy(editing = null) }
            result.onSuccess {
                replaceMarks { marks ->
                    marks.map { mark ->
                        if (mark.trainingId != update.trainingId) return@map mark
                        mark.copy(
                            weightKg = update.weight,
                            performedAt = update.performedAt ?: mark.performedAt,
                            load = update.load ?: mark.load,
                        )
                    }
                }
                _events.trySend(StrengthEvolutionEvent.RecordUpdated)
                refreshCoordinator.onTrainingsChanged()
            }.onFailure { failure ->
                val apiError = failure.toApiError()
                val gone = apiError.isTrainingNotFound()
                _events.trySend(StrengthEvolutionEvent.UpdateFailed(failure.toUiError(context, apiError), update.takeIf { !gone }))
                if (gone) refreshCoordinator.onTrainingsChanged()
            }
        }.invokeOnCompletion { inFlight -= update.trainingId }
    }

    /**
     * `DELETE …/trainings/{id}`. Bien (o `MET_TRAINING_NOT_FOUND`: ya no estaba): la fila sale de la lista y de la
     * gráfica, «Registros» baja, Toast «Registro eliminado» y se invalidan las métricas (el objetivo y los datos
     * competitivos de Fuerza pueden cambiar). Mal: todo sigue igual y sale el aviso con «Reintentar».
     */
    private fun delete(trainingId: Long) {
        if (trainingId in inFlight) return
        inFlight += trainingId
        viewModelScope.launch {
            val result = metricsRepository.deleteTraining(trainingId)
            val apiError = result.exceptionOrNull()?.toApiError()
            if (result.isSuccess || apiError.isTrainingNotFound()) {
                replaceMarks { marks -> marks.filterNot { it.trainingId == trainingId } }
                _events.trySend(StrengthEvolutionEvent.RecordDeleted)
                refreshCoordinator.onTrainingsChanged()
            } else {
                val error = result.exceptionOrNull()!!.toUiError(context, apiError)
                _events.trySend(StrengthEvolutionEvent.DeleteFailed(error, trainingId))
            }
        }.invokeOnCompletion { inFlight -= trainingId }
    }

    /** Cambia las marcas a la vista y recalcula el período (mejor marca, lista, gráfica, flechas). */
    private fun replaceMarks(change: (List<StrengthMark>) -> List<StrengthMark>) = _state.update { state ->
        val loaded = state.content as? StrengthDetailContent.Loaded ?: return@update state
        state.copy(content = loaded(loaded.system, change(loaded.marks), loaded.goal, state.period))
    }

    private fun ApiError?.isTrainingNotFound(): Boolean =
        this?.errorCode == TRAINING_NOT_FOUND || this?.code == TRAINING_NOT_FOUND_CODE

    companion object {
        /** El detalle abre en Mes (MTS-17.1). */
        val DEFAULT_RANGE = EvolutionRange.Month

        /** Toda la evolución (H10): se agrupa en la app. */
        const val EVOLUTION_RANGE = "all"

        /** El registro que se edita o borra ya no existe (404). */
        private const val TRAINING_NOT_FOUND = "MET_TRAINING_NOT_FOUND"
        private const val TRAINING_NOT_FOUND_CODE = 6018
    }
}
