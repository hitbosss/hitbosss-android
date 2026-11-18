package com.hitbosss.presentation.designsystem.components

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.hitbosss.R
import com.hitbosss.presentation.designsystem.theme.HbBorder
import com.hitbosss.presentation.designsystem.theme.HbRadius
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme

/** Color del badge (ficha 8.02): `bg/brand` con número `content/on-brand` o `bg/inverse` con `content/inverse`. */
enum class HbBadgeColor { Brand, Inverse }

/** Qué pinta el badge: un punto de novedades o una cifra (hasta «99+»). */
sealed interface HbBadgeValue {
    data object Dot : HbBadgeValue

    /** `n <= 0` no pinta nada; `n > 99` pinta «99+». */
    data class Count(val n: Int) : HbBadgeValue
}

/**
 * Indicador de notificaciones o novedades (ds-actions.md 8.02): Count = círculo de 16 con la cifra (Label/S/SemiBold);
 * Dot = punto de 8. Lleva un anillo de 2 dp del color del fondo ([ringColor], `badge/ring/border`) que lo separa del
 * icono: se pinta **por fuera** y no ocupa sitio en el layout (como en el Figma, donde el componente mide 16 u 8).
 *
 * Con 2 o más caracteres («12», «99+») el círculo pasa a píldora de alto 16, padding horizontal 4 y radio completo
 * (P16, no dibujado). No tiene semántica propia: quien lo lleva anuncia la cifra o «hay novedades» en su etiqueta.
 *
 * @param ringColor el color del fondo sobre el que va (blanco en claro y #111111 en oscuro sobre `bg/canvas`).
 */
@Composable
fun HbBadge(
    value: HbBadgeValue,
    modifier: Modifier = Modifier,
    color: HbBadgeColor = HbBadgeColor.Brand,
    ringColor: Color = HbTheme.colors.bgCanvas,
) {
    if (value is HbBadgeValue.Count && value.n <= 0) return
    val colors = HbTheme.colors
    val container = if (color == HbBadgeColor.Brand) colors.bgBrand else colors.bgInverse
    val content = if (color == HbBadgeColor.Brand) colors.contentOnBrand else colors.contentInverse
    val base = modifier
        .clearAndSetSemantics {}
        .hbBadgeRing(ringColor)
        .background(container, HbRadius.full)
    when (value) {
        HbBadgeValue.Dot -> Box(base.size(BADGE_DOT_SIZE))
        is HbBadgeValue.Count -> Box(
            modifier = base
                .height(BADGE_COUNT_SIZE)
                .widthIn(min = BADGE_COUNT_SIZE)
                .padding(horizontal = HbSpacing.xs2),
            contentAlignment = Alignment.Center,
        ) {
            val label = if (value.n > BADGE_MAX) {
                stringResource(R.string.ds_badge_overflow, BADGE_MAX)
            } else {
                value.n.toString()
            }
            HbText(label, HbTheme.type.labelSSemiBold, color = content, maxLines = 1, softWrap = false)
        }
    }
}

/** Anillo de 2 dp por fuera de la píldora (o círculo), sin cambiar el tamaño de layout. */
private fun Modifier.hbBadgeRing(color: Color): Modifier = drawBehind {
    val ring = HbBorder.thick.toPx()
    drawRoundRect(
        color = color,
        topLeft = Offset(-ring, -ring),
        size = Size(size.width + 2 * ring, size.height + 2 * ring),
        cornerRadius = CornerRadius(size.height / 2 + ring),
    )
}

/** Cifra máxima: por encima se pinta «99+». */
private const val BADGE_MAX = 99

/** Círculo de Count (y alto de la píldora) y punto de Dot, medidos en la hoja `Badge`. */
internal val BADGE_COUNT_SIZE = 16.dp
internal val BADGE_DOT_SIZE = 8.dp

@Preview(name = "Claro")
@Preview(name = "Oscuro", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HbBadgePreview() {
    HbTheme {
        Column(
            Modifier.background(HbTheme.colors.bgCanvas).padding(HbSpacing.md),
            verticalArrangement = Arrangement.spacedBy(HbSpacing.md),
        ) {
            HbBadgeColor.entries.forEach { color ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(HbSpacing.md),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    listOf(2, 12, 120).forEach { HbBadge(HbBadgeValue.Count(it), color = color) }
                    HbBadge(HbBadgeValue.Dot, color = color)
                }
            }
        }
    }
}
