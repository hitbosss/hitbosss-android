package com.hitbosss.presentation.feature.hit.share

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.core.graphics.drawable.toBitmap
import coil.decode.VideoFrameDecoder
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import coil.request.videoFramePercent
import com.hitbosss.R
import com.hitbosss.domain.model.HitDetail
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Vistas previas de los formatos de vídeo en el carrusel de la hoja (SHR-15): un fotograma del Hit con la capa de cada
 * formato pintada por el mismo renderer que el vídeo ([ShareHitFrameRenderer.drawPreview]): Épico con la tarjeta de
 * datos, Limpio A con el logo y Limpio B con la cabecera.
 */
object ShareHitVideoPreviews {

    /**
     * Las tres vistas previas de [hit] a [width] × [height] px (la tesela, 9:16).
     *
     * @param frame el fotograma del Hit (cualquier tamaño: se recorta para llenar), o `null` (fondo negro).
     * @param avatar la foto del usuario, o `null` (círculo con la inicial, como en el vídeo).
     */
    fun render(
        context: Context,
        hit: HitDetail,
        rankingTotal: Int?,
        frame: Bitmap?,
        avatar: Bitmap?,
        width: Int,
        height: Int,
        art: ShareHitArt = ShareHitArt.load(context),
    ): Map<ShareHitVideoFormat, Bitmap> {
        // Sin fotograma, la capa sobre negro.
        val base = frame?.let { ShareHitFrameRenderer.cover(it, width, height) }
            ?: Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply { eraseColor(android.graphics.Color.BLACK) }
        // El idioma de los recursos (es/en), como el vídeo.
        val locale = Locale.forLanguageTag(context.getString(R.string.ds_language_tag))
        return ShareHitVideoFormat.entries.associateWith { format ->
            // La duración solo mueve los tiempos: la vista previa pinta un instante fijo.
            val plan = ShareHitStoryboard.plan(hit, hit.segments.liftStart + PREVIEW_LIFT, rankingTotal, format = format)
            val renderer = ShareHitFrameRenderer(plan, ShareHitTexts.from(context, plan, locale), art, avatar)
            Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).also { out ->
                val canvas = Canvas(out)
                canvas.scale(width / ShareHitFrameRenderer.WIDTH, height / ShareHitFrameRenderer.HEIGHT)
                renderer.drawPreview(canvas, base)
            }
        }
    }

    /** Segundos de levantamiento que se le suponen al Hit para el plan de la vista previa. */
    private const val PREVIEW_LIFT = 10.0
}

/**
 * Las vistas previas de los formatos de vídeo de [hit] a [width] × [height]: baja el fotograma de la miniatura (el 50 %,
 * B36) y la foto del usuario con Coil y las pinta fuera del hilo principal. `null` mientras tanto o sin Hit.
 */
@Composable
fun rememberShareHitVideoPreviews(hit: HitDetail?, rankingTotal: Int?, width: Dp, height: Dp): Map<ShareHitVideoFormat, ImageBitmap>? {
    val context = LocalContext.current
    val density = LocalDensity.current
    val widthPx = with(density) { width.toPx() }.roundToInt()
    val heightPx = with(density) { height.toPx() }.roundToInt()
    // Con el Hit que las pintó: al llegar el total «de N» (u otro tamaño) se quedan las de antes hasta tener las nuevas,
    // sin volver al Skeleton (parpadeo); con otro Hit, sí.
    val previews by produceState<Pair<Int, Map<ShareHitVideoFormat, ImageBitmap>>?>(null, hit, rankingTotal, widthPx, heightPx) {
        if (hit == null || value?.first != hit.hitId) value = null
        if (hit == null) return@produceState
        val frame = hit.videoUrl?.let { loadShareHitFrame(context, it, widthPx, heightPx) }
        val avatar = hit.user.ref.profilePic?.let { loadShareHitAvatar(context, it) }
        value = hit.hitId to withContext(Dispatchers.Default) {
            ShareHitVideoPreviews.render(context, hit, rankingTotal, frame, avatar, widthPx, heightPx)
                .mapValues { it.value.asImageBitmap() }
        }
    }
    return previews?.second
}

/** El fotograma de la miniatura del Hit (`coil-video`, B36); `null` si no llega. */
private suspend fun loadShareHitFrame(context: Context, videoUrl: String, width: Int, height: Int): Bitmap? = runCatching {
    val request = ImageRequest.Builder(context)
        .data(videoUrl)
        .videoFramePercent(THUMBNAIL_FRAME)
        .decoderFactory(VideoFrameDecoder.Factory())
        .size(width, height)
        .allowHardware(false)
        .build()
    (context.imageLoader.execute(request) as? SuccessResult)?.drawable?.toBitmap()
}.getOrNull()

private const val THUMBNAIL_FRAME = 0.5
