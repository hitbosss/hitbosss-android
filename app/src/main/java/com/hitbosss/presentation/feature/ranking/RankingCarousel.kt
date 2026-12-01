package com.hitbosss.presentation.feature.ranking

import androidx.annotation.DrawableRes
import com.hitbosss.R
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.RankingQuery
import com.hitbosss.domain.model.Sport

/** Un ranking del carrusel: un ejercicio de un deporte o su sumatorio ([ExerciseId.Official]). */
data class RankingExercise(val sport: Sport, val exercise: ExerciseId)

/** El ranking que pide [this]. */
val RankingQuery.rankingExercise: RankingExercise get() = RankingExercise(sport, exercise)

/**
 * Páginas del carrusel del hero y opciones de «Todos los ejercicios» (ranking.md RNK-02, RNK-03.2), en el orden del
 * Figma sin StreetHIT (B3): cada disciplina con su sumatorio delante y sus ejercicios en el orden del API.
 */
object RankingCarousel {
    val pages: List<RankingExercise> = Sport.entries.flatMap { sport ->
        listOf(RankingExercise(sport, ExerciseId.Official)) +
            ExerciseId.forSport(sport).map { RankingExercise(sport, it) }
    }

    /**
     * Powerhit · Sumatorio: la página la primera vez que se abre la app (F15.43, F15.44; el Figma 02.2 dice
     * Sentadilla). Las siguientes, la última vista ([initial]).
     */
    val default: RankingExercise = RankingExercise(Sport.Powerlifting, ExerciseId.Official)

    /** Página al abrir: la última vista ([saved]) si sigue en el carrusel; si no (o no hay), [default]. */
    fun initial(saved: RankingExercise?): RankingExercise = saved?.takeIf { it in pages } ?: default

    fun indexOf(exercise: RankingExercise): Int = pages.indexOf(exercise).coerceAtLeast(0)
}

/** Levantamientos que suma un sumatorio (`OFFICIAL_SLOTS` del API: tres en cada deporte), «· 3 ejercicios». */
internal const val OFFICIAL_LIFTS = 3

/**
 * Foto local del hero (ranking.md RNK-01.1: «Nombre y foto del hero: locales»; Figma «Hero · Los 12 ejercicios»: cada
 * Hero lleva su foto, los sumatorios con la tarima vacía). Las de la página Imágenes del Figma, a 1170 × 600.
 */
@DrawableRes
internal fun RankingExercise.heroPhoto(): Int = when (exercise) {
    ExerciseId.Official -> when (sport) {
        Sport.Powerlifting -> R.drawable.im_hero_powerhit
        Sport.Crossfit -> R.drawable.im_hero_crosshit
    }
    ExerciseId.Squat -> R.drawable.im_hero_squat
    ExerciseId.BenchPress -> R.drawable.im_hero_bench
    ExerciseId.Deadlift -> R.drawable.im_hero_deadlift
    ExerciseId.SumoDeadlift -> R.drawable.im_hero_sumo_deadlift
    ExerciseId.Snatch -> R.drawable.im_hero_snatch
    ExerciseId.Clean -> R.drawable.im_hero_clean
    ExerciseId.CleanAndJerk -> R.drawable.im_hero_clean_and_jerk
}
