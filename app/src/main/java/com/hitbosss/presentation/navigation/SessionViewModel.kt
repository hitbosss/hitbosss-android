package com.hitbosss.presentation.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hitbosss.core.SessionEvents
import com.hitbosss.domain.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Sesión caducada (F2.3, A9). Escucha [SessionEvents.expired] mientras vive la actividad (es el ViewModel del shell: el
 * aviso no tiene `replay` y sin oyente se pierde) y, según dónde esté el usuario ([onAreaChanged]):
 * - en la app ([SessionArea.Session]): cierra la sesión (Firebase, y `signOut` vacía las cachés en memoria de la
 *   sesión con `RefreshCoordinator.onSessionChanged`: ranking, perfil, sistema de medida; las pantallas y sus
 *   ViewModels se van con la pila) y pide una vez volver a Acceso con [leaveToAccess];
 * - en Acceso o en la actualización obligatoria: nada (un 401 sin usuario también avisa; no hay sesión que cerrar, o
 *   no se puede salir de esa pantalla);
 * - en el splash: espera a su destino y entonces decide.
 *
 * Varios avisos seguidos (varias llamadas con 401 a la vez) cuentan como uno: tras pedir la salida no se vuelve a pedir
 * hasta que el usuario ha salido de la app.
 */
@HiltViewModel
class SessionViewModel @Inject constructor(
    sessionEvents: SessionEvents,
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _leaveToAccess = Channel<Unit>(Channel.BUFFERED)

    /**
     * Volver a Acceso con el aviso de sesión caducada. La sesión ya está cerrada. Si nadie escucha (actividad parada),
     * espera a que se vuelva a escuchar.
     */
    val leaveToAccess: Flow<Unit> = _leaveToAccess.receiveAsFlow()

    private var area = SessionArea.Launch
    private var expired = false
    private var leaving = false

    init {
        viewModelScope.launch {
            sessionEvents.expired.collect {
                expired = true
                resolve()
            }
        }
    }

    /** El shell avisa de dónde está el usuario cada vez que cambia. */
    fun onAreaChanged(area: SessionArea) {
        this.area = area
        if (area != SessionArea.Session) leaving = false
        resolve()
    }

    private fun resolve() {
        if (!expired) return
        when (area) {
            SessionArea.Launch -> return // el splash aún decide
            SessionArea.Access, SessionArea.Blocking -> Unit
            SessionArea.Session -> if (!leaving) {
                leaving = true
                authRepository.signOut()
                _leaveToAccess.trySend(Unit)
            }
        }
        expired = false
    }
}
