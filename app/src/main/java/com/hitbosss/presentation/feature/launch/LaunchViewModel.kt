package com.hitbosss.presentation.feature.launch

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hitbosss.BuildConfig
import com.hitbosss.core.SessionEvents
import com.hitbosss.core.network.MaintenanceMonitor
import com.hitbosss.domain.repository.AuthRepository
import com.hitbosss.domain.repository.LoginRepository
import com.hitbosss.domain.repository.WhatsNewRepository
import com.hitbosss.domain.usecase.CheckMinimumVersionUseCase
import com.hitbosss.domain.usecase.GetCurrentUserUseCase
import com.hitbosss.domain.usecase.VersionCheck
import com.hitbosss.presentation.navigation.ExpiredSession
import com.hitbosss.presentation.navigation.toExpiredSession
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
 * sesión y sin respuesta del API, Acceso en su estado «Sin conexión» (LOG-01.A). [SIGN_IN_EXPIRED]: la sesión de
 * Firebase ya no vale (Login/Flujo 10.4): Iniciar sesión con el aviso y el correo de [LaunchViewModel.expiredSession].
 */
enum class LaunchTarget { LOADING, FORCE_UPDATE, ACCESS, ACCESS_OFFLINE, COMPLETE_PROFILE, MAIN, SIGN_IN_EXPIRED }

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
 * Sesión caducada al abrir (Login/Flujo 10.4): si mientras se pide `/login` el API rechaza el token y no se puede
 * renovar ([SessionEvents.expired]), se cierra la sesión y se va directo a Iniciar sesión con el correo de la cuenta
 * ([expiredSession]) en lugar de entrar en la app (allí no se podría hacer nada). Un fallo de `/login` sin ese aviso
 * (red, 5xx, tiempo agotado) sigue dejando entrar.
 *
 * Mantenimiento del API (Login/Flujo 10.2, [MaintenanceMonitor]): el destino espera a que termine y se vuelve a
 * decidir (ver [decide]).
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
    private val authRepository: AuthRepository,
    private val maintenance: MaintenanceMonitor,
    sessionEvents: SessionEvents,
    introGate: SplashIntroGate,
    whatsNew: WhatsNewRepository,
) : ViewModel() {

    private val _target = MutableStateFlow(LaunchTarget.LOADING)
    val target: StateFlow<LaunchTarget> = _target.asStateFlow()

    private var introPending = introGate.claim()

    /** La cuenta cuya sesión caducó al abrir; solo con [LaunchTarget.SIGN_IN_EXPIRED]. */
    var expiredSession: ExpiredSession? = null
        private set

    /** El API ha dado la sesión por caducada durante el arranque. */
    private var sessionExpired = false

    init {
        whatsNew.recordInstall()
        // Antes de la primera llamada: el aviso no tiene `replay`.
        viewModelScope.launch { sessionEvents.expired.collect { sessionExpired = true } }
        decide()
    }

    /**
     * ¿Toca la animación de entrada? `true` solo para el primer splash del proceso y solo la primera vez que se pide
     * (lo pide la pantalla al componerse: si la actividad se recrea a mitad, el splash sigue sin repetirla).
     */
    fun takeIntro(): Boolean = introPending.also { introPending = false }

    /**
     * Decide el destino. Con el API en mantenimiento (Login/Flujo 10.2: `/config` lo anuncia o `/login` da 503
     * `MAINTENANCE`), el splash se queda debajo de la pantalla de mantenimiento y, cuando termina, se vuelve a decidir
     * desde el principio (la app entra sola). La actualización obligatoria va antes: se resuelve en la tienda.
     */
    private fun decide() {
        viewModelScope.launch {
            while (!decideOnce()) maintenance.awaitEnd()
        }
    }

    /** Una pasada de la decisión; `false` si el mantenimiento del API la ha parado. */
    private suspend fun decideOnce(): Boolean {
        // 1) Versión mínima (si la API falla o no contesta a tiempo, no bloquea; mismo criterio que iOS).
        val version = checkMinimumVersion(BuildConfig.VERSION_NAME)
        if (version == VersionCheck.FORCE_UPDATE) {
            _target.value = LaunchTarget.FORCE_UPDATE
            return true
        }
        if (maintenance.isActive) return false

        // 2) ¿Sesión Firebase? Sin ella y sin respuesta del API, Acceso sin conexión (LOG-01.A).
        val user = getCurrentUser()
        if (user == null) {
            _target.value = if (version == VersionCheck.OFFLINE) LaunchTarget.ACCESS_OFFLINE else LaunchTarget.ACCESS
            return true
        }

        // 3) ¿Registrado en la DB? Si la API falla o no contesta a tiempo NO asumimos que no lo está: lo dejamos
        //    pasar.
        val login = withTimeoutOrNull(LOGIN_TIMEOUT) { loginRepository.checkUserExists() }
            ?: Result.failure(LoginTimeout())
        login.onSuccess { result ->
            _target.value = if (result.isUserInApi) LaunchTarget.MAIN else LaunchTarget.COMPLETE_PROFILE
        }
        login.onFailure {
            when {
                sessionExpired -> {
                    // 10.4: la sesión ya no vale; se cierra (y con ella las cachés) y se vuelve a entrar.
                    expiredSession = user.toExpiredSession()
                    authRepository.signOut()
                    _target.value = LaunchTarget.SIGN_IN_EXPIRED
                }
                // 503 `MAINTENANCE`: no se sabe si está registrado; se vuelve a preguntar al acabar.
                maintenance.isActive -> return false
                else -> _target.value = LaunchTarget.MAIN
            }
        }
        return true
    }

    private class LoginTimeout : Exception("GET /login sin respuesta en $LOGIN_TIMEOUT")

    companion object {
        /** `/login` decide el destino: margen amplio para una red móvil lenta; si no llega, a la app (ADR 002). */
        val LOGIN_TIMEOUT = 6.seconds
    }
}
