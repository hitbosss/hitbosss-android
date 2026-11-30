package com.hitbosss.presentation.designsystem.components

import android.content.res.Configuration
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CollectionInfo
import androidx.compose.ui.semantics.CollectionItemInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.collectionInfo
import androidx.compose.ui.semantics.collectionItemInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.hitbosss.R
import com.hitbosss.presentation.designsystem.theme.HbBorder
import com.hitbosss.presentation.designsystem.theme.HbRadius
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme

/**
 * Segment alterna datos de una misma vista («Global» «España» «Amigos»; «KG» «HP»). Underline separa secciones de una
 * pantalla («Fuerza» «Físico» «Ritmo»; pestañas de perfil). Para la navegación principal está la barra.
 */
enum class HbSegmentedType { Segment, Underline }

/**
 * Cambio de vista dentro de la misma pantalla (ds-actions.md 3.02), de 2 a 4 opciones del mismo ancho, a ancho
 * completo. Un toque selecciona; siempre hay una seleccionada.
 *
 * - **Segment**: contenedor `bg/subtle` de alto 40, radio 8 y padding 4; opciones de 32 separadas 4; la seleccionada
 *   con fondo `bg/inverse` de radio 4 y texto `content/inverse`, las otras con texto `content/secondary`.
 * - **Underline**: opciones de 44 sin hueco; la seleccionada con texto `content/primary` y un indicador de 2 dp
 *   `bg/inverse` pegado abajo, las otras `content/tertiary`; debajo, un divisor de 1 `border/default` (alto total 45).
 *
 * Texto Label/M/Medium en mayúsculas por el estilo. Al cambiar, el fondo o el indicador se desliza a la nueva opción
 * en 200 ms (propuesta: el Figma no define animación). Sin Pressed ni Disabled dibujados: ripple al tocar. Foco:
 * anillo exterior en cada opción (redondeado en Segment, recto en Underline). TalkBack anuncia la opción seleccionada
 * y «x de n».
 *
 * @param items textos en frase, de 2 a 4.
 * @param selectedIndex la opción seleccionada, en `items.indices`.
 * @param modifier el control ocupa todo el ancho que le den.
 * @param showTrack Segment sin el contenedor `bg/subtle` (el selector de rango del detalle de evolución, MTF-10.2, va
 *   «sin contenedor» sobre el fondo gris); misma medida.
 * @param itemsPadding Underline: margen a cada lado de las opciones, con el divisor a todo el ancho (las pestañas del
 *   Perfil van a 8 de los bordes, PRF-01.1).
 */
@Composable
fun HbSegmentedControl(
    items: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    type: HbSegmentedType = HbSegmentedType.Segment,
    showTrack: Boolean = true,
    itemsPadding: Dp = HbSpacing.none,
) {
    require(items.size in MIN_ITEMS..MAX_ITEMS) { "Segmented Control admite de 2 a 4 opciones (ds-actions.md 3.02)" }
    require(selectedIndex in items.indices) { "selectedIndex fuera de las opciones" }
    val colors = HbTheme.colors
    val position by animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = tween(SLIDE_MS),
        label = "hbSegmentedSelection",
    )
    val group = Modifier
        .selectableGroup()
        .semantics { collectionInfo = CollectionInfo(rowCount = 1, columnCount = items.size) }
    val options: @Composable RowScope.() -> Unit = {
        items.forEachIndexed { index, text ->
            HbTabItem(
                text = text,
                selected = index == selectedIndex,
                type = type,
                onClick = { onSelect(index) },
                modifier = Modifier
                    .weight(1f)
                    .semantics { collectionItemInfo = CollectionItemInfo(0, 1, index, 1) },
            )
        }
    }
    when (type) {
        HbSegmentedType.Segment -> Row(
            modifier = modifier
                .fillMaxWidth()
                .height(SEGMENT_HEIGHT)
                .then(if (showTrack) Modifier.background(colors.bgSubtle, RoundedCornerShape(HbRadius.xs)) else Modifier)
                .padding(HbSpacing.xs2)
                .hbTabSelection(type, items.size, colors.bgInverse) { position }
                .then(group),
            horizontalArrangement = Arrangement.spacedBy(SEGMENT_GAP),
        ) { options() }

        HbSegmentedType.Underline -> Column(modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = itemsPadding)
                    .hbTabSelection(type, items.size, colors.bgInverse) { position }
                    .then(group),
            ) { options() }
            Box(Modifier.fillMaxWidth().height(HbBorder.thin).background(colors.borderDefault))
        }
    }
}

/**
 * Una opción del [HbSegmentedControl] (ds-actions.md 3.03, Tab Item): el texto centrado, el rol de pestaña, el ripple
 * y el anillo de foco. No se usa suelta. El fondo o el indicador de la seleccionada no lo pinta ella sino la fila
 * ([hbTabSelection]), para poder deslizarlo de una opción a otra.
 */
