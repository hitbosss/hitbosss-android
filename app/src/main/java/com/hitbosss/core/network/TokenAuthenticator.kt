package com.hitbosss.core.network

import com.google.android.gms.tasks.Tasks
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.hitbosss.core.SessionEvents
import okhttp3.Authenticator
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route
import java.util.concurrent.ExecutionException
import java.util.concurrent.TimeUnit
import javax.inject.Inject

/** Resultado de pedir a Firebase un token nuevo (`getIdToken(true)`). */
sealed interface TokenRefresh {
    data class Token(val value: String) : TokenRefresh {
        override fun toString() = "Token(***)" // never log the token (§3.5)
    }

    /** No hay sesión que renovar: sin usuario, o Firebase lo rechaza (cuenta borrada o deshabilitada, token revocado). */
    data object NoSession : TokenRefresh

    /** Fallo pasajero (red, tiempo agotado): no se repite, pero la sesión sigue. */
    data object Unavailable : TokenRefresh
}

/**
 * Sesión (A9). Ante un 401 del API (v1 o v2) pide un token nuevo y repite la petición **una vez** con él. Si no
 * hay sesión que renovar, o la repetición vuelve a dar 401, avisa con [SessionEvents.expired] y deja pasar el 401
 * (el shell, F2, cierra sesión). Solo va en el OkHttp del API: el cliente de S3 no lo lleva.
 *
 * OkHttp lo llama en el hilo de la llamada (el suyo con Retrofit `suspend`; nunca el principal, que no puede hacer
 * red), así que aquí sí se puede bloquear esperando a Firebase. La repetición no vuelve a pasar por
 * [AuthInterceptor] ni por el log (son interceptores de aplicación): conserva sus cabeceras y cambia el token.
 *
 * [refreshToken] se sustituye en los tests (proveedor falso); en la app es el de Firebase.
 */
class TokenAuthenticator(
    private val refreshToken: () -> TokenRefresh,
    private val sessionEvents: SessionEvents,
) : Authenticator {

    @Inject constructor(sessionEvents: SessionEvents) : this(::refreshFirebaseToken, sessionEvents)

    override fun authenticate(route: Route?, response: Response): Request? {
        if (response.isRetryOf401()) {
            sessionEvents.sessionExpired()
            return null
        }
        return when (val refreshed = refreshToken()) {
            is TokenRefresh.Token ->
                response.request.newBuilder().header("Authorization", "Bearer ${refreshed.value}").build()
            TokenRefresh.NoSession -> {
                sessionEvents.sessionExpired()
                null
            }
            TokenRefresh.Unavailable -> null
        }
    }
}

/** Esta respuesta ya es la repetición de una que dio 401: no se renueva otra vez (sin bucle). */
private fun Response.isRetryOf401(): Boolean =
    generateSequence(priorResponse) { it.priorResponse }.any { it.code == 401 }

/** Límite de espera a Firebase: el `callTimeout` de OkHttp no cubre el authenticator. */
private const val REFRESH_TIMEOUT_SECONDS = 30L

private fun refreshFirebaseToken(): TokenRefresh {
    val user = try {
        FirebaseAuth.getInstance().currentUser
    } catch (_: IllegalStateException) {
        null // Firebase sin configurar: no hay sesión
    } ?: return TokenRefresh.NoSession
    return try {
        Tasks.await(user.getIdToken(true), REFRESH_TIMEOUT_SECONDS, TimeUnit.SECONDS).token
            ?.let(TokenRefresh::Token) ?: TokenRefresh.Unavailable
    } catch (e: ExecutionException) {
        if (e.cause is FirebaseAuthException) TokenRefresh.NoSession else TokenRefresh.Unavailable
    } catch (_: InterruptedException) {
        Thread.currentThread().interrupt()
        TokenRefresh.Unavailable
    } catch (_: Exception) {
        TokenRefresh.Unavailable // TimeoutException y cualquier otro fallo
    }
}
