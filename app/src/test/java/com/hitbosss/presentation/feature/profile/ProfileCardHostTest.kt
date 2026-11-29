package com.hitbosss.presentation.feature.profile

import android.content.Intent
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import coil.Coil
import com.hitbosss.core.media.ImageExporter
import com.hitbosss.core.media.PngImage
import com.hitbosss.domain.model.ProfileStats
import com.hitbosss.domain.model.WeightUnit
import com.hitbosss.presentation.designsystem.HbTestImages
import com.hitbosss.presentation.designsystem.hbTestImageLoader
import com.hitbosss.presentation.designsystem.theme.HbTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.ByteArrayOutputStream
import java.io.File

/**
 * La hoja del cromo con su ViewModel y el exportador falso (PRF-03): «Más» abre la hoja del sistema con el enlace de tu
 * perfil y, si el cromo no se puede dibujar, «Guardar» vuelve a su estado con el aviso de error.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
class ProfileCardHostTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Before
    fun setUpCoil() = Coil.setImageLoader(hbTestImageLoader(ApplicationProvider.getApplicationContext()))

    @After
    fun resetCoil() = Coil.reset()

    private class FakeImages : ImageExporter {
        val saved = mutableListOf<Pair<String, ByteArray>>()

        override suspend fun saveToGallery(fileName: String, image: PngImage): Result<Uri?> {
            val bytes = ByteArrayOutputStream().also { image.writePng(it) }.toByteArray()
            saved += fileName to bytes
            return Result.success(null)
        }

        override suspend fun saveVideoToGallery(fileName: String, file: File): Result<Uri?> = error("no usado")

        override suspend fun pruneShared() = Unit

        override suspend fun shareableUri(fileName: String, image: PngImage): Result<Uri> =
            Result.success(Uri.parse("content://com.hitbosss.fileprovider/shared/$fileName"))
    }

    private val images = FakeImages()
    private val vm = ProfileCardViewModel(images)
    private val user = ProfileFixtures.user().let { it.copy(ref = it.ref.copy(username = "Marcos_Vidal", profilePic = HbTestImages.PHOTO)) }

    private fun open() {
        compose.setContent {
            HbTheme { ProfileCardHost(vm, profileCardContent(user, ProfileStats.totals(user.bests, WeightUnit.Kg))) }
        }
        compose.runOnUiThread { vm.onAction(ProfileCardAction.Open("Marcos_Vidal", "uid-marcos")) }
        compose.mainClock.advanceTimeBy(1_000)
        compose.waitForIdle()
    }

    private fun tap(tag: String) {
        compose.onNodeWithTag(tag).performSemanticsAction(SemanticsActions.OnClick)
    }

    /**
     * Robolectric no sabe pasar una capa de Compose a un mapa de bits (`toImageBitmap` pide dibujar un RenderNode en
     * software): el dibujo falla y se ve el camino de error de PRF-03.4. El PNG de verdad se comprueba en el emulador y
     * su aspecto, con la captura del cromo a 1080 × 1920 de [ProfileCardScreenshotTest].
     */
    @Test
    fun `si el cromo no se puede dibujar Guardar vuelve a su estado y avisa sin guardar nada`() {
        open()

        tap("profile_card_save")
        compose.waitUntil(timeoutMillis = 10_000) {
            compose.mainClock.advanceTimeBy(100)
            compose.onAllNodesWithText("No se pudo guardar. Reinténtalo").fetchSemanticsNodes().isNotEmpty()
        }

        assertEquals(CardSaveState.Idle, vm.state.value.save)
        assertTrue(images.saved.isEmpty())
        compose.onNodeWithText("GUARDAR").assertExists()
    }

    @Test
    fun `mas abre la hoja del sistema con el enlace de tu perfil`() {
        open()

        tap("profile_card_more")
        compose.waitForIdle()
        val chooser = shadowOf(compose.activity).nextStartedActivity
        assertEquals(Intent.ACTION_CHOOSER, chooser.action)
        @Suppress("DEPRECATION")
        val send = chooser.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)!!
        assertEquals(
            "Mira mi perfil en HitBosss: http://10.0.2.2:3001/api/deeplink/profile/uid-marcos",
            send.getStringExtra(Intent.EXTRA_TEXT),
        )
    }
}
