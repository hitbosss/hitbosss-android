package com.hitbosss.presentation.feature.auth

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hitbosss.R
import com.hitbosss.core.di.DispatchersModule
import com.hitbosss.core.network.UiError
import com.hitbosss.core.network.toApiError
import com.hitbosss.core.network.toUiError
import com.hitbosss.data.local.deviceCountryCodes
import com.hitbosss.domain.model.BodyWeight
import com.hitbosss.domain.model.CompetitorProfile
import com.hitbosss.domain.model.Gender
import com.hitbosss.domain.model.Height
import com.hitbosss.domain.model.HeightUnit
import com.hitbosss.domain.model.WeightUnit
import com.hitbosss.domain.model.ageOn
import com.hitbosss.domain.model.isValidUsername
import com.hitbosss.domain.model.usernameInput
import com.hitbosss.domain.repository.AuthRepository
import com.hitbosss.domain.repository.ProfilePhotoRepository
import com.hitbosss.domain.repository.TermsRepository
import com.hitbosss.domain.repository.UserRepository
import com.hitbosss.domain.repository.UsernameRepository
import com.hitbosss.presentation.feature.settings.CountryData
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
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
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.Locale
import javax.inject.Inject
import javax.inject.Named

/** Lo que dice la línea bajo el nombre (login.md LOG-06.2–06.4 y los estados sin dibujo). */
enum class UsernameStatus {
    /** Vacío o escribiendo (aún no ha pasado la espera): la ayuda. */
    Editing,

    /** Preguntando al API si está libre: la ayuda (sin dibujo; propuesta de login.md). */
    Checking,

    /** No cumple D14 (o el API dijo `USERNAME_INVALID`): el copy del contrato como error. */
    Invalid,

    /** LOG-06.4: libre. «Continuar» se activa. */
    Available,

    /** LOG-06.3: ya lo tiene alguien. */
    Taken,

    /** No se pudo comprobar (sin conexión, demasiadas peticiones, otro fallo): el mensaje, como error. */
    Failed,
}

/** Los pasos de la ficha, en orden (login.md LOG-06.2–06.12). */
enum class ProfileSetupStep { Username, Photo, Country, Gender, BirthDate, Height, Weight }

/**
 * Lo que pinta la ficha de competición (login.md LOG-06.1–06.12 y la hoja LOG-07.3 sobre 06.2).
 *
 * @param username tal cual se escribió (solo `[A-Za-z0-9._]`, como mucho 16); el estilo lo pinta en mayúsculas (B11).
 * @param failureMessage el texto de [UsernameStatus.Failed].
 * @param welcome el modal de bienvenida (LOG-06.1) encima del paso del nombre.
 * @param termsSheet la hoja «Términos y condiciones» (LOG-07.3) encima del paso del nombre, sin el modal: la cuenta no los
 *   aceptó en este móvil (arranque en frío con la hoja a medias, cuenta de otro móvil…).
 * @param legalSheet el texto legal abierto desde un enlace de la hoja; `null` = ninguno.
 * @param photo la ruta de la foto ya preparada (recortada y comprimida, en local hasta guardar la ficha).
 * @param preparingPhoto preparando la foto recién elegida (los botones de la foto no responden).
 * @param countries los países de la rueda (en el idioma de la app); se cargan al llegar al paso del país.
 * @param countryCode el elegido (ISO en mayúsculas); se preselecciona por la región del móvil al llegar al paso.
 * @param countryChosen se eligió en el buscador: la tarjeta pasa a la versión compacta (LOG-06.8).
 * @param countryQuery lo escrito en el buscador; con algo escrito, la lista filtrada sustituye a la rueda (LOG-06.7).
 * @param height, weight lo de las ruedas; `null` hasta llegar a su paso (la tarjeta pinta «—»).
 * @param saving guardando la ficha («Continuar» del peso en carga).
 * @param today el día de hoy en UTC (la edad de la tarjeta; el servidor la calcula igual, D18).
 */
