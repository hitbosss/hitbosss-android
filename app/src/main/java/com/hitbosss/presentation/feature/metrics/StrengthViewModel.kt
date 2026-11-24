package com.hitbosss.presentation.feature.metrics

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hitbosss.R
import com.hitbosss.core.RefreshCoordinator
import com.hitbosss.core.network.UiError
import com.hitbosss.core.network.toUiError
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.MeasureSystem
import com.hitbosss.domain.model.MetricGoal
import com.hitbosss.domain.model.RankingQuery
import com.hitbosss.domain.model.StrengthMark
import com.hitbosss.domain.model.StrengthStats
import com.hitbosss.domain.repository.AuthRepository
import com.hitbosss.domain.repository.MetricsRepository
import com.hitbosss.domain.repository.RankingRepository
import com.hitbosss.domain.repository.UserRepository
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
import java.time.ZoneId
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

data class StrengthUiState(
    val exercise: ExerciseId = DEFAULT_EXERCISE,
    val content: StrengthContent = StrengthContent.Loading,
    val refreshing: Boolean = false,
    val range: StrengthRange = StrengthRange.Week,
    /** Hoja «Elige el ejercicio» (MTS-15.2) abierta. */
    val exerciseSheet: Boolean = false,
    val info: StrengthInfo? = null,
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

    /** «+» de «Tu objetivo» (MTS-18.1), «Historial de objetivos» (MTS-19.1) y «Añadir registro» (MTS-20.1): F7.7. */
    data object AddGoal : StrengthAction
    data object ToggleGoalHistory : StrengthAction
    data object AddRecord : StrengthAction
}

sealed interface StrengthEvent {
    /** Toast de error al tirar para recargar con los datos ya a la vista (A22). */
    data class RefreshFailed(val error: UiError) : StrengthEvent
}

/**
 * Progreso › Fuerza (metrics-strength.md MTS-15.1–15.4, 16.1) sobre el API v1 de Métricas (API·P18) y el ranking v2.
 *
 * Carga el sistema de medida del usuario (`personal-info`) y, a la vez, del ejercicio elegido: la evolución
 * (`GET metrics/strength/{exercise}/evolution?range=all`: decide el vacío y alimenta la tarjeta «Evolución», que se
 * calcula en la app, H10–H11), el objetivo (`…/goal`, `200 null` = sin objetivo), los datos competitivos (`…/stats`) y la
 * posición en el ranking v2 sin filtros (`GET /v2/ranking/{sport}/{exercise}`, B33): una página de 1 con `me`; si no es
 * el #1, la fila de encima (`offset = posición − 2`; con el #2 ya llega en la primera). Si falla la evolución o el
 * sistema de medida, falla la pantalla; si falla una sección, solo ella queda en error con su «Reintentar».
 *
 * Cambiar de ejercicio corta la carga en curso y vuelve al Skeleton (MTS-15.4). Recarga al tirar, al reintentar, al
 * volver a la pestaña con datos de más de [STALE_MS] y cuando otra pantalla invalida métricas, ranking o perfil.
 * Peticiones por carga: 5 o 6 (4 o 5 al cambiar de ejercicio), dentro del límite de A21.
 */
