package com.hitbosss.domain.repository

import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.HitDetail
import com.hitbosss.domain.model.LoadPart
import com.hitbosss.domain.model.MeasureSystem
import com.hitbosss.domain.model.Participation
import com.hitbosss.domain.model.ReportReason
import java.io.File

data class UploadHitResult(
    val hitId: Int,
    val videoUrl: String,
)

interface HitRepository {
    /** Sube un hit: vídeo (fichero) + campos del formulario (multipart). onProgress: 0..1 de bytes subidos. */
    suspend fun uploadHit(
        videoFile: File,
        fields: Map<String, String>,
        onProgress: ((Float) -> Unit)? = null,
    ): Result<UploadHitResult>

    /**
     * Un HIT (`GET /v2/hits/{id}`): publicado o, si es tuyo, pendiente u oculto. [unit] `null` = el sistema de medida
     * del usuario (lo resuelve el servidor, A19). Fallos con su `errorCode`: `HIT_NOT_FOUND` (borrado, oculto o
     * pendiente de otro), `RATE_LIMITED`…
     */
    suspend fun getHit(hitId: Int, unit: MeasureSystem? = null): Result<HitDetail>

    /**
     * Desglose del último HIT publicado del usuario de la sesión en [exercise] (`GET /v2/me/last-load/{exercise}`), en
     * [unit] (`null` = el sistema del usuario): los valores iniciales de Subir Hit. `null` si no tiene ninguno.
     */
    suspend fun getLastLoad(exercise: ExerciseId, unit: MeasureSystem? = null): Result<List<LoadPart>?>

    /**
     * Denuncia un HIT ajeno (`POST /v2/hits/{id}/report`) con su motivo y, si hay, un comentario (≤ 1000; en blanco no
     * se manda). Fallos: `RANK_SELF_REPORT` (el propio), `HIT_NOT_FOUND`, `RANK_COMMENT_INVALID`…
     */
    suspend fun reportHit(hitId: Int, reason: ReportReason, comment: String? = null): Result<Unit>

    /** Elimina un hit propio. */
    suspend fun deleteHit(hitId: Int): Result<Unit>

    /** Oculta/muestra un hit propio (reversible; desaparece de ranking y perfil). */
    suspend fun toggleHitVisibility(hitId: Int, hidden: Boolean): Result<Unit>

    /** Lista los hits ocultos del usuario (misma forma que participations). */
    suspend fun getHiddenHits(unit: String): Result<List<Participation>>

    /**
     * Edita un hit propio: nuevo performedAt y, opcionalmente, un vídeo recortado
     * (si videoFile es null solo se actualiza performedAt). onProgress: 0..1 de bytes subidos.
     */
    suspend fun editHit(
        hitId: Int,
        performedAt: Double,
        videoFile: File?,
        onProgress: ((Float) -> Unit)? = null,
    ): Result<Unit>
}
