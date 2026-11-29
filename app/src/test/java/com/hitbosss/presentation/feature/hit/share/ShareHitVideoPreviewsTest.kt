package com.hitbosss.presentation.feature.hit.share

import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import coil.Coil
import com.hitbosss.domain.model.HitDetail
import com.hitbosss.presentation.designsystem.hbTestImageLoader
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.feature.hit.figmaHit
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Las vistas previas de los vídeos en la hoja (F15.13b, revisión): al llegar el total «de N» se quedan las de antes hasta
 * tener las nuevas (sin volver al Skeleton: parpadeo); con otro Hit sí se van.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
class ShareHitVideoPreviewsTest {

    @get:Rule
    val compose = createComposeRule()

    @Before
    fun setUpCoil() = Coil.setImageLoader(hbTestImageLoader(ApplicationProvider.getApplicationContext()))

    @After
    fun resetCoil() = Coil.reset()

    private var hit: HitDetail by mutableStateOf(figmaHit())
    private var total: Int? by mutableStateOf(null)
    private val seen = mutableListOf<Map<ShareHitVideoFormat, ImageBitmap>?>()

    private fun start() {
        compose.setContent {
            HbTheme {
                val previews = rememberShareHitVideoPreviews(hit, total, 144.dp, 256.dp)
                SideEffect { seen += previews }
            }
        }
        compose.waitUntil(TIMEOUT) { seen.lastOrNull() != null }
    }

    @Test
    fun `al llegar el total se quedan las anteriores hasta tener las nuevas`() {
        start()
        val first = seen.last()
        total = 10_482
        compose.waitForIdle()
        compose.waitUntil(TIMEOUT) { seen.last() != null && seen.last() !== first }
        assertTrue(seen.dropWhile { it == null }.none { it == null })
    }

    @Test
    fun `con otro Hit vuelven al Skeleton`() {
        start()
        hit = figmaHit().copy(hitId = 805)
        compose.waitForIdle()
        compose.waitUntil(TIMEOUT) { seen.dropWhile { it == null }.any { it == null } }
        assertTrue(seen.dropWhile { it == null }.any { it == null })
    }

    private companion object {
        const val TIMEOUT = 15_000L
    }
}
