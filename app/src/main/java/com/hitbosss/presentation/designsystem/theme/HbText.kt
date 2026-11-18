package com.hitbosss.presentation.designsystem.theme

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.AlignmentLine
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.LastBaseline
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.toUpperCase
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.constrainHeight
import com.hitbosss.R
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

/**
 * Texto del DS: aplica el [HbTextStyle] y, si es `allCaps`, las mayúsculas con el idioma de los recursos. Ocupa
 * `lineHeight × líneas`, como la caja de texto del Figma, también cuando la fuente es más alta que la línea (ver
 * [hbLineBox]).
 *
 * El alto que le dé el padre (`height`, `weight`, `fillMaxHeight`, una caja fija) no recorta ni elide el texto: si es
 * mayor, el texto queda arriba con la misma línea base; si es menor, el texto sobresale. Para cortar, `maxLines` (con
 * `overflow = TextOverflow.Ellipsis` si hace falta).
 */
@Composable
fun HbText(
    text: String,
    style: HbTextStyle,
    modifier: Modifier = Modifier,
    color: Color = HbTheme.colors.contentPrimary,
    textAlign: TextAlign? = null,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
    onTextLayout: ((TextLayoutResult) -> Unit)? = null,
) {
    Text(
        text = if (style.allCaps) text.uppercase(hbResourceLocale()) else text,
        modifier = modifier.hbLineBox(style.style.lineHeight, style.style.fontSize, minLines),
        color = color,
        textAlign = textAlign,
        overflow = overflow,
        softWrap = softWrap,
        maxLines = maxLines,
        minLines = minLines,
        onTextLayout = onTextLayout,
        style = style.style,
    )
}

/**
 * [HbText] con estilos o enlaces dentro del texto (`LinkAnnotation`: la nota legal de Acceso, LOG-01.2). Misma caja de
 * línea y mayúsculas que la versión de `String`; los enlaces se tocan y TalkBack los ofrece como enlaces.
 */
@Composable
fun HbText(
    text: AnnotatedString,
    style: HbTextStyle,
    modifier: Modifier = Modifier,
    color: Color = HbTheme.colors.contentPrimary,
    textAlign: TextAlign? = null,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
    onTextLayout: ((TextLayoutResult) -> Unit)? = null,
) {
    val locale = hbResourceLocale()
    Text(
        text = if (style.allCaps) text.toUpperCase(LocaleList(locale.toLanguageTag())) else text,
        modifier = modifier.hbLineBox(style.style.lineHeight, style.style.fontSize, minLines),
        color = color,
        textAlign = textAlign,
        overflow = overflow,
        softWrap = softWrap,
        maxLines = maxLines,
        minLines = minLines,
        onTextLayout = onTextLayout ?: {},
        style = style.style,
    )
}

/**
 * Idioma con el que se resolvieron los recursos (es/en): el de las mayúsculas de [HbText] y el de los formatos de
 * cifras (`core/format`). No es `Locale.getDefault()` ni `locales[0]` del sistema: con el sistema en un idioma sin
 * traducción (fr, tr…) los textos salen en español y el formato y las mayúsculas tienen que ser los del español.
 */
@Composable
@ReadOnlyComposable
fun hbResourceLocale(): Locale = Locale.forLanguageTag(stringResource(R.string.ds_language_tag))

/**
 * Caja de texto del Figma: alto = `lineHeight × líneas`, con el texto centrado en ella y sin recortar lo que sobresale.
 *
 * Compose 1.7 (BOM actual) no deja una línea por debajo de la altura natural de la fuente: con `Trim.None` vuelve a
 * sumar arriba y abajo lo que el interlineado le quita. Saira Condensed mide 1,574 em (ascent 1,135 + descent
 * 0,439), así que todos sus estilos saldrían más altos que en el Figma (Display/XL: 75,6 dp en vez de 48).
 */
private fun Modifier.hbLineBox(lineHeight: TextUnit, fontSize: TextUnit, minLines: Int): Modifier =
    if (lineHeight.isSp && fontSize.isSp) this then HbLineBoxElement(lineHeight, fontSize, minLines) else this

// Clase normal y no `data class`: el `copy()` generado de un ModifierNodeElement tumba lint (NPE en
// ModifierDeclarationDetector).
private class HbLineBoxElement(val lineHeight: TextUnit, val fontSize: TextUnit, val minLines: Int) :
    ModifierNodeElement<HbLineBoxNode>() {
    override fun equals(other: Any?) = other is HbLineBoxElement && other.lineHeight == lineHeight &&
        other.fontSize == fontSize && other.minLines == minLines

    override fun hashCode() = (lineHeight.hashCode() * 31 + fontSize.hashCode()) * 31 + minLines

    override fun create() = HbLineBoxNode(lineHeight, fontSize, minLines)

    override fun update(node: HbLineBoxNode) {
        node.lineHeight = lineHeight
        node.fontSize = fontSize
        node.minLines = minLines
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "hbLineBox"
        properties["lineHeight"] = lineHeight
        properties["fontSize"] = fontSize
        properties["minLines"] = minLines
    }
}