data class ProfileSetupUiState(
    val username: String = "",
    val status: UsernameStatus = UsernameStatus.Editing,
    val failureMessage: String? = null,
    val welcome: Boolean = false,
    val termsSheet: Boolean = false,
    val consent: TermsConsent = TermsConsent(),
    val legalSheet: LegalSheet? = null,
    val step: ProfileSetupStep = ProfileSetupStep.Username,
    val photo: String? = null,
    val preparingPhoto: Boolean = false,
    val countries: List<CountryData.Country> = emptyList(),
    val countryCode: String? = null,
    val countryChosen: Boolean = false,
    val countryQuery: String = "",
    val countryResults: List<CountryData.Country> = emptyList(),
    val gender: Gender? = null,
    val birthDate: LocalDate? = null,
    val datePicker: Boolean = false,
    val height: Height? = null,
    val weight: BodyWeight? = null,
    val saving: Boolean = false,
    val today: LocalDate = LocalDate.now(ZoneOffset.UTC),
) {
    /** LOG-06.4: el nombre está comprobado y libre. */
    val usernameAvailable: Boolean get() = status == UsernameStatus.Available

    /** B45: «Continuar» del paso actual solo con su dato (el nombre, además, comprobado y libre). */
    val canContinue: Boolean
        get() = when (step) {
            ProfileSetupStep.Username -> usernameAvailable
            ProfileSetupStep.Photo -> photo != null && !preparingPhoto
            ProfileSetupStep.Country -> countryCode != null
            ProfileSetupStep.Gender -> gender != null
            ProfileSetupStep.BirthDate -> birthDate != null
            ProfileSetupStep.Height -> height != null
            ProfileSetupStep.Weight -> weight != null
        }

    /** El nombre es el problema (06.3 y formato): el texto y el subrayado van en color de error. */
    val nameError: Boolean get() = status == UsernameStatus.Taken || status == UsernameStatus.Invalid

    /** Con algo escrito en el buscador de país: la lista filtrada (LOG-06.7). */
    val searchingCountry: Boolean get() = countryQuery.isNotBlank()

    /** Años cumplidos de la fecha elegida. */
    val age: Int? get() = birthDate?.let { ageOn(it, today) }

    /** La ficha completa, lista para guardar; `null` mientras falte algo. */
    val profile: CompetitorProfile?
        get() {
            return CompetitorProfile(
                username = username,
                gender = gender ?: return null,
                countryCode = countryCode ?: return null,
                birthDate = birthDate ?: return null,
                height = height ?: return null,
                weight = weight ?: return null,
            )
        }
}

/** Lo que hace el usuario en la ficha. */
sealed interface ProfileSetupAction {
    data class UsernameChanged(val value: String) : ProfileSetupAction

    /** «Continuar» del paso (o «Hecho» del teclado en el nombre). En el peso, guarda la ficha. */
    data object Continue : ProfileSetupAction

    /** El botón del modal de bienvenida: lo cierra y deja el foco en el nombre. */
    data object WelcomeContinue : ProfileSetupAction

    /** Las casillas de la hoja de términos (LOG-07.3). */
    data class PrivacyChanged(val accepted: Boolean) : ProfileSetupAction
    data class TermsChanged(val accepted: Boolean) : ProfileSetupAction

    /** Un enlace a un texto legal de la hoja. */
    data class OpenLegal(val sheet: LegalSheet) : ProfileSetupAction
    data object CloseLegal : ProfileSetupAction

    /** «Continuar» de la hoja: guarda la aceptación y sigue en el modal de bienvenida (nota de LOG-07.4). */
    data object TermsContinue : ProfileSetupAction

    /** «Cerrar» la hoja (o atrás, tocar fuera, deslizar): sin aceptar no se sigue; se cierra la sesión. */
    data object TermsClose : ProfileSetupAction

