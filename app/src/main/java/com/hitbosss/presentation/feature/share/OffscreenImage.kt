package com.hitbosss.presentation.feature.share

import android.graphics.Bitmap
import android.os.Build
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Constraints
import com.hitbosss.core.media.PngImage
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Dibuja [content] a [width] × [height] px fuera de la pantalla (no ocupa sitio ni se ve: se graba en la capa de
 * [capture]) para sacar un PNG: el cromo del perfil (F6.5) y las imágenes de Compartir Hit (F15.13c). Va en la ventana
 * de la app, no en la hoja: así se dibuja aunque la hoja se esté abriendo o cerrando. Lo que no se dibuje (fondo
 * incluido) queda transparente en el PNG.
 */
@Composable
fun OffscreenImage(capture: OffscreenCapture, width: Int, height: Int, content: @Composable () -> Unit) {
    Box(
        Modifier
            .layout { measurable, _ ->
                val placeable = measurable.measure(Constraints.fixed(width, height))
                layout(0, 0) { placeable.place(0, 0) }
            }
            .drawWithContent { capture.layer.record { this@drawWithContent.drawContent() } }
            .clearAndSetSemantics {},
    ) {
        content()
    }
}

/** La capa donde se graba [OffscreenImage] y si su contenido (la foto, si la lleva) ya está pintado. */
@Stable
class OffscreenCapture internal constructor(internal val layer: GraphicsLayer) {

    /** Lo pone quien dibuja: `false` mientras espera a la foto; `true` cuando está pintada, ha fallado o no hay foto. */
    var ready by mutableStateOf(false)

    /**
     * La imagen a [width] × [height] px: espera a [ready] (como mucho [READY_WAIT_MS]; si no llega, sale sin la foto) y a
     * un fotograma dibujado. `null` si no se pudo grabar o no mide eso (aún se dibuja otra cosa).
     */
    suspend fun capture(width: Int, height: Int): ImageBitmap? {
        withTimeoutOrNull(READY_WAIT_MS) { snapshotFlow { ready }.first { it } }
        withFrameNanos { }
        withFrameNanos { }
        return runCatching { layer.toImageBitmap() }.getOrNull()?.takeIf { it.width == width && it.height == height }
    }

    private companion object {
        const val READY_WAIT_MS = 3_000L
    }
}

/**
 * Al componer con otro [key] (otra imagen u otra foto), [OffscreenCapture.ready] vuelve a `!waitForPhoto`. Se hace al
 * componer y no en un efecto: Coil avisa de una foto que ya tiene en memoria al aplicar la composición, antes de que
 * corra un `LaunchedEffect`, y el efecto lo pisaría (la captura esperaría sus 3 s).
 */
@Composable
fun OffscreenCapture.ResetFor(key: Any?, waitForPhoto: Boolean) {
    remember(this, key) {
        ready = !waitForPhoto
        key
    }
}

@Composable
fun rememberOffscreenCapture(): OffscreenCapture {
    val layer = rememberGraphicsLayer()
    return remember(layer) { OffscreenCapture(layer) }
}

/** El PNG de la imagen (con su transparencia); una imagen en memoria de vídeo se copia antes a software. */
fun ImageBitmap.toPngImage(): PngImage {
    val source = asAndroidBitmap()
    val bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && source.config == Bitmap.Config.HARDWARE) {
        source.copy(Bitmap.Config.ARGB_8888, false)
    } else {
        source
    }
    return PngImage { out -> check(bitmap.compress(Bitmap.CompressFormat.PNG, PNG_QUALITY, out)) { "PNG" } }
}

private const val PNG_QUALITY = 100
