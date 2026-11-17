package com.hitbosss.presentation.feature.settings

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hitbosss.domain.model.PersonalInfo
import com.hitbosss.domain.repository.UserRepository
import com.hitbosss.domain.usecase.GetCurrentUserUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import com.hitbosss.R
import com.hitbosss.core.network.UiError
import com.hitbosss.core.network.toUiError
import coil.imageLoader
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import kotlin.math.abs
import androidx.compose.foundation.layout.height

/** Sistema de medidas (igual que MeasurementSystem de iOS). */
enum class MeasureSystem(val apiValue: String, val display: String) {
    Metric("metric", "Métrico (Kg, Cm)"),
    Imperial("imperial", "Imperial (Lb, Ft)"),
}

data class EditProfileUiState(
    val isLoading: Boolean = true,
    val fullName: String = "",
    val username: String = "",
    val description: String = "",
    val facebook: String = "",
    val instagram: String = "",
    val tiktok: String = "",
    val x: String = "",
    val gender: String = "male",
    val birthDate: Long? = null,           // millis
    val countryCode: String = "",
    val system: MeasureSystem = MeasureSystem.Metric,
    val weightText: String = "",
    val heightCmText: String = "",
    val heightFeetText: String = "",
    val heightInchesText: String = "",
    val profilePicUrl: String? = null,
    val coverPicUrl: String? = null,
    val profilePicUri: Uri? = null,
    val coverPicUri: Uri? = null,
    val saving: Boolean = false,
    val saved: Boolean = false,
    val error: UiError? = null,
    val original: PersonalInfo? = null,
) {
    val canSave: Boolean get() = hasChanges && fullName.isNotBlank() && username.isNotBlank() && !saving
    val weightUnit: String get() = if (system == MeasureSystem.Metric) "KG" else "LB"

    val hasChanges: Boolean
        get() {
            val o = original ?: return false
            return fullName != o.fullName ||
                username != o.username ||
                description != o.description ||
                gender != o.gender ||
                countryCode != o.countryCode ||
                system.apiValue != o.measurementSystem ||
                (birthDate ?: 0L) / 1000 != o.birthDate ||
                abs((weightText.replace(',', '.').toDoubleOrNull() ?: 0.0) - o.weight.value) > 0.1 ||
                socialsChanged(o) ||
                profilePicUri != null || coverPicUri != null
        }

    private fun socialsChanged(o: PersonalInfo): Boolean {
        fun orig(name: String) = o.socialNetworks.firstOrNull { it.name.equals(name, true) }?.username ?: ""
        return facebook != orig("facebook") || instagram != orig("instagram") ||
            tiktok != orig("tiktok") || x != orig("x")
    }
}

