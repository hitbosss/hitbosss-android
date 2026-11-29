package com.hitbosss.presentation.designsystem.components

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.hitbosss.R
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.designsystem.theme.HbBorder
import com.hitbosss.presentation.designsystem.theme.HbRadius
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTextStyle
import com.hitbosss.presentation.designsystem.theme.HbTheme

/** Jerarquía del botón (ficha 1.01). Glass es solo iOS (P1). */
enum class HbButtonType { Primary, Secondary, Tertiary, Link, Destructive, Ghost }

/**
 * Tamaño (medidas Android de la hoja `Button`): alto y radio del botón con texto, padding horizontal, icono junto al
 * texto (P4: 20/20/16) y, solo icono, círculo e icono.
 */
enum class HbButtonSize(
    internal val height: Dp,
    internal val radius: Dp,
    internal val horizontalPadding: Dp,
    internal val iconSize: Dp,
    internal val iconOnlyDiameter: Dp,
    internal val iconOnlyIconSize: Dp,
) {
    L(44.dp, HbRadius.sm, HbSpacing.lg, 20.dp, 48.dp, 24.dp),
    M(36.dp, HbRadius.xs, HbSpacing.md, 20.dp, 40.dp, 24.dp),
    S(28.dp, HbRadius.xs, HbSpacing.sm, 16.dp, 32.dp, 20.dp),
}

/**
 * Botón con texto del DS (ds-actions.md 1.01). Alto fijo por tamaño y ancho del contenido; la Primary principal de
 * una pantalla va a ancho completo con `Modifier.fillMaxWidth()` desde la pantalla. Contenido centrado:
 * `[icono] 8 [etiqueta] 8 [icono]`. La etiqueta va en frase y el estilo la pasa a mayúsculas; una línea.
 *
 * Pulsado: color Pressed del tipo + ripple acotado. Foco: anillo exterior ([hbFocusRing]). Deshabilitado: colores
 * Disabled y semántica de desactivado. Cargando (propuesta, P3): mismo tamaño, contenido invisible, Spinner del color
 * del contenido en su lugar; sigue habilitado (sin pintar Disabled ni perder el foco), anuncia «Cargando» e ignora
 * el clic, sin Pressed ni ripple. M y S reservan la zona táctil de 48 dp.
 *
 * @param text en frase («Grabar Hit»); se pinta en mayúsculas.
 * @param leadingIcon, trailingIcon `painterResource(HbIcons.X)`; p. ej. «Grabar Hit →» con `VideocamFill` y
 *   `ArrowForward`.
 * @param interactionSource para observar o simular pulsado y foco (capturas); si es `null`, uno propio.
 * @param maxLines 1 por defecto (alto fijo). Con más, la etiqueta parte línea centrada y el botón crece a partir de su
 *   alto (con letra grande, donde la etiqueta no cabe; p. ej. «Ver mi Hit en el ranking», F5.fix-5).
 * @param contentColor color de la etiqueta, los iconos y el ripple en lugar del de [type], cuando la ficha del componente
 *   que lo usa lo pinta de otro color (el enlace rojo «Eliminar foto» de «Perfil / Fila de foto», `content/error`).
 *   Deshabilitado sigue en `content/disabled`.
 */
@Composable
fun HbButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    type: HbButtonType = HbButtonType.Primary,
    size: HbButtonSize = HbButtonSize.L,
    leadingIcon: Painter? = null,
    trailingIcon: Painter? = null,
    enabled: Boolean = true,
    loading: Boolean = false,
    interactionSource: MutableInteractionSource? = null,
    maxLines: Int = 1,
    contentColor: Color = Color.Unspecified,
) {
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val focused by source.collectIsFocusedAsState()
    val typeColors = hbButtonColors(type, enabled, pressed && !loading)
    val colors = if (enabled && contentColor.isSpecified) typeColors.copy(content = contentColor) else typeColors
    val shape = RoundedCornerShape(size.radius)
    val horizontalPadding = when (type) {
        HbButtonType.Link -> HbSpacing.none
        // El Figma pone el borde por fuera y la caja 2 dp más ancha (101/85/77): mismo ancho con el borde dentro.
        HbButtonType.Tertiary -> size.horizontalPadding + HbBorder.thin
        else -> size.horizontalPadding
    }
    val loadingLabel = stringResource(R.string.ds_loading)
    Box(
        modifier = modifier
            .then(if (size == HbButtonSize.L) Modifier else Modifier.minimumInteractiveComponentSize())
            .hbButtonContainer(
                shape = shape,
                colors = colors,
                // El anillo de foco tapa el borde gris del Tertiary (ficha, columna Focused).
                showBorder = !focused,
                focused = focused,
            )
            .clickable(
                interactionSource = source,
                indication = if (loading) null else hbRipple(colors.content),
                enabled = enabled,
                role = Role.Button,
                onClick = { if (!loading) onClick() },
            )
            .then(if (loading) Modifier.semantics { stateDescription = loadingLabel } else Modifier)
            .then(
                if (maxLines == 1) {
                    Modifier.height(size.height)
                } else {
                    Modifier.heightIn(min = size.height).padding(vertical = HbSpacing.xs)
                },
            )
            .padding(horizontal = horizontalPadding),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier.alpha(if (loading) 0f else 1f),
            horizontalArrangement = Arrangement.spacedBy(HbSpacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            leadingIcon?.let { ButtonIcon(it, size.iconSize, colors.content) }
            HbText(
                text = text,
                style = labelStyle(type, size),
                color = colors.content,
                maxLines = maxLines,
                textAlign = if (maxLines == 1) null else TextAlign.Center,
                modifier = if (maxLines == 1) Modifier else Modifier.weight(1f, fill = false),
            )
            trailingIcon?.let { ButtonIcon(it, size.iconSize, colors.content) }
        }
        if (loading) HbSpinnerIndicator(colors.content, diameter = size.iconSize, stroke = SPINNER_STROKE)
    }
}

