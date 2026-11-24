package com.hitbosss.presentation.feature.upload

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hitbosss.R
import com.hitbosss.core.RefreshCoordinator
import com.hitbosss.core.network.toUiError
import com.hitbosss.core.upload.PendingHitStore
import com.hitbosss.core.upload.waitsForUser
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.Gender
import com.hitbosss.domain.model.Level
import com.hitbosss.domain.model.LevelTable
import com.hitbosss.domain.model.LoadPart
import com.hitbosss.domain.model.LoadType
import com.hitbosss.domain.model.MeasureSystem
import com.hitbosss.domain.model.Sport
import com.hitbosss.domain.model.UserSummary
import com.hitbosss.domain.model.Weight
import com.hitbosss.domain.model.WeightUnit
import com.hitbosss.domain.repository.AuthRepository
import com.hitbosss.domain.repository.HitRepository
import com.hitbosss.domain.repository.MetricsRepository
import com.hitbosss.domain.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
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

/** Campo del desglose del peso. */
enum class WeightField { Plates, Bar }

/**
 * Hojas de Subir Hit: «Elige el ejercicio» (UPL-09.2), «Cómo se calcula el peso» (UPL-10.A2), «Registro guardado»
 * (UPL-11.1) y «Editar registro» (UPL-12.1).
 */
enum class UploadHitSheet { Exercise, WeightHelp, RecordSaved, EditRecord }

/**
 * Lo que pinta Subir Hit (UPL-09.1, UPL-10). Los campos guardan el texto tal como se escribe (con «,» o «.»); el total,
 * el nivel y la comparación se recalculan con cada tecla (sin esperar al redondeo).
 *
 * @param unit la del sistema de medida del usuario (kg hasta saberlo).
 * @param user perfil propio (`getUser`): género para el nivel, peso corporal (B40) y récord del ejercicio (H4); `null`
 *   mientras carga o si no se pudo leer (entonces no hay nivel ni tag de comparación).
 * @param focused el campo con el foco (mientras se escribe en Discos no se marca el error).
 * @param pendingCount Hits del almacén local que no se subieron (UPL-14.1); 0 = sin aviso.
 * @param bodyWeightRequired aviso de B40: sin peso corporal no se graba.
 * @param savingRecord «Guardar como registro» en curso (el enlace se desactiva hasta que acabe).
 * @param savedRecord el registro recién guardado (hojas UPL-11.1 y UPL-12.1).
 * @param recordEdit lo que se edita en «Editar registro» (UPL-12.1).
 */
data class UploadHitUiState(
    val exercise: ExerciseId,
    val unit: WeightUnit = WeightUnit.Kg,
    val plates: String = "",
    val bar: String = "",
    val focused: WeightField? = null,
    val user: UserSummary? = null,
    val pendingCount: Int = 0,
    val sheet: UploadHitSheet? = null,
    val bodyWeightRequired: Boolean = false,
    val savingRecord: Boolean = false,
    val savedRecord: SavedRecord? = null,
    val recordEdit: RecordEdit? = null,
) {
    val sport: Sport get() = exercise.sport ?: Sport.Powerlifting

    private val platesValue: Double get() = UploadWeights.parse(plates) ?: 0.0
    private val barValue: Double get() = UploadWeights.parse(bar) ?: 0.0

    /** Discos + barra, con lo que haya escrito (vacío = 0). */
    val total: Weight get() = Weight(UploadWeights.sum(platesValue, barValue), unit)

    /** Discos vacíos o a 0 (UPL-10.A1). */
    private val platesMissing: Boolean get() = platesValue <= 0.0

    /** Error de discos vacíos a la vista: no mientras se escriben (UPL-10.A1). */
    val platesError: Boolean get() = platesMissing && focused != WeightField.Plates

    /** «Grabar Hit» activo: discos > 0 y barra ≥ 0 (el API exige total > 0 y pesos ≥ 0, P11). */
    val canRecord: Boolean get() = !platesMissing

    /**
     * «Guardar como registro» activo: la misma regla que «Grabar Hit» (P15: con los discos vacíos o a 0 no se guarda,
     * como marca el error de UPL-10.A1) y sin otro guardado en curso.
     */
    val canSaveRecord: Boolean get() = canRecord && !savingRecord

    /**
     * Nivel del total escrito (B18, tabla local); `null` sin perfil o con los discos vacíos o a 0, también mientras se
     * escriben (solo con la barra saldría «Principiante · Bajas de nivel»): como UPL-10.A1, sin nivel ni tag.
     */
    val level: Level?
        get() {
            val user = user ?: return null
            if (platesMissing || total.value <= 0.0) return null
            return LevelTable.levelFor(total, sport, exercise, user.gender ?: Gender.Male)
        }

    /** Tag de comparación con tu récord en este ejercicio (C1–C6); `null` cuando no hay [level]. */
    val comparison: WeightComparison?
        get() {
            val level = level ?: return null
            val record = user?.bestIn(exercise)?.total
            val recordLevel = record?.let { LevelTable.levelFor(it, sport, exercise, user?.gender ?: Gender.Male) }
            return UploadWeights.compare(total, level, record, recordLevel)
        }
}

