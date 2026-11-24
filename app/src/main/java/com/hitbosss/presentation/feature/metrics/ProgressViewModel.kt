package com.hitbosss.presentation.feature.metrics

import android.content.Context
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
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale
import javax.inject.Inject

/** Sub-pestañas de Progreso (Segmented Control «Físico | Fuerza»). */
enum class ProgressTab { Physical, Strength }

/** Físico: cargando (Skeleton), error de la primera carga (Empty State) o cargado. */
sealed interface PhysicalContent {
    data object Loading : PhysicalContent
    data class Error(val error: UiError) : PhysicalContent
    data class Loaded(val data: PhysicalData) : PhysicalContent
}

/** Qué hoja de Físico está abierta, con el texto de sus campos. */
sealed interface PhysicalSheet {
    val canSave: Boolean
    val saving: Boolean

    /** «Medidas corporales» (MTF-01.2, 01.3). */
    data class Measures(
        val height: String,
        val weight: String,
        override val canSave: Boolean = true,
        override val saving: Boolean = false,
    ) : PhysicalSheet

    /** «Composición corporal» (MTF-02.2, 02.3): grasa en % (B21) y masa muscular. */
    data class Composition(
        val fat: String,
        val muscle: String,
        override val canSave: Boolean = true,
        override val saving: Boolean = false,
    ) : PhysicalSheet
}

data class ProgressUiState(
    val tab: ProgressTab = ProgressTab.Physical,
    val physical: PhysicalContent = PhysicalContent.Loading,
    val refreshing: Boolean = false,
    val sheet: PhysicalSheet? = null,
)

sealed interface ProgressAction {
    data class SelectTab(val tab: ProgressTab) : ProgressAction

    /** La pestaña vuelve a verse: recarga en silencio si los datos son viejos. */
    data object Appear : ProgressAction
    data object Refresh : ProgressAction
    data object Retry : ProgressAction
    data object OpenMeasures : ProgressAction
    data object OpenComposition : ProgressAction
    data object CloseSheet : ProgressAction
    data class ChangeHeight(val text: String) : ProgressAction
    data class ChangeWeight(val text: String) : ProgressAction
    data class ChangeFat(val text: String) : ProgressAction
    data class ChangeMuscle(val text: String) : ProgressAction
    data object Save : ProgressAction

    /** «Reintentar» del aviso de error al guardar: repite el envío de ese aviso ([ProgressEvent.SaveFailed.update]). */
    data class RetrySave(val update: BodyUpdate, val kind: PhysicalSaveKind) : ProgressAction
}

/** De qué hoja era el guardado que falló (el texto del aviso). */
enum class PhysicalSaveKind { Measures, Composition }

sealed interface ProgressEvent {
    /** Toast de error con «Reintentar» (MTF-01.6). */
    data class SaveFailed(val error: UiError, val kind: PhysicalSaveKind, val update: BodyUpdate) : ProgressEvent

    /** Toast de error al tirar para recargar con los datos ya a la vista (A22). */
    data class RefreshFailed(val error: UiError) : ProgressEvent
}

/**
 * Progreso (metrics-physical.md MTF-01.1): la sub-pestaña elegida y Físico › Estado físico (M1 Medidas corporales con el
 * IMC, M2 Composición corporal) sobre el API v1 (API·P18). Carga el sistema de medida del usuario
 * (`GET /api/users/{uid}/personal-info`) y con él su composición (`GET metrics/body-composition`); la altura y el peso
 * del perfil cubren lo que la composición no tenga. Recarga al tirar, al reintentar, al volver a la pestaña con datos de
 * más de [STALE_MS] y cuando otra pantalla invalida métricas o perfil ([RefreshCoordinator]); una recarga en curso no
 * se repite.
 *
 * Hojas de Medidas y de Composición: los campos se validan con los límites de H6 (B45: «Guardar» desactivado si no
 * valen) y solo se manda lo que cambia, con la grasa en masa (B21). Al guardar bien, se cierra la hoja, la tarjeta pinta
 * los valores nuevos y se recarga; si falla, se cierra, la tarjeta conserva lo anterior y sale el aviso con «Reintentar»
 * (MTF-01.6). Guardar peso o altura cambia también el perfil (el peso de los HitPoints): se invalida el perfil.
 *
 * Fuerza sigue siendo la de la 3.x hasta F7.6 (vive en su propio ViewModel).
 */