@HiltViewModel
class EditProfileViewModel @Inject constructor(
    private val userRepository: UserRepository,
    @ApplicationContext private val context: Context,
    private val getCurrentUser: GetCurrentUserUseCase,
    private val refreshCoordinator: com.hitbosss.core.RefreshCoordinator,
) : ViewModel() {

    val maxNameLength = 25
    val maxUsernameLength = 16
    val maxDescriptionLength = 150
    val maxSocialLength = 30

    private val _state = MutableStateFlow(EditProfileUiState())
    val state: StateFlow<EditProfileUiState> = _state.asStateFlow()

    init { load() }

    private fun load() {
        val uid = getCurrentUser()?.uid ?: return
        viewModelScope.launch {
            userRepository.getPersonalInfo(uid).onSuccess { p ->
                fun social(name: String) = p.socialNetworks.firstOrNull { it.name.equals(name, true) }?.username ?: ""
                val metric = !p.measurementSystem.equals("imperial", true)
                _state.update {
                    it.copy(
                        isLoading = false,
                        original = p,
                        fullName = p.fullName,
                        username = p.username,
                        description = p.description,
                        gender = p.gender.ifBlank { "male" },
                        birthDate = if (p.birthDate > 0) p.birthDate * 1000 else null,
                        countryCode = p.countryCode,
                        system = if (metric) MeasureSystem.Metric else MeasureSystem.Imperial,
                        weightText = if (p.weight.value > 0) trimNum(p.weight.value) else "",
                        heightCmText = if (metric && p.height.value > 0) p.height.value.toInt().toString() else "",
                        heightFeetText = if (!metric && p.height.value > 0) (p.height.value.toInt() / 12).toString() else "",
                        heightInchesText = if (!metric && p.height.value > 0) (p.height.value.toInt() % 12).toString() else "",
                        facebook = social("facebook"), instagram = social("instagram"),
                        tiktok = social("tiktok"), x = social("x"),
                        profilePicUrl = p.profilePicUrl, coverPicUrl = p.coverPicUrl,
                    )
                }
            }.onFailure { e -> _state.update { it.copy(isLoading = false, error = e.toUiError(context)) } }
        }
    }

    fun onFullName(v: String) { if (v.length <= maxNameLength) _state.update { it.copy(fullName = v) } }
    fun onUsername(v: String) { if (v.length <= maxUsernameLength) _state.update { it.copy(username = v) } }
    fun onDescription(v: String) { if (v.length <= maxDescriptionLength) _state.update { it.copy(description = v) } }
    fun onFacebook(v: String) { if (v.length <= maxSocialLength) _state.update { it.copy(facebook = v) } }
    fun onInstagram(v: String) { if (v.length <= maxSocialLength) _state.update { it.copy(instagram = v) } }
    fun onTiktok(v: String) { if (v.length <= maxSocialLength) _state.update { it.copy(tiktok = v) } }
    fun onX(v: String) { if (v.length <= maxSocialLength) _state.update { it.copy(x = v) } }
    fun onGender(g: String) = _state.update { it.copy(gender = g) }
    fun onBirthDate(millis: Long) = _state.update { it.copy(birthDate = millis) }
    fun onCountry(code: String) = _state.update { it.copy(countryCode = code) }
    // Al cambiar de unidad hay que RECONVERTIR los campos: si no, el número viejo (p.ej. 108 kg) se
    // enviaría con la unidad nueva (108 lbs) y el servidor guardaría un peso corrupto → rompe el Wilks.
    fun onSystem(s: MeasureSystem) = _state.update { st ->
        if (s == st.system) return@update st
        if (s == MeasureSystem.Imperial) {
            val kg = st.weightText.replace(',', '.').toDoubleOrNull()
            val totalIn = st.heightCmText.toIntOrNull()?.let { it / 2.54 }
            st.copy(
                system = s,
                weightText = kg?.let { round1(it * 2.20462) } ?: "",
                heightCmText = "",
                heightFeetText = totalIn?.let { (it.toInt() / 12).toString() } ?: "",
                heightInchesText = totalIn?.let { (it.toInt() % 12).toString() } ?: "",
            )
        } else {
            val lbs = st.weightText.replace(',', '.').toDoubleOrNull()
            val totalIn = (st.heightFeetText.toIntOrNull() ?: 0) * 12 + (st.heightInchesText.toIntOrNull() ?: 0)
            st.copy(
                system = s,
                weightText = lbs?.let { round1(it / 2.20462) } ?: "",
                heightCmText = totalIn.takeIf { it > 0 }?.let { (it * 2.54).toInt().toString() } ?: "",
                heightFeetText = "",
                heightInchesText = "",
            )
        }
    }
    fun onWeight(v: String) = _state.update { it.copy(weightText = v.filter { c -> c.isDigit() || c == '.' || c == ',' }) }
    fun onHeightCm(v: String) = _state.update { it.copy(heightCmText = v.filter { c -> c.isDigit() }) }
    fun onHeightFeet(v: String) = _state.update { it.copy(heightFeetText = v.filter { c -> c.isDigit() }) }
    fun onHeightInches(v: String) = _state.update { it.copy(heightInchesText = v.filter { c -> c.isDigit() }) }
    fun onProfilePicked(uri: Uri) = _state.update { it.copy(profilePicUri = uri) }
    fun onCoverPicked(uri: Uri) = _state.update { it.copy(coverPicUri = uri) }
    fun clearError() = _state.update { it.copy(error = null) }

    fun save() {
        val s = _state.value
        val o = s.original ?: return
        val uid = getCurrentUser()?.uid ?: return
        if (!s.canSave) return
        viewModelScope.launch {
            _state.update { it.copy(saving = true, error = null) }

            val weight = s.weightText.replace(',', '.').toDoubleOrNull() ?: 0.0
            val height = if (s.system == MeasureSystem.Metric) {
                (s.heightCmText.toIntOrNull() ?: 0).toDouble()
            } else {
                ((s.heightFeetText.toIntOrNull() ?: 0) * 12 + (s.heightInchesText.toIntOrNull() ?: 0)).toDouble()
            }

            val fields = buildMap {
                if (s.fullName != o.fullName) put("fullName", s.fullName.trim())
                if (s.username != o.username) put("username", s.username.trim())
                if (s.countryCode != o.countryCode) put("countryCode", s.countryCode)
                if (s.description != o.description) put("description", s.description)
                if (s.gender != o.gender) put("gender", s.gender)
                if (weight > 0) put("weight", trimNum(weight))
                if (height > 0) put("height", height.toInt().toString())
                put("unit", s.system.apiValue)
                if (s.system.apiValue != o.measurementSystem) put("measurementSystem", s.system.apiValue)
                (s.birthDate?.let { it / 1000 } ?: 0L).let { if (it != o.birthDate && it > 0) put("birthDate", it.toString()) }
                buildSocialsJson(s)?.let { put("socialNetworks", it) }
            }

            val profileFile = s.profilePicUri?.let { uriToFile(it, "profile") }
            val coverFile = s.coverPicUri?.let { uriToFile(it, "cover") }

            userRepository.updateProfile(uid, fields, profileFile, coverFile)
                .onSuccess {
                    // Inmediatez en TU perfil: si cambiaste foto/portada, invalida su caché (disco + memoria)
                    // para que se vea la nueva al instante aunque el servidor reutilice la misma URL.
                    // Las fotos del resto NO se tocan: siguen cacheadas (ahorro de peticiones).
                    val changedUrls = listOfNotNull(
                        s.profilePicUrl?.takeIf { s.profilePicUri != null },
                        s.coverPicUrl?.takeIf { s.coverPicUri != null },
                    )
                    if (changedUrls.isNotEmpty()) {
                        val loader = context.imageLoader
                        // Solo las fotos cambiadas: disco + memoria. El resto sigue cacheado (no vaciar todo).
                        changedUrls.forEach { url ->
                            loader.diskCache?.remove(url)
                            loader.memoryCache?.let { mc -> mc.keys.filter { it.key == url }.forEach(mc::remove) }
                        }
                    }
                    refreshCoordinator.invalidateProfile()  // refleja los cambios al volver al perfil
                    _state.update { it.copy(saving = false, saved = true) }
                }
                .onFailure { e -> _state.update { it.copy(saving = false, error = e.toUiError(context)) } }
        }
    }

    /** JSON de redes sociales (igual que iOS: name/url/username) o null si no cambian. */
    private fun buildSocialsJson(s: EditProfileUiState): String? {
        val o = s.original ?: return null
        fun orig(name: String) = o.socialNetworks.firstOrNull { it.name.equals(name, true) }?.username ?: ""
        val changed = s.facebook != orig("facebook") || s.instagram != orig("instagram") ||
            s.tiktok != orig("tiktok") || s.x != orig("x")
        if (!changed) return null
        val items = listOf(
            Triple("instagram", "https://instagram.com/", s.instagram),
            Triple("x", "https://x.com/", s.x),
            Triple("tiktok", "https://tiktok.com/@", s.tiktok),
            Triple("facebook", "https://facebook.com/", s.facebook),
        ).filter { it.third.isNotBlank() }
        // JsonPrimitive escapa comillas/backslash/saltos de línea del username tecleado por el usuario
        // (interpolar el string a mano generaba JSON inválido y el servidor rechazaba el guardado).
        return JsonArray(
            items.map { (name, base, user) ->
                JsonObject(
                    mapOf(
                        "name" to JsonPrimitive(name),
                        "url" to JsonPrimitive("$base$user"),
                        "username" to JsonPrimitive(user),
                    ),
                )
            },
        ).toString()
    }

    private suspend fun uriToFile(uri: Uri, prefix: String): File? = withContext(Dispatchers.IO) {
        runCatching {
            val file = File(context.cacheDir, "${prefix}_${System.currentTimeMillis()}.jpg")
            context.contentResolver.openInputStream(uri)!!.use { input ->
                file.outputStream().use { output -> input.copyTo(output) }
            }
            file
        }.getOrNull()
    }

    private fun trimNum(v: Double): String = if (v % 1.0 == 0.0) v.toInt().toString() else v.toString()
    private fun round1(v: Double): String = trimNum(kotlin.math.round(v * 10) / 10.0)
}
