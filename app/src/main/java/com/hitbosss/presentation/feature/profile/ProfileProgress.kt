package com.hitbosss.presentation.feature.profile

import android.content.res.Configuration
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.hitbosss.R
import com.hitbosss.core.format.formatWeight
import com.hitbosss.core.format.symbol
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.presentation.designsystem.components.HbDivider
import com.hitbosss.presentation.designsystem.components.HbEmptyStateDefaults
import com.hitbosss.presentation.designsystem.components.HbGhostContent
import com.hitbosss.presentation.designsystem.components.HbSkeleton
import com.hitbosss.presentation.designsystem.components.HbSkeletonType
import com.hitbosss.presentation.designsystem.theme.HbBorder
import com.hitbosss.presentation.designsystem.theme.HbElevation
import com.hitbosss.presentation.designsystem.theme.HbRadius
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.hbElevation
import com.hitbosss.presentation.designsystem.theme.hbResourceLocale
import com.hitbosss.presentation.designsystem.theme.hbShadow

/**
 * Pestaña Progreso de mi ficha (profile.md PRF-02.1, C6): 24 bajo las pestañas, la tarjeta de mejora total
 * ([HbImprovementCard]), 24, la leyenda, 24 y la tarjeta con una [HbProgressRow] por ejercicio con marca (orden de
 * catálogo). Cifras de `progressUi` (escala común de las barras, Q12).
 *
 * Estados sin dibujo (B6, Q6): cargando = dos tarjetas en Skeleton; error = Empty State de error con «Reintentar»; sin
 * marcas = el vacío de la pestaña Hits (Empty State · Fantasma, Tarjetas), porque el progreso sale de los Hits y los
 * registros.
 *
 * La leyenda lleva «Al empezar» y «Tu mejora», sin «Objetivo»: el gris de la barra es la escala común, no un objetivo
 * (`/progress` no trae objetivos; propuesta de Q12). En la de otro (PRF-07.1), en tercera persona: «Mejora total desde su
 * primer Hit», «Su mejora» y, sin marcas, «Todavía sin Hits».
 */
internal fun LazyListScope.progressTab(
    state: ProfileUiState,
    onAction: (ProfileAction) -> Unit,
    emptyMinHeight: Dp,
) {
    when (val progress = state.progress) {
        null, ProgressContent.Loading -> item(key = "progressLoading") {
            Column(
                Modifier.padding(horizontal = HbSpacing.screenHorizontal).padding(top = HbSpacing.xl),
                verticalArrangement = Arrangement.spacedBy(HbSpacing.xl),
            ) {
                HbSkeleton(HbSkeletonType.Card)
                HbSkeleton(HbSkeletonType.Card)
            }
        }
        is ProgressContent.Error -> item(key = "progressError") {
            Box(
                Modifier.fillMaxWidth().heightIn(min = emptyMinHeight).padding(horizontal = HbSpacing.screenHorizontal),
                contentAlignment = Alignment.Center,
            ) {
                val retry = { onAction(ProfileAction.RetryProgress) }
                if (progress.error.offline) {
                    HbEmptyStateDefaults.Offline(onRetry = retry, modifier = Modifier.fillMaxWidth())
                } else {
                    HbEmptyStateDefaults.Error(progress.error.message, retry, Modifier.fillMaxWidth())
                }
            }
        }
        is ProgressContent.Loaded -> if (progress.items.isEmpty()) {
            item(key = "progressEmpty") {
                Box(
                    Modifier.fillMaxWidth().heightIn(min = emptyMinHeight).padding(horizontal = HbSpacing.screenHorizontal),
                    contentAlignment = Alignment.Center,
                ) {
                    NoHitsState(state, HbGhostContent.Cards)
                }
            }
        } else {
            item(key = "progress") { ProgressContentBlock(progressUi(progress.items, hbResourceLocale()), state.isOwn) }
        }
    }
}

@Composable
private fun ProgressContentBlock(ui: ProgressUi, own: Boolean) {
    val locale = hbResourceLocale()
    val unit = ui.unit.symbol
    Column(Modifier.padding(horizontal = HbSpacing.screenHorizontal).padding(top = HbSpacing.xl, bottom = HbSpacing.xl2)) {
        HbImprovementCard(
            title = stringResource(if (own) R.string.profile_progress_total_title else R.string.profile_progress_total_title_other),
            value = stringResource(R.string.profile_progress_plus, ui.totalImprovement),
            caption = stringResource(R.string.profile_progress_total_unit, unit),
        )
        Spacer(Modifier.height(HbSpacing.xl))
        ProgressLegend(own)
        Spacer(Modifier.height(HbSpacing.xl))
        val shape = RoundedCornerShape(HbRadius.sm)
        Column(Modifier.fillMaxWidth().hbElevation(HbElevation.Flat, shape).clip(shape).padding(HbBorder.thin)) {
            ui.rows.forEachIndexed { index, row ->
                if (index > 0) HbDivider()
                val name = stringResource(row.exercise.exerciseName())
                val start = stringResource(R.string.profile_progress_start, formatWeight(row.start, locale))
                val today = stringResource(R.string.profile_progress_today, formatWeight(row.today, locale))
                val improvement = formatWeight(row.improvement, locale)
                HbProgressRow(
                    name = name,
                    improvement = stringResource(R.string.profile_progress_plus, hitWeightLabel(row.improvement, locale)),
                    start = start,
                    today = today,
                    startFraction = row.startFraction,
                    currentFraction = row.currentFraction,
                    description = stringResource(R.string.profile_progress_row_description, name, start, today, improvement),
                )
            }
        }
    }
}

