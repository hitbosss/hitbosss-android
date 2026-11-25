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
import com.hitbosss.domain.repository.WhatsNewRepository
import com.hitbosss.presentation.feature.legal.LegalSheet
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
import java.io.File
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
 * @param created la ficha ya está en el servidor (`POST /api/users/{id}` hecho, o la cuenta ya la tenía) y falta el
 *   `PATCH personal-info` (el sistema de medida, que el alta no guarda, y la foto): «Continuar» solo repite el PATCH, la
 *   rueda del peso ya no se mueve (lo cambiado no se guardaría) y atrás sigue sin la foto.
 * @param photoFailed la foto no se pudo subir (fallo pasajero): «Continuar» y atrás siguen sin ella; «Reintentar» del
 *   Toast la vuelve a intentar.
 * @param completed guardada del todo: «¡Ficha completa!» (LOG-06.13) encima del paso del peso.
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
    val created: Boolean = false,
    val photoFailed: Boolean = false,
    val completed: Boolean = false,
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

    /** «Reintentar» del Toast de error al guardar: repite lo que falta (el alta o el PATCH), si sigue en el peso. */
    data object RetrySave : ProfileSetupAction

    /** «Aceptar» de «¡Ficha completa!» (LOG-06.13; también atrás o tocar fuera): al Ranking (LOG-06.14). */
    data object EnterApp : ProfileSetupAction
}

/** Lo de un solo uso que pide la ficha. */
sealed interface ProfileSetupEvent {
    /** Salir de la ficha a Acceso (atrás en el primer paso, como la 3.x; o tras no aceptar los términos). */
    data object Leave : ProfileSetupEvent

    /** Ficha guardada y «Aceptar» en «¡Ficha completa!»: al Ranking, sin la ficha en la pila. */
    data object Registered : ProfileSetupEvent

    /** Abrir la cámara del sistema para que escriba la foto en [target] (pidiendo antes el permiso si hace falta). */
    data class OpenCamera(val target: String) : ProfileSetupEvent

    /** Abrir el selector de fotos del sistema. */
    data object OpenGallery : ProfileSetupEvent

