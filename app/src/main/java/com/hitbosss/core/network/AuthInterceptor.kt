package com.hitbosss.core.network

import com.google.android.gms.tasks.Tasks
import com.google.firebase.auth.FirebaseAuth
import okhttp3.Interceptor
import okhttp3.Response
import java.util.concurrent.TimeUnit
import javax.inject.Inject

/**
 * Añade a cada petición:
 *  - X-App-Version: 2   (igual que iOS, activa el formato de respuesta v2)
 *  - Authorization: Bearer <firebase_token>  (si hay sesión)
 *
 * El token se pide a Firebase aquí mismo: devuelve null si no hay usuario, si Firebase aún no está configurado o si no
 * contesta en [FIREBASE_TOKEN_TIMEOUT_SECONDS] (la petición sale sin token; si el API la rechaza, el
 * [TokenAuthenticator] lo vuelve a intentar), así el endpoint público (`config`; con API·P3, todo lo demás pide sesión)
 * sigue funcionando.
 * El `User-Agent` no se toca: el API decide la versión mínima por el de OkHttp (A18).
 *
 * [idToken] se puede sustituir en los tests (token falso); en la app es el de Firebase.
 */
class AuthInterceptor(private val idToken: () -> String?) : Interceptor {

    @Inject constructor() : this(::firebaseToken)

    override fun intercept(chain: Interceptor.Chain): Response {
        val builder = chain.request().newBuilder()
            .header("X-App-Version", Environment.API_VERSION)
            .header("X-Client-Version", com.hitbosss.BuildConfig.VERSION_NAME) // métricas: adopción de versiones

        idToken()?.let { token ->
            builder.header("Authorization", "Bearer $token")
        }
        return chain.proceed(builder.build())
    }
}

/**
 * Límite de espera a Firebase al pedir un token (aquí y en [TokenAuthenticator]): sin él, una llamada podía quedarse
 * colgada sin fin, porque el `callTimeout` de OkHttp no cubre interceptores ni el authenticator.
 */
internal const val FIREBASE_TOKEN_TIMEOUT_SECONDS = 30L

private fun firebaseToken(): String? = try {
    FirebaseAuth.getInstance().currentUser
        ?.let { Tasks.await(it.getIdToken(false), FIREBASE_TOKEN_TIMEOUT_SECONDS, TimeUnit.SECONDS).token }
} catch (_: InterruptedException) {
    Thread.currentThread().interrupt()
    null
} catch (_: Exception) {
    null // sin Firebase configurado, ExecutionException, TimeoutException
}
