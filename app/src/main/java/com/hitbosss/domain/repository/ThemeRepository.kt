package com.hitbosss.domain.repository

import com.hitbosss.domain.model.ThemeMode
import kotlinx.coroutines.flow.StateFlow

/**
 * Tema elegido en este móvil (A5, F15.25), en local (no va a la cuenta ni se borra al cerrar sesión). [mode] ya tiene el
 * valor guardado al crearse, para que el primer frame salga con el tema bueno (sin pasar por el del sistema).
 */
interface ThemeRepository {
    val mode: StateFlow<ThemeMode>

    /** Guarda [mode] y lo publica al momento en [mode]. */
    fun setMode(mode: ThemeMode)
}
