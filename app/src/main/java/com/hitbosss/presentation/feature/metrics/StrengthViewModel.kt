package com.hitbosss.presentation.feature.metrics

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hitbosss.R
import com.hitbosss.core.MeasureSystemStore
import com.hitbosss.core.RefreshCoordinator
import com.hitbosss.core.network.UiError
import com.hitbosss.core.network.toApiError
import com.hitbosss.core.network.toUiError
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.GoalHistoryEntry
import com.hitbosss.domain.model.LoadPart
import com.hitbosss.domain.model.LoadType
import com.hitbosss.domain.model.MeasureSystem
import com.hitbosss.domain.model.MetricGoal
import com.hitbosss.domain.model.RankingPaging
import com.hitbosss.domain.model.RankingQuery
import com.hitbosss.domain.model.StrengthMark
import com.hitbosss.domain.model.StrengthStats
import com.hitbosss.domain.model.Weight
import com.hitbosss.domain.model.WeightUnit
import com.hitbosss.domain.repository.AuthRepository
import com.hitbosss.domain.repository.MetricsRepository
import com.hitbosss.domain.repository.RankingRepository
import com.hitbosss.domain.repository.UserRepository
import com.hitbosss.presentation.feature.upload.SavedRecord
import com.hitbosss.presentation.feature.upload.UploadWeights
import com.hitbosss.presentation.feature.upload.WeightField
import com.hitbosss.presentation.feature.upload.saveRecord
import com.hitbosss.presentation.feature.upload.systemApiName
import com.hitbosss.presentation.feature.upload.weightUnit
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
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.util.Locale
import javax.inject.Inject

/** Fuerza: cargando (Skeleton, MTS-15.4), error de la carga (Empty State, B6) o cargado. */
sealed interface StrengthContent {
    data object Loading : StrengthContent
    data class Error(val error: UiError) : StrengthContent

    /**
     * Los datos del ejercicio: la evolución ([marks], registros ∪ Hits; vacía = «Sin datos de fuerza», MTS-15.3) y las
     * secciones que cargan y fallan por separado: el objetivo, los datos competitivos del servidor y el ranking v2 (top %
     * y rival, B33).
     */
    data class Loaded(
        val system: MeasureSystem,
        val marks: List<StrengthMark>,
        val goal: PhysicalSection<MetricGoal?> = PhysicalSection.Ready(null),
        val stats: PhysicalSection<StrengthStats> = PhysicalSection.Loading,
        val ranking: PhysicalSection<StrengthRanking> = PhysicalSection.Loading,
        val today: LocalDate = LocalDate.now(),
        val zone: ZoneId = ZoneId.systemDefault(),
    ) : StrengthContent {
        val isEmpty: Boolean get() = marks.isEmpty()
    }
}

/** Hoja «i» de cada módulo (MTS-16.1): las cinco explicaciones usan la misma hoja. */
enum class StrengthInfo { Improvement, Rate, Advantage, Ranking, Rival }

/**
 * «Nuevo registro» (MTS-20.1): el ejercicio (el de la pantalla al abrir; se puede cambiar), Discos y Barra como se
 * escriben (barra por defecto 20 kg / 45 lb, B39), la fecha (hoy al abrir; el selector, hasta hoy) y si se está
 * guardando. El total se recalcula con cada tecla.
 */
data class NewRecordForm(
    val exercise: ExerciseId,
    val unit: WeightUnit,
    val plates: String = "",
    val bar: String,
    val date: LocalDate,
    val datePicker: Boolean = false,
    val exercisePicker: Boolean = false,
    val saving: Boolean = false,
) {
    val platesValue: Double get() = UploadWeights.parse(plates) ?: 0.0
    val barValue: Double get() = UploadWeights.parse(bar) ?: 0.0

    /** Discos + barra; sin discos, `null` (la caja pinta «—»). */
    val total: Double? get() = UploadWeights.sum(platesValue, barValue).takeIf { platesValue > 0.0 }

    /** Tope del total, el de Subir Hit (F15.17: 500 kg / 1102 lb): el registro se puede convertir en Hit. */
    val maxTotal: Weight get() = Weight(UploadWeights.maxTotal(unit), unit)

    /** Discos + barra (redondeados como se guardarán) por encima de [maxTotal]: error en Discos y no se guarda. */
    val overMax: Boolean get() = UploadWeights.exceedsMax(platesValue, barValue, unit)

    /**
     * «Guardar registro» activo (B45): discos > 0 (como «Guardar como registro», P15), sin pasar el tope y sin otro
     * guardado en curso.
     */
    val canSave: Boolean get() = platesValue > 0.0 && !overMax && !saving
}

/** Hojas de Fuerza además de «Elige el ejercicio» y las «i». */
sealed interface StrengthSheet {
    /** «Objetivo · {ejercicio}» (MTS-18.1, sin fecha límite: B22, H5): el objetivo como se escribe. */
    data class Goal(val target: String = "", val saving: Boolean = false) : StrengthSheet {
        val targetValue: Double? get() = MetricInput.parse(target)?.takeIf { it > 0.0 }

