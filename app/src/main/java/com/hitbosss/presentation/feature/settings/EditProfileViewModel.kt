package com.hitbosss.presentation.feature.settings

import android.content.Context
import android.util.Log
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import coil.annotation.ExperimentalCoilApi
import coil.imageLoader
import com.hitbosss.R
import com.hitbosss.core.RefreshCoordinator
import com.hitbosss.core.RefreshReason
import com.hitbosss.core.di.DispatchersModule
import com.hitbosss.core.network.toApiError
import com.hitbosss.core.network.toUiError
import com.hitbosss.core.network.UiError
import com.hitbosss.core.network.apiErrorCopy
import com.hitbosss.domain.model.Gender
import com.hitbosss.domain.model.PersonalInfo
import com.hitbosss.domain.model.isValidUsername
import com.hitbosss.domain.model.usernameInput
import com.hitbosss.domain.repository.AuthRepository
import com.hitbosss.domain.repository.ProfilePhotoRepository
import com.hitbosss.domain.repository.UserRepository
import com.hitbosss.domain.repository.UsernameRepository
import com.hitbosss.presentation.feature.auth.UsernameStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import java.io.File
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.Locale
import javax.inject.Inject
import javax.inject.Named

/**
 * Redes que se pueden añadir en Editar perfil (SET-01.4): las 6 del Figma en su orden y después Threads, Snapchat y
 * Telegram (las 9 del catálogo del API, migración 0013). `baseUrl` = la `base_url` del catálogo.
 */
enum class SocialPlatform(val apiName: String, private val baseUrl: String, @StringRes val label: Int) {
    Instagram("instagram", "https://www.instagram.com", R.string.profile_social_instagram),
    TikTok("tiktok", "https://www.tiktok.com", R.string.profile_social_tiktok),
    Facebook("facebook", "https://www.facebook.com", R.string.profile_social_facebook),
    X("x", "https://www.x.com", R.string.profile_social_x),
    YouTube("youtube", "https://www.youtube.com", R.string.profile_social_youtube),
    Strava("strava", "https://www.strava.com/athletes", R.string.profile_social_strava),
    Threads("threads", "https://www.threads.net", R.string.profile_social_threads),
    Snapchat("snapchat", "https://www.snapchat.com/add", R.string.profile_social_snapchat),
    Telegram("telegram", "https://t.me", R.string.profile_social_telegram),
    ;

    /** La URL que se envía con la red (el servidor la rehace con su `base_url`; se manda como iOS). */
    fun url(username: String): String = "$baseUrl/$username"

    companion object {
        fun fromApi(name: String?): SocialPlatform? = entries.firstOrNull { it.apiName.equals(name, ignoreCase = true) }
    }
}

/** Redes por usuario como mucho (el API responde `USER_SOCIALS_LIMIT` con más). */
const val MAX_SOCIALS = 4

/** Una red del formulario: su campo con el usuario sin «@» (la «@» la pinta el campo). */
data class SocialField(val platform: SocialPlatform, val username: String)

/**
 * Lo editable de Editar perfil (SET-01.1). [birthDate] en UTC, como la manda la ficha; [countryCode] en mayúsculas.
 * Las redes, en el orden en que se añadieron (las del servidor primero, en su orden).
 */
data class EditProfileForm(
    val username: String = "",
    val socials: List<SocialField> = emptyList(),
    val gender: Gender? = null,
    val birthDate: LocalDate? = null,
    val countryCode: String = "",
) {
    /** Las redes que se guardarían: las que tienen usuario. Un campo añadido y dejado vacío no cuenta. */
    val savedSocials: List<SocialField> get() = socials.filter { it.username.isNotBlank() }

    /** ¿Guarda lo mismo que [other]? Compara lo que se enviaría (las redes vacías no cuentan). */
    fun sameAs(other: EditProfileForm): Boolean =
        copy(socials = savedSocials) == other.copy(socials = other.savedSocials)
}

/** Hoja abierta encima de Editar perfil. */
enum class EditProfileSheet {
    /** SET-01.2 «Foto principal». */
    Photo,