    /** La flecha o atrás del sistema: al paso anterior; en el nombre (también con el modal abierto), sale de la ficha. */
    data object Back : ProfileSetupAction

    /** LOG-06.5: «Hacer una foto» (cámara del sistema). */
    data object TakePhoto : ProfileSetupAction

    /** LOG-06.5: «Elegir de la galería» (selector de fotos del sistema). */
    data object ChoosePhoto : ProfileSetupAction

    /** La cámara volvió: [saved] = hizo la foto. */
    data class CameraResult(val saved: Boolean) : ProfileSetupAction

    /** Sin permiso de cámara. */
    data object CameraDenied : ProfileSetupAction

    /** Ninguna app del móvil atiende la cámara ([camera]) o el selector de fotos. */
    data class PhotoAppMissing(val camera: Boolean) : ProfileSetupAction

    /** El selector de fotos devolvió [uri]. */
    data class PhotoPicked(val uri: String) : ProfileSetupAction

    /** LOG-06.5: «Ahora no» (sin foto). */
    data object SkipPhoto : ProfileSetupAction

    /** LOG-06.7: lo escrito en el buscador de país. */
    data class CountryQueryChanged(val query: String) : ProfileSetupAction

    /** Un país: [fromSearch] = tocado en la lista del buscador (LOG-06.8); si no, la rueda se paró en él. */
    data class CountrySelected(val code: String, val fromSearch: Boolean) : ProfileSetupAction

    /** LOG-06.9: tocar una tarjeta de género (elige y avanza sola). */
    data class GenderSelected(val gender: Gender) : ProfileSetupAction

    /** LOG-06.10: tocar la fecha abre el selector de fecha del sistema; cerrarlo sin elegir. */
    data object OpenDatePicker : ProfileSetupAction
    data object CloseDatePicker : ProfileSetupAction
    data class BirthDateSelected(val date: LocalDate) : ProfileSetupAction

    /** LOG-06.11 / 06.12: la rueda y el selector de unidad. */
    data class HeightChanged(val value: Int) : ProfileSetupAction
    data class HeightUnitChanged(val unit: HeightUnit) : ProfileSetupAction
    data class WeightChanged(val value: Int) : ProfileSetupAction
    data class WeightUnitChanged(val unit: WeightUnit) : ProfileSetupAction
}

/** Lo de un solo uso que pide la ficha. */
sealed interface ProfileSetupEvent {
    /** Salir de la ficha a Acceso (atrás en el primer paso, como la 3.x; o tras no aceptar los términos). */
    data object Leave : ProfileSetupEvent

    /** Ficha guardada (o la cuenta ya la tenía): a la app. */
    data object Registered : ProfileSetupEvent

    /** Abrir la cámara del sistema para que escriba la foto en [target] (pidiendo antes el permiso si hace falta). */
    data class OpenCamera(val target: String) : ProfileSetupEvent

    /** Abrir el selector de fotos del sistema. */
    data object OpenGallery : ProfileSetupEvent

    /** Toast de error; con [retry], «Reintentar» vuelve a guardar. */
    data class ShowError(val error: UiError, val retry: Boolean = false) : ProfileSetupEvent
}

