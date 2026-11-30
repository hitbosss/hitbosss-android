package com.hitbosss.presentation.feature.profile

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.hitbosss.R
import com.hitbosss.presentation.designsystem.components.HbDivider
import com.hitbosss.presentation.designsystem.theme.HbBorder
import com.hitbosss.presentation.designsystem.theme.HbElevation
import com.hitbosss.presentation.designsystem.theme.HbRadius
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTextStyle
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.hbElevation
import com.hitbosss.presentation.designsystem.theme.hbShadow

/**
 * Una fila de [HbBestMarksTable] con los textos ya resueltos («—» donde no hay dato).
 *
 * @param isDiscipline fila de disciplina («POWERHIT» en rojo de marca, cifras en `content/primary`).
 * @param description lo que lee TalkBack de la fila entera.
 */
@Immutable
data class HbBestMarksRow(
    val name: String,
    val weight: String,
    val hitPoints: String,
    val position: String,
    val isDiscipline: Boolean,
    val description: String,
)

/**
 * Tabla «Mejores marcas» (profile.md C4), solo en mi ficha. Tarjeta `bg/surface` con borde de 1 `border/default`, radio
 * 12 y sombra Raised (el .fig):
 * - Cabecera de 40 en `bg/subtle`: «EJERCICIO» · [weightHeader] · «HP» · «RK» (Label/S/SemiBold, `content/secondary`;
 *   las tres cifras a la derecha).
 * - Filas de 44 separadas por divisores. Disciplina: nombre en Label/M/Bold `content/brand` y cifras en Figure/S/ExtraBold
 *   `content/primary`.
 *   Ejercicio: nombre en Body/M y cifras en Figure/S, el peso en `content/primary` y HP y RK en `content/secondary`.
 * - Columnas del .fig: a 16 del borde por dentro; peso y HP de 64 y RK de 44, el nombre ocupa el resto. Sin chevron ni
 *   toque (no dibujado).
 */
@Composable
fun HbBestMarksTable(
    weightHeader: String,
    hitPointsHeader: String,
    exerciseHeader: String,
    rankHeader: String,
    rows: List<HbBestMarksRow>,
    modifier: Modifier = Modifier,
) {
    val colors = HbTheme.colors
    val shape = RoundedCornerShape(HbRadius.sm)
    Column(
        modifier
            .fillMaxWidth()
            .hbShadow(HbElevation.Raised, shape)
            .hbElevation(HbElevation.Flat, shape)
            // Recorta el fondo de la cabecera a las esquinas de la tarjeta (hbElevation no recorta).
            .clip(shape)
            .padding(HbBorder.thin),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .background(colors.bgSubtle)
                .height(HEADER_HEIGHT)
                .padding(horizontal = HbSpacing.md)
                .clearAndSetSemantics { },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val style = HbTheme.type.labelSSemiBold
            Cell(exerciseHeader, style, colors.contentSecondary, Modifier.weight(1f), TextAlign.Start)
            Cell(weightHeader, style, colors.contentSecondary, Modifier.width(WEIGHT_WIDTH))
            Cell(hitPointsHeader, style, colors.contentSecondary, Modifier.width(HIT_POINTS_WIDTH))
            Cell(rankHeader, style, colors.contentSecondary, Modifier.width(RANK_WIDTH))
        }
        rows.forEach { row ->
            HbDivider()
            Row(
                Modifier
                    .fillMaxWidth()
                    // Con letra grande el nombre del ejercicio pasa a dos líneas y la fila crece (F9.2).
                    .heightIn(min = ROW_HEIGHT)
                    .padding(horizontal = HbSpacing.md, vertical = HbSpacing.xs2)
                    .clearAndSetSemantics { contentDescription = row.description },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val figure = HbTheme.type.figureS
                if (row.isDiscipline) {
                    val subtotal = HbTheme.type.figureSExtraBold
                    Cell(row.name, HbTheme.type.labelMBold, colors.contentBrand, Modifier.weight(1f), TextAlign.Start)
                    Cell(row.weight, subtotal, colors.contentPrimary, Modifier.width(WEIGHT_WIDTH))
                    Cell(row.hitPoints, subtotal, colors.contentPrimary, Modifier.width(HIT_POINTS_WIDTH))
                    Cell(row.position, subtotal, colors.contentPrimary, Modifier.width(RANK_WIDTH))
                } else {
                    Cell(row.name, HbTheme.type.bodyM, colors.contentPrimary, Modifier.weight(1f), TextAlign.Start, maxLines = 2)
                    Cell(row.weight, figure, colors.contentPrimary, Modifier.width(WEIGHT_WIDTH))
                    Cell(row.hitPoints, figure, colors.contentSecondary, Modifier.width(HIT_POINTS_WIDTH))
                    Cell(row.position, figure, colors.contentSecondary, Modifier.width(RANK_WIDTH))
                }
            }
        }
    }
}

@Composable
private fun Cell(
    text: String,
    style: HbTextStyle,
    color: Color,
    modifier: Modifier,
    align: TextAlign = TextAlign.End,
    maxLines: Int = 1,
) {
    HbText(text, style, modifier, color = color, textAlign = align, overflow = TextOverflow.Ellipsis, maxLines = maxLines)
}

/** Medidas del marco PRF-01.1: cabecera 40, filas 44 (45 con el divisor), columnas de cifras. */
private val HEADER_HEIGHT = 40.dp
private val ROW_HEIGHT = 44.dp
private val WEIGHT_WIDTH: Dp = 64.dp
private val HIT_POINTS_WIDTH: Dp = 64.dp
private val RANK_WIDTH: Dp = 44.dp

@Preview(name = "Claro", widthDp = 390)
@Preview(name = "Oscuro", widthDp = 390, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HbBestMarksTablePreview() {
    HbTheme {
        Column(
            Modifier.background(HbTheme.colors.bgCanvas).padding(HbSpacing.md),
            verticalArrangement = Arrangement.spacedBy(HbSpacing.md),
        ) {
            HbBestMarksTable(
                weightHeader = "kg",
                hitPointsHeader = "HP",
                exerciseHeader = stringResource(R.string.profile_best_marks_exercise),
                rankHeader = stringResource(R.string.profile_best_marks_rank),
                rows = listOf(
                    HbBestMarksRow(stringResource(R.string.ds_discipline_powerhit), "625", "5.030", "#3", true, ""),
                    HbBestMarksRow(stringResource(R.string.exercise_squat), "215", "1.740", "#9", false, ""),
                ),
            )
        }
    }
}
