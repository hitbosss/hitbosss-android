package com.hitbosss.presentation.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureScreenRoboImage
import com.hitbosss.presentation.designsystem.components.HbModalSheet
import com.hitbosss.presentation.designsystem.components.HbOptionRow
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * `HbModalSheet` abierta a pantalla completa (390 × 844, en su ventana: `captureScreenRoboImage`), para `/figma-check`
 * contra la hoja «Ordenar por» de Ranking/Flujo 04 (RNK-04.2, X 1030 Y 264 W 390 H 844; la hoja ocupa de 614 a 842):
 * asa, «Ordenar por» / «Cerrar» y las dos opciones (`HbOptionRow`, de F1.5) con 8 entre ellas y 16 de margen.
 * Robolectric pinta la ventana de la hoja sin velo y sin barra de navegación: se compara la hoja, no lo de detrás.
 * - Sin dibujo: oscuro (`bg/surface` #1C1C1C, Preguntas 27) y una hoja sin título con «Cerrar».
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HbModalSheetScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private fun capture(content: @Composable () -> Unit) {
        compose.setContent {
            HbTheme { Box(Modifier.fillMaxSize().background(HbTheme.colors.bgCanvas)) }
            HbTheme { content() }
        }
        compose.waitForIdle()
        captureScreenRoboImage()
    }

    @Test @Config(qualifiers = LIGHT)
    fun sortLight() = capture { Sort("Ordenar por") }

    @Test @Config(qualifiers = DARK)
    fun sortDark() = capture { Sort("Ordenar por") }

    @Test @Config(qualifiers = LIGHT)
    fun noTitleLight() = capture { Sort(null) }

    private companion object {
        const val LIGHT = "es-rES-w390dp-h844dp-xxhdpi"
        const val DARK = "es-rES-w390dp-h844dp-night-xxhdpi"
    }
}

// `HbModalSheet` expone el `SheetState` de M3, experimental en el BOM actual: quien la llama hace opt-in.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Sort(title: String?) {
    HbModalSheet(onDismissRequest = {}, title = title) {
        Column(
            Modifier
                .selectableGroup()
                .padding(start = HbSpacing.md, end = HbSpacing.md, bottom = HbSpacing.xl3),
            verticalArrangement = Arrangement.spacedBy(HbSpacing.xs),
        ) {
            HbOptionRow("Peso levantado", selected = true, onClick = {}, note = "Kilos en la barra")
            HbOptionRow("HitPoints", selected = false, onClick = {}, note = "Peso levantado y tu peso corporal")
        }
    }
}
