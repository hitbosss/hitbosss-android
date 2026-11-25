package com.hitbosss.presentation.designsystem.components

import android.content.res.Configuration
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.hitbosss.R
import com.hitbosss.presentation.designsystem.theme.HbBorder
import com.hitbosss.presentation.designsystem.theme.HbElevation
import com.hitbosss.presentation.designsystem.theme.HbRadius
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTextStyle
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.hbElevation

/**
 * Unidad de la ficha (variante «Unidad» del Figma: KG y HP). [LBS] es la de peso en el sistema imperial (A19: la
 * unidad es la del usuario; el Figma no lo dibuja). El símbolo no se traduce (los mismos que `core/format`).
 */
enum class HbStatsUnit(internal val symbol: String, @StringRes internal val spoken: Int, @StringRes internal val label: Int) {
    KG("kg", R.string.ds_unit_kg_spoken, R.string.ds_stats_total_weight),
    LBS("lbs", R.string.ds_unit_lbs_spoken, R.string.ds_stats_total_weight),
    HP("HP", R.string.ds_unit_hp_spoken, R.string.ds_stats_total_hitpoints),
}

/** Disciplinas del reparto, en el orden de la ficha. StreetHIT (BodyHIT en la ficha) no está en la 4.0.0 (B3). */
enum class HbDiscipline(@StringRes internal val label: Int) {
    PowerHit(R.string.ds_discipline_powerhit),
    CrossHit(R.string.ds_discipline_crosshit),
}

/** Parte del total de una disciplina, en porcentaje entero (lo redondea quien calcula). */
@Immutable
data class HbDisciplineShare(val discipline: HbDiscipline, val percent: Int)

/**
 * Ficha de estadísticas de un competidor (ds-content.md 7.03), en el Perfil bajo el segmentado «KG | HP». Tarjeta
 * `bg/surface` con borde de 1 `border/default` y radio 12; ancho del contenedor (358 en el Figma).
 *
 * - **Resumen**: etiqueta del total según [unit] y el tag «En N ejercicios»; el total (Figure/XL en ExtraBold, como
 *   la ficha) con la unidad (Title/S) en la misma línea base; la barra del reparto (8 de alto, extremos redondeados,
 *   segmentos pegados y proporcionales entre sí) y la leyenda en la rejilla de 3 columnas de la ficha (punto, nombre
 *   y porcentaje).
 * - **Lectura**: «Ejercicio estrella» con su nombre (Title/L) y su marca (Body/S), a todo el ancho.
 * - Etiquetas, nombres de disciplina y overline en Label/S/SemiBold (lo que pinta la ficha; la spec dice Label/S).
 * - No se pintan StreetHIT (B3) ni la mitad «Ranking global» (B4): la 4.0.0 no los tiene. La leyenda deja libre la
 *   columna de StreetHIT y la lectura ocupa las dos mitades.
 * - Nada es tocable. TalkBack lee tres nodos: el total con su unidad y los ejercicios, el reparto y el ejercicio
 *   estrella (la barra es decorativa).
 *
 * @param total la cifra ya formateada con `core/format` («1.269,8», «12.000»), sin unidad.
 * @param shares en el orden de [HbDiscipline]; la barra reparte su ancho en proporción a los porcentajes (si suman 0,
 *   la barra queda vacía).
 * @param starExerciseValue ya formateado, con su unidad («262,5 kg», «1.980 HP»).
 * @param totalModifier va a la parte del total (cabecera y cifra, con su margen): lo resalta el tutorial (TUT-02.1).
 * @param starModifier va a la lectura «Ejercicio estrella» (TUT-02.2).
 */
@Composable
fun HbStatsCard(
    unit: HbStatsUnit,
    total: String,
    exercisesCount: Int,
    shares: List<HbDisciplineShare>,
    starExerciseName: String,
    starExerciseValue: String,
    modifier: Modifier = Modifier,
    totalModifier: Modifier = Modifier,
    starModifier: Modifier = Modifier,
) {
    Column(
        modifier
            .fillMaxWidth()
            .hbElevation(HbElevation.Flat, RoundedCornerShape(HbRadius.sm))
            // El borde de 1 va por dentro: el contenido queda a 17 del borde exterior, como en la ficha.
            .padding(HbBorder.thin),
    ) {
        Box(totalModifier.fillMaxWidth().padding(start = HbSpacing.md, top = HbSpacing.md, end = HbSpacing.md)) {
            Total(unit, total, exercisesCount)
        }
        Column(Modifier.padding(start = HbSpacing.md, end = HbSpacing.md, bottom = SUMMARY_BOTTOM)) {
            Spacer(Modifier.height(HbSpacing.sm))
            DistributionBar(shares)
            Spacer(Modifier.height(HbSpacing.sm))
            Legend(shares)
        }
        HbDivider()
        Reading(
            overline = stringResource(R.string.ds_stats_star_exercise),
            value = starExerciseName,
            note = starExerciseValue,
            modifier = starModifier.fillMaxWidth().padding(HbSpacing.md),
        )
    }
}

