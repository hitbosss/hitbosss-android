package com.hitbosss.presentation.designsystem.components

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.designsystem.theme.HbBorder
import com.hitbosss.presentation.designsystem.theme.HbRadius
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTextStyle
import com.hitbosss.presentation.designsystem.theme.HbTheme

/** Contenido del fantasma (ficha 9.05, eje Contenido): Filas, Filas · Primero, Fotos y Tarjetas. */
enum class HbGhostContent { Rows, RowsFirst, Photos, Cards }

/**
 * Ilustración de «contenido que falta» del DS (ds-navigation-feedback.md, Empty State · Fantasma) para los Empty State
 * Vacío, Primero y Sin resultados: Filas para rankings y listas, Fotos para fotos o Hits en cuadrícula y Tarjetas para
 * métricas y objetivos. Bloques `bg/subtle` dentro de recuadros de borde discontinuo `border/strong` que se desvanecen
 * hacia abajo (o a la derecha). Filas · Primero resalta la primera fila en rojo de marca con un trofeo.
 *
 * Medidas de la ficha, fijas (es un dibujo: no crece con la letra): los tres miden 252 × 136 (el .fig; F15.28 y
 * F15.31). Decorativo: TalkBack no lo lee (el texto del Empty State lo explica).
 *
 * @param showSearchBadge lupa de «Sin resultados» (`search` de 22): círculo de 44 `bg/subtle` con aro de 2 del color
 *   del fondo (`bg/canvas`), centrado en el fantasma (en Filas, sobre la fila 2, como en la ficha).
 */
@Composable
fun HbEmptyGhost(content: HbGhostContent, modifier: Modifier = Modifier, showSearchBadge: Boolean = false) {
    Box(modifier.clearAndSetSemantics {}, contentAlignment = Alignment.Center) {
        when (content) {
            HbGhostContent.Rows -> GhostRows(first = false)
            HbGhostContent.RowsFirst -> GhostRows(first = true)
            HbGhostContent.Photos -> GhostPhotos()
            HbGhostContent.Cards -> GhostCards()
        }
        if (showSearchBadge) SearchBadge()
    }
}

@Composable
private fun GhostRows(first: Boolean) {
    val alphas = if (first) ROWS_FIRST_ALPHAS else ROWS_ALPHAS
    Column(verticalArrangement = Arrangement.spacedBy(ROWS_GAP)) {
        alphas.forEachIndexed { i, alpha -> GhostRow(number = i + 1, alpha = alpha, highlighted = first && i == 0) }
    }
}

/**
 * Fila de 252 × 40 con el borde por dentro (el .fig, F15.28): número a 14, círculo de 24 a 40 y barra de 96 × 8 a 74,
 * centrados en vertical.
 */
@Composable
private fun GhostRow(number: Int, alpha: Float, highlighted: Boolean) {
    val c = HbTheme.colors
    val block = if (highlighted) c.bgBrandSubtle else c.bgSubtle
    Box(
        modifier = Modifier
            .alpha(alpha)
            .then(
                if (highlighted) {
                    Modifier.border(HbBorder.thin, c.borderBrand, SHAPE)
                } else {
                    Modifier.dashedBorder(c.borderStrong, HbRadius.sm)
                },
            )
            .size(GHOST_WIDTH, ROW_HEIGHT),
        contentAlignment = Alignment.CenterStart,
    ) {
        HbText(
            text = number.toString(),
            style = numberStyle(),
            modifier = Modifier.padding(start = NUMBER_X),
            color = if (highlighted) c.contentBrand else c.contentTertiary,
        )
        Box(Modifier.padding(start = CIRCLE_X).size(CIRCLE_SIZE).background(block, CircleShape))
        Box(Modifier.padding(start = BAR_X).size(BAR_WIDTH, BAR_HEIGHT).background(block, BLOCK_SHAPE))
        if (highlighted) {
            Icon(
                painter = painterResource(HbIcons.TrophyFill),
                contentDescription = null,
                modifier = Modifier.align(Alignment.CenterEnd).padding(end = TROPHY_END).size(TROPHY_SIZE),
                tint = c.contentPrimary,
            )
        }
    }
}

/**
 * Fotos (el .fig, F15.31): tres huecos de 72 × 96 (radio 16, borde por dentro) separados 12, a 12 de la izquierda y
 * 20 de arriba del marco de 252 × 136; `image` de 24 centrado en el primero.
 */
@Composable
private fun GhostPhotos() {
    val c = HbTheme.colors
    Row(
        Modifier.size(GHOST_WIDTH, GHOST_HEIGHT).padding(start = HbSpacing.sm, top = HbSpacing.lg),
        horizontalArrangement = Arrangement.spacedBy(PHOTO_GAP),
    ) {
        PHOTO_ALPHAS.forEachIndexed { i, alpha ->
            Box(
                modifier = Modifier
                    .alpha(alpha)
                    .dashedBorder(c.borderStrong, HbRadius.md)
                    .size(PHOTO_WIDTH, PHOTO_HEIGHT),
                contentAlignment = Alignment.Center,
            ) {
                if (i == 0) {
                    Icon(
                        painter = painterResource(HbIcons.ImageFill),
                        contentDescription = null,
                        modifier = Modifier.size(ICON_SIZE),
                        tint = c.contentPrimary,
                    )
                }
            }
        }
    }
}

