package com.hitbosss.presentation.feature.metrics

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.hitbosss.presentation.designsystem.theme.HbTheme
import kotlin.math.abs

/** Color de una tendencia (F15.42): verde si va bien, gris si no. Nunca rojo. */
enum class TrendTone { Good, Neutral }

/**
 * Regla de las tendencias de Progreso (F15.42, metrics-physical.md P11, metrics-strength.md P27), igual en tarjeta y
 * lista: con objetivo activo ([goal], en las unidades de los valores), verde si el cambio deja la cifra más cerca de él
 * y gris si la aleja, la deja igual de lejos o no cambia; sin objetivo, verde si va en el sentido bueno de la métrica
 * ([higherIsBetter]: músculo y fuerza subir; peso y grasa bajar).
 */
data class TrendRule(val goal: Double?, val higherIsBetter: Boolean) {

    /** Tono de un cambio [change] que ha dejado la cifra en [current] (antes era `current − change`). */
    fun tone(change: Double, current: Double): TrendTone {
        if (change == 0.0) return TrendTone.Neutral
        val target = goal ?: return if ((change > 0.0) == higherIsBetter) TrendTone.Good else TrendTone.Neutral
        val before = current - change
        return if (abs(target - current) < abs(target - before) - EPSILON) TrendTone.Good else TrendTone.Neutral
    }

    companion object {
        private const val EPSILON = 1e-9

        /** Físico: peso y grasa, mejor bajar; músculo, mejor subir. */
        fun physical(metric: GoalMetric, goal: Double?): TrendRule = TrendRule(goal, higherIsBetter = metric == GoalMetric.Muscle)

        /** Fuerza: mejor subir. */
        fun strength(goal: Double?): TrendRule = TrendRule(goal, higherIsBetter = true)
    }
}

/** Verde (`content/success`) o gris (`content/secondary`). */
@Composable
internal fun TrendTone.color(): Color = when (this) {
    TrendTone.Good -> HbTheme.colors.contentSuccess
    TrendTone.Neutral -> HbTheme.colors.contentSecondary
}
