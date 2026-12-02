package com.hitbosss.presentation.feature.metrics

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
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
import com.hitbosss.domain.model.ProgressPhoto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * Lo que la tarjeta de fotos y su hoja mandan al tocar (M5): «+», «Individual | Comparado», una miniatura y las dos filas
 * de «Añadir foto de progreso»; con una sola foto no hay selector de modo. Y la pulsación larga de una foto, su menú, el
 * diálogo de borrar y la hoja de reemplazar (D9). Con la cámara negada, «Necesitamos tu cámara» (MTF-13.6) en lugar de
 * Físico: «Dar permiso», «Ahora no» y atrás.
 */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
class ProgressPhotosScreenTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val actions = mutableListOf<ProgressAction>()

    private val three = PhysicalPhotos(listOf(photo(1, OCT_12_2025), photo(2, DEC_14_2025), photo(3, FEB_28_2026)))

    private fun show(
        photos: PhysicalPhotos = three,
        view: PhotoView = PhotoView(),
        sheet: PhysicalSheet? = null,
        menu: PhotoMenu? = null,
        deletion: ProgressPhoto? = null,
        uploading: Boolean = false,
        cameraPermission: Boolean = false,
    ) {
        val state = ProgressUiState(
            physical = PhysicalContent.Loaded(ProgressFixtures.composition, photos = PhysicalSection.Ready(photos)),
            photoView = view,
            sheet = sheet,
            photoMenu = menu,
            photoDeletion = deletion,
            uploadingPhoto = uploading,
            cameraPermission = cameraPermission,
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

    // Reemplazar y borrar (D9)

    @Test
    fun `mantener pulsada la foto de Individual abre su menu con sus limites`() {
        show()
        // performScrollTo también movería el pager (y su desplazamiento se quedaría con el toque): se baja la página.
        compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange))
            .performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, 100_000f) }
        compose.onNodeWithContentDescription("Foto del 28 feb 2026").performTouchInput { longClick() }
        compose.waitForIdle()
        val open = actions.single() as ProgressAction.OpenPhotoMenu
        assertEquals(3L, open.photo.id)
        assertNotNull(open.anchor)
    }

    @Test
    fun `TalkBack abre el menu de una foto de Comparado y de una miniatura con Opciones de la foto`() {
        show(view = PhotoView(PhotoMode.Compare))
        compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange))
            .performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, 100_000f) }
        // La foto grande de la izquierda (12 oct) y la miniatura del 14 dic.
        compose.onAllNodesWithContentDescription("Foto del 12 oct 2025")[0].performSemanticsAction(SemanticsActions.OnLongClick)
        compose.onNodeWithContentDescription("Foto del 14 dic 2025").performSemanticsAction(SemanticsActions.OnLongClick)
        assertEquals(listOf(1L, 2L), actions.map { (it as ProgressAction.OpenPhotoMenu).photo.id })
        compose.onNodeWithContentDescription("Foto del 14 dic 2025")
            .assert(SemanticsMatcher("Opciones de la foto") { it.config[SemanticsActions.OnLongClick].label == "Opciones de la foto" })
    }

    @Test
    fun `el menu manda Reemplazar foto y Eliminar foto`() {
        show(menu = PhotoMenu(three.photos[1], null))
        compose.onNode(hasText("Reemplazar foto") and hasClickAction()).performSemanticsAction(SemanticsActions.OnClick)
        compose.onNode(hasText("Eliminar foto") and hasClickAction()).performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(listOf(ProgressAction.ReplacePhoto, ProgressAction.AskDeletePhoto), actions)
    }

    @Test
    fun `mientras se sube una foto el menu solo deja Eliminar foto`() {
        show(menu = PhotoMenu(three.photos[1], null), uploading = true)
        compose.onNodeWithText("Reemplazar foto").assertDoesNotExist()
        compose.onNodeWithText("Eliminar foto").assertExists()
    }

    @Test
    fun `el dialogo dice la fecha de la foto y Eliminar o Cancelar mandan lo suyo`() {
        show(deletion = three.photos[1])
        compose.onNodeWithText("Se eliminará la foto del 14 dic 2025. No se puede deshacer.").assertExists()
        compose.onNodeWithText("ELIMINAR").performClick()
        compose.onNodeWithText("CANCELAR").performClick()
        assertEquals(listOf(ProgressAction.ConfirmDeletePhoto, ProgressAction.DismissDeletePhoto), actions)
    }

    @Test
    fun `la hoja de reemplazar lleva su titulo y sus filas abren la camara o el selector`() {
        show(sheet = PhysicalSheet.ReplacePhoto(three.photos[1]))
        compose.onNodeWithText(
            "Haz una foto o elige una de tu galería. Mantendrá la fecha, el peso, la grasa y el músculo de la foto que sustituye.",
        ).assertExists()
        compose.onNode(hasText("Hacer una foto") and hasClickAction()).performSemanticsAction(SemanticsActions.OnClick)
        compose.onNode(hasText("Elegir de la galería") and hasClickAction()).performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(listOf(ProgressAction.TakePhoto, ProgressAction.ChoosePhoto), actions)
    }

    // Permiso de cámara (MTF-13.6 con la cámara)

    @Test
    fun `con la camara negada Necesitamos tu camara sustituye a Fisico y sus botones mandan lo suyo`() {
        show(cameraPermission = true)
        compose.onNodeWithText("Necesitamos tu cámara", ignoreCase = true).assertExists()
        compose.onNodeWithText(
            "Para hacerte la foto, HitBosss necesita acceso a la cámara. Puedes cambiarlo en Ajustes.",
        ).assertExists()
        compose.onNodeWithText("Evolución visual", ignoreCase = true).assertDoesNotExist()
        compose.onNodeWithText("Físico", ignoreCase = true).assertExists()
        compose.onNodeWithText("Dar permiso", ignoreCase = true).performClick()
        compose.onNodeWithText("Ahora no", ignoreCase = true).performClick()
        assertEquals(listOf(ProgressAction.GrantCameraPermission, ProgressAction.DismissCameraPermission), actions)
    }

    @Test
    fun `atras con el aviso de la camara vuelve a Fisico`() {
        show(cameraPermission = true)
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        assertEquals(listOf(ProgressAction.DismissCameraPermission), actions)
    }

    @Test
    fun `sin el aviso de la camara atras no se intercepta`() {
        show()
        var enabled = true
        compose.runOnUiThread { enabled = compose.activity.onBackPressedDispatcher.hasEnabledCallbacks() }
        assertEquals(false, enabled)
    }
}
