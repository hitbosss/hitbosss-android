package com.hitbosss.presentation.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hitbosss.core.SessionEvents
import com.hitbosss.domain.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Sesión caducada en mitad del uso (Login/Flujo 10.3, A9). Escucha [SessionEvents.expired] mientras vive la actividad
 * (es el ViewModel del shell: el aviso no tiene `replay` y sin oyente se pierde) y, según dónde esté el usuario
 * ([onAreaChanged]):
 * - en la app ([SessionArea.Session]): abre el diálogo «Tu sesión ha caducado» ([dialog]). Sin Toast: el usuario tiene
 *   que actuar. «Iniciar sesión» ([onSignInFromDialog]) cierra la sesión (Firebase, y `signOut` vacía las cachés en
 *   memoria) y pide una vez Iniciar sesión encima de la pantalla donde estaba ([openSignIn]) con el correo y el tipo de
 *   cuenta, para volver a ella al entrar;
 * - en Acceso o en la actualización obligatoria: nada (un 401 sin usuario también avisa; no hay sesión que cerrar, o
 *   no se puede salir de esa pantalla);
 * - en el splash: espera a su destino (el splash lleva él mismo a Iniciar sesión si `GET /login` caduca; si aun así
 *   entra en la app, sale el diálogo).
 *
 * La cuenta se apunta cada vez que el usuario está en la app: Firebase puede cerrar la sesión él solo al rechazar el
 * token y, sin eso, no quedaría el correo. Varios avisos seguidos (varias llamadas con 401 a la vez) cuentan como uno.
 *
 * Mientras se graba un Hit ([onAreaChanged] con `dialogAllowed = false`) el diálogo espera: sale al dejar de grabar.
 * Al volver a entrar tras el diálogo, los avisos de los primeros [REENTRY_GRACE_MS] se ignoran: son de peticiones que
 * salieron sin sesión mientras se estaba en Iniciar sesión y vuelven con 401 justo después.
 */
@HiltViewModel
class SessionViewModel @Inject constructor(
    sessionEvents: SessionEvents,
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _dialog = MutableStateFlow(false)

    /** El diálogo «Tu sesión ha caducado» está abierto. */
    val dialog: StateFlow<Boolean> = _dialog.asStateFlow()

    private val _openSignIn = Channel<ExpiredSession>(Channel.BUFFERED)

    /**
     * Abrir Iniciar sesión con el aviso de sesión caducada, encima de la pantalla donde estaba. La sesión ya está
     * cerrada. Si nadie escucha (actividad parada), espera a que se vuelva a escuchar.
     */
    val openSignIn: Flow<ExpiredSession> = _openSignIn.receiveAsFlow()

    private var area = SessionArea.Launch
    private var expired = false
    private var leaving = false
    private var account: ExpiredSession? = null
    private var dialogAllowed = true

    /** Se salió por el diálogo y aún no se ha vuelto a la app. */
    private var reentering = false

    /** Hasta cuándo ([clock]) se ignoran los avisos tras volver a entrar. */
    private var ignoreUntil = Long.MIN_VALUE

    /** Milisegundos monótonos; se cambia en los tests. */
    internal var clock: () -> Long = { System.nanoTime() / 1_000_000 }

    init {
        viewModelScope.launch {
            sessionEvents.expired.collect {
                expired = true
                resolve()
            }
        }
    }

    /**
     * El shell avisa de dónde está el usuario cada vez que cambia. [dialogAllowed] `false` mientras se graba un Hit (el
     * diálogo espera).
     */
    fun onAreaChanged(area: SessionArea, dialogAllowed: Boolean = true) {
        this.area = area
        this.dialogAllowed = dialogAllowed
        if (area == SessionArea.Session) {
            rememberAccount()
            if (reentering) {
                reentering = false
                ignoreUntil = clock() + REENTRY_GRACE_MS
            }
        } else {
            leaving = false
        }
        resolve()
    }

    /** «Iniciar sesión» del diálogo: cierra la sesión y pide Iniciar sesión con la cuenta que tenía. */
    fun onSignInFromDialog() {
        if (!_dialog.value) return
        _dialog.value = false
        leaving = true
        reentering = true
        rememberAccount()
        authRepository.signOut()
        _openSignIn.trySend(account ?: ExpiredSession(uid = null, email = "", google = false))
    }

    private fun rememberAccount() {
        authRepository.currentUser()?.let { account = it.toExpiredSession() }
    }

    private fun resolve() {
        if (!expired) return
        when (area) {
            SessionArea.Launch -> return // el splash aún decide
            SessionArea.Access, SessionArea.Blocking -> Unit
            SessionArea.Session -> when {
                clock() < ignoreUntil -> Unit // de una petición que salió sin sesión
                !dialogAllowed -> return // grabando: espera
                !leaving && !_dialog.value -> {
                    rememberAccount()
                    _dialog.value = true
                }
            }
        }
        expired = false
    }

    companion object {
        /** Tras volver a entrar, ventana en la que un 401 es de una petición de antes (sin sesión). */
        const val REENTRY_GRACE_MS = 3_000L
    }
}