/**
 * Tarjetas (el .fig, F15.31): dos de 252 × 60 (radio 16, borde por dentro) separadas 8, la primera a 8 de arriba del
 * marco de 252 × 136; bloques 64 × 8 en (16, 16), 40 × 12 en (16, 32) y 120 × 8 en (116, 36).
 */
@Composable
private fun GhostCards() {
    val c = HbTheme.colors
    Column(
        Modifier.size(GHOST_WIDTH, GHOST_HEIGHT).padding(top = HbSpacing.xs),
        verticalArrangement = Arrangement.spacedBy(HbSpacing.xs),
    ) {
        CARD_ALPHAS.forEach { alpha ->
            Box(Modifier.alpha(alpha).dashedBorder(c.borderStrong, HbRadius.md).size(GHOST_WIDTH, CARD_HEIGHT)) {
                CARD_BLOCKS.forEach { (x, y, size) ->
                    Box(Modifier.offset(x, y).size(size.first, size.second).background(c.bgSubtle, BLOCK_SHAPE))
                }
            }
        }
    }
}

/** Lupa de «Sin resultados»: aro de 2 del color del fondo, círculo de 44 `bg/subtle` y `search` de 22. */
@Composable
private fun SearchBadge() {
    val c = HbTheme.colors
    Box(
        modifier = Modifier.size(BADGE_SIZE + HbBorder.thick * 2).background(c.bgCanvas, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(BADGE_SIZE).background(c.bgSubtle, CircleShape), contentAlignment = Alignment.Center) {
            Icon(
                painter = painterResource(HbIcons.Search),
                contentDescription = null,
                modifier = Modifier.size(BADGE_ICON_SIZE),
                tint = c.contentPrimary,
            )
        }
    }
}

/**
 * Números de las filas: Figure/XS/ExtraBold (14/20, el .fig; F15.28), fijos en dp como el resto del dibujo.
 */
@Composable
private fun numberStyle(): HbTextStyle {
    val base = HbTheme.type.figureXsExtraBold
    val sizes = with(LocalDensity.current) { NUMBER_SIZE.toSp() to NUMBER_LINE.toSp() }
    return base.copy(style = base.style.copy(fontSize = sizes.first, lineHeight = sizes.second))
}

/** Borde discontinuo de 1 por dentro (trazos de 4 y huecos de 4, medidos en la ficha). */
private fun Modifier.dashedBorder(color: Color, radius: Dp): Modifier = drawBehind {
    val stroke = HbBorder.thin.toPx()
    val dash = DASH.toPx()
    drawRoundRect(
        color = color,
        topLeft = Offset(stroke / 2, stroke / 2),
        size = Size(size.width - stroke, size.height - stroke),
        cornerRadius = CornerRadius(radius.toPx() - stroke / 2),
        style = Stroke(width = stroke, pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash))),
    )
}

private val SHAPE = RoundedCornerShape(HbRadius.sm)
private val BLOCK_SHAPE = RoundedCornerShape(HbRadius.xs2)

/** Marco de los tres fantasmas (el .fig). */
private val GHOST_WIDTH = 252.dp
private val GHOST_HEIGHT = 136.dp
private val DASH = 4.dp

/** Filas (el .fig, F15.28): 252 × 40 separadas 8 (136 de alto). */
private val ROW_HEIGHT = 40.dp
private val ROWS_GAP = HbSpacing.xs
private val ROWS_ALPHAS = listOf(1f, 0.7f, 0.4f)
private val ROWS_FIRST_ALPHAS = listOf(1f, 0.5f, 0.3f)
private val NUMBER_X = 14.dp
private val NUMBER_SIZE = 14.dp
private val NUMBER_LINE = 20.dp
private val CIRCLE_X = 40.dp
private val CIRCLE_SIZE = 24.dp
private val BAR_X = 74.dp
private val BAR_WIDTH = 96.dp
private val BAR_HEIGHT = 8.dp
private val TROPHY_SIZE = 20.dp

/** El trofeo de 20 acaba a 14 del borde derecho de la fila (el .fig). */
private val TROPHY_END = 14.dp

private val PHOTO_WIDTH = 72.dp
private val PHOTO_HEIGHT = 96.dp
private val PHOTO_GAP = HbSpacing.sm
private val PHOTO_ALPHAS = listOf(1f, 0.7f, 0.4f)

private val CARD_HEIGHT = 60.dp
private val CARD_ALPHAS = listOf(1f, 0.6f)
private val CARD_BLOCKS = listOf(
    Triple(16.dp, 16.dp, 64.dp to 8.dp),
    Triple(16.dp, 32.dp, 40.dp to 12.dp),
    Triple(116.dp, 36.dp, 120.dp to 8.dp),
)

private val ICON_SIZE = 24.dp
private val BADGE_SIZE = 44.dp

/** Medido en la hoja: el glifo de la lupa mide 16,5 (el `search` o48 a 22); la spec dice 24. */
private val BADGE_ICON_SIZE = 22.dp

@Preview(name = "Claro", widthDp = 300)
@Preview(name = "Oscuro", widthDp = 300, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HbEmptyGhostPreview() {
    HbTheme {
        Column(
            Modifier.background(HbTheme.colors.bgCanvas).padding(HbSpacing.md),
            verticalArrangement = Arrangement.spacedBy(HbSpacing.xl),
        ) {
            HbGhostContent.entries.forEach { HbEmptyGhost(it) }
            HbEmptyGhost(HbGhostContent.Rows, showSearchBadge = true)
        }
    }
}
