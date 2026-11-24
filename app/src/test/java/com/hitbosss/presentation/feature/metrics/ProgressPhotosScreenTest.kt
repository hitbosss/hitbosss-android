package com.hitbosss.presentation.feature.metrics

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.feature.metrics.ProgressFixtures.DEC_14_2025
import com.hitbosss.presentation.feature.metrics.ProgressFixtures.FEB_28_2026
import com.hitbosss.presentation.feature.metrics.ProgressFixtures.OCT_12_2025
import com.hitbosss.presentation.feature.metrics.ProgressFixtures.photo
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * Lo que la tarjeta de fotos y su hoja mandan al tocar (M5): «+», «Individual | Comparado», una miniatura y las dos filas
 * de «Añadir foto de progreso»; con una sola foto no hay selector de modo.
 */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
class ProgressPhotosScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private val actions = mutableListOf<ProgressAction>()

    private val three = PhysicalPhotos(listOf(photo(1, OCT_12_2025), photo(2, DEC_14_2025), photo(3, FEB_28_2026)))

    private fun show(photos: PhysicalPhotos = three, view: PhotoView = PhotoView(), sheet: PhysicalSheet? = null) {
        val state = ProgressUiState(
            physical = PhysicalContent.Loaded(ProgressFixtures.composition, photos = PhysicalSection.Ready(photos)),
            photoView = view,
            sheet = sheet,
        )
        compose.setContent { HbTheme { ProgressScreen(state = state, onAction = { actions += it }) } }
        compose.mainClock.advanceTimeBy(1_000)
        compose.waitForIdle()
    }

    @Test
    fun `el mas abre la hoja y Comparado cambia de modo`() {
        show()
        compose.onNodeWithContentDescription("Añadir foto de progreso").performScrollTo().performClick()
        compose.onNodeWithText("Comparado", ignoreCase = true).performScrollTo().performClick()
        assertEquals(listOf(ProgressAction.OpenAddPhoto, ProgressAction.SelectPhotoMode(PhotoMode.Compare)), actions)
    }

    @Test
    fun `tocar una miniatura la manda a comparar`() {
        show(view = PhotoView(PhotoMode.Compare))
        // performScrollTo solo movería la fila de miniaturas: se baja antes la página hasta el final.
        compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange))
            .performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, 100_000f) }
        // La miniatura del 14 dic 2025 (la foto grande de la izquierda es la del 12 oct).
        compose.onNodeWithContentDescription("Foto del 14 dic 2025").performClick()
        assertEquals(listOf<ProgressAction>(ProgressAction.ComparePhoto(1)), actions)
    }

    @Test
    fun `con una sola foto no hay Individual ni Comparado`() {
        show(PhysicalPhotos(listOf(photo(1, OCT_12_2025))))
        compose.onNodeWithText("Comparado", ignoreCase = true).assertDoesNotExist()
    }

    @Test
    fun `las filas de la hoja abren la camara o el selector`() {
        show(sheet = PhysicalSheet.AddPhoto)
        // La hoja va en su propia ventana (diálogo): se toca por su acción de semántica.
        compose.onNode(hasText("Hacer una foto") and hasClickAction()).performSemanticsAction(SemanticsActions.OnClick)
        compose.onNode(hasText("Elegir de la galería") and hasClickAction()).performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(listOf(ProgressAction.TakePhoto, ProgressAction.ChoosePhoto), actions)
    }
}
