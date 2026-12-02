package com.hitbosss.presentation.feature.metrics

import android.content.Context
import androidx.compose.ui.unit.IntRect
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hitbosss.R
import com.hitbosss.core.MeasureSystemStore
import com.hitbosss.core.RefreshCoordinator
import com.hitbosss.core.RefreshReason
import com.hitbosss.core.network.ApiError
import com.hitbosss.core.network.UiError
import com.hitbosss.core.network.isOffline
import com.hitbosss.core.network.toApiError
import com.hitbosss.core.network.toUiError
import com.hitbosss.domain.model.BodyHistoryPoint
import com.hitbosss.domain.model.GoalHistoryEntry
import com.hitbosss.domain.model.MeasureSystem
import com.hitbosss.domain.model.PersonalInfo
import com.hitbosss.domain.model.ProgressPhoto
import com.hitbosss.domain.repository.AuthRepository
import com.hitbosss.domain.repository.MetricsRepository
import com.hitbosss.domain.repository.ProgressPhotoRepository
import com.hitbosss.domain.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import javax.inject.Inject

/** Sub-pestañas de Progreso (Segmented Control «Físico | Fuerza»). */
enum class ProgressTab { Physical, Strength }

/** Físico: cargando (Skeleton), error de la primera carga (Empty State) o cargado. */
sealed interface PhysicalContent {
    data object Loading : PhysicalContent
    data class Error(val error: UiError) : PhysicalContent
    data class Loaded(
        val data: PhysicalData,
        val goals: PhysicalSection<PhysicalGoals> = PhysicalSection.Ready(PhysicalGoals()),
        val stats: PhysicalSection<PhysicalStats> = PhysicalSection.Ready(PhysicalStats()),
        val photos: PhysicalSection<PhysicalPhotos> = PhysicalSection.Ready(PhysicalPhotos()),
    ) : PhysicalContent
}

/**
 * Estadísticas (M4): el historial de cada métrica tal como llega del API (en su unidad; la grasa en masa) y el día y la
 * zona con que se agrupa (H4). Se pide `range=3m`, que cubre el mes en curso y el anterior.
 */
data class PhysicalStats(
    val history: Map<GoalMetric, List<BodyHistoryPoint>> = emptyMap(),
    val today: LocalDate = LocalDate.now(),
    val zone: ZoneId = ZoneId.systemDefault(),
)

/**
 * Una sección secundaria de Físico (Objetivos, Estadísticas, Evolución visual), que carga y falla por separado:
 * si falla, solo ella pinta su error con «Reintentar» (B6) y Estado físico sigue en pie.
 */
sealed interface PhysicalSection<out T> {
    data object Loading : PhysicalSection<Nothing>
    data class Error(val error: UiError) : PhysicalSection<Nothing>
    data class Ready<T>(val value: T) : PhysicalSection<T>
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

    /** «Añadir objetivo de {métrica}» (MTF-03.2, 03.3): el objetivo en la unidad de la tarjeta (la grasa en %). */
    data class Goal(
        val metric: GoalMetric,
        val target: String,
        override val canSave: Boolean = false,
        override val saving: Boolean = false,
    ) : PhysicalSheet

    /**
     * «Añadir registro de {métrica}» (MTF-07.2, 07.3): el valor en la unidad de la tarjeta (la grasa en %) y la fecha,
     * siempre hoy y sin editar (el API guarda en hoy, B22, H2).
     */
    data class Record(
        val metric: GoalMetric,
        val value: String,
        val date: LocalDate,
        override val canSave: Boolean = false,
        override val saving: Boolean = false,
    ) : PhysicalSheet

    /** «Añadir foto de progreso» (MTF-13.2): «Hacer una foto» o «Elegir de la galería». */
    data object AddPhoto : PhysicalSheet {
        override val canSave: Boolean = false
        override val saving: Boolean = false
    }

    /** «Reemplazar foto» (D9, sin Figma: como iOS): la misma hoja para cambiar la imagen de [photo]. */
    data class ReplacePhoto(val photo: ProgressPhoto) : PhysicalSheet {
        override val canSave: Boolean = false
        override val saving: Boolean = false
    }
}

/** Menú de una foto (pulsación larga, D9) abierto sobre [photo]; [anchor], sus límites en la ventana. */
data class PhotoMenu(val photo: ProgressPhoto, val anchor: IntRect?)

/** Diálogo «¿Eliminar este objetivo?» (MTF-06.3) abierto para la fila [goalId]; [active] = es el objetivo en curso. */
data class GoalDeletion(val metric: GoalMetric, val goalId: Long, val active: Boolean)