    /** SET-01.4 «Añadir red social». */
    Social,

    /** Selector de país (sin dibujo en Editar perfil, settings.md Pregunta 9). */
    Country,
}

/**
 * @param original lo que hay guardado; `null` mientras carga o si la carga falló ([loadError]).
 * @param photoUrl la foto guardada (`null` = sin foto).
 * @param newPhoto la foto recién elegida ya preparada en local (recortada y comprimida), sin guardar: anillo rojo.
 * @param removePhoto «Eliminar foto» tocado con una foto guardada (Ajustes 02.3): se pintan las iniciales y al guardar va
 *   `removeProfilePic`. Elegir otra foto lo anula (fichero y `removeProfilePic` a la vez es un 400 del API).
 * @param usernameStatus lo que se sabe del nombre escrito; el propio sin cambios es [UsernameStatus.Available] sin consulta.
 * @param cameraPermission «Necesitamos tu cámara» (Ajustes 01.7) encima del formulario: se negó la cámara al elegir
 *   «Hacer una foto».
 * @param focusSocial red recién añadida cuyo campo debe tomar el foco (la pantalla lo consume con
 *   [EditProfileAction.SocialFocused]).
 * @param today hoy en UTC (límite del selector de fecha).
 */
data class EditProfileUiState(
    val loading: Boolean = true,
    val loadError: UiError? = null,
    val original: EditProfileForm? = null,
    val form: EditProfileForm = EditProfileForm(),
    val photoUrl: String? = null,
    val newPhoto: String? = null,
    val removePhoto: Boolean = false,
    val preparingPhoto: Boolean = false,
    val usernameStatus: UsernameStatus = UsernameStatus.Available,
    val usernameFailure: String? = null,
    val sheet: EditProfileSheet? = null,
    val countries: List<CountryData.Country> = emptyList(),
    val countryQuery: String = "",
    val datePicker: Boolean = false,
    val leaveDialog: Boolean = false,
    val saving: Boolean = false,
    val cameraPermission: Boolean = false,
    val focusSocial: SocialPlatform? = null,
    val today: LocalDate = LocalDate.now(ZoneOffset.UTC),
) {
    /** Hay algo que guardar (lo que activa «¿Salir sin guardar?»). */
    val hasChanges: Boolean
        get() = original != null && (newPhoto != null || removePhoto || !form.sameAs(original))

    /**
     * El atrás del sistema pasa por [EditProfileAction.Back]: hay cambios, una hoja, diálogo o el aviso de la cámara
     * abierto, o se guarda.
     */
    val interceptsBack: Boolean
        get() = hasChanges || sheet != null || datePicker || leaveDialog || saving || cameraPermission

    /** Foto que pinta el avatar: la recién elegida o la guardada (salvo que se vaya a quitar: iniciales). */
    val shownPhoto: String?
        get() = newPhoto ?: photoUrl?.takeIf { it.isNotBlank() && !removePhoto }

    /**
     * «Cambiar foto» y el enlace «Eliminar foto» con foto (guardada o nueva, Ajustes 01.5/02.2); solo «Añadir foto» sin
     * ella (Pregunta 6, Ajustes 02.3).
     */
    val hasPhoto: Boolean get() = shownPhoto != null

    /** El nombre es el problema: borde y texto de error (SET-01.1 Validación). */
    val usernameError: Boolean
        get() = usernameStatus == UsernameStatus.Invalid || usernameStatus == UsernameStatus.Taken ||
            usernameStatus == UsernameStatus.Failed

    /** Redes que aún se pueden añadir (las demás salen «Ya añadida» en la hoja). */
    val addedPlatforms: Set<SocialPlatform> get() = form.socials.map { it.platform }.toSet()

    /** Redes del contador «n de 4» (Ajustes 04): un campo añadido y aún vacío también cuenta, como en el Figma (04.4). */
    val socialCount: Int get() = form.socials.size

    /**
     * Cabe otra red: menos de [MAX_SOCIALS] campos (uno vacío también ocupa su sitio). Si no, sin «Añadir red social» y
     * con el aviso en línea (Ajustes 04.5).
     */
    val canAddSocial: Boolean get() = socialCount < MAX_SOCIALS

    /** La lista de la hoja de país: todos o, buscando, los que coinciden. */
    val countryResults: List<CountryData.Country>
        get() = if (countryQuery.isBlank()) countries else CountryData.search(countries, countryQuery)
}

