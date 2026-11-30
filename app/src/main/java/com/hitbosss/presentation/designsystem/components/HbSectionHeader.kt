package com.hitbosss.presentation.designsystem.components

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.hitbosss.R
import com.hitbosss.presentation.designsystem.theme.HbBorder
import com.hitbosss.presentation.designsystem.theme.HbRadius
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme

/**
 * Tipo de encabezado (ficha 5.02): Subtle (caja `bg/subtle` con radio 8) o Plain (solo texto) para agrupar elementos
 * de una lista; Band (franja `bg/subtle` a todo el ancho con línea inferior) para niveles de una lista continua.
 */
enum class HbSectionHeaderType { Subtle, Plain, Band }

/**
 * Encabezado de grupo del DS (ds-content.md 5.02): alto 40, padding horizontal 16, título Label/S SemiBold
 * (`content/primary`; el .fig, F15.28) y meta opcional a la derecha en Label/S SemiBold (`content/tertiary`), centrados en vertical.
 * Ocupa el ancho del contenedor. No es tocable; se anuncia como encabezado (título y meta juntos).
 *
 * Band lleva la línea `border/default` de 1 dentro de la franja, abajo (medida en la hoja y en la ficha; en oscuro es
 * del color de la franja y no se ve). «Queda fija arriba al hacer scroll»: en un `LazyColumn`, dentro de
 * `stickyHeader { … }`.
 *
 * @param title en frase («Élite»); el estilo lo pone en mayúsculas, igual que [meta] («105–109 kg»).
 */
@Composable
fun HbSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    type: HbSectionHeaderType = HbSectionHeaderType.Plain,
    meta: String? = null,
) {
    val colors = HbTheme.colors
    val container = when (type) {
        HbSectionHeaderType.Subtle -> Modifier.background(colors.bgSubtle, RoundedCornerShape(HbRadius.xs))
        HbSectionHeaderType.Plain -> Modifier
        HbSectionHeaderType.Band -> Modifier.background(colors.bgSubtle).hbBottomLine(colors.borderDefault)
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(container)
            .semantics(mergeDescendants = true) { heading() }
            .heightIn(min = HEADER_HEIGHT)
            .padding(horizontal = HbSpacing.md, vertical = HbSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HbText(title, HbTheme.type.labelSSemiBold, Modifier.weight(1f), color = colors.contentPrimary)
        if (meta != null) {
            Spacer(Modifier.width(HbSpacing.sm))
            HbText(meta, HbTheme.type.labelSSemiBold, color = colors.contentTertiary)
        }
    }
}

/** Línea de 1 (`border/thin`) dentro de la caja, en su borde inferior. */
private fun Modifier.hbBottomLine(color: Color): Modifier = drawBehind {
    val line = HbBorder.thin.toPx()
    drawRect(color, topLeft = Offset(0f, size.height - line), size = Size(size.width, line))
}

/** Alto de la ficha `Section Header`. */
private val HEADER_HEIGHT = 40.dp

@Preview(name = "Claro", widthDp = 390)
@Preview(name = "Oscuro", widthDp = 390, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HbSectionHeaderPreview() {
    HbTheme {
        Column(
            Modifier.background(HbTheme.colors.bgCanvas).padding(HbSpacing.md),
            verticalArrangement = Arrangement.spacedBy(HbSpacing.md),
        ) {
            HbSectionHeaderType.entries.forEach { type ->
                HbSectionHeader(
                    title = stringResource(R.string.common_description),
                    type = type,
                    meta = stringResource(R.string.common_all),
                )
            }
        }
    }
}
