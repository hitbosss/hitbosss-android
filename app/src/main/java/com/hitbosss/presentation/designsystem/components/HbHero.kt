package com.hitbosss.presentation.designsystem.components

import android.content.res.Configuration
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.hitbosss.R
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.designsystem.theme.HbBorder
import com.hitbosss.presentation.designsystem.theme.HbPalette
import com.hitbosss.presentation.designsystem.theme.HbRadius
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme

/**
 * Cabecera de un ejercicio (ds-content.md 7.05), la de Ranking: va dentro del `HorizontalPager` de la pantalla, que
 * es quien cambia de ejercicio. 200 de alto a todo el ancho, sin radio, siempre en modo oscuro (B9: `HbTheme(darkTheme
 * = true)`).
 *
 * - **Foto** (opcional): a sangre con `Crop` y los dos degradados negros de la ficha encima (horizontal 78 % → 35 % al
 *   55 % del ancho → 5 %; vertical 0 % hasta el 60 % del alto → 60 %). Sin foto, solo el fondo `bg/canvas` (#111111).
 * - **Texto** a 16 del borde: overline (Label/S, `content/secondary`), título (Display/L, columna de 183 a la
 *   izquierda, hasta 2 líneas con «…»: P8, F15.36) y
 *   subtítulo (Label/L, `content/primary`), sin huecos. Un nodo de encabezado para TalkBack.
 * - **Pie** a 16 de los bordes: indicador de página (si [pageCount] > 0; se anuncia «i de n») y «Ver todos» a la
 *   derecha. El botón es el Glass de iOS sin desenfoque (B10): `bg/surface` al 20 % con borde de 1 `border/default`
 *   por dentro, texto Label/M/Bold y chevron de 16; ripple y anillo de foco. Mide 36 y se toca en 48 (Compose amplía
 *   la zona táctil sin cambiar el dibujo).
 *
 * @param photo `painterResource(...)` de la foto local del ejercicio; `null` = Foto no.
 * @param pageCount pasos del carrusel (1–13); 0 = sin indicador.
 * @param currentPage índice desde 0 del paso activo.
 * @param interactionSource del botón «Ver todos», para observar o simular pulsado y foco (capturas).
 */
@Composable
fun HbHero(
    overline: String,
    title: String,
    subtitle: String,
    onSeeAll: () -> Unit,
    modifier: Modifier = Modifier,
    photo: Painter? = null,
    pageCount: Int = 0,
    currentPage: Int = 0,
    interactionSource: MutableInteractionSource? = null,
) {
    HbTheme(darkTheme = true) {
        val colors = HbTheme.colors
        Box(
            modifier
                .fillMaxWidth()
                .height(HERO_HEIGHT)
                .background(colors.bgCanvas),
        ) {
            if (photo != null) {
                Image(photo, contentDescription = null, modifier = Modifier.matchParentSize(), contentScale = ContentScale.Crop)
                Box(Modifier.matchParentSize().background(HorizontalScrim))
                Box(Modifier.matchParentSize().background(VerticalScrim))
            }
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(start = HbSpacing.md, top = HbSpacing.md, end = HbSpacing.md)
                    .clearAndSetSemantics {
                        heading()
                        contentDescription = "$overline, $title, $subtitle"
                    },
            ) {
                HbText(overline, HbTheme.type.labelSSemiBold, color = colors.contentSecondary, maxLines = 1)
                val titleStyle = HbTheme.type.displayL
                HbText(
                    title,
                    titleStyle,
                    modifier = Modifier.widthIn(max = titleColumnWidth(titleStyle.style.fontSize)),
                    color = colors.contentPrimary,
                    maxLines = TITLE_MAX_LINES,
                    overflow = TextOverflow.Ellipsis,
                )
                HbText(subtitle, HbTheme.type.labelLSemiBold, color = colors.contentPrimary, maxLines = 1)
            }
            Row(
                Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(HbSpacing.md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (pageCount > 0) {
                    val position = stringResource(R.string.ds_page_position, currentPage + 1, pageCount)
                    HbPageIndicator(
                        pageCount = pageCount,
                        currentPage = currentPage,
                        onMedia = true,
                        modifier = Modifier.semantics { contentDescription = position },
                    )
                }
                Spacer(Modifier.weight(1f))
                SeeAllButton(onSeeAll, interactionSource)
            }
        }
    }
}

