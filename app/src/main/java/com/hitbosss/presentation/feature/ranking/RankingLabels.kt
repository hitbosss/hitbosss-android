package com.hitbosss.presentation.feature.ranking

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.hitbosss.R
import com.hitbosss.core.format.formatCount
import com.hitbosss.core.format.formatHitPointsFixed2
import com.hitbosss.core.format.formatWeightValue
import com.hitbosss.domain.model.AgeGroup
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.Gender
import com.hitbosss.domain.model.Level
import com.hitbosss.domain.model.LevelRange
import com.hitbosss.domain.model.Place
import com.hitbosss.domain.model.RankingOrder
import com.hitbosss.domain.model.RankingQuery
import com.hitbosss.domain.model.RankingRow
import com.hitbosss.domain.model.Sport
import com.hitbosss.domain.model.WeightUnit
import com.hitbosss.presentation.designsystem.components.HbLevel
import com.hitbosss.presentation.designsystem.components.HbStatsUnit
import com.hitbosss.presentation.designsystem.theme.hbResourceLocale
import java.util.Locale

/** Nombre de la disciplina (B3: PowerHIT y CrossHIT). */
@StringRes
internal fun Sport.disciplineRes(): Int = when (this) {
    Sport.Powerlifting -> R.string.ds_discipline_powerhit
    Sport.Crossfit -> R.string.ds_discipline_crosshit
}

/** Overline del hero (RNK-01.1): la disciplina en un ejercicio, «Sumatorio» en `official`. */
@StringRes
internal fun heroOverlineRes(sport: Sport, exercise: ExerciseId): Int =
    if (exercise == ExerciseId.Official) R.string.ranking_total_overline else sport.disciplineRes()

/** Título del hero: el ejercicio o, en `official`, la disciplina. */
@StringRes
internal fun heroTitleRes(sport: Sport, exercise: ExerciseId): Int = when (exercise) {
    ExerciseId.Squat -> R.string.exercise_squat
    ExerciseId.BenchPress -> R.string.exercise_bench
    ExerciseId.Deadlift -> R.string.exercise_deadlift
    ExerciseId.SumoDeadlift -> R.string.exercise_sumo
    ExerciseId.Snatch -> R.string.exercise_snatch
    ExerciseId.Clean -> R.string.exercise_clean
    ExerciseId.CleanAndJerk -> R.string.exercise_clean_jerk
    ExerciseId.Official -> sport.disciplineRes()
}

/** Cifras de una fila o de «Tu posición» ya formateadas: la principal es la del orden del ranking. */
internal data class RankingFigures(
    val primaryValue: String,
    val primaryUnit: HbStatsUnit,
    val secondaryValue: String,
    val secondaryUnit: HbStatsUnit,
)

/**
 * Peso y HitPoints de [this] en el idioma [locale] (A19, ranking.md «Formato de cifras»): por kilos, «220 kg» delante y
 * «142,30 HP» debajo; por HitPoints, al revés (la Ranking Card y «Tu posición» las intercambian según el orden, Q27).
 */
internal fun RankingRow.figures(order: RankingOrder, locale: Locale): RankingFigures {
    val weight = formatWeightValue(total.value, locale)
    val weightUnit = when (total.unit) {
        WeightUnit.Kg -> HbStatsUnit.KG
        WeightUnit.Lbs -> HbStatsUnit.LBS
    }
    val points = formatHitPointsFixed2(hitPoints, locale)
    return when (order) {
        RankingOrder.Kg -> RankingFigures(weight, weightUnit, points, HbStatsUnit.HP)
        RankingOrder.HitPoints -> RankingFigures(points, HbStatsUnit.HP, weight, weightUnit)
    }
}

/**
 * Detalle del visor de foto (RNK-08.2): «ES · Élite · #1 en Sentadilla» = código de país, nivel del orden del ranking
 * (`levelWeight` o `levelHitPoints`) y puesto con los filtros actuales en el ejercicio activo (en `official`, la
 * disciplina). Sin país o sin nivel, se omite ese tramo.
 */
