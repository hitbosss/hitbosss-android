package com.hitbosss.presentation.designsystem.components

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.hitbosss.R
import com.hitbosss.presentation.designsystem.icons.HbFlags
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.designsystem.theme.HbBorder
import com.hitbosss.presentation.designsystem.theme.HbElevation
import com.hitbosss.presentation.designsystem.theme.HbRadius
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.hbShadow

/**
 * «Tu posición» (ranking.md 6.05): tu puesto fijo bajo los filtros del ranking. Ocupa todo el ancho de la zona, con
 * fondo `bg/canvas`: la tarjeta va con 16 a los lados y 12 arriba; debajo, 4 en el estado Inicial y, Fija ([pinned]),
 * 12 + divisor de 1 a todo el ancho (medido en la hoja `Tu posición` y en Ranking/Flujo 05).
 *
 * Tarjeta: 66 de alto (avatar M de 48 con anillo de marca a 9 de los bordes), radio `radius/sm`, `bg/surface`, borde
 * 1 `border/default` por dentro y sombra Raised. Textos a 8 del avatar: «Tu posición · #16» (Label/M/Bold) y debajo
 * bandera + «152,5 KG · 90,20 HP» (Label/S, `content/secondary`); a la derecha «Ver» (Label/M subrayado,
 * `content/brand`) + chevron de 16 (`content/primary`), con el glifo a 10,7 del borde.
 *
 * Con letra grande los dos textos pasan a dos líneas (la tarjeta crece) antes que cortar el puesto.
 *
 * TalkBack lee la tarjeta de una vez («Tu posición: puesto 16, España, 152,5 kilos, 90,20 HitPoints»; es un botón si
 * hay [onClick]) y «Ver» aparte, como botón con una etiqueta que se entiende sola.
 *
 * @param username para las iniciales del avatar sin foto (B8).
 * @param primaryValue cifra principal ya formateada («152,5»); con orden HitPoints la pantalla intercambia las cifras.
 * @param onSeeClick «Ver»: lleva la lista hasta tu fila (RNK-06.2).
 * @param onClick tocar el resto de la tarjeta (Q31: abrir tu Hit); `null` = no se toca.
 */
@Composable
fun HbYourPosition(
    position: Int,
    username: String,
    profilePicUrl: String?,
    countryCode: String?,
    primaryValue: String,
    primaryUnit: HbStatsUnit,
    secondaryValue: String,
    secondaryUnit: HbStatsUnit,
    pinned: Boolean,
    onSeeClick: () -> Unit,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val colors = HbTheme.colors
    val shape = RoundedCornerShape(HbRadius.sm)
    val cardSource = remember { MutableInteractionSource() }
    val cardFocused by cardSource.collectIsFocusedAsState()
    val description = hbRankingDescription(
        lead = stringResource(R.string.ds_your_position_spoken, position),
        username = null,
        countryCode = countryCode,
        level = null,
        figures = listOf(primaryValue to primaryUnit, secondaryValue to secondaryUnit),
    )
    val cardInteraction = if (onClick != null) {
        Modifier.clickable(cardSource, hbRipple(colors.contentPrimary), role = Role.Button, onClick = onClick)
    } else {
        Modifier.semantics(mergeDescendants = true) {}
    }

    // Fondo `bg/canvas` en toda la zona: fija, la lista pasa por debajo.
    Column(modifier.fillMaxWidth().background(colors.bgCanvas)) {
        Row(
            modifier = Modifier
                .padding(horizontal = HbSpacing.md)
                .padding(top = HbSpacing.sm, bottom = if (pinned) HbSpacing.sm else ZONE_BOTTOM)
                .fillMaxWidth()
                .heightIn(min = CARD_HEIGHT)
                .hbFocusRing(cardFocused && onClick != null, shape)
                .hbShadow(HbElevation.Raised, shape)
                .background(colors.bgSurface, shape)
                .border(HbBorder.thin, colors.borderDefault, shape)
                .clip(shape)
                .then(cardInteraction)
                .padding(start = AVATAR_INSET, end = CHEVRON_END),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = AVATAR_INSET)
                    .clearAndSetSemantics { contentDescription = description },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HbAvatar(username = username, photoUrl = profilePicUrl, size = HbAvatarSize.M, ring = HbAvatarRing.Brand)
                Spacer(Modifier.width(HbSpacing.xs))
                Column {
                    HbText(
                        text = stringResource(R.string.ds_your_position_title, position),
                        style = HbTheme.type.labelMBold,
                        overflow = TextOverflow.Ellipsis,
                        // Con letra grande baja a otra línea antes que cortar el puesto.
                        maxLines = 2,
                    )
                    Spacer(Modifier.height(HbSpacing.xs2))
                    Row {
                        if (HbFlags.forCode(countryCode) != null) {
                            HbFlag(countryCode, Modifier.alignBy { it.measuredHeight })
                            Spacer(Modifier.width(FLAG_GAP))
                        }
                        HbText(
                            text = stringResource(
                                R.string.ds_ranking_values,
                                "$primaryValue ${primaryUnit.symbol}",
                                "$secondaryValue ${secondaryUnit.symbol}",
                            ),
                            style = HbTheme.type.labelS,
                            modifier = Modifier.alignByBaseline(),
                            color = colors.contentSecondary,
                            overflow = TextOverflow.Ellipsis,
                            maxLines = 2,
                        )
                    }
                }
            }
            // 8 hasta el texto de «Ver»: su zona táctil empieza 2 antes.
            Spacer(Modifier.width(HbSpacing.xs - LINK_PADDING_H))
            SeeLink(onSeeClick)
        }
        if (pinned) HbDivider()
    }
}

