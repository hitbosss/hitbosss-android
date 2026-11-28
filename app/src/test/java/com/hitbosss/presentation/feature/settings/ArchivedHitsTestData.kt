package com.hitbosss.presentation.feature.settings

import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.HitRankStatus
import com.hitbosss.domain.model.HitSummary
import com.hitbosss.domain.model.Sport
import com.hitbosss.domain.model.Weight
import com.hitbosss.domain.model.WeightUnit

/**
 * Los 6 Hits archivados de Ajustes · 09.2 (pesos, ejercicios y fechas del Figma), sin vídeo: la miniatura va vacía.
 * Todos llegan como `beaten` (así los da `GET /v2/hits/hidden`; D1: un archivado no cuenta en el ranking), y el Figma
 * pinta los tres primeros «En ranking».
 */
internal object ArchivedHitsTestData {
    private fun hit(id: Int, exercise: ExerciseId, kg: Double, at: Long) = HitSummary(
        hitId = id,
        sport = Sport.Powerlifting,
        exercise = exercise,
        total = Weight(kg, WeightUnit.Kg),
        hitPoints = null,
        videoUrl = null,
        performedAt = at,
        publishedAt = at,
        status = HitRankStatus.Beaten,
        position = null,
        isHidden = true,
    )

    val hits = listOf(
        hit(812, ExerciseId.Squat, 215.0, 1_785_240_000),
        hit(806, ExerciseId.BenchPress, 147.5, 1_785_844_800),
        hit(799, ExerciseId.Deadlift, 262.5, 1_786_536_000),
        hit(790, ExerciseId.Squat, 205.0, 1_780_401_600),
        hit(764, ExerciseId.BenchPress, 140.0, 1_779_105_600),
        hit(731, ExerciseId.Deadlift, 250.0, 1_778_500_800),
    )

    val loaded = ArchivedHitsUiState(loading = false, hits = hits, total = hits.size)
}
