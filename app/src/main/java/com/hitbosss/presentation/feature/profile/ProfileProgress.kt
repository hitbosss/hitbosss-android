package com.hitbosss.presentation.feature.profile

import android.content.res.Configuration
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.res.painterResource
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
import com.hitbosss.presentation.designsystem.components.HbEmptyStateDefaults
import com.hitbosss.presentation.designsystem.components.HbGhostContent
import com.hitbosss.presentation.designsystem.components.HbSkeleton
import com.hitbosss.presentation.designsystem.components.HbSkeletonType
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.designsystem.theme.HbBorder
import com.hitbosss.presentation.designsystem.theme.HbElevation
import com.hitbosss.presentation.designsystem.theme.HbRadius
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.hbElevation
import com.hitbosss.presentation.designsystem.theme.hbResourceLocale
import com.hitbosss.presentation.designsystem.theme.hbShadow
import java.util.Locale

/**
 * Pestaña Progreso del perfil (profile.md PRF-02.1 / PRF-07.1, C6; marcos Android 02.2 y 08.2 del Figma del
 * 2026-11-28): 24 bajo las pestañas, la tarjeta de mejora total ([HbImprovementCard]), 24, la leyenda, 24 y la lista:
 * un rótulo por disciplina y una [HbProgressCard] por ejercicio con marca (orden de catálogo), a 12. Cifras de
 * `progressUi` (escala común de las barras, Q12; objetivo por ejercicio del API, H9).
 *
 * Estados sin dibujo (B6, Q6): cargando = dos tarjetas en Skeleton; error = Empty State de error con «Reintentar»; sin
 * marcas = el vacío de la pestaña Hits (Empty State · Fantasma, Tarjetas), porque el progreso sale de los Hits y los
 * registros.
 *
 * En la de otro (PRF-07.1), en tercera persona: «Mejora total desde su primer Hit», «Su mejora» y, sin marcas, «Todavía
 * sin Hits». Sin objetivos, como el 08.2: sin «Objetivo» en la leyenda ni columna Objetivo (`ProgressUi.showGoals`).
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
            item(key = "progress") {
                ProgressContentBlock(progressUi(progress.items, hbResourceLocale(), own = state.isOwn), state.isOwn)
            }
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
        ProgressLegend(own, ui.showGoals)
        Spacer(Modifier.height(HbSpacing.xl))
        Column(verticalArrangement = Arrangement.spacedBy(HbSpacing.sm)) {
            ui.sections.forEachIndexed { index, section ->
                HbText(
                    stringResource(section.sport.disciplineName()),
                    HbTheme.type.labelSSemiBold,
                    Modifier
                        .padding(top = if (index > 0) HbSpacing.sm else HbSpacing.none)
                        .semantics { heading() },
                    color = HbTheme.colors.contentSecondary,
                )
                section.rows.forEach { row -> ProgressCard(row, ui.showGoals, locale) }
            }
        }
    }
}

@Composable
private fun ProgressCard(row: ProgressRowUi, showGoals: Boolean, locale: Locale) {
    val name = stringResource(row.exercise.exerciseName())
    val start = hitWeightLabel(row.start, locale)
    val current = hitWeightLabel(row.today, locale)
    val goal = row.goal?.let { hitWeightLabel(it, locale) }
    val improvement = formatWeight(row.improvement, locale)
    val description = when {
        goal == null || !showGoals -> stringResource(
            R.string.profile_progress_row_description,
            name, formatWeight(row.start, locale), formatWeight(row.today, locale), improvement,
        )
        else -> stringResource(
            if (row.goalReached) R.string.profile_progress_row_description_goal_reached else R.string.profile_progress_row_description_goal,
            name, formatWeight(row.start, locale), formatWeight(row.today, locale), improvement, formatWeight(checkNotNull(row.goal), locale),
        )
    }
    HbProgressCard(
        name = name,
        improvement = stringResource(R.string.profile_progress_plus, hitWeightLabel(row.improvement, locale)),
        start = start,
        current = current,
        goal = if (showGoals) HbProgressGoal(goal, row.goalReached) else null,
        startFraction = row.startFraction,
        currentFraction = row.currentFraction,
        goalFraction = row.goalFraction.takeIf { showGoals },
        description = description,
    )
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

/**
 * Leyenda de las barras (gap 16): cuadro de 10 (radio 4) `bg/inverse` «Al empezar», rojo de marca «Tu mejora» y, con
 * objetivos, la raya de 2 × 10 `content/primary` «Objetivo» (Label/S/SemiBold `content/secondary`, a 8).
 */