sealed interface UploadHitAction {
    data object OpenExercises : UploadHitAction
    data class SelectExercise(val exercise: ExerciseId) : UploadHitAction
    data object OpenWeightHelp : UploadHitAction
    data object CloseSheet : UploadHitAction
    data class ChangeWeight(val field: WeightField, val text: String) : UploadHitAction

    /** El campo gana o pierde el foco; al perderlo se redondea (UPL-10.5). */
    data class FocusChanged(val field: WeightField, val focused: Boolean) : UploadHitAction
    data object Record : UploadHitAction
    data object SaveAsRecord : UploadHitAction

    /** «Registro guardado» (UPL-11.1): «Editar», «Ver en mi progreso» y «Convertir en Hit». */
    data object EditRecord : UploadHitAction
    data object ViewRecordProgress : UploadHitAction
    data object ConvertRecordToHit : UploadHitAction

    /** «Editar registro» (UPL-12.1): total, fecha y «Guardar cambios». */
    data class ChangeRecordTotal(val text: String) : UploadHitAction
    data object OpenRecordDate : UploadHitAction
    data object CloseRecordDate : UploadHitAction
    data class SelectRecordDate(val date: LocalDate) : UploadHitAction
    data object SaveRecordEdit : UploadHitAction
    data object DismissBodyWeight : UploadHitAction
    data object AddBodyWeight : UploadHitAction
}

sealed interface UploadHitEvent {
    /** Grabar con este peso (`Routes.RecordHit`): el desglose ([load]) va al borrador; [total], al HUD. */
    data class Record(val exercise: ExerciseId, val total: Weight, val load: List<LoadPart>) : UploadHitEvent

    /** «Ver en mi progreso» (UPL-11.1): Progreso › Fuerza en el ejercicio del registro. */
    data class OpenProgress(val exercise: ExerciseId) : UploadHitEvent

    /** Toast de éxito «Registro actualizado» (UPL-12.2). */
    data object RecordUpdated : UploadHitEvent

    /** Toast de error (no se pudo guardar el registro) con el texto ya resuelto. */
    data class Error(val message: String) : UploadHitEvent

    /** B40: completar el peso corporal en Progreso › Físico. */
    data object AddBodyWeight : UploadHitEvent
}

/**
 * Subir Hit (upload.md UPL-09.1, 09.2, 10.1–10.5, 10.A1, 10.A2, 14.1): ejercicio (el del Ranking al abrir, [EXERCISE]),
 * Discos y Barra con los valores del último Hit (`GET /v2/me/last-load`; sin Hit, barra 20 kg / 45 lb y discos
 * vacíos, B39; se repite al cambiar de ejercicio), la unidad del usuario (`personalInformation` v1, la única que la
 * da), el perfil propio (`GET /v2/users/{id}`: género, peso corporal y récord) y el número de Hits sin subir del
 * almacén local. Si el API falla, la pantalla sigue con lo que tiene: se puede grabar igualmente.
 *
 * «Grabar Hit» comprueba el peso corporal (B40) y pasa a la grabación. «Guardar como registro» (UPL-11.1, API·P14)
 * guarda al instante un registro con el desglose (`POST /metrics/strength/{exercise}/trainings` con `load`) y abre
 * «Registro guardado». Mientras el API no devuelva el id ni la marca previa (G4), B19: lee la evolución del ejercicio
 * antes (mejor marca previa, para la etiqueta) y, si hace falta, después (localiza el registro nuevo, para «Editar»).
 * «Editar» cambia solo el total y la fecha (PATCH v1, B20). «Convertir en Hit» cierra la hoja y deja Subir Hit con el
 * mismo ejercicio y desglose (UPL-13.1); el registro no se borra ni se enlaza (B19: punto duplicado aceptado).
 */