data class ProgressUiState(
    val tab: ProgressTab = ProgressTab.Physical,
    val physical: PhysicalContent = PhysicalContent.Loading,
    val refreshing: Boolean = false,
    val sheet: PhysicalSheet? = null,
    val goalDeletion: GoalDeletion? = null,
    /** Semana o Mes de cada tarjeta de evolución (M4); sin entrada, Semana. */
    val statsRanges: Map<GoalMetric, EvolutionRange> = emptyMap(),
    /** Modo de la tarjeta de fotos y la foto de la izquierda de Comparado (M5). */
    val photoView: PhotoView = PhotoView(),
    /** Se está preparando o subiendo una foto de progreso: el «+» gira y no se puede empezar otra. */
    val uploadingPhoto: Boolean = false,
    /** Menú «Reemplazar foto» · «Eliminar foto» abierto (D9). */
    val photoMenu: PhotoMenu? = null,
    /** Diálogo «¿Eliminar esta foto?» abierto para esa foto (D9). */
    val photoDeletion: ProgressPhoto? = null,
    /**
     * «Necesitamos tu cámara» (MTF-13.6 con la cámara, como Editar perfil) bajo el selector, en lugar de Físico: se negó
     * la cámara al ir a hacer una foto.
     */
    val cameraPermission: Boolean = false,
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

    /** «+» de la tarjeta de objetivo: abre la hoja de esa métrica. */
    data class OpenGoal(val metric: GoalMetric) : ProgressAction
    data class ChangeGoalTarget(val text: String) : ProgressAction

    /** «Reintentar» del aviso de error al guardar un objetivo ([target] en la unidad del API). */
    data class RetryGoal(val metric: GoalMetric, val target: Double, val previous: ActiveGoal?) : ProgressAction

    /** «Reintentar» del error de la sección Objetivos: vuelve a pedir solo los objetivos. */
    data object RetryGoals : ProgressAction

    /** «Historial de objetivos»: despliega (y pide) o pliega el historial. */
    data class ToggleGoalHistory(val metric: GoalMetric) : ProgressAction

    /** Papelera de una fila del historial: abre el diálogo de confirmación. */
    data class AskDeleteGoal(val metric: GoalMetric, val entry: GoalHistoryEntry) : ProgressAction
    data object DismissDeleteGoal : ProgressAction
    data object ConfirmDeleteGoal : ProgressAction

    /** «Reintentar» del aviso de error al borrar un objetivo. */
    data class RetryDeleteGoal(val deletion: GoalDeletion) : ProgressAction

    /** «Semana | Mes» de una tarjeta de evolución (M4). */
    data class SelectStatsRange(val metric: GoalMetric, val range: EvolutionRange) : ProgressAction

    /** «Reintentar» del error de la sección Estadísticas: vuelve a pedir solo el historial. */
    data object RetryStats : ProgressAction

    /** «Más detalles» de una tarjeta de evolución: abre «Evolución de {métrica}» (MTF-10.2; lo navega la Route). */
    data class OpenEvolution(val metric: GoalMetric) : ProgressAction

    /** «Añadir registro» de una tarjeta de evolución: abre la hoja de esa métrica (MTF-07.2). */
    data class OpenRecord(val metric: GoalMetric) : ProgressAction
    data class ChangeRecordValue(val text: String) : ProgressAction

    /** «Reintentar» del error de la sección Evolución visual: vuelve a pedir solo las fotos. */
    data object RetryPhotos : ProgressAction

    /** «Individual | Comparado» de la tarjeta de fotos. */
    data class SelectPhotoMode(val mode: PhotoMode) : ProgressAction

    /** Miniatura [index] de Comparado: pasa a la izquierda (MTF-14.3). */
    data class ComparePhoto(val index: Int) : ProgressAction

    /** «+» de la tarjeta de fotos: hoja «Añadir foto de progreso» (MTF-13.2). */
    data object OpenAddPhoto : ProgressAction

    /** «Hacer una foto»: cierra la hoja y abre la cámara del sistema. */
    data object TakePhoto : ProgressAction

    /** «Elegir de la galería»: cierra la hoja y abre el selector de fotos del sistema (B23, sin permiso). */
    data object ChoosePhoto : ProgressAction

    /**
     * La cámara volvió: [saved] = hizo la foto (si se canceló, nada). [replacing]: la foto cuya imagen cambia (`null` =
     * una foto nueva); lo guarda la Route mientras la cámara está abierta.
     */
    data class CameraResult(val saved: Boolean, val replacing: Long? = null) : ProgressAction

    /** El selector de fotos devolvió [uri] (para una foto nueva o para cambiar la de [replacing]). */
    data class PhotoPicked(val uri: String, val replacing: Long? = null) : ProgressAction

    /**
     * El sistema negó la cámara al ir a hacer una foto (para una nueva o para cambiar la de [replacing]); [canAskAgain]:
     * aún puede volver a preguntar (si no, «Dar permiso» abre los ajustes de la app).
     */
    data class CameraDenied(val canAskAgain: Boolean, val replacing: Long? = null) : ProgressAction

    /** El sistema concedió la cámara: se abre para la foto ([replacing], como en [CameraDenied]). */
    data class CameraPermissionGranted(val replacing: Long? = null) : ProgressAction

    /** «Dar permiso» en «Necesitamos tu cámara». */
    data object GrantCameraPermission : ProgressAction

    /** «Ahora no» (o atrás): vuelve a Físico. */
    data object DismissCameraPermission : ProgressAction

    /** La app vuelve al frente (de los ajustes del sistema) con la cámara concedida. */
    data object ResumedWithCameraPermission : ProgressAction

    /** Ninguna app del móvil atiende la cámara ([camera]) o el selector de fotos. */
    data class PhotoAppMissing(val camera: Boolean) : ProgressAction

    /** «Reintentar» del aviso de error al subir: vuelve a subir la foto ya preparada de [path]. */
    data class RetryPhotoUpload(val path: String, val replacing: Long? = null) : ProgressAction

    /** Mantener pulsada una foto: su menú, anclado a [anchor] (D9). */
    data class OpenPhotoMenu(val photo: ProgressPhoto, val anchor: IntRect?) : ProgressAction

    /** Tocar fuera del menú o atrás. */
    data object ClosePhotoMenu : ProgressAction

    /** «Reemplazar foto» del menú: la hoja para elegir la imagen nueva. */
    data object ReplacePhoto : ProgressAction

    /** «Eliminar foto» del menú: el diálogo de confirmar. */
    data object AskDeletePhoto : ProgressAction
    data object DismissDeletePhoto : ProgressAction
    data object ConfirmDeletePhoto : ProgressAction

    /** «Reintentar» del aviso de error al borrar la foto [photoId]. */
    data class RetryDeletePhoto(val photoId: Long) : ProgressAction
}

/** De qué hoja era el guardado que falló (el texto del aviso). */
enum class PhysicalSaveKind { Measures, Composition, Record }

sealed interface ProgressEvent {
    /** Toast de error con «Reintentar» (MTF-01.6). */
    data class SaveFailed(val error: UiError, val kind: PhysicalSaveKind, val update: BodyUpdate) : ProgressEvent

    /** Toast de error al tirar para recargar con los datos ya a la vista (A22) o al pedir un historial. */
    data class RefreshFailed(val error: UiError) : ProgressEvent

    /** Toast de error con «Reintentar» al guardar un objetivo (no dibujado: B6). */
    data class GoalSaveFailed(
        val error: UiError,
        val metric: GoalMetric,
        val target: Double,
        /** El activo cuando falló: si cambia antes del «Reintentar», el reintento ya no vale y se descarta. */
        val previous: ActiveGoal?,
    ) : ProgressEvent

    /** Toast de error con «Reintentar» al borrar un objetivo (no dibujado: B6). */
    data class GoalDeleteFailed(val error: UiError, val deletion: GoalDeletion) : ProgressEvent

    /**
     * Abre la cámara del sistema para que escriba en [target] (pide antes el permiso si hace falta); [replacing], la
     * foto que cambia (vuelve con el resultado).
     */
    data class OpenCamera(val target: String, val replacing: Long? = null) : ProgressEvent

    /** Abre el selector de fotos del sistema (solo imágenes); [replacing], como en [OpenCamera]. */
    data class OpenGallery(val replacing: Long? = null) : ProgressEvent

    /** «Dar permiso» con el sistema aún dispuesto a preguntar: vuelve a pedir la cámara. */
    data object RequestCameraPermission : ProgressEvent

