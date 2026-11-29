package com.hitbosss.presentation.designsystem.components

import android.content.Context
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.RememberObserver
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntSize
import androidx.core.graphics.drawable.toBitmap
import coil.ImageLoader
import coil.decode.DataSource
import coil.imageLoader
import coil.request.ErrorResult
import coil.request.ImageRequest
import coil.request.SuccessResult
import coil.size.Dimension
import coil.size.Precision
import coil.size.Scale
import coil.size.SizeResolver
import coil.transition.CrossfadeTransition
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.launch
import coil.size.Size as CoilSize

/**
 * Imagen (URL, `Uri`, fichero o `ImageRequest`) con el `ImageLoader` de Coil de la app. Sustituye al `AsyncImage` de
 * coil-compose 2.x (F15.19): su `rememberAsyncImagePainter` arranca la carga **durante la composición** (llama a
 * `onRemembered()` a mano y lanza en línea, en `Dispatchers.Main.immediate`, un `snapshotFlow`). Al registrarse, el
 * `snapshotFlow` reparte los avisos de cambios pendientes desde dentro del snapshot de esa composición; un observador que
 * escribe al recibirlos (la transición de NavHost) escribe entonces el mismo estado dentro y fuera de ella, y Compose
 * cierra la app al aplicarla («Unsupported concurrent change during composition»). Pasaba al componerse una fila con
 * foto del Ranking durante la transición a Subir Hit.
 *
 * Aquí nada se lanza ni se escribe al componer: la carga empieza al recordarse ([RememberObserver], con la composición
 * ya aplicada). Lo demás, como Coil: pide la imagen al tamaño de las restricciones (espera a la primera medida); una de
 * la caché en memoria llega en esa misma medida y sale ya en el primer frame; las demás entran con el fundido de la
 * petición (el del `ImageLoader` de la app) salvo que la petición lo quite. Mide lo mínimo de sus restricciones (quien
 * la usa le da el tamaño) y pinta centrada según [contentScale], recortada a su caja. Decorativa: no se anuncia.
 *
 * @param onSuccess `true` si la imagen salió de la caché en memoria.
 */
@Composable
fun HbAsyncImage(
    model: Any?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    onLoading: (() -> Unit)? = null,
    onSuccess: ((fromMemoryCache: Boolean) -> Unit)? = null,
    onError: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val imageLoader = context.imageLoader
    val scope = rememberCoroutineScope()
    val callbacks = rememberUpdatedState(HbAsyncImageCallbacks(onLoading, onSuccess, onError))
    val load = remember(model, contentScale, imageLoader) {
        HbAsyncImageLoad(context, model, contentScale, imageLoader, scope, callbacks)
    }
    Layout(
        modifier = modifier.drawBehind { load.draw(this, contentScale) },
        measurePolicy = load.measurePolicy,
    )
}

private class HbAsyncImageCallbacks(
    val onLoading: (() -> Unit)?,
    val onSuccess: ((Boolean) -> Unit)?,
    val onError: (() -> Unit)?,
)

/**
 * Una carga: la petición con el tamaño de la medida, el trabajo (vive mientras esté recordada) y lo que se pinta. La
 * imagen y su opacidad se leen al dibujar: que lleguen no recompone.
 */