/**
 * Tarjeta «Mejora total desde tu primer Hit» (C6): `bg/surface` con borde y sombra Raised, radio 12 y el contenido a
 * 1 + 16 del borde (el .fig); el título en Label/S/SemiBold `content/secondary`, 8, y la cifra «+414»
 * (Figure/XL/ExtraBold, rojo de marca) con «kg entre todos los ejercicios» (Body/M, `content/secondary`) a 8, en la
 * misma línea base.
 */
@Composable
fun HbImprovementCard(title: String, value: String, caption: String, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(HbRadius.sm)
    Column(
        modifier
            .fillMaxWidth()
            .hbShadow(HbElevation.Raised, shape)
            .hbElevation(HbElevation.Flat, shape)
            .padding(HbBorder.thin)
            .padding(HbSpacing.md)
            .semantics(mergeDescendants = true) { },
    ) {
        HbText(title, HbTheme.type.labelSSemiBold, Modifier.semantics { heading() }, color = HbTheme.colors.contentSecondary)
        Spacer(Modifier.height(HbSpacing.xs))
        Row {
            HbText(
                value,
                HbTheme.type.figureXlExtraBold,
                Modifier.alignByBaseline(),
                color = HbTheme.colors.contentBrand,
                maxLines = 1,
            )
            Spacer(Modifier.width(HbSpacing.xs))
            HbText(caption, HbTheme.type.bodyM, Modifier.alignByBaseline(), color = HbTheme.colors.contentSecondary)
        }
    }
}

/** Leyenda de las barras: cuadro de 10 (radio 4) `bg/inverse` «Al empezar» y rojo de marca «Tu mejora» (Label/S/SemiBold). */
@Composable
private fun ProgressLegend(own: Boolean) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(HbSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LegendItem(HbTheme.colors.bgInverse, stringResource(R.string.profile_progress_legend_start))
        LegendItem(
            HbTheme.colors.bgBrand,
            stringResource(if (own) R.string.profile_progress_legend_improvement else R.string.profile_progress_legend_improvement_other),
        )
    }
}

@Composable
private fun LegendItem(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(LEGEND_DOT).background(color, RoundedCornerShape(HbRadius.xs2)))
        Spacer(Modifier.width(HbSpacing.xs))
        HbText(label, HbTheme.type.labelSSemiBold, color = HbTheme.colors.contentSecondary, maxLines = 1)
    }
}

/**
 * Fila de Progreso (C6, ≈93 con el divisor): padding 16; el ejercicio (Body/M/SemiBold) y a la derecha la mejora
 * «+77,5 KG» (Figure/S, `content/success`); 8; la barra de 8 (negro de 0 a [startFraction], rojo de marca hasta
 * [currentFraction], `bg/muted` hasta el final, radio completo); 8; «150 kg al empezar» (Label/S, `content/secondary`) y
 * «227,5 kg hoy» (Label/S/Bold). TalkBack la lee de una vez con [description].
 */
@Composable
fun HbProgressRow(
    name: String,
    improvement: String,
    start: String,
    today: String,
    startFraction: Float,
    currentFraction: Float,
    description: String,
    modifier: Modifier = Modifier,
) {
    val colors = HbTheme.colors
    Column(
        modifier
            .fillMaxWidth()
            .clearAndSetSemantics { contentDescription = description }
            .padding(HbSpacing.md),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            HbText(name, HbTheme.type.bodyMSemiBold, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.width(HbSpacing.xs))
            HbText(improvement, HbTheme.type.figureS, color = colors.contentSuccess, maxLines = 1)
        }
        Spacer(Modifier.height(HbSpacing.xs))
        val startColor = colors.bgInverse
        val gainColor = colors.bgBrand
        val trackColor = colors.bgMuted
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(BAR_HEIGHT)
                .clip(CircleShape),
        ) {
            drawRect(trackColor)
            drawRect(gainColor, size = Size(size.width * currentFraction, size.height))
            drawRect(startColor, topLeft = Offset.Zero, size = Size(size.width * startFraction, size.height))
        }
        Spacer(Modifier.height(HbSpacing.xs))
        Row {
            HbText(start, HbTheme.type.labelS, Modifier.weight(1f), color = colors.contentSecondary, maxLines = 1)
            HbText(today, HbTheme.type.labelSBold, maxLines = 1)
        }
    }
}

/** Medidas del marco PRF-02.1: barra de 8 y cuadros de la leyenda de 10. */
private val BAR_HEIGHT = 8.dp
private val LEGEND_DOT = 10.dp

@Preview(name = "Claro", widthDp = 390)
@Preview(name = "Oscuro", widthDp = 390, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HbProgressPreview() {
    HbTheme {
        Column(Modifier.background(HbTheme.colors.bgCanvas).padding(HbSpacing.md)) {
            HbImprovementCard(
                title = stringResource(R.string.profile_progress_total_title),
                value = stringResource(R.string.profile_progress_plus, "414"),
                caption = stringResource(R.string.profile_progress_total_unit, "kg"),
            )
            Spacer(Modifier.height(HbSpacing.md))
            HbProgressRow(
                name = stringResource(ExerciseId.Squat.exerciseName()),
                improvement = stringResource(R.string.profile_progress_plus, "77,5 KG"),
                start = stringResource(R.string.profile_progress_start, "150 kg"),
                today = stringResource(R.string.profile_progress_today, "227,5 kg"),
                startFraction = 0.5f,
                currentFraction = 0.76f,
                description = "",
            )
        }
    }
}