/**
 * Botón de solo icono del DS (ds-actions.md 1.01, Icon only): círculo de 48/40/32 con icono de 24/24/20, para
 * acciones conocidas en barras, tarjetas y cabeceras. Mismos colores por tipo y estado que [HbButton]; sin tipo Link
 * (P2). M y S reservan la zona táctil de 48 dp.
 *
 * Badge (anatomía 5, «para avisos numéricos»; P5): [HbBadge] Brand con anillo del color del fondo, arriba al final y
 * sin cambiar el tamaño del botón. Posición medida en PRF-01.7 (botón S): el círculo de 16 sobresale 2 dp por el final y
 * queda 2 dp por debajo del borde superior (centro a 6 del borde final y a 10 del superior); el punto (Dot) va
 * centrado en el mismo sitio y las cifras de 2 o más caracteres crecen hacia fuera, sin tapar el icono. En L y M se
 * aplica la misma regla (el Figma no lo dibuja).
 *
 * @param contentDescription obligatorio: es la etiqueta accesible. Con [badge], que diga la cifra o que hay novedades
 *   («Filtrar, 1 activo»), o pon la cifra en `Modifier.semantics { stateDescription = … }`: el badge no se anuncia solo.
 * @param modifier va al nodo que se toca (el de la semántica del botón).
 * @param badge `null` sin badge; `Count(n)` con `n <= 0` tampoco se pinta.
 * @param badgeRingColor color del anillo del badge: el del fondo sobre el que va el botón (tarjeta, `bg/subtle`, Hero).
 * @param contentColor color del icono (y del ripple) en lugar del de [type], cuando la ficha del componente que lo usa
 *   lo pinta de otro color (el aspa de [HbAlert], `content/secondary`). Deshabilitado sigue en `content/disabled`.
 */