/** Fila de cabecera (etiqueta y tag, alto 20) y total con su unidad: un solo nodo para TalkBack. */
@Composable
private fun Total(unit: HbStatsUnit, total: String, exercisesCount: Int) {
    val colors = HbTheme.colors
    val label = stringResource(unit.label)
    val exercises = pluralStringResource(R.plurals.ds_stats_exercises, exercisesCount, exercisesCount)
    val description = "$label: $total ${stringResource(unit.spoken)}, $exercises"
    Column(Modifier.clearAndSetSemantics { contentDescription = description }) {
        Row(Modifier.heightIn(min = HEADER_HEIGHT), verticalAlignment = Alignment.CenterVertically) {
            HbText(label, HbTheme.type.labelSSemiBold, Modifier.weight(1f), color = colors.contentSecondary)
            Spacer(Modifier.width(HbSpacing.xs))
            HbTag(exercises)
        }
        Spacer(Modifier.height(HbSpacing.sm))
        Row {
            HbText(total, totalStyle(), Modifier.alignByBaseline(), color = colors.contentPrimary, maxLines = 1)
            Spacer(Modifier.width(HbSpacing.xs))
            HbText(unit.symbol, HbTheme.type.titleS, Modifier.alignByBaseline(), color = colors.contentSecondary, maxLines = 1)
        }
    }
}

/**
 * Estilo del total: Figure/XL (40/40) con el peso ExtraBold que pinta la ficha (medido: trazo de 6,7 frente a 5,7 de
 * Figure/XL; la spec dice Figure/XL, manda el dibujo por A20).
 */
@Composable
@ReadOnlyComposable
private fun totalStyle(): HbTextStyle {
    val base = HbTheme.type.figureXl
    return base.copy(style = base.style.copy(fontWeight = FontWeight.ExtraBold))
}

/** Barra del reparto: segmentos pegados con el ancho en proporción a cada porcentaje, extremos redondeados (4). */
@Composable
private fun DistributionBar(shares: List<HbDisciplineShare>) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(BAR_HEIGHT)
            .clip(RoundedCornerShape(HbRadius.xs2)),
    ) {
        shares.filter { it.percent > 0 }.forEach { share ->
            Box(
                Modifier
                    .weight(share.percent.toFloat())
                    .fillMaxHeight()
                    .background(share.discipline.color()),
            )
        }
    }
}

/** Leyenda en 3 columnas iguales con 8 de hueco: punto Ø8 · 4 · nombre (Label/S) y debajo el porcentaje (Figure/S). */
@Composable
private fun Legend(shares: List<HbDisciplineShare>) {
    val colors = HbTheme.colors
    val names = HbDiscipline.entries.associateWith { stringResource(it.label) }
    val percents = shares.map { stringResource(R.string.ds_percent, it.percent) }
    val description = shares.indices.joinToString(", ") { "${names.getValue(shares[it].discipline)}: ${percents[it]}" }
    Row(
        Modifier.clearAndSetSemantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(HbSpacing.xs),
    ) {
        repeat(maxOf(LEGEND_COLUMNS, shares.size)) { index ->
            val share = shares.getOrNull(index)
            Column(Modifier.weight(1f)) {
                if (share != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(DOT_SIZE).background(share.discipline.color(), CircleShape))
                        Spacer(Modifier.width(HbSpacing.xs2))
                        HbText(names.getValue(share.discipline), HbTheme.type.labelSSemiBold, color = colors.contentSecondary, maxLines = 1)
                    }
                    HbText(percents[index], HbTheme.type.figureS, color = colors.contentPrimary, maxLines = 1)
                }
            }
        }
    }
}

/** Una lectura de la ficha: overline (Label/S) · 4 · valor (Title/L) · 4 · nota (Body/S); un nodo para TalkBack. */
@Composable
private fun Reading(overline: String, value: String, note: String, modifier: Modifier = Modifier) {
    val colors = HbTheme.colors
    Column(
        modifier
            .fillMaxWidth()
            .clearAndSetSemantics { contentDescription = "$overline: $value, $note" },
    ) {
        HbText(overline, HbTheme.type.labelSSemiBold, color = colors.contentSecondary)
        Spacer(Modifier.height(HbSpacing.xs2))
        HbText(value, HbTheme.type.titleL, color = colors.contentPrimary)
        Spacer(Modifier.height(HbSpacing.xs2))
        HbText(note, HbTheme.type.bodyS, color = colors.contentSecondary)
    }
}

/** Color del segmento y del punto: PowerHIT `bg/brand`, CrossHIT `bg/inverse` (StreetHIT sería `border/strong`). */
@Composable
@ReadOnlyComposable
private fun HbDiscipline.color(): Color = when (this) {
    HbDiscipline.PowerHit -> HbTheme.colors.bgBrand
    HbDiscipline.CrossHit -> HbTheme.colors.bgInverse
}

/**
 * Medidas de la ficha: fila de cabecera de 20, barra de 8, punto de 8, rejilla de 3 columnas de la leyenda y padding
 * inferior del resumen de 11 (medido: la tarjeta mide 270 con el divisor en y 168).
 */
private val HEADER_HEIGHT = 20.dp
private val BAR_HEIGHT = 8.dp
private val DOT_SIZE = 8.dp
private val SUMMARY_BOTTOM = 11.dp
private const val LEGEND_COLUMNS = 3

@Preview(name = "Claro", widthDp = 390)
@Preview(name = "Oscuro", widthDp = 390, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HbStatsCardPreview() {
    HbTheme {
        Column(
            Modifier.background(HbTheme.colors.bgCanvas).padding(HbSpacing.md),
            verticalArrangement = Arrangement.spacedBy(HbSpacing.md),
        ) {
            val shares = listOf(HbDisciplineShare(HbDiscipline.PowerHit, 66), HbDisciplineShare(HbDiscipline.CrossHit, 34))
            val deadlift = stringResource(R.string.exercise_deadlift)
            HbStatsCard(HbStatsUnit.KG, "952,5", 7, shares, deadlift, "262,5 kg")
            HbStatsCard(HbStatsUnit.HP, "12.000", 7, shares, deadlift, "1.980 HP")
        }
    }
}
