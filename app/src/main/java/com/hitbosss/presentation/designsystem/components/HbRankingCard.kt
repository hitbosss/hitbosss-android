package com.hitbosss.presentation.designsystem.components

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.hitbosss.R
import com.hitbosss.presentation.designsystem.icons.HbFlags
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.designsystem.theme.HbBorder
import com.hitbosss.presentation.designsystem.theme.HbMetal
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTextStyle
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.hbResourceLocale

/**
 * Tipo de fila (ficha 6.01): el podio con sus metales, el resto y la tuya. [Mine] lo elige la pantalla (la fila de
 * `me`); los demás salen del puesto ([fromPosition]).
 */
enum class HbRankingCardType {
    Gold, Silver, Bronze, Default, Mine;

    companion object {
        /** 1 oro, 2 plata, 3 bronce y el resto Default. */
        fun fromPosition(position: Int): HbRankingCardType = when (position) {
            1 -> Gold
            2 -> Silver
            3 -> Bronze
            else -> Default
        }
    }
}

/**
 * Fila del ranking (ranking.md 6.01, Ranking Card): contiguas, sin radio ni sombra, 64 de alto + separador inferior de
 * 1 (`border/default`, a todo el ancho; la fila «Mi» no lo lleva). Ocupa el ancho que le dan.
 *
 * `[16] puesto 32 [8] avatar 48 [10] usuario / país · nivel … cifra unidad / secundaria [9] chevron 20 [9]`:
 * - **Puesto**: Gold/Silver/Bronze, medalla de 32 (degradado del metal, borde de 1 por dentro y sombra suave hacia
 *   abajo) con el número en Figure/S y la tinta del metal; Default y Mine, el número suelto en Figure/S, más pequeño
 *   con 5 cifras (14) y con 6 o más (12). No crece con la letra del sistema (el puesto se lee en TalkBack).
 * - **Avatar** M con anillo (oro, plata, bronce; Default `border/strong`, como la ficha; Mine marca) y separación
 *   `bg/surface`. Sin foto, iniciales (B8). Tocar la foto → [onAvatarClick]; sin foto no se toca.
 * - **Usuario** Title/S, una línea con «…»; debajo [HbCountryLabel] y, si hay [level], « · » y [HbLevelLabel]
 *   (Label/M). **Cifras** a la derecha: [primaryValue] en Figure/M + unidad en Label/M a 4, en la línea base del
 *   usuario; debajo la secundaria en Label/M, en la línea base del país. Con orden HitPoints las intercambia quien
 *   llama.
 * - Fondo: superficie del metal, `bg/surface` o, en Mine, `bg/inverse` con los textos invertidos (la ficha; los flujos
 *   pintan tu fila rosa dentro de la lista: Q2, A20).
 *
 * Toda la fila es un botón ([onClick], ripple de M3) con una sola lectura para TalkBack: «Puesto 4, OWEN_LIFTS,
 * Reino Unido, Principiante, 190 kilos, 124,1 HitPoints» (la tuya, «Puesto 16, tú, …»); ver la foto es una acción
 * personalizada de esa misma lectura. Foco con teclado: anillo de 2 por fuera (esquinas rectas) y la fila se pinta encima de las vecinas.
 *
 * @param primaryValue cifra principal ya formateada («220», «142,3»); [primaryUnit] su unidad.
 * @param secondaryValue cifra secundaria ya formateada («142,3»); [secondaryUnit] su unidad.
 * @param interactionSource para observar o simular el foco (capturas); si es `null`, uno propio.
 */
