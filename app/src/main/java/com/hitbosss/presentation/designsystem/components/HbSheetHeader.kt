package com.hitbosss.presentation.designsystem.components

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.hitbosss.R
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme

/**
 * Cabecera de las hojas del DS (ds-navigation-feedback.md, Sheet Header, Android): la fila bajo el asa con el título
 * (Label/L/Bold, línea base a 44 del borde de la hoja) y «Cerrar» (texto Label/M/Underline, no icono; línea base a 43 y
 * 16 del borde derecho; zona táctil de 48). El contenido de la hoja empieza a 68 del borde. El asa ([HbSheetHandle])
 * la pone [HbModalSheet] en la ranura de M3, que lleva las acciones de TalkBack; esta fila empieza justo debajo
 * (a 12 del borde de la hoja).
 *
 * @param title en frase («Ordenar por»); se pinta en mayúsculas.
 * @param modifier va a la fila (no es tocable; lo tocable es «Cerrar»).
 * @param showClose «Show close» de la ficha.
 */
@Composable
fun HbSheetHeader(
    title: String,
    modifier: Modifier = Modifier,
    showClose: Boolean = true,
    onClose: () -> Unit = {},
    closeLabel: String = stringResource(R.string.common_close),
) {
    SheetHeaderRow(title, showClose, onClose, closeLabel, modifier)
}

/** Fila de [HbSheetHeader], también sin título (una hoja de [HbModalSheet] con `title = null` y «Cerrar»). */
@Composable
internal fun SheetHeaderRow(
    title: String?,
    showClose: Boolean,
    onClose: () -> Unit,
    closeLabel: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = HbSpacing.md, end = HbSpacing.md, bottom = ROW_BOTTOM)
            .heightIn(min = ROW_HEIGHT),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.weight(1f)) {
            if (title != null) {
                HbText(
                    text = title,
                    style = HbTheme.type.labelLBold,
                    modifier = Modifier.semantics { heading() },
                    color = HbTheme.colors.contentPrimary,
                    overflow = TextOverflow.Ellipsis,
                    maxLines = 2,
                )
            }
        }
        if (showClose) {
            HbButton(
                text = closeLabel,
                onClick = onClose,
                modifier = Modifier.padding(start = HbSpacing.xs),
                type = HbButtonType.Link,
                size = HbButtonSize.M,
            )
        }
    }
}

/**
 * Asa de las hojas del DS: 36 × 4, radio 2, `border/strong`, a 8 del borde superior (el `DragHandle` de M3 mide 32 × 4
 * con 22 por arriba y por abajo). Ocupa 12 de alto.
 */
@Composable
fun HbSheetHandle(modifier: Modifier = Modifier) {
    val label = stringResource(R.string.ds_sheet_handle)
    Box(
        modifier
            .padding(top = HANDLE_TOP)
            .size(HANDLE_WIDTH, HANDLE_HEIGHT)
            .background(HbTheme.colors.borderStrong, HANDLE_SHAPE)
            .semantics { contentDescription = label },
    )
}

/**
 * Medidas de la ficha (relativas al borde superior de la hoja): asa 36 × 4 a 8; fila de 12 a 68 con el título y
 * «Cerrar» centrados a 38 (líneas base 44 y 43).
 */
private val HANDLE_TOP = 8.dp
private val HANDLE_WIDTH = 36.dp
private val HANDLE_HEIGHT = 4.dp
private val HANDLE_SHAPE = RoundedCornerShape(2.dp)
private val ROW_HEIGHT = 52.dp
private val ROW_BOTTOM = 4.dp

@Preview(name = "Claro", widthDp = 390)
@Preview(name = "Oscuro", widthDp = 390, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HbSheetHeaderPreview() {
    HbTheme {
        Column(
            Modifier
                .width(390.dp)
                .background(HbTheme.colors.bgSurface),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Top,
        ) {
            HbSheetHandle()
            HbSheetHeader(title = stringResource(R.string.filter_sort_by))
            Spacer(Modifier.size(HbSpacing.md))
            HbSheetHeader(title = stringResource(R.string.filter_sort_by), showClose = false)
        }
    }
}
