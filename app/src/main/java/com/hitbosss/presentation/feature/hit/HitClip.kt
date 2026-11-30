package com.hitbosss.presentation.feature.hit

import com.hitbosss.domain.model.Segments

/**
 * Tramo del vídeo de un Hit que se reproduce, en segundos del vídeo publicado: de [start] a [end] (`null`, hasta el
 * final).
 */
data class HitClip(val start: Double, val end: Double? = null)

/** Ver Hit (F15.22): del ejercicio (`liftStart`) al final; sin segundo del ejercicio (Hits antiguos), desde 0 (B50). */
fun Segments.liftClip(): HitClip = HitClip(start = liftStart.coerceAtLeast(0.0))

/**
 * Comprobar peso (F15.22): del principio hasta el ejercicio, donde se ven los discos; sin segundo del ejercicio (Hits
 * antiguos), el vídeo entero (B50).
 */
fun Segments.weighInClip(): HitClip = HitClip(start = 0.0, end = liftStart.takeIf { it > 0.0 })
