package com.hitbosss.presentation.feature.upload

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.LinearEasing
import kotlin.math.roundToInt

/**
 * Cómo está el modal «Hit publicado» en cada instante de su animación (upload.md ANI-HP, «Tabla de movimiento» de la
 * Documentación · Hit publicado; 3,0 s). Función pura del tiempo: el modal la pinta y los tests la comprueban en los
 * instantes del Storyboard. Distancias en dp; escalas y opacidades en tanto por uno.
 *
 * Sin marca personal (nota 1: «sin sello, sin golpe y sin resplandor»): entra con zoom, cuenta y aparecen los datos y
 * las acciones; el borde de 2 dp está desde el principio y la cifra final no rebota.
 */
internal data class HitPublishedFrame(
    /** Del velo; se multiplica por su opacidad final (≈ 78 %). */
    val veilAlpha: Float,
    val modalAlpha: Float,
    val modalScale: Float,
    val shakeX: Float,
    val shakeY: Float,
    val borderWidth: Float,
    val glowAlpha: Float,
    val glowRadius: Float,
    val athleteAlpha: Float,
    val athleteOffsetY: Float,
    val exerciseAlpha: Float,
    val exerciseOffsetY: Float,
    /** Paso del contador ([HitPublishedMotion.COUNTER_FRACTIONS]); −1 antes de que aparezca la cifra. */
    val counterStep: Int,
    val figureScale: Float,
    val unitAlpha: Float,
    val improvementAlpha: Float,
    val improvementOffsetY: Float,
    val sealAlpha: Float,
    val sealRotation: Float,
    val sealScale: Float,
    val dataAlpha: Float,
    val actionsAlpha: Float,
) {
    val isFinalFigure: Boolean get() = counterStep == HitPublishedMotion.FINAL_STEP
}

internal object HitPublishedMotion {
    /** Duración de la acción (la Documentación: «La acción dura 3,0 s»). */
    const val DURATION_MS = 3_000

    /** Opacidad final del velo negro (≈ 78 %). */
    const val VEIL_ALPHA = 0.78f

    /** Resplandor que se queda mientras el modal está abierto (45 %, radio 28). */
    const val GLOW_REST_ALPHA = 0.45f
    const val GLOW_REST_RADIUS = 28f

    /** Borde en reposo (2 dp, color de marca). */
    const val BORDER_REST = 2f

    /**
     * Cifras del contador como fracción del peso final (nota 4: 0, 42, 88, 124, 151, 167, 175, 178, 180 para 180 kg,
     * repartidas en proporción) y el instante en que aparece cada una (salto, sin interpolar).
     */
    val COUNTER_FRACTIONS = floatArrayOf(0f, 0.233f, 0.489f, 0.689f, 0.839f, 0.928f, 0.972f, 0.989f, 1f)
    private val COUNTER_STARTS_MS = intArrayOf(700, 1_200, 1_320, 1_440, 1_560, 1_680, 1_800, 1_940, 2_100)
    val FINAL_STEP = COUNTER_FRACTIONS.lastIndex

    /** Impacto (2,10 s): cifra final, golpe y resplandor. Sello a los 2,40 s. */
    const val IMPACT_MS = 2_100
    const val SEAL_MS = 2_400