/**
 * - Mide el texto sin límite de alto (así el alto del padre no lo recorta ni cambia dónde cae la línea base) y lo
 *   coloca subido la mitad del sobrante (Compose lo añade por igual arriba y abajo; ±1 px).
 * - Informa `lineHeight × líneas` ajustado a las restricciones: en una caja más alta el texto queda arriba con la misma
 *   línea base que suelto.
 * - Las alturas intrínsecas también son `lineHeight × líneas` (filas con `IntrinsicSize`).
 */
private class HbLineBoxNode(
    var lineHeight: TextUnit,
    var fontSize: TextUnit,
    var minLines: Int,
) : Modifier.Node(), LayoutModifierNode {

    override fun MeasureScope.measure(measurable: Measurable, constraints: Constraints): MeasureResult {
        val placeable = measurable.measure(constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity))
        val linePx = linePx()
        val first = placeable[FirstBaseline]
        val last = placeable[LastBaseline]
        // Las líneas interiores sí van a `lineHeight`: el número de líneas sale de la distancia entre líneas base.
        val lines = if (first == AlignmentLine.Unspecified || last == AlignmentLine.Unspecified) {
            linesFromHeight(placeable.height, linePx)
        } else {
            maxOf(((last - first) / linePx.toFloat()).roundToInt() + 1, minLines)
        }
        val box = lines * linePx
        return layout(placeable.width, constraints.constrainHeight(box)) {
            placeable.place(0, -(placeable.height - box) / 2)
        }
    }

    override fun IntrinsicMeasureScope.minIntrinsicHeight(measurable: IntrinsicMeasurable, width: Int): Int =
        lineBoxHeight(measurable.minIntrinsicHeight(width))

    override fun IntrinsicMeasureScope.maxIntrinsicHeight(measurable: IntrinsicMeasurable, width: Int): Int =
        lineBoxHeight(measurable.maxIntrinsicHeight(width))

    override fun IntrinsicMeasureScope.minIntrinsicWidth(measurable: IntrinsicMeasurable, height: Int): Int =
        measurable.minIntrinsicWidth(height)

    override fun IntrinsicMeasureScope.maxIntrinsicWidth(measurable: IntrinsicMeasurable, height: Int): Int =
        measurable.maxIntrinsicWidth(height)

    private fun Density.lineBoxHeight(naturalHeight: Int): Int {
        val linePx = linePx()
        return linesFromHeight(naturalHeight, linePx) * linePx
    }

    /**
     * Distancia entre líneas en px, la misma que usa Compose (ui-text 1.7.6, `resolveLineHeightInPx` y
     * `LineHeightStyleSpan`). Con la letra del sistema por encima de 1,05 (umbral de ui-text,
     * `isNonLinearFontScalingActive`; el escalado no lineal de ui-unit empieza ya en 1,03) la línea se saca de la
     * proporción `lineHeight / fontSize` sobre el tamaño ya escalado (no del sp de la línea pasado por el
     * conversor); cada línea mide el techo de ese valor.
     */
    private fun Density.linePx(): Int {
        val px = if (fontScale > NON_LINEAR_FONT_SCALE) {
            val fontPx = fontSize.toPx()
            lineHeight.value / fontPx.toSp().value * fontPx
        } else {
            lineHeight.toPx()
        }
        return ceil(px).toInt()
    }

    /**
     * Sin líneas base (alturas intrínsecas): alto natural = (n − 1) × línea + alto de la fuente si la fuente es más
     * alta que la línea, y n × línea si no. Mientras la fuente mida menos de dos líneas (en el DS, como mucho
     * 1,574 em con líneas de al menos 1 em) n = suelo(alto / línea), con 1 px de margen por el redondeo.
     */
    private fun linesFromHeight(height: Int, linePx: Int): Int =
        maxOf(floor((height + 1) / linePx.toFloat()).toInt(), minLines, 1)

    private companion object {
        // Umbral de ui-text 1.7 (`isNonLinearFontScalingActive`): por encima, línea = `lineHeight/fontSize`.
        const val NON_LINEAR_FONT_SCALE = 1.05f
    }
}
