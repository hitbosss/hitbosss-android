package com.hitbosss.core.dev

import okhttp3.Interceptor
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.blackholeSink
import okio.buffer

/**
 * S3 falso (A25): en las builds con `DEV_HOOKS` el cliente S3 responde 200 a todo **sin salir del móvil**, para que
 * ninguna prueba contra el API local escriba en el bucket real. El cuerpo se escribe en un sumidero vacío (el
 * progreso de la subida avanza igual) y no se loguea nada (la URL lleva la firma).
 *
 * Solo se añade dentro de `if (BuildConfig.DEV_HOOKS)` (`NetworkModule.provideS3OkHttpClient`): en `release` nadie la
 * referencia y R8 la elimina.
 */
class FakeS3Interceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        blackholeSink().buffer().use { sink -> request.body?.writeTo(sink) }
        return Response.Builder()
            .request(request)
            .protocol(Protocol.HTTP_1_1)
            .code(200)
            .message("OK")
            .body("".toResponseBody())
            .build()
    }
}