    private val EaseOut: Easing = CubicBezierEasing(0f, 0f, 0.58f, 1f)
    private val EaseInOut: Easing = CubicBezierEasing(0.42f, 0f, 0.58f, 1f)
    private val Standard: Easing = CubicBezierEasing(0.5f, 0f, 0.15f, 1f)
    private val SpringLike: Easing = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)
    private val EaseOutBack: Easing = CubicBezierEasing(0.34f, 1.56f, 0.64f, 1f)

    /** Composición final (también la de «Quitar animaciones», con el resplandor fijo si es marca personal). */
    fun final(personalBest: Boolean) = frame(DURATION_MS.toFloat(), personalBest)

    /** El modal a los [ms] milisegundos de empezar. */
    fun frame(ms: Float, personalBest: Boolean): HitPublishedFrame {
        val t = ms.coerceIn(0f, DURATION_MS.toFloat())
        return HitPublishedFrame(
            veilAlpha = seg(t, 0, 350, 0f, 1f, EaseOut),
            modalAlpha = seg(t, 150, 300, 0f, 1f, EaseOut),
            modalScale = when {
                t < 800 -> seg(t, 150, 800, 0.7f, 1f, Standard)
                !personalBest -> 1f
                t < IMPACT_MS -> 1f
                t < 2_160 -> seg(t, IMPACT_MS, 2_160, 1f, 1.035f, EaseOut)
                else -> seg(t, 2_160, 2_320, 1.035f, 1f, EaseInOut)
            },
            shakeX = if (personalBest) keys(t, SHAKE_X) else 0f,
            shakeY = if (personalBest) keys(t, SHAKE_Y) else 0f,
            borderWidth = when {
                !personalBest -> BORDER_REST
                t < IMPACT_MS -> 0f
                t < 2_180 -> seg(t, IMPACT_MS, 2_180, 0f, 4f, EaseOut)
                else -> seg(t, 2_180, DURATION_MS, 4f, BORDER_REST, EaseInOut)
            },
            glowAlpha = when {
                !personalBest || t < IMPACT_MS -> 0f
                t < 2_160 -> seg(t, IMPACT_MS, 2_160, 0f, 1f, EaseOut)
                else -> seg(t, 2_160, DURATION_MS, 1f, GLOW_REST_ALPHA, EaseInOut)
            },
            glowRadius = when {
                !personalBest || t < IMPACT_MS -> 0f
                t < 2_160 -> seg(t, IMPACT_MS, 2_160, 0f, 44f, EaseOut)
                else -> seg(t, 2_160, DURATION_MS, 44f, GLOW_REST_RADIUS, EaseInOut)
            },
            athleteAlpha = seg(t, 600, 900, 0f, 1f, EaseOut),
            athleteOffsetY = seg(t, 600, 900, 16f, 0f, EaseOut),
            exerciseAlpha = seg(t, 700, 1_000, 0f, 1f, EaseOut),
            exerciseOffsetY = seg(t, 700, 1_000, 16f, 0f, EaseOut),
            counterStep = COUNTER_STARTS_MS.indexOfLast { t >= it },
            figureScale = if (personalBest && t >= IMPACT_MS) seg(t, IMPACT_MS, 2_450, 1.35f, 1f, SpringLike) else 1f,
            unitAlpha = if (t >= 2_245) 1f else 0f,
            improvementAlpha = seg(t, 2_300, 2_550, 0f, 1f, SpringLike),
            improvementOffsetY = seg(t, 2_300, 2_550, 10f, 0f, SpringLike),
            sealAlpha = if (personalBest) seg(t, SEAL_MS, 2_450, 0f, 1f, LinearEasing) else 0f,
            sealRotation = if (personalBest) seg(t, SEAL_MS, 2_600, -8f, 0f, EaseOut) else 0f,
            sealScale = if (personalBest) seg(t, SEAL_MS, 2_600, 1.8f, 1f, EaseOutBack) else 1f,
            dataAlpha = seg(t, 2_550, 2_850, 0f, 1f, EaseOut),
            actionsAlpha = seg(t, 2_700, DURATION_MS, 0f, 1f, EaseOut),
        )
    }

    /**
     * La cifra del paso [step] para un peso final [total]: los intermedios, enteros (redondeados); el último, el peso tal
     * cual (lo formatea quien lo pinta, con sus decimales).
     */
    fun counterValue(step: Int, total: Double): Double =
        if (step >= FINAL_STEP) total else (total * COUNTER_FRACTIONS[step.coerceAtLeast(0)]).roundToInt().toDouble()

    /** Vibración (X, 2,15 → 2,41 s) y (Y, 2,15 → 2,31 s): tramos lineales y el último ease-out. */
    private val SHAKE_X = listOf(2_150 to 0f, 2_190 to -9f, 2_230 to 8f, 2_270 to -6f, 2_310 to 4f, 2_350 to -2f, 2_410 to 0f)
    private val SHAKE_Y = listOf(2_150 to 0f, 2_190 to 6f, 2_230 to -3f, 2_270 to 1f, 2_310 to 0f)

    private fun keys(t: Float, points: List<Pair<Int, Float>>): Float {
        if (t <= points.first().first || t >= points.last().first) return 0f
        val i = points.indexOfLast { it.first <= t }
        val (start, from) = points[i]
        val (end, to) = points[i + 1]
        val easing = if (i + 1 == points.lastIndex) EaseOut else LinearEasing
        return seg(t, start, end, from, to, easing)
    }

    private fun seg(t: Float, start: Int, end: Int, from: Float, to: Float, easing: Easing): Float = when {
        t <= start -> from
        t >= end -> to
        else -> from + (to - from) * easing.transform((t - start) / (end - start))
    }
}
