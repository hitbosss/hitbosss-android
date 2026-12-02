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
import com.hitbosss.presentation.feature.metrics.NewRecordForm
import com.hitbosss.presentation.feature.metrics.StrengthRecordEditing
import com.hitbosss.presentation.navigation.Routes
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
import java.time.LocalDate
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
 * @param recordEdit «Editar registro» (UPL-12.1) con discos, barra y fecha, como en Evolución (F15.52).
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
    val recordEdit: StrengthRecordEditing? = null,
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

    /** Tope del total en la unidad del usuario (F15.17: 500 kg / 1102 lb, solo en la app). */
    val maxTotal: Weight get() = Weight(UploadWeights.maxTotal(unit), unit)

    /**
     * Discos + barra (redondeados como se mandarán) por encima de [maxTotal]: error en los dos tiles, también mientras
     * se escribe (así se ve por qué «Grabar Hit» no avanza).
     */
    val overMax: Boolean get() = UploadWeights.exceedsMax(platesValue, barValue, unit)

    /** «Grabar Hit» activo: discos > 0, barra ≥ 0 (el API exige total > 0 y pesos ≥ 0, P11) y sin pasar el tope. */
    val canRecord: Boolean get() = !platesMissing && !overMax

    /**
     * «Guardar como registro» activo: la misma regla que «Grabar Hit» (P15: con los discos vacíos o a 0 no se guarda,
     * como marca el error de UPL-10.A1; tampoco por encima del tope) y sin otro guardado en curso.
     */
    val canSaveRecord: Boolean get() = canRecord && !savingRecord

    /**
     * Nivel del total escrito (B18, tabla local); `null` sin perfil o con los discos vacíos o a 0, también mientras se
     * escriben (solo con la barra saldría «Principiante · Bajas de nivel»): como UPL-10.A1, sin nivel ni tag. Por
     * encima del tope ([overMax]) tampoco: es el mismo estado de error.
     */
    val level: Level?
        get() {
            val user = user ?: return null
            if (platesMissing || overMax || total.value <= 0.0) return null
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

    /** «Editar registro» (UPL-12.1): discos, barra, fecha y «Guardar cambios». */
    data class ChangeRecordEditWeight(val field: WeightField, val text: String) : UploadHitAction
    data object OpenRecordDate : UploadHitAction
    data object CloseRecordDate : UploadHitAction
    data class SelectRecordDate(val date: LocalDate) : UploadHitAction
    data object SaveRecordEdit : UploadHitAction
    data object DismissBodyWeight : UploadHitAction
    data object AddBodyWeight : UploadHitAction
}

sealed interface UploadHitEvent {
    /**
     * Grabar con este peso (`Routes.RecordHit`): el desglose ([load]) va al borrador; [total], al HUD. [trainingId]: el
     * registro que este Hit convierte en Hit (UPL-13.1), va al pendiente; `null` en un Hit normal.
     */
    data class Record(
        val exercise: ExerciseId,
        val total: Weight,
        val load: List<LoadPart>,
        val trainingId: Long? = null,
    ) : UploadHitEvent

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
 * mismo ejercicio y desglose (UPL-13.1) y el registro enlazado: «Grabar Hit» lleva su `trainingId` hasta el pendiente y
 * el servidor lo borra al publicar el Hit (F6.7, no se duplica el punto). Desde Progreso › Fuerza llega en la ruta
 * ([Routes.UploadHit.TRAINING_ID]). Solo enlaza «Convertir en Hit», y solo con el id que dio el API (no el de B19).
 * Editar no enlaza ni quita el enlace; cambiar de ejercicio o guardar otro registro lo quitan (el API no admite un
 * registro de otro ejercicio).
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

    /**
     * Registro que se convierte en Hit (UPL-13.1, MTS-20.2): su id y su ejercicio. Solo se manda si «Grabar Hit» va con
     * ese ejercicio.
     */
    private data class LinkedTraining(val id: Long, val exercise: ExerciseId)

    /** Desglose de un registro que se convierte en Hit (MTS-20.2, Ranking F13): sustituye al del último Hit. */
    private val givenLoad: UploadHitUiState? = run {
        val unit = WeightUnit.fromApi(savedStateHandle.get<String>(Routes.UploadHit.UNIT)) ?: return@run null
        val bar = savedStateHandle.get<String>(Routes.UploadHit.BAR)?.toDoubleOrNull() ?: return@run null
        val plates = savedStateHandle.get<String>(Routes.UploadHit.PLATES)?.toDoubleOrNull() ?: return@run null
        UploadHitUiState(exercise = ExerciseId.Squat, unit = unit, bar = format(bar), plates = format(plates).takeIf { plates > 0.0 }.orEmpty())
    }

    private val _state = MutableStateFlow(
        UploadHitUiState(
            exercise = ExerciseId.fromApi(savedStateHandle.get<String>(EXERCISE))
                ?.takeIf { it != ExerciseId.Official } ?: ExerciseId.Squat,
        ).let { initial ->
            givenLoad?.let { initial.copy(unit = it.unit, bar = it.bar, plates = it.plates) } ?: initial.withDefaults()
        },
    )
    val state: StateFlow<UploadHitUiState> = _state.asStateFlow()

    private val _events = Channel<UploadHitEvent>(Channel.BUFFERED)
    val events: Flow<UploadHitEvent> = _events.receiveAsFlow()