sealed interface EditProfileAction {
    /** Flecha o atrás del sistema: sin cambios sale; con cambios, SET-01.5. */
    data object Back : EditProfileAction
    data object ConfirmLeave : EditProfileAction
    data object DismissLeave : EditProfileAction

    data class UsernameChanged(val value: String) : EditProfileAction

    data object OpenPhotoSheet : EditProfileAction
    data object ChooseGallery : EditProfileAction
    data object TakePhoto : EditProfileAction

    /** «Eliminar foto» (Ajustes 02.2): iniciales en el avatar; se aplica con «Guardar cambios», sin diálogo. */
    data object RemovePhoto : EditProfileAction
    data class PhotoPicked(val uri: String) : EditProfileAction
    data class CameraResult(val saved: Boolean) : EditProfileAction
    /** El sistema negó la cámara; [canAskAgain]: aún puede volver a preguntar (si no, «Dar permiso» abre Ajustes). */
    data class CameraDenied(val canAskAgain: Boolean) : EditProfileAction

    /** «Dar permiso» en «Necesitamos tu cámara». */
    data object GrantCameraPermission : EditProfileAction

    /** «Ahora no»: vuelve a Editar perfil. */
    data object DismissCameraPermission : EditProfileAction

    /** El sistema dio el permiso al pedirlo: se abre la cámara. */
    data object CameraPermissionGranted : EditProfileAction

    /**
     * La pantalla vuelve al frente con el permiso de cámara (p. ej. desde Ajustes del sistema). Solo abre la cámara si
     * «Necesitamos tu cámara» sigue abierto: tras [CameraPermissionGranted] (que lo cierra) no hace nada, y así la cámara
     * no se abre dos veces.
     */
    data object ResumedWithCameraPermission : EditProfileAction
    data class PhotoAppMissing(val camera: Boolean) : EditProfileAction

    data object OpenSocialSheet : EditProfileAction
    data class AddSocial(val platform: SocialPlatform) : EditProfileAction
    data class SocialChanged(val platform: SocialPlatform, val value: String) : EditProfileAction
    data class RemoveSocial(val platform: SocialPlatform) : EditProfileAction
    data object SocialFocused : EditProfileAction

    data class GenderSelected(val gender: Gender) : EditProfileAction

    data object OpenDatePicker : EditProfileAction
    data object CloseDatePicker : EditProfileAction
    data class BirthDateSelected(val date: LocalDate) : EditProfileAction

    data object OpenCountrySheet : EditProfileAction
    data class CountryQueryChanged(val query: String) : EditProfileAction
    data class CountrySelected(val code: String) : EditProfileAction

    data object CloseSheet : EditProfileAction

    data object Save : EditProfileAction
    data object RetryLoad : EditProfileAction
}

sealed interface EditProfileEvent {
    /** Salir sin guardar (sin cambios, o «No guardar»). */
    data object Leave : EditProfileEvent

    /** Guardado: vuelve al perfil (SET-01.1 Éxito). */
    data object Saved : EditProfileEvent

    /** Cámara del sistema escribiendo en [target] (con el permiso de cámara, que pide la `Route`). */
    data class OpenCamera(val target: String) : EditProfileEvent

    /** Pedir el permiso de cámara otra vez («Dar permiso» con el sistema aún preguntando). */
    data object RequestCameraPermission : EditProfileEvent

    /** Ajustes de la app en el sistema («Dar permiso» con la cámara denegada para siempre). */
    data object OpenAppSettings : EditProfileEvent

    /** Selector de fotos del sistema (SET-01.3: Photo Picker, solo imágenes). */
    data object OpenGallery : EditProfileEvent

    /** Toast de error sin «Reintentar» (la foto, o un guardado que fallaría igual al repetirlo). */
    data class ErrorToast(@StringRes val message: Int) : EditProfileEvent

