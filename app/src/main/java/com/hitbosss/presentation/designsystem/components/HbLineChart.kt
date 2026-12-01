package com.hitbosss.presentation.designsystem.components

import android.content.res.Configuration
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.hitbosss.core.format.formatWeightValue
import com.hitbosss.presentation.designsystem.theme.HbBorder
import com.hitbosss.presentation.designsystem.theme.HbColors
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.hbResourceLocale
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import java.math.BigDecimal
import java.util.Locale

/**
 * Color de la serie de una gráfica (B52: el de la tarjeta de evolución M4 de cada métrica, en todas las pantallas).
 * Línea y marcadores en el color; área al 12 % y halo del punto resaltado al 16 % del mismo color.
 */
enum class HbChartColor {
    /** Peso: azul (`content/info`). */
    Weight,

    /** Grasa: ocre (`content/warning`). */
    Fat,

    /** Músculo: rojo de marca (`content/brand`). */
    Muscle,

    /** Fuerza: rojo de marca (`content/brand`, metrics-strength.md «Gráfica de fuerza»). */
    Strength,
    ;

    fun line(colors: HbColors): Color = when (this) {
        Weight -> colors.contentInfo
        Fat -> colors.contentWarning
        Muscle, Strength -> colors.contentBrand
    }
}

/** Marcador de un punto: registro = anillo; Hit = rombo relleno con anillo del fondo (metrics-strength.md). */
enum class HbChartMarker { Record, Hit }

/**
 * Punto de la serie. [x] es la fracción (0–1) del ancho de datos: 0 cae bajo la primera etiqueta del eje X y 1 bajo la
 * última (en Semana, el día `d` de 0 a 6 es `d / 6f`). [value] en las unidades del eje Y.
 */
@Immutable
data class HbChartPoint(val x: Float, val value: Double, val marker: HbChartMarker = HbChartMarker.Record)

/**
 * Escala del eje Y: [tickCount] marcas desde [min] cada [step]. Regla (metrics-physical.md M4): marcas con paso
 * «redondo» que contengan los datos y el objetivo. El paso es el más fino de [STEPS] que cabe (1 · 2 · 5 × 10ⁿ desde
 * 0,1: 0,1 · 0,2 · 0,5 · 1 · 2 · 5 · 10 · 20 · 50…); con él, los datos quedan lo más centrados posible. El eje 60–80
 * del Figma es mock (M4): con esta serie una semana de peso 70,6–75 sale 68–76 de 2 en 2. Si todos los valores
 * son iguales (no hay variación), el paso empieza en 1.
 */
@Immutable
data class HbChartScale(val min: Double, val step: Double, val tickCount: Int) {
    val max: Double get() = tick(tickCount - 1)

    /** Valores de las marcas, de abajo arriba (en decimal exacto: 18,2 + 0,1 = 18,3, no 18,299…). */
    val ticks: List<Double> get() = List(tickCount) { tick(it) }

    private fun tick(i: Int): Double =
        BigDecimal.valueOf(min).add(BigDecimal.valueOf(step).multiply(BigDecimal.valueOf(i.toLong()))).toDouble()

    /** Altura de [value] en la escala: 0 en la marca de abajo, 1 en la de arriba. */
    fun fraction(value: Double): Float = ((value - min) / (max - min)).toFloat()

    companion object {
        /** Marcas por defecto (metrics-physical.md M4: 5). */
        const val DEFAULT_TICKS = 5

        private const val MAX_EXPONENT = 15
        private const val EPSILON = 1e-9

        /** Pasos posibles, de menor a mayor. */
        private val STEPS: List<BigDecimal> = (-1..MAX_EXPONENT).flatMap { e ->
            listOf(1L, 2L, 5L).map { BigDecimal.valueOf(it).scaleByPowerOfTen(e) }
        }

        /**
         * Escala para [values] y el objetivo [goal]; `null` si no hay nada que pintar. El centro de los datos es el de
         * los puntos (el objetivo solo tiene que caber). Si todo es ≥ 0, el eje no baja de 0.
         */
        fun of(values: List<Double>, goal: Double?, tickCount: Int = DEFAULT_TICKS): HbChartScale? {
            require(tickCount >= 2) { "tickCount >= 2" }
            val all = values + listOfNotNull(goal)
            if (all.isEmpty()) return null
            val low = all.min()
            val high = all.max()
            val center = if (values.isEmpty()) goal!! else (values.min() + values.max()) / 2
            val intervals = tickCount - 1
            val steps = if (high == low) STEPS.filter { it >= BigDecimal.ONE } else STEPS
            for (exact in steps) {
                val step = exact.toDouble()
                var first = ceil((high - intervals * step) / step - EPSILON).toLong()
                val last = floor(low / step + EPSILON).toLong()
                if (low >= 0) first = maxOf(first, 0L)
                if (first > last) continue
                val best = (first..last).minBy { abs((it + intervals / 2.0) * step - center) }
                val min = exact.multiply(BigDecimal.valueOf(best)).toDouble()
                return HbChartScale(min = min, step = step, tickCount = tickCount)
            }
            return null
        }

        /** Texto de una marca en el idioma de la app: «70», «18,2», «1.100» (es); enteros sin decimales (A19). */
        fun label(tick: Double, locale: Locale): String = formatWeightValue(tick, locale)
    }
}

