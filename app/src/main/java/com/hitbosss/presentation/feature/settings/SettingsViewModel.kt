package com.hitbosss.presentation.feature.settings

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hitbosss.BuildConfig
import com.hitbosss.core.MeasureSystemStore
import com.hitbosss.core.RefreshCoordinator
import com.hitbosss.core.upload.PendingHitStore
import com.hitbosss.core.upload.UploadScheduler
import com.hitbosss.core.upload.waitsForUser
import com.hitbosss.domain.model.MeasureSystem
import com.hitbosss.domain.model.ThemeMode
import com.hitbosss.domain.repository.AuthRepository
import com.hitbosss.domain.repository.TermsRepository
import com.hitbosss.domain.repository.ThemeRepository
import com.hitbosss.domain.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

/** Diálogo abierto encima de Ajustes. */
sealed interface SettingsDialog {
    /** SET-03.1 «Cambia el idioma». */
    data object Language : SettingsDialog

    /** SET-04.2 «¿Cambiar el sistema de medida?» para pasar a [system]. */
    data class ConfirmSystem(val system: MeasureSystem) : SettingsDialog

    /** SET-12.1 «¿Quieres cerrar sesión?». */
    data object Logout : SettingsDialog

    /** SET-13.1 «¿De verdad quieres eliminar tu cuenta?». */
    data object DeleteAccount : SettingsDialog
}

data class SettingsUiState(
    /** Sistema de medida del usuario; `null` mientras no se sabe (la fila va sin valor). */
    val system: MeasureSystem? = null,
    /** Hits pendientes locales de la cuenta (el Badge de la fila; 0 = sin Badge). */
    val pendingHits: Int = 0,
    val versionName: String = "",
    /** Hoja «Elige sistema de medida» (SET-04.1) abierta. */
    val measureSheet: Boolean = false,
    /** Tema elegido en este móvil (F15.25). */
    val theme: ThemeMode = ThemeMode.System,
    /** Hoja «Elige la apariencia» (F15.25, sin dibujo) abierta. */
    val themeSheet: Boolean = false,
    val dialog: SettingsDialog? = null,
    /** Borrando la cuenta: la pantalla queda bloqueada hasta la respuesta. */
    val deleting: Boolean = false,
    /** Hoja de «Comunidad y ayuda» abierta (SET-09.1, 10.1, 11.1). */
    val sheet: SettingsSheet? = null,
    /** «Copiar» de Compartir app ya tocado: pasa a «Enlace copiado» hasta cerrar la hoja. */
    val inviteCopied: Boolean = false,
    /** «Mensaje de Instagram» en Feedback: solo con la cuenta de HitBosss definida ([INSTAGRAM_DM_ACCOUNT]). */
    val instagram: Boolean = false,
) {
    /** El sistema marcado en la hoja: el recién elegido (a la espera de confirmar) o el actual. */
    val sheetSelection: MeasureSystem?
        get() = (dialog as? SettingsDialog.ConfirmSystem)?.system ?: system
}

sealed interface SettingsAction {
    data object Back : SettingsAction

    // Filas que llevan a otra pantalla (o a otra app); las resuelve la `Route`.
    data object EditProfile : SettingsAction
    data object Privacy : SettingsAction
    data object PendingHits : SettingsAction
    data object ArchivedHits : SettingsAction
    data object Rules : SettingsAction
    data object RecordGuide : SettingsAction
    data object Calculator : SettingsAction

    // Hojas de «Comunidad y ayuda»: las abre el ViewModel; lo que sale a otra app o pantalla, la `Route`.
    data object Feedback : SettingsAction
    data object Support : SettingsAction
    data object Invite : SettingsAction
    data object CloseSheet : SettingsAction
    data object SupportWrite : SettingsAction

    /** «Consultar las reglas»: la hoja ya se ha cerrado; se abre Reglas. */
    data object SupportRules : SettingsAction
    data object FeedbackMail : SettingsAction
    data object FeedbackInstagram : SettingsAction
    data class InviteShare(val target: InviteTarget) : SettingsAction
    data object InviteCopy : SettingsAction