/**
 * Ancho máximo del título: [TITLE_COLUMN_WIDTH] crecido en la misma proporción que la letra del título con el tamaño
 * de letra del sistema (escalado no lineal de Android 14), para que parta por el mismo sitio que en el Figma; si no
 * cabe, el ancho disponible.
 */
@Composable
private fun titleColumnWidth(fontSize: TextUnit): Dp {
    val density = LocalDensity.current
    val growth = with(density) { fontSize.toPx() / fontSize.value.dp.toPx() }
    return TITLE_COLUMN_WIDTH * growth
}

/** «Ver todos»: píldora de 36 (padding 16, texto, 8, chevron 16, 16), relleno translúcido sin desenfoque (B10). */
@Composable
private fun SeeAllButton(onClick: () -> Unit, interactionSource: MutableInteractionSource?) {
    val colors = HbTheme.colors
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    val shape = HbRadius.full
    Row(
        Modifier
            .hbFocusRing(focused, shape)
            .clip(shape)
            .background(colors.bgSurface.copy(alpha = GLASS_FILL_ALPHA))
            .border(HbBorder.thin, colors.borderDefault, shape)
            .clickable(
                interactionSource = source,
                indication = hbRipple(colors.contentPrimary),
                role = Role.Button,
                onClick = onClick,
            )
            .height(BUTTON_HEIGHT)
            .padding(horizontal = HbSpacing.md),
        horizontalArrangement = Arrangement.spacedBy(HbSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HbText(stringResource(R.string.ds_hero_see_all), HbTheme.type.labelMBold, color = colors.contentPrimary, maxLines = 1)
        Icon(
            painter = painterResource(HbIcons.ChevronForward),
            contentDescription = null,
            modifier = Modifier.size(CHEVRON_SIZE),
            tint = colors.contentPrimary,
        )
    }
}

/**
 * Degradados de la ficha (medidos en el PDF: funciones de opacidad del negro puro, [HbPalette.ScrimBlack]). Horizontal de izquierda a derecha y vertical de arriba abajo, sobre todo el Hero.
 */
private val HeroScrimColor = HbPalette.ScrimBlack
private val HorizontalScrim = Brush.horizontalGradient(
    0f to HeroScrimColor.copy(alpha = 0.78f),
    0.55f to HeroScrimColor.copy(alpha = 0.35f),
    1f to HeroScrimColor.copy(alpha = 0.05f),
)
private val VerticalScrim = Brush.verticalGradient(
    0f to Color.Transparent,
    0.6f to Color.Transparent,
    1f to HeroScrimColor.copy(alpha = 0.6f),
)

/** Medidas de la ficha: alto del Hero, título en 2 líneas como mucho (P8), botón de 36, chevron de 16 y relleno al 20 %. */
private val HERO_HEIGHT = 200.dp
private const val TITLE_MAX_LINES = 2

/**
 * Columna del título (fig dump «Hero · Los 12 ejercicios», página Ranking): el bloque de texto es un marco de ancho
 * fijo pegado a la izquierda, de 149 a 183 según el ejercicio; 183 es el de «Peso Muerto», el título más largo que el
 * Figma deja en una línea («Peso Muerto / Sumo» y «Press / de Banca» parten en dos). Así el texto no se monta sobre el
 * atleta de la foto.
 */
private val TITLE_COLUMN_WIDTH = 183.dp
private val BUTTON_HEIGHT = 36.dp
private val CHEVRON_SIZE = 16.dp
private const val GLASS_FILL_ALPHA = 0.2f

@Preview(name = "Claro", widthDp = 390)
@Preview(name = "Oscuro", widthDp = 390, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HbHeroPreview() {
    HbTheme {
        Column(
            Modifier.background(HbTheme.colors.bgCanvas),
            verticalArrangement = Arrangement.spacedBy(HbSpacing.md),
        ) {
            val squat = stringResource(R.string.exercise_squat)
            val powerHit = stringResource(R.string.ds_discipline_powerhit)
            HbHero(powerHit, squat, "1.412", onSeeAll = {}, pageCount = 9, currentPage = 1)
            HbHero(powerHit, stringResource(R.string.exercise_deadlift_sumo), "1.248", onSeeAll = {})
        }
    }
}
