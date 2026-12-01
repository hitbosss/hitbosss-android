package com.hitbosss.presentation.designsystem.components

import android.content.res.Configuration
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.platform.debugInspectorInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.hitbosss.R
import com.hitbosss.presentation.designsystem.theme.HbBorder
import com.hitbosss.presentation.designsystem.theme.HbPalette
import com.hitbosss.presentation.designsystem.theme.HbRadius
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbTheme
import kotlin.math.acos
import kotlin.math.hypot
import kotlin.math.tan

/** Tipo del Skeleton (ficha 9.06, eje Type): Fila ranking, Hero, Tarjeta y Texto. */
enum class HbSkeletonType { RankingRow, Hero, Card, Text }

/**
 * Estado de carga del DS (ds-navigation-feedback.md, Skeleton): bloques en `bg/muted` que imitan el contenido y un
 * brillo ([hbShimmer]) que los recorre de izquierda a derecha en bucle. Para errores y vacíos, [HbEmptyState]; para
 * cargas sin forma conocida, [HbSpinner].
 *
 * Ocupa todo el ancho que le dé el padre (358 en el DS; el Hero, a sangre, 390) y el alto de su tipo: Fila ranking 64
 * (con su divisor), Hero 200, Tarjeta 198, Texto 60. Las medidas internas son las de la ficha.
 *
 * TalkBack lee un solo «Cargando» por Skeleton y nada de los bloques. Varios seguidos (una lista cargando) se leen una
 * vez si quien los pone los mete en un contenedor con `Modifier.clearAndSetSemantics { contentDescription = … }`.
 *
 * @param modifier va al nodo con la semántica (el contenedor).
 */
@Composable
fun HbSkeleton(type: HbSkeletonType, modifier: Modifier = Modifier) {
    val label = stringResource(R.string.ds_loading)
    val container = modifier
        .clearAndSetSemantics { contentDescription = label }
        .fillMaxWidth()
    when (type) {
        HbSkeletonType.RankingRow -> RankingRowSkeleton(container)
        HbSkeletonType.Hero -> HeroSkeleton(container)
        HbSkeletonType.Card -> CardSkeleton(container)
        HbSkeletonType.Text -> TextSkeleton(container)
    }
}

/**
 * Bloque del Skeleton: forma en `bg/muted` (radio 4 salvo que se pida otra) para montar el esqueleto de algo que no
 * cubre [HbSkeletonType]. El brillo se pone una vez en el contenedor con [hbShimmer], no en cada bloque.
 */
@Composable
fun HbSkeletonBlock(
    width: Dp,
    height: Dp,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(HbRadius.xs2),
) {
    SkeletonBlock(modifier.size(width, height), shape, HbTheme.colors.bgMuted)
}

/**
 * Brillo del Skeleton: banda de 120 dp con degradado horizontal blanco 0 % → 35 % → 0 % que cruza el elemento de
 * izquierda a derecha en 1,2 s, en bucle y lineal (la ficha no da duración: propuesta de la spec). En oscuro el centro
 * baja al 10 % (F15.41): la ficha lo deja igual, pero el 35 % sobre `bg/muted` #4D4D4D deslumbra (queda en «Para
 * diseño»).
 * Solo ilumina lo que el elemento pinta (bloques y fondo), no los huecos transparentes ni lo que haya debajo.
 *
 * «Quitar animaciones» (la ficha pide «los bloques sin brillo»): con la escala a 0 la transición infinita de Compose
 * salta al final del barrido, con la banda ya fuera por la derecha, y espera sin pedir frames; antes del primer frame
 * está fuera por la izquierda. No se ve en ningún momento (tests en `HbStatesTest`).
 *
 * @param enabled `false` = sin brillo (bloques quietos).
 */
fun Modifier.hbShimmer(enabled: Boolean = true): Modifier = if (!enabled) {
    this
} else {
    composed(inspectorInfo = debugInspectorInfo { name = "hbShimmer" }) {
        val travel = rememberInfiniteTransition(label = "hbShimmer").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(SHIMMER_DURATION_MS, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "hbShimmerTravel",
        )
        val layerPaint = remember { Paint() }
        val color = if (HbTheme.colors.isDark) SHIMMER_COLOR_DARK else SHIMMER_COLOR
        drawWithShimmer(layerPaint, color) { travel.value }
    }
}