    /** Toast «No se han podido guardar los cambios» con «Reintentar» (SET-01.1 Error). */
    data object SaveFailed : EditProfileEvent
}

/**
 * Editar perfil (SET-01.1–01.5): carga con `GET personalInformation` (v1), edita foto, nombre, redes, género, fecha de
 * nacimiento y país, y guarda con `PATCH personal-info` solo lo que cambió.
 *
 * - **Nombre** (B11, A21): lo escrito se filtra ([usernameInput]); 400 ms después de la última tecla se valida D14 en local
 *   y, si vale, se pregunta `GET /v2/usernames/{u}/availability` cancelando la anterior. El nombre guardado sin cambios no
 *   se consulta (es el suyo). Guardar con el nombre cambiado y sin comprobar todavía lo comprueba antes de enviar.
 * - **Foto**: galería (Photo Picker) o cámara; se prepara en local ([ProfilePhotoRepository]: derecha, cuadrada, ≤ 1080 px,
 *   JPEG) y se sube como `profilePic` al guardar. «Eliminar foto» (Ajustes 02, API F6.15) descarta la nueva y, si había
 *   una guardada, al guardar manda `removeProfilePic=true` sin fichero; salir sin guardar la conserva. Sin permiso de
 *   cámara, «Necesitamos tu cámara» (Ajustes 01.7): «Dar permiso» lo vuelve a pedir o abre los ajustes del sistema; con
 *   permiso, a la cámara.
 * - **Redes**: la lista completa en `socialNetworks` cuando cambia (el servidor borra las que no vengan; `[]` = ninguna).
 *   La X quita la red entera, también la última (el API ya lo permite: fix v1 de 2026-11-22). Como mucho [MAX_SOCIALS].
 * - **Guardado**: bien → refresca perfil y ranking (nombre, foto, género y país salen en el ranking) y vuelve; 409
 *   `USERNAME_TAKEN` → error en el campo; otro fallo → Toast con «Reintentar» y los datos siguen en pantalla.
 */
