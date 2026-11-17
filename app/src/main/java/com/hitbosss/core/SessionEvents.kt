package com.hitbosss.core

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Avisos de la sesión que no son de una pantalla concreta.
 *
 * [expired]: el API rechaza el token y no se ha podido renovar (A9). Lo emite el `TokenAuthenticator`; el shell
 * (F2) lo escucha para cerrar sesión y volver a Acceso. Sin `replay`: un aviso antiguo no debe cerrar la sesión
 * de quien acaba de entrar. Puede llegar más de una vez (varias llamadas a la vez): quien escucha lo trata igual.
 */
@Singleton
class SessionEvents @Inject constructor() {
    private val _expired = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val expired: SharedFlow<Unit> = _expired.asSharedFlow()

    fun sessionExpired() {
        _expired.tryEmit(Unit)
    }
}
