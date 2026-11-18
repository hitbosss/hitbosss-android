package com.hitbosss.presentation.feature.auth

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.hitbosss.R
import com.hitbosss.presentation.designsystem.components.HbLogo
import com.hitbosss.presentation.designsystem.components.HbLogoVariant
import com.hitbosss.presentation.designsystem.components.hbInitials
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.designsystem.theme.HbBorder
import com.hitbosss.presentation.designsystem.theme.HbRadius
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.hbResourceLocale

/**
 * Tarjeta «Ficha de competición» (login.md LOG-06, «Esqueleto común de los pasos» 2; medida en Login/Flujo 06 x1030–x2050):
 * la ficha del competidor que se rellena paso a paso. No es un componente del DS (no tiene ficha): sus medidas salen de
 * las pantallas. Siempre oscura (`HbTheme(darkTheme = true)`, como las piezas de B9), 358 × 226 con radio 16 y borde de 1.
 *
 * - Arriba: el logo (21 de alto) y «Competición» (Label/S, `content/tertiary`).
 * - El avatar de 104: aro `border/brand` de 2, separación de 2 y círculo de 96 en `bg/muted` con «?» sin nombre o las
 *   iniciales del nombre (regla de [hbInitials], B8) en Display/M; con el nombre libre y sin foto, la insignia «+» de 28.
 * - A su derecha, a 12, el nombre (Display/M, una línea) o «Tu nombre» en `content/disabled` y, 8 por debajo, la bandera
 *   y «país · género», a 8 entre cada pieza (por ahora sus huecos: rectángulo de 22 × 16 y «— · —»).
 * - Abajo, tres columnas «Peso», «Altura», «Edad» (Label/S) con su valor en Figure/L 4 por debajo (por ahora «—»).
 *
 * El fondo es un placeholder (GA-ASSETS 4, «textura oscura con tajo rojo»): `bg/surface` liso. La bandera, el país, el
 * género, la foto, los valores y el dato del paso en rojo llegan con F3.4b. Decorativa para TalkBack: todo lo que enseña
 * está en el formulario.
 *
 * @param username tal cual se escribió (se pinta en mayúsculas); vacío = «Tu nombre» y «?».
 * @param addPhotoBadge la insignia «+» del avatar (desde LOG-06.4, nombre libre, mientras no hay foto).
 */