    /** El registro que «Grabar Hit» convierte en Hit; `null` = Hit normal. */
    private var linkedTraining: LinkedTraining? = savedStateHandle.get<Long>(Routes.UploadHit.TRAINING_ID)
        ?.takeIf { givenLoad != null && it > 0 }
        ?.let { LinkedTraining(it, _state.value.exercise) }

    /** Unidad del usuario ya conocida (hasta entonces, kg; con un desglose dado, la suya). */
    private var unitKnown = givenLoad != null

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
                if (it.recordEdit?.form?.saving == true) it else it.copy(sheet = null, savedRecord = null, recordEdit = null)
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
            // Subir Hit ya tiene el ejercicio y el desglose del registro (UPL-13.1): se cierra la hoja y queda enlazado.
            UploadHitAction.ConvertRecordToHit -> {
                _state.value.savedRecord?.let(::link)
                _state.update { it.copy(sheet = null, savedRecord = null) }
            }
            is UploadHitAction.ChangeRecordEditWeight -> UploadWeights.sanitize(action.text)?.let { clean ->
                updateEdit { if (action.field == WeightField.Plates) it.copy(plates = clean) else it.copy(bar = clean) }
            }
            UploadHitAction.OpenRecordDate -> updateEdit { it.copy(datePicker = true) }
            UploadHitAction.CloseRecordDate -> updateEdit { it.copy(datePicker = false) }
            is UploadHitAction.SelectRecordDate -> updateEdit { it.copy(date = action.date, datePicker = false) }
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
        // Con el desglose de un registro no se pide el del último Hit (al cambiar de ejercicio, sí).
        if (givenLoad == null) requestLastLoad(_state.value.exercise)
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
        // Un registro de otro ejercicio no se puede convertir en este Hit (el API lo rechaza).
        linkedTraining = null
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
        val trainingId = linkedTraining?.takeIf { it.exercise == s.exercise }?.id
        _events.trySend(UploadHitEvent.Record(s.exercise, s.total, s.load(), trainingId))
    }

    /** «Guardar como registro»: guarda al instante con lo escrito (redondeado) y abre «Registro guardado». */
    private fun saveAsRecord() {
        val s = roundAll()
        if (!s.canSaveRecord) return
        _state.update { it.copy(savingRecord = true) }
        viewModelScope.launch {
            val performedAt = System.currentTimeMillis() / MILLIS_PER_SECOND
            metricsRepository.saveRecord(s.exercise, s.load(), s.total, performedAt)
                .onSuccess { record ->
                    refreshCoordinator.onTrainingsChanged()
                    // «Guardar como registro» otra vez: el usuario cambió de idea, el Hit ya no sustituye al anterior.
                    linkedTraining = null
                    _state.update { it.copy(savingRecord = false, savedRecord = record, sheet = UploadHitSheet.RecordSaved) }
                }
                .onFailure { error ->
                    _state.update { it.copy(savingRecord = false) }
                    _events.trySend(UploadHitEvent.Error(error.toUiError(context).message))
                }
        }
    }

    /** «Editar» (UPL-12.1): los discos, la barra y la fecha del registro recién guardado (sin id no hay «Editar», B19). */
    private fun openRecordEdit() {
        val editing = _state.value.savedRecord?.let { StrengthRecordEditing.open(it, locale) } ?: return
        _state.update { it.copy(sheet = UploadHitSheet.EditRecord, recordEdit = editing) }
    }

    /** Cambia el formulario de «Editar registro» (no mientras guarda) y quita el error del intento anterior. */
    private fun updateEdit(change: (NewRecordForm) -> NewRecordForm) {
        _state.update { s ->
            val edit = s.recordEdit ?: return@update s
            if (edit.form.saving) s else s.copy(recordEdit = edit.copy(form = change(edit.form), error = null))
        }
    }

    /**
     * «Guardar cambios» (UPL-12.2), como en Evolución ([StrengthRecordEditing.update]): PATCH con discos y barra
     * (redondeado solo lo que se cambió), total = su suma, `load` y, si cambió el día, la fecha nueva a la misma hora.
     * Sin cambios, se cierra sin llamar al API. Bien → cierra la hoja y Toast «Registro actualizado»; mal → el error en
     * la hoja. Editar no enlaza (solo «Convertir en Hit»): el enlace que hubiera sigue igual.
     */
    private fun saveRecordEdit() {
        val edit = _state.value.recordEdit ?: return
        if (!edit.canSave) return
        val update = edit.update()
        if (update == null) {
            _state.update { it.copy(sheet = null, savedRecord = null, recordEdit = null) }
            return
        }
        _state.update { s -> s.copy(recordEdit = edit.copy(form = edit.form.copy(saving = true), error = null)) }
        viewModelScope.launch {
            metricsRepository.updateTraining(
                update.trainingId,
                update.weight,
                edit.form.unit.systemApiName,
                update.performedAt,
                update.load,
            ).onSuccess {
                refreshCoordinator.onTrainingsChanged()
                _state.update { it.copy(sheet = null, savedRecord = null, recordEdit = null) }
                _events.trySend(UploadHitEvent.RecordUpdated)
            }.onFailure { error ->
                val message = error.toUiError(context).message
                _state.update { s ->
                    val current = s.recordEdit ?: return@update s
                    s.copy(recordEdit = current.copy(form = current.form.copy(saving = false), error = message))
                }
            }
        }
    }

    private fun link(record: SavedRecord) {
        linkedTraining = record.convertibleId?.let { LinkedTraining(it, record.exercise) }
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

        private const val MILLIS_PER_SECOND = 1000L
    }
}