@HiltViewModel
class EditProfileViewModel @Inject constructor(
    private val auth: AuthRepository,
    private val users: UserRepository,
    private val usernames: UsernameRepository,
    private val photos: ProfilePhotoRepository,
    private val refresh: RefreshCoordinator,
    @ApplicationContext private val context: Context,
    @Named(DispatchersModule.DEFAULT_DISPATCHER) private val defaultDispatcher: CoroutineDispatcher,
    clock: Clock,
) : ViewModel() {

    private val uid: String? = auth.currentUser()?.uid

    private val _state = MutableStateFlow(EditProfileUiState(today = LocalDate.now(clock.withZone(ZoneOffset.UTC))))
    val state: StateFlow<EditProfileUiState> = _state.asStateFlow()

    private val _events = Channel<EditProfileEvent>(Channel.BUFFERED)
    val events: Flow<EditProfileEvent> = _events.receiveAsFlow()

    private var checkJob: Job? = null
    private var countriesJob: Job? = null

    /** Lo último que dijo el sistema al negar la cámara: si aún pregunta o hay que ir a Ajustes. */
    private var canAskCameraAgain = true

    init {
        load()
    }

    fun onAction(action: EditProfileAction) {
        val current = _state.value
        // Guardando, el formulario no cambia (evita el doble envío y que se guarde otra cosa de la que se ve).
        if (current.saving && action !is EditProfileAction.SocialFocused) return
        when (action) {
            EditProfileAction.Back -> back()
            EditProfileAction.ConfirmLeave -> leave()
            EditProfileAction.DismissLeave -> _state.update { it.copy(leaveDialog = false) }
            is EditProfileAction.UsernameChanged -> onUsernameChanged(action.value)
            EditProfileAction.OpenPhotoSheet -> openSheet(EditProfileSheet.Photo)
            EditProfileAction.ChooseGallery -> photoAction { _events.trySend(EditProfileEvent.OpenGallery) }
            EditProfileAction.TakePhoto -> photoAction { _events.trySend(EditProfileEvent.OpenCamera(photos.cameraTarget())) }
            EditProfileAction.RemovePhoto -> removePhoto()
            is EditProfileAction.PhotoPicked -> preparePhoto(action.uri)
            is EditProfileAction.CameraResult -> if (action.saved) preparePhoto(photos.cameraTarget())
            is EditProfileAction.CameraDenied -> {
                canAskCameraAgain = action.canAskAgain
                _state.update { it.copy(cameraPermission = true) }
            }
            EditProfileAction.GrantCameraPermission -> _events.trySend(
                if (canAskCameraAgain) EditProfileEvent.RequestCameraPermission else EditProfileEvent.OpenAppSettings,
            )
            EditProfileAction.DismissCameraPermission -> _state.update { it.copy(cameraPermission = false) }
            EditProfileAction.CameraPermissionGranted -> openCameraWithPermission()
            EditProfileAction.ResumedWithCameraPermission -> if (current.cameraPermission) openCameraWithPermission()
            is EditProfileAction.PhotoAppMissing -> _events.trySend(
                EditProfileEvent.ErrorToast(
                    if (action.camera) R.string.auth_profile_photo_no_camera else R.string.auth_profile_photo_no_gallery,
                ),
            )
            EditProfileAction.OpenSocialSheet -> if (current.canAddSocial) openSheet(EditProfileSheet.Social)
            is EditProfileAction.AddSocial -> addSocial(action.platform)
            is EditProfileAction.SocialChanged -> updateForm { form ->
                form.copy(
                    socials = form.socials.map {
                        if (it.platform == action.platform) it.copy(username = socialInput(action.value)) else it
                    },
                )
            }
            is EditProfileAction.RemoveSocial -> updateForm { form ->
                form.copy(socials = form.socials.filterNot { it.platform == action.platform })
            }
            EditProfileAction.SocialFocused -> _state.update { it.copy(focusSocial = null) }
            is EditProfileAction.GenderSelected -> updateForm { it.copy(gender = action.gender) }
            EditProfileAction.OpenDatePicker -> if (current.original != null) _state.update { it.copy(datePicker = true) }
            EditProfileAction.CloseDatePicker -> _state.update { it.copy(datePicker = false) }
            is EditProfileAction.BirthDateSelected -> {
                _state.update { it.copy(datePicker = false) }
                updateForm { it.copy(birthDate = action.date) }
            }
            EditProfileAction.OpenCountrySheet -> {
                openSheet(EditProfileSheet.Country)
                loadCountries()
            }
            is EditProfileAction.CountryQueryChanged -> _state.update { it.copy(countryQuery = action.query) }
            is EditProfileAction.CountrySelected -> {
                _state.update { it.copy(sheet = null, countryQuery = "") }
                updateForm { it.copy(countryCode = action.code.uppercase(Locale.ROOT)) }
            }
            EditProfileAction.CloseSheet -> _state.update { it.copy(sheet = null, countryQuery = "") }
            EditProfileAction.Save -> save()
            EditProfileAction.RetryLoad -> load()
        }
    }

    // Carga

    private fun load() {
        val uid = uid ?: run {
            _state.update { it.copy(loading = false, loadError = IllegalStateException("sin sesión").toUiError(context)) }
            return
        }
        _state.update { it.copy(loading = true, loadError = null) }
        viewModelScope.launch {
            users.getPersonalInfo(uid)
                .onSuccess { info ->
                    val form = info.toForm()
                    _state.update {
                        it.copy(
                            loading = false,
                            original = form,
                            form = form,
                            photoUrl = info.profilePicUrl?.takeIf { url -> url.isNotBlank() },
                            usernameStatus = UsernameStatus.Available,
                        )
                    }
                }
                .onFailure { error ->
                    Log.w(TAG, "No se pudo cargar el perfil: ${error.javaClass.simpleName}")
                    _state.update { it.copy(loading = false, loadError = error.toUiError(context)) }
                }
        }
    }

    private fun loadCountries() {
        if (_state.value.countries.isNotEmpty() || countriesJob?.isActive == true) return
        val locale = Locale.forLanguageTag(context.getString(R.string.ds_language_tag))
        countriesJob = viewModelScope.launch {
            val countries = withContext(defaultDispatcher) { CountryData.countries(locale) }
            _state.update { it.copy(countries = countries) }
        }
    }

    // Formulario

    private fun updateForm(transform: (EditProfileForm) -> EditProfileForm) {
        if (_state.value.original == null) return
        _state.update { it.copy(form = transform(it.form)) }
    }

    private fun openSheet(sheet: EditProfileSheet) {
        if (_state.value.original == null) return
        _state.update { it.copy(sheet = sheet, countryQuery = "") }
    }

    private fun back() {
        val current = _state.value
        when {
            current.cameraPermission -> _state.update { it.copy(cameraPermission = false) }
            current.sheet != null -> _state.update { it.copy(sheet = null, countryQuery = "") }
            current.hasChanges -> _state.update { it.copy(leaveDialog = true) }
            else -> _events.trySend(EditProfileEvent.Leave)
        }
    }

    private fun leave() {
        checkJob?.cancel()
        _state.update { it.copy(leaveDialog = false) }
        // La foto preparada sin guardar no se queda en el móvil.
        if (_state.value.newPhoto != null) viewModelScope.launch { photos.clear() }
        _events.trySend(EditProfileEvent.Leave)
    }

    private fun openCameraWithPermission() {
        _state.update { it.copy(cameraPermission = false) }
        _events.trySend(EditProfileEvent.OpenCamera(photos.cameraTarget()))
    }

    private fun addSocial(platform: SocialPlatform) {
        val current = _state.value
        // Tocar una red ya añadida no hace nada (settings.md SET-01.4, propuesta): solo cierra la hoja.
        if (platform in current.addedPlatforms) {
            _state.update { it.copy(sheet = null) }
            return
        }
        if (!current.canAddSocial) {
            _state.update { it.copy(sheet = null) }
            return
        }
        _state.update { it.copy(sheet = null, focusSocial = platform) }
        updateForm { it.copy(socials = it.socials + SocialField(platform, "")) }
    }

    // Nombre de usuario

    private fun onUsernameChanged(raw: String) {
        val current = _state.value
        val original = current.original ?: return
        val name = usernameInput(raw)
        if (name == current.form.username) return
        checkJob?.cancel()
        updateForm { it.copy(username = name) }
        if (name == original.username) {
            // El suyo: no se consulta (el servidor lo daría como libre).
            _state.update { it.copy(usernameStatus = UsernameStatus.Available, usernameFailure = null) }
            return
        }
        _state.update { it.copy(usernameStatus = UsernameStatus.Editing, usernameFailure = null) }
        checkJob = viewModelScope.launch {
            delay(DEBOUNCE_MILLIS)
            checkUsername(name)
        }
    }

    /** Formato en local y, si vale, disponibilidad en el API. Devuelve el estado que queda (o `null` si cambió el nombre). */
    private suspend fun checkUsername(name: String): UsernameStatus? {
        if (!isValidUsername(name)) {
            _state.update { it.copy(usernameStatus = UsernameStatus.Invalid, usernameFailure = null) }
            return UsernameStatus.Invalid
        }
        _state.update { it.copy(usernameStatus = UsernameStatus.Checking, usernameFailure = null) }
        val result = usernames.isAvailable(name)
        // `runCatching` del repositorio también atrapa la cancelación: una petición cancelada no se pinta.
        currentCoroutineContext().ensureActive()
        if (_state.value.form.username != name) return null
        val (status, failure) = result.fold(
            onSuccess = { available -> (if (available) UsernameStatus.Available else UsernameStatus.Taken) to null },
            onFailure = { error ->
                val apiError = error.toApiError()
                if (apiError?.errorCode == USERNAME_INVALID) {
                    UsernameStatus.Invalid to null
                } else {
                    UsernameStatus.Failed to error.toUiError(context, apiError, R.string.auth_profile_username_check_failed).message
                }
            },
        )
        _state.update { it.copy(usernameStatus = status, usernameFailure = failure) }
        return status
    }

    // Foto

    private fun photoAction(open: () -> Unit) {
        if (_state.value.preparingPhoto) return
        _state.update { it.copy(sheet = null) }
        open()
    }

    private fun preparePhoto(source: String) {
        if (_state.value.preparingPhoto || _state.value.original == null) return
        _state.update { it.copy(preparingPhoto = true) }
        viewModelScope.launch {
            photos.prepare(source)
                .onSuccess { path ->
                    _state.update { it.copy(newPhoto = path, removePhoto = false, preparingPhoto = false) }
                }
                .onFailure {
                    Log.w(TAG, "No se pudo preparar la foto: ${it.javaClass.simpleName}")
                    _state.update { s -> s.copy(preparingPhoto = false) }
                    _events.trySend(EditProfileEvent.ErrorToast(R.string.auth_profile_photo_failed))
                }
        }
    }

    private fun removePhoto() {
        val current = _state.value
        if (current.original == null || current.preparingPhoto || !current.hasPhoto) return
        val saved = !current.photoUrl.isNullOrBlank()
        _state.update { it.copy(newPhoto = null, removePhoto = saved) }
        // La foto preparada sin guardar no se queda en el móvil.
        if (current.newPhoto != null) viewModelScope.launch { photos.clear() }
    }

    // Guardado

    private fun save() {
        val current = _state.value
        val original = current.original ?: return
        val uid = uid ?: return
        if (current.saving || current.preparingPhoto) return
        if (!current.hasChanges) {
            _events.trySend(EditProfileEvent.Leave)
            return
        }
        // El nombre ya se sabe que no vale: el campo lo dice.
        if (current.usernameStatus == UsernameStatus.Invalid || current.usernameStatus == UsernameStatus.Taken) return
        _state.update { it.copy(saving = true) }
        viewModelScope.launch {
            val name = current.form.username
            if (name != original.username && _state.value.usernameStatus != UsernameStatus.Available) {
                checkJob?.cancel()
                if (checkUsername(name) != UsernameStatus.Available) {
                    _state.update { it.copy(saving = false) }
                    return@launch
                }
            }
            val form = _state.value.form
            val photoPath = _state.value.newPhoto
            val photo = photoPath?.takeIf { photos.exists(it) }?.let(::File)
            // Sin foto nueva (si no, `removePhoto` ya es false): las dos a la vez son un 400 del API.
            val remove = _state.value.removePhoto && photo == null
            val fields = form.changedFields(original).let { if (remove) it + (REMOVE_PROFILE_PIC to "true") else it }
            users.updateProfile(uid, fields, profilePic = photo, coverPic = null)
                .onSuccess {
                    if (photo != null || remove) forgetCachedPhoto(_state.value.photoUrl)
                    if (photo != null) photos.clear()
                    refresh.invalidateProfile(RefreshReason.Info)
                    refresh.invalidateRanking(RefreshReason.Info)
                    _state.update {
                        it.copy(
                            saving = false,
                            original = form,
                            newPhoto = null,
                            removePhoto = false,
                            photoUrl = if (remove) null else it.photoUrl,
                        )
                    }
                    _events.trySend(EditProfileEvent.Saved)
                }
                .onFailure { error ->
                    val apiError = error.toApiError()
                    val taken = apiError?.errorCode == USERNAME_TAKEN ||
                        apiError?.serverMessage?.contains(USERNAME_TAKEN_MESSAGE, ignoreCase = true) == true
                    Log.w(TAG, "No se pudo guardar el perfil: ${error.javaClass.simpleName}")
                    if (taken) {
                        _state.update { it.copy(saving = false, usernameStatus = UsernameStatus.Taken, usernameFailure = null) }
                    } else if (apiError?.errorCode in SOCIALS_ERRORS) {
                        // Reintentar daría lo mismo: se dice qué pasa con las redes y no se ofrece «Reintentar».
                        _state.update { it.copy(saving = false) }
                        _events.trySend(EditProfileEvent.ErrorToast(apiErrorCopy(apiError?.errorCode).message))
                    } else {
                        _state.update { it.copy(saving = false) }
                        _events.trySend(EditProfileEvent.SaveFailed)
                    }
                }
        }
    }

    /**
     * La foto guardada tiene siempre la misma URL v1 (`users/{uid}/photos/profilePic.jpg`): se quita de la caché de Coil
     * para que la nueva se vea al volver aquí. Las del resto de usuarios siguen cacheadas.
     */
    @OptIn(ExperimentalCoilApi::class)
    private fun forgetCachedPhoto(url: String?) {
        if (url.isNullOrBlank()) return
        runCatching {
            val loader = context.imageLoader
            loader.diskCache?.remove(url)
            loader.memoryCache?.let { cache -> cache.keys.filter { it.key == url }.forEach(cache::remove) }
        }
    }

    private companion object {
        const val TAG = "EditProfile"

        /** Espera desde la última tecla antes de comprobar el nombre (A21). */
        const val DEBOUNCE_MILLIS = 400L

        const val USERNAME_INVALID = "USERNAME_INVALID"
        const val USERNAME_TAKEN = "USERNAME_TAKEN"

        /** Campo del `PATCH personal-info` que quita la foto de perfil (API F6.15). */
        const val REMOVE_PROFILE_PIC = "removeProfilePic"

        /** Redes que el servidor no acepta (más de 4; red desconocida, p. ej. sin la migración 0013, o repetida). */
        val SOCIALS_ERRORS = setOf("USER_SOCIALS_LIMIT", "USER_SOCIALS_INVALID")

        /** Mensaje del API anterior a los `errorCode` (como la 3.x). */
        const val USERNAME_TAKEN_MESSAGE = "Username already exists"
    }
}