        /** «Guardar objetivo» activo (B45): un objetivo > 0 (`MET_TARGET_INVALID`). */
        val canSave: Boolean get() = targetValue != null && !saving
    }

    data class NewRecord(val form: NewRecordForm) : StrengthSheet

    /** «Registro guardado» (MTS-20.2, la de Subir Hit). */
    data class Saved(val record: SavedRecord) : StrengthSheet

    /** «Editar registro» del recién guardado (MTS-22.1 desde 20.2): discos, barra y fecha, como en Evolución (F15.52). */
    data class Edit(val editing: StrengthRecordEditing) : StrengthSheet
}

/** Diálogo «¿Eliminar este objetivo?» (MTS-19.2) abierto para la fila [goalId]; [active] = es el objetivo en curso. */
data class StrengthGoalDeletion(val goalId: Long, val active: Boolean)

data class StrengthUiState(
    val exercise: ExerciseId = DEFAULT_EXERCISE,
    val content: StrengthContent = StrengthContent.Loading,
    val refreshing: Boolean = false,
    val range: StrengthRange = StrengthRange.Week,
    /** Hoja «Elige el ejercicio» (MTS-15.2) abierta. */
    val exerciseSheet: Boolean = false,
    val info: StrengthInfo? = null,
    /** Historial de objetivos desplegado (MTS-19.1); `null` = plegado. */
    val goalHistory: GoalHistoryState? = null,
    val sheet: StrengthSheet? = null,
    val goalDeletion: StrengthGoalDeletion? = null,
) {
    companion object {
        /** Ejercicio al entrar (P24 sin decidir): el primero de la lista, como la 3.x. */
        val DEFAULT_EXERCISE = ExerciseId.Squat
    }
}

sealed interface StrengthAction {
    /** La pestaña vuelve a verse: recarga en silencio si los datos son viejos. */
    data object Appear : StrengthAction
    data object Refresh : StrengthAction
    data object Retry : StrengthAction
    data object RetryGoal : StrengthAction
    data object RetryStats : StrengthAction
    data object RetryRanking : StrengthAction
    data object OpenExercises : StrengthAction
    data object CloseExercises : StrengthAction
    data class SelectExercise(val exercise: ExerciseId) : StrengthAction
    data class OpenInfo(val info: StrengthInfo) : StrengthAction
    data object CloseInfo : StrengthAction
    data class SelectRange(val range: StrengthRange) : StrengthAction

    /** «Más detalles»: abre la evolución del ejercicio (lo navega la Route). */
    data object OpenDetail : StrengthAction

    /** Fila del rival: abre su perfil (no dibujado; la 3.x lo hacía; lo navega la Route). */
    data class OpenProfile(val userId: String) : StrengthAction

    /** Cierra la hoja abierta ([StrengthSheet]); mientras guarda, no. */
    data object CloseSheet : StrengthAction

    /** «+» de «Tu objetivo» (MTS-18.1) y su hoja. */
    data object AddGoal : StrengthAction
    data class ChangeGoalTarget(val text: String) : StrengthAction
    data object SaveGoal : StrengthAction

    /** «Reintentar» del aviso de error al guardar un objetivo. */
    data class RetryGoalSave(val target: Double) : StrengthAction

    /** «Historial de objetivos» (MTS-19.1) y su papelera (MTS-19.2). */
    data object ToggleGoalHistory : StrengthAction
    data class AskDeleteGoal(val entry: GoalHistoryEntry) : StrengthAction
    data object DismissDeleteGoal : StrengthAction
    data object ConfirmDeleteGoal : StrengthAction
    data class RetryDeleteGoal(val deletion: StrengthGoalDeletion) : StrengthAction

    /** «Añadir registro» (MTS-20.1) y su hoja. */
    data object AddRecord : StrengthAction
    data class ChangeRecordWeight(val field: WeightField, val text: String) : StrengthAction
    data object OpenRecordExercises : StrengthAction
    data object CloseRecordExercises : StrengthAction
    data class SelectRecordExercise(val exercise: ExerciseId) : StrengthAction
    data object OpenRecordDate : StrengthAction
    data object CloseRecordDate : StrengthAction
    data class SelectRecordDate(val date: LocalDate) : StrengthAction
    data object SaveRecord : StrengthAction

    /** «Registro guardado» (MTS-20.2): «Editar», «Ver en mi progreso» y «Convertir en Hit». */
    data object EditSavedRecord : StrengthAction
    data object ViewSavedRecordProgress : StrengthAction
    data object ConvertSavedRecord : StrengthAction

    /** «Editar registro» del recién guardado: discos, barra, fecha y «Guardar cambios». */
    data class ChangeEditWeight(val field: WeightField, val text: String) : StrengthAction
    data object OpenEditDate : StrengthAction
    data object CloseEditDate : StrengthAction
    data class SelectEditDate(val date: LocalDate) : StrengthAction
    data object SaveEdit : StrengthAction
}

sealed interface StrengthEvent {
    /** Toast de error al tirar para recargar con los datos ya a la vista (A22) o al pedir el historial. */
    data class RefreshFailed(val error: UiError) : StrengthEvent