    /** «Dar permiso» con la cámara denegada para siempre: los ajustes de la app en el sistema. */
    data object OpenAppSettings : ProgressEvent

    /**
     * Toast de error de una foto de progreso (no dibujado, H5: B6): el del API o el de la cámara/selector. Con
     * [retryPath], «Reintentar» vuelve a subir ese fichero (fallo pasajero: sin conexión, 408, 429, 5xx).
     */
    data class PhotoFailed(val error: UiError, val retryPath: String? = null, val replacing: Long? = null) : ProgressEvent

    /** Toast «Foto reemplazada» (D9, como iOS). */
    data object PhotoReplaced : ProgressEvent

    /** Toast «Foto eliminada» (D9, como iOS). */
    data object PhotoDeleted : ProgressEvent

    /** Toast de error con «Reintentar» al borrar la foto [photoId]. */
    data class PhotoDeleteFailed(val error: UiError, val photoId: Long) : ProgressEvent
}

/**
 * Progreso (metrics-physical.md MTF-01.1): la sub-pestaña elegida y Físico › Estado físico (M1 Medidas corporales con el
 * IMC, M2 Composición corporal) sobre el API v1 (API·P18). Con el sistema de medida de la sesión ([fetch]) pide su
 * composición (`GET metrics/body-composition`); la altura y el peso del perfil (`GET /api/users/{uid}/personal-info`)
 * cubren lo que la composición no tenga. Recarga al tirar, al reintentar, al volver a la pestaña con datos de
 * más de [STALE_MS] y cuando otra pantalla invalida métricas ([RefreshCoordinator]; el cambio de sistema de medida
 * también las invalida). El perfil no: nada de Físico depende de los HITs ni de la ficha, y escucharlo traía de vuelta
 * el aviso que manda el propio guardado (F12.1). Una invalidación con una carga en vuelo la repite al acabar.
 *
 * Hojas de Medidas y de Composición: los campos se validan con los límites de H6 (B45: «Guardar» desactivado si no
 * valen) y solo se manda lo que cambia, con la grasa en masa (B21). Al guardar bien, se cierra la hoja, la tarjeta pinta
 * los valores nuevos y se recarga; si falla, se cierra, la tarjeta conserva lo anterior y sale el aviso con «Reintentar»
 * (MTF-01.6). Guardar peso o altura cambia también la ficha del perfil: se invalida el perfil con
 * [RefreshReason.Body].
 *
 * Objetivos (M3, MTF-03.x–06.x): el activo de cada métrica llega con la carga (`GET metrics/goals`, uno por métrica) y
 * su progreso lo calcula la app ([GoalProgress], H7). La hoja «Añadir objetivo» pide el objetivo en la unidad de la
 * tarjeta (grasa en %, B21; sin fecha límite, B22) y lo manda con `POST metrics/goals` (el servidor sustituye al activo).
 * El historial se pide al desplegarlo y se borra con el `id` de su fila (`DELETE metrics/goals/{id}`), tras el diálogo;
 * si era el activo, la tarjeta se queda sin objetivo. Los fallos de guardar y borrar salen en un aviso con «Reintentar».
 *
 * Estadísticas (M4, MTF-07.1): el historial de peso, grasa y músculo llega con la carga (`GET
 * metrics/body-composition/history?range=3m`) y la tarjeta agrupa en la app la semana o el mes y el anterior
 * ([EvolutionCardModel], H4). «Más detalles» abre el detalle de la métrica (lo navega la Route). «Añadir registro»
 * (MTF-07.2) abre la hoja de la métrica con la fecha de hoy (B22) y manda solo esa métrica con `POST
 * metrics/body-composition` (la grasa, en masa con el último peso, B21); al guardar, se recarga y el punto nuevo sale
 * en la gráfica (MTF-07.4). Si falla, el aviso con «Reintentar».
 *
 * Evolución visual (M5, MTF-13.x, 14.x): las fotos llegan con la carga (`GET metrics/progress-photos`) y se ordenan de la
 * más antigua a la más reciente. «+» abre la hoja «Añadir foto de progreso»; sus filas abren la cámara o el selector de
 * fotos del sistema (B23: sin pantalla de permiso de galería ni hoja «Galería» propia); negada la cámara, «Necesitamos
 * tu cámara» (MTF-13.6, como Editar perfil: «Dar permiso» vuelve a preguntar o, denegada para siempre, abre los ajustes
 * de la app; al volver con permiso, se abre la cámara). La foto se prepara en local
 * (EXIF, ≤ 2048 px, JPEG ≤ 5 MB) y se sube (`POST metrics/progress-photos`); la nueva entra en la tarjeta en Individual
 * (MTF-13.4). Sin conexión o con un fallo pasajero, el aviso trae «Reintentar» (sube el mismo fichero); los 409
 * (`MET_METRICS_REQUIRED`: sin medida de hoy; `MET_PHOTO_LIMIT_REACHED`: 10 al día) avisan con su texto y sin él. Una
 * subida a la vez. Mantener pulsada una foto abre su menú (D9, sin Figma: como iOS): «Reemplazar foto» (la misma hoja;
 * `PATCH metrics/progress-photos/{id}` conserva la fecha y la composición) y «Eliminar foto» (Dialog Destructive y
 * `DELETE`; si ya no existía, también sale de la tarjeta). Las dos olvidan la imagen cacheada de esa foto y avisan con un
 * Toast; si falla el borrado, con «Reintentar». Ninguna otra pantalla enseña las fotos: no se invalida nada más.
 *
 * Objetivos, Estadísticas y Evolución visual fallan por separado ([PhysicalSection]): su «Reintentar» pide solo esa
 * sección ([SectionRetry]).
 *
 * Fuerza vive en su propio ViewModel ([StrengthViewModel]).
 */
