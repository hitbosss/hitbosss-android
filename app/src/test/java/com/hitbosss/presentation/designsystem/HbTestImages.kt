package com.hitbosss.presentation.designsystem

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.drawable.BitmapDrawable
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import coil.ImageLoader
import coil.decode.DataSource
import coil.intercept.Interceptor
import coil.request.ErrorResult
import coil.request.ImageResult
import coil.request.SuccessResult
import kotlinx.coroutines.awaitCancellation
import java.io.IOException

/**
 * Imágenes de prueba sin red para los componentes con Coil (Avatar y los que vengan): un `ImageLoader` cuyo interceptor
 * responde antes de buscar nada. Las «URLs» son claves de prueba, no direcciones:
 * - [PHOTO]: éxito con una foto sintética (degradado y formas, sin personas), más ancha que alta para ver el recorte
 *   centrado; [PHOTO_CACHED] igual, como si saliera de la caché en memoria.
 * - [LOADING]: no termina nunca (estado de carga).
 * - [BROKEN]: error.
 *
 * Uso: `Coil.setImageLoader(hbTestImageLoader(context))` antes de `setContent` y `Coil.reset()` en `@After`.
 */
internal object HbTestImages {
    const val PHOTO = "test://photo"
    const val PHOTO_CACHED = "test://photo-cached"
    const val LOADING = "test://loading"
    const val BROKEN = "test://broken"
}

/** `ImageLoader` de [HbTestImages]; apunta en [requested] cada dato pedido. */
internal fun hbTestImageLoader(context: Context, requested: MutableList<Any?> = mutableListOf()): ImageLoader {
    val photo = BitmapDrawable(context.resources, syntheticPhoto())
    val interceptor = object : Interceptor {
        override suspend fun intercept(chain: Interceptor.Chain): ImageResult {
            val request = chain.request
            requested += request.data
            return when (request.data) {
                HbTestImages.PHOTO -> SuccessResult(photo, request, DataSource.NETWORK)
                HbTestImages.PHOTO_CACHED -> SuccessResult(photo, request, DataSource.MEMORY_CACHE)
                HbTestImages.LOADING -> awaitCancellation()
                else -> ErrorResult(null, request, IOException("sin red en los tests"))
            }
        }
    }
    return ImageLoader.Builder(context).components { add(interceptor) }.build()
}

/**
 * Foto sintética de 360 × 240: degradado azul → ámbar, un círculo claro en el centro y dos franjas rojas en los
 * laterales que el recorte centrado (`ContentScale.Crop`) de un avatar cuadrado debe dejar fuera.
 */
private fun syntheticPhoto(): Bitmap {
    val width = 360
    val height = 240
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    paint.shader = LinearGradient(0f, 0f, 0f, height.toFloat(), 0xFF2E5E8C.toInt(), 0xFFE8B04A.toInt(), Shader.TileMode.CLAMP)
    canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
    paint.shader = RadialGradient(width / 2f, height / 2f, 70f, 0xFFF4F1EA.toInt(), 0xFF9DB7CF.toInt(), Shader.TileMode.CLAMP)
    canvas.drawCircle(width / 2f, height / 2f, 70f, paint)
    paint.shader = null
    paint.color = 0xFFC62828.toInt()
    canvas.drawRect(0f, 0f, 50f, height.toFloat(), paint)
    canvas.drawRect(width - 50f, 0f, width.toFloat(), height.toFloat(), paint)
    return bitmap
}

/**
 * Foto del Hero de la ficha del Figma (`Cards/Hero`: Sentadilla, 1672 × 941, la imagen tal cual del PDF), de los
 * recursos de test: es una de las fotos del Hero que salen bien del PDF (GA-ASSETS). Las de cada ejercicio son de F4.
 */
internal fun hbHeroTestPhoto(): Painter {
    val stream = checkNotNull(HbTestImages::class.java.classLoader?.getResourceAsStream("designsystem/hero_squat.jpg"))
    val bitmap = stream.use { BitmapFactory.decodeStream(it) }
    return BitmapPainter(bitmap.asImageBitmap())
}