@HiltViewModel
class StrengthViewModel @Inject constructor(
    private val metricsRepository: MetricsRepository,
    private val rankingRepository: RankingRepository,
    private val userRepository: UserRepository,
    private val authRepository: AuthRepository,
    private val refreshCoordinator: RefreshCoordinator,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private val _state = MutableStateFlow(StrengthUiState())
    val state: StateFlow<StrengthUiState> = _state.asStateFlow()

    private val _events = Channel<StrengthEvent>(Channel.BUFFERED)
    val events: Flow<StrengthEvent> = _events.receiveAsFlow()

    private var loadJob: Job? = null
    private var lastLoadedAt = 0L

    /** Sistema de medida de la última carga: al cambiar de ejercicio no se vuelve a pedir. */
    private var system: MeasureSystem? = null

    private val goalRetry = Retry({ it.goal }, { loaded, section -> loaded.copy(goal = section) }) { exercise, system ->
        goalSection(exercise, system)
    }
    private val statsRetry = Retry({ it.stats }, { loaded, section -> loaded.copy(stats = section) }) { exercise, system ->
        statsSection(exercise, system)
    }
    private val rankingRetry = Retry({ it.ranking }, { loaded, section -> loaded.copy(ranking = section) }) { exercise, system ->
        rankingSection(exercise, system)
    }

    init {
        load(Reload.Full)
        viewModelScope.launch { refreshCoordinator.metrics.collect { load(Reload.Silent) } }
        viewModelScope.launch { refreshCoordinator.ranking.collect { load(Reload.Silent) } }
        viewModelScope.launch { refreshCoordinator.profile.collect { load(Reload.Silent) } }
    }

    fun onAction(action: StrengthAction) {
        when (action) {
            StrengthAction.Appear -> if (System.currentTimeMillis() - lastLoadedAt > STALE_MS) load(Reload.Silent)
            StrengthAction.Refresh -> load(Reload.Pull)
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
            // Navegación (la hace la Route) y hojas de F7.7.
            StrengthAction.OpenDetail, is StrengthAction.OpenProfile,
            StrengthAction.AddGoal, StrengthAction.ToggleGoalHistory, StrengthAction.AddRecord -> Unit
        }
    }

    private fun selectExercise(exercise: ExerciseId) {
        _state.update { it.copy(exerciseSheet = false) }
        if (exercise == _state.value.exercise || exercise.sport == null) return
        _state.update { it.copy(exercise = exercise) }
        load(Reload.Exercise)
    }

    private enum class Reload { Full, Exercise, Pull, Silent }

    private fun load(reload: Reload) {
        if (loadJob?.isActive == true) {
            if (reload == Reload.Pull || reload == Reload.Silent) return
            loadJob?.cancel()
        }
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
            val system = known ?: userRepository.getPersonalInfo(uid).fold(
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

    /** Ranking v2 sin filtros del ejercicio (B33): `me`, el total y la fila de encima. */
    private suspend fun rankingSection(exercise: ExerciseId, system: MeasureSystem): PhysicalSection<StrengthRanking> {
        val sport = exercise.sport ?: return PhysicalSection.Ready(StrengthRanking(null, 0, null))
        val query = RankingQuery(sport, exercise)
        val first = rankingRepository.getRankingPage(query, offset = 0, limit = 1, unit = system)
            .getOrElse { return PhysicalSection.Error(it.toUiError(context)) }
        val me = first.me
        val total = first.rows.total
        if (me == null || me.position <= 1) return PhysicalSection.Ready(StrengthRanking(me, total, null))
        val offset = me.position - 2
        val rival = first.rows.items.getOrNull(offset) ?: rankingRepository
            .getRankingPage(query, offset = offset, limit = 1, unit = system)
            .getOrElse { return PhysicalSection.Error(it.toUiError(context)) }
            .rows.items.firstOrNull()
        return PhysicalSection.Ready(StrengthRanking(me, total, rival))
    }

    private fun <T> Result<T>.toSection(): PhysicalSection<T> =
        fold(onSuccess = { PhysicalSection.Ready(it) }, onFailure = { PhysicalSection.Error(it.toUiError(context)) })

    /** «Reintentar» de una sección: la vuelve a pedir sola (una a la vez); la carga siguiente la cancela. */
    private inner class Retry<T>(
        private val read: (StrengthContent.Loaded) -> PhysicalSection<T>,
        private val write: (StrengthContent.Loaded, PhysicalSection<T>) -> StrengthContent.Loaded,
        private val fetch: suspend (ExerciseId, MeasureSystem) -> PhysicalSection<T>,
    ) {
        private var job: Job? = null

        fun retry() {
            val loaded = _state.value.content as? StrengthContent.Loaded ?: return
            if (read(loaded) == PhysicalSection.Loading) return
            val exercise = _state.value.exercise
            set(PhysicalSection.Loading)
            job = viewModelScope.launch {
                val section = fetch(exercise, loaded.system)
                ensureActive()
                set(section)
            }
        }

        fun cancel() {
            job?.cancel()
            job = null
        }

        private fun set(section: PhysicalSection<T>) = _state.update { state ->
            val loaded = state.content as? StrengthContent.Loaded ?: return@update state
            state.copy(content = write(loaded, section))
        }
    }

    companion object {
        const val STALE_MS = 5 * 60 * 1000L

        /** La evolución entera: la tarjeta agrupa por semana y mes de calendario en la app (H10). */
        const val EVOLUTION_RANGE = "all"
    }
}
