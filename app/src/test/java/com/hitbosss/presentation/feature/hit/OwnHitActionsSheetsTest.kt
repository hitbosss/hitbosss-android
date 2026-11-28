package com.hitbosss.presentation.feature.hit

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hitbosss.presentation.designsystem.theme.HbTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * «Menú · Hit» y su Dialog (Perfil · Flujos 11–13): Editar inicio · Archivar · Eliminar en un Hit del perfil, Mostrar
 * en el perfil · Eliminar en uno archivado; cada opción manda su acción; el Dialog Destructive lleva el ejercicio y el
 * peso (y la frase del ranking si es el que cuenta) y confirma o cancela; el menú se coloca sobre lo que lo abrió.
 */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
class OwnHitActionsSheetsTest {

    @get:Rule
    val compose = createComposeRule()

    private val actions = mutableListOf<OwnHitAction>()

    private fun show(state: OwnHitActionsUiState) {
        compose.setContent { HbTheme { OwnHitActionsSheets(state = state, onAction = { actions += it }) } }
        compose.mainClock.advanceTimeBy(1_000)
        compose.waitForIdle()
    }

    /** El menú y el Dialog son otra ventana: se tocan con la acción de la semántica (Robolectric no les inyecta toques). */
    private fun SemanticsNodeInteraction.tap() {
        performSemanticsAction(SemanticsActions.OnClick)
        compose.mainClock.advanceTimeBy(1_000)
        compose.waitForIdle()
    }

    @Test
    fun `un Hit del perfil ofrece Editar inicio, Archivar y Eliminar`() {
        show(OwnHitActionsUiState(menu = ownTarget(hidden = false)))
        compose.onNodeWithText("Editar inicio").assertExists()
        compose.onNodeWithText("Eliminar").assertExists()
        compose.onNodeWithText("Mostrar en el perfil").assertDoesNotExist()
        compose.onNodeWithText("Archivar").tap()
        assertEquals(listOf<OwnHitAction>(OwnHitAction.ToggleVisibility), actions)
    }

    @Test
    fun `un Hit archivado ofrece Mostrar en el perfil y Eliminar`() {
        show(OwnHitActionsUiState(menu = ownTarget(hidden = true)))
        compose.onNodeWithText("Archivar").assertDoesNotExist()
        compose.onNodeWithText("Editar inicio").assertDoesNotExist()
        compose.onNodeWithText("Eliminar").assertExists()
        compose.onNodeWithText("Mostrar en el perfil").tap()
        assertEquals(listOf<OwnHitAction>(OwnHitAction.ToggleVisibility), actions)
    }

    @Test
    fun `Editar inicio manda su accion`() {
        show(OwnHitActionsUiState(menu = ownTarget()))
        compose.onNodeWithTag(OWN_HIT_EDIT_TAG).tap()
        assertEquals(listOf<OwnHitAction>(OwnHitAction.EditStart), actions)
    }

    @Test
    fun `Eliminar pide confirmacion`() {
        show(OwnHitActionsUiState(menu = ownTarget()))
        compose.onNodeWithTag(OWN_HIT_DELETE_TAG).tap()
        assertEquals(listOf<OwnHitAction>(OwnHitAction.AskDelete), actions)
    }

    @Test
    fun `el Dialog dice el ejercicio y el peso, confirma con Eliminar y cancela con Cancelar`() {
        show(OwnHitActionsUiState(confirmDelete = ownTarget(ranked = false)))
        compose.onNodeWithText("¿ELIMINAR ESTE HIT?").assertExists()
        compose.onNodeWithText(
            "Se borrará el vídeo de tu Sentadilla de 205\u00A0kg y dejará de contar en tus métricas. No se puede deshacer.",
        ).assertExists()
        compose.onNodeWithText("ELIMINAR").tap()
        compose.onNodeWithText("CANCELAR").tap()
        assertEquals(listOf(OwnHitAction.ConfirmDelete, OwnHitAction.DismissDelete), actions)
    }

    @Test
    fun `si es el Hit que cuenta en el ranking el Dialog lo avisa`() {
        show(OwnHitActionsUiState(confirmDelete = ownTarget(ranked = true)))
        compose.onNodeWithText("Saldrás del ranking de Sentadilla o contará tu siguiente mejor Hit.", substring = true)
            .assertExists()
    }

    @Test
    fun `el menu va al borde izquierdo de lo que lo abrio, 36 por debajo de su borde superior y dentro de la ventana`() {
        val density = Density(3f)
        val window = IntSize(1170, 2532)
        val menu = IntSize(660, 558)
        fun at(anchor: IntRect?, direction: LayoutDirection = LayoutDirection.Ltr) =
            OwnHitMenuPosition(anchor, density).calculatePosition(IntRect.Zero, window, direction, menu)

        // 12.1: la segunda miniatura (138, 481) → el menú en (138, 517).
        assertEquals(IntOffset(414, 1551), at(IntRect(414, 1443, 756, 2052)))
        // La tercera columna: pegado al margen derecho (16).
        assertEquals(IntOffset(1170 - 48 - 660, 1551), at(IntRect(780, 1443, 1122, 2052)))
        // Abajo del todo: sube hasta caber.
        assertEquals(IntOffset(414, 2532 - 48 - 558), at(IntRect(414, 2300, 756, 2500)))
        // El ⋯ de Ver Hit, arriba a la derecha.
        assertEquals(IntOffset(1170 - 48 - 660, 132 + 108), at(IntRect(1026, 132, 1170, 276)))
        // RTL: alineado por la derecha.
        assertEquals(IntOffset(756 - 660, 1551), at(IntRect(414, 1443, 756, 2052), LayoutDirection.Rtl))
        // Sin dónde: centrado.
        assertEquals(IntOffset((1170 - 660) / 2, (2532 - 558) / 2), at(null))
    }
}
