package com.hitbosss.presentation.feature.upload

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.hitbosss.R
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.LoadPart
import com.hitbosss.domain.model.LoadType
import com.hitbosss.domain.model.Sport
import com.hitbosss.domain.model.Weight
import com.hitbosss.domain.model.WeightUnit
import java.io.File

/**
 * Vídeo de las capturas y los tests de interacción de Revisar Hit: un fotograma fijo (la foto de Sentadilla del Figma),
 * sin reproductor; cuenta los toques y los saltos.
 */
internal class StillReviewVideo(private val position: Double = 0.0) : ReviewVideo {
    override var isPlaying by mutableStateOf(false)
        private set
    override val isLoading = false
    override val failed = false
    var toggles by mutableIntStateOf(0)
        private set
    var pauses by mutableIntStateOf(0)
        private set
    val seeks = mutableListOf<Double>()

    override fun positionSeconds() = position
    override fun seekTo(seconds: Double) {
        seeks += seconds
    }

    override fun progress() = 0f
    override fun toggle() {
        toggles++
        isPlaying = !isPlaying
    }

    override fun pause() {
        pauses++
        isPlaying = false
    }

    override fun retry() = Unit

    @Composable
    override fun Frame(modifier: Modifier) {
        Image(painterResource(R.drawable.im_hero_squat), contentDescription = null, modifier, contentScale = ContentScale.Crop)
    }
}

/** Miniaturas de la tira: la misma foto, como en el Figma. */
internal fun stillFrames(context: Context, count: Int = 8): List<ImageBitmap> {
    val photo = BitmapFactory.decodeResource(context.resources, R.drawable.im_hero_squat)
    val frame = Bitmap.createScaledBitmap(photo, FRAME_W, photo.height * FRAME_W / photo.width, true)
    return List(count) { frame.asImageBitmap() }
}

/**
 * El Hit del Figma (Flujo 09 r0c4): Powerhit · Sentadilla · 180 kg (20 + 160), recorte de 0:34 en una grabación de 43 s
 * con el «Inicio» en el segundo 14.
 */
internal fun figmaReview(
    frames: List<ImageBitmap> = emptyList(),
    timeline: ReviewTimeline? = ReviewTimeline(duration = 43.0, trimStart = 4.3, trimEnd = 38.3, liftStart = 14.0),
    publishing: Boolean = false,
    checkWeight: Boolean = false,
) = ReviewHitUiState(
    sport = Sport.Powerlifting,
    exercise = ExerciseId.Squat,
    total = Weight(180.0, WeightUnit.Kg),
    load = listOf(LoadPart(LoadType.Bar, Weight(20.0, WeightUnit.Kg)), LoadPart(LoadType.Plates, Weight(160.0, WeightUnit.Kg))),
    video = File("/video.mp4"),
    timeline = timeline,
    frames = frames,
    publishing = publishing,
    checkWeight = checkWeight,
)

private const val FRAME_W = 120
