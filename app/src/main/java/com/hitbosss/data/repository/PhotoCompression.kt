package com.hitbosss.data.repository

import android.graphics.Bitmap
import java.io.ByteArrayOutputStream
import kotlin.math.roundToInt

/**
 * JPEG de [bitmap] que no pasa de [maxBytes]: prueba calidades de más a menos ([QUALITIES]) y, si ni con la más baja
 * cabe, reduce la imagen un 25 % y vuelve a empezar. Una foto normal sale a la primera (calidad 85).
 */
internal fun jpegWithin(bitmap: Bitmap, maxBytes: Int): ByteArray {
    var current = bitmap
    try {
        while (true) {
            for (quality in QUALITIES) {
                val bytes = ByteArrayOutputStream().use { out ->
                    check(current.compress(Bitmap.CompressFormat.JPEG, quality, out)) { "no se pudo codificar la foto" }
                    out.toByteArray()
                }
                if (bytes.size <= maxBytes) return bytes
            }
            val width = (current.width * SHRINK).roundToInt()
            val height = (current.height * SHRINK).roundToInt()
            check(width >= MIN_SIDE && height >= MIN_SIDE) { "la foto no cabe en $maxBytes bytes" }
            val smaller = Bitmap.createScaledBitmap(current, width, height, true)
            if (current !== bitmap) current.recycle()
            current = smaller
        }
    } finally {
        if (current !== bitmap) current.recycle()
    }
}

private val QUALITIES = listOf(85, 75, 65, 55)
private const val SHRINK = 0.75
private const val MIN_SIDE = 16
