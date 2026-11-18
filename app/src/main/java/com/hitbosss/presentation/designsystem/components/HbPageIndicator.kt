package com.hitbosss.presentation.designsystem.components

import android.content.res.Configuration
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.hitbosss.presentation.designsystem.theme.DarkHbColors
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbTheme

/**
 * Indicador de carrusel (ds-navigation-feedback.md, Page Indicator): el paso activo es una barra de 20 × 4 y el resto
 * puntos de 4, separados 4 (ancho total `20 + (n − 1) × 8`). Activo `content/primary`, resto `content/tertiary`;
 * [onMedia] usa siempre los del oscuro (sobre foto o vídeo, como en el Hero). Al cambiar de paso anima ancho y color
 * en 200 ms (propuesta: el Figma no lo define).
 *
 * Decorativo: el «paso X de N» lo anuncia el contenedor del carrusel (o el Hero, que lo lleva dentro).
 *
 * @param pageCount de 1 a 13 (el DS dibuja 3, 5, 9 y 13).
 * @param currentPage índice desde 0; fuera de rango se lleva al primero o al último.
 */
@Composable
fun HbPageIndicator(
    pageCount: Int,
    currentPage: Int,
    modifier: Modifier = Modifier,
    onMedia: Boolean = false,
) {
    require(pageCount in 1..MAX_PAGES) { "El Page Indicator admite de 1 a $MAX_PAGES pasos (pageCount = $pageCount)" }
    val colors = if (onMedia) DarkHbColors else HbTheme.colors
    val active = currentPage.coerceIn(0, pageCount - 1)
    Row(
        modifier.clearAndSetSemantics {},
        horizontalArrangement = Arrangement.spacedBy(HbSpacing.xs2),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(pageCount) { index ->
            val isActive = index == active
            val width by animateDpAsState(if (isActive) ACTIVE_WIDTH else DOT_SIZE, tween(STEP_MS), label = "pageWidth")
            val color by animateColorAsState(
                if (isActive) colors.contentPrimary else colors.contentTertiary,
                tween(STEP_MS),
                label = "pageColor",
            )
            Box(Modifier.size(width, DOT_SIZE).background(color, PILL))
        }
    }
}

/** Medidas de la ficha (barra 20 × 4, puntos 4, radio 2), máximo de pasos y animación propuesta. */
private val ACTIVE_WIDTH = 20.dp
private val DOT_SIZE = 4.dp
private val PILL = RoundedCornerShape(2.dp)
private const val MAX_PAGES = 13
private const val STEP_MS = 200

@Preview(name = "Claro")
@Preview(name = "Oscuro", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HbPageIndicatorPreview() {
    HbTheme {
        Column(
            Modifier.background(HbTheme.colors.bgCanvas).padding(HbSpacing.md),
            verticalArrangement = Arrangement.spacedBy(HbSpacing.md),
        ) {
            listOf(3, 5, 9, 13).forEach { HbPageIndicator(pageCount = it, currentPage = 0) }
            HbPageIndicator(pageCount = 9, currentPage = 4)
        }
    }
}
