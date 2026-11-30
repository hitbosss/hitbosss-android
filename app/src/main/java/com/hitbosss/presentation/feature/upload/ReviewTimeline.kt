package com.hitbosss.presentation.feature.upload

import com.hitbosss.core.upload.PendingSegments
import com.hitbosss.core.upload.PendingTrim
import kotlin.math.roundToLong

/**
 * Recorte e «Inicio» de Revisar Hit (UPL-09.6, B42, B55), en segundos de la **grabación**: [trimStart] y [trimEnd]
 * son las asas, [liftStart] el marcador rojo. Las asas no cruzan el marcador: `trimStart < liftStart ≤ trimEnd − 1 s`
 * (el levantamiento dura al menos [MIN_LIFT_SECONDS] y antes del «Inicio» queda al menos [MIN_WEIGH_IN_SECONDS] de
 * pesaje). Si el vídeo es tan corto que no cabe (≈ 1 s), manda el contrato del API (`0 ≤ weighInEnd ≤ liftStart ≤
 * duración`): el «Inicio» se queda en `trimEnd − 1 s` o en el inicio del recorte.
 *
 * Lo que se publica ([segments]) va en segundos del vídeo **recortado**: `weighInStart = 0`, `weighInEnd = liftStart`
 * (un solo marcador: lo anterior al ejercicio es el pesaje, B55).
 */
data class ReviewTimeline(
    val duration: Double,
    val trimStart: Double,
    val trimEnd: Double,
    val liftStart: Double,
) {
    /** Duración del vídeo que se publica. */
    val clipDuration: Double get() = trimEnd - trimStart

    /**
     * «Inicio» en segundos del vídeo que se publica (`liftStart`). Sin recorte ([trim] `null`, asa a menos de 0,05 s
     * del principio) el vídeo empieza en 0: no se resta ese margen.
     */
    val liftStartInClip: Double get() = liftStart - publishedStart

    /** Donde empieza el vídeo publicado, en segundos de la grabación. */
    private val publishedStart: Double get() = trim?.start ?: 0.0

    /** El recorte que se guarda en el `PendingHit`; `null` si las asas siguen en los extremos. */
    val trim: PendingTrim?
        get() = if (trimStart > TRIM_EPSILON || trimEnd < duration - TRIM_EPSILON) {
            PendingTrim(trimStart.millis(), trimEnd.millis())
        } else {
            null
        }

    val segments: PendingSegments
        get() {
            val lift = liftStartInClip.coerceIn(0.0, clipDuration.coerceAtLeast(0.0)).millis()
            return PendingSegments(weighInStart = 0.0, weighInEnd = lift, liftStart = lift)
        }

    /**
     * Fin de Comprobar peso, en segundos de la grabación (F15.22): el «Inicio» (lo anterior es el pesaje); si el pesaje
     * dura menos de [MIN_CHECK_WEIGHT_SECONDS], el fin del recorte, para no enseñar un vídeo vacío.
     */
    val checkWeightEnd: Double
        get() = if (liftStart - trimStart < MIN_CHECK_WEIGHT_SECONDS) trimEnd else liftStart

    /** Asa izquierda: no pasa del «Inicio» (B42). */
    fun withTrimStart(seconds: Double): ReviewTimeline =
        copy(trimStart = seconds.coerceIn(0.0, (liftStart - MIN_WEIGH_IN_SECONDS).coerceAtLeast(0.0)))

    /** Asa derecha: deja al menos 1 s tras el «Inicio» (B42). */
    fun withTrimEnd(seconds: Double): ReviewTimeline =
        copy(trimEnd = seconds.coerceIn((liftStart + MIN_LIFT_SECONDS).coerceAtMost(duration), duration))

    /** Marcador rojo y «−1s»/«+1s»: siempre dentro del recorte. */
    fun withLiftStart(seconds: Double): ReviewTimeline = copy(liftStart = clampLift(seconds, trimStart, trimEnd))

    companion object {
        /** B42: el levantamiento ocupa al menos 1 s del vídeo recortado. */
        const val MIN_LIFT_SECONDS = 1.0

        /** B42 («inicio del recorte < Inicio»): el pesaje no se queda en nada. */
        const val MIN_WEIGH_IN_SECONDS = 0.1

        /** Pesaje más corto que esto: Comprobar peso enseña todo el recorte ([checkWeightEnd]). */
        const val MIN_CHECK_WEIGHT_SECONDS = 0.5

        /** «−1s» / «+1s». */
        const val STEP_SECONDS = 1.0

        /** Menos de esto en un extremo no cuenta como recorte. */
        private const val TRIM_EPSILON = 0.05

        /**
         * La revisión de un borrador: el recorte guardado (o el vídeo entero) y el «Inicio» guardado (en segundos del
         * vídeo recortado: se pasa a la grabación) o, sin él (corte a 2:30 sin pasar al levantamiento, Hits de la
         * 3.x), en medio del recorte.
         */
        fun initial(duration: Double, trim: PendingTrim?, segments: PendingSegments?): ReviewTimeline {
            val total = duration.coerceAtLeast(0.0)
            val start = (trim?.start ?: 0.0).coerceIn(0.0, total)
            val end = (trim?.end ?: total).coerceIn(start, total)
            val lift = segments?.liftStart?.let { it + start } ?: ((start + end) / 2)
            return ReviewTimeline(total, start, end, clampLift(lift, start, end))
        }

        private fun clampLift(seconds: Double, trimStart: Double, trimEnd: Double): Double {
            val lowest = trimStart + MIN_WEIGH_IN_SECONDS
            val highest = trimEnd - MIN_LIFT_SECONDS
            return if (lowest <= highest) seconds.coerceIn(lowest, highest) else highest.coerceAtLeast(trimStart)
        }

        private fun Double.millis(): Double = (this * MS_PER_SECOND).roundToLong() / MS_PER_SECOND
        private const val MS_PER_SECOND = 1000.0
    }
}
