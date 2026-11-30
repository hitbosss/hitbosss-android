package com.hitbosss.presentation.designsystem.components

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.hitbosss.R
import com.hitbosss.core.dev.devTestTagsAsResourceId
import com.hitbosss.presentation.designsystem.theme.HbRadius
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbTheme
import kotlinx.coroutines.launch

/**
 * Hoja modal del DS (ds-navigation-feedback.md, contenedor de Sheet Header; medido en Ranking/Flujo 04): el
 * `ModalBottomSheet` de Material 3 a todo el ancho (como mucho 480 dp, B32) con esquinas superiores de 24
 * (`radius/xl`), fondo `bg/surface` (en oscuro #1C1C1C: no está dibujado, Preguntas 27), velo `bg/overlay`, el asa del
 * DS ([HbSheetHandle]) y la cabecera ([HbSheetHeader]). Mide lo que su contenido, que empieza a 68 del borde (sin
 * título ni «Cerrar», a 12) y lleva por debajo el inset de la barra del sistema.
 *
 * «Cerrar», tocar el velo, deslizar hacia abajo y atrás cierran la hoja animando y después llaman a [onDismissRequest].
 * La ventana de la hoja es otra raíz de Compose, con sus barras del sistema ([HbSystemBars], iconos según el tema de la
 * app y no el del sistema): los `testTag` de su contenido salen como resource-id con `DEV_HOOKS`
 * (como en la raíz de la app).
 *
 * @param title en frase («Ordenar por»); `null` = sin título.
 * @param modifier va a la hoja (la superficie que se arrastra).
 * @param sheetState el de M3 (p. ej. `skipPartiallyExpanded = true` para abrir entera una hoja alta).
 * @param scrim `false` = sin velo propio (lo pone otro encima: el tutorial, TUT-02.4).
 * @param content las opciones (con 16 de margen lateral, que pone quien llama).
 *
 * Como expone el `SheetState` de M3 (experimental en el BOM actual), quien la llama necesita
 * `@OptIn(ExperimentalMaterial3Api::class)`.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HbModalSheet(
    onDismissRequest: () -> Unit,
    title: String?,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberModalBottomSheetState(),
    showClose: Boolean = true,
    scrim: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scope = rememberCoroutineScope()
    val colors = HbTheme.colors
    val closeLabel = stringResource(R.string.common_close)
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        modifier = modifier.devTestTagsAsResourceId(),
        sheetState = sheetState,
        sheetMaxWidth = SHEET_MAX_WIDTH,
        shape = SHEET_SHAPE,
        containerColor = colors.bgSurface,
        contentColor = colors.contentPrimary,
        tonalElevation = 0.dp,
        scrimColor = if (scrim) colors.bgOverlay else Color.Transparent,
        dragHandle = { HbSheetHandle() },
    ) {
        // M3 fija los iconos de las barras de la ventana de la hoja con el tema del sistema, solo al crearla
        // (`isSystemInDarkTheme()`): aquí, con el de la app (Apariencia elegida, F15.25).
        HbSystemBars()
        if (title != null || showClose) {
            SheetHeaderRow(
                title = title,
                showClose = showClose,
                onClose = {
                    scope.launch { sheetState.hide() }.invokeOnCompletion {
                        if (!sheetState.isVisible) onDismissRequest()
                    }
                },
                closeLabel = closeLabel,
            )
        }
        content()
    }
}

/** Ancho máximo de hojas en pantallas anchas (B32) y esquinas de la hoja («Bottom sheet», `radius/xl`). */
private val SHEET_MAX_WIDTH = 480.dp
private val SHEET_SHAPE = RoundedCornerShape(topStart = HbRadius.xl, topEnd = HbRadius.xl)

// La hoja vive en su propia ventana y no se pinta en la vista previa: aquí, su contenido sobre la superficie.
@Preview(name = "Claro", widthDp = 390)
@Preview(name = "Oscuro", widthDp = 390, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HbModalSheetPreview() {
    HbTheme {
        Column(
            Modifier
                .width(390.dp)
                .background(HbTheme.colors.bgSurface, SHEET_SHAPE)
                .padding(bottom = HbSpacing.md),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(HbSpacing.none),
        ) {
            HbSheetHandle()
            HbSheetHeader(title = stringResource(R.string.filter_sort_by))
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = HbSpacing.md),
                verticalArrangement = Arrangement.spacedBy(HbSpacing.xs),
            ) {
                HbOptionRow(stringResource(R.string.order_lift), selected = true, onClick = {})
                HbOptionRow(stringResource(R.string.ds_unit_hp_spoken), selected = false, onClick = {})
            }
        }
    }
}
