package com.hitbosss.presentation.feature.launch

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hitbosss.BuildConfig
import com.hitbosss.domain.repository.ConfigRepository
import com.hitbosss.domain.repository.LoginRepository
import com.hitbosss.domain.usecase.GetCurrentUserUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration.Companion.seconds

/** Destino al que arranca la app, decidido en el splash (equivale a AppStartManager de iOS). */
enum class LaunchTarget { LOADING, FORCE_UPDATE, WELCOME, COMPLETE_PROFILE, MAIN }

/** ¿La versión instalada es menor que la mínima que exige la API? Compara por segmentos (1.2.0). */
internal fun needsForcedUpdate(currentVersion: String, minimumVersion: String): Boolean {
    fun parts(v: String) = v.split(".").map { it.toIntOrNull() ?: 0 }
    val (cur, min) = parts(currentVersion) to parts(minimumVersion)
    for (i in 0 until maxOf(cur.size, min.size)) {
        val x = cur.getOrElse(i) { 0 }
        val y = min.getOrElse(i) { 0 }
        if (x != y) return x < y
    }
    return false
}

/**
 * La animación de entrada del splash se ve una vez por proceso (login.md ANI-SPL: solo en arranque en frío; no al
 * recrear la actividad ni al volver a abrir la app con el proceso vivo).
 */
@Singleton
class SplashIntroGate @Inject constructor() {
    private val shown = AtomicBoolean(false)

    /** `true` solo la primera vez en el proceso. */
    fun claim(): Boolean = shown.compareAndSet(false, true)
}

/**
 * Decide el destino del arranque mientras se ve el splash: versión mínima (`GET /config`) → sesión de Firebase →
 * registro en la API (`GET /login`). Flujo crítico (ADR 002): si `/config` falla no bloquea, y si `/login` falla **no**
 * se asume que el usuario no está registrado (se le deja entrar; no se le manda a la ficha).
 *
 * Cada llamada tiene un tope ([CONFIG_TIMEOUT], [LOGIN_TIMEOUT]; 10 s en el peor caso, frente a los 15 s de conexión
 * + 60 s de lectura de OkHttp por llamada): el splash no tiene aviso ni spinner (login.md: «se queda en el último
 * fotograma, sin bucle ni spinner»), así que no puede quedarse quieto minutos. Pasado el tope cuenta como fallo de esa
 * llamada (y se cancela).
 */
@HiltViewModel
class LaunchViewModel @Inject constructor(
    private val configRepository: ConfigRepository,
    private val loginRepository: LoginRepository,
    private val getCurrentUser: GetCurrentUserUseCase,
    introGate: SplashIntroGate,
) : ViewModel() {

    private val _target = MutableStateFlow(LaunchTarget.LOADING)
    val target: StateFlow<LaunchTarget> = _target.asStateFlow()

    private var introPending = introGate.claim()

    init {
        decide()
    }

    /**
     * ¿Toca la animación de entrada? `true` solo para el primer splash del proceso y solo la primera vez que se pide
     * (lo pide la pantalla al componerse: si la actividad se recrea a mitad, el splash sigue sin repetirla).
     */
    fun takeIntro(): Boolean = introPending.also { introPending = false }

    private fun decide() {
        viewModelScope.launch {
            // 1) Versión mínima (si la API falla o no contesta a tiempo, no bloquea; mismo criterio que iOS).
            withTimeoutOrNull(CONFIG_TIMEOUT) { configRepository.getConfig() }?.getOrNull()?.let { config ->
                if (needsForcedUpdate(BuildConfig.VERSION_NAME, config.minimumVersion)) {
                    _target.value = LaunchTarget.FORCE_UPDATE
                    return@launch
                }
            }

            // 2) ¿Sesión Firebase?
            if (getCurrentUser() == null) {
                _target.value = LaunchTarget.WELCOME
                return@launch
            }

            // 3) ¿Registrado en la DB? Si la API falla o no contesta a tiempo NO asumimos que no lo está: lo dejamos
            //    pasar.
            (withTimeoutOrNull(LOGIN_TIMEOUT) { loginRepository.checkUserExists() } ?: Result.failure(LoginTimeout()))
                .onSuccess { result ->
                    _target.value = if (result.isUserInApi) LaunchTarget.MAIN else LaunchTarget.COMPLETE_PROFILE
                }
                .onFailure {
                    _target.value = LaunchTarget.MAIN
                }
        }
    }

    private class LoginTimeout : Exception("GET /login sin respuesta en $LOGIN_TIMEOUT")

    companion object {
        /**
         * `/config` solo sirve para la versión mínima y no bloquea: si tarda, se sigue (en el arranque siguiente se
         * vuelve a mirar).
         */
        val CONFIG_TIMEOUT = 4.seconds

        /** `/login` decide el destino: margen amplio para una red móvil lenta; si no llega, a la app (ADR 002). */
        val LOGIN_TIMEOUT = 6.seconds
    }
}