/**
 * Gráfica de evolución del DS (metrics-physical.md M4 y MTF-10.2; metrics-strength.md «Gráfica de fuerza»): eje Y a
 * la izquierda con las marcas de [HbChartScale] y rejilla horizontal, etiquetas del eje X repartidas a lo ancho, área
 * bajo la línea del primer al último punto, línea de 2 que une los puntos en orden de `x`, marcadores (anillo o rombo)
 * y halo en el punto resaltado, y la línea de objetivo verde discontinua de lado a lado. Sin interacción (el Figma no
 * dibuja tocar un punto).
 *
 * El alto lo da el que llama: la rejilla ocupa el alto menos 42 (media etiqueta arriba, 12 de área bajo la última
 * línea, 6 de aire y la fila de etiquetas X). En el Figma: 174 en la tarjeta de Físico, 181 en la de Fuerza, 207 en el
 * detalle.
 *
 * @param points serie (registros y Hits); vacía → solo rejilla si hay objetivo, nada si tampoco.
 * @param xLabels etiquetas del eje X («L»…«D», «1» «5»…«30»), centradas en `x = i / (n − 1)` o en [xLabelPositions].
 * @param color color de la métrica (B52).
 * @param goal valor del objetivo activo; `null` → sin línea de objetivo.
 * @param highlightedIndex índice en [points] del punto con halo; por defecto, el último (el de mayor `x`).
 * @param tickCount marcas del eje Y (5 en Físico; Fuerza dibuja 4).
 * @param xLabelPositions dónde va cada etiqueta X (fracción 0–1, como `x` de los puntos) si no se reparten por igual: el
 *   mes pinta solo «1 5 10 15 20 25 30» (todas no caben) en el día que les toca.
 * @param contentDescription resumen para TalkBack («Peso de 72,6 a 71 kg…»): la gráfica es un solo nodo; `null` = la
 *   gráfica no se anuncia.
 */
