package com.hitbosss.domain.model

import kotlin.math.roundToInt
import kotlin.math.roundToLong

/**
 * Totales de la Ficha de estadísticas (profile.md C3) calculados desde `bests` (lo que dice el contrato: «con ellas la
 * app calcula total acumulado, reparto y ejercicio estrella»).
 *
 * @param weight total acumulado en kilos (o libras): suma de las [disciplines].
 * @param hitPoints total acumulado en HitPoints, con los mismos Hits que [weight].
 * @param exerciseCount «En N ejercicios» = número de `bests` (también el peso muerto que no entra en la suma).
 * @param disciplines una por deporte, en el orden de [Sport] (también las que no tienen marcas, a cero).
 * @param starByWeight ejercicio estrella en modo KG (el best de más peso); `null` sin bests.
 * @param starByHitPoints ejercicio estrella en modo HP (el best de más HitPoints); `null` si ninguno trae HitPoints.
 */
data class ProfileTotals(
    val weight: Weight,
    val hitPoints: Double,
    val exerciseCount: Int,
    val disciplines: List<DisciplineTotals>,
    val starByWeight: UserBest?,
    val starByHitPoints: UserBest?,
)

/**
 * Subtotal de una disciplina con la regla de Official (API·D3).
 *
 * @param exercises los ejercicios que suman, en orden de catálogo (en powerlifting, solo uno de peso muerto / sumo).
 * @param isComplete tiene todos los levantamientos del total oficial (sin ellos no compite en el sumatorio).
 * @param weightPercent / [hitPointsPercent] parte del total acumulado, redondeada a entero (0 si el total es 0).
 */
data class DisciplineTotals(
    val sport: Sport,
    val weight: Weight,
    val hitPoints: Double,
    val exercises: List<ExerciseId>,
    val isComplete: Boolean,
    val weightPercent: Int,
    val hitPointsPercent: Int,
)

/** Cálculos puros de la ficha (B34, B35). Lo que da el servidor (puestos, HitPoints, niveles) no se recalcula. */
object ProfileStats {

    /** En el total oficial de powerlifting solo cuenta uno de estos dos: el de más kilos (empate → el convencional). */
    private val DEADLIFTS = listOf(ExerciseId.Deadlift, ExerciseId.SumoDeadlift)

    /**
     * Total acumulado, reparto y ejercicio estrella desde [bests] (todos en [unit], la de la petición). Regla de
     * Official (B34, API·D3) en kilos y en HitPoints: por disciplina se suman sus bests, y en powerlifting solo el mejor
     * de peso muerto / sumo por kilos (con sus HitPoints). Una disciplina incompleta suma lo que tenga
     * ([DisciplineTotals.isComplete] lo dice). Un best sin HitPoints suma 0 en HP.
     */
    fun totals(bests: List<UserBest>, unit: WeightUnit): ProfileTotals {
        val sorted = bests.sortedBy { it.exercise.ordinal }
        val subtotals = Sport.entries.map { sport -> sport to counted(sorted.filter { it.sport == sport }) }
        val totalWeight = round2(subtotals.sumOf { (_, counted) -> counted.sumOf { it.total.value } })
        val totalHitPoints = round2(subtotals.sumOf { (_, counted) -> counted.sumOf { it.hitPoints ?: 0.0 } })
        val disciplines = subtotals.map { (sport, counted) ->
            val weight = round2(counted.sumOf { it.total.value })
            val hitPoints = round2(counted.sumOf { it.hitPoints ?: 0.0 })
            DisciplineTotals(
                sport = sport,
                weight = Weight(weight, unit),
                hitPoints = hitPoints,
                exercises = counted.map { it.exercise },
                isComplete = isComplete(sport, counted),
                weightPercent = percent(weight, totalWeight),
                hitPointsPercent = percent(hitPoints, totalHitPoints),
            )
        }
        return ProfileTotals(
            weight = Weight(totalWeight, unit),
            hitPoints = totalHitPoints,
            exerciseCount = bests.size,
            disciplines = disciplines,
            // maxBy se queda con el primero en caso de empate: el primero del catálogo.
            starByWeight = sorted.maxByOrNull { it.total.value },
            starByHitPoints = sorted.filter { it.hitPoints != null }.maxByOrNull { it.hitPoints ?: 0.0 },
        )
    }

    /** Hits de una lista sin los ocultos (B35: no cuentan en el perfil hasta que el API tenga un parámetro, GA-G2). */
    fun withoutHidden(hits: List<HitSummary>): List<HitSummary> = hits.filterNot { it.isHidden }

    /** Ocultos de [hidden] (la lista de `GET /v2/hits/hidden`) en [sport], o en todos si es `null`. */
    fun hiddenCount(hidden: List<HitSummary>, sport: Sport? = null): Int =
        hidden.count { it.isHidden && (sport == null || it.sport == sport) }

    /**
     * Contador sin ocultos (B35): [total] de `GET /v2/users/{id}/hits` (con `limit=1`, H6), que al dueño le incluye sus
     * ocultos, menos los [hidden] del mismo ámbito. Los ocultos llegan como `beaten`: «En ranking» no se toca.
     */
    fun visibleCount(total: Int, hidden: Int): Int = (total - hidden).coerceAtLeast(0)

    /** Los bests de una disciplina que suman (ya en orden de catálogo). */
    private fun counted(bests: List<UserBest>): List<UserBest> {
        val deadlifts = bests.filter { it.exercise in DEADLIFTS }
        // maxBy con la lista en orden de catálogo: en empate gana el convencional.
        val bestDeadlift = deadlifts.maxByOrNull { it.total.value }
        return bests.filter { it.exercise !in DEADLIFTS || it === bestDeadlift }
    }

    private fun isComplete(sport: Sport, counted: List<UserBest>): Boolean {
        val have = counted.map { it.exercise }.toSet()
        val required = ExerciseId.forSport(sport).filter { it !in DEADLIFTS }
        val needsDeadlift = ExerciseId.forSport(sport).any { it in DEADLIFTS }
        return have.containsAll(required) && (!needsDeadlift || have.any { it in DEADLIFTS })
    }

    private fun percent(part: Double, total: Double): Int = if (total > 0) (part / total * 100).roundToInt() else 0

    /** Los pesos llegan con 2 decimales: la suma se deja en 2 para no arrastrar errores de coma flotante. */
    private fun round2(value: Double): Double = (value * 100).roundToLong() / 100.0
}