@Composable
fun HbRankingCard(
    position: Int,
    username: String,
    profilePicUrl: String?,
    countryCode: String?,
    primaryValue: String,
    primaryUnit: HbStatsUnit,
    secondaryValue: String,
    secondaryUnit: HbStatsUnit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    type: HbRankingCardType = HbRankingCardType.fromPosition(position),
    level: HbLevel? = null,
    onAvatarClick: (() -> Unit)? = null,
    interactionSource: MutableInteractionSource? = null,
) {
    val colors = HbTheme.colors
    val mine = type == HbRankingCardType.Mine
    val metal = type.metal()
    val background = metal?.surface ?: if (mine) colors.bgInverse else colors.bgSurface
    val primaryColor = if (mine) colors.contentInverse else colors.contentPrimary
    val secondaryColor = if (mine) colors.contentInverseSecondary else colors.contentSecondary

    val source = interactionSource ?: remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    val description = hbRankingDescription(
        lead = stringResource(R.string.ds_ranking_position_spoken, position),
        mine = mine,
        username = username,
        countryCode = countryCode,
        level = level,
        figures = listOf(primaryValue to primaryUnit, secondaryValue to secondaryUnit),
    )
    // Ver la foto solo si hay foto (B8), como acción de la misma lectura.
    val avatarAction = onAvatarClick.takeUnless { profilePicUrl.isNullOrBlank() }
    val viewPhoto = stringResource(R.string.ds_avatar_view_photo, username)

    Column(
        modifier = modifier
            // Con foco se pinta encima de las filas vecinas: si no, la siguiente tapa la mitad de abajo del anillo.
            .zIndex(if (focused) 1f else 0f)
            .fillMaxWidth()
            .hbFocusRing(focused, RectangleShape)
            .background(background)
            .clickable(interactionSource = source, indication = hbRipple(primaryColor), onClick = onClick)
            // Después del clickable: conserva su acción y sustituye todo lo de dentro por una sola lectura.
            .clearAndSetSemantics {
                contentDescription = description
                role = Role.Button
                if (avatarAction != null) {
                    customActions = listOf(CustomAccessibilityAction(viewPhoto) { avatarAction(); true })
                }
            },
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = ROW_HEIGHT)
                .padding(start = HbSpacing.md, end = CHEVRON_END),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PositionMark(position, metal, primaryColor)
            Spacer(Modifier.width(HbSpacing.xs))
            HbAvatar(
                username = username,
                photoUrl = profilePicUrl,
                size = HbAvatarSize.M,
                ring = type.ring(),
                onClick = avatarAction,
            )
            Spacer(Modifier.width(TEXT_GAP))
            // Arriba, a 10,5 del borde (líneas base del Figma); el alto lo da la fila (64) salvo con letra grande.
            Column(
                Modifier
                    .weight(1f)
                    .align(Alignment.Top)
                    .padding(top = TEXT_TOP, bottom = TEXT_BOTTOM),
            ) {
                Row {
                    HbText(
                        text = username,
                        style = HbTheme.type.titleS,
                        modifier = Modifier.weight(1f).alignByBaseline(),
                        color = primaryColor,
                        overflow = TextOverflow.Ellipsis,
                        softWrap = false,
                        maxLines = 1,
                    )
                    Spacer(Modifier.width(HbSpacing.xs))
                    HbText(
                        text = primaryValue,
                        style = HbTheme.type.figureM,
                        modifier = Modifier.alignByBaseline(),
                        color = primaryColor,
                        softWrap = false,
                    )
                    Spacer(Modifier.width(HbSpacing.xs2))
                    HbText(
                        text = primaryUnit.symbol,
                        style = HbTheme.type.labelM,
                        modifier = Modifier.alignByBaseline(),
                        color = secondaryColor,
                        softWrap = false,
                    )
                }
                Spacer(Modifier.height(LINE_GAP))
                Row {
                    Row(Modifier.weight(1f).alignByBaseline()) {
                        HbCountryLabel(countryCode, Modifier.alignByBaseline(), color = secondaryColor)
                        if (level != null) {
                            if (HbFlags.normalize(countryCode) != null) {
                                Spacer(Modifier.width(SEPARATOR_GAP))
                                HbText(
                                    text = stringResource(R.string.ds_separator_dot),
                                    style = HbTheme.type.labelM,
                                    modifier = Modifier.alignByBaseline(),
                                    color = secondaryColor,
                                )
                                Spacer(Modifier.width(SEPARATOR_GAP))
                            }
                            HbLevelLabel(level, Modifier.alignByBaseline(), color = secondaryColor)
                        }
                    }
                    Spacer(Modifier.width(HbSpacing.xs))
                    HbText(
                        text = "$secondaryValue ${secondaryUnit.symbol}",
                        style = HbTheme.type.labelM,
                        modifier = Modifier.alignByBaseline(),
                        color = secondaryColor,
                        softWrap = false,
                    )
                }
            }
            Spacer(Modifier.width(CHEVRON_GAP))
            Icon(
                painter = painterResource(HbIcons.ChevronForward),
                contentDescription = null,
                modifier = Modifier.size(CHEVRON_SIZE),
                tint = if (mine) colors.contentInverseSecondary else colors.contentTertiary,
            )
        }
        // Separador de 1 debajo de los 64 (la fila mide 65, como el paso de la lista del Figma); Mine sin línea.
        if (mine) Spacer(Modifier.height(HbBorder.thin)) else HbDivider()
    }
}

