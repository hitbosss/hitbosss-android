package com.hitbosss.presentation.designsystem.components

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.hitbosss.R
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.designsystem.theme.HbRadius
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTextStyle
import com.hitbosss.presentation.designsystem.theme.HbTheme

/**
 * Tipo de cabecera (ficha Header, Android): Large en las pantallas del tab bar, Nav en las internas con volver y
 * Compact, la versión colapsada al hacer scroll (fondo oscuro fijo).
 */
enum class HbHeaderType(internal val height: Dp) {
    Large(56.dp),
    Nav(52.dp),
    Compact(56.dp),
}

/**
 * Acción de solo icono de [HbHeader] (Action 1 / Action 2 de la ficha).
 *
 * @param icon `painterResource(HbIcons.X)`, p. ej. `Search` o `NotificationsFill`.
 * @param contentDescription etiqueta accesible obligatoria; con [badge], que diga la cifra («Notificaciones, 2 sin
 *   leer»): el badge no se anuncia solo.
 * @param badge [HbBadge] sobre el icono (`Count(n)` con `n <= 0` no se pinta).
 */
data class HbHeaderAction(
    val icon: Painter,
    val contentDescription: String,
    val onClick: () -> Unit,
    val badge: HbBadgeValue? = null,
)

/**
 * Cabecera de pantalla del DS (ds-navigation-feedback.md, Header), propia (no `TopAppBar`): las alturas 56/52 y la
 * Compact de dos líneas no encajan en las de Material.
 *
 * - **Large** (56): título Title/L a 16 del borde, centrado en vertical, sobre `bg/canvas`.
 * - **Nav** (52): flecha `arrow_back` con el centro a 28 del borde, título Title/M a 52, centrado.
 * - **Compact** (56): siempre oscura (B9: `HbTheme(darkTheme = true)`; fondo #111111, texto blanco), con [overline]
 *   opcional (Label/S/SemiBold, `content/secondary`) encima del título (Title/M) y, si [onTitleClick], un chevron de 20
 *   tras el título y el bloque sección + ejercicio pulsable (en Ranking abre «Todos los ejercicios»): un solo botón de
 *   al menos 48 de alto (centrado en la fila; las líneas base siguen a 19 y 44) con ripple y anillo de foco de radio 4
 *   (sin dibujo, provisional).
 * - **Acciones**: hasta dos iconos de 24 (botón Ghost M, zona de 48) con los centros a 72 y 28 del borde derecho (la
 *   ficha: 44 entre centros, así que las zonas de 48 se solapan 4 dp); una sola acción va a la derecha. El badge queda
 *   a (+14, −10) del centro del icono con el anillo del color del fondo (el de [HbIconButton] M).
 *
 * El fondo llega por detrás de la barra de estado ([windowInsets] se aplica dentro del fondo). Los iconos de la barra
 * de estado los pone la pantalla con [HbSystemBars] (`Light` mientras se vea la Compact). El colapso Large → Compact
 * lo decide la pantalla (el Figma no da umbral ni animación).
 *
 * @param title en frase («Sentadilla»); se pinta en mayúsculas, en una línea (con «…» si no cabe).
 * @param modifier va al contenedor (la cabecera no es tocable).
 * @param overline solo Compact («Ranking · 1.412 competidores»).
 * @param onBack obligatorio en Nav (y solo en Nav).
 * @param onTitleClick solo Compact: muestra el chevron y hace pulsable el bloque overline + título.
 * @param onTitleClickLabel lo que hace [onTitleClick] para TalkBack («Toca dos veces para…»); por defecto, el de Ranking.
 * @param actions como mucho dos, de izquierda a derecha.
 * @param bottomContent ranura bajo la fila, dentro del mismo fondo (el Search Field oscuro bajo la Compact).
 */
