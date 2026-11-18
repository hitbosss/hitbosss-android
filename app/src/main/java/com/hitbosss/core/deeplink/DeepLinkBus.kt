package com.hitbosss.core.deeplink

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Cola del enlace entrante ([AppLink]): `MainActivity` publica el del intent con el que se abre (o le llega con la app
 * abierta) y el shell lo toma cuando el usuario está en la app ([com.hitbosss.presentation.navigation.AppLinksViewModel]).
 * Guarda uno: el último que llega sustituye al pendiente.
 */
@Singleton
class DeepLinkBus @Inject constructor() {
    private val _pending = MutableStateFlow<AppLink?>(null)
    val pending: StateFlow<AppLink?> = _pending.asStateFlow()

    /** `null` (un intent que no es un enlace de la app) no borra el pendiente. */
    fun post(link: AppLink?) {
        if (link != null) _pending.value = link
    }

    /** Quita [link] para abrirlo; `false` si ya no es el pendiente (lo tomó otra ventana o llegó otro después). */
    fun take(link: AppLink): Boolean = _pending.compareAndSet(link, null)

    /** Descarta el pendiente (se salió de la sesión antes de abrirlo). */
    fun clear() {
        _pending.value = null
    }
}
