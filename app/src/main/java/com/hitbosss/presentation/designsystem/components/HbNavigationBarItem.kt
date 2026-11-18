package com.hitbosss.presentation.designsystem.components

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.RippleConfiguration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.hitbosss.R
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme

/**
 * Pestaña de la barra inferior del DS (ds-navigation-feedback.md, Tab Bar Item): el `NavigationBarItem` de Material 3
 * (caja de 64 × 64 arriba de la barra de 80: píldora 64 × 32 a 12, icono de 24 centrado en ella, etiqueta Label/S
 * debajo con la línea base a 60; la píldora crece desde el centro al seleccionar) con los colores y la letra de
 * HitBosss. Etiqueta siempre visible (en Android también en la inactiva).
 *
 * Activa: píldora `bg/brand-subtle`, icono `content/brand`, etiqueta Label/S/Bold `content/primary`. Inactiva: icono y
 * etiqueta `content/secondary`, etiqueta Label/S/SemiBold (medido en el PDF: la ficha no lo distingue, Preguntas 5).
 * Pulsado: ripple de M3 limitado a la píldora (sin velo de foco). Foco con teclado: anillo cuadrado de 2 por fuera de la
 * caja de 64 × 64 (68 × 68, sin radio). TalkBack: rol de pestaña, «seleccionada» y la etiqueta (el icono no se anuncia).
 *
 * Va dentro de [HbNavigationBar] (que también le da la posición «1 de 3»); suelto no se usa.
 *
 * @param icon `painterResource(HbIcons.X)`.
 * @param label en frase («Ranking»); se pinta en mayúsculas.
 * @param modifier va al nodo que se toca (la pestaña entera, del alto de la barra).
 * @param interactionSource para observar o simular pulsado y foco (capturas); si es `null`, uno propio.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RowScope.HbNavigationBarItem(
    selected: Boolean,
    onClick: () -> Unit,
    icon: Painter,
    label: String,
    modifier: Modifier = Modifier,
    interactionSource: MutableInteractionSource? = null,
) {
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    val c = HbTheme.colors
    CompositionLocalProvider(LocalRippleConfiguration provides RippleConfiguration(rippleAlpha = HbRippleAlpha)) {
        NavigationBarItem(
            selected = selected,
            onClick = onClick,
            icon = { Icon(painter = icon, contentDescription = null, modifier = Modifier.size(ICON_SIZE)) },
            modifier = modifier.hbFocusRing(focused, ItemBoxShape),
            label = {
                HbText(
                    text = label,
                    style = if (selected) HbTheme.type.labelSBold else HbTheme.type.labelSSemiBold,
                    // El color animado que da M3 (100 ms) a la etiqueta.
                    color = LocalContentColor.current,
                    overflow = TextOverflow.Ellipsis,
                    maxLines = 1,
                )
            },
            alwaysShowLabel = true,
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = c.contentBrand,
                selectedTextColor = c.contentPrimary,
                indicatorColor = c.bgBrandSubtle,
                unselectedIconColor = c.contentSecondary,
                unselectedTextColor = c.contentSecondary,
            ),
            interactionSource = source,
        )
    }
}

/** La caja de 64 × 64 de la pestaña (arriba y centrada en el nodo, que mide el ancho de la pestaña × 80): el anillo de foco la rodea. */
private object ItemBoxShape : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val box = with(density) { ITEM_BOX.toPx() }
        val left = (size.width - box) / 2
        return Outline.Rectangle(Rect(left, 0f, left + box, box))
    }
}

/** Medidas de la ficha: caja de la pestaña e icono. */
private val ITEM_BOX = 64.dp
private val ICON_SIZE = 24.dp

@Preview(name = "Claro", widthDp = 260)
@Preview(name = "Oscuro", widthDp = 260, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HbNavigationBarItemPreview() {
    HbTheme {
        Row(Modifier.background(HbTheme.colors.bgSubtle)) {
            HbNavigationBarItem(true, {}, painterResource(HbIcons.LeaderboardFill), stringResource(R.string.ds_tab_ranking))
            HbNavigationBarItem(false, {}, painterResource(HbIcons.Monitoring), stringResource(R.string.ds_tab_progress))
        }
    }
}