    /** Toast de error; con [retry], «Reintentar» ([ProfileSetupAction.RetrySave]) vuelve a guardar lo que falta. */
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
 *
 * Guardado («Continuar» del peso, login.md «Guardado de la ficha», B14): `POST /api/users/{id}` en la unidad declarada
 * ([CompetitorProfile.toCreateUserData]) y después `PATCH /api/users/{id}/personal-info` con el sistema de medida y la
 * foto, si sigue en el móvil; con los dos, la foto preparada se borra y sale «¡Ficha completa!» (LOG-06.13), cuyo «Aceptar»
 * entra en el Ranking. `USERNAME_TAKEN` vuelve al nombre (06.3) y, con otro nombre libre, «Continuar» salta al peso (el
 * resto ya está). `USER_ALREADY_EXISTS` es un alta ya hecha (una respuesta que no llegó, la muerte del proceso entre las
 * dos llamadas); el alta hecha se recuerda en el estado guardado y no se repite. Un PATCH que falla nunca deja al usuario
 * sin entrar: sin foto, la ficha está completa igual; con foto, «Reintentar» (solo el PATCH) si el fallo es pasajero, y
 * «Continuar», atrás o un fallo que no se arregla repitiendo siguen sin la foto con otro PATCH solo con el sistema de
 * medida ([updatePersonalInfo]). Salir de la ficha o entrar en la app borra la foto preparada.
 *
 * Con el alta hecha, las novedades de la actualización quedan vistas ([WhatsNewRepository.markSeen]): quien acaba de
 * crear su ficha es nuevo en la app, como una instalación nueva (B16), y no las ve al entrar en el Ranking.
 */
@HiltViewModel
class ProfileSetupViewModel @Inject constructor(
    private val usernameRepository: UsernameRepository,
    private val authRepository: AuthRepository,
    private val termsRepository: TermsRepository,
    private val userRepository: UserRepository,
    private val photoRepository: ProfilePhotoRepository,
    private val whatsNewRepository: WhatsNewRepository,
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

    /** Ya se pidió entrar en la app (un doble toque en «Aceptar» no navega dos veces). */
    private var entering = false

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
                created = savedStateHandle[CREATED_KEY] ?: false,
                completed = savedStateHandle[COMPLETED_KEY] ?: false,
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
            // Guardando o con el alta hecha, el peso ya va al servidor: la rueda no se mueve (y el PATCH lleva el sistema del alta).
            is ProfileSetupAction.WeightChanged ->
                if (weightEditable()) _state.value.weight?.let { setWeight(it.copy(value = action.value)) }
            is ProfileSetupAction.WeightUnitChanged ->
                if (weightEditable()) _state.value.weight?.let { setWeight(it.convertTo(action.unit)) }
            ProfileSetupAction.RetrySave -> _state.value.let {
                // Solo si sigue en el peso (el usuario pudo volver a la altura tras un fallo del alta).
                if (it.step == ProfileSetupStep.Weight && !it.saving && !it.completed) save()
            }
            ProfileSetupAction.EnterApp -> enterApp()
        }
    }

    private fun onContinue() {
        val current = _state.value
        if (!current.canContinue || current.saving || current.completed) return
        when {
            current.step == ProfileSetupStep.Weight -> if (current.photoFailed) saveWithoutPhoto() else save()
            // Tras USERNAME_TAKEN al guardar el resto de la ficha ya está: con el nombre nuevo, directo al peso.
            current.step == ProfileSetupStep.Username && savedStateHandle.get<Boolean>(RESUME_AT_WEIGHT_KEY) == true -> {
                savedStateHandle.remove<Boolean>(RESUME_AT_WEIGHT_KEY)
                goTo(ProfileSetupStep.Weight)
            }
            else -> goTo(ProfileSetupStep.entries[current.step.ordinal + 1])
        }
    }

    private fun onBack() {
        val current = _state.value
        when {
            current.termsSheet -> leaveWithoutTerms()
            current.completed -> enterApp()
            current.saving -> Unit
            // El alta está hecha y falta el PATCH (la foto no se pudo subir): se sigue sin ella (se pone luego en Editar
            // perfil). A los pasos no se vuelve: lo que se cambiara ya no se guardaría.
            current.created -> saveWithoutPhoto()
            current.step == ProfileSetupStep.Username -> leave()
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

    private fun weightEditable(): Boolean = !_state.value.saving && !_state.value.created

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
     * Guarda la ficha (B14): el alta, si aún no está hecha ([createUser]), y después el `PATCH personal-info`
     * ([updatePersonalInfo]). Con el alta ya hecha (un PATCH que falló, la muerte del proceso entre las dos), solo el PATCH.
     */
    private fun save() {
        val current = _state.value
        val profile = current.profile ?: return
        val uid = uid ?: run {
            showError(null)
            return
        }
        _state.update { it.copy(saving = true) }
        viewModelScope.launch {
            if (!current.created && !createUser(uid, profile)) return@launch
            updatePersonalInfo(uid, profile)
        }
    }

    /**
     * `POST /api/users/{id}` con los valores en la unidad declarada. Devuelve si la ficha ya está en el servidor: creada
     * ahora o antes (`USER_ALREADY_EXISTS`: una respuesta que no llegó, o la muerte del proceso tras el alta); queda
     * apuntado en el estado guardado para no repetirlo. `USERNAME_TAKEN` (alguien lo cogió entre medias) vuelve al nombre en
     * 06.3; lo demás, Toast (sin conexión, con «Reintentar»).
     */
    private suspend fun createUser(uid: String, profile: CompetitorProfile): Boolean {
        val error = userRepository.createUser(uid, profile.toCreateUserData()).exceptionOrNull()
        if (error != null) {
            val apiError = error.toApiError()
            when {
                apiError?.errorCode == USERNAME_TAKEN ||
                    apiError?.serverMessage?.contains(USERNAME_TAKEN_MESSAGE, ignoreCase = true) == true -> {
                    checkJob?.cancel()
                    savedStateHandle[STEP_KEY] = ProfileSetupStep.Username.name
                    savedStateHandle[RESUME_AT_WEIGHT_KEY] = true
                    _state.update {
                        it.copy(saving = false, step = ProfileSetupStep.Username, status = UsernameStatus.Taken, failureMessage = null)
                    }
                    return false
                }
                apiError?.errorCode == USER_ALREADY_EXISTS ||
                    apiError?.serverMessage?.contains(USER_EXISTS_MESSAGE, ignoreCase = true) == true -> Unit
                else -> {
                    _state.update { it.copy(saving = false) }
                    val uiError = error.toUiError(context, apiError)
                    _events.send(ProfileSetupEvent.ShowError(uiError, retry = uiError.offline))
                    return false
                }
            }
        }
        savedStateHandle[CREATED_KEY] = true
        whatsNewRepository.markSeen()
        _state.update { it.copy(created = true) }
        return true
    }

    /**
     * `PATCH /api/users/{id}/personal-info` con el sistema de medida y la foto preparada, si sigue en el móvil (si la caché
     * se vació, sin foto). Con éxito, «¡Ficha completa!» (la foto local se borra al entrar en la app: la tarjeta la sigue
     * enseñando debajo). Si falla, nunca deja al usuario sin entrar (login.md «Guardado», punto 2):
     * - sin foto, la ficha está completa igual (el sistema de medida no se guarda: el alta no lo guarda, hallazgo de backend);
     * - con foto y un fallo pasajero (sin conexión, 5xx, 429), Toast «No hemos podido subir tu foto…» con «Reintentar» (el
     *   PATCH con la foto); «Continuar» y atrás siguen sin ella ([saveWithoutPhoto]);
     * - con foto y un fallo que no se arregla repitiendo (otro 4xx: `UPLOAD_NOT_IMAGE`, `PAYLOAD_TOO_LARGE`…), el mismo aviso
     *   sin «Reintentar» y se sigue sin la foto (se pone luego en Editar perfil).
     */
    private suspend fun updatePersonalInfo(uid: String, profile: CompetitorProfile) {
        val photo = _state.value.photo?.let { path ->
            if (photoRepository.exists(path)) {
                File(path)
            } else {
                forgetPhoto()
                null
            }
        }
        val error = userRepository.updateProfile(uid, profile.personalInfoFields(), photo, null).exceptionOrNull()
        when {
            error == null || photo == null -> complete()
            error.isPassing() -> {
                _state.update { it.copy(saving = false, photoFailed = true) }
                _events.send(ProfileSetupEvent.ShowError(photoNotSaved(), retry = true))
            }
            else -> {
                _events.send(ProfileSetupEvent.ShowError(photoNotSaved()))
                patchWithoutPhoto(uid, profile)
            }
        }
    }

    /** «Continuar» o atrás tras un fallo de la foto (o con el alta hecha y el PATCH sin hacer): se sigue sin la foto. */
    private fun saveWithoutPhoto() {
        val profile = _state.value.profile ?: return
        val uid = uid ?: return
        _state.update { it.copy(saving = true) }
        viewModelScope.launch { patchWithoutPhoto(uid, profile) }
    }

    /**
     * Sin la foto (se borra del móvil; se pone luego en Editar perfil): un PATCH solo con el sistema de medida y la ficha
     * completa salga como salga (sin aviso nuevo: el alta está hecha).
     */
    private suspend fun patchWithoutPhoto(uid: String, profile: CompetitorProfile) {
        photoRepository.clear()
        forgetPhoto()
        userRepository.updateProfile(uid, profile.personalInfoFields(), null, null)
        complete()
    }

    /** Un fallo que puede ir bien al repetir: sin respuesta del servidor (sin conexión, tiempo agotado), 5xx o 429. */
    private fun Throwable.isPassing(): Boolean {
        val status = toApiError()?.httpStatus ?: return true
        return status >= HTTP_SERVER_ERROR || status == HTTP_TOO_MANY_REQUESTS
    }

    /** El aviso de la foto que no se pudo subir (también sin conexión: dice qué falta y cómo arreglarlo luego). */
    private fun photoNotSaved() = UiError(
        title = context.getString(R.string.common_unexpected_error),
        message = context.getString(R.string.auth_profile_photo_upload_failed),
    )

    /** La ficha está guardada: «¡Ficha completa!». */
    private fun complete() {
        savedStateHandle[COMPLETED_KEY] = true
        _state.update { it.copy(saving = false, completed = true) }
    }

    private fun forgetPhoto() {
        savedStateHandle.remove<String>(PHOTO_KEY)
        _state.update { it.copy(photo = null) }
    }

    /** «Aceptar» de «¡Ficha completa!»: al Ranking (una vez). La foto ya está en el servidor: la local se borra. */
    private fun enterApp() {
        if (!_state.value.completed || entering) return
        entering = true
        viewModelScope.launch { photoRepository.clear() }
        _events.trySend(ProfileSetupEvent.Registered)
    }

    /** Sale de la ficha a Acceso sin guardarla; la foto preparada no se queda en el móvil. */
    private fun leave() {
        viewModelScope.launch { photoRepository.clear() }
        _events.trySend(ProfileSetupEvent.Leave)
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
        leave()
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
        private const val CREATED_KEY = "created"
        private const val COMPLETED_KEY = "completed"

        /** `USERNAME_TAKEN` al guardar: con el nombre nuevo, «Continuar» vuelve directo al peso. */
        private const val RESUME_AT_WEIGHT_KEY = "resumeAtWeight"

        private const val HTTP_SERVER_ERROR = 500
        private const val HTTP_TOO_MANY_REQUESTS = 429
    }
}