    data object OpenLanguage : SettingsAction
    data object ConfirmLanguage : SettingsAction

    data object OpenMeasureSheet : SettingsAction
    data object CloseMeasureSheet : SettingsAction
    data class SelectSystem(val system: MeasureSystem) : SettingsAction
    data object ConfirmSystem : SettingsAction

    data object OpenThemeSheet : SettingsAction
    data object CloseThemeSheet : SettingsAction

    /** Tema tocado en la hoja: se aplica y se guarda al momento (sin confirmación) y la hoja se cierra. */
    data class SelectTheme(val mode: ThemeMode) : SettingsAction

    /** «Reintentar» del Toast de error: vuelve a guardar [system] sin preguntar. */
    data class RetrySystem(val system: MeasureSystem) : SettingsAction

    data object OpenLogout : SettingsAction
    data object ConfirmLogout : SettingsAction

    data object OpenDeleteAccount : SettingsAction
    data object ConfirmDeleteAccount : SettingsAction

    /** «Reintentar» del Toast de error: repite la eliminación sin volver a preguntar. */
    data object RetryDeleteAccount : SettingsAction

    data object DismissDialog : SettingsAction
}

sealed interface SettingsEvent {
    /** Abrir los ajustes de idioma del sistema ([openLanguageSettings], B24). */
    data object OpenLanguageSettings : SettingsEvent

    /** Sesión cerrada (o cuenta eliminada): a Acceso vaciando la pila. */
    data object LeaveToAccess : SettingsEvent

    /** Toast de error con «Reintentar»: no se pudo guardar [system] (ya se volvió al anterior). */
    data class SystemFailed(val system: MeasureSystem) : SettingsEvent

    /** Toast de error con «Reintentar»: la cuenta sigue activa. */
    data object DeleteFailed : SettingsEvent
}

/**
 * Ajustes (SET-00.1) y lo que se resuelve encima de ella: idioma (SET-03.1), tema (F15.25), sistema de medida (SET-04.1/04.2), las hojas
 * de Soporte, Feedback y Compartir app (SET-09.1–11.1), cerrar sesión (SET-12.1) y eliminar cuenta (SET-13.1).
 *
 * - Sistema de medida: el de la sesión ([MeasureSystemStore], de `/api/login`); solo si no se sabe, `GET
 *   personalInformation`. Al cambiarlo se aplica al momento, se guarda con `PATCH
 *   personal-info` (`measurementSystem` y `unit`, como iOS) y, si falla, vuelve al anterior. Si sale bien, ranking,
 *   perfil y métricas recargan (las lecturas v2 sin `unit` ya llegan en el sistema nuevo).
 * - Tema: local ([ThemeRepository]); elegirlo lo aplica en toda la app al momento (la actividad lo escucha).
 * - Badge: Hits locales de la cuenta que esperan al usuario (los mismos que lista Hits pendientes), en vivo.
 * - Cerrar sesión: Firebase y la cuenta de Google recordada; los Hits pendientes se conservan (son por cuenta).
 * - Eliminar cuenta: `DELETE users/delete/{id}`; si sale bien, borra los Hits pendientes locales de la cuenta y sus
 *   vídeos, lo recordado de ella (términos aceptados) y cierra la sesión.
 */