/**
 * Ficha de competición (login.md LOG-06.1–06.12): el modal de bienvenida, el nombre de usuario con su comprobación en
 * vivo, la foto, el país, el género, la fecha de nacimiento, la altura y el peso; si la cuenta no ha aceptado los términos
 * en este móvil, antes la hoja LOG-07.3. Cada paso se guarda en el estado guardado (sobrevive a la muerte del proceso).
 *
 * Nombre: lo que se escribe se filtra ([usernameInput]); 400 ms después de la última tecla (A21) se valida en local con D14
 * ([isValidUsername]): si no cumple, error de formato sin llamar al API; si cumple, `GET /v2/usernames/{u}/availability`.
 * Cada tecla cancela la espera y la petición anterior, y una respuesta que no es del texto actual no se pinta. Sin conexión,
 * demasiadas peticiones u otro fallo: el mensaje en la línea de ayuda; se reintenta al volver a escribir.
 *
 * Términos: la aceptación se recuerda por cuenta ([TermsRepository], al «Crear cuenta» con correo y al «Continuar» de la
 * hoja de Crear cuenta e Iniciar sesión). Sin ella, la hoja sale aquí; «Continuar» la guarda y abre la bienvenida;
 * «Cerrar» cierra la sesión y sale a Acceso (sin aceptar no se sigue ni queda una sesión a medias).
 *
 * Foto: la cámara o el selector del sistema; la foto se prepara en local ([ProfilePhotoRepository]: derecha, cuadrada,
 * ≤ 1080 px) y el paso avanza solo. País: preseleccionado por la región del móvil (la lista y la región se leen en
 * [defaultDispatcher]). Género: avanza solo tras 220 ms. Altura y peso: un solo sistema de medida, el del peso (B14).
 * «Continuar» del peso guarda con `POST /api/users/{id}` en la unidad declarada ([CompetitorProfile.toCreateUserData]);
 * `USERNAME_TAKEN` vuelve al nombre (06.3). Provisional hasta F3.4c: sin «¡Ficha completa!» y sin subir la foto (el
 * `PATCH personal-info` es de F3.4c).
 */