/**
 * Lectura de TalkBack de una fila de ranking o de «Tu posición»: «{lead}, [tú,] {usuario}, {país}, {nivel}, {cifra}
 * {unidad}, {cifra} {unidad}» (sin país ni nivel si no hay; «tú» si es tu fila). Unidades escritas («kilos»).
 */
@Composable
@ReadOnlyComposable
internal fun hbRankingDescription(
    lead: String,
    username: String?,
    countryCode: String?,
    level: HbLevel?,
    figures: List<Pair<String, HbStatsUnit>>,
    mine: Boolean = false,
): String {
    val parts = mutableListOf(lead)
    if (mine) parts += stringResource(R.string.ds_ranking_mine_spoken)
    if (username != null) parts += username
    hbCountryName(countryCode, hbResourceLocale())?.let { parts += it }
    if (level != null) parts += stringResource(level.fullName)
    figures.forEach { (value, unit) -> parts += "$value ${stringResource(unit.spoken)}" }
    return parts.joinToString(", ")
}

/**
 * Columna del puesto (32 de ancho): medalla en el podio o número suelto. No escala con la letra del sistema (como las
 * iniciales del avatar): la medalla y la columna no crecen.
 */
@Composable
private fun PositionMark(position: Int, metal: HbMetal?, color: Color) {
    val density = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 1f)) {
        Box(Modifier.size(MEDAL_SIZE), contentAlignment = Alignment.Center) {
            if (metal != null) {
                Box(
                    Modifier
                        .size(MEDAL_SIZE)
                        .medalShadow()
                        .clip(CircleShape)
                        .background(metal.medalBrush)
                        // Borde opaco por dentro: el vector de la ficha pinta `edge` al 100 % (foundations dice 70 %).
                        .border(HbBorder.thin, metal.edge, CircleShape),
                )
                HbText(position.toString(), HbTheme.type.figureS, color = metal.ink, softWrap = false, maxLines = 1)
            } else {
                HbText(
                    text = position.toString(),
                    style = positionStyle(position),
                    // Con 6 cifras o más el número es más ancho que la columna: sobresale centrado.
                    modifier = Modifier.wrapContentWidth(unbounded = true),
                    color = color,
                    softWrap = false,
                    maxLines = 1,
                )
            }
        }
    }
}

/**
 * Sombra de la medalla (imagen de 36 × 36 bajo la de 32 en el vector, 1 más abajo): un halo radial pintado detrás,
 * centrado 1 por debajo, del 5 % de negro a 1 por dentro del borde a nada 2 por fuera. La sombra de Android (`shadow`)
 * rodea el círculo y se ladea según la luz de la ventana; la del Figma cae hacia abajo.
 */