@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val auth: AuthRepository,
    private val users: UserRepository,
    private val terms: TermsRepository,
    private val store: PendingHitStore,
    private val scheduler: UploadScheduler,
    private val refresh: RefreshCoordinator,
    private val measureSystems: MeasureSystemStore,
    private val themes: ThemeRepository,
) : ViewModel() {

    private val uid: String? = auth.currentUser()?.uid

    private val _state = MutableStateFlow(
        SettingsUiState(
            versionName = BuildConfig.VERSION_NAME,
            instagram = INSTAGRAM_DM_ACCOUNT != null,
            theme = themes.mode.value,
        ),
    )
    val state: StateFlow<SettingsUiState> = _state.asStateFlow()

    private val _events = Channel<SettingsEvent>(Channel.BUFFERED)
    val events: Flow<SettingsEvent> = _events.receiveAsFlow()

    /** El usuario ya ha cambiado el sistema: la primera lectura, si llega tarde, no lo pisa. */
    private var systemChosen = false
    private var savingSystem = false

    init {
        viewModelScope.launch { themes.mode.collect { mode -> _state.update { it.copy(theme = mode) } } }
        uid?.let { uid ->
            viewModelScope.launch {
                store.observe(uid)
                    .map { hits -> hits.count { it.state.waitsForUser } }
                    .collect { n -> _state.update { it.copy(pendingHits = n) } }
            }
            val known = measureSystems.current
            if (known != null) {
                _state.update { it.copy(system = known) }
            } else {
                viewModelScope.launch {
                    users.getPersonalInfo(uid)
                        .onSuccess { info ->
                            val system = MeasureSystem.fromApi(info.measurementSystem)
                            if (!systemChosen) _state.update { it.copy(system = system) }
                        }
                        .onFailure { Log.w(TAG, "No se pudo leer el sistema de medida: ${it.javaClass.simpleName}") }
                }
            }
        }
    }

    fun onAction(action: SettingsAction) {
        when (action) {
            SettingsAction.OpenLanguage -> openDialog(SettingsDialog.Language)
            SettingsAction.ConfirmLanguage -> {
                closeDialog()
                _events.trySend(SettingsEvent.OpenLanguageSettings)
            }
            SettingsAction.OpenMeasureSheet ->
                if (!busy()) _state.update { it.copy(measureSheet = true, themeSheet = false, dialog = null, sheet = null) }
            SettingsAction.CloseMeasureSheet -> _state.update {
                it.copy(measureSheet = false, dialog = it.dialog.takeUnless { d -> d is SettingsDialog.ConfirmSystem })
            }
            is SettingsAction.SelectSystem -> selectSystem(action.system)
            SettingsAction.OpenThemeSheet ->
                if (!busy()) _state.update { it.copy(themeSheet = true, measureSheet = false, dialog = null, sheet = null) }
            SettingsAction.CloseThemeSheet -> _state.update { it.copy(themeSheet = false) }
            is SettingsAction.SelectTheme -> {
                _state.update { it.copy(themeSheet = false) }
                if (action.mode != themes.mode.value) themes.setMode(action.mode)
            }
            SettingsAction.ConfirmSystem -> {
                val target = (_state.value.dialog as? SettingsDialog.ConfirmSystem)?.system ?: return
                closeDialog()
                saveSystem(target)
            }
            is SettingsAction.RetrySystem -> saveSystem(action.system)
            SettingsAction.OpenLogout -> openDialog(SettingsDialog.Logout)
            SettingsAction.ConfirmLogout -> {
                if (_state.value.dialog != SettingsDialog.Logout) return
                logout()
            }
            SettingsAction.OpenDeleteAccount -> openDialog(SettingsDialog.DeleteAccount)
            SettingsAction.ConfirmDeleteAccount -> {
                if (_state.value.dialog != SettingsDialog.DeleteAccount) return
                closeDialog()
                deleteAccount()
            }
            SettingsAction.RetryDeleteAccount -> deleteAccount()
            SettingsAction.DismissDialog -> closeDialog()
            SettingsAction.Support -> openSheet(SettingsSheet.Support)
            SettingsAction.Feedback -> openSheet(SettingsSheet.Feedback)
            SettingsAction.Invite -> openSheet(SettingsSheet.Invite)
            SettingsAction.CloseSheet, SettingsAction.SupportRules ->
                _state.update { it.copy(sheet = null, inviteCopied = false) }
            SettingsAction.InviteCopy -> _state.update { it.copy(inviteCopied = true) }
            // Navegación y salidas a otras apps: las hace la `Route`.
            SettingsAction.Back, SettingsAction.EditProfile, SettingsAction.Privacy, SettingsAction.PendingHits,
            SettingsAction.ArchivedHits, SettingsAction.Rules, SettingsAction.RecordGuide, SettingsAction.Calculator,
            SettingsAction.SupportWrite,
            SettingsAction.FeedbackMail, SettingsAction.FeedbackInstagram, is SettingsAction.InviteShare -> Unit
        }
    }

    private fun busy() = _state.value.deleting

    private fun openDialog(dialog: SettingsDialog) {
        if (busy()) return
        _state.update { it.copy(dialog = dialog, measureSheet = false, themeSheet = false, sheet = null) }
    }

    private fun closeDialog() = _state.update { it.copy(dialog = null) }

    private fun openSheet(sheet: SettingsSheet) {
        if (busy()) return
        _state.update {
            it.copy(sheet = sheet, inviteCopied = false, dialog = null, measureSheet = false, themeSheet = false)
        }
    }

    /** Tocar el otro sistema: se cierra la hoja y se pide confirmación; tocar el activo solo cierra (como iOS). */
    private fun selectSystem(system: MeasureSystem) {
        val current = _state.value
        if (system == current.system || savingSystem) {
            _state.update { it.copy(measureSheet = false) }
        } else {
            _state.update { it.copy(measureSheet = false, dialog = SettingsDialog.ConfirmSystem(system)) }
        }
    }

    private fun saveSystem(target: MeasureSystem) {
        val uid = uid ?: return
        if (savingSystem || busy()) return
        val previous = _state.value.system
        if (previous == target) return
        savingSystem = true
        systemChosen = true
        _state.update { it.copy(system = target) }
        viewModelScope.launch {
            val fields = mapOf(FIELD_SYSTEM to target.apiName, FIELD_UNIT to target.apiName)
            users.updateProfile(uid, fields, profilePic = null, coverPic = null)
                .onSuccess {
                    // Primero la sesión (quien recarga con la señal ya pide en el sistema nuevo); si la sesión no lo
                    // sabía, no ha avisado y se avisa aquí: una sola señal.
                    if (!measureSystems.update(target)) refresh.onUnitsChanged()
                }
                .onFailure {
                    Log.w(TAG, "No se pudo guardar el sistema de medida: ${it.javaClass.simpleName}")
                    _state.update { s -> if (s.system == target) s.copy(system = previous) else s }
                    _events.trySend(SettingsEvent.SystemFailed(target))
                }
            savingSystem = false
        }
    }

    private fun logout() {
        closeDialog()
        viewModelScope.launch {
            withContext(NonCancellable) {
                auth.signOut()
                auth.clearSavedCredentials()
            }
            _events.trySend(SettingsEvent.LeaveToAccess)
        }
    }

    private fun deleteAccount() {
        val uid = uid ?: return
        if (busy()) return
        _state.update { it.copy(deleting = true, dialog = null, measureSheet = false, themeSheet = false, sheet = null) }
        viewModelScope.launch {
            users.deleteAccount(uid)
                .onSuccess {
                    // Hasta el final aunque se salga: la cuenta ya no existe y no deben quedar sus vídeos.
                    withContext(NonCancellable) {
                        runCatching { scheduler.forgetAccount(uid) }
                            .onFailure { Log.w(TAG, "No se pudieron borrar los Hits locales: ${it.javaClass.simpleName}") }
                        terms.forget(uid)
                        auth.signOut()
                        auth.clearSavedCredentials()
                    }
                    _events.trySend(SettingsEvent.LeaveToAccess)
                }
                .onFailure {
                    Log.w(TAG, "No se pudo eliminar la cuenta: ${it.javaClass.simpleName}")
                    _state.update { s -> s.copy(deleting = false) }
                    _events.trySend(SettingsEvent.DeleteFailed)
                }
        }
    }

    private companion object {
        const val TAG = "Settings"
        const val FIELD_SYSTEM = "measurementSystem"
        const val FIELD_UNIT = "unit"
    }
}