@Composable
fun HbLineChart(
    points: List<HbChartPoint>,
    xLabels: List<String>,
    color: HbChartColor,
    modifier: Modifier = Modifier,
    goal: Double? = null,
    highlightedIndex: Int? = points.indices.maxByOrNull { points[it].x },
    tickCount: Int = HbChartScale.DEFAULT_TICKS,
    xLabelPositions: List<Float>? = null,
    contentDescription: String? = null,
) {
    require(xLabelPositions == null || xLabelPositions.size == xLabels.size) { "Una posición por etiqueta X" }
    val colors = HbTheme.colors
    val labelStyle = HbTheme.type.labelS.style.copy(color = colors.contentTertiary)
    val measurer = rememberTextMeasurer()
    val locale = hbResourceLocale()
    val scale = remember(points, goal, tickCount) { HbChartScale.of(points.map { it.value }, goal, tickCount) }
    val line = color.line(colors)

    val semantics = if (contentDescription != null) {
        Modifier.clearAndSetSemantics { this.contentDescription = contentDescription }
    } else {
        Modifier
    }
    Canvas(modifier.then(semantics)) {
        if (scale == null) return@Canvas
        val yLabels = scale.ticks.map { measurer.measure(HbChartScale.label(it, locale), labelStyle) }
        val gutter = maxOf(Y_GUTTER.toPx(), yLabels.maxOf { it.size.width } + Y_LABEL_GAP.toPx())
        val gridTop = TOP_INSET.toPx()
        val gridBottom = size.height - (BOTTOM_INSET + X_LABEL_GAP + X_LABEL_HEIGHT).toPx()
        val fillBottom = gridBottom + BOTTOM_INSET.toPx()
        val dataLeft = gutter + X_INSET.toPx()
        val dataRight = size.width - X_INSET.toPx()
        fun xOf(fraction: Float) = dataLeft + fraction * (dataRight - dataLeft)
        fun yOf(value: Double) = gridBottom - scale.fraction(value) * (gridBottom - gridTop)

        // Rejilla (la base al 100 %, las demás al 55 %) y etiquetas Y (centradas en su línea, a la izquierda).
        scale.ticks.forEachIndexed { i, tick ->
            val y = yOf(tick)
            val guide = if (i == 0) colors.borderDefault else colors.borderDefault.copy(alpha = GUIDE_ALPHA)
            drawLine(guide, Offset(gutter, y), Offset(size.width, y), strokeWidth = GRID.toPx())
            drawText(yLabels[i], topLeft = Offset(0f, y - yLabels[i].size.height / 2f))
        }

        // Etiquetas X, centradas bajo su posición.
        val labelTop = fillBottom + X_LABEL_GAP.toPx()
        xLabels.forEachIndexed { i, text ->
            val layout = measurer.measure(text, labelStyle)
            val fraction = xLabelPositions?.get(i) ?: if (xLabels.size == 1) 0.5f else i / (xLabels.size - 1f)
            drawText(layout, topLeft = Offset(xOf(fraction) - layout.size.width / 2f, labelTop))
        }

        val sorted = points.withIndex().sortedBy { it.value.x }
        val offsets = sorted.map { Offset(xOf(it.value.x), yOf(it.value.value)) }

        // Área bajo la línea, del primer al último punto.
        if (offsets.size > 1) {
            val area = Path().apply {
                moveTo(offsets.first().x, fillBottom)
                offsets.forEach { lineTo(it.x, it.y) }
                lineTo(offsets.last().x, fillBottom)
                close()
            }
            drawPath(area, line.copy(alpha = FILL_ALPHA))
        }

        // Halo del punto resaltado (bajo la línea y el marcador).
        val highlighted = sorted.indexOfFirst { it.index == highlightedIndex }
        if (highlighted >= 0) {
            drawCircle(line.copy(alpha = HALO_ALPHA), radius = HALO.toPx() / 2, center = offsets[highlighted])
        }

        goal?.let { target ->
            val y = yOf(target)
            drawLine(
                colors.contentSuccess, Offset(gutter, y), Offset(size.width, y),
                strokeWidth = GOAL_STROKE.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(GOAL_DASH.toPx(), GOAL_GAP.toPx())),
            )
        }

        if (offsets.size > 1) {
            val path = Path().apply {
                moveTo(offsets.first().x, offsets.first().y)
                offsets.drop(1).forEach { lineTo(it.x, it.y) }
            }
            drawPath(path, line, style = Stroke(LINE.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        }

        sorted.forEachIndexed { i, point ->
            drawMarker(point.value.marker, offsets[i], line, colors.bgSurface, large = i == highlighted)
        }
    }
}

/** Símbolo de una entrada de la leyenda. */
enum class HbChartGlyph { Record, Hit, Goal }

/** Entrada de la leyenda: símbolo y texto ya resuelto («Peso», «Registro», «Hit», «Objetivo»). */
@Immutable
data class HbChartLegendEntry(val glyph: HbChartGlyph, val label: String)

/**
 * Leyenda de [HbLineChart]: anillo / rombo del color de la métrica y tres guiones verdes del objetivo, cada uno con su
 * texto en Label S (mayúsculas por estilo) gris, separadas 16. Sin objetivo activo, sin la entrada «Objetivo» (M4).
 */
@Composable
fun HbChartLegend(entries: List<HbChartLegendEntry>, color: HbChartColor, modifier: Modifier = Modifier) {
    val colors = HbTheme.colors
    val line = color.line(colors)
    Row(
        modifier,
        horizontalArrangement = Arrangement.spacedBy(HbSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        entries.forEach { entry ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                when (entry.glyph) {
                    HbChartGlyph.Record -> Canvas(Modifier.size(MARKER)) {
                        drawMarker(HbChartMarker.Record, center, line, colors.bgSurface, large = false)
                    }
                    HbChartGlyph.Hit -> Canvas(Modifier.size(LEGEND_DIAMOND)) {
                        drawDiamond(center, size.width / 2, line)
                    }
                    HbChartGlyph.Goal -> Canvas(Modifier.width(LEGEND_DASHES).height(GOAL_STROKE)) {
                        val dash = (size.width - 2 * LEGEND_DASH_GAP.toPx()) / LEGEND_DASH_COUNT
                        repeat(LEGEND_DASH_COUNT) { i ->
                            val left = i * (dash + LEGEND_DASH_GAP.toPx())
                            drawRect(colors.contentSuccess, topLeft = Offset(left, 0f), size = size.copy(width = dash))
                        }
                    }
                }
                val gap = if (entry.glyph == HbChartGlyph.Goal) HbSpacing.xs2 else HbSpacing.xs
                HbText(
                    entry.label,
                    HbTheme.type.labelS,
                    color = colors.contentSecondary,
                    modifier = Modifier.padding(start = gap),
                    maxLines = 1,
                )
            }
        }
    }
}

private fun DrawScope.drawMarker(marker: HbChartMarker, center: Offset, color: Color, inner: Color, large: Boolean) {
    when (marker) {
        HbChartMarker.Record -> {
            val outer = (if (large) MARKER_LARGE else MARKER).toPx() / 2
            val stroke = MARKER_STROKE.toPx()
            drawCircle(inner, radius = outer, center = center)
            drawCircle(color, radius = outer - stroke / 2, center = center, style = Stroke(stroke))
        }
        HbChartMarker.Hit -> {
            // Rombo con anillo de 2 del fondo de la tarjeta (MTS-15.1/17.1: cuadrado de 11 girado, borde interior 2).
            val half = (if (large) MARKER_LARGE else DIAMOND).toPx() / 2
            drawDiamond(center, half + DIAMOND_RING.toPx() * SQRT2, inner)
            drawDiamond(center, half, color)
        }
    }
}

private fun DrawScope.drawDiamond(center: Offset, halfDiagonal: Float, color: Color) {
    val path = Path().apply {
        moveTo(center.x, center.y - halfDiagonal)
        lineTo(center.x + halfDiagonal, center.y)
        lineTo(center.x, center.y + halfDiagonal)
        lineTo(center.x - halfDiagonal, center.y)
        close()
    }
    drawPath(path, color)
}

// Medidas tomadas del Figma (Físico 07–10, Fuerza 17), en dp.
/** Ancho mínimo de la columna de etiquetas Y hasta el inicio de la rejilla. */
private val Y_GUTTER = 28.dp
private val Y_LABEL_GAP = HbSpacing.xs

/** Media etiqueta sobre la primera línea, para que su texto no se corte. */
private val TOP_INSET = HbSpacing.xs

/** El área baja 12 por debajo de la última línea de la rejilla. */
private val BOTTOM_INSET = HbSpacing.sm
private val X_LABEL_GAP = 6.dp
private val X_LABEL_HEIGHT = 16.dp

/** Margen entre el borde de la rejilla y el primer/último punto (y etiqueta X). */
private val X_INSET = HbSpacing.xs
private val GRID = HbBorder.thin
private val LINE = HbBorder.thick
private val GOAL_STROKE = HbBorder.thick
private val GOAL_DASH = 8.dp
private val GOAL_GAP = 6.dp
private val MARKER = 10.dp
private val MARKER_LARGE = 14.dp
private val MARKER_STROKE = 2.5.dp
private val DIAMOND = 10.dp

/** Anillo del rombo del Hit (medido en perpendicular al lado: suma 2·√2 a la semidiagonal). */
private val DIAMOND_RING = HbBorder.thick
private const val SQRT2 = 1.4142135f
private val HALO = 28.dp
private val LEGEND_DIAMOND = 11.dp
private val LEGEND_DASHES = 23.dp
private val LEGEND_DASH_GAP = HbSpacing.xs2
private const val LEGEND_DASH_COUNT = 3
private const val FILL_ALPHA = 0.12f
private const val HALO_ALPHA = 0.16f

/** Líneas guía intermedias (opacidad 0.55 del .fig); la base va entera. */
private const val GUIDE_ALPHA = 0.55f

/** Alto de la gráfica para un alto de rejilla dado (el Figma mide la rejilla: 132 en M4, 165 en el detalle). */
fun hbLineChartHeight(grid: Dp): Dp = grid + TOP_INSET + BOTTOM_INSET + X_LABEL_GAP + X_LABEL_HEIGHT

@Preview(name = "Claro", widthDp = 340)
@Preview(name = "Oscuro", widthDp = 340, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HbLineChartPreview() {
    HbTheme {
        Column(
            Modifier.background(HbTheme.colors.bgSurface).padding(HbSpacing.md),
            verticalArrangement = Arrangement.spacedBy(HbSpacing.md),
        ) {
            val days = (1..7).map { it.toString() }
            val weight = listOf(0 to 72.6, 1 to 70.6, 3 to 70.6, 4 to 71.0).map { (d, v) -> HbChartPoint(d / 6f, v) }
            HbChartColor.entries.forEach { color ->
                val points = if (color == HbChartColor.Strength) {
                    listOf(
                        HbChartPoint(0f, 120.0), HbChartPoint(1 / 6f, 118.0),
                        HbChartPoint(3 / 6f, 124.5, HbChartMarker.Hit), HbChartPoint(4 / 6f, 121.0),
                        HbChartPoint(1f, 125.0),
                    )
                } else {
                    weight
                }
                val goal = if (color == HbChartColor.Strength) 135.0 else 75.0
                val ticks = if (color == HbChartColor.Strength) 4 else HbChartScale.DEFAULT_TICKS
                HbLineChart(
                    points, days, color, Modifier.height(hbLineChartHeight(132.dp)), goal = goal, tickCount = ticks,
                )
            }
        }
    }
}
