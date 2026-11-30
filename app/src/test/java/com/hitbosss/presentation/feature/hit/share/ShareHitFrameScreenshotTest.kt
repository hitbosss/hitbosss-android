package com.hitbosss.presentation.feature.hit.share

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.hitbosss.R
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.Level
import com.hitbosss.domain.model.Segments
import com.hitbosss.domain.model.Weight
import com.hitbosss.domain.model.WeightUnit
import com.hitbosss.presentation.feature.hit.figmaHit
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.Locale

/**
 * Fotogramas del vídeo de Compartir Hit (ANI-SH) a 1080 × 1920 en los instantes del Storyboard · Compartir Hit, con los
 * datos de Marcos (Press de banca 60 kg, 74,2 HP, #3 de 10.482, Principiante, +5 kg, 15 NOV 2026) y las variantes de Rustam
 * (100 kg, Nuevo récord, Avanzado) y Fran (285 kg, #1 de 1.412, 158,89 HP, Élite, sin etiqueta). El «vídeo» es la foto
 * de Press de banca del Figma (la del hero), sin avatar (círculo con inicial). Se comparan con el Figma con `/figma-check`.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "es-rES-w360dp-h640dp-xxhdpi")
class ShareHitFrameScreenshotTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    private val marcos = figmaHit(segments = Segments(0.0, 0.0, 0.0)).copy(
        exercise = ExerciseId.BenchPress,
        total = Weight(60.0, WeightUnit.Kg),
        hitPoints = 74.2,
        position = 3,
        levelWeight = Level.Beginner,
        improvement = Weight(5.0, WeightUnit.Kg),
        user = figmaHit().user.let { it.copy(ref = it.ref.copy(username = "Marcos Vidal")) },
        performedAt = LocalDate.of(2026, 11, 15).atStartOfDay().toEpochSecond(ZoneOffset.UTC) + 3_600,
    )
    /** Las imágenes de Limpio A/B y Épico del Figma pintan a Marcos con 100 kg. */
    private val marcos100 = marcos.copy(total = Weight(100.0, WeightUnit.Kg))
    private val rustam = marcos.copy(
        total = Weight(100.0, WeightUnit.Kg),
        levelWeight = Level.Advanced,
        improvement = null,
        user = marcos.user.let { it.copy(ref = it.ref.copy(username = "Rustam")) },
        performedAt = LocalDate.of(2026, 7, 22).atStartOfDay().toEpochSecond(ZoneOffset.UTC) + 3_600,
    )
    private val fran = marcos.copy(
        exercise = ExerciseId.Squat,
        total = Weight(285.0, WeightUnit.Kg),
        hitPoints = 158.89,
        position = 1,
        levelWeight = Level.Elite,
        improvement = Weight(0.0, WeightUnit.Kg),
        user = marcos.user.let { it.copy(ref = it.ref.copy(username = "fran_06h12")) },
        performedAt = LocalDate.of(2026, 5, 27).atStartOfDay().toEpochSecond(ZoneOffset.UTC) + 3_600,
    )

    private fun frame(
        name: String,
        time: Double,
        hit: com.hitbosss.domain.model.HitDetail = marcos,
        total: Int = 10_482,
        format: ShareHitVideoFormat = ShareHitVideoFormat.Epic,
    ) {
        val plan = ShareHitStoryboard.plan(hit, videoDuration = 7.07, rankingTotal = total, zone = ZoneOffset.UTC, format = format)
        val renderer = ShareHitFrameRenderer(plan, ShareHitTexts.from(context, plan, Locale("es", "ES")), ShareHitArt.load(context), avatar = null)
        val video = ShareHitFrameRenderer.cover(BitmapFactory.decodeResource(context.resources, R.drawable.im_hero_bench))
        val out = Bitmap.createBitmap(1080, 1920, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        if (time < plan.flashAt) {
            // Fase 1: el vídeo y encima la cabecera (la capa fija del export).
            val header = Bitmap.createBitmap(1080, 1920, Bitmap.Config.ARGB_8888)
            renderer.drawHeader(Canvas(header))
            canvas.drawBitmap(video, 0f, 0f, null)
            canvas.drawBitmap(header, 0f, 0f, null)
        } else {
            val gray = if (format == ShareHitVideoFormat.Epic) ShareHitFrameRenderer.grayscale(video) else null
            renderer.drawAfterFlash(canvas, time, base = video, gray = gray)
        }
        out.captureRoboImage("src/test/screenshots/ShareHitFrame_$name.png")
    }

    @Test fun f01_video() = frame("01_video", 0.0)

    @Test fun f03_flash() = frame("03_flash", 7.07)

    @Test fun f04_apaga() = frame("04_apaga", 7.23)

    @Test fun f05_pesoCrece() = frame("05_peso_crece", 7.95)

    @Test fun f06_soloPeso() = frame("06_solo_peso", 8.25)

    @Test fun f07_hitPoints() = frame("07_hitpoints", 8.75)

    @Test fun f08_ranking() = frame("08_ranking", 9.50)

    @Test fun f09_medalla() = frame("09_medalla", 9.85)

    @Test fun f10_etiqueta() = frame("10_etiqueta", 10.50)

    @Test fun f11_corte() = frame("11_corte", 13.80)

    @Test fun f11b_corteMitad() = frame("11b_corte_mitad", 13.88)

    @Test fun f12_isotipo() = frame("12_isotipo", 14.50)

    @Test fun f13_logo() = frame("13_logo", 14.85)

    @Test fun f14_tiendas() = frame("14_tiendas", 15.60)

    @Test fun f15_rustam() = frame("15_rustam", 10.60, rustam)

    @Test fun f16_fran() = frame("16_fran", 10.60, fran, total = 1_412)

    // Limpio A y Limpio B (F15.13b): `compartir-video-limpio-a.jpg` (el vídeo con el logo) y `…-limpio-b.jpg` (la
    // cabecera de la fase 1); al acabar el levantamiento, el corte y el cierre de Épico.

    @Test fun cleanA01_video() = frame("cleanA_01_video", 0.0, marcos100, format = ShareHitVideoFormat.CleanA)

    @Test fun cleanA02_corte() = frame("cleanA_02_corte", 7.20, marcos100, format = ShareHitVideoFormat.CleanA)

    @Test fun cleanA03_tiendas() = frame("cleanA_03_tiendas", 9.60, marcos100, format = ShareHitVideoFormat.CleanA)

    @Test fun cleanB01_video() = frame("cleanB_01_video", 0.0, marcos100, format = ShareHitVideoFormat.CleanB)

    @Test fun cleanB02_finLevantamiento() = frame("cleanB_02_fin", 7.07, marcos100, format = ShareHitVideoFormat.CleanB)

    @Test fun cleanB03_corte() = frame("cleanB_03_corte", 7.20, marcos100, format = ShareHitVideoFormat.CleanB)

    /** La vista previa de Épico a tamaño del vídeo: la tarjeta entera, como `compartir-video-epico.jpg`. */
    @Test
    fun previewEpic() {
        val plan = ShareHitStoryboard.plan(marcos100.copy(levelWeight = Level.Intermediate), 7.07, 10_482, ZoneOffset.UTC)
        val renderer = ShareHitFrameRenderer(plan, ShareHitTexts.from(context, plan, Locale("es", "ES")), ShareHitArt.load(context), avatar = null)
        val video = BitmapFactory.decodeResource(context.resources, R.drawable.im_hero_bench)
        val out = Bitmap.createBitmap(1080, 1920, Bitmap.Config.ARGB_8888)
        renderer.drawPreview(Canvas(out), ShareHitFrameRenderer.cover(video, 432, 768))
        out.captureRoboImage("src/test/screenshots/ShareHitFrame_preview_epic.png")
    }
}
