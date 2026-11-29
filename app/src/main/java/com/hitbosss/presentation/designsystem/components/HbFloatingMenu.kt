package com.hitbosss.presentation.designsystem.components

import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.hitbosss.R
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.designsystem.theme.HbBorder
import com.hitbosss.presentation.designsystem.theme.HbElevation
import com.hitbosss.presentation.designsystem.theme.HbMotion
import com.hitbosss.presentation.designsystem.theme.HbRadius
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.hbShadow

/**
 * Menú flotante (ficha «Menú · Hit», C10 de `profile.md`): el del Hit propio (Perfil, Ver Hit, Archivados) y el de las
 * fotos de progreso (D9). Un [Popup] enfocable anclado a [anchor] (los límites en la ventana de lo que lo abrió: la
 * miniatura que se mantuvo pulsada o el ⋯), con [HbFloatingMenuPosition]; entra con fundido y escala desde su esquina
 * superior izquierda ([HbMotion.durationFastMs]). Tocar fuera o atrás llama a [onDismissRequest].
 *
 * [content] son las opciones ([HbFloatingMenuItem]) dentro de [HbFloatingMenuCard]; [modifier] va a la tarjeta.
 */
@Composable
fun HbFloatingMenu(
    anchor: IntRect?,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val density = LocalDensity.current
    val position = remember(anchor, density) { HbFloatingMenuPosition(anchor, density) }
    Popup(
        popupPositionProvider = position,
        onDismissRequest = onDismissRequest,
        properties = PopupProperties(focusable = true),
    ) {
        val appear = remember { MutableTransitionState(false).apply { targetState = true } }
        AnimatedVisibility(
            visibleState = appear,
            enter = fadeIn(tween(HbMotion.durationFastMs)) +
                scaleIn(tween(HbMotion.durationFastMs), initialScale = MENU_INITIAL_SCALE, transformOrigin = TransformOrigin(0f, 0f)),
        ) {
            HbFloatingMenuCard(modifier, content)
        }
    }
}

/**
 * La tarjeta del menú, sin ventana (la usa [HbFloatingMenu]; suelta, para previews y capturas): 220 de ancho,
 * `bg/surface`, borde `border/default`, radio 12, sombra Floating. Las opciones van dentro del borde (218 de ancho, la
 * primera a 1 + 8 del borde superior).
 */
@Composable
fun HbFloatingMenuCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val colors = HbTheme.colors
    val shape = RoundedCornerShape(HbRadius.sm)
    Column(
        modifier
            .width(MENU_WIDTH)
            .hbShadow(HbElevation.Floating, shape)
            .background(colors.bgSurface, shape)
            .border(HbBorder.thin, colors.borderDefault, shape)
            .padding(HbBorder.thin)
            .padding(vertical = HbSpacing.xs),
        content = content,
    )
}

/**
 * Una opción del menú: el [HbListItem] de la ficha sin chevron ni divisor (56 de alto, icono de 20, Body/M SemiBold).
 * Destructive (Eliminar): texto e icono en `content/error`.
 */
@Composable
fun HbFloatingMenuItem(
    label: String,
    icon: Painter,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    type: HbListItemType = HbListItemType.Default,
) {
    HbListItem(
        label = label,
        onClick = onClick,
        icon = icon,
        type = type,
        iconTint = if (type == HbListItemType.Destructive) HbTheme.colors.contentError else null,
        showChevron = false,
        showDivider = false,
        modifier = modifier,
    )
}

/**
 * Dónde va el menú (en coordenadas de la ventana, como [anchor]): alineado con el borde izquierdo de lo que lo abrió (el
 * derecho en RTL) y 36 por debajo de su borde superior (marco 12.1), sin salirse de la ventana (margen de pantalla, 16).
 * Sin [anchor], centrado.
 */
class HbFloatingMenuPosition(private val anchor: IntRect?, private val density: Density) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val margin = with(density) { HbSpacing.screenHorizontal.roundToPx() }
        val maxX = (windowSize.width - margin - popupContentSize.width).coerceAtLeast(margin)
        val maxY = (windowSize.height - margin - popupContentSize.height).coerceAtLeast(margin)
        if (anchor == null) {
            return IntOffset(
                (windowSize.width - popupContentSize.width) / 2,
                (windowSize.height - popupContentSize.height) / 2,
            )
        }
        val x = if (layoutDirection == LayoutDirection.Ltr) anchor.left else anchor.right - popupContentSize.width
        val y = anchor.top + with(density) { MENU_ANCHOR_DROP.roundToPx() }
        return IntOffset(x.coerceIn(margin, maxX), y.coerceIn(margin, maxY))
    }
}

/** Medidas de la ficha «Menú · Hit» y del marco 12.1 (el menú, 36 por debajo del borde superior de la miniatura). */
private val MENU_WIDTH = 220.dp
private val MENU_ANCHOR_DROP = 36.dp
private const val MENU_INITIAL_SCALE = 0.9f

@Preview(name = "Claro", widthDp = 260)
@Preview(name = "Oscuro", widthDp = 260, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HbFloatingMenuPreview() {
    HbTheme {
        Column(Modifier.background(HbTheme.colors.bgCanvas).padding(HbSpacing.md)) {
            HbFloatingMenuCard {
                HbFloatingMenuItem(stringResource(R.string.common_edit), painterResource(HbIcons.EditFill), onClick = {})
                HbFloatingMenuItem(
                    stringResource(R.string.common_delete),
                    painterResource(HbIcons.DeleteFill),
                    onClick = {},
                    type = HbListItemType.Destructive,
                )
            }
        }
    }
}