@HiltViewModel
class ProfileSetupViewModel @Inject constructor(
    private val usernameRepository: UsernameRepository,
    private val authRepository: AuthRepository,
    private val termsRepository: TermsRepository,
    private val userRepository: UserRepository,
    private val photoRepository: ProfilePhotoRepository,
    @ApplicationContext private val context: Context,
    private val savedStateHandle: SavedStateHandle,
    @Named(DispatchersModule.DEFAULT_DISPATCHER) private val defaultDispatcher: CoroutineDispatcher,
) : ViewModel() {

    private val uid: String? = authRepository.currentUser()?.uid

    private val _state: MutableStateFlow<ProfileSetupUiState>
    val state: StateFlow<ProfileSetupUiState>

    private val _events = Channel<ProfileSetupEvent>(Channel.BUFFERED)
    val events: Flow<ProfileSetupEvent> = _events.receiveAsFlow()

    /** La espera y la comprobación del nombre en curso. */
    private var checkJob: Job? = null

    /** La espera antes de avanzar tras elegir el género. */
    private var genderJob: Job? = null

    /** La carga de la lista de países y la región del móvil. */
    private var countryJob: Job? = null

    init {
        val username = savedStateHandle[USERNAME_KEY] ?: ""
        val step = savedStateHandle.get<String>(STEP_KEY)
            ?.let { name -> ProfileSetupStep.entries.firstOrNull { it.name == name } }
            ?: ProfileSetupStep.Username
        val termsSheet = uid != null && !termsRepository.isAccepted(uid)
        _state = MutableStateFlow(
            ProfileSetupUiState(
                username = username,
                // Pasó del nombre con el nombre libre.
                status = if (step != ProfileSetupStep.Username) UsernameStatus.Available else UsernameStatus.Editing,
                welcome = !termsSheet && !welcomeSeen(),
                termsSheet = termsSheet,
                step = step,
                photo = savedStateHandle[PHOTO_KEY],
                countryCode = savedStateHandle[COUNTRY_KEY],
                countryChosen = savedStateHandle[COUNTRY_CHOSEN_KEY] ?: false,
                gender = savedStateHandle.get<String>(GENDER_KEY)?.let(Gender::fromApi),
                birthDate = savedStateHandle.get<Long>(BIRTH_KEY)?.let(LocalDate::ofEpochDay),
                height = savedStateHandle.get<Int>(HEIGHT_KEY)?.let { value ->
                    Height(value, savedStateHandle.get<String>(HEIGHT_UNIT_KEY)?.let(HeightUnit::valueOf) ?: HeightUnit.Cm)
                },
                weight = savedStateHandle.get<Int>(WEIGHT_KEY)?.let { value ->
                    BodyWeight(value, savedStateHandle.get<String>(WEIGHT_UNIT_KEY)?.let(WeightUnit::valueOf) ?: WeightUnit.Kg)
                },
            ),
        )
        state = _state.asStateFlow()
        if (step == ProfileSetupStep.Username && username.isNotEmpty()) check(username)
        if (step == ProfileSetupStep.Country) enterCountry()
    }

    fun onAction(action: ProfileSetupAction) {
        when (action) {
            is ProfileSetupAction.UsernameChanged -> onUsernameChanged(action.value)
            ProfileSetupAction.Continue -> onContinue()
            ProfileSetupAction.WelcomeContinue -> {
                savedStateHandle[WELCOME_SEEN_KEY] = true
                _state.update { it.copy(welcome = false) }
            }
            is ProfileSetupAction.PrivacyChanged ->
                _state.update { it.copy(consent = it.consent.copy(privacy = action.accepted)) }
            is ProfileSetupAction.TermsChanged ->
                _state.update { it.copy(consent = it.consent.copy(terms = action.accepted)) }
            is ProfileSetupAction.OpenLegal -> _state.update { it.copy(legalSheet = action.sheet) }
            ProfileSetupAction.CloseLegal -> _state.update { it.copy(legalSheet = null) }
            ProfileSetupAction.TermsContinue -> {
                val current = _state.value
                if (current.termsSheet && current.consent.accepted) {
                    uid?.let(termsRepository::accept)
                    _state.update { it.copy(termsSheet = false, legalSheet = null, welcome = !welcomeSeen()) }
                }
            }
            ProfileSetupAction.TermsClose -> if (_state.value.termsSheet) leaveWithoutTerms()
            ProfileSetupAction.Back -> onBack()
            ProfileSetupAction.TakePhoto ->
                if (photoActionsEnabled()) _events.trySend(ProfileSetupEvent.OpenCamera(photoRepository.cameraTarget()))
            ProfileSetupAction.ChoosePhoto -> if (photoActionsEnabled()) _events.trySend(ProfileSetupEvent.OpenGallery)
            is ProfileSetupAction.CameraResult -> if (action.saved) preparePhoto(photoRepository.cameraTarget())
            ProfileSetupAction.CameraDenied -> showError(R.string.auth_profile_photo_camera_denied)
            is ProfileSetupAction.PhotoAppMissing ->
                showError(if (action.camera) R.string.auth_profile_photo_no_camera else R.string.auth_profile_photo_no_gallery)
            is ProfileSetupAction.PhotoPicked -> preparePhoto(action.uri)
            ProfileSetupAction.SkipPhoto -> if (photoActionsEnabled()) goTo(ProfileSetupStep.Country)
            is ProfileSetupAction.CountryQueryChanged -> _state.update {
                it.copy(countryQuery = action.query, countryResults = CountryData.search(it.countries, action.query))
            }
            is ProfileSetupAction.CountrySelected -> {
                savedStateHandle[COUNTRY_KEY] = action.code
                if (action.fromSearch) savedStateHandle[COUNTRY_CHOSEN_KEY] = true
                _state.update {
                    if (action.fromSearch) {
                        it.copy(countryCode = action.code, countryChosen = true, countryQuery = "", countryResults = emptyList())
                    } else {
                        it.copy(countryCode = action.code)
                    }
                }
            }
            is ProfileSetupAction.GenderSelected -> {
                savedStateHandle[GENDER_KEY] = action.gender.apiName
                _state.update { it.copy(gender = action.gender) }
                genderJob?.cancel()
                genderJob = viewModelScope.launch {
                    delay(GENDER_ADVANCE_MILLIS)
                    if (_state.value.step == ProfileSetupStep.Gender) goTo(ProfileSetupStep.BirthDate)
                }
            }
            ProfileSetupAction.OpenDatePicker -> _state.update { it.copy(datePicker = true) }
            ProfileSetupAction.CloseDatePicker -> _state.update { it.copy(datePicker = false) }
            is ProfileSetupAction.BirthDateSelected -> {
                savedStateHandle[BIRTH_KEY] = action.date.toEpochDay()
                _state.update { it.copy(birthDate = action.date, datePicker = false) }
            }
            is ProfileSetupAction.HeightChanged -> _state.value.height?.let { setHeight(it.copy(value = action.value)) }
            is ProfileSetupAction.HeightUnitChanged -> _state.value.height?.let { setHeight(it.convertTo(action.unit)) }
            is ProfileSetupAction.WeightChanged -> _state.value.weight?.let { setWeight(it.copy(value = action.value)) }
            is ProfileSetupAction.WeightUnitChanged -> _state.value.weight?.let { setWeight(it.convertTo(action.unit)) }
        }
    }

    private fun onContinue() {
        val current = _state.value
        if (!current.canContinue || current.saving) return
        when (current.step) {
            ProfileSetupStep.Weight -> save()
            else -> goTo(ProfileSetupStep.entries[current.step.ordinal + 1])
        }
    }

    private fun onBack() {
        val current = _state.value
        when {
            current.termsSheet -> leaveWithoutTerms()
            current.saving -> Unit
            current.step == ProfileSetupStep.Username -> _events.trySend(ProfileSetupEvent.Leave)
            // Atrás con algo escrito en el buscador lo vacía y vuelve a la rueda.
            current.step == ProfileSetupStep.Country && current.countryQuery.isNotEmpty() ->
                _state.update { it.copy(countryQuery = "", countryResults = emptyList()) }
            else -> {
                genderJob?.cancel()
                goTo(ProfileSetupStep.entries[current.step.ordinal - 1])
            }
        }
    }

    /** Al paso [step], con lo que necesita al llegar (la lista de países, los valores iniciales de las ruedas). */
    private fun goTo(step: ProfileSetupStep) {
        savedStateHandle[STEP_KEY] = step.name
        _state.update { it.copy(step = step, datePicker = false) }
        when (step) {
            ProfileSetupStep.Country -> enterCountry()
            ProfileSetupStep.Height -> if (_state.value.height == null) setHeight(Height.DEFAULT)
            ProfileSetupStep.Weight -> if (_state.value.weight == null) {
                // B14: decide el peso; de entrada, en el sistema de la altura que se acaba de elegir.
                val unit = if (_state.value.height?.unit == HeightUnit.Ft) WeightUnit.Lbs else WeightUnit.Kg
                setWeight(BodyWeight.default(unit))
            }
            else -> Unit
        }
    }

    /**
     * Carga los países (en el idioma de la app) y, si aún no hay uno, preselecciona el de la región del móvil. Fuera del
     * hilo principal (~250 nombres de país, el orden del idioma y la SIM); hasta que acaba, ni rueda ni «Continuar».
     */
    private fun enterCountry() {
        val current = _state.value
        if (countryJob?.isActive == true || (current.countries.isNotEmpty() && current.countryCode != null)) return
        val locale = Locale.forLanguageTag(context.getString(R.string.ds_language_tag))
        countryJob = viewModelScope.launch {
            val (countries, regions) = withContext(defaultDispatcher) {
                current.countries.ifEmpty { CountryData.countries(locale) } to
                    if (current.countryCode == null) deviceCountryCodes(context) else emptyList()
            }
            val code = _state.value.countryCode
                ?: regions.firstOrNull { region -> countries.any { it.code == region } }
                ?: DEFAULT_COUNTRY
            savedStateHandle[COUNTRY_KEY] = code
            // Lo que se escribió en el buscador mientras cargaba se busca ya, sin esperar a la siguiente tecla.
            _state.update {
                it.copy(countries = countries, countryCode = code, countryResults = CountryData.search(countries, it.countryQuery))
            }
        }
    }

    private fun setHeight(height: Height) {
        savedStateHandle[HEIGHT_KEY] = height.value
        savedStateHandle[HEIGHT_UNIT_KEY] = height.unit.name
        _state.update { it.copy(height = height) }
    }

    private fun setWeight(weight: BodyWeight) {
        savedStateHandle[WEIGHT_KEY] = weight.value
        savedStateHandle[WEIGHT_UNIT_KEY] = weight.unit.name
        _state.update { it.copy(weight = weight) }
    }

    private fun photoActionsEnabled(): Boolean =
        _state.value.step == ProfileSetupStep.Photo && !_state.value.preparingPhoto

    /** Prepara la foto elegida y, si sigue en el paso de la foto, avanza al país (la tarjeta ya la enseña). */
    private fun preparePhoto(source: String) {
        if (_state.value.preparingPhoto) return
        _state.update { it.copy(preparingPhoto = true) }
        viewModelScope.launch {
            photoRepository.prepare(source)
                .onSuccess { path ->
                    savedStateHandle[PHOTO_KEY] = path
                    _state.update { it.copy(photo = path, preparingPhoto = false) }
                    if (_state.value.step == ProfileSetupStep.Photo) goTo(ProfileSetupStep.Country)
                }
                .onFailure {
                    _state.update { it.copy(preparingPhoto = false) }
                    showError(R.string.auth_profile_photo_failed)
                }
        }
    }

    /**
     * Guarda la ficha: `POST /api/users/{id}` con los valores en la unidad declarada (B14). `USERNAME_TAKEN` (alguien lo
     * cogió entre medias) vuelve al nombre en 06.3; `USER_ALREADY_EXISTS` (ya tenía ficha) cuenta como guardada; lo demás,
     * Toast (sin conexión, con «Reintentar»). Provisional hasta F3.4c (la foto y «¡Ficha completa!» son de allí).
     */
    private fun save() {
        val profile = _state.value.profile ?: return
        val uid = uid ?: run {
            showError(null)
            return
        }
        _state.update { it.copy(saving = true) }
        viewModelScope.launch {
            userRepository.createUser(uid, profile.toCreateUserData())
                .onSuccess {
                    _state.update { it.copy(saving = false) }
                    _events.send(ProfileSetupEvent.Registered)
                }
                .onFailure { error ->
                    val apiError = error.toApiError()
                    when {
                        apiError?.errorCode == USERNAME_TAKEN ||
                            apiError?.serverMessage?.contains(USERNAME_TAKEN_MESSAGE, ignoreCase = true) == true -> {
                            checkJob?.cancel()
                            savedStateHandle[STEP_KEY] = ProfileSetupStep.Username.name
                            _state.update {
                                it.copy(
                                    saving = false,
                                    step = ProfileSetupStep.Username,
                                    status = UsernameStatus.Taken,
                                    failureMessage = null,
                                )
                            }
                        }
                        apiError?.errorCode == USER_ALREADY_EXISTS ||
                            apiError?.serverMessage?.contains(USER_EXISTS_MESSAGE, ignoreCase = true) == true -> {
                            _state.update { it.copy(saving = false) }
                            _events.send(ProfileSetupEvent.Registered)
                        }
                        else -> {
                            _state.update { it.copy(saving = false) }
                            val uiError = error.toUiError(context, apiError)
                            _events.send(ProfileSetupEvent.ShowError(uiError, retry = uiError.offline))
                        }
                    }
                }
        }
    }

    /** Toast de error con [message] (o el genérico). */
    private fun showError(message: Int?) {
        val error = UiError(
            title = context.getString(R.string.common_unexpected_error),
            message = context.getString(message ?: R.string.common_unexpected_error_msg),
        )
        _events.trySend(ProfileSetupEvent.ShowError(error))
    }

    private fun onUsernameChanged(raw: String) {
        val name = usernameInput(raw)
        // Un carácter que no vale no cambia nada (ni reinicia la espera).
        if (name == _state.value.username) return
        savedStateHandle[USERNAME_KEY] = name
        _state.update { it.copy(username = name, status = UsernameStatus.Editing, failureMessage = null) }
        checkJob?.cancel()
        if (name.isNotEmpty()) check(name)
    }

    /** Tras la espera: formato en local y, si vale, disponibilidad en el API. */
    private fun check(name: String) {
        checkJob = viewModelScope.launch {
            delay(DEBOUNCE_MILLIS)
            if (!isValidUsername(name)) {
                _state.update { it.copy(status = UsernameStatus.Invalid) }
                return@launch
            }
            _state.update { it.copy(status = UsernameStatus.Checking) }
            val result = usernameRepository.isAvailable(name)
            // `runCatching` del repositorio también atrapa la cancelación: una petición cancelada no se pinta.
            ensureActive()
            if (_state.value.username != name) return@launch
            result.fold(
                onSuccess = { available ->
                    _state.update {
                        it.copy(status = if (available) UsernameStatus.Available else UsernameStatus.Taken)
                    }
                },
                onFailure = { error ->
                    val apiError = error.toApiError()
                    if (apiError?.errorCode == USERNAME_INVALID) {
                        _state.update { it.copy(status = UsernameStatus.Invalid) }
                    } else {
                        val message = error.toUiError(context, apiError, R.string.auth_profile_username_check_failed).message
                        _state.update { it.copy(status = UsernameStatus.Failed, failureMessage = message) }
                    }
                },
            )
        }
    }

    private fun welcomeSeen(): Boolean = savedStateHandle.get<Boolean>(WELCOME_SEEN_KEY) == true

    private fun leaveWithoutTerms() {
        authRepository.signOut()
        _state.update { it.copy(termsSheet = false, legalSheet = null) }
        _events.trySend(ProfileSetupEvent.Leave)
    }

    companion object {
        /** Espera desde la última tecla antes de comprobar el nombre (A21). */
        const val DEBOUNCE_MILLIS = 400L

        /** LOG-06.9: tras tocar un género, el tiempo para que se vea elegido antes de avanzar (propuesta de login.md). */
        const val GENDER_ADVANCE_MILLIS = 220L

        /** País si la región del móvil no da uno de la lista (el de la 3.x). */
        const val DEFAULT_COUNTRY = "ES"

        private const val USERNAME_INVALID = "USERNAME_INVALID"
        private const val USERNAME_TAKEN = "USERNAME_TAKEN"
        private const val USER_ALREADY_EXISTS = "USER_ALREADY_EXISTS"

        /** Mensajes del API anterior a los `errorCode` (como la 3.x). */
        private const val USERNAME_TAKEN_MESSAGE = "Username already exists"
        private const val USER_EXISTS_MESSAGE = "User already exists"

        /** Estado guardado (sobrevive a la muerte del proceso). */
        private const val USERNAME_KEY = "username"
        private const val STEP_KEY = "step"
        private const val WELCOME_SEEN_KEY = "welcomeSeen"
        private const val PHOTO_KEY = "photo"
        private const val COUNTRY_KEY = "country"
        private const val COUNTRY_CHOSEN_KEY = "countryChosen"
        private const val GENDER_KEY = "gender"
        private const val BIRTH_KEY = "birthEpochDay"
        private const val HEIGHT_KEY = "height"
        private const val HEIGHT_UNIT_KEY = "heightUnit"
        private const val WEIGHT_KEY = "weight"
        private const val WEIGHT_UNIT_KEY = "weightUnit"
    }
}