@Composable
fun HbHeader(
    title: String,
    type: HbHeaderType,
    modifier: Modifier = Modifier,
    overline: String? = null,
    onBack: (() -> Unit)? = null,
    onTitleClick: (() -> Unit)? = null,
    onTitleClickLabel: String = stringResource(R.string.ds_header_title_action),
    actions: List<HbHeaderAction> = emptyList(),
    windowInsets: WindowInsets = WindowInsets.statusBars,
    bottomContent: (@Composable ColumnScope.() -> Unit)? = null,
) {
    require(actions.size <= MAX_ACTIONS) { "El Header admite como mucho $MAX_ACTIONS acciones (${actions.size})" }
    require((type == HbHeaderType.Nav) == (onBack != null)) { "onBack es obligatorio en Nav y solo existe en Nav" }
    require(overline == null || type == HbHeaderType.Compact) { "El overline solo se pinta en Compact" }
    require(onTitleClick == null || type == HbHeaderType.Compact) { "El título pulsable solo existe en Compact" }
    if (type == HbHeaderType.Compact) {
        HbTheme(darkTheme = true) {
            HeaderContent(title, type, modifier, overline, onBack, onTitleClick, onTitleClickLabel, actions, windowInsets, bottomContent)
        }
    } else {
        HeaderContent(title, type, modifier, overline, onBack, onTitleClick, onTitleClickLabel, actions, windowInsets, bottomContent)
    }
}

@Composable
private fun HeaderContent(
    title: String,
    type: HbHeaderType,
    modifier: Modifier,
    overline: String?,
    onBack: (() -> Unit)?,
    onTitleClick: (() -> Unit)?,
    onTitleClickLabel: String,
    actions: List<HbHeaderAction>,
    windowInsets: WindowInsets,
    bottomContent: (@Composable ColumnScope.() -> Unit)?,
) {
    val colors = HbTheme.colors
    Column(
        modifier
            .fillMaxWidth()
            .background(colors.bgCanvas)
            .windowInsetsPadding(windowInsets),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = type.height),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onBack != null) {
                ActionSlot(Modifier.padding(start = SLOT_EDGE)) {
                    HbIconButton(
                        icon = painterResource(HbIcons.ArrowBack),
                        contentDescription = stringResource(R.string.ds_header_back),
                        onClick = onBack,
                    )
                }
            }
            Box(
                Modifier
                    .weight(1f)
                    .padding(start = if (onBack == null) HbSpacing.screenHorizontal else HbSpacing.none),
            ) {
                when (type) {
                    HbHeaderType.Large -> HeaderTitle(title, HbTheme.type.titleL)
                    HbHeaderType.Nav -> HeaderTitle(title, HbTheme.type.titleM)
                    HbHeaderType.Compact -> CompactTitle(title, overline, onTitleClick, onTitleClickLabel)
                }
            }
            if (actions.isNotEmpty()) {
                Row(
                    Modifier.padding(start = HbSpacing.xs, end = SLOT_EDGE),
                    // Centros a 44: las zonas de 48 se solapan 4 dp (la derecha queda encima).
                    horizontalArrangement = Arrangement.spacedBy(ACTION_SPACING),
                ) {
                    actions.forEach { action ->
                        ActionSlot {
                            HbIconButton(
                                icon = action.icon,
                                contentDescription = action.contentDescription,
                                onClick = action.onClick,
                                badge = action.badge,
                            )
                        }
                    }
                }
            }
        }
        bottomContent?.invoke(this)
    }
}

/** Hueco de 48 para un icono de la cabecera: las posiciones no dependen de la zona táctil mínima del entorno. */
@Composable
private fun ActionSlot(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(modifier.size(SLOT_SIZE), contentAlignment = Alignment.Center) { content() }
}

@Composable
private fun HeaderTitle(title: String, style: HbTextStyle) {
    HbText(
        text = title,
        style = style,
        modifier = Modifier.semantics { heading() },
        color = HbTheme.colors.contentPrimary,
        overflow = TextOverflow.Ellipsis,
        maxLines = 1,
    )
}