@Composable
fun HbIconButton(
    icon: Painter,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    type: HbButtonType = HbButtonType.Ghost,
    size: HbButtonSize = HbButtonSize.M,
    enabled: Boolean = true,
    badge: HbBadgeValue? = null,
    badgeRingColor: Color = HbTheme.colors.bgCanvas,
    contentColor: Color = Color.Unspecified,
    interactionSource: MutableInteractionSource? = null,
) {
    require(type != HbButtonType.Link) { "Link no tiene variante de solo icono (ds-actions.md P2)" }
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val focused by source.collectIsFocusedAsState()
    val typeColors = hbButtonColors(type, enabled, pressed)
    val colors = if (enabled && contentColor.isSpecified) typeColors.copy(content = contentColor) else typeColors
    // El nodo que se toca (y recibe el modifier del llamador) es la caja del tamaño del círculo; dentro, el círculo
    // recortado con el ripple y el anillo de foco, y el badge fuera del recorte.
    Box(
        modifier = modifier
            .then(if (size == HbButtonSize.L) Modifier else Modifier.minimumInteractiveComponentSize())
            .clickable(
                interactionSource = source,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { this.contentDescription = contentDescription },
    ) {
        Box(
            modifier = Modifier
                .hbButtonContainer(shape = CircleShape, colors = colors, showBorder = !focused, focused = focused)
                .indication(source, hbRipple(colors.content))
                .size(size.iconOnlyDiameter),
            contentAlignment = Alignment.Center,
        ) {
            ButtonIcon(icon, size.iconOnlyIconSize, colors.content)
        }
        if (badge != null) {
            // Se coloca por su inicio para que una píldora («12», «99+») crezca hacia fuera.
            val half = (if (badge == HbBadgeValue.Dot) BADGE_DOT_SIZE else BADGE_COUNT_SIZE) / 2
            // Sin tamaño propio: no ensancha la zona táctil ni el nodo de TalkBack (con «99+» o letra grande).
            HbBadge(
                value = badge,
                ringColor = badgeRingColor,
                modifier = Modifier.layout { measurable, _ ->
                    val placeable = measurable.measure(Constraints())
                    layout(0, 0) {
                        placeable.placeRelative(
                            x = (size.iconOnlyDiameter - BADGE_CENTER_FROM_END - half).roundToPx(),
                            y = (BADGE_CENTER_FROM_TOP - half).roundToPx(),
                        )
                    }
                },
            )
        }
    }
}

/** Colores de un botón en un estado: contenedor, contenido (texto e icono) y borde (solo Tertiary). */
@Immutable
private data class HbButtonColors(val container: Color, val content: Color, val border: Color?)

/** Tabla «Color por tipo y estado» de la spec (Focused = Default + anillo). */
@Composable
@ReadOnlyComposable
private fun hbButtonColors(type: HbButtonType, enabled: Boolean, pressed: Boolean): HbButtonColors {
    val c = HbTheme.colors
    if (!enabled) {
        return when (type) {
            HbButtonType.Primary, HbButtonType.Secondary, HbButtonType.Destructive ->
                HbButtonColors(c.bgDisabled, c.contentDisabled, null)
            HbButtonType.Tertiary -> HbButtonColors(Color.Transparent, c.contentDisabled, c.borderDefault)
            HbButtonType.Link, HbButtonType.Ghost -> HbButtonColors(Color.Transparent, c.contentDisabled, null)
        }
    }
    return when (type) {
        HbButtonType.Primary ->
            HbButtonColors(if (pressed) c.bgBrandPressed else c.bgBrand, c.contentOnBrand, null)
        HbButtonType.Secondary ->
            HbButtonColors(if (pressed) c.bgInversePressed else c.bgInverse, c.contentInverse, null)
        HbButtonType.Tertiary ->
            HbButtonColors(if (pressed) c.bgPressed else Color.Transparent, c.contentPrimary, c.borderStrong)
        HbButtonType.Link ->
            HbButtonColors(Color.Transparent, if (pressed) c.contentSecondary else c.contentPrimary, null)
        HbButtonType.Destructive ->
            HbButtonColors(if (pressed) c.bgErrorPressed else c.bgError, c.contentOnBrand, null)
        HbButtonType.Ghost ->
            HbButtonColors(if (pressed) c.bgPressed else Color.Transparent, c.contentPrimary, null)
    }
}

/** Anillo de foco por fuera, recorte a la forma, fondo y borde de 1 por dentro. */
private fun Modifier.hbButtonContainer(
    shape: Shape,
    colors: HbButtonColors,
    showBorder: Boolean,
    focused: Boolean,
): Modifier {
    val withRing = hbFocusRing(focused, shape).clip(shape).background(colors.container, shape)
    val border = colors.border
    return if (border != null && showBorder) withRing.border(HbBorder.thin, border, shape) else withRing
}

/** Label Bold en los botones y Label Underline en los enlaces; S usa el texto de M (P17). */
@Composable
@ReadOnlyComposable
private fun labelStyle(type: HbButtonType, size: HbButtonSize): HbTextStyle {
    val t = HbTheme.type
    val large = size == HbButtonSize.L
    return if (type == HbButtonType.Link) {
        if (large) t.labelLUnderline else t.labelMUnderline
    } else {
        if (large) t.labelLBold else t.labelMBold
    }
}

@Composable
private fun ButtonIcon(icon: Painter, size: Dp, tint: Color) {
    Icon(painter = icon, contentDescription = null, modifier = Modifier.size(size), tint = tint)
}

/** Grosor del Spinner de carga: el del Spinner S del DS. */
private val SPINNER_STROKE = 2.dp

/** Centro del badge de [HbIconButton] respecto a la esquina superior final del círculo (medido en PRF-01.7). */
private val BADGE_CENTER_FROM_END = 6.dp
private val BADGE_CENTER_FROM_TOP = 10.dp

@Preview(name = "Claro", widthDp = 420)
@Preview(name = "Oscuro", widthDp = 420, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HbButtonPreview() {
    HbTheme {
        Column(
            Modifier.background(HbTheme.colors.bgCanvas).padding(HbSpacing.md),
            verticalArrangement = Arrangement.spacedBy(HbSpacing.xs),
        ) {
            HbButtonType.entries.forEach { type ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(HbSpacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HbButtonSize.entries.forEach { size ->
                        HbButton(stringResource(R.string.common_continue), {}, type = type, size = size)
                    }
                    HbButton(stringResource(R.string.common_continue), {}, type = type, enabled = false)
                    if (type != HbButtonType.Link) {
                        HbIconButton(painterResource(HbIcons.Add), stringResource(R.string.common_continue), {}, type = type)
                        HbIconButton(
                            icon = painterResource(HbIcons.Add),
                            contentDescription = stringResource(R.string.common_continue),
                            onClick = {},
                            type = type,
                            size = HbButtonSize.S,
                            badge = HbBadgeValue.Count(1),
                        )
                    }
                }
            }
            HbButton(
                text = stringResource(R.string.common_continue),
                onClick = {},
                modifier = Modifier.fillMaxWidth(),
                leadingIcon = painterResource(HbIcons.VideocamFill),
                trailingIcon = painterResource(HbIcons.ArrowForward),
            )
            HbButton(stringResource(R.string.common_continue), {}, Modifier.fillMaxWidth(), loading = true)
        }
    }
}
