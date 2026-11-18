package com.hitbosss.presentation.feature.launch

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hitbosss.BuildConfig
import com.hitbosss.domain.repository.LoginRepository
import com.hitbosss.domain.repository.WhatsNewRepository
import com.hitbosss.domain.usecase.CheckMinimumVersionUseCase
import com.hitbosss.domain.usecase.GetCurrentUserUseCase
import com.hitbosss.domain.usecase.VersionCheck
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

/**
 * Destino al que arranca la app, decidido en el splash (equivale a AppStartManager de iOS). [ACCESS_OFFLINE]: sin
 * sesión y sin respuesta del API, Acceso en su estado «Sin conexión» (LOG-01.A).
 */
enum class LaunchTarget { LOADING, FORCE_UPDATE, ACCESS, ACCESS_OFFLINE, COMPLETE_PROFILE, MAIN }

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
 * Decide el destino del arranque mientras se ve el splash: versión mínima (`GET /config`, [CheckMinimumVersionUseCase])
 * → sesión de Firebase → registro en la API (`GET /login`). Flujo crítico (ADR 002): si `/config` falla no bloquea, y
 * si `/login` falla **no** se asume que el usuario no está registrado (se le deja entrar; no se le manda a la ficha).
 * Sin sesión y sin respuesta de `/config`, Acceso sin conexión (LOG-01.A: «aún no hay datos guardados»); con sesión,
 * la falta de red no cambia nada (la pinta la app).
 *
 * Cada llamada tiene un tope ([CheckMinimumVersionUseCase.TIMEOUT], [LOGIN_TIMEOUT]; 10 s en el peor caso, frente a los
 * 15 s de conexión + 60 s de lectura de OkHttp por llamada): el splash no tiene aviso ni spinner (login.md: «se queda
 * en el último fotograma, sin bucle ni spinner»), así que no puede quedarse quieto minutos. Pasado el tope cuenta como
 * fallo de esa llamada (y se cancela).
 *
 * Además fija la instalación para las novedades ([WhatsNewRepository.recordInstall]) en el primer arranque, vaya a
 * donde vaya: si la app se instala de cero y se actualiza antes de llegar al Ranking (sin sesión, en la ficha, con
 * actualización obligatoria), sigue contando como instalación nueva.
 */
@HiltViewModel
class LaunchViewModel @Inject constructor(
    private val checkMinimumVersion: CheckMinimumVersionUseCase,
    private val loginRepository: LoginRepository,
    private val getCurrentUser: GetCurrentUserUseCase,
    introGate: SplashIntroGate,
    whatsNew: WhatsNewRepository,
) : ViewModel() {

    private val _target = MutableStateFlow(LaunchTarget.LOADING)
    val target: StateFlow<LaunchTarget> = _target.asStateFlow()

    private var introPending = introGate.claim()

    init {
        whatsNew.recordInstall()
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
            val version = checkMinimumVersion(BuildConfig.VERSION_NAME)
            if (version == VersionCheck.FORCE_UPDATE) {
                _target.value = LaunchTarget.FORCE_UPDATE
                return@launch
            }

            // 2) ¿Sesión Firebase? Sin ella y sin respuesta del API, Acceso sin conexión (LOG-01.A).
            if (getCurrentUser() == null) {
                _target.value = if (version == VersionCheck.OFFLINE) LaunchTarget.ACCESS_OFFLINE else LaunchTarget.ACCESS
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
        /** `/login` decide el destino: margen amplio para una red móvil lenta; si no llega, a la app (ADR 002). */
        val LOGIN_TIMEOUT = 6.seconds
    }
}