/** Largo máximo del usuario de una red (el de la 3.x). */
internal const val SOCIAL_MAX_LENGTH = 30

private const val SECONDS_PER_DAY = 86_400L

/** Lo que admite el campo de una red: sin espacios ni la «@» del principio (la pinta el campo), como mucho 30. */
internal fun socialInput(raw: String): String =
    raw.filterNot { it.isWhitespace() }.trimStart('@').take(SOCIAL_MAX_LENGTH)

/**
 * El formulario desde la ficha guardada. La fecha se lee redondeando al día UTC más cercano: la ficha 4.0 la guarda a
 * medianoche UTC y la 3.x pudo guardarla a medianoche local (± unas horas).
 */
internal fun PersonalInfo.toForm(): EditProfileForm = EditProfileForm(
    username = username,
    socials = socialNetworks.mapNotNull { network ->
        SocialPlatform.fromApi(network.name)?.let { SocialField(it, network.username) }
    }.distinctBy { it.platform },
    gender = Gender.fromApi(gender),
    birthDate = birthDate.takeIf { it > 0 }?.let {
        Instant.ofEpochSecond(it + SECONDS_PER_DAY / 2).atZone(ZoneOffset.UTC).toLocalDate()
    },
    countryCode = countryCode.uppercase(Locale.ROOT),
)

/**
 * Las partes de texto del `PATCH personal-info`: solo lo que cambió respecto a [original]. Las redes van completas (JSON
 * `[{name, url, username}]`, `JsonPrimitive` escapa lo que se escriba) cuando cambian; `[]` las quita todas.
 */
internal fun EditProfileForm.changedFields(original: EditProfileForm): Map<String, String> = buildMap {
    if (username != original.username) put("username", username)
    if (gender != original.gender) gender?.let { put("gender", it.apiName) }
    if (birthDate != original.birthDate) birthDate?.let { put("birthDate", (it.toEpochDay() * SECONDS_PER_DAY).toString()) }
    if (countryCode != original.countryCode && countryCode.isNotBlank()) put("countryCode", countryCode)
    if (savedSocials != original.savedSocials) {
        put(
            "socialNetworks",
            JsonArray(
                savedSocials.map { social ->
                    JsonObject(
                        mapOf(
                            "name" to JsonPrimitive(social.platform.apiName),
                            "url" to JsonPrimitive(social.platform.url(social.username)),
                            "username" to JsonPrimitive(social.username),
                        ),
                    )
                },
            ).toString(),
        )
    }
}
