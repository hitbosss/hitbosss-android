package com.hitbosss.core.network

import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject

/**
 * Cualquier llamada al API que responda 503 `MAINTENANCE` (F6.16; `details.until` = hora prevista de vuelta) pone la
 * app en mantenimiento ([MaintenanceMonitor]). Lee el cuerpo con `peekBody`: quien hizo la llamada lo sigue recibiendo
 * entero (su `ApiError` dice `MAINTENANCE`). Solo va en el OkHttp del API (no en el de S3).
 */
class MaintenanceInterceptor @Inject constructor(
    private val monitor: MaintenanceMonitor,
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val response = chain.proceed(chain.request())
        if (response.code == HTTP_UNAVAILABLE) {
            val body = runCatching { response.peekBody(MAX_PEEK_BYTES).string() }.getOrNull()
            val error = parseApiError(response.code, body)
            if (error.errorCode == ERROR_CODE) monitor.enter(error.details?.until)
        }
        return response
    }

    companion object {
        const val ERROR_CODE = "MAINTENANCE"
        private const val HTTP_UNAVAILABLE = 503
        private const val MAX_PEEK_BYTES = 16L * 1024
    }
}
