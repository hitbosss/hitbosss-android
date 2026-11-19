package com.hitbosss.data.mapper

import com.hitbosss.data.remote.dto.v2.OfficialHitRefDto
import com.hitbosss.data.remote.dto.v2.PageDto
import com.hitbosss.data.remote.dto.v2.RankingResponseDto
import com.hitbosss.data.remote.dto.v2.RankingRowDto
import com.hitbosss.data.remote.dto.v2.RankingSummaryDto
import com.hitbosss.data.remote.dto.v2.RankingSummaryItemDto
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.Level
import com.hitbosss.domain.model.OfficialHit
import com.hitbosss.domain.model.RankingPage
import com.hitbosss.domain.model.RankingRow
import com.hitbosss.domain.model.RankingSummaryItem

// Ranking v2 → dominio. Nada se recalcula (puesto, total, HitPoints y niveles son los del servidor).

/** Página + `me`. Las filas que no se pueden pintar se descartan (con aviso en el log); `total` es el del servidor. */
fun RankingResponseDto.toDomain(): RankingPage = RankingPage(
    rows = PageDto(items = items, total = total, offset = offset, limit = limit).toDomain { it.toDomain() },
    me = me?.toDomain(),
)

/**
 * `null` (fila descartada) sin puesto válido, usuario, total en una unidad conocida o HitPoints. Un nivel
 * desconocido queda en `null` y un HIT de `official` con un ejercicio que la app no conoce se quita de [RankingRow.hits].
 */
fun RankingRowDto.toDomain(): RankingRow? {
    val position = position?.takeIf { it >= 1 } ?: return null
    return RankingRow(
        position = position,
        user = user?.toDomain() ?: return null,
        total = total?.toDomain() ?: return null,
        hitPoints = hitPoints ?: return null,
        levelWeight = Level.fromApi(levelWeight),
        levelHitPoints = Level.fromApi(levelHitPoints),
        hitId = hitId,
        hits = hits.mapNotNull { it.toDomain() },
    )
}

private fun OfficialHitRefDto.toDomain(): OfficialHit? {
    val exercise = ExerciseId.fromApi(exercise)?.takeIf { it != ExerciseId.Official } ?: return null
    return OfficialHit(exercise, hitId ?: return null)
}

/** En el orden del servidor (`official` al final); sin los ejercicios que la app no conoce. */
fun RankingSummaryDto.toDomain(): List<RankingSummaryItem> = items.mapNotNull { it.toDomain() }

private fun RankingSummaryItemDto.toDomain(): RankingSummaryItem? {
    val exercise = ExerciseId.fromApi(exercise) ?: return null
    return RankingSummaryItem(exercise, total ?: return null)
}
