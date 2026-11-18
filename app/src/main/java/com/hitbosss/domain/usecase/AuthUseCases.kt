package com.hitbosss.domain.usecase

import com.hitbosss.domain.model.AuthUser
import com.hitbosss.domain.repository.AuthRepository
import com.hitbosss.domain.repository.LoginRepository
import kotlinx.coroutines.delay
import javax.inject.Inject

/** Destino tras autenticar en Firebase (la segunda capa de la auth: `GET /login`). */
sealed interface PostLoginDestination {
    /** El usuario existe en el API: a la app. */
    data object Main : PostLoginDestination

    /** `/login` dijo `isUserInApi = false` de forma explícita: cuenta Firebase sin ficha. */
    data object CompleteProfile : PostLoginDestination

    /**
     * `/login` falló: no se sabe si el usuario existe. Se queda donde está ([error], para el texto); nunca a la ficha
     * (ADR 002).
     */
    data class Stay(val error: Throwable) : PostLoginDestination
}

/**
 * Resuelve a dónde ir tras el login: consulta /login y, si la primera respuesta no es [PostLoginDestination.Main],
 * reintenta una vez tras 1 s (consistencia eventual). Manda la segunda respuesta: si falla, [PostLoginDestination.Stay]
 * (no atrapar al usuario en la ficha por un fallo del API); solo un `false` explícito lleva a la ficha.
 */
class ResolvePostLoginUseCase @Inject constructor(
    private val loginRepository: LoginRepository,
) {
    suspend operator fun invoke(): PostLoginDestination {
        val first = check()
        if (first == PostLoginDestination.Main) return first
        delay(RETRY_DELAY_MILLIS)
        return check()
    }

    private suspend fun check(): PostLoginDestination = loginRepository.checkUserExists().fold(
        onSuccess = { if (it.isUserInApi) PostLoginDestination.Main else PostLoginDestination.CompleteProfile },
        onFailure = { PostLoginDestination.Stay(it) },
    )

    companion object {
        /** Espera antes de volver a preguntar a `/login`. */
        const val RETRY_DELAY_MILLIS = 1_000L
    }
}

/** ¿Hay sesión Firebase activa? */
class GetCurrentUserUseCase @Inject constructor(
    private val authRepository: AuthRepository,
) {
    operator fun invoke(): AuthUser? = authRepository.currentUser()
}

class SignOutUseCase @Inject constructor(
    private val authRepository: AuthRepository,
) {
    operator fun invoke() = authRepository.signOut()
}