/**
 * Overline y título de la Compact (el bloque centrado en la fila: líneas base a 19 y 44). Con [onTitleClick] el bloque
 * entero es un botón (la nota de Ranking/Flujo 05: «la sección y el ejercicio (tap → …)») de al menos 48 de alto, con
 * el contenido centrado: queda en el mismo sitio que sin botón.
 */
@Composable
private fun CompactTitle(title: String, overline: String?, onTitleClick: (() -> Unit)?, onTitleClickLabel: String) {
    val colors = HbTheme.colors
    val source = remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    Column(
        modifier = if (onTitleClick == null) {
            Modifier
        } else {
            Modifier
                .hbFocusRing(focused, TITLE_SHAPE)
                .clip(TITLE_SHAPE)
                .clickable(
                    interactionSource = source,
                    indication = hbRipple(colors.contentPrimary),
                    onClickLabel = onTitleClickLabel,
                    role = Role.Button,
                    onClick = onTitleClick,
                )
                .heightIn(min = TITLE_TOUCH_HEIGHT)
        },
        verticalArrangement = Arrangement.Center,
    ) {
        if (overline != null) {
            HbText(
                text = overline,
                style = HbTheme.type.labelSSemiBold,
                color = colors.contentSecondary,
                overflow = TextOverflow.Ellipsis,
                maxLines = 1,
            )
            Spacer(Modifier.height(HbSpacing.xs3))
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            HbText(
                text = title,
                style = HbTheme.type.titleM,
                modifier = Modifier
                    .weight(1f, fill = false)
                    .semantics { heading() },
                color = colors.contentPrimary,
                overflow = TextOverflow.Ellipsis,
                maxLines = 1,
            )
            if (onTitleClick != null) {
                Icon(
                    painter = painterResource(HbIcons.KeyboardArrowDown),
                    contentDescription = null,
                    modifier = Modifier
                        .padding(start = HbSpacing.xs2)
                        .size(CHEVRON_SIZE),
                    tint = colors.contentPrimary,
                )
            }
        }
    }
}

/**
 * Medidas de la ficha (Android, ancho 390): huecos de 48 para volver y las acciones, a 4 del borde (centros a 28 y
 * 72), acciones a 44 entre centros, chevron de 20 a 4 del título (medido: ≈ 4,7) y alto mínimo del bloque pulsable
 * de la Compact (zona táctil de 48).
 */
private const val MAX_ACTIONS = 2
private val SLOT_SIZE = 48.dp
private val SLOT_EDGE = 4.dp
private val ACTION_SPACING = (-4).dp
private val CHEVRON_SIZE = 20.dp
private val TITLE_TOUCH_HEIGHT = 48.dp
private val TITLE_SHAPE = RoundedCornerShape(HbRadius.xs2)

@Preview(name = "Claro", widthDp = 390)
@Preview(name = "Oscuro", widthDp = 390, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HbHeaderPreview() {
    HbTheme {
        val title = stringResource(R.string.ds_tab_ranking)
        val actions = listOf(
            HbHeaderAction(painterResource(HbIcons.Search), stringResource(R.string.ranking_search), {}),
            HbHeaderAction(painterResource(HbIcons.NotificationsFill), title, {}, HbBadgeValue.Count(2)),
        )
        Column(Modifier.background(HbTheme.colors.bgCanvas), verticalArrangement = Arrangement.spacedBy(HbSpacing.md)) {
            HbHeader(title, HbHeaderType.Large, actions = actions, windowInsets = WindowInsets(0))
            HbHeader(title, HbHeaderType.Nav, onBack = {}, actions = actions, windowInsets = WindowInsets(0))
            HbHeader(
                title = title,
                type = HbHeaderType.Compact,
                overline = title,
                onTitleClick = {},
                actions = actions,
                windowInsets = WindowInsets(0),
            )
        }
    }
}