@Stable
private class HbAsyncImageLoad(
    context: Context,
    model: Any?,
    contentScale: ContentScale,
    private val imageLoader: ImageLoader,
    private val scope: CoroutineScope,
    private val callbacks: State<HbAsyncImageCallbacks>,
) : RememberObserver {

    // Fuera del sistema de snapshots: se escribe al medir y solo despierta la carga.
    private val constraints = MutableStateFlow<Constraints?>(null)

    private val request: ImageRequest = run {
        val base = model as? ImageRequest ?: ImageRequest.Builder(context).data(model).build()
        base.newBuilder().apply {
            if (base.defined.sizeResolver == null) {
                size(SizeResolver { constraints.mapNotNull { it?.toCoilSize() }.first() })
            }
            if (base.defined.scale == null) {
                scale(if (contentScale == ContentScale.Fit || contentScale == ContentScale.Inside) Scale.FIT else Scale.FILL)
            }
            // Como Coil en Compose: la imagen se escala al pintar.
            if (base.defined.precision != Precision.EXACT) precision(Precision.INEXACT)
        }.build()
    }

    private var painter by mutableStateOf<Painter?>(null)
    private var alpha by mutableFloatStateOf(1f)
    private var job: Job? = null

    val measurePolicy = object : MeasurePolicy {
        override fun MeasureScope.measure(measurables: List<Measurable>, constraints: Constraints): MeasureResult {
            this@HbAsyncImageLoad.constraints.value = constraints
            return layout(constraints.minWidth, constraints.minHeight) {}
        }

        // Sin tamaño propio (lo da quien la usa). Sin esto, una consulta de intrínsecas mediría con ancho sin límite y
        // la petición se quedaría con ese tamaño (la imagen a tamaño original).
        override fun IntrinsicMeasureScope.minIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int) = 0
        override fun IntrinsicMeasureScope.maxIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int) = 0
        override fun IntrinsicMeasureScope.minIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int) = 0
        override fun IntrinsicMeasureScope.maxIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int) = 0
    }

    override fun onRemembered() {
        if (job != null) return
        // En línea hasta que espera a la medida: si la imagen está en la caché en memoria, llega en esa medida.
        job = scope.launch(Dispatchers.Main.immediate, CoroutineStart.UNDISPATCHED) { load() }
    }

    override fun onForgotten() {
        job?.cancel()
        job = null
    }

    override fun onAbandoned() = onForgotten()

    // Sin observar la lectura: la carga sigue a veces en línea dentro de la medida, y leer ahí los avisos haría que el
    // nodo se volviera a medir cada vez que la composición los renueva.
    private fun currentCallbacks(): HbAsyncImageCallbacks = Snapshot.withoutReadObservation { callbacks.value }

    private suspend fun load() {
        currentCallbacks().onLoading?.invoke()
        when (val result = imageLoader.execute(request)) {
            is SuccessResult -> {
                val fromMemoryCache = result.dataSource == DataSource.MEMORY_CACHE
                val fadeMillis = (result.request.transitionFactory as? CrossfadeTransition.Factory)
                    ?.durationMillis
                    ?.takeIf { !fromMemoryCache && it > 0 }
                if (fadeMillis != null) alpha = 0f
                painter = result.drawable.toPainter()
                currentCallbacks().onSuccess?.invoke(fromMemoryCache)
                if (fadeMillis != null) {
                    animate(0f, 1f, animationSpec = tween(fadeMillis)) { value, _ -> alpha = value }
                }
            }
            is ErrorResult -> currentCallbacks().onError?.invoke()
        }
    }

    /** La imagen escalada con [contentScale], centrada y recortada a la caja (lo que hace `AsyncImage`). */
    fun draw(scope: DrawScope, contentScale: ContentScale) = with(scope) {
        val image = painter ?: return@with
        val source = image.intrinsicSize
        if (source.isUnspecified() || source.width <= 0f || source.height <= 0f) {
            with(image) { draw(size, alpha) }
            return@with
        }
        val scale = contentScale.computeScaleFactor(source, size)
        val drawn = Size(source.width * scale.scaleX, source.height * scale.scaleY)
        val offset = Alignment.Center.align(drawn.toIntSize(), size.toIntSize(), layoutDirection)
        clipRect {
            translate(offset.x.toFloat(), offset.y.toFloat()) { with(image) { draw(drawn, alpha) } }
        }
    }
}

private fun Size.isUnspecified() = this == Size.Unspecified

private fun Size.toIntSize() = IntSize(width.roundToInt(), height.roundToInt())

/** Las restricciones como tamaño de Coil (como `ConstraintsSizeResolver`): sin medir aún, `null`. */
private fun Constraints.toCoilSize(): CoilSize? {
    if (maxWidth == 0 && maxHeight == 0) return null
    val width = if (hasBoundedWidth) Dimension(maxWidth) else Dimension.Undefined
    val height = if (hasBoundedHeight) Dimension(maxHeight) else Dimension.Undefined
    return CoilSize(width, height)
}

private fun Drawable.toPainter(): Painter = when (this) {
    is BitmapDrawable -> BitmapPainter(bitmap.asImageBitmap())
    is ColorDrawable -> ColorPainter(Color(color))
    // Sin tamaño propio (una forma, un degradado): no hay nada que escalar.
    else -> if (intrinsicWidth > 0 && intrinsicHeight > 0) BitmapPainter(toBitmap().asImageBitmap()) else ColorPainter(Color.Transparent)
}