@Composable
internal fun RankingRow.photoDetail(query: RankingQuery): String {
    val country = user.countryCode?.trim()?.uppercase()?.takeIf { it.isNotEmpty() }
    val level = when (query.order) {
        RankingOrder.Kg -> levelWeight
        RankingOrder.HitPoints -> levelHitPoints
    }
    val parts = listOfNotNull(
        country,
        level?.let { stringResource(it.nameRes()) },
        stringResource(R.string.ranking_photo_rank, position, stringResource(heroTitleRes(query.sport, query.exercise))),
    )
    return parts.joinToString(" ${stringResource(R.string.ds_separator_dot)} ")
}

/** Nombre de la opción en «Todos los ejercicios» (RNK-03.2): el ejercicio o «PowerHIT · Sumatorio». */
@Composable
internal fun RankingExercise.optionLabel(): String =
    if (exercise == ExerciseId.Official) {
        stringResource(R.string.ranking_exercises_total, stringResource(sport.disciplineRes()))
    } else {
        stringResource(heroTitleRes(sport, exercise))
    }

/** «{n} competidores» con separador de miles; `null` sin cifra. */
@Composable
internal fun competitorsText(count: Int?): String? =
    count?.let { pluralStringResource(R.plurals.ranking_competitors, it, formatCount(it, hbResourceLocale())) }

/** Nombre del nivel (el de la etiqueta de nivel del DS: «Élite»…). */
@StringRes
internal fun Level.nameRes(): Int = when (this) {
    Level.Elite -> HbLevel.Elite.fullName
    Level.Advanced -> HbLevel.Advanced.fullName
    Level.Intermediate -> HbLevel.Intermediate.fullName
    Level.Noob -> HbLevel.Noob.fullName
    Level.Beginner -> HbLevel.Beginner.fullName
}

/**
 * Rango de una franja de nivel: «Desde 170 kg», «140–169 kg», «Hasta 59 kg» (Anexo A). En lbs y en HitPoints el Figma
 * no lo dibuja: misma forma con «lbs» o «HP» (B18 + propuesta en «Para diseño»).
 */
@Composable
internal fun LevelRange.text(unit: RankingRangeUnit): String {
    val locale = hbResourceLocale()
    val symbol = when (unit) {
        RankingRangeUnit.Kg -> HbStatsUnit.KG.symbol
        RankingRangeUnit.Lbs -> HbStatsUnit.LBS.symbol
        RankingRangeUnit.HitPoints -> HbStatsUnit.HP.symbol
    }
    return when {
        min == null -> stringResource(R.string.ranking_level_up_to, formatCount(max ?: 0, locale), symbol)
        max == null -> stringResource(R.string.ranking_level_from, formatCount(min, locale), symbol)
        else -> stringResource(R.string.ranking_level_between, formatCount(min, locale), formatCount(max, locale), symbol)
    }
}

/** Nombre de la opción de la hoja «Género» (RNK-04.4) y del chip activo: «Hombre», «Mujer». */
@StringRes
internal fun Gender.labelRes(): Int = when (this) {
    Gender.Male -> R.string.common_male
    Gender.Female -> R.string.common_female
}

/** Nombre de la opción de la hoja «Categoría de edad» (RNK-04.8) y del chip activo. */
@StringRes
internal fun AgeGroup.labelRes(): Int = when (this) {
    AgeGroup.Subjunior -> R.string.ranking_age_subjunior
    AgeGroup.Junior -> R.string.ranking_age_junior
    AgeGroup.Open -> R.string.ranking_age_open
    AgeGroup.Masters -> R.string.ranking_age_masters
}

