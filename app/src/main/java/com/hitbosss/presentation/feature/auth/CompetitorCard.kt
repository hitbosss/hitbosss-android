package com.hitbosss.presentation.feature.auth

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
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
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.paint
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.hitbosss.R
import com.hitbosss.presentation.designsystem.components.HbFlag
import com.hitbosss.presentation.designsystem.components.HbLogo
import com.hitbosss.presentation.designsystem.components.HbLogoVariant
import com.hitbosss.presentation.designsystem.components.hbInitials
import com.hitbosss.presentation.designsystem.icons.HbFlags
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.designsystem.theme.HbBorder
import com.hitbosss.presentation.designsystem.theme.HbRadius
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.hbResourceLocale

/** Un dato de la fila Peso / Altura / Edad: la cifra («75», «1,83», «5'11"») y su unidad pequeña («kg», «m», «años»). */
@Immutable
internal data class CompetitorCardValue(val number: String, val unit: String? = null)

/** El dato del paso en curso, que la tarjeta pinta en rojo (LOG-06.9–06.12). */
internal enum class CompetitorCardField { Gender, Age, Height, Weight }

/**
 * Lo que enseña la tarjeta, ya con los textos resueltos.
 *
 * @param username tal cual se escribió (se pinta en mayúsculas); vacío = «Tu nombre» y «?».
 * @param photo la foto (ruta local o lo que entienda Coil); `null` = las iniciales.
 * @param addPhotoBadge la insignia «+» del avatar (desde LOG-06.4, nombre libre, mientras no hay foto).
 * @param countryCode ISO del país; `null` = el hueco gris de la bandera y «—».
 * @param gender «Hombre» / «Mujer»; `null` = «—».
 * @param compact la versión de LOG-06.8: sin la fila del logo ni la de Peso / Altura / Edad.
 */
@Immutable
internal data class CompetitorCardContent(
    val username: String,
    val photo: String? = null,
    val addPhotoBadge: Boolean = false,
    val countryCode: String? = null,
    val gender: String? = null,
    val weight: CompetitorCardValue? = null,
    val height: CompetitorCardValue? = null,
    val age: CompetitorCardValue? = null,
    val highlight: CompetitorCardField? = null,
    val compact: Boolean = false,
)

/**
 * Tarjeta «Ficha de competición» (login.md LOG-06, «Esqueleto común de los pasos» 2; medida en Login/Flujo 06 x1030–x6130):
 * la ficha del competidor que se rellena paso a paso. No es un componente del DS (no tiene ficha): sus medidas salen de
 * las pantallas. Siempre oscura (`HbTheme(darkTheme = true)`, como las piezas de B9), 358 × 226 con radio 16 y borde de 1.
 *
 * - Arriba: el logo (21 de alto) y «Competición» (Label/S, `content/tertiary`).
 * - El avatar de 104: aro `border/brand` de 2, separación de 2 y círculo de 96 con la foto (recortada al círculo) o, sin
 *   ella, `bg/muted` con «?» sin nombre o las iniciales del nombre (regla de [hbInitials], B8) en Display/M; con el nombre
 *   libre y sin foto, la insignia «+» de 28.
 * - A su derecha, a 12, el nombre (Display/M, una línea) o «Tu nombre» en `content/disabled` y, 8 por debajo, la bandera
 *   de 22 × 16 (sin país, un hueco gris) y «país · género» (Label/M SemiBold, `content/secondary`; el punto en
 *   `content/tertiary`), a 8 entre cada pieza; lo que falta, «—» en `content/disabled`.
 * - Abajo, tres columnas «Peso», «Altura», «Edad» (Label/S) con la cifra en Figure/L 4 por debajo y su unidad en Label/M
 *   `content/tertiary` a 4, en la misma línea base; sin dato, «—» en `content/disabled`.
 * - El dato del paso en curso ([CompetitorCardContent.highlight]) va en `content/brand` (también su «—»); el país no
 *   (LOG-06.6 y 06.8 lo dibujan en gris).
 * - Compacta (LOG-06.8): 358 × 138, el avatar a 9 de arriba y 25 de abajo, sin las filas de arriba y de abajo.
 *
 * El fondo es la textura oscura con el tajo rojo del Figma («Ficha · carnet»: el mismo recorte de `perfil-portadas` que
 * la cabecera del Perfil, estirado a la tarjeta, con el negro al 40 % ya aplicado). Decorativa para TalkBack: todo lo
 * que enseña está en el formulario.
 */
@Composable
internal fun CompetitorCard(content: CompetitorCardContent, modifier: Modifier = Modifier) {
    HbTheme(darkTheme = true) {
        val colors = HbTheme.colors
        val shape = RoundedCornerShape(HbRadius.md)
        Column(
            modifier
                .fillMaxWidth()
                .clearAndSetSemantics {}
                .clip(shape)
                .background(colors.bgSurface)
                .paint(painterResource(R.drawable.im_profile_cover), contentScale = ContentScale.FillBounds)
                .border(HbBorder.thin, colors.borderStrong, shape)
                .padding(
                    top = if (content.compact) COMPACT_TOP else HbSpacing.sm,
                    bottom = if (content.compact) COMPACT_BOTTOM else CARD_BOTTOM,
                ),
        ) {
            if (!content.compact) {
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
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(start = AVATAR_START, end = CARD_CONTENT_INSET),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CompetitorAvatar(content.username, content.photo, content.addPhotoBadge)
                Spacer(Modifier.width(HbSpacing.sm))
                Column(Modifier.weight(1f)) {
                    HbText(
                        text = content.username.ifEmpty { stringResource(R.string.auth_profile_card_name_placeholder) },
                        style = HbTheme.type.displayM,
                        color = if (content.username.isEmpty()) colors.contentDisabled else colors.contentPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(HbSpacing.xs))
                    CountryGenderLine(content)
                }
            }
            if (!content.compact) {
                Spacer(Modifier.height(AVATAR_ROW_GAP))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = CARD_CONTENT_INSET),
                ) {
                    CardValueColumn(R.string.auth_profile_card_weight, content.weight, content.highlight == CompetitorCardField.Weight)
                    CardValueColumn(R.string.auth_profile_card_height, content.height, content.highlight == CompetitorCardField.Height)
                    CardValueColumn(R.string.auth_profile_card_age, content.age, content.highlight == CompetitorCardField.Age)
                }
            }
        }
    }
}

