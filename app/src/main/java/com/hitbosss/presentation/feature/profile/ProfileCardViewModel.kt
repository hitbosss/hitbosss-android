package com.hitbosss.presentation.feature.profile

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hitbosss.core.deeplink.AppLink
import com.hitbosss.core.media.ImageExporter
import com.hitbosss.core.media.PngImage
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** «Guardar» de la hoja del cromo: normal, guardando (PRF-03.2) o guardado hasta cerrar la hoja (PRF-03.3). */
enum class CardSaveState { Idle, Saving, Saved }

/** «Stories» y «WhatsApp» de la hoja del cromo (B26, Q18). */
enum class CardShareApp { Stories, WhatsApp }

/** Para qué se dibuja el cromo a 1080 × 1920: guardarlo en la galería o mandarlo a una app. */
sealed interface CardExport {
    data object Gallery : CardExport
    data class App(val app: CardShareApp) : CardExport
}

/**
 * La hoja Compartir perfil con el cromo (PRF-03.1–03.8).
 *
 * @param username el de tu ficha con la hoja abierta; `null` = cerrada.
 * @param userId tu id: el del enlace que se comparte (F15.18).
 * @param linkCopied «Copiar enlace» ya tocado: el botón dice «Enlace copiado» hasta cerrar la hoja (PRF-03.5).
 * @param sharing el cromo va camino de Stories o WhatsApp: otro toque no lo repite.
 */
data class ProfileCardUiState(
    val username: String? = null,
    val userId: String? = null,
    val save: CardSaveState = CardSaveState.Idle,
    val linkCopied: Boolean = false,
    val sharing: Boolean = false,
) {
    val isOpen: Boolean get() = username != null

    /** El enlace del API de tu perfil (`<api>/deeplink/profile/<userId>`, F15.18). */
    val link: String? get() = userId?.takeIf { isOpen && it.isNotBlank() }?.let { AppLink.profileUrl(it) }
}

sealed interface ProfileCardAction {
    /** El icono Compartir de tu ficha (PRF-03.1). */
    data class Open(val username: String, val userId: String) : ProfileCardAction
    data object Close : ProfileCardAction

    /** «Guardar» (PRF-03.2): se ignora mientras guarda o ya guardado. */
    data object Save : ProfileCardAction

    /** Android 8–9: el permiso de escribir en la galería, denegado (PRF-03.4). */
    data object SavePermissionDenied : ProfileCardAction
    data class ShareTo(val app: CardShareApp) : ProfileCardAction

    /** «Más» (PRF-03.6): la hoja del sistema con el enlace (no el cromo). */
    data object More : ProfileCardAction

    /** «Copiar enlace» (PRF-03.5): el enlace, no el cromo. */
    data object CopyLink : ProfileCardAction

    /** El cromo dibujado para [export]; `null` si no se pudo dibujar. */
    data class Rendered(val export: CardExport, val image: PngImage?) : ProfileCardAction
}

sealed interface ProfileCardEvent {
    /** Dibujar el cromo a 1080 × 1920 y devolverlo con [ProfileCardAction.Rendered]. */
    data class Render(val export: CardExport) : ProfileCardEvent

    /** Háptica de éxito y Toast «Cromo guardado en la galería» (PRF-03.3). */
    data object Saved : ProfileCardEvent

    /** Toast «No se pudo guardar. Reinténtalo»; con el permiso denegado, con la acción «Ajustes» (PRF-03.4, Q19). */
    data class SaveFailed(val permissionDenied: Boolean) : ProfileCardEvent

    /** El cromo ([uri]) a [app] si está instalada o, si no, a la hoja del sistema; a WhatsApp, con el enlace [link]. */
    data class ShareImage(val app: CardShareApp, val uri: Uri, val link: String?) : ProfileCardEvent

    /** No se pudo preparar el cromo para mandarlo: Toast de error. */
    data object ShareFailed : ProfileCardEvent

    /** La hoja de compartir del sistema con el enlace de [username] (`ACTION_SEND`). */
    data class ShareLink(val username: String, val url: String) : ProfileCardEvent

    /** [url] al portapapeles, con háptica de éxito y el Toast «Enlace copiado» hasta Android 12 (Q20). */
    data class CopyLink(val url: String) : ProfileCardEvent
}

/**
 * Compartir tu perfil con el cromo (profile.md PRF-03, C8; B26). El cromo lo dibuja la pantalla (Compose → PNG de
 * 1080 × 1920) cuando se le pide con [ProfileCardEvent.Render]; aquí se guarda en la galería como
 * `hitbosss-cromo-<username>.png` ([profileCardFileName]) o se deja en la caché para mandarlo a Stories o WhatsApp.
 * «Más» y «Copiar enlace» van con el enlace de tu perfil ([ProfileCardUiState.link]), nunca con el cromo.
 */
