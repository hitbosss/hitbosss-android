package com.hitbosss.presentation.designsystem.components

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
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
 * Ocupa el ancho del contenedor; si el título no cabe al lado de la meta sin partir una palabra (letra muy grande), la meta
 * va debajo del título, a 4 (F15.38). No es tocable; se anuncia como encabezado (título y meta juntos).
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
    Layout(
        content = {
            HbText(title, HbTheme.type.labelSSemiBold, color = colors.contentPrimary)
            if (meta != null) HbText(meta, HbTheme.type.labelSSemiBold, color = colors.contentTertiary)
        },
        modifier = modifier
            .fillMaxWidth()
            .then(container)
            .semantics(mergeDescendants = true) { heading() }
            .heightIn(min = HEADER_HEIGHT)
            .padding(horizontal = HbSpacing.md, vertical = HbSpacing.xs),
        measurePolicy = HbSectionHeaderMeasurePolicy,
    )
}

/**
 * Título (y meta) del encabezado: en fila, el título a la izquierda con lo que deja la meta (a la derecha, a 12); si el
 * título no cabe ahí sin partir una palabra (letra muy grande, F15.38), la meta va debajo del título, a 4. Centrado en
 * vertical en el alto que le den. Con intrínsecas propias (mínimo: lo que pide la mayor de las dos; máximo: las dos en
 * fila) y, sin límite de ancho, en fila a su ancho natural.
 */
private object HbSectionHeaderMeasurePolicy : MeasurePolicy {

    override fun MeasureScope.measure(measurables: List<Measurable>, constraints: Constraints): MeasureResult {
        val title = measurables[0]
        val meta = measurables.getOrNull(1)
        val width = if (constraints.hasBoundedWidth) {
            constraints.maxWidth
        } else {
            maxIntrinsicWidth(measurables, constraints.maxHeight).coerceAtLeast(constraints.minWidth)
        }
        val split = split(title, meta, width)
        if (split == null) {
            val metaPlaceable = meta?.measure(Constraints(maxWidth = width))
            val titleWidth = (width - (metaPlaceable?.let { it.width + gap() } ?: 0)).coerceAtLeast(0)
            val titlePlaceable = title.measure(Constraints.fixedWidth(titleWidth))
            val height = maxOf(constraints.minHeight, titlePlaceable.height, metaPlaceable?.height ?: 0)
            return layout(width, height) {
                titlePlaceable.placeRelative(0, Alignment.CenterVertically.align(titlePlaceable.height, height))
                metaPlaceable?.placeRelative(width - metaPlaceable.width, Alignment.CenterVertically.align(metaPlaceable.height, height))
            }
        }
        val titlePlaceable = title.measure(Constraints.fixedWidth(width))
        val metaPlaceable = meta!!.measure(Constraints(maxWidth = width))
        val content = titlePlaceable.height + lineGap() + metaPlaceable.height
        val height = maxOf(constraints.minHeight, content)
        val top = Alignment.CenterVertically.align(content, height)
        return layout(width, height) {
            titlePlaceable.placeRelative(0, top)
            metaPlaceable.placeRelative(0, top + titlePlaceable.height + lineGap())
        }
    }

    override fun IntrinsicMeasureScope.minIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int): Int =
        measurables.maxOf { it.minIntrinsicWidth(height) }

    override fun IntrinsicMeasureScope.maxIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int): Int =
        measurables[0].maxIntrinsicWidth(height) + (measurables.getOrNull(1)?.let { gap() + it.maxIntrinsicWidth(height) } ?: 0)

    override fun IntrinsicMeasureScope.minIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int): Int =
        intrinsicHeight(measurables, width) { minIntrinsicHeight(it) }

    override fun IntrinsicMeasureScope.maxIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int): Int =
        intrinsicHeight(measurables, width) { maxIntrinsicHeight(it) }

    private fun IntrinsicMeasureScope.intrinsicHeight(
        measurables: List<IntrinsicMeasurable>,
        width: Int,
        height: IntrinsicMeasurable.(Int) -> Int,
    ): Int {
        val title = measurables[0]
        val meta = measurables.getOrNull(1)
        if (width == Constraints.Infinity) return measurables.maxOf { it.height(width) }
        return when (val metaWidth = split(title, meta, width)) {
            null -> {
                val rowMeta = meta?.maxIntrinsicWidth(Constraints.Infinity)?.coerceAtMost(width)
                val titleWidth = (width - (rowMeta?.let { it + gap() } ?: 0)).coerceAtLeast(0)
                maxOf(title.height(titleWidth), rowMeta?.let { meta!!.height(it) } ?: 0)
            }
            else -> title.height(width) + lineGap() + meta!!.height(metaWidth)
        }
    }

    /**
     * Null si van en fila; si la meta va debajo del título, el ancho de la meta ([width]): el título no cabe sin partir
     * una palabra al lado de la meta.
     */
    private fun IntrinsicMeasureScope.split(title: IntrinsicMeasurable, meta: IntrinsicMeasurable?, width: Int): Int? {
        meta ?: return null
        val metaWidth = meta.maxIntrinsicWidth(Constraints.Infinity).coerceAtMost(width)
        val titleWidth = (width - metaWidth - gap()).coerceAtLeast(0)
        return if (title.minIntrinsicWidth(Constraints.Infinity) > titleWidth) width else null
    }

    private fun Density.gap() = HbSpacing.sm.roundToPx()

    private fun Density.lineGap() = HbSpacing.xs2.roundToPx()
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