/**
 * «Ver ›»: botón de texto con ripple de M3 y anillo de foco de radio 4 alrededor del texto y el chevron. La zona táctil
 * y el nodo de TalkBack miden 48 de alto (y algo más de ancho) con un relleno que sale del hueco de la tarjeta (66), sin
 * mover el dibujo; `minimumInteractiveComponentSize` lo garantiza si el texto fuera más estrecho.
 */
@Composable
private fun SeeLink(onClick: () -> Unit) {
    val colors = HbTheme.colors
    val source = remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    val label = stringResource(R.string.ds_your_position_see_spoken)
    Row(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clickable(source, hbRipple(colors.contentBrand), role = Role.Button, onClick = onClick)
            .clearAndSetSemantics { contentDescription = label; role = Role.Button }
            .padding(horizontal = LINK_PADDING_H, vertical = LINK_PADDING_V)
            .hbFocusRing(focused, RoundedCornerShape(HbRadius.xs2)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HbText(
            text = stringResource(R.string.ds_your_position_see),
            style = HbTheme.type.labelMUnderline,
            color = colors.contentBrand,
            softWrap = false,
        )
        Spacer(Modifier.width(HbSpacing.xs2))
        Icon(
            painter = painterResource(HbIcons.ChevronForward),
            contentDescription = null,
            modifier = Modifier.size(CHEVRON_SIZE),
            tint = colors.contentPrimary,
        )
    }
}

/** Medidas de la hoja `Tu posición` (vector, dp). */
private val CARD_HEIGHT = 66.dp
private val ZONE_BOTTOM = 4.dp
private val AVATAR_INSET = 9.dp
private val CHEVRON_SIZE = 16.dp
private val CHEVRON_END = 3.dp
private val LINK_PADDING_H = HbSpacing.xs3
private val LINK_PADDING_V = HbSpacing.md

@Preview(name = "Claro", widthDp = 390)
@Preview(name = "Oscuro", widthDp = 390, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HbYourPositionPreview() {
    HbTheme {
        Column(Modifier.background(HbTheme.colors.bgCanvas), verticalArrangement = Arrangement.spacedBy(HbSpacing.md)) {
            listOf(false, true).forEach { pinned ->
                HbYourPosition(
                    position = 16,
                    username = "marcos_vidal",
                    profilePicUrl = null,
                    countryCode = "ES",
                    primaryValue = "152,5",
                    primaryUnit = HbStatsUnit.KG,
                    secondaryValue = "90,20",
                    secondaryUnit = HbStatsUnit.HP,
                    pinned = pinned,
                    onSeeClick = {},
                )
            }
        }
    }
}