@HiltViewModel
class ProgressViewModel @Inject constructor(
    private val metricsRepository: MetricsRepository,
    private val userRepository: UserRepository,
    private val authRepository: AuthRepository,
    private val refreshCoordinator: RefreshCoordinator,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private val _state = MutableStateFlow(ProgressUiState())
    val state: StateFlow<ProgressUiState> = _state.asStateFlow()

    private val _events = Channel<ProgressEvent>(Channel.BUFFERED)
    val events: Flow<ProgressEvent> = _events.receiveAsFlow()

    private var loadJob: Job? = null
    private var lastLoadedAt = 0L

    /** El envío en vuelo: mientras dura, un «Reintentar» no manda otro. */
    private var saveJob: Job? = null

    /** Idioma de los textos (separador decimal de los campos). */
    private val locale: Locale get() = Locale.forLanguageTag(context.getString(R.string.ds_language_tag))

    private val data: PhysicalData? get() = (_state.value.physical as? PhysicalContent.Loaded)?.data

    init {
        load(Reload.Full)
        viewModelScope.launch { refreshCoordinator.metrics.collect { load(Reload.Silent) } }
        viewModelScope.launch { refreshCoordinator.profile.collect { load(Reload.Silent) } }
    }

    fun onAction(action: ProgressAction) {
        when (action) {
            is ProgressAction.SelectTab -> _state.update { it.copy(tab = action.tab) }
            ProgressAction.Appear -> if (System.currentTimeMillis() - lastLoadedAt > STALE_MS) load(Reload.Silent)
            ProgressAction.Refresh -> load(Reload.Pull)
            ProgressAction.Retry -> load(Reload.Full)
            ProgressAction.OpenMeasures -> openMeasures()
            ProgressAction.OpenComposition -> openComposition()
            ProgressAction.CloseSheet -> _state.update { if (it.sheet?.saving == true) it else it.copy(sheet = null) }
            is ProgressAction.ChangeHeight -> editMeasures { it.copy(height = MetricInput.sanitize(action.text) ?: it.height) }
            is ProgressAction.ChangeWeight -> editMeasures { it.copy(weight = MetricInput.sanitize(action.text) ?: it.weight) }
            is ProgressAction.ChangeFat -> editComposition { it.copy(fat = MetricInput.sanitize(action.text) ?: it.fat) }
            is ProgressAction.ChangeMuscle ->
                editComposition { it.copy(muscle = MetricInput.sanitize(action.text) ?: it.muscle) }
            ProgressAction.Save -> save()
            is ProgressAction.RetrySave -> if (saveJob?.isActive != true) send(action.update, action.kind, fromSheet = false)
        }
    }

    private enum class Reload { Full, Pull, Silent }

    /** [restart]: corta la recarga en curso (podría traer lo de antes de un guardado) en vez de dejarla. */
    private fun load(reload: Reload, restart: Boolean = false) {
        if (loadJob?.isActive == true) {
            if (reload != Reload.Full && !restart) return
            loadJob?.cancel()
        }
        val uid = authRepository.currentUser()?.uid
        if (uid == null) {
            val error = UiError(context.getString(R.string.common_unexpected_error), context.getString(R.string.err_no_session))
            _state.update { it.copy(physical = PhysicalContent.Error(error), refreshing = false) }
            return
        }
        lastLoadedAt = System.currentTimeMillis()
        when (reload) {
            Reload.Full -> _state.update { it.copy(physical = PhysicalContent.Loading, refreshing = false) }
            Reload.Pull -> _state.update { it.copy(refreshing = true) }
            Reload.Silent -> Unit
        }
        loadJob = viewModelScope.launch {
            val result = fetch(uid)
            ensureActive()
            result.onSuccess { loaded ->
                _state.update { it.copy(physical = PhysicalContent.Loaded(loaded), refreshing = false) }
            }.onFailure { failure ->
                val error = failure.toUiError(context)
                val hasData = data != null
                _state.update {
                    if (hasData) it.copy(refreshing = false) else it.copy(physical = PhysicalContent.Error(error), refreshing = false)
                }
                // Con datos a la vista solo se avisa si lo pidió el usuario (tirar); el refresco silencioso calla.
                if (hasData && reload == Reload.Pull) _events.trySend(ProgressEvent.RefreshFailed(error))
            }
        }
    }

    /**
     * El sistema de medida primero (la composición se pide en él: si no, llegaría en otra unidad que la de las
     * etiquetas) y después la composición.
     */
    private suspend fun fetch(uid: String): Result<PhysicalData> {
        val info = userRepository.getPersonalInfo(uid).getOrElse { return Result.failure(it) }
        val system = MeasureSystem.fromApi(info.measurementSystem) ?: MeasureSystem.Metric
        return metricsRepository.getBodyComposition(system.apiName).map { PhysicalData.of(info, it, system) }
    }

    private fun openMeasures() {
        val data = data ?: return
        _state.update {
            it.copy(
                sheet = PhysicalSheet.Measures(
                    height = data.height?.let { v -> MetricInput.format(v, locale) }.orEmpty(),
                    weight = data.weight?.let { v -> MetricInput.format(v, locale) }.orEmpty(),
                ).validated(data),
            )
        }
    }

    private fun openComposition() {
        val data = data ?: return
        _state.update {
            it.copy(
                sheet = PhysicalSheet.Composition(
                    fat = data.fatPercent?.let { v -> MetricInput.format(v, locale) }.orEmpty(),
                    muscle = data.muscle?.let { v -> MetricInput.format(v, locale) }.orEmpty(),
                ).validated(data),
            )
        }
    }

    private fun editMeasures(change: (PhysicalSheet.Measures) -> PhysicalSheet.Measures) {
        val data = data ?: return
        _state.update { state ->
            val sheet = state.sheet as? PhysicalSheet.Measures ?: return@update state
            if (sheet.saving) state else state.copy(sheet = change(sheet).validated(data))
        }
    }

    private fun editComposition(change: (PhysicalSheet.Composition) -> PhysicalSheet.Composition) {
        val data = data ?: return
        _state.update { state ->
            val sheet = state.sheet as? PhysicalSheet.Composition ?: return@update state
            if (sheet.saving) state else state.copy(sheet = change(sheet).validated(data))
        }
    }

    private fun PhysicalSheet.Measures.validated(data: PhysicalData) =
        copy(canSave = BodyForm.measures(height, weight, data, locale) != BodyForm.Invalid)

    private fun PhysicalSheet.Composition.validated(data: PhysicalData) =
        copy(canSave = BodyForm.composition(fat, muscle, data, locale) != BodyForm.Invalid)

    private fun save() {
        val data = data ?: return
        val (form, kind) = when (val sheet = _state.value.sheet) {
            is PhysicalSheet.Measures ->
                BodyForm.measures(sheet.height, sheet.weight, data, locale) to PhysicalSaveKind.Measures
            is PhysicalSheet.Composition ->
                BodyForm.composition(sheet.fat, sheet.muscle, data, locale) to PhysicalSaveKind.Composition
            null -> return
        }
        if (_state.value.sheet?.saving == true) return
        when (form) {
            BodyForm.Invalid -> Unit
            BodyForm.Unchanged -> _state.update { it.copy(sheet = null) }
            is BodyForm.Valid -> send(form.update, kind, fromSheet = true)
        }
    }

    /**
     * Manda [update] (desde la hoja, con su botón cargando, o desde «Reintentar»). Bien: la tarjeta pinta los valores
     * nuevos, se recarga y, con peso o altura, se invalida el perfil. Mal: la hoja se cierra y sale el aviso.
     */
    private fun send(update: BodyUpdate, kind: PhysicalSaveKind, fromSheet: Boolean) {
        val system = data?.system ?: return
        if (fromSheet) _state.update { it.copy(sheet = it.sheet?.withSaving()) }
        saveJob = viewModelScope.launch {
            val result = metricsRepository.updateBodyComposition(
                weight = update.weight,
                height = update.height,
                muscle = update.muscle,
                fat = update.fatMass,
                unit = system.apiName,
            )
            result.onSuccess {
                _state.update { state ->
                    val current = (state.physical as? PhysicalContent.Loaded)?.data
                    state.copy(
                        sheet = if (fromSheet) null else state.sheet,
                        physical = current?.let { PhysicalContent.Loaded(it.with(update)) } ?: state.physical,
                    )
                }
                load(Reload.Silent, restart = true)
                if (update.weight != null || update.height != null) refreshCoordinator.invalidateProfile()
            }.onFailure { failure ->
                if (fromSheet) _state.update { it.copy(sheet = null) }
                _events.trySend(ProgressEvent.SaveFailed(failure.toUiError(context), kind, update))
            }
        }
    }

    private fun PhysicalSheet.withSaving(): PhysicalSheet = when (this) {
        is PhysicalSheet.Measures -> copy(saving = true)
        is PhysicalSheet.Composition -> copy(saving = true)
    }

    private fun PhysicalData.with(update: BodyUpdate) = copy(
        weight = update.weight ?: weight,
        height = update.height ?: height,
        fatMass = update.fatMass ?: fatMass,
        muscle = update.muscle ?: muscle,
    )

    companion object {
        /** A partir de aquí, volver a la pestaña recarga en silencio. */
        const val STALE_MS = 5 * 60 * 1000L
    }
}