private fun Modifier.medalShadow(): Modifier = drawBehind {
    val radius = size.minDimension / 2
    val inner = radius - MEDAL_SHADOW_INSET.toPx()
    val outer = radius + MEDAL_SHADOW_SPREAD.toPx()
    drawCircle(
        brush = Brush.radialGradient(
            0f to Color.Black.copy(alpha = MEDAL_SHADOW_ALPHA),
            inner / outer to Color.Black.copy(alpha = MEDAL_SHADOW_ALPHA),
            1f to Color.Transparent,
            center = center + Offset(0f, MEDAL_SHADOW_OFFSET.toPx()),
            radius = outer,
        ),
        radius = outer,
        center = center + Offset(0f, MEDAL_SHADOW_OFFSET.toPx()),
    )
}

/** Figure/S (16) hasta 4 cifras; 14 con 5 y 12 con 6 o más (variantes «Cifras» de la ficha). */
@Composable
private fun positionStyle(position: Int): HbTextStyle {
    val base = HbTheme.type.figureS
    val size = when (position.toString().length) {
        in 0..4 -> return base
        5 -> SIZE_5_DIGITS
        else -> SIZE_6_DIGITS
    }
    return remember(base, size) {
        base.copy(style = base.style.copy(fontSize = size.sp, lineHeight = (size + LINE_EXTRA).sp))
    }
}

@Composable
@ReadOnlyComposable
private fun HbRankingCardType.metal(): HbMetal? = when (this) {
    HbRankingCardType.Gold -> HbTheme.colors.gold
    HbRankingCardType.Silver -> HbTheme.colors.silver
    HbRankingCardType.Bronze -> HbTheme.colors.bronze
    HbRankingCardType.Default, HbRankingCardType.Mine -> null
}

private fun HbRankingCardType.ring(): HbAvatarRing = when (this) {
    HbRankingCardType.Gold -> HbAvatarRing.Gold
    HbRankingCardType.Silver -> HbAvatarRing.Silver
    HbRankingCardType.Bronze -> HbAvatarRing.Bronze
    HbRankingCardType.Default -> HbAvatarRing.Neutral
    HbRankingCardType.Mine -> HbAvatarRing.Brand
}

/** Medidas de la ficha `Ranking Card` (medidas en su vector, dp). */
private val ROW_HEIGHT = 64.dp
private val MEDAL_SIZE = 32.dp
private val MEDAL_SHADOW_OFFSET = 1.dp
private val MEDAL_SHADOW_INSET = 1.dp
private val MEDAL_SHADOW_SPREAD = 2.dp
private const val MEDAL_SHADOW_ALPHA = 0.05f
private val TEXT_GAP = 10.dp
private val TEXT_TOP = 10.5.dp
private val TEXT_BOTTOM = HbSpacing.xs
private val LINE_GAP = 1.dp
private val SEPARATOR_GAP = 6.dp
private val CHEVRON_GAP = 9.dp
private val CHEVRON_SIZE = 20.dp
private val CHEVRON_END = 9.dp
private const val SIZE_5_DIGITS = 14
private const val SIZE_6_DIGITS = 12
private const val LINE_EXTRA = 4

@Preview(name = "Claro", widthDp = 390)
@Preview(name = "Oscuro", widthDp = 390, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HbRankingCardPreview() {
    HbTheme {
        Column(Modifier.background(HbTheme.colors.bgCanvas).padding(vertical = HbSpacing.md)) {
            val rows = listOf(1 to "rafabruto", 2 to "luka_berg", 3 to "kuba_nowak", 4 to "owen_lifts", 16 to "marcos")
            rows.forEach { (pos, name) ->
                HbRankingCard(
                    position = pos,
                    username = name,
                    profilePicUrl = null,
                    countryCode = "ES",
                    primaryValue = "220",
                    primaryUnit = HbStatsUnit.KG,
                    secondaryValue = "142,3",
                    secondaryUnit = HbStatsUnit.HP,
                    onClick = {},
                    type = if (pos == 16) HbRankingCardType.Mine else HbRankingCardType.fromPosition(pos),
                    level = HbLevel.Beginner,
                )
            }
        }
    }
}