@Composable
internal fun CompetitorCard(username: String, addPhotoBadge: Boolean, modifier: Modifier = Modifier) {
    HbTheme(darkTheme = true) {
        val colors = HbTheme.colors
        val shape = RoundedCornerShape(HbRadius.md)
        Column(
            modifier
                .fillMaxWidth()
                .clearAndSetSemantics {}
                .background(colors.bgSurface, shape)
                .border(HbBorder.thin, colors.borderStrong, shape)
                .padding(top = HbSpacing.sm, bottom = CARD_BOTTOM),
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(start = HbSpacing.md, end = CARD_CONTENT_INSET),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HbLogo(HbLogoVariant.Horizontal, Modifier.height(LOGO_HEIGHT))
                Spacer(Modifier.weight(1f))
                HbText(
                    stringResource(R.string.auth_profile_card_competition),
                    HbTheme.type.labelS,
                    color = colors.contentTertiary,
                    maxLines = 1,
                )
            }
            Spacer(Modifier.height(TOP_ROW_GAP))
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(start = AVATAR_START, end = CARD_CONTENT_INSET),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CompetitorAvatar(username, addPhotoBadge)
                Spacer(Modifier.width(HbSpacing.sm))
                Column(Modifier.weight(1f)) {
                    HbText(
                        text = username.ifEmpty { stringResource(R.string.auth_profile_card_name_placeholder) },
                        style = HbTheme.type.displayM,
                        color = if (username.isEmpty()) colors.contentDisabled else colors.contentPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(HbSpacing.xs))
                    // Bandera, país, «·» y género, a 8 entre ellos (medido).
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(HbSpacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            Modifier
                                .size(FLAG_WIDTH, FLAG_HEIGHT)
                                .background(colors.bgMuted, RoundedCornerShape(HbRadius.xs2)),
                        )
                        listOf(
                            R.string.auth_profile_card_empty,
                            R.string.ds_separator_dot,
                            R.string.auth_profile_card_empty,
                        ).forEach { part ->
                            HbText(stringResource(part), HbTheme.type.labelMSemiBold, color = colors.contentDisabled, maxLines = 1)
                        }
                    }
                }
            }
            Spacer(Modifier.height(AVATAR_ROW_GAP))
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = CARD_CONTENT_INSET),
            ) {
                listOf(
                    R.string.auth_profile_card_weight,
                    R.string.auth_profile_card_height,
                    R.string.auth_profile_card_age,
                ).forEach { label ->
                    Column(Modifier.weight(1f)) {
                        HbText(stringResource(label), HbTheme.type.labelS, color = colors.contentTertiary, maxLines = 1)
                        Spacer(Modifier.height(HbSpacing.xs2))
                        HbText(
                            stringResource(R.string.auth_profile_card_empty),
                            HbTheme.type.figureL,
                            color = colors.contentDisabled,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

/** El avatar de la tarjeta: aro de marca, separación, círculo con «?» o las iniciales, e insignia «+». */
@Composable
private fun CompetitorAvatar(username: String, addPhotoBadge: Boolean) {
    val colors = HbTheme.colors
    Box(Modifier.size(AVATAR_SIZE)) {
        Box(
            Modifier
                .size(AVATAR_SIZE)
                .drawBehind {
                    val ring = HbBorder.thick.toPx()
                    drawCircle(colors.bgSurface)
                    drawCircle(colors.borderBrand, radius = size.minDimension / 2 - ring / 2, style = Stroke(ring))
                }
                .padding(HbBorder.thick + AVATAR_RING_GAP)
                .background(colors.bgMuted, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            val initials = hbInitials(username, hbResourceLocale())
            HbText(
                text = initials.ifEmpty { stringResource(R.string.auth_profile_card_no_name_initials) },
                style = HbTheme.type.displayM,
                color = colors.contentPrimary,
                maxLines = 1,
                softWrap = false,
            )
        }
        if (addPhotoBadge) {
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = -BADGE_INSET, y = -BADGE_INSET)
                    .size(BADGE_SIZE)
                    .background(colors.bgBrand, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(HbIcons.Add),
                    contentDescription = null,
                    modifier = Modifier.size(BADGE_ICON),
                    tint = colors.contentOnBrand,
                )
            }
        }
    }
}

// Medidas de la tarjeta en Login/Flujo 06 (x1030 y x2050), sin ficha del DS.
/** Contenido a 17 del borde (borde 1 + 16), como la Ficha de estadísticas del DS. */
private val CARD_CONTENT_INSET = HbSpacing.md + HbBorder.thin
private val CARD_BOTTOM = 9.dp
private val LOGO_HEIGHT = 21.dp
private val TOP_ROW_GAP = 10.dp
private val AVATAR_START = HbSpacing.sm + HbBorder.thin
private val AVATAR_SIZE = 104.dp
private val AVATAR_RING_GAP = 2.dp
private val AVATAR_ROW_GAP = 18.dp
private val FLAG_WIDTH = 22.dp
private val FLAG_HEIGHT = 16.dp
private val BADGE_SIZE = 28.dp
private val BADGE_ICON = 20.dp

/** La insignia queda sobre el aro, a 45° (centro a 34 del centro del avatar en x e y). */
private val BADGE_INSET = 4.dp

@Preview(name = "Claro", widthDp = 390)
@Preview(name = "Oscuro", widthDp = 390, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun CompetitorCardPreview() {
    HbTheme {
        Column(Modifier.background(HbTheme.colors.bgCanvas).padding(HbSpacing.md)) {
            CompetitorCard(username = "", addPhotoBadge = false)
            Spacer(Modifier.height(HbSpacing.md))
            CompetitorCard(username = "marcos_82", addPhotoBadge = true)
        }
    }
}
