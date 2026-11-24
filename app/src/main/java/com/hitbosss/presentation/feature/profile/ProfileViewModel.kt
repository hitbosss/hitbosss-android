package com.hitbosss.presentation.feature.profile

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hitbosss.R
import com.hitbosss.core.RefreshCoordinator
import com.hitbosss.core.network.UiError
import com.hitbosss.core.network.toUiError
import com.hitbosss.domain.model.ProfileStats
import com.hitbosss.domain.model.ProfileTotals
import com.hitbosss.domain.model.Sport
import com.hitbosss.domain.model.UserSummary
import com.hitbosss.domain.model.WeightUnit
import com.hitbosss.domain.repository.AuthRepository
import com.hitbosss.domain.repository.ProfileRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Deferred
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
import javax.inject.Inject

/** Pestañas de la ficha (C2). Hits y Progreso las pinta F6.2b. */
enum class ProfileTab { Summary, Hits, Progress }

/** Segmentado «KG | HP» de la Ficha de estadísticas (PRF-01.1 / 01.2). */
enum class ProfileStatsMode { Weight, HitPoints }

/**
 * Lo cargado de una ficha: el perfil, sus totales (`ProfileStats`, B34) y el RK de cada disciplina (solo el propio;
 * `null` = sin puesto o no se pudo leer, se pinta «—»).
 */
data class ProfileData(
    val user: UserSummary,
    val totals: ProfileTotals,
    val positions: Map<Sport, Int?>,
)

sealed interface ProfileContent {
    data object Loading : ProfileContent
    data class Error(val error: UiError) : ProfileContent
    data class Loaded(val data: ProfileData) : ProfileContent
}

/**
 * @param ownRoute la pestaña Perfil (`true`) o la ruta del perfil de otro (`false`): decide la cabecera mientras no hay
 *   datos; con datos manda `isOwn` del servidor (profile.md C1).
 * @param refreshing «tirar para recargar» en curso (la ficha sigue a la vista).
 */
data class ProfileUiState(
    val ownRoute: Boolean = true,
    val content: ProfileContent = ProfileContent.Loading,
    val tab: ProfileTab = ProfileTab.Summary,
    val statsMode: ProfileStatsMode = ProfileStatsMode.Weight,
    val refreshing: Boolean = false,
) {
    /** Ficha propia: acciones Compartir · Editar · Ajustes y tabla «Mejores marcas». */
    val isOwn: Boolean get() = (content as? ProfileContent.Loaded)?.data?.user?.isOwn ?: ownRoute
}

sealed interface ProfileAction {
    data class SelectTab(val tab: ProfileTab) : ProfileAction
    data class SelectStatsMode(val mode: ProfileStatsMode) : ProfileAction
    data object Refresh : ProfileAction
    data object Retry : ProfileAction

    /** La pantalla vuelve a verse (al volver a la pestaña): recarga en silencio si los datos son viejos. */
    data object Appear : ProfileAction

    // Navegación: las resuelve la Route.
    data object Share : ProfileAction
    data object EditProfile : ProfileAction
    data object OpenSettings : ProfileAction
    data object Back : ProfileAction
    data class OpenSocial(val url: String) : ProfileAction
}

sealed interface ProfileEvent {
    /** Falló un refresco con la ficha ya cargada (B6: Toast de error). */
    data class ShowError(val error: UiError) : ProfileEvent
}

/**
 * Mi ficha (profile.md PRF-01.1, 01.2) y, hasta F6.3, la ficha de otro competidor (ruta con `userId`). Carga
 * `GET /v2/users/{id}` (unidad del usuario, la decide el servidor) y, en la propia, a la vez el RK de cada disciplina
 * (`ProfileRepository.getOwnOfficialPosition`, B34). Recarga al reintentar, al tirar, al publicar un Hit (solo la propia,
 * [RefreshCoordinator]) y al volver a la pestaña si han pasado [STALE_MS]; una recarga en curso no se repite.
 */