@Composable
internal fun HbTabItem(
    text: String,
    selected: Boolean,
    type: HbSegmentedType,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    interactionSource: MutableInteractionSource? = null,
) {
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    val target = tabItemTextColor(type, selected)
    val color by animateColorAsState(target, tween(SLIDE_MS), label = "hbTabItemText")
    val shape = if (type == HbSegmentedType.Segment) RoundedCornerShape(HbRadius.xs2) else RectangleShape
    Box(
        modifier = modifier
            .hbFocusRing(focused, shape)
            .clip(shape)
            .selectable(
                selected = selected,
                interactionSource = source,
                indication = hbRipple(target),
                role = Role.Tab,
                onClick = onClick,
            )
            .height(if (type == HbSegmentedType.Segment) SEGMENT_ITEM_HEIGHT else UNDERLINE_ITEM_HEIGHT),
        contentAlignment = Alignment.Center,
    ) {
        HbText(
            text = text,
            style = HbTheme.type.labelM,
            modifier = Modifier.tabLabelPadding(),
            color = color,
            overflow = TextOverflow.Ellipsis,
            maxLines = 1,
        )
    }
}

/**
 * Padding horizontal de la etiqueta: 12 a cada lado cuando la opción abraza el texto (74 de ancho con «Global» en la
 * hoja Tab Item); si el ancho de la opción no da, baja hasta 4 antes de cortar con «…». Con 4 opciones el Figma pinta
 * «PROGRESO» entero en opciones de 84,5 (a 9 de cada borde): con 12 fijos saldría cortado.
 */
private fun Modifier.tabLabelPadding(): Modifier = layout { measurable, constraints ->
    val padding = TAB_LABEL_PADDING.roundToPx()
    val minPadding = TAB_LABEL_MIN_PADDING.roundToPx()
    val maxTextWidth = if (constraints.hasBoundedWidth) {
        (constraints.maxWidth - 2 * minPadding).coerceAtLeast(0)
    } else {
        Constraints.Infinity
    }
    val label = measurable.measure(constraints.copy(minWidth = 0, maxWidth = maxTextWidth))
    val width = (label.width + 2 * padding).coerceIn(constraints.minWidth, constraints.maxWidth)
    layout(width, label.height) { label.placeRelative((width - label.width) / 2, 0) }
}

@Composable
@ReadOnlyComposable
private fun tabItemTextColor(type: HbSegmentedType, selected: Boolean): Color {
    val c = HbTheme.colors
    return when (type) {
        HbSegmentedType.Segment -> if (selected) c.contentInverse else c.contentSecondary
        // Sin seleccionar: `content/tertiary` (P10a; en claro es la muestra #6B6B6B, B7).
        HbSegmentedType.Underline -> if (selected) c.contentPrimary else c.contentTertiary
    }
}

/**
 * Fondo de la opción seleccionada (Segment: radio 4, todo el alto) o indicador de 2 dp pegado abajo (Underline), en la
 * posición [position] (índice de la opción, con decimales mientras se desliza) de una fila de [count] opciones del
 * mismo ancho. Se pinta detrás de las opciones.
 */
internal fun Modifier.hbTabSelection(
    type: HbSegmentedType,
    count: Int,
    color: Color,
    position: () -> Float,
): Modifier = drawBehind {
    val gap = if (type == HbSegmentedType.Segment) SEGMENT_GAP.toPx() else 0f
    val itemWidth = (size.width - gap * (count - 1)) / count
    val start = position() * (itemWidth + gap)
    val x = if (layoutDirection == LayoutDirection.Rtl) size.width - start - itemWidth else start
    when (type) {
        HbSegmentedType.Segment -> drawRoundRect(
            color = color,
            topLeft = Offset(x, 0f),
            size = Size(itemWidth, size.height),
            cornerRadius = CornerRadius(HbRadius.xs2.toPx()),
        )
        HbSegmentedType.Underline -> {
            val height = UNDERLINE_INDICATOR.toPx()
            drawRect(color = color, topLeft = Offset(x, size.height - height), size = Size(itemWidth, height))
        }
    }
}

private const val MIN_ITEMS = 2
private const val MAX_ITEMS = 4

/** Deslizamiento del fondo o del indicador (propuesta de la spec). */
private const val SLIDE_MS = 200

/** Medidas de la ficha: contenedor y opciones del Segment, opción e indicador del Underline. */
private val SEGMENT_HEIGHT = 40.dp
private val SEGMENT_ITEM_HEIGHT = 32.dp
private val SEGMENT_GAP = HbSpacing.xs2
private val UNDERLINE_ITEM_HEIGHT = 44.dp
private val UNDERLINE_INDICATOR = HbBorder.thick
private val TAB_LABEL_PADDING = HbSpacing.sm
private val TAB_LABEL_MIN_PADDING = HbSpacing.xs2

@Preview(name = "Claro")
@Preview(name = "Oscuro", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HbSegmentedControlPreview() {
    HbTheme {
        Column(
            Modifier.background(HbTheme.colors.bgCanvas).padding(HbSpacing.md),
            verticalArrangement = Arrangement.spacedBy(HbSpacing.md),
        ) {
            val two = listOf(stringResource(R.string.common_male), stringResource(R.string.common_female))
            val three = listOf(stringResource(R.string.common_all)) + two
            HbSegmentedType.entries.forEach { type ->
                listOf(two, three).forEach { HbSegmentedControl(it, selectedIndex = 0, onSelect = {}, type = type) }
            }
        }
    }
}
