package com.hitbosss.domain.usecase

import com.hitbosss.domain.repository.HitRepository
import java.io.File
import javax.inject.Inject

class EditHitUseCase @Inject constructor(
    private val hitRepository: HitRepository,
) {
    /** performedAt = segundo del vídeo (pin). videoFile null => solo se actualiza performedAt. */
    suspend operator fun invoke(
        hitId: Int,
        performedAt: Double,
        videoFile: File?,
        onProgress: ((Float) -> Unit)? = null,
    ): Result<Unit> = hitRepository.editHit(hitId, performedAt, videoFile, onProgress)
}