@HiltViewModel
class ProfileViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val profileRepository: ProfileRepository,
    authRepository: AuthRepository,
    refreshCoordinator: RefreshCoordinator,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    /** `userId` de `Routes.UserProfile`; sin él, la pestaña Perfil (el usuario de la sesión). */
    private val routeUserId: String? = savedStateHandle.get<String>(USER_ID)
    private val userId: String? = routeUserId ?: authRepository.currentUser()?.uid

    private val _state = MutableStateFlow(ProfileUiState(ownRoute = routeUserId == null))
    val state: StateFlow<ProfileUiState> = _state.asStateFlow()

    private val _events = Channel<ProfileEvent>(Channel.BUFFERED)
    val events: Flow<ProfileEvent> = _events.receiveAsFlow()

    private var loadJob: Job? = null
    private var lastLoadedAt = 0L

    init {
        load(Reload.Full)
        if (routeUserId == null) {
            viewModelScope.launch { refreshCoordinator.profile.collect { load(Reload.Silent) } }
        }
    }

    fun onAction(action: ProfileAction) {
        when (action) {
            is ProfileAction.SelectTab -> _state.update { it.copy(tab = action.tab) }
            is ProfileAction.SelectStatsMode -> _state.update { it.copy(statsMode = action.mode) }
            ProfileAction.Refresh -> load(Reload.Pull)
            ProfileAction.Retry -> load(Reload.Full)
            ProfileAction.Appear ->
                if (System.currentTimeMillis() - lastLoadedAt > STALE_MS) load(Reload.Silent)
            ProfileAction.Share, ProfileAction.EditProfile, ProfileAction.OpenSettings, ProfileAction.Back,
            is ProfileAction.OpenSocial -> Unit
        }
    }

    private enum class Reload { Full, Pull, Silent }

    private fun load(reload: Reload) {
        if (loadJob?.isActive == true) {
            if (reload != Reload.Full) return
            loadJob?.cancel()
        }
        val uid = userId
        if (uid.isNullOrBlank()) {
            val error = UiError(context.getString(R.string.common_unexpected_error), context.getString(R.string.err_no_session))
            _state.update { it.copy(content = ProfileContent.Error(error)) }
            return
        }
        lastLoadedAt = System.currentTimeMillis()
        when (reload) {
            Reload.Full -> _state.update { it.copy(content = ProfileContent.Loading, refreshing = false) }
            Reload.Pull -> _state.update { it.copy(refreshing = true) }
            Reload.Silent -> Unit
        }
        loadJob = viewModelScope.launch {
            val result = fetch(uid)
            ensureActive()
            result.onSuccess { data ->
                _state.update { it.copy(content = ProfileContent.Loaded(data), refreshing = false) }
            }.onFailure { failure ->
                val error = failure.toUiError(context)
                val hasData = _state.value.content is ProfileContent.Loaded
                _state.update { if (hasData) it.copy(refreshing = false) else it.copy(content = ProfileContent.Error(error), refreshing = false) }
                // Con la ficha a la vista, solo se avisa si lo pidió el usuario (tirar); el refresco silencioso calla.
                if (hasData && reload == Reload.Pull) _events.trySend(ProfileEvent.ShowError(error))
            }
        }
    }

    /** Perfil y, en la propia, los RK a la vez; un RK que falla queda `null` (no tumba la ficha). */
    private suspend fun fetch(uid: String): Result<ProfileData> = coroutineScope {
        val early: Map<Sport, Deferred<Int?>>? = if (routeUserId == null) positionsAsync() else null
        profileRepository.getUser(uid).map { user ->
            val positions = when {
                !user.isOwn -> emptyMap()
                early != null -> early.mapValues { it.value.await() }
                // Mi ficha abierta desde una ruta de perfil (ranking, enlace): el servidor dice que es mía.
                else -> positionsAsync().mapValues { it.value.await() }
            }
            ProfileData(user, ProfileStats.totals(user.bests, user.weightUnit()), positions)
        }.onFailure { early?.values?.forEach { it.cancel() } }
    }

    private fun kotlinx.coroutines.CoroutineScope.positionsAsync(): Map<Sport, Deferred<Int?>> =
        Sport.entries.associateWith { sport -> async { profileRepository.getOwnOfficialPosition(sport).getOrNull() } }

    companion object {
        const val USER_ID = "userId"

        /** Datos viejos al volver a la pestaña (como la 3.x). */
        const val STALE_MS = 5 * 60 * 1000L
    }
}

/** Unidad de los totales: la de los `bests` (la de la petición) o, sin marcas, la del peso del usuario. */
private fun UserSummary.weightUnit(): WeightUnit = bests.firstOrNull()?.total?.unit ?: weight?.unit ?: WeightUnit.Kg