@HiltViewModel
class ProfileCardViewModel @Inject constructor(
    private val images: ImageExporter,
) : ViewModel() {

    private val _state = MutableStateFlow(ProfileCardUiState())
    val state: StateFlow<ProfileCardUiState> = _state.asStateFlow()

    private val _events = Channel<ProfileCardEvent>(Channel.BUFFERED)
    val events: Flow<ProfileCardEvent> = _events.receiveAsFlow()

    /**
     * Cada apertura de la hoja es una sesión: lo que termina de una sesión anterior (guardar o enviar con la hoja ya
     * cerrada) acaba igual, pero no toca el estado ni avisa en la nueva.
     */
    private var session = 0

    /** El guardado o el envío en curso de esta sesión: un dibujo repetido no lo lanza otra vez. */
    private var saveJob: Job? = null
    private var shareJob: Job? = null

    fun onAction(action: ProfileCardAction) {
        val state = _state.value
        when (action) {
            is ProfileCardAction.Open ->
                newSession(ProfileCardUiState(username = action.username, userId = action.userId))
            ProfileCardAction.Close -> newSession(ProfileCardUiState())
            ProfileCardAction.Save -> {
                if (!state.isOpen || state.save != CardSaveState.Idle) return
                _state.update { it.copy(save = CardSaveState.Saving) }
                _events.trySend(ProfileCardEvent.Render(CardExport.Gallery))
            }
            ProfileCardAction.SavePermissionDenied -> {
                if (!state.isOpen || state.save != CardSaveState.Idle) return
                _events.trySend(ProfileCardEvent.SaveFailed(permissionDenied = true))
            }
            is ProfileCardAction.ShareTo -> {
                if (!state.isOpen || state.sharing) return
                _state.update { it.copy(sharing = true) }
                _events.trySend(ProfileCardEvent.Render(CardExport.App(action.app)))
            }
            ProfileCardAction.More -> {
                val username = state.username ?: return
                val url = state.link ?: return
                _events.trySend(ProfileCardEvent.ShareLink(username, url))
            }
            ProfileCardAction.CopyLink -> {
                val url = state.link ?: return
                _state.update { it.copy(linkCopied = true) }
                _events.trySend(ProfileCardEvent.CopyLink(url))
            }
            is ProfileCardAction.Rendered -> when (val export = action.export) {
                CardExport.Gallery -> save(action.image)
                is CardExport.App -> share(export.app, action.image)
            }
        }
    }

    private fun newSession(state: ProfileCardUiState) {
        session++
        saveJob = null
        shareJob = null
        _state.value = state
    }

    /** Guarda el cromo dibujado como `hitbosss-cromo-<username>.png`. */
    private fun save(image: PngImage?) {
        val state = _state.value
        val username = state.username ?: return
        if (state.save != CardSaveState.Saving || saveJob?.isActive == true) return
        if (image == null) return saveFailed()
        val mine = session
        saveJob = viewModelScope.launch {
            val result = images.saveToGallery(profileCardFileName(username), image)
            if (mine != session) return@launch
            result.fold(
                onSuccess = {
                    _state.update { it.copy(save = CardSaveState.Saved) }
                    _events.trySend(ProfileCardEvent.Saved)
                },
                onFailure = { saveFailed() },
            )
        }
    }

    private fun saveFailed() {
        _state.update { it.copy(save = CardSaveState.Idle) }
        _events.trySend(ProfileCardEvent.SaveFailed(permissionDenied = false))
    }

    /** Deja el cromo en la caché y lo manda a [app]; a WhatsApp, con el enlace. */
    private fun share(app: CardShareApp, image: PngImage?) {
        val username = _state.value.username ?: return
        val link = _state.value.link
        if (!_state.value.sharing || shareJob?.isActive == true) return
        if (image == null) return shareFailed()
        val mine = session
        shareJob = viewModelScope.launch {
            val result = images.shareableUri(profileCardFileName(username), image)
            if (mine != session) return@launch
            result.fold(
                onSuccess = { uri ->
                    _state.update { it.copy(sharing = false) }
                    _events.trySend(ProfileCardEvent.ShareImage(app, uri, link.takeIf { app == CardShareApp.WhatsApp }))
                },
                onFailure = { shareFailed() },
            )
        }
    }

    private fun shareFailed() {
        _state.update { it.copy(sharing = false) }
        _events.trySend(ProfileCardEvent.ShareFailed)
    }
}
