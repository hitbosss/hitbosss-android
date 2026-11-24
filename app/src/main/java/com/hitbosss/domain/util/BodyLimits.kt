package com.hitbosss.domain.util

import com.hitbosss.domain.model.MeasureSystem

/**
 * Límites de los campos de Progreso › Físico (metrics-physical.md H6: los de la 3.x, pendientes de confirmar). El
 * servidor solo exige un número > 0; fuera de estos rangos la app no deja guardar (B45). Peso y masa muscular en kg o
 * lbs y altura en cm o in, según el sistema del usuario; la grasa, en %.
 */
object BodyLimits {

    fun weight(system: MeasureSystem): ClosedFloatingPointRange<Double> = when (system) {
        MeasureSystem.Metric -> 45.0..200.0
        MeasureSystem.Imperial -> 99.0..441.0
    }

    fun height(system: MeasureSystem): ClosedFloatingPointRange<Double> = when (system) {
        MeasureSystem.Metric -> 130.0..230.0
        MeasureSystem.Imperial -> 51.0..90.0
    }

    /** Masa muscular: al menos 5 kg (11 lb) y como mucho el peso máximo. */
    fun muscle(system: MeasureSystem): ClosedFloatingPointRange<Double> = when (system) {
        MeasureSystem.Metric -> 5.0..200.0
        MeasureSystem.Imperial -> 11.0..441.0
    }

    val fatPercent: ClosedFloatingPointRange<Double> = 1.0..70.0
}