/** Tramo de edad de la opción («14 a 18 años»). */
@StringRes
internal fun AgeGroup.noteRes(): Int = when (this) {
    AgeGroup.Subjunior -> R.string.ranking_age_subjunior_note
    AgeGroup.Junior -> R.string.ranking_age_junior_note
    AgeGroup.Open -> R.string.ranking_age_open_note
    AgeGroup.Masters -> R.string.ranking_age_masters_note
}

/** Nombre de la opción de la hoja «Localización» (RNK-04.10) y del chip activo: «Global», «Nacional», «Actual». */
@StringRes
internal fun Place.labelRes(): Int = when (this) {
    Place.World -> R.string.ranking_place_world
    Place.National -> R.string.ranking_place_national
    Place.Near -> R.string.ranking_place_near
}

/** Nombre del país [countryCode] en el idioma de la app («España»); `null` si no es un código ISO conocido. */
@Composable
internal fun countryName(countryCode: String?): String? {
    val code = countryCode?.trim()?.uppercase()?.takeIf { it.length == 2 } ?: return null
    val locale = hbResourceLocale()
    return Locale("", code).getDisplayCountry(locale).takeIf { it.isNotBlank() && !it.equals(code, ignoreCase = true) }
}

/** Niveles en el orden de su hoja (RNK-04.6): de Élite a Principiante. */
internal val LEVELS_IN_SHEET: List<Level> = Level.entries.reversed()

/** Nombre del chip por defecto («Orden», «Género»…). */
@StringRes
internal fun RankingFilterChip.labelRes(): Int = when (this) {
    RankingFilterChip.Order -> R.string.ranking_filter_order
    RankingFilterChip.Gender -> R.string.ranking_filter_gender
    RankingFilterChip.Level -> R.string.ranking_filter_level
    RankingFilterChip.Age -> R.string.ranking_filter_age
    RankingFilterChip.Place -> R.string.ranking_filter_place
}

/**
 * Texto del chip (RNK-04 «Chip activo»): con su filtro por defecto, su nombre («Orden»); activo, la opción elegida
 * («HitPoints», «Mujer», «Avanzado», «Masters»). Con varias en Nivel o Edad (no dibujado, Q26): la primera en el orden
 * de la hoja y cuántas más («Avanzado +1»). Lugar: «Nacional» o «Actual» (este, no dibujado: Q28).
 */
@Composable
internal fun RankingFilters.chipText(chip: RankingFilterChip): String {
    val chosen: List<Int> = when (chip) {
        RankingFilterChip.Order -> listOfNotNull(R.string.ds_unit_hp_spoken.takeIf { order == RankingOrder.HitPoints })
        RankingFilterChip.Gender -> listOfNotNull(gender?.labelRes())
        RankingFilterChip.Level -> LEVELS_IN_SHEET.filter { it in levels }.map { it.nameRes() }
        RankingFilterChip.Age -> AgeGroup.entries.filter { it in ages }.map { it.labelRes() }
        RankingFilterChip.Place -> listOfNotNull(place.takeIf { it != Place.World }?.labelRes())
    }
    return when (chosen.size) {
        0 -> stringResource(chip.labelRes())
        1 -> stringResource(chosen.single())
        else -> stringResource(R.string.ranking_filter_more, stringResource(chosen.first()), chosen.size - 1)
    }
}

/**
 * Filtros activos de «Sin resultados» (RNK-04.12): sus opciones en el orden de los chips, sin el orden, unidas por
 * « · » («Mujer · Élite · Masters»), con el lugar al final («Nacional», «Actual»).
 */
@Composable
internal fun RankingFilters.activeFiltersText(): String {
    val labels = listOfNotNull(gender?.labelRes()) +
        LEVELS_IN_SHEET.filter { it in levels }.map { it.nameRes() } +
        AgeGroup.entries.filter { it in ages }.map { it.labelRes() } +
        listOfNotNull(place.takeIf { it != Place.World }?.labelRes())
    return labels.map { stringResource(it) }
        .reduceOrNull { joined, next -> stringResource(R.string.ranking_dot_join, joined, next) }
        .orEmpty()
}