@Composable
private fun ProgressLegend(own: Boolean, showGoal: Boolean) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(HbSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LegendItem(HbTheme.colors.bgInverse, LEGEND_DOT, stringResource(R.string.profile_progress_legend_start))
        LegendItem(
            HbTheme.colors.bgBrand,
            LEGEND_DOT,
            stringResource(if (own) R.string.profile_progress_legend_improvement else R.string.profile_progress_legend_improvement_other),
        )
        if (showGoal) LegendItem(HbTheme.colors.contentPrimary, GOAL_MARK_WIDTH, stringResource(R.string.profile_progress_goal))
    }
}

@Composable
private fun LegendItem(color: Color, width: Dp, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(width, LEGEND_DOT).background(color, RoundedCornerShape(HbRadius.xs2)))
        Spacer(Modifier.width(HbSpacing.xs))
        HbText(label, HbTheme.type.labelSSemiBold, color = HbTheme.colors.contentSecondary, maxLines = 1)
    }
}

/**
 * Columna Objetivo de [HbProgressCard]: [value] ya formateado («260 KG») o `null` sin objetivo («-» en
 * `content/secondary`); [reached] la pinta en `content/success` con el check.
 */
@Immutable
data class HbProgressGoal(val value: String?, val reached: Boolean)

/**
 * Tarjeta de un ejercicio en Progreso (C6, 02.2/08.2): `bg/surface`, borde `border/strong`, radio 16, sombra Raised y el
 * contenido a 1 + 16. Fila con el ejercicio (Body/M/SemiBold) y la mejora «+77,5 KG» (Saira Bold 20, rojo de marca);
 * 14; la barra de 8 (radio 4: negro de 0 a [startFraction], rojo de marca hasta [currentFraction], `bg/muted` hasta el
 * final, y la marca del objetivo de 2 × 16 `content/primary` centrada en [goalFraction]); 14; la caja de valores
 * (borde `border/strong` al 60 %, radio 10): Inicio · Actual · Objetivo ([goal] `null` = sin columna, 08.2), cada
 * columna con padding 8/4, la etiqueta en Label/S y el valor en Label/S/SemiBold (Actual en Body/M/SemiBold).
 * TalkBack la lee de una vez con [description].
 */
@Composable
fun HbProgressCard(
    name: String,
    improvement: String,
    start: String,
    current: String,
    goal: HbProgressGoal?,
    startFraction: Float,
    currentFraction: Float,
    goalFraction: Float?,
    description: String,
    modifier: Modifier = Modifier,
) {
    val colors = HbTheme.colors
    val shape = RoundedCornerShape(HbRadius.md)
    Column(
        modifier
            .fillMaxWidth()
            .hbShadow(HbElevation.Raised, shape)
            .background(colors.bgSurface, shape)
            .border(HbBorder.thin, colors.borderStrong, shape)
            .clearAndSetSemantics { contentDescription = description }
            .padding(HbBorder.thin)
            .padding(HbSpacing.md),
    ) {
        Row(Modifier.heightIn(min = CARD_TITLE_HEIGHT), verticalAlignment = Alignment.CenterVertically) {
            HbText(name, HbTheme.type.bodyMSemiBold, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.width(HbSpacing.xs))
            HbText(improvement, HbTheme.type.figureM, color = colors.contentBrand, maxLines = 1)
        }
        Spacer(Modifier.height(CARD_GAP))
        ProgressBar(startFraction, currentFraction, goalFraction)
        Spacer(Modifier.height(CARD_GAP))
        val valuesShape = RoundedCornerShape(VALUES_RADIUS)
        Row(
            Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .border(HbBorder.thin, colors.borderStrong.copy(alpha = VALUES_BORDER_ALPHA), valuesShape)
                .padding(HbBorder.thin),
        ) {
            ValueColumn(stringResource(R.string.profile_progress_column_start)) {
                HbText(start, HbTheme.type.labelSSemiBold, maxLines = 1)
            }
            ValueDivider()
            ValueColumn(stringResource(R.string.profile_progress_column_current)) {
                HbText(current, HbTheme.type.bodyMSemiBold, maxLines = 1)
            }
            if (goal != null) {
                ValueDivider()
                GoalColumn(goal)
            }
        }
    }
}