/** Bandera, país, «·» y género, a 8 entre ellos (medido). */
@Composable
private fun CountryGenderLine(content: CompetitorCardContent) {
    val colors = HbTheme.colors
    val style = HbTheme.type.labelMSemiBold
    val empty = stringResource(R.string.auth_profile_card_empty)
    val genderHighlighted = content.highlight == CompetitorCardField.Gender
    Row(
        horizontalArrangement = Arrangement.spacedBy(HbSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val code = content.countryCode
        when {
            code == null -> Box(
                Modifier
                    .size(FLAG_WIDTH, FLAG_HEIGHT)
                    .background(colors.bgMuted, RoundedCornerShape(HbRadius.xs2)),
            )
            // Un país sin bandera en el DS (GA-ASSETS 10) se queda solo con su código.
            HbFlags.forCode(code) != null -> HbFlag(code, Modifier.size(FLAG_WIDTH, FLAG_HEIGHT))
        }
        HbText(code ?: empty, style, color = if (code == null) colors.contentDisabled else colors.contentSecondary, maxLines = 1)
        HbText(
            stringResource(R.string.ds_separator_dot),
            style,
            color = if (code == null) colors.contentDisabled else colors.contentTertiary,
            maxLines = 1,
        )
        HbText(
            text = content.gender ?: empty,
            style = style,
            color = when {
                genderHighlighted -> colors.contentBrand
                content.gender == null -> colors.contentDisabled
                else -> colors.contentSecondary
            },
            maxLines = 1,
        )
    }
}

/** Una columna de la fila de abajo: la etiqueta y, 4 por debajo, la cifra con su unidad o «—». */
@Composable
private fun RowScope.CardValueColumn(
    label: Int,
    value: CompetitorCardValue?,
    highlighted: Boolean,
) {
    val colors = HbTheme.colors
    Column(Modifier.weight(1f)) {
        HbText(stringResource(label), HbTheme.type.labelS, color = colors.contentTertiary, maxLines = 1)
        Spacer(Modifier.height(HbSpacing.xs2))
        val numberColor = when {
            highlighted -> colors.contentBrand
            value == null -> colors.contentDisabled
            else -> colors.contentPrimary
        }
        Row(verticalAlignment = Alignment.Bottom) {
            HbText(
                value?.number ?: stringResource(R.string.auth_profile_card_empty),
                HbTheme.type.figureL,
                modifier = Modifier.alignByBaseline(),
                color = numberColor,
                maxLines = 1,
                softWrap = false,
            )
            val unit = value?.unit
            if (unit != null) {
                Spacer(Modifier.width(HbSpacing.xs2))
                HbText(
                    unit,
                    HbTheme.type.labelM,
                    modifier = Modifier.alignByBaseline(),
                    color = colors.contentTertiary,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

/** El avatar de la tarjeta: aro de marca, separación, círculo con la foto, «?» o las iniciales, e insignia «+». */
@Composable
private fun CompetitorAvatar(username: String, photo: String?, addPhotoBadge: Boolean) {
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
                .clip(CircleShape)
                .background(colors.bgMuted),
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
            if (photo != null) {
                // La foto ya está preparada en local (cuadrada): tapa las iniciales en cuanto se lee.
                AsyncImage(
                    model = photo,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize(),
                )
            }
        }
        if (addPhotoBadge && photo == null) {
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

// Medidas de la tarjeta en Login/Flujo 06 (x1030, x2050, x4090 y x6130), sin ficha del DS.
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

/** Versión compacta (LOG-06.8, x4090): 9 + avatar 104 + 25 = 138. */
private val COMPACT_TOP = 9.dp
private val COMPACT_BOTTOM = 25.dp

/** La insignia queda sobre el aro, a 45° (centro a 34 del centro del avatar en x e y). */
private val BADGE_INSET = 4.dp

@Preview(name = "Claro", widthDp = 390)
@Preview(name = "Oscuro", widthDp = 390, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun CompetitorCardPreview() {
    HbTheme {
        Column(Modifier.background(HbTheme.colors.bgCanvas).padding(HbSpacing.md)) {
            CompetitorCard(CompetitorCardContent(username = ""))
            Spacer(Modifier.height(HbSpacing.md))
            CompetitorCard(
                CompetitorCardContent(
                    username = "marcos_82",
                    countryCode = "FR",
                    gender = stringResource(R.string.common_male),
                    weight = CompetitorCardValue("75", "kg"),
                    height = CompetitorCardValue("1,83", stringResource(R.string.auth_profile_card_meters)),
                    age = CompetitorCardValue("30", pluralStringResource(R.plurals.auth_profile_card_years, 30)),
                    highlight = CompetitorCardField.Weight,
                ),
            )
            Spacer(Modifier.height(HbSpacing.md))
            CompetitorCard(CompetitorCardContent(username = "marcos_82", countryCode = "FR", compact = true))
        }
    }
}