/**
 * Pinta el contenido y encima la banda en la posición [travel] (0 = fuera por la izquierda, 1 = fuera por la derecha).
 * El contenido va en una capa propia (`saveLayer`) para que la banda, con `SrcAtop`, solo ilumine lo que pinta el
 * elemento. Es una capa explícita y no `CompositingStrategy.Offscreen`, que Compose ignora al pintar sin aceleración.
 */
private fun Modifier.drawWithShimmer(layerPaint: Paint, color: Color, travel: () -> Float): Modifier = drawWithContent {
    val bounds = Rect(Offset.Zero, size)
    drawIntoCanvas { it.saveLayer(bounds, layerPaint) }
    drawContent()
    val band = SHIMMER_BAND.toPx()
    val left = -band + travel() * (size.width + band)
    drawRect(
        brush = Brush.horizontalGradient(
            0f to Color.Transparent,
            0.5f to color,
            1f to Color.Transparent,
            startX = left,
            endX = left + band,
        ),
        topLeft = Offset(left, 0f),
        size = Size(band, size.height),
        blendMode = BlendMode.SrcAtop,
    )
    drawIntoCanvas { it.restore() }
}

@Composable
private fun SkeletonBlock(modifier: Modifier, shape: Shape, color: Color) {
    Box(modifier.background(color, shape))
}

/** Fila ranking (358 × 64): puesto 16 × 14 a 16, avatar 40 a 44, dos líneas a 96 y dos bloques a 16 del final. */
@Composable
private fun RankingRowSkeleton(modifier: Modifier) {
    val colors = HbTheme.colors
    Column(modifier.hbShimmer().background(colors.bgSurface)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(ROW_HEIGHT - HbBorder.thin)
                .padding(horizontal = HbSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HbSkeletonBlock(16.dp, 14.dp)
            Spacer(Modifier.width(HbSpacing.sm))
            SkeletonBlock(Modifier.size(40.dp), CircleShape, colors.bgMuted)
            Spacer(Modifier.width(HbSpacing.sm))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(HbSpacing.xs)) {
                HbSkeletonBlock(112.dp, 12.dp)
                HbSkeletonBlock(80.dp, 10.dp)
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(HbSpacing.xs)) {
                HbSkeletonBlock(56.dp, 16.dp)
                HbSkeletonBlock(40.dp, 10.dp)
            }
        }
        Box(Modifier.fillMaxWidth().height(HbBorder.thin).background(colors.borderDefault))
    }
}

/**
 * Hero (390 × 200, a sangre): fondo `bg/muted` con tres huecos en `bg/surface` (`bg/canvas` en claro, que es el mismo
 * blanco): 64 × 10, el bloque inclinado del título (200 × 36) y 120 × 12.
 */
@Composable
private fun HeroSkeleton(modifier: Modifier) {
    val colors = HbTheme.colors
    Column(
        modifier = modifier
            .hbShimmer()
            .background(colors.bgMuted)
            .height(HERO_HEIGHT)
            .padding(HbSpacing.md),
        verticalArrangement = Arrangement.spacedBy(HbSpacing.sm),
    ) {
        SkeletonBlock(Modifier.size(64.dp, 10.dp), RoundedCornerShape(HbRadius.xs2), colors.bgSurface)
        SkeletonBlock(Modifier.size(200.dp, 36.dp), SlantShape, colors.bgSurface)
        SkeletonBlock(Modifier.size(120.dp, 12.dp), RoundedCornerShape(HbRadius.xs2), colors.bgSurface)
    }
}

/**
 * Tarjeta (358 × 198, `bg/surface`, borde 1 `border/default`, radio 12): 80 × 10, rectángulo de todo el ancho × 96
 * (radio 8), 200 × 12 y 140 × 10, con 12 entre ellos. El Figma pone el borde por fuera (caja visible de 360 × 200);
 * aquí va por dentro y el contenido a 17 del borde exterior, en la misma posición que en el Figma.
 */