@HiltViewModel
class ProgressViewModel @Inject constructor(
    private val metricsRepository: MetricsRepository,
    private val userRepository: UserRepository,
    private val authRepository: AuthRepository,
    private val refreshCoordinator: RefreshCoordinator,
    private val photoRepository: ProgressPhotoRepository,
    private val measureSystems: MeasureSystemStore,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private val _state = MutableStateFlow(ProgressUiState())
    val state: StateFlow<ProgressUiState> = _state.asStateFlow()

    private val _events = Channel<ProgressEvent>(Channel.BUFFERED)
    val events: Flow<ProgressEvent> = _events.receiveAsFlow()

    private var loadJob: Job? = null
    private var lastLoadedAt = 0L

    /** Llegó una invalidación con una carga en vuelo: al acabar, se recarga otra vez en silencio. */
    private var reloadPending = false

    /** Envíos de medidas en vuelo: un «Reintentar» del mismo envío no manda otro mientras dura. */
    private val bodyInFlight = mutableSetOf<BodyUpdate>()

    /** Objetivos que se están guardando (métrica y objetivo): igual que [bodyInFlight]. */
    private val goalsInFlight = mutableSetOf<Pair<GoalMetric, Double>>()

    /** Borrados en vuelo (por `id`). */
    private val deletesInFlight = mutableSetOf<Long>()

    private val goalsRetry = sectionRetry({ it.goals }, { loaded, section -> loaded.copy(goals = section) }) { goalsSection(it) }
    private val statsRetry = sectionRetry({ it.stats }, { loaded, section -> loaded.copy(stats = section) }) { statsSection(it) }
    /**
     * Foto que volvió de la cámara o del selector antes de que hubiera datos (el proceso murió con la cámara abierta y la
     * actividad se recreó): se sube en cuanto llega la carga.
     */
    private var pendingPhoto: Pair<String, Long?>? = null

    /** Borrados de fotos en vuelo (por `id`): un «Reintentar» no manda otro mientras dura. */
    private val photoDeletesInFlight = mutableSetOf<Long>()

    /** Lo último que dijo el sistema al negar la cámara: si aún pregunta o hay que ir a Ajustes. */
    private var canAskCameraAgain = true

    /** La foto que se iba a cambiar cuando se negó la cámara (`null` = una nueva): al volver de Ajustes con permiso. */
    private var cameraReplacing: Long? = null

    private val photosRetry = sectionRetry({ it.photos }, { loaded, section -> loaded.copy(photos = section) }) { photosSection(it) }

    /** Idioma de los textos (separador decimal de los campos). */
    private val locale: Locale get() = Locale.forLanguageTag(context.getString(R.string.ds_language_tag))

    private val data: PhysicalData? get() = (_state.value.physical as? PhysicalContent.Loaded)?.data

    init {
        load(Reload.Full)
        viewModelScope.launch {
            coalescedRefresh(refreshCoordinator.metrics).collect { load(Reload.Silent) }
        }
    }

    fun onAction(action: ProgressAction) {
        when (action) {
            is ProgressAction.SelectTab -> _state.update { it.copy(tab = action.tab, cameraPermission = false) }
            ProgressAction.Appear -> if (System.currentTimeMillis() - lastLoadedAt > STALE_MS) load(Reload.Silent)
            ProgressAction.Refresh -> load(Reload.Pull)
            ProgressAction.Retry -> load(Reload.Full)
            ProgressAction.OpenMeasures -> openMeasures()
            ProgressAction.OpenComposition -> openComposition()
            ProgressAction.CloseSheet -> _state.update { if (it.sheet?.saving == true) it else it.copy(sheet = null) }
            is ProgressAction.OpenGoal -> openGoal(action.metric)
            is ProgressAction.ChangeGoalTarget -> editGoal { it.copy(target = MetricInput.sanitize(action.text) ?: it.target) }
            is ProgressAction.RetryGoal ->
                if (goals?.active?.get(action.metric) == action.previous) sendGoal(action.metric, action.target, fromSheet = false)
            ProgressAction.RetryGoals -> goalsRetry.retry()
            ProgressAction.RetryStats -> statsRetry.retry()
            is ProgressAction.SelectStatsRange ->
                _state.update { it.copy(statsRanges = it.statsRanges + (action.metric to action.range)) }
            is ProgressAction.OpenEvolution -> Unit
            is ProgressAction.OpenRecord -> openRecord(action.metric)
            is ProgressAction.ChangeRecordValue -> editRecord(action.text)
            ProgressAction.RetryPhotos -> photosRetry.retry()
            is ProgressAction.SelectPhotoMode -> _state.update { it.copy(photoView = it.photoView.copy(mode = action.mode)) }
            is ProgressAction.ComparePhoto -> _state.update { it.copy(photoView = it.photoView.select(action.index, photoCount)) }
            ProgressAction.OpenAddPhoto -> openAddPhoto()
            ProgressAction.TakePhoto -> choosePhotoSource { ProgressEvent.OpenCamera(photoRepository.cameraTarget(), it) }
            ProgressAction.ChoosePhoto -> choosePhotoSource { ProgressEvent.OpenGallery(it) }
            is ProgressAction.CameraResult -> if (action.saved) uploadPhoto(photoRepository.cameraTarget(), action.replacing)
            is ProgressAction.PhotoPicked -> uploadPhoto(action.uri, action.replacing)
            is ProgressAction.CameraDenied -> {
                canAskCameraAgain = action.canAskAgain
                cameraReplacing = action.replacing
                _state.update { it.copy(cameraPermission = true) }
            }
            is ProgressAction.CameraPermissionGranted -> openCameraWithPermission(action.replacing)
            ProgressAction.GrantCameraPermission -> _events.trySend(
                if (canAskCameraAgain) ProgressEvent.RequestCameraPermission else ProgressEvent.OpenAppSettings,
            )
            ProgressAction.DismissCameraPermission -> _state.update { it.copy(cameraPermission = false) }
            ProgressAction.ResumedWithCameraPermission ->
                if (_state.value.cameraPermission) openCameraWithPermission(cameraReplacing)
            is ProgressAction.PhotoAppMissing ->
                photoFailed(if (action.camera) R.string.auth_profile_photo_no_camera else R.string.auth_profile_photo_no_gallery)
            is ProgressAction.RetryPhotoUpload -> retryPhoto(action.path, action.replacing)
            is ProgressAction.OpenPhotoMenu ->
                if (action.photo.id != null && data != null) _state.update { it.copy(photoMenu = PhotoMenu(action.photo, action.anchor)) }
            ProgressAction.ClosePhotoMenu -> _state.update { it.copy(photoMenu = null) }
            ProgressAction.ReplacePhoto -> openReplacePhoto()
            ProgressAction.AskDeletePhoto -> _state.update { it.copy(photoMenu = null, photoDeletion = it.photoMenu?.photo) }
            ProgressAction.DismissDeletePhoto -> _state.update { it.copy(photoDeletion = null) }
            ProgressAction.ConfirmDeletePhoto -> _state.value.photoDeletion?.id?.let { id ->
                _state.update { it.copy(photoDeletion = null) }
                deletePhoto(id)
            }
            is ProgressAction.RetryDeletePhoto -> deletePhoto(action.photoId)
            is ProgressAction.ToggleGoalHistory -> toggleHistory(action.metric)
            is ProgressAction.AskDeleteGoal -> askDelete(action.metric, action.entry)
            ProgressAction.DismissDeleteGoal -> _state.update { it.copy(goalDeletion = null) }
            ProgressAction.ConfirmDeleteGoal -> _state.value.goalDeletion?.let { deletion ->
                _state.update { it.copy(goalDeletion = null) }
                deleteGoal(deletion)
            }
            is ProgressAction.RetryDeleteGoal -> deleteGoal(action.deletion)
            is ProgressAction.ChangeHeight -> editMeasures { it.copy(height = MetricInput.sanitize(action.text) ?: it.height) }
            is ProgressAction.ChangeWeight -> editMeasures { it.copy(weight = MetricInput.sanitize(action.text) ?: it.weight) }
            is ProgressAction.ChangeFat -> editComposition { it.copy(fat = MetricInput.sanitize(action.text) ?: it.fat) }
            is ProgressAction.ChangeMuscle ->
                editComposition { it.copy(muscle = MetricInput.sanitize(action.text) ?: it.muscle) }
            ProgressAction.Save -> save()
            is ProgressAction.RetrySave -> if (action.update !in bodyInFlight) send(action.update, action.kind, fromSheet = false)
        }
    }

    private enum class Reload { Full, Pull, Silent }
    /** [restart]: corta la recarga en curso (podría traer lo de antes de un guardado) en vez de dejarla. */
    private fun load(reload: Reload, restart: Boolean = false) {
        if (loadJob?.isActive == true) {
            if (reload == Reload.Silent && !restart) reloadPending = true
            if (reload != Reload.Full && !restart) return
            loadJob?.cancel()
        }
        reloadPending = false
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
                // Las secciones de la carga son más nuevas que las de un reintento en vuelo: que no las pise.
                goalsRetry.cancel()
                statsRetry.cancel()
                photosRetry.cancel()
                _state.update {
                    val old = it.physical as? PhysicalContent.Loaded
                    val goals = when (val fresh = loaded.goals) {
                        // El historial desplegado se queda como estaba (se vuelve a pedir al guardar o borrar).
                        is PhysicalSection.Ready -> {
                            val history = (old?.goals as? PhysicalSection.Ready)?.value?.history.orEmpty()
                            fresh.copy(value = fresh.value.copy(history = history))
                        }
                        else -> fresh.orPrevious(old?.goals, reload)
                    }
                    val stats = loaded.stats.orPrevious(old?.stats, reload)
                    val photos = loaded.photos.orPrevious(old?.photos, reload)
                    it.copy(physical = loaded.copy(goals = goals, stats = stats, photos = photos), refreshing = false)
                }
                pendingPhoto?.let { (source, replacing) ->
                    pendingPhoto = null
                    uploadPhoto(source, replacing)
                }
            }.onFailure { failure ->
                val error = failure.toUiError(context)
                val hasData = data != null
                _state.update {
                    if (hasData) it.copy(refreshing = false) else it.copy(physical = PhysicalContent.Error(error), refreshing = false)
                }
                // Con datos a la vista solo se avisa si lo pidió el usuario (tirar); el refresco silencioso calla.
                if (hasData && reload == Reload.Pull) _events.trySend(ProgressEvent.RefreshFailed(error))
            }
            if (reloadPending) {
                reloadPending = false
                loadJob = null
                load(Reload.Silent)
            }
        }
    }

    /** Una recarga que falla con la sección ya a la vista la conserva (salvo la carga completa, que empieza de cero). */
    private fun <T> PhysicalSection<T>.orPrevious(previous: PhysicalSection<T>?, reload: Reload): PhysicalSection<T> =
        if (this !is PhysicalSection.Ready && previous is PhysicalSection.Ready && reload != Reload.Full) previous else this

    /**
     * El sistema de medida de la sesión ([MeasureSystemStore]; solo si no se sabe, `personal-info` primero: la
     * composición y los objetivos se piden en él, si no llegarían en otra unidad que la de las etiquetas) y, a la vez,
     * la composición y las secciones secundarias. `personal-info` también se pide si la composición no trae altura o
     * peso (los del alta). Si fallan el sistema o la composición, falla la pantalla; si falla una sección, solo ella
     * queda en error.
     */
    private suspend fun fetch(uid: String): Result<PhysicalContent.Loaded> = coroutineScope {
        val known = measureSystems.current
        var info: PersonalInfo? = null
        val system = known ?: userRepository.getPersonalInfo(uid).fold(
            onSuccess = { info = it; MeasureSystem.fromApi(it.measurementSystem) ?: MeasureSystem.Metric },
            onFailure = { return@coroutineScope Result.failure(it) },
        )
        val composition = async { metricsRepository.getBodyComposition(system.apiName) }
        val goals = async { goalsSection(system) }
        val stats = async { statsSection(system) }
        val photos = async { photosSection(system) }
        val data = composition.await().getOrElse { return@coroutineScope Result.failure(it) }
        // Sin altura o peso medidos, los del alta; si esa lectura falla, la pantalla sale con lo que hay.
        if (info == null && PhysicalData.needsProfileFallback(data)) {
            info = userRepository.getPersonalInfo(uid).getOrNull()
        }
        Result.success(PhysicalContent.Loaded(PhysicalData.of(info, data, system), goals.await(), stats.await(), photos.await()))
    }

    /** Las fotos de progreso (`GET metrics/progress-photos`), de la más antigua a la más reciente; si fallan, en error. */
    private suspend fun photosSection(system: MeasureSystem): PhysicalSection<PhysicalPhotos> =
        metricsRepository.getProgressPhotos(system.apiName).fold(
            onSuccess = { PhysicalSection.Ready(PhysicalPhotos.fromApi(it)) },
            onFailure = { PhysicalSection.Error(it.toUiError(context)) },
        )

    /** El objetivo activo de cada métrica (`GET metrics/goals`, uno por métrica); si falla uno, la sección en error. */
    private suspend fun goalsSection(system: MeasureSystem): PhysicalSection<PhysicalGoals> = coroutineScope {
        val requests = GoalMetric.entries.associateWith { async { metricsRepository.getGoal(it.apiKey, system.apiName) } }
        val active = mutableMapOf<GoalMetric, ActiveGoal>()
        for ((metric, request) in requests) {
            val goal = request.await().getOrElse { return@coroutineScope PhysicalSection.Error(it.toUiError(context)) }
            goal?.let { active[metric] = ActiveGoal(it.targetValue, it.reached) }
        }
        PhysicalSection.Ready(PhysicalGoals(active))
    }

    /**
     * El historial de peso, grasa y músculo de los últimos 3 meses (`GET metrics/body-composition/history`, uno por
     * métrica); si falla uno, la sección en error.
     */
    private suspend fun statsSection(system: MeasureSystem): PhysicalSection<PhysicalStats> = coroutineScope {
        val requests = GoalMetric.entries.associateWith {
            async { metricsRepository.getBodyCompositionHistory(it.apiKey, STATS_RANGE, system.apiName) }
        }
        val history = requests.mapValues { (_, request) ->
            request.await().getOrElse { return@coroutineScope PhysicalSection.Error(it.toUiError(context)) }
        }
        PhysicalSection.Ready(PhysicalStats(history))
    }

    /** Un [SectionRetry] sobre el contenido cargado de Físico. */
    private fun <T> sectionRetry(
        read: (PhysicalContent.Loaded) -> PhysicalSection<T>,
        write: (PhysicalContent.Loaded, PhysicalSection<T>) -> PhysicalContent.Loaded,
        fetch: suspend (MeasureSystem) -> PhysicalSection<T>,
    ) = SectionRetry(
        scope = viewModelScope,
        current = { _state.value.physical as? PhysicalContent.Loaded },
        update = { change ->
            _state.update { state ->
                val loaded = state.physical as? PhysicalContent.Loaded ?: return@update state
                state.copy(physical = change(loaded))
            }
        },
        read = read,
        write = write,
        request = { loaded -> suspend { fetch(loaded.data.system) } },
    )

    private val shownGoals: PhysicalSection<PhysicalGoals>?
        get() = (_state.value.physical as? PhysicalContent.Loaded)?.goals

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
            is PhysicalSheet.Goal -> {
                if (!sheet.saving) GoalForm.target(sheet.metric, sheet.target, data)?.let { sendGoal(sheet.metric, it, fromSheet = true) }
                return
            }
            is PhysicalSheet.Record -> {
                if (!sheet.saving) {
                    MetricField.apiValue(sheet.metric, sheet.value, data.system, data.weight)
                        ?.let { send(sheet.metric.bodyUpdate(it), PhysicalSaveKind.Record, fromSheet = true) }
                }
                return
            }
            PhysicalSheet.AddPhoto, is PhysicalSheet.ReplacePhoto, null -> return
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
     * nuevos, se recarga (una sola vez: Físico no escucha el perfil) y, con peso o altura, se invalida la ficha del perfil
     * ([RefreshReason.Body]). Mal: la hoja se cierra y sale el aviso.
     */
    private fun send(update: BodyUpdate, kind: PhysicalSaveKind, fromSheet: Boolean) {
        val system = data?.system ?: return
        if (fromSheet) _state.update { it.copy(sheet = it.sheet?.withSaving()) }
        bodyInFlight += update
        viewModelScope.launch {
            val result = metricsRepository.updateBodyComposition(
                weight = update.weight,
                height = update.height,
                muscle = update.muscle,
                fat = update.fatMass,
                unit = system.apiName,
            )
            result.onSuccess {
                _state.update { state ->
                    val loaded = state.physical as? PhysicalContent.Loaded
                    state.copy(
                        sheet = if (fromSheet) null else state.sheet,
                        physical = loaded?.copy(data = loaded.data.with(update)) ?: state.physical,
                    )
                }
                load(Reload.Silent, restart = true)
                if (update.weight != null || update.height != null) refreshCoordinator.invalidateProfile(RefreshReason.Body)
            }.onFailure { failure ->
                if (fromSheet) _state.update { it.copy(sheet = null) }
                _events.trySend(ProgressEvent.SaveFailed(failure.toUiError(context), kind, update))
            }
        }.invokeOnCompletion { bodyInFlight -= update }
    }

    // Objetivos

    private val goals: PhysicalGoals? get() = (shownGoals as? PhysicalSection.Ready)?.value

    /** Cambia los objetivos si la sección está a la vista (no en carga ni en error). */
    private fun updateGoals(change: (PhysicalGoals) -> PhysicalGoals) = _state.update { state ->
        val loaded = state.physical as? PhysicalContent.Loaded ?: return@update state
        val ready = loaded.goals as? PhysicalSection.Ready ?: return@update state
        state.copy(physical = loaded.copy(goals = PhysicalSection.Ready(change(ready.value))))
    }

    /** La hoja se abre vacía (MTF-03.2), también si ya hay un objetivo: el nuevo sustituye al activo. */
    private fun openGoal(metric: GoalMetric) {
        if (data == null) return
        _state.update { it.copy(sheet = PhysicalSheet.Goal(metric, target = "")) }
    }

    private fun editGoal(change: (PhysicalSheet.Goal) -> PhysicalSheet.Goal) {
        val data = data ?: return
        _state.update { state ->
            val sheet = state.sheet as? PhysicalSheet.Goal ?: return@update state
            if (sheet.saving) {
                state
            } else {
                val edited = change(sheet)
                state.copy(sheet = edited.copy(canSave = GoalForm.target(edited.metric, edited.target, data) != null))
            }
        }
    }

    /**
     * Manda el objetivo [target] (unidad del API). Bien: se cierra la hoja, la tarjeta pinta el objetivo nuevo con su
     * progreso (MTF-03.4), se recarga (una recarga en vuelo traería el de antes) y, si el historial está desplegado, se
     * vuelve a pedir. Mal: se cierra la hoja y sale el aviso. Si ese mismo objetivo ya va en vuelo (un «Reintentar»), la
     * hoja se cierra y el resultado lo da el envío en vuelo.
     */
    private fun sendGoal(metric: GoalMetric, target: Double, fromSheet: Boolean) {
        val system = data?.system ?: return
        val key = metric to target
        if (key in goalsInFlight) {
            if (fromSheet) _state.update { it.copy(sheet = null) }
            return
        }
        val previous = goals?.active?.get(metric)
        goalsInFlight += key
        if (fromSheet) _state.update { it.copy(sheet = it.sheet?.withSaving()) }
        viewModelScope.launch {
            metricsRepository.createGoal(metric.apiKey, target, system.apiName).onSuccess { goal ->
                if (fromSheet) _state.update { it.copy(sheet = null) }
                updateGoals { it.copy(active = it.active + (metric to ActiveGoal(goal.targetValue, goal.reached))) }
                if (goals?.history?.containsKey(metric) == true) fetchHistory(metric)
                load(Reload.Silent, restart = true)
            }.onFailure { failure ->
                if (fromSheet) _state.update { it.copy(sheet = null) }
                _events.trySend(ProgressEvent.GoalSaveFailed(failure.toUiError(context), metric, target, previous))
            }
        }.invokeOnCompletion { goalsInFlight -= key }
    }

    private fun toggleHistory(metric: GoalMetric) {
        val goals = goals ?: return
        if (metric in goals.history) {
            updateGoals { it.copy(history = it.history - metric) }
        } else {
            updateGoals { it.copy(history = it.history + (metric to GoalHistoryState.Loading)) }
            fetchHistory(metric)
        }
    }

    /** Pide el historial de [metric] si sigue desplegado; si falla, se pliega y sale el aviso. */
    private fun fetchHistory(metric: GoalMetric) {
        val system = data?.system ?: return
        viewModelScope.launch {
            metricsRepository.getGoalHistory(metric.apiKey, system.apiName).onSuccess { entries ->
                updateGoals {
                    if (metric in it.history) it.copy(history = it.history + (metric to GoalHistoryState.Loaded(entries))) else it
                }
            }.onFailure { failure ->
                val wasLoading = goals?.history?.get(metric) == GoalHistoryState.Loading
                if (wasLoading) updateGoals { it.copy(history = it.history - metric) }
                _events.trySend(ProgressEvent.RefreshFailed(failure.toUiError(context)))
            }
        }
    }

    private fun askDelete(metric: GoalMetric, entry: GoalHistoryEntry) {
        val id = entry.id ?: return
        _state.update { it.copy(goalDeletion = GoalDeletion(metric, id, active = entry.archivedAt == null)) }
    }

    /**
     * `DELETE metrics/goals/{id}`. Bien (o `MET_GOAL_NOT_FOUND`: ya no estaba): la fila sale del historial (MTF-06.4) y,
     * si era el activo, la tarjeta se queda sin objetivo. Mal: todo sigue igual y sale el aviso con «Reintentar».
     */
    private fun deleteGoal(deletion: GoalDeletion) {
        if (deletion.goalId in deletesInFlight) return
        deletesInFlight += deletion.goalId
        viewModelScope.launch {
            val result = metricsRepository.deleteGoal(deletion.goalId)
            val apiError = result.exceptionOrNull()?.toApiError()
            val gone = apiError?.errorCode == GOAL_NOT_FOUND || apiError?.code == GOAL_NOT_FOUND_CODE
            if (result.isSuccess || gone) {
                updateGoals { goals ->
                    val history = when (val h = goals.history[deletion.metric]) {
                        is GoalHistoryState.Loaded ->
                            goals.history + (deletion.metric to h.copy(entries = h.entries.filterNot { it.id == deletion.goalId }))
                        else -> goals.history
                    }
                    goals.copy(
                        active = if (deletion.active) goals.active - deletion.metric else goals.active,
                        history = history,
                    )
                }
            } else {
                val error = result.exceptionOrNull()!!.toUiError(context, apiError)
                _events.trySend(ProgressEvent.GoalDeleteFailed(error, deletion))
            }
        }.invokeOnCompletion { deletesInFlight -= deletion.goalId }
    }

    // Registros

    /** La hoja se abre vacía con la fecha de hoy (MTF-07.2). */
    private fun openRecord(metric: GoalMetric) {
        if (data == null) return
        _state.update { it.copy(sheet = PhysicalSheet.Record(metric, value = "", date = LocalDate.now())) }
    }

    private fun editRecord(text: String) {
        val data = data ?: return
        _state.update { state ->
            val sheet = state.sheet as? PhysicalSheet.Record ?: return@update state
            if (sheet.saving) return@update state
            val value = MetricInput.sanitize(text) ?: sheet.value
            val canSave = MetricField.apiValue(sheet.metric, value, data.system, data.weight) != null
            state.copy(sheet = sheet.copy(value = value, canSave = canSave))
        }
    }

    private fun PhysicalSheet.withSaving(): PhysicalSheet = when (this) {
        is PhysicalSheet.Measures -> copy(saving = true)
        is PhysicalSheet.Composition -> copy(saving = true)
        is PhysicalSheet.Goal -> copy(saving = true)
        is PhysicalSheet.Record -> copy(saving = true)
        PhysicalSheet.AddPhoto, is PhysicalSheet.ReplacePhoto -> this
    }

    // Fotos de progreso

    private val photoCount: Int
        get() = (((_state.value.physical as? PhysicalContent.Loaded)?.photos as? PhysicalSection.Ready)?.value)?.photos?.size ?: 0

    private fun openAddPhoto() {
        if (data == null) return
        _state.update { if (it.uploadingPhoto) it else it.copy(sheet = PhysicalSheet.AddPhoto) }
    }

    /** «Reemplazar foto» del menú: se cierra y se abre la hoja (no mientras se sube otra: la hoja no se abriría). */
    private fun openReplacePhoto() {
        _state.update { state ->
            val photo = state.photoMenu?.photo ?: return@update state
            if (state.uploadingPhoto) state.copy(photoMenu = null)
            else state.copy(photoMenu = null, sheet = PhysicalSheet.ReplacePhoto(photo))
        }
    }

    /**
     * Una fila de la hoja (añadir o reemplazar): se cierra y se abre la cámara o el selector ([event], con la foto que
     * cambia si es «Reemplazar foto»).
     */
    private fun choosePhotoSource(event: (replacing: Long?) -> ProgressEvent) {
        val replacing = when (val sheet = _state.value.sheet) {
            PhysicalSheet.AddPhoto -> null
            is PhysicalSheet.ReplacePhoto -> sheet.photo.id ?: return
            else -> return
        }
        _state.update { it.copy(sheet = null) }
        _events.trySend(event(replacing))
    }

    /** Cámara concedida: se quita «Necesitamos tu cámara» y se abre la cámara para la foto. */
    private fun openCameraWithPermission(replacing: Long?) {
        _state.update { it.copy(cameraPermission = false) }
        _events.trySend(ProgressEvent.OpenCamera(photoRepository.cameraTarget(), replacing))
    }

    /**
     * Prepara la foto de [source] (cámara o selector) y la sube como nueva o, con [replacing], como la imagen nueva de esa
     * foto; una sola a la vez. Sin datos todavía, la deja pendiente ([pendingPhoto]) hasta que acabe la carga.
     */
    private fun uploadPhoto(source: String, replacing: Long? = null) {
        val system = data?.system ?: run {
            pendingPhoto = source to replacing
            return
        }
        if (_state.value.uploadingPhoto) return
        _state.update { it.copy(uploadingPhoto = true) }
        viewModelScope.launch {
            val path = photoRepository.prepare(source).getOrElse {
                _state.update { state -> state.copy(uploadingPhoto = false) }
                photoFailed(R.string.auth_profile_photo_failed)
                return@launch
            }
            sendPhoto(path, system, replacing)
        }
    }

    /** «Reintentar» de una subida que falló por algo pasajero: la misma foto ya preparada, si sigue en el móvil. */
    private fun retryPhoto(path: String, replacing: Long?) {
        val system = data?.system ?: return
        if (_state.value.uploadingPhoto) return
        _state.update { it.copy(uploadingPhoto = true) }
        viewModelScope.launch {
            if (photoRepository.exists(path)) {
                sendPhoto(path, system, replacing)
            } else {
                _state.update { it.copy(uploadingPhoto = false) }
                photoFailed(R.string.auth_profile_photo_failed)
            }
        }
    }

    /**
     * Sube la foto de [path]. Nueva: entra en la tarjeta como la más reciente y la tarjeta vuelve a Individual
     * (MTF-13.4). Con [replacing]: ocupa el sitio de esa foto (misma fecha), se olvida la imagen cacheada y sale «Foto
     * reemplazada». Si la respuesta no trae la foto, se vuelven a pedir las fotos. Mal: aviso con «Reintentar» solo si es
     * pasajero (entonces el fichero se queda para reintentar; si no, se borra); si la foto a reemplazar ya no existe, se
     * vuelven a pedir las fotos.
     */
    private suspend fun sendPhoto(path: String, system: MeasureSystem, replacing: Long?) {
        val file = File(path)
        val result = if (replacing == null) {
            metricsRepository.uploadProgressPhoto(file, system.apiName)
        } else {
            metricsRepository.replaceProgressPhoto(replacing, file, system.apiName)
        }
        result.onSuccess { photo ->
            photoRepository.delete(path)
            if (replacing != null) photoRepository.forgetImage(replacing)
            _state.update { state ->
                val loaded = state.physical as? PhysicalContent.Loaded
                val ready = loaded?.photos as? PhysicalSection.Ready
                val photos = when {
                    photo == null || ready == null -> null
                    replacing == null -> ready.value.plus(photo)
                    else -> ready.value.replacing(replacing, photo)
                }
                val physical = if (photos != null && loaded != null) loaded.copy(photos = PhysicalSection.Ready(photos)) else state.physical
                val view = if (replacing == null) PhotoView() else state.photoView
                state.copy(physical = physical, photoView = view, uploadingPhoto = false)
            }
            val shown = ((_state.value.physical as? PhysicalContent.Loaded)?.photos as? PhysicalSection.Ready)?.value?.photos
            if (photo == null || shown?.contains(photo) != true) photosRetry.retry()
            if (replacing != null) _events.trySend(ProgressEvent.PhotoReplaced)
        }.onFailure { failure ->
            val apiError = failure.toApiError()
            val transient = if (apiError == null) failure.isOffline() else apiError.httpStatus.isTransient()
            if (!transient) photoRepository.delete(path)
            _state.update { it.copy(uploadingPhoto = false) }
            _events.trySend(
                ProgressEvent.PhotoFailed(
                    failure.toUiError(context, apiError),
                    retryPath = path.takeIf { transient },
                    replacing = replacing.takeIf { transient },
                ),
            )
            if (replacing != null && apiError.isPhotoGone()) photosRetry.retry()
        }
    }

    /**
     * Borra la foto [photoId] (tras el diálogo o desde «Reintentar»). Bien, o si ya no existía: sale de la tarjeta, se
     * olvida su imagen cacheada y «Foto eliminada». Mal: aviso con «Reintentar».
     */
    private fun deletePhoto(photoId: Long) {
        if (photoId in photoDeletesInFlight) return
        photoDeletesInFlight += photoId
        viewModelScope.launch {
            val result = metricsRepository.deleteProgressPhoto(photoId)
            val apiError = result.exceptionOrNull()?.toApiError()
            if (result.isSuccess || apiError.isPhotoGone()) {
                photoRepository.forgetImage(photoId)
                _state.update { state ->
                    val loaded = state.physical as? PhysicalContent.Loaded
                    val ready = loaded?.photos as? PhysicalSection.Ready ?: return@update state
                    val index = ready.value.photos.indexOfFirst { it.id == photoId }
                    if (index < 0) return@update state
                    state.copy(
                        physical = loaded.copy(photos = PhysicalSection.Ready(ready.value.without(photoId))),
                        photoView = state.photoView.without(index),
                    )
                }
                _events.trySend(ProgressEvent.PhotoDeleted)
            } else {
                val error = result.exceptionOrNull()!!.toUiError(context, apiError)
                _events.trySend(ProgressEvent.PhotoDeleteFailed(error, photoId))
            }
        }.invokeOnCompletion { photoDeletesInFlight -= photoId }
    }

    private fun ApiError?.isPhotoGone() =
        this?.errorCode == PHOTO_NOT_FOUND || this?.code == PHOTO_NOT_FOUND_CODE

    private fun photoFailed(message: Int) {
        val error = UiError(context.getString(R.string.common_unexpected_error), context.getString(message))
        _events.trySend(ProgressEvent.PhotoFailed(error))
    }

    private fun Int.isTransient() = this == HTTP_TIMEOUT || this == HTTP_TOO_MANY || this >= HTTP_SERVER_ERROR

    private fun PhysicalData.with(update: BodyUpdate) = copy(
        weight = update.weight ?: weight,
        height = update.height ?: height,
        fatMass = update.fatMass ?: fatMass,
        muscle = update.muscle ?: muscle,
    )

    companion object {
        /** A partir de aquí, volver a la pestaña recarga en silencio. */
        const val STALE_MS = 5 * 60 * 1000L

        /** Ventana del historial de las tarjetas de evolución: cubre el mes en curso y el anterior (M4). */
        const val STATS_RANGE = "3m"

        /** El objetivo que se borra ya no existe (404): para la app, borrado. */
        private const val GOAL_NOT_FOUND = "MET_GOAL_NOT_FOUND"
        private const val GOAL_NOT_FOUND_CODE = 6011

        /** La foto que se borra o se reemplaza ya no existe (404). */
        private const val PHOTO_NOT_FOUND = "MET_PHOTO_NOT_FOUND"
        private const val PHOTO_NOT_FOUND_CODE = 6013

        /** Fallos de subida que se pueden reintentar tal cual. */
        private const val HTTP_TIMEOUT = 408
        private const val HTTP_TOO_MANY = 429
        private const val HTTP_SERVER_ERROR = 500
    }
}