@HiltViewModel
class UploadHitViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val userRepository: UserRepository,
    private val hitRepository: HitRepository,
    private val metricsRepository: MetricsRepository,
    private val refreshCoordinator: RefreshCoordinator,
    authRepository: AuthRepository,
    pendingHits: PendingHitStore,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private val locale: Locale = Locale.forLanguageTag(context.getString(R.string.ds_language_tag))
    private val uid: String? = authRepository.currentUser()?.uid

    private val _state = MutableStateFlow(
        UploadHitUiState(
            exercise = ExerciseId.fromApi(savedStateHandle.get<String>(EXERCISE))
                ?.takeIf { it != ExerciseId.Official } ?: ExerciseId.Squat,
        ).withDefaults(),
    )
    val state: StateFlow<UploadHitUiState> = _state.asStateFlow()

    private val _events = Channel<UploadHitEvent>(Channel.BUFFERED)
    val events: Flow<UploadHitEvent> = _events.receiveAsFlow()

    /** Unidad del usuario ya conocida (hasta entonces, kg). */
    private var unitKnown = false

    /** El usuario cambió un campo desde que se pidió el último `last-load`: lo que llegue no lo pisa. */
    private var editedSinceLoad = false
    private var lastLoadJob: Job? = null

    init {
        if (uid != null) {
            viewModelScope.launch {
                pendingHits.observe(uid).collect { hits ->
                    _state.update { s -> s.copy(pendingCount = hits.count { it.state.waitsForUser }) }
                }
            }
            viewModelScope.launch { loadProfile(uid) }
        }
    }

    fun onAction(action: UploadHitAction) {
        when (action) {
            UploadHitAction.OpenExercises -> _state.update { it.copy(sheet = UploadHitSheet.Exercise) }
            UploadHitAction.OpenWeightHelp -> _state.update { it.copy(sheet = UploadHitSheet.WeightHelp) }
            UploadHitAction.CloseSheet -> _state.update {
                if (it.recordEdit?.saving == true) it else it.copy(sheet = null, savedRecord = null, recordEdit = null)
            }
            is UploadHitAction.SelectExercise -> selectExercise(action.exercise)
            is UploadHitAction.ChangeWeight -> changeWeight(action.field, action.text)
            is UploadHitAction.FocusChanged -> focusChanged(action.field, action.focused)
            UploadHitAction.Record -> record()
            UploadHitAction.SaveAsRecord -> saveAsRecord()
            UploadHitAction.EditRecord -> openRecordEdit()
            UploadHitAction.ViewRecordProgress -> {
                val exercise = _state.value.savedRecord?.exercise ?: _state.value.exercise
                _state.update { it.copy(sheet = null, savedRecord = null) }
                _events.trySend(UploadHitEvent.OpenProgress(exercise))
            }
            // Subir Hit ya tiene el ejercicio y el desglose del registro (UPL-13.1): basta con cerrar la hoja.
            UploadHitAction.ConvertRecordToHit -> _state.update { it.copy(sheet = null, savedRecord = null) }
            is UploadHitAction.ChangeRecordTotal -> UploadWeights.sanitize(action.text)?.let { clean ->
                updateEdit { it.copy(total = clean, error = null) }
            }
            UploadHitAction.OpenRecordDate -> updateEdit { it.copy(datePicker = true) }
            UploadHitAction.CloseRecordDate -> updateEdit { it.copy(datePicker = false) }
            is UploadHitAction.SelectRecordDate -> updateEdit { it.copy(date = action.date, datePicker = false, error = null) }
            UploadHitAction.SaveRecordEdit -> saveRecordEdit()
            UploadHitAction.DismissBodyWeight -> _state.update { it.copy(bodyWeightRequired = false) }
            UploadHitAction.AddBodyWeight -> {
                _state.update { it.copy(bodyWeightRequired = false) }
                _events.trySend(UploadHitEvent.AddBodyWeight)
            }
        }
    }

    /**
     * Unidad (`personalInformation`), perfil y `last-load` a la vez: los dos v2 sin `unit` responden en el sistema del
     * usuario (el servidor), así que no esperan a saberlo.
     */
    private suspend fun loadProfile(uid: String) {
        val system = viewModelScope.async { userRepository.getPersonalInfo(uid).getOrNull()?.measurementSystem }
        val user = viewModelScope.async { userRepository.getUser(uid).getOrNull() }
        requestLastLoad(_state.value.exercise)
        applyUnit(MeasureSystem.fromApi(system.await())?.weightUnit)
        user.await()?.let { profile ->
            // Sin `personalInformation`, la unidad del perfil (si trae algún peso) es la del usuario.
            if (!unitKnown) applyUnit(profile.weight?.unit ?: profile.bests.firstOrNull()?.total?.unit)
            _state.update { it.copy(user = profile) }
        }
    }

    private fun applyUnit(unit: WeightUnit?) {
        if (unit == null || unitKnown) return
        unitKnown = true
        _state.update { s ->
            if (s.unit == unit) return@update s
            // Aún con los valores por defecto (no ha llegado el último Hit ni se ha escrito): la barra de esa unidad.
            val untouched = !editedSinceLoad && s.bar == format(UploadWeights.defaultBar(s.unit)) && s.plates.isEmpty()
            s.copy(unit = unit).let { if (untouched) it.withDefaults() else it }
        }
    }

    private fun selectExercise(exercise: ExerciseId) {
        _state.update { it.copy(sheet = null) }
        if (exercise == _state.value.exercise || exercise == ExerciseId.Official) return
        _state.update { it.copy(exercise = exercise) }
        requestLastLoad(exercise)
    }

    /** Valores iniciales del ejercicio (UPL-10 «Primera pantalla»); si falla, se queda lo que hay. */
    private fun requestLastLoad(exercise: ExerciseId) {
        lastLoadJob?.cancel()
        editedSinceLoad = false
        lastLoadJob = viewModelScope.launch {
            val result = hitRepository.getLastLoad(exercise)
            ensureActive()
            if (editedSinceLoad) return@launch
            result.onSuccess { load ->
                load?.firstOrNull()?.let { unitKnown = true }
                _state.update { s ->
                    if (load == null) return@update s.withDefaults()
                    val unit = load.firstOrNull()?.weight?.unit ?: s.unit
                    s.copy(
                        unit = unit,
                        bar = format(load.sumOf(LoadType.Bar)),
                        plates = load.sumOf(LoadType.Plates).takeIf { it > 0.0 }?.let(::format).orEmpty(),
                    )
                }
            }
        }
    }

    private fun changeWeight(field: WeightField, text: String) {
        val clean = UploadWeights.sanitize(text) ?: return
        editedSinceLoad = true
        _state.update { if (field == WeightField.Plates) it.copy(plates = clean) else it.copy(bar = clean) }
    }

    private fun focusChanged(field: WeightField, focused: Boolean) {
        _state.update { s ->
            when {
                focused -> s.copy(focused = field)
                s.focused == field -> s.copy(focused = null).rounded(field)
                else -> s.rounded(field)
            }
        }
    }

    private fun record() {
        val s = roundAll()
        if (!s.canRecord) return
        // B40: sin peso corporal no se graba. Si el perfil no se pudo leer no se sabe: se deja grabar (el servidor
        // lo pedirá al publicar, USER_BODYWEIGHT_REQUIRED, y el Hit queda en pendientes).
        if (s.user != null && s.user.weight == null) {
            _state.update { it.copy(bodyWeightRequired = true) }
            return
        }
        _events.trySend(UploadHitEvent.Record(s.exercise, s.total, s.load()))
    }

    /** «Guardar como registro»: guarda al instante con lo escrito (redondeado) y abre «Registro guardado». */
    private fun saveAsRecord() {
        val s = roundAll()
        if (!s.canSaveRecord) return
        _state.update { it.copy(savingRecord = true) }
        viewModelScope.launch {
            val exercise = s.exercise
            val total = s.total
            val unit = total.unit.systemApiName
            val load = s.load()
            val before = metricsRepository.getStrengthEvolution(exercise.apiName, EVOLUTION_ALL, unit).getOrNull()
            val performedAt = System.currentTimeMillis() / MILLIS_PER_SECOND
            metricsRepository.createTraining(exercise, load, performedAt)
                .onSuccess { id ->
                    refreshCoordinator.invalidateMetrics()
                    val trainingId = id ?: metricsRepository.getStrengthEvolution(exercise.apiName, EVOLUTION_ALL, unit)
                        .getOrNull()?.let { SavedRecords.locateNew(before, it, total.value, performedAt) }
                    val record = SavedRecord(
                        exercise = exercise,
                        plates = Weight(load.sumOf(LoadType.Plates), total.unit),
                        bar = Weight(load.sumOf(LoadType.Bar), total.unit),
                        total = total,
                        performedAt = performedAt,
                        trainingId = trainingId,
                        mark = SavedRecords.mark(total, before),
                    )
                    _state.update { it.copy(savingRecord = false, savedRecord = record, sheet = UploadHitSheet.RecordSaved) }
                }
                .onFailure { error ->
                    _state.update { it.copy(savingRecord = false) }
                    _events.trySend(UploadHitEvent.Error(error.toUiError(context).message))
                }
        }
    }

    /** «Editar» (UPL-12.1): el total y la fecha del registro recién guardado. */
    private fun openRecordEdit() {
        val record = _state.value.savedRecord ?: return
        if (record.trainingId == null) return
        val date = Instant.ofEpochSecond(record.performedAt).atZone(ZoneId.systemDefault()).toLocalDate()
        _state.update {
            it.copy(sheet = UploadHitSheet.EditRecord, recordEdit = RecordEdit(total = format(record.total.value), date = date))
        }
    }

    private fun updateEdit(change: (RecordEdit) -> RecordEdit) {
        _state.update { s -> s.recordEdit?.let { s.copy(recordEdit = change(it)) } ?: s }
    }

    /**
     * «Guardar cambios» (UPL-12.2): PATCH con el total redondeado y, si cambió el día, la fecha nueva (a la misma hora
     * del registro), más el desglose que conoce la app ([SavedRecords.editLoad]) para que un API que lo guarda no lo
     * cambie por el de por defecto. Bien → cierra la hoja y Toast «Registro actualizado»; mal → el error en la hoja.
     */
    private fun saveRecordEdit() {
        val s = _state.value
        val record = s.savedRecord ?: return
        val edit = s.recordEdit ?: return
        val trainingId = record.trainingId ?: return
        val value = edit.totalValue?.takeIf { !edit.saving } ?: return
        val rounded = UploadWeights.round(value, record.total.unit).takeIf { it > 0.0 } ?: value
        val zone = ZoneId.systemDefault()
        val original = Instant.ofEpochSecond(record.performedAt).atZone(zone)
        val performedAt = edit.date.takeIf { it != original.toLocalDate() }
            ?.atTime(original.toLocalTime())?.atZone(zone)?.toEpochSecond()
        updateEdit { it.copy(saving = true, error = null) }
        viewModelScope.launch {
            metricsRepository.updateTraining(
                trainingId,
                rounded,
                record.total.unit.systemApiName,
                performedAt,
                SavedRecords.editLoad(record, rounded),
            )
                .onSuccess {
                    refreshCoordinator.invalidateMetrics()
                    _state.update { it.copy(sheet = null, savedRecord = null, recordEdit = null) }
                    _events.trySend(UploadHitEvent.RecordUpdated)
                }
                .onFailure { error ->
                    updateEdit { it.copy(saving = false, error = error.toUiError(context).message) }
                }
        }
    }

    /** Redondea los dos campos (pulsar un botón no quita el foco del campo). */
    private fun roundAll(): UploadHitUiState {
        _state.update { it.rounded(WeightField.Plates).rounded(WeightField.Bar) }
        return _state.value
    }

    private fun UploadHitUiState.rounded(field: WeightField): UploadHitUiState {
        val text = if (field == WeightField.Plates) plates else bar
        val value = UploadWeights.parse(text) ?: return this
        val rounded = format(UploadWeights.round(value, unit))
        return if (field == WeightField.Plates) copy(plates = rounded) else copy(bar = rounded)
    }

    /** Sin Hit previo (B39): barra 20 kg / 45 lb y discos vacíos. */
    private fun UploadHitUiState.withDefaults(): UploadHitUiState =
        copy(bar = format(UploadWeights.defaultBar(unit)), plates = "")

    private fun UploadHitUiState.load(): List<LoadPart> = listOf(
        LoadPart(LoadType.Bar, Weight(UploadWeights.parse(bar) ?: 0.0, unit)),
        LoadPart(LoadType.Plates, Weight(UploadWeights.parse(plates) ?: 0.0, unit)),
    )

    /** Valor de un campo en el idioma de la app, sin separador de miles (se vuelve a leer con [UploadWeights.parse]). */
    private fun format(value: Double): String = UploadWeights.format(value, locale)

    private fun List<LoadPart>.sumOf(type: LoadType): Double =
        UploadWeights.sum(*filter { it.type == type }.map { it.weight.value }.toDoubleArray())

    companion object {
        /** Argumento de `Routes.UploadHit`: el ejercicio (`apiName`) del Ranking al abrir. */
        const val EXERCISE = "exercise"

        /** Toda la evolución del ejercicio (para la mejor marca previa y localizar el registro, B19). */
        private const val EVOLUTION_ALL = "all"
        private const val MILLIS_PER_SECOND = 1000L
    }
}

private val MeasureSystem.weightUnit: WeightUnit
    get() = when (this) {
        MeasureSystem.Metric -> WeightUnit.Kg
        MeasureSystem.Imperial -> WeightUnit.Lbs
    }

/** `unit` de las peticiones v1 (`metric`/`imperial`) para una unidad de peso. */
private val WeightUnit.systemApiName: String
    get() = when (this) {
        WeightUnit.Kg -> MeasureSystem.Metric.apiName
        WeightUnit.Lbs -> MeasureSystem.Imperial.apiName
    }