@Composable
private fun CardSkeleton(modifier: Modifier) {
    val colors = HbTheme.colors
    val shape = RoundedCornerShape(HbRadius.sm)
    Column(
        modifier = modifier
            .hbShimmer()
            .background(colors.bgSurface, shape)
            .border(HbBorder.thin, colors.borderDefault, shape)
            .padding(HbBorder.thin + HbSpacing.md),
        verticalArrangement = Arrangement.spacedBy(HbSpacing.sm),
    ) {
        HbSkeletonBlock(80.dp, 10.dp)
        SkeletonBlock(Modifier.fillMaxWidth().height(96.dp), RoundedCornerShape(HbRadius.xs), colors.bgMuted)
        HbSkeletonBlock(200.dp, 12.dp)
        HbSkeletonBlock(140.dp, 10.dp)
    }
}

/** Texto: tres líneas de 12 con 12 entre ellas, al 100 %, 320/358 y 220/358 del ancho. */
@Composable
private fun TextSkeleton(modifier: Modifier) {
    val muted = HbTheme.colors.bgMuted
    val shape = RoundedCornerShape(HbRadius.xs2)
    Column(modifier.hbShimmer(), verticalArrangement = Arrangement.spacedBy(HbSpacing.sm)) {
        TEXT_LINE_FRACTIONS.forEach { fraction ->
            SkeletonBlock(Modifier.fillMaxWidth(fraction).height(TEXT_LINE_HEIGHT), shape, muted)
        }
    }
}

/**
 * Paralelogramo del título del Hero, medido en la ficha: lados horizontales de 192, inclinado 8 en sus 36 de alto
 * (arriba se desplaza a la derecha) y esquinas de radio 4.
 */
private object SlantShape : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val skew = SLANT_SKEW.value * density.density
        val radius = HbRadius.xs2.value * density.density
        val corners = listOf(
            Offset(skew, 0f),
            Offset(size.width, 0f),
            Offset(size.width - skew, size.height),
            Offset(0f, size.height),
        )
        return Outline.Generic(roundedPolygon(corners, radius))
    }
}

/** Polígono convexo con las esquinas redondeadas (cada esquina, tangente a sus dos lados a [radius]). */
private fun roundedPolygon(corners: List<Offset>, radius: Float): Path = Path().apply {
    corners.indices.forEach { i ->
        val prev = corners[(i + corners.size - 1) % corners.size]
        val corner = corners[i]
        val next = corners[(i + 1) % corners.size]
        val toPrev = (prev - corner).let { it / hypot(it.x, it.y) }
        val toNext = (next - corner).let { it / hypot(it.x, it.y) }
        // Distancia de la esquina al punto de tangencia: r / tan(θ/2), con θ el ángulo interior.
        val cos = (toPrev.x * toNext.x + toPrev.y * toNext.y).coerceIn(-1f, 1f)
        val halfAngle = acos(cos) / 2
        val cut = radius / tan(halfAngle)
        val start = corner + toPrev * cut
        val end = corner + toNext * cut
        if (i == 0) moveTo(start.x, start.y) else lineTo(start.x, start.y)
        quadraticTo(corner.x, corner.y, end.x, end.y)
    }
    close()
}

/** Alto de la Fila ranking, divisor incluido. */
private val ROW_HEIGHT = 64.dp
private val HERO_HEIGHT = 200.dp
private val TEXT_LINE_HEIGHT = 12.dp
private val TEXT_LINE_FRACTIONS = listOf(1f, 320f / 358f, 220f / 358f)

/** Desplazamiento horizontal del paralelogramo del Hero entre arriba y abajo. */
private val SLANT_SKEW = 8.dp

private val SHIMMER_BAND = 120.dp
private const val SHIMMER_DURATION_MS = 1200
private val SHIMMER_COLOR = HbPalette.White.copy(alpha = 0.35f)
private val SHIMMER_COLOR_DARK = HbPalette.White.copy(alpha = 0.10f)

@Preview(name = "Claro", widthDp = 390)
@Preview(name = "Oscuro", widthDp = 390, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HbSkeletonPreview() {
    HbTheme {
        Column(
            Modifier.background(HbTheme.colors.bgCanvas).padding(vertical = HbSpacing.md),
            verticalArrangement = Arrangement.spacedBy(HbSpacing.md),
        ) {
            HbSkeleton(HbSkeletonType.RankingRow, Modifier.padding(horizontal = HbSpacing.md))
            HbSkeleton(HbSkeletonType.Hero)
            HbSkeleton(HbSkeletonType.Card, Modifier.padding(horizontal = HbSpacing.md))
            HbSkeleton(HbSkeletonType.Text, Modifier.padding(horizontal = HbSpacing.md))
        }
    }
}