    /** Toast de error con «Reintentar» al guardar un objetivo (no dibujado: B6). */
    data class GoalSaveFailed(val error: UiError, val target: Double) : StrengthEvent

    /** Toast de error con «Reintentar» al borrar un objetivo (no dibujado: B6). */
    data class GoalDeleteFailed(val error: UiError, val deletion: StrengthGoalDeletion) : StrengthEvent

    /** Toast de error al guardar un registro (no dibujado: B6); la hoja sigue abierta con lo escrito. */
    data class RecordSaveFailed(val error: UiError) : StrengthEvent

    /** Toast de éxito «Registro actualizado» (MTS-22.1). */
    data object RecordUpdated : StrengthEvent

    /** «Convertir en Hit» (MTS-20.2, Ranking F13): Subir Hit con el ejercicio y el desglose del registro. */
    data class ConvertToHit(val record: SavedRecord) : StrengthEvent
}

/**
 * Progreso › Fuerza (metrics-strength.md MTS-15.1–15.4, 16.1) sobre el API v1 de Métricas (API·P18) y el ranking v2.
 *
 * Con el sistema de medida de la sesión ([MeasureSystemStore]; si no se sabe, `personal-info` primero) pide a la vez,
 * del ejercicio elegido: la evolución (`GET metrics/strength/{exercise}/evolution?range=all`: decide el vacío y
 * alimenta la tarjeta «Evolución», que se calcula en la app, H10–H11), el objetivo (`…/goal`, `200 null` = sin
 * objetivo), los datos competitivos (`…/stats`) y la posición en el ranking v2 sin filtros
 * (`GET /v2/ranking/{sport}/{exercise}`, B33): la misma página que la pestaña Ranking (offset 0, `limit` 50, la unidad
 * del usuario; sale de su caché si ya la tenía, F12.2) con `me` y, si no es el #1, la fila de encima (otra página de 50
 * solo si el rival no está en la primera). Si falla la evolución o el sistema de medida, falla la pantalla; si falla
 * una sección, solo ella queda en error con su «Reintentar».
 *
 * Cambiar de ejercicio corta la carga en curso y vuelve al Skeleton (MTS-15.4); volver a uno ya visto hace menos de
 * [STALE_MS] lo enseña tal como estaba, sin pedir nada (F12.2; una invalidación o tirar olvidan los vistos). Recarga al
 * tirar, al reintentar, al volver a la pestaña con datos de más de [STALE_MS] y cuando otra pantalla invalida métricas
 * o ranking (si llega con una carga en vuelo, se repite al acabar: la que va puede traer datos de antes del cambio). El
 * perfil no: Fuerza no depende del peso corporal (los HitPoints y niveles de cada HIT se guardan al publicarlo) y lo
 * que sí le afecta (HITs, sistema de medida, género) llega también por métricas o ranking (F12.1). Peticiones por
 * carga: 4 (5 si el rival está en otra página; el ranking, 0 si ya estaba en caché), dentro del límite de A21.
 *
 * Objetivo (MTS-18.x, 19.x): la hoja pide solo el objetivo (B22) y `POST …/goal` lo activa (el servidor archiva el
 * anterior); después se vuelven a pedir el objetivo (el POST no trae lo actual) y, si está desplegado, el historial. El
 * historial (`…/goal/history`) se pide al desplegarlo; su papelera, tras el diálogo, `DELETE metrics/strength/goals/{id}`
 * (`MET_GOAL_NOT_FOUND` = ya no estaba): la fila sale y, si era el activo, la tarjeta se queda sin objetivo. Fallos:
 * Toast con «Reintentar».
 *
 * Registros (MTS-20.x): «Nuevo registro» guarda con el desglose (`POST …/trainings` con `load` en la unidad del usuario,
 * API·P14; B19 para la etiqueta y el id, [saveRecord]) y abre «Registro guardado»: «Editar» (discos, barra y fecha,
 * como en Evolución: [StrengthRecordEditing], F15.52),
 * «Ver en mi progreso» (cierra y deja Fuerza en el ejercicio del registro, P20) y «Convertir en Hit» (Subir Hit con el
 * ejercicio y el desglose). Tras guardar o editar se invalidan las métricas y el Progreso del perfil
 * ([RefreshCoordinator.onTrainingsChanged]).
 */
