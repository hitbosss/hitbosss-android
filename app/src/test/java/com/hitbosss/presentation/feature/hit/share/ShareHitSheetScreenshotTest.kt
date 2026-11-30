package com.hitbosss.presentation.feature.hit.share

import androidx.activity.ComponentActivity
import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import coil.Coil
import com.github.takahirom.roborazzi.captureScreenRoboImage
import com.hitbosss.R
import com.hitbosss.domain.model.HitDetail
import com.hitbosss.presentation.designsystem.components.HbToastType
import com.hitbosss.presentation.designsystem.components.showHbToast
import com.hitbosss.presentation.designsystem.hbTestImageLoader
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.HbWindow
import com.hitbosss.presentation.feature.hit.HitDetailScreen
import com.hitbosss.presentation.feature.hit.StillHitVideo
import com.hitbosss.presentation.feature.hit.figmaHit
import com.hitbosss.presentation.feature.hit.loaded
import com.hitbosss.presentation.navigation.MainScaffold
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Hoja «Compartir Hit» (Sharering · Flujo 15 Android, marcos 15.2–15.6 de 390 × 844) sobre Ver Hit, con los insets del
 * Figma Android, en claro y en oscuro: Vídeo con Épico, Limpio A y Limpio B; Imagen con Tarjeta oscura y Minimal. Y los
 * estados sin dibujo: leyendo el Hit (desde el modal «Hit publicado») y el aviso «Enlace copiado» (17.2, hasta Android
 * 12). Las vistas previas de vídeo las pinta el renderer del vídeo sobre un fotograma fijo (la foto de Press de banca del
 * Figma, como sus vistas previas de Marcos); las de imagen, la misma pieza que el PNG (F15.13c). Y el Hit ya leído con
 * las vistas previas de vídeo aún sin pintar. Y el Flujo 16: «Preparando tu vídeo» (16.2), el error con «Reintentar»
 * (16.6) y «Vídeo guardado en la galería» (16.7).
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ShareHitSheetScreenshotTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Before
    fun setUpCoil() = Coil.setImageLoader(hbTestImageLoader(ApplicationProvider.getApplicationContext()))

    @After
    fun resetCoil() = Coil.reset()

    private val open = ShareHitSheet(hitId = 812, hit = figmaHit(), rankingTotal = 10_482)

    /** Las vistas previas de verdad (el mismo renderer que el vídeo) a 144 × 256 en xxhdpi, sin Coil. */
    private fun previews(hit: HitDetail, total: Int?): Map<ShareHitVideoFormat, ImageBitmap> {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val frame = BitmapFactory.decodeResource(context.resources, R.drawable.im_hero_bench)
        return ShareHitVideoPreviews.render(context, hit, total, frame, avatar = null, width = 432, height = 768)
            .mapValues { it.value.asImageBitmap() }
    }

    /** Un aviso de la hoja: tipo, texto y acción. */
    private data class Toast(val type: HbToastType, val message: String, val action: String? = null)

    private fun capture(
        sheet: ShareHitSheet,
        toast: Toast? = null,
        withPreviews: Boolean = true,
        preparing: Float? = null,
    ) {
        compose.runOnUiThread { WindowCompat.setDecorFitsSystemWindows(compose.activity.window, false) }
        compose.setContent {
            HbTheme {
                HbWindow {
                    MainScaffold(
                        selectedTab = null,
                        onSelectTab = {},
                        showUploadHit = false,
                        onUploadHit = {},
                        toastHostState = remember { SnackbarHostState() },
                    ) {
                        HitDetailScreen(
                            state = loaded(),
                            onAction = {},
                            onBack = {},
                            video = { _, start, _ -> remember(start) { StillHitVideo(progress = 0.33f) } },
                        )
                    }
                    val toasts = remember { SnackbarHostState() }
                    if (toast != null) LaunchedEffect(Unit) { toasts.showHbToast(toast.type, toast.message, toast.action) }
                    if (preparing != null) {
                        // 16.2: el diálogo sobre Ver Hit; la hoja, oculta mientras.
                        ShareHitPreparingDialog(progress = { preparing }, onCancel = {})
                    } else {
                        ShareHitSheet(
                            sheet = sheet,
                            toasts = toasts,
                            onAction = {},
                            videoPreviews = sheet.hit?.takeIf { withPreviews }?.let { previews(it, sheet.rankingTotal) },
                        )
                    }
                }
            }
        }
        compose.runOnUiThread {
            val decor = compose.activity.window.decorView
            val density = decor.resources.displayMetrics.density
            val insets = WindowInsetsCompat.Builder()
                .setInsets(WindowInsetsCompat.Type.statusBars(), Insets.of(0, (40 * density).toInt(), 0, 0))
                .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, 0, (16 * density).toInt()))
                .build()
            ViewCompat.dispatchApplyWindowInsets(decor, insets)
        }
        compose.mainClock.advanceTimeBy(2_000)
        compose.waitForIdle()
        captureScreenRoboImage()
    }

    // 15.2 Vídeo · Épico

    @Test @Config(qualifiers = LIGHT)
    fun epicLight() = capture(open)

    @Test @Config(qualifiers = DARK)
    fun epicDark() = capture(open)

    // 15.3 Vídeo · Limpio A

    @Test @Config(qualifiers = LIGHT)
    fun cleanALight() = capture(open.copy(videoPage = 1))

    @Test @Config(qualifiers = DARK)
    fun cleanADark() = capture(open.copy(videoPage = 1))

    // 15.4 Vídeo · Limpio B

    @Test @Config(qualifiers = LIGHT)
    fun cleanBLight() = capture(open.copy(videoPage = 2))

    @Test @Config(qualifiers = DARK)
    fun cleanBDark() = capture(open.copy(videoPage = 2))

    // 15.5 Imagen · Tarjeta oscura

    @Test @Config(qualifiers = LIGHT)
    fun darkCardLight() = capture(open.copy(tab = ShareHitTab.Image))

    @Test @Config(qualifiers = DARK)
    fun darkCardDark() = capture(open.copy(tab = ShareHitTab.Image))

    // 15.5 Imagen · Tarjeta clara (el Figma solo dibuja la oscura en la hoja)

    @Test @Config(qualifiers = LIGHT)
    fun lightCardLight() = capture(open.copy(tab = ShareHitTab.Image, imagePage = 1))

    @Test @Config(qualifiers = DARK)
    fun lightCardDark() = capture(open.copy(tab = ShareHitTab.Image, imagePage = 1))

    // 15.6 Imagen · Minimal

    @Test @Config(qualifiers = LIGHT)
    fun minimalLight() = capture(open.copy(tab = ShareHitTab.Image, imagePage = 2))

    @Test @Config(qualifiers = DARK)
    fun minimalDark() = capture(open.copy(tab = ShareHitTab.Image, imagePage = 2))

    // Sin dibujo: leyendo el Hit (desde el modal) y «Enlace copiado» (17.2)

    @Test @Config(qualifiers = LIGHT)
    fun loadingLight() = capture(ShareHitSheet(hitId = 812))

    @Test @Config(qualifiers = DARK)
    fun loadingDark() = capture(ShareHitSheet(hitId = 812))

    /** El Hit ya leído y las vistas previas de vídeo aún pintándose: Skeleton en las teselas de vídeo. */
    @Test @Config(qualifiers = LIGHT)
    fun previewsPendingLight() = capture(open, withPreviews = false)

    @Test @Config(qualifiers = DARK)
    fun previewsPendingDark() = capture(open, withPreviews = false)

    @Test @Config(qualifiers = LIGHT)
    fun linkCopiedLight() = capture(open, toast = Toast(HbToastType.Success, "Enlace copiado"))

    // Flujo 16 (F15.13d): 16.2 «Preparando tu vídeo» (la barra a 150 de 252, como el Figma), 16.6 error con
    // «Reintentar» y 16.7 «Vídeo guardado en la galería» con «Ver», las dos sobre la hoja en Limpio B.

    @Test @Config(qualifiers = LIGHT)
    fun preparingLight() = capture(open, preparing = PREPARING)

    @Test @Config(qualifiers = DARK)
    fun preparingDark() = capture(open, preparing = PREPARING)

    @Test @Config(qualifiers = LIGHT)
    fun prepareErrorLight() = capture(open.copy(videoPage = 2), toast = PREPARE_ERROR)

    @Test @Config(qualifiers = DARK)
    fun prepareErrorDark() = capture(open.copy(videoPage = 2), toast = PREPARE_ERROR)

    @Test @Config(qualifiers = LIGHT)
    fun videoSavedLight() = capture(open.copy(videoPage = 2), toast = VIDEO_SAVED)

    @Test @Config(qualifiers = DARK)
    fun videoSavedDark() = capture(open.copy(videoPage = 2), toast = VIDEO_SAVED)

    private companion object {
        const val PREPARING = 150f / 252f
        val PREPARE_ERROR = Toast(HbToastType.Error, "No se pudo preparar el vídeo. Inténtalo de nuevo.", "Reintentar")
        val VIDEO_SAVED = Toast(HbToastType.Success, "Vídeo guardado en la galería", "Ver")
        const val LIGHT = "es-rES-w390dp-h844dp-xxhdpi"
        const val DARK = "es-rES-w390dp-h844dp-night-xxhdpi"
    }
}
