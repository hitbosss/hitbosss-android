package com.hitbosss.core.dev

import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.HitDetail
import com.hitbosss.domain.model.HitStatus
import com.hitbosss.domain.model.HitUser
import com.hitbosss.domain.model.Level
import com.hitbosss.domain.model.Segments
import com.hitbosss.domain.model.Sport
import com.hitbosss.domain.model.UserRef
import com.hitbosss.domain.model.Weight
import com.hitbosss.domain.model.WeightUnit
import com.hitbosss.presentation.feature.hit.share.ShareHitArt
import com.hitbosss.presentation.feature.hit.share.ShareHitFrameRenderer
import com.hitbosss.presentation.feature.hit.share.ShareHitStoryboard
import com.hitbosss.presentation.feature.hit.share.ShareHitTexts
import com.hitbosss.presentation.feature.hit.share.ShareHitVideoFormat
import com.hitbosss.presentation.feature.hit.share.ShareHitVideoComposer
import com.hitbosss.presentation.feature.hit.share.lastFrame
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

/**
 * Vídeo de Compartir Hit con un MP4 local (A25), sin red ni API: con el extra [EXTRA_SAMPLE] (nombre de un fichero en
 * `Android/data/<app>/files/`, subido con `adb push`) monta el vídeo con los datos del Storyboard (Press de banca 60 kg,
 * 74,2 HP, #3 de 10.482, Principiante, +5 kg) en `share-sample.mp4` y saca con `MediaMetadataRetriever` los fotogramas
 * de los instantes del Storyboard a `share-frames/`, en la misma carpeta. Con [EXTRA_FORMAT] (`CleanA`, `CleanB`),
 * monta ese formato en `share-sample-<formato>.mp4` y saca sus fotogramas a `share-frames-<formato>/`. Solo se llama dentro de
 * `if (BuildConfig.DEV_HOOKS)`: en `release` R8 la elimina.
 */
object DevShareHitSample {
    const val EXTRA_SAMPLE = "dev_share_hit_sample"
    const val EXTRA_FORMAT = "dev_share_hit_format"
    private const val TAG = "HitbosssDevShareHit"

    /** Instantes del Storyboard · Compartir Hit, relativos al flash (el vídeo de Marcos: F = 7,07 s). */
    private val STORYBOARD = listOf(
        "01" to -7.07, "02" to -0.10, "03" to 0.0, "04" to 0.16, "05" to 0.68, "06" to 1.18, "07" to 1.68,
        "08" to 2.43, "09" to 2.78, "10" to 3.43, "11" to 6.73, "12" to 7.43, "13" to 7.78, "14" to 8.60,
    )

    fun handle(activity: ComponentActivity, intent: Intent?) {
        val name = intent?.getStringExtra(EXTRA_SAMPLE) ?: return
        intent.removeExtra(EXTRA_SAMPLE)
        // Un nombre que no existe no tumba la app: Épico.
        val format = intent.getStringExtra(EXTRA_FORMAT)
            ?.let { name -> ShareHitVideoFormat.entries.firstOrNull { it.name == name } }
            ?: ShareHitVideoFormat.Epic
        intent.removeExtra(EXTRA_FORMAT)
        val suffix = if (format == ShareHitVideoFormat.Epic) "" else "-${format.name}"
        val dir = activity.getExternalFilesDir(null) ?: return
        val source = File(dir, name)
        activity.lifecycleScope.launch {
            val started = System.currentTimeMillis()
            runCatching {
                val (duration, frame) = withContext(Dispatchers.IO) { lastFrame(source) }
                val plan = ShareHitStoryboard.plan(sampleHit(), duration, rankingTotal = 10_482, format = format)
                val locale = Locale.forLanguageTag(activity.getString(com.hitbosss.R.string.ds_language_tag))
                val renderer = ShareHitFrameRenderer(plan, ShareHitTexts.from(activity, plan, locale), ShareHitArt.load(activity), null)
                val output = File(dir, "share-sample$suffix.mp4")
                ShareHitVideoComposer(activity).compose(source, plan, renderer, frame, File(activity.cacheDir, "share_hit_sample"), output) {
                    Log.i(TAG, "progress ${(it * 100).toInt()}%")
                }
                withContext(Dispatchers.IO) { extractFrames(output, File(dir, "share-frames$suffix"), plan.flashAt) }
                plan.duration
            }.onSuccess { Log.i(TAG, "Done in ${System.currentTimeMillis() - started} ms (expected ${"%.2f".format(it)} s)") }
                .onFailure { Log.w(TAG, "Failed: ${it.javaClass.simpleName}: ${it.message} / ${it.cause}") }
        }
    }

    private fun extractFrames(video: File, out: File, flashAt: Double) {
        out.mkdirs()
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(video.absolutePath)
            for ((id, rel) in STORYBOARD) {
                val atUs = ((flashAt + rel).coerceAtLeast(0.0) * 1_000_000).toLong()
                val frame = retriever.getFrameAtTime(atUs, MediaMetadataRetriever.OPTION_CLOSEST) ?: continue
                File(out, "frame-$id.png").outputStream().use { frame.compress(Bitmap.CompressFormat.PNG, 100, it) }
            }
        } finally {
            retriever.release()
        }
    }

    private fun sampleHit() = HitDetail(
        hitId = 0,
        status = HitStatus.Published,
        user = HitUser(UserRef("dev", "Marcos Vidal", null, "ES"), hitsCount = 4),
        sport = Sport.Powerlifting,
        exercise = ExerciseId.BenchPress,
        position = 3,
        previousPosition = 16,
        improvement = Weight(5.0, WeightUnit.Kg),
        total = Weight(60.0, WeightUnit.Kg),
        load = emptyList(),
        hitPoints = 74.2,
        levelWeight = Level.Beginner,
        levelHitPoints = Level.Beginner,
        videoUrl = null,
        segments = Segments(0.0, 0.0, 0.0),
        performedAt = 1_794_740_400,
        publishedAt = null,
        isOwn = true,
        isHidden = false,
    )
}
