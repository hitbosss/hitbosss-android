package com.hitbosss.core.network

import okhttp3.ResponseBody
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.Converter
import retrofit2.Retrofit
import java.lang.reflect.Type

/**
 * Un cuerpo `null` (JSON literal) o vacío se lee como `null` en vez de pasarlo al converter de kotlinx (que falla:
 * espera un objeto). Lo usan los endpoints que responden `200 null` cuando no hay dato (p. ej. `GET metrics/goals` sin
 * objetivo activo), declarados como `Response<XxxDto>` para leer `body()` nullable: un `suspend fun …: XxxDto?` de
 * Retrofit no admite cuerpo nulo. Va antes del converter JSON; el resto de cuerpos pasan tal cual.
 */
object NullBodyConverterFactory : Converter.Factory() {

    override fun responseBodyConverter(
        type: Type,
        annotations: Array<out Annotation>,
        retrofit: Retrofit,
    ): Converter<ResponseBody, *> {
        val delegate = retrofit.nextResponseBodyConverter<Any?>(this, type, annotations)
        return Converter<ResponseBody, Any?> { body ->
            val text = body.use { it.string() }
            if (text.isBlank() || text.trim() == "null") null
            else delegate.convert(text.toResponseBody(body.contentType()))
        }
    }
}