@Composable
private fun ProgressBar(startFraction: Float, currentFraction: Float, goalFraction: Float?) {
    val colors = HbTheme.colors
    val startColor = colors.bgInverse
    val gainColor = colors.bgBrand
    val trackColor = colors.bgMuted
    val markColor = colors.contentPrimary
    Canvas(Modifier.fillMaxWidth().height(BAR_HEIGHT)) {
        val radius = CornerRadius(BAR_RADIUS.toPx())
        clipPath(Path().apply { addRoundRect(RoundRect(0f, 0f, size.width, size.height, radius)) }) {
            drawRect(trackColor)
            drawRect(gainColor, size = Size(size.width * currentFraction, size.height))
            drawRect(startColor, topLeft = Offset.Zero, size = Size(size.width * startFraction, size.height))
        }
        if (goalFraction != null) {
            // La marca sobresale 4 por arriba y por abajo; centrada en el objetivo, sin salirse del ancho de la barra.
            val markWidth = GOAL_MARK_WIDTH.toPx()
            val overhang = (GOAL_MARK_HEIGHT.toPx() - size.height) / 2
            val x = (size.width * goalFraction - markWidth / 2).coerceIn(0f, size.width - markWidth)
            drawRect(markColor, topLeft = Offset(x, -overhang), size = Size(markWidth, GOAL_MARK_HEIGHT.toPx()))
        }
    }
}

@Composable
private fun RowScope.ValueColumn(label: String, labelColor: Color = HbTheme.colors.contentSecondary, value: @Composable () -> Unit) {
    Column(
        Modifier.weight(1f).padding(vertical = HbSpacing.xs, horizontal = HbSpacing.xs2),
        verticalArrangement = Arrangement.spacedBy(HbSpacing.xs3),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        HbText(label, HbTheme.type.labelS, color = labelColor, maxLines = 1)
        value()
    }
}

@Composable
private fun RowScope.GoalColumn(goal: HbProgressGoal) {
    val colors = HbTheme.colors
    val color = when {
        goal.value == null -> colors.contentSecondary
        goal.reached -> colors.contentSuccess
        else -> colors.contentPrimary
    }
    ValueColumn(
        stringResource(R.string.profile_progress_goal),
        labelColor = if (goal.reached && goal.value != null) colors.contentSuccess else colors.contentSecondary,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (goal.reached && goal.value != null) {
                Icon(painterResource(HbIcons.CheckCircle), contentDescription = null, Modifier.size(GOAL_ICON), tint = color)
                Spacer(Modifier.width(HbSpacing.xs2))
            }
            HbText(goal.value ?: stringResource(R.string.profile_progress_no_goal), HbTheme.type.labelSSemiBold, color = color, maxLines = 1)
        }
    }
}

@Composable
private fun ValueDivider() {
    Box(Modifier.fillMaxHeight().width(HbBorder.thin).background(HbTheme.colors.borderStrong))
}

/** Medidas de los marcos 02.2/08.2 (fig dump): barra de 8 (radio 4), marca del objetivo de 2 × 16, cuadros de la
 * leyenda de 10, fila del título de 31 (la caja de la cifra de Saira 20), 14 entre bloques y caja de valores de radio 10
 * con el borde al 60 %. */
private val BAR_HEIGHT = 8.dp
private val BAR_RADIUS = 4.dp
private val GOAL_MARK_WIDTH = 2.dp
private val GOAL_MARK_HEIGHT = 16.dp
private val GOAL_ICON = 16.dp
private val LEGEND_DOT = 10.dp
private val CARD_TITLE_HEIGHT = 31.dp
private val CARD_GAP = 14.dp
private val VALUES_RADIUS = 10.dp
private const val VALUES_BORDER_ALPHA = 0.6f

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
            HbProgressCard(
                name = stringResource(ExerciseId.BenchPress.exerciseName()),
                improvement = stringResource(R.string.profile_progress_plus, "25 KG"),
                start = "115 KG",
                current = "140 KG",
                goal = HbProgressGoal("130 KG", reached = true),
                startFraction = 0.38f,
                currentFraction = 0.47f,
                goalFraction = 0.43f,
                description = "",
            )
        }
    }
}
