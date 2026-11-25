package com.hitbosss.presentation.feature.settings

import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.HitRankStatus
import com.hitbosss.domain.model.HitSummary
import com.hitbosss.domain.model.Sport
import com.hitbosss.domain.model.Weight
import com.hitbosss.domain.model.WeightUnit

/** Hits ocultos de ejemplo (el primero, el del ejemplo del OpenAPI `listHiddenHits`), sin vídeo: la miniatura va vacía. */
internal object HiddenHitsTestData {
    private fun hit(id: Int, sport: Sport, exercise: ExerciseId, kg: Double, at: Long) = HitSummary(
        hitId = id,
        sport = sport,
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
        hit(790, Sport.Powerlifting, ExerciseId.Deadlift, 180.0, 1_785_398_400),
        hit(764, Sport.Powerlifting, ExerciseId.Squat, 147.5, 1_784_102_400),
        hit(731, Sport.Powerlifting, ExerciseId.BenchPress, 100.0, 1_782_806_400),
        hit(702, Sport.Crossfit, ExerciseId.Snatch, 72.5, 1_781_510_400),
    )

    val loaded = HiddenHitsUiState(loading = false, hits = hits, total = hits.size)
}