@HiltViewModel
class StrengthViewModel @Inject constructor(
    private val metricsRepository: MetricsRepository,
    private val rankingRepository: RankingRepository,
    private val userRepository: UserRepository,
    private val authRepository: AuthRepository,
    private val refreshCoordinator: RefreshCoordinator,
    private val measureSystems: MeasureSystemStore,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private val _state = MutableStateFlow(StrengthUiState())
    val state: StateFlow<StrengthUiState> = _state.asStateFlow()

    private val _events = Channel<StrengthEvent>(Channel.BUFFERED)
    val events: Flow<StrengthEvent> = _events.receiveAsFlow()

    private var loadJob: Job? = null
    private var lastLoadedAt = 0L

    /** Llegó una invalidación con una carga en vuelo: al acabar, se recarga otra vez en silencio. */
    private var reloadPending = false

    /** Borrados de objetivos en vuelo: un «Reintentar» del mismo no manda otro. */
    private val goalDeletesInFlight = mutableSetOf<Long>()

    /** Idioma de los textos (separador decimal de los campos). */
    private val locale: Locale get() = Locale.forLanguageTag(context.getString(R.string.ds_language_tag))

    /** Sistema de medida de la última carga: al cambiar de ejercicio no se vuelve a pedir. */
    private var system: MeasureSystem? = null

    /** Ejercicio del contenido cargado a la vista (con una carga en vuelo puede no ser el elegido). */
    private var loadedExercise: ExerciseId? = null

    /** Ejercicios ya vistos, como se dejaron y desde cuándo (F12.2): volver a uno dentro de [STALE_MS] no pide nada. */
    private val seen = mutableMapOf<ExerciseId, SeenExercise>()

    private class SeenExercise(val content: StrengthContent.Loaded, val loadedAt: Long)

    private val goalRetry = sectionRetry({ it.goal }, { loaded, section -> loaded.copy(goal = section) }) { exercise, system ->
        goalSection(exercise, system)
    }
    private val statsRetry = sectionRetry({ it.stats }, { loaded, section -> loaded.copy(stats = section) }) { exercise, system ->
        statsSection(exercise, system)
    }
    private val rankingRetry = sectionRetry({ it.ranking }, { loaded, section -> loaded.copy(ranking = section) }) { exercise, system ->
        rankingSection(exercise, system)
    }

    init {
        load(Reload.Full)
        viewModelScope.launch {
            coalescedRefresh(refreshCoordinator.metrics, refreshCoordinator.ranking).collect {
                seen.clear()
                load(Reload.Silent)
            }
        }
    }

    fun onAction(action: StrengthAction) {
        when (action) {
            StrengthAction.Appear -> if (System.currentTimeMillis() - lastLoadedAt > STALE_MS) load(Reload.Silent)
            StrengthAction.Refresh -> {
                // Tirar pide lo último: ni los ejercicios vistos ni las páginas del ranking en caché.
                seen.clear()
                rankingRepository.forgetCachedPages()
                load(Reload.Pull)
            }
            StrengthAction.Retry -> load(Reload.Full)
            StrengthAction.RetryGoal -> goalRetry.retry()
            StrengthAction.RetryStats -> statsRetry.retry()
            StrengthAction.RetryRanking -> rankingRetry.retry()
            StrengthAction.OpenExercises -> _state.update { it.copy(exerciseSheet = true) }
            StrengthAction.CloseExercises -> _state.update { it.copy(exerciseSheet = false) }
            is StrengthAction.SelectExercise -> selectExercise(action.exercise)
            is StrengthAction.OpenInfo -> _state.update { it.copy(info = action.info) }
            StrengthAction.CloseInfo -> _state.update { it.copy(info = null) }
            is StrengthAction.SelectRange -> _state.update { it.copy(range = action.range) }
            // Navegación: la hace la Route.
            StrengthAction.OpenDetail, is StrengthAction.OpenProfile -> Unit
            StrengthAction.CloseSheet -> _state.update { if (it.sheet.isSaving) it else it.copy(sheet = null) }
            StrengthAction.AddGoal -> if (loadedContent != null) _state.update { it.copy(sheet = StrengthSheet.Goal()) }
            is StrengthAction.ChangeGoalTarget -> updateSheet<StrengthSheet.Goal> { sheet ->
                if (sheet.saving) sheet else sheet.copy(target = MetricInput.sanitize(action.text) ?: sheet.target)
            }
            StrengthAction.SaveGoal -> (_state.value.sheet as? StrengthSheet.Goal)?.takeIf { it.canSave }?.targetValue?.let {
                sendGoal(it, fromSheet = true)
            }
            is StrengthAction.RetryGoalSave -> sendGoal(action.target, fromSheet = false)
            StrengthAction.ToggleGoalHistory -> toggleGoalHistory()
            is StrengthAction.AskDeleteGoal -> action.entry.id?.let { id ->
                _state.update { it.copy(goalDeletion = StrengthGoalDeletion(id, active = action.entry.archivedAt == null)) }
            }
            StrengthAction.DismissDeleteGoal -> _state.update { it.copy(goalDeletion = null) }
            StrengthAction.ConfirmDeleteGoal -> _state.value.goalDeletion?.let { deletion ->
                _state.update { it.copy(goalDeletion = null) }
                deleteGoal(deletion)
            }
            is StrengthAction.RetryDeleteGoal -> deleteGoal(action.deletion)
            StrengthAction.AddRecord -> openRecord()
            is StrengthAction.ChangeRecordWeight -> UploadWeights.sanitize(action.text)?.let { clean ->
                updateForm { if (action.field == WeightField.Plates) it.copy(plates = clean) else it.copy(bar = clean) }
            }
            StrengthAction.OpenRecordExercises -> updateForm { it.copy(exercisePicker = true) }
            StrengthAction.CloseRecordExercises -> updateForm { it.copy(exercisePicker = false) }
            is StrengthAction.SelectRecordExercise -> updateForm {
                it.copy(exercise = action.exercise.takeIf { e -> e.sport != null } ?: it.exercise, exercisePicker = false)
            }
            StrengthAction.OpenRecordDate -> updateForm { it.copy(datePicker = true) }
            StrengthAction.CloseRecordDate -> updateForm { it.copy(datePicker = false) }
            is StrengthAction.SelectRecordDate -> updateForm { it.copy(date = action.date, datePicker = false) }
            StrengthAction.SaveRecord -> saveRecord()
            StrengthAction.EditSavedRecord -> openSavedEdit()
            StrengthAction.ViewSavedRecordProgress -> (_state.value.sheet as? StrengthSheet.Saved)?.let { saved ->
                _state.update { it.copy(sheet = null) }
                selectExercise(saved.record.exercise)
            }
            StrengthAction.ConvertSavedRecord -> (_state.value.sheet as? StrengthSheet.Saved)?.let { saved ->
                _state.update { it.copy(sheet = null) }
                _events.trySend(StrengthEvent.ConvertToHit(saved.record))
            }
            is StrengthAction.ChangeEditWeight -> UploadWeights.sanitize(action.text)?.let { clean ->
                updateEdit { if (action.field == WeightField.Plates) it.copy(plates = clean) else it.copy(bar = clean) }
            }
            StrengthAction.OpenEditDate -> updateEdit { it.copy(datePicker = true) }
            StrengthAction.CloseEditDate -> updateEdit { it.copy(datePicker = false) }
            is StrengthAction.SelectEditDate -> updateEdit { it.copy(date = action.date, datePicker = false) }
            StrengthAction.SaveEdit -> saveSavedEdit()
        }
    }

    private val loadedContent: StrengthContent.Loaded? get() = _state.value.content as? StrengthContent.Loaded

    private val StrengthSheet?.isSaving: Boolean
        get() = when (this) {
            is StrengthSheet.Goal -> saving
            is StrengthSheet.NewRecord -> form.saving
            is StrengthSheet.Edit -> editing.form.saving
            is StrengthSheet.Saved, null -> false
        }

    private inline fun <reified T : StrengthSheet> updateSheet(crossinline change: (T) -> StrengthSheet) = _state.update { state ->
        val sheet = state.sheet as? T ?: return@update state
        state.copy(sheet = change(sheet))
    }

    private fun selectExercise(exercise: ExerciseId) {
        _state.update { it.copy(exerciseSheet = false) }
        val previous = _state.value.exercise
        if (exercise == previous || exercise.sport == null) return
        val shown = loadedContent
        if (shown != null && loadedExercise == previous && loadJob?.isActive != true) {
            seen[previous] = SeenExercise(shown, lastLoadedAt)
        }
        _state.update { it.copy(exercise = exercise, goalHistory = null, goalDeletion = null) }
        val again = seen[exercise]?.takeIf { System.currentTimeMillis() - it.loadedAt <= STALE_MS }
        if (again == null) {
            load(Reload.Exercise)
            return
        }
        loadJob?.cancel()
        reloadPending = false
        goalRetry.cancel()
        statsRetry.cancel()
        rankingRetry.cancel()
        lastLoadedAt = again.loadedAt
        loadedExercise = exercise
        _state.update { it.copy(content = again.content, refreshing = false) }
    }

    private enum class Reload { Full, Exercise, Pull, Silent }

    private fun load(reload: Reload) {
        if (loadJob?.isActive == true) {
            if (reload == Reload.Silent) reloadPending = true
            if (reload == Reload.Pull || reload == Reload.Silent) return
            loadJob?.cancel()
        }
        reloadPending = false
        goalRetry.cancel()
        statsRetry.cancel()
        rankingRetry.cancel()
        val uid = authRepository.currentUser()?.uid
        if (uid == null) {
            val error = UiError(context.getString(R.string.common_unexpected_error), context.getString(R.string.err_no_session))
            _state.update { it.copy(content = StrengthContent.Error(error), refreshing = false) }
            return
        }
        lastLoadedAt = System.currentTimeMillis()
        when (reload) {
            Reload.Full, Reload.Exercise -> _state.update { it.copy(content = StrengthContent.Loading, refreshing = false) }
            Reload.Pull -> _state.update { it.copy(refreshing = true) }
            Reload.Silent -> Unit
        }
        val exercise = _state.value.exercise
        val knownSystem = system.takeIf { reload == Reload.Exercise }
        loadJob = viewModelScope.launch {
            val result = fetch(uid, exercise, knownSystem)
            ensureActive()
            result.onSuccess { loaded ->
                system = loaded.system
                loadedExercise = exercise
                _state.update {
                    val old = it.content as? StrengthContent.Loaded
                    val keep = reload == Reload.Pull || reload == Reload.Silent
                    it.copy(
                        content = if (keep && old != null) {
                            loaded.copy(
                                goal = loaded.goal.orPrevious(old.goal),
                                stats = loaded.stats.orPrevious(old.stats),
                                ranking = loaded.ranking.orPrevious(old.ranking),
                            )
                        } else {
                            loaded
                        },
                        refreshing = false,
                    )
                }
            }.onFailure { failure ->
                val error = failure.toUiError(context)
                val shown = _state.value.content is StrengthContent.Loaded
                val keep = shown && (reload == Reload.Pull || reload == Reload.Silent)
                _state.update {
                    if (keep) it.copy(refreshing = false) else it.copy(content = StrengthContent.Error(error), refreshing = false)
                }
                // Con datos a la vista solo se avisa si lo pidió el usuario (tirar); el refresco silencioso calla.
                if (keep && reload == Reload.Pull) _events.trySend(StrengthEvent.RefreshFailed(error))
            }
            if (reloadPending) {
                reloadPending = false
                loadJob = null
                load(Reload.Silent)
            }
        }
    }

    /** Una recarga en segundo plano que falla con la sección ya a la vista la conserva. */
    private fun <T> PhysicalSection<T>.orPrevious(previous: PhysicalSection<T>): PhysicalSection<T> =
        if (this !is PhysicalSection.Ready && previous is PhysicalSection.Ready) previous else this

    /**
     * El sistema de medida (si no se conoce) y, con él, a la vez la evolución y las tres secciones. Si fallan
     * `personal-info` o la evolución, falla la carga.
     */
    private suspend fun fetch(uid: String, exercise: ExerciseId, known: MeasureSystem?): Result<StrengthContent.Loaded> =
        coroutineScope {
            val system = known ?: measureSystems.current ?: userRepository.getPersonalInfo(uid).fold(
                onSuccess = { MeasureSystem.fromApi(it.measurementSystem) ?: MeasureSystem.Metric },
                onFailure = { return@coroutineScope Result.failure(it) },
            )
            val marks = async { metricsRepository.getStrengthEvolution(exercise.apiName, EVOLUTION_RANGE, system.apiName) }
            val goal = async { goalSection(exercise, system) }
            val stats = async { statsSection(exercise, system) }
            val ranking = async { rankingSection(exercise, system) }
            val evolution = marks.await().getOrElse { return@coroutineScope Result.failure(it) }
            Result.success(StrengthContent.Loaded(system, evolution, goal.await(), stats.await(), ranking.await()))
        }

    private suspend fun goalSection(exercise: ExerciseId, system: MeasureSystem): PhysicalSection<MetricGoal?> =
        metricsRepository.getStrengthGoal(exercise.apiName, system.apiName).toSection()

    private suspend fun statsSection(exercise: ExerciseId, system: MeasureSystem): PhysicalSection<StrengthStats> =
        metricsRepository.getStrengthStats(exercise.apiName, system.apiName).toSection()

    /**
     * Ranking v2 sin filtros del ejercicio (B33): `me`, el total y la fila de encima, de las mismas páginas que pide la
     * pestaña Ranking (`limit` 50): con la caché del repositorio, si Ranking ya las tenía no sale ninguna petición.
     */
    private suspend fun rankingSection(exercise: ExerciseId, system: MeasureSystem): PhysicalSection<StrengthRanking> {
        val sport = exercise.sport ?: return PhysicalSection.Ready(StrengthRanking(null, 0, null))
        val query = RankingQuery(sport, exercise)
        val first = rankingRepository.getRankingPage(query, offset = 0, limit = RankingPaging.LIMIT, unit = system)
            .getOrElse { return PhysicalSection.Error(it.toUiError(context)) }
        val me = first.me
        val total = first.rows.total
        if (me == null || me.position <= 1) return PhysicalSection.Ready(StrengthRanking(me, total, null))
        // El rival es el puesto de encima (posición − 1), en la fila posición − 2 del ranking.
        val rivalIndex = me.position - 2
        val pageOffset = RankingPaging.pageOffsetOf(me.position - 1)
        val page = if (pageOffset == 0) {
            first
        } else {
            rankingRepository.getRankingPage(query, offset = pageOffset, limit = RankingPaging.LIMIT, unit = system)
                .getOrElse { return PhysicalSection.Error(it.toUiError(context)) }
        }
        return PhysicalSection.Ready(StrengthRanking(me, total, page.rows.items.getOrNull(rivalIndex - pageOffset)))
    }

    private fun <T> Result<T>.toSection(): PhysicalSection<T> =
        fold(onSuccess = { PhysicalSection.Ready(it) }, onFailure = { PhysicalSection.Error(it.toUiError(context)) })

    // Objetivo

    /**
     * Manda el objetivo [target] (unidad del usuario). Bien: se cierra la hoja y se vuelven a pedir el objetivo y, si
     * está desplegado, el historial (MTS-18.2). Mal: se cierra la hoja y sale el aviso con «Reintentar».
     */
    private fun sendGoal(target: Double, fromSheet: Boolean) {
        val loaded = loadedContent ?: return
        val exercise = _state.value.exercise
        if (fromSheet) updateSheet<StrengthSheet.Goal> { it.copy(saving = true) }
        viewModelScope.launch {
            val result = metricsRepository.createStrengthGoal(exercise.apiName, target, loaded.system.apiName)
            if (fromSheet) _state.update { if (it.sheet is StrengthSheet.Goal) it.copy(sheet = null) else it }
            if (_state.value.exercise != exercise) return@launch
            result.onSuccess { refreshGoal() }
                .onFailure { _events.trySend(StrengthEvent.GoalSaveFailed(it.toUiError(context), target)) }
        }
    }

    /** Vuelve a pedir el objetivo (si falla, se queda el que se ve) y, si está desplegado, el historial. */
    private fun refreshGoal() {
        val loaded = loadedContent ?: return
        val exercise = _state.value.exercise
        goalRetry.cancel()
        viewModelScope.launch {
            val section = goalSection(exercise, loaded.system)
            if (section !is PhysicalSection.Ready || _state.value.exercise != exercise) return@launch
            _state.update { state ->
                val content = state.content as? StrengthContent.Loaded ?: return@update state
                state.copy(content = content.copy(goal = section))
            }
        }
        if (_state.value.goalHistory != null) fetchGoalHistory()
    }

    private fun toggleGoalHistory() {
        if (loadedContent == null) return
        if (_state.value.goalHistory != null) {
            _state.update { it.copy(goalHistory = null) }
        } else {
            _state.update { it.copy(goalHistory = GoalHistoryState.Loading) }
            fetchGoalHistory()
        }
    }

    /** Pide el historial si sigue desplegado; si falla estando cargando, se pliega y sale el aviso. */
    private fun fetchGoalHistory() {
        val system = loadedContent?.system ?: return
        val exercise = _state.value.exercise
        viewModelScope.launch {
            val result = metricsRepository.getStrengthGoalHistory(exercise.apiName, system.apiName)
            if (_state.value.exercise != exercise) return@launch
            result.onSuccess { entries ->
                _state.update { if (it.goalHistory != null) it.copy(goalHistory = GoalHistoryState.Loaded(entries)) else it }
            }.onFailure { failure ->
                _state.update { if (it.goalHistory == GoalHistoryState.Loading) it.copy(goalHistory = null) else it }
                _events.trySend(StrengthEvent.RefreshFailed(failure.toUiError(context)))
            }
        }
    }

    /**
     * `DELETE metrics/strength/goals/{id}`. Bien (o `MET_GOAL_NOT_FOUND`: ya no estaba): la fila sale del historial
     * (MTS-19.2) y, si era el activo, la tarjeta se queda sin objetivo; después se vuelven a pedir objetivo e historial.
     * Mal: todo sigue igual y sale el aviso con «Reintentar».
     */
    private fun deleteGoal(deletion: StrengthGoalDeletion) {
        if (deletion.goalId in goalDeletesInFlight) return
        goalDeletesInFlight += deletion.goalId
        viewModelScope.launch {
            val result = metricsRepository.deleteStrengthGoal(deletion.goalId)
            val apiError = result.exceptionOrNull()?.toApiError()
            val gone = apiError?.errorCode == GOAL_NOT_FOUND || apiError?.code == GOAL_NOT_FOUND_CODE
            if (result.isSuccess || gone) {
                _state.update { state ->
                    val history = (state.goalHistory as? GoalHistoryState.Loaded)
                        ?.let { h -> h.copy(entries = h.entries.filterNot { it.id == deletion.goalId }) } ?: state.goalHistory
                    val content = (state.content as? StrengthContent.Loaded)
                        ?.let { if (deletion.active) it.copy(goal = PhysicalSection.Ready(null)) else it } ?: state.content
                    state.copy(goalHistory = history, content = content)
                }
                refreshGoal()
            } else {
                _events.trySend(StrengthEvent.GoalDeleteFailed(result.exceptionOrNull()!!.toUiError(context, apiError), deletion))
            }
        }.invokeOnCompletion { goalDeletesInFlight -= deletion.goalId }
    }

    // Registros

    /** La hoja se abre con el ejercicio de la pantalla, la barra por defecto de la unidad del usuario y la fecha de hoy. */
    private fun openRecord() {
        val loaded = loadedContent ?: return
        val unit = loaded.system.weightUnit
        val form = NewRecordForm(
            exercise = _state.value.exercise,
            unit = unit,
            bar = UploadWeights.format(UploadWeights.defaultBar(unit), locale),
            date = LocalDate.now(),
        )
        _state.update { it.copy(sheet = StrengthSheet.NewRecord(form)) }
    }

    private fun updateForm(change: (NewRecordForm) -> NewRecordForm) = updateSheet<StrengthSheet.NewRecord> { sheet ->
        if (sheet.form.saving) sheet else sheet.copy(form = change(sheet.form))
    }

    /**
     * «Guardar registro» (MTS-20.1): redondea discos y barra como Subir Hit, guarda con el desglose en la fecha elegida
     * (a la hora de ahora) y abre «Registro guardado»; se invalidan las métricas. Mal: la hoja sigue y sale el aviso.
     */
    private fun saveRecord() {
        val sheet = _state.value.sheet as? StrengthSheet.NewRecord ?: return
        val raw = sheet.form
        if (!raw.canSave) return
        val form = raw.copy(
            plates = UploadWeights.format(UploadWeights.round(raw.platesValue, raw.unit), locale),
            bar = UploadWeights.format(UploadWeights.round(raw.barValue, raw.unit), locale),
            saving = true,
        )
        if (form.platesValue <= 0.0) return
        _state.update { it.copy(sheet = StrengthSheet.NewRecord(form)) }
        val load = listOf(
            LoadPart(LoadType.Bar, Weight(form.barValue, form.unit)),
            LoadPart(LoadType.Plates, Weight(form.platesValue, form.unit)),
        )
        val total = Weight(UploadWeights.sum(form.platesValue, form.barValue), form.unit)
        val zone = ZoneId.systemDefault()
        val performedAt = form.date.atTime(LocalTime.now(zone)).atZone(zone).toEpochSecond()
        viewModelScope.launch {
            metricsRepository.saveRecord(form.exercise, load, total, performedAt)
                .onSuccess { record ->
                    _state.update { it.copy(sheet = StrengthSheet.Saved(record)) }
                    refreshCoordinator.onTrainingsChanged()
                }
                .onFailure { failure ->
                    updateSheet<StrengthSheet.NewRecord> { it.copy(form = it.form.copy(saving = false)) }
                    _events.trySend(StrengthEvent.RecordSaveFailed(failure.toUiError(context)))
                }
        }
    }

    /** «Editar» de «Registro guardado»: los discos, la barra y la fecha del registro (sin id no hay «Editar», B19). */
    private fun openSavedEdit() {
        val record = (_state.value.sheet as? StrengthSheet.Saved)?.record ?: return
        val editing = StrengthRecordEditing.open(record, locale) ?: return
        _state.update { it.copy(sheet = StrengthSheet.Edit(editing)) }
    }

    /** Cambia el formulario de «Editar registro» (no mientras guarda) y quita el error del intento anterior. */
    private fun updateEdit(change: (NewRecordForm) -> NewRecordForm) = updateSheet<StrengthSheet.Edit> { sheet ->
        val editing = sheet.editing
        if (editing.form.saving) sheet else StrengthSheet.Edit(editing.copy(form = change(editing.form), error = null))
    }

    /**
     * «Guardar cambios» (como en Subir Hit y en Evolución, [StrengthRecordEditing.update]): sin cambios se cierra sin
     * llamar al API; bien → cierra y Toast; mal → el error en la hoja.
     */
    private fun saveSavedEdit() {
        val editing = (_state.value.sheet as? StrengthSheet.Edit)?.editing ?: return
        if (!editing.canSave) return
        val update = editing.update()
        if (update == null) {
            _state.update { it.copy(sheet = null) }
            return
        }
        _state.update { it.copy(sheet = StrengthSheet.Edit(editing.copy(form = editing.form.copy(saving = true), error = null))) }
        viewModelScope.launch {
            val result = metricsRepository.updateTraining(
                update.trainingId,
                update.weight,
                editing.form.unit.systemApiName,
                update.performedAt,
                update.load,
            )
            result.onSuccess {
                _state.update { if (it.sheet is StrengthSheet.Edit) it.copy(sheet = null) else it }
                _events.trySend(StrengthEvent.RecordUpdated)
                refreshCoordinator.onTrainingsChanged()
            }.onFailure { failure ->
                val message = failure.toUiError(context).message
                updateSheet<StrengthSheet.Edit> {
                    StrengthSheet.Edit(it.editing.copy(form = it.editing.form.copy(saving = false), error = message))
                }
            }
        }
    }

    /** Un [SectionRetry] sobre el contenido cargado de Fuerza (pide el ejercicio que se ve al pulsar). */
    private fun <T> sectionRetry(
        read: (StrengthContent.Loaded) -> PhysicalSection<T>,
        write: (StrengthContent.Loaded, PhysicalSection<T>) -> StrengthContent.Loaded,
        fetch: suspend (ExerciseId, MeasureSystem) -> PhysicalSection<T>,
    ) = SectionRetry(
        scope = viewModelScope,
        current = { _state.value.content as? StrengthContent.Loaded },
        update = { change ->
            _state.update { state ->
                val loaded = state.content as? StrengthContent.Loaded ?: return@update state
                state.copy(content = change(loaded))
            }
        },
        read = read,
        write = write,
        request = { loaded ->
            val exercise = _state.value.exercise
            suspend { fetch(exercise, loaded.system) }
        },
    )

    companion object {
        const val STALE_MS = 5 * 60 * 1000L

        /** La evolución entera: la tarjeta agrupa por semana y mes de calendario en la app (H10). */
        const val EVOLUTION_RANGE = "all"

        /** El objetivo que se borra ya no existe (404). */
        private const val GOAL_NOT_FOUND = "MET_GOAL_NOT_FOUND"
        private const val GOAL_NOT_FOUND_CODE = 6011
    }
}
