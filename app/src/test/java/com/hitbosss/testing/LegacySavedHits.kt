package com.hitbosss.testing

import android.content.Context
import com.hitbosss.domain.model.Participation
import com.hitbosss.domain.model.HitDetail
import com.hitbosss.domain.model.MeasureSystem
import com.hitbosss.domain.model.ReportReason
import com.hitbosss.domain.repository.HitRepository
import com.hitbosss.domain.repository.UploadHitResult
import java.io.File

/**
 * `saved_hits/index.json` tal y como lo escribía la 3.x con Comunidad: un HIT de grupo, uno de evento y uno global
 * (los valores por defecto no se codificaban, así que `status` y los ids nulos no aparecen).
 */
object LegacySavedHits {
    const val GROUP_ID = "hit-group"
    const val EVENT_ID = "hit-event"
    const val GLOBAL_ID = "hit-global"

    val INDEX_JSON = """
        [
          {"id":"$GROUP_ID","videoFileName":"hit_1.mp4","userId":"uid-1","sport":"powerlifting","exercise":"squat",
           "lift":140.0,"unit":"kg","bodyWeightKg":80.0,"gender":"male","performedAt":1.5,
           "contextType":"group","groupId":7,"createdAt":1700000300,"clientRequestId":"req-group"},
          {"id":"$EVENT_ID","videoFileName":"hit_2.mp4","userId":"uid-1","sport":"powerlifting","exercise":"benchpress",
           "lift":100.0,"unit":"kg","bodyWeightKg":80.0,"gender":"male","performedAt":2.0,
           "contextType":"event","eventId":12,"createdAt":1700000200,"clientRequestId":"req-event","status":"uploading"},
          {"id":"$GLOBAL_ID","videoFileName":"hit_3.mp4","userId":"uid-1","sport":"powerlifting","exercise":"deadlift",
           "lift":180.0,"unit":"kg","bodyWeightKg":80.0,"gender":"male","performedAt":0.0,
           "contextType":"global","createdAt":1700000100}
        ]
    """.trimIndent()

    fun dir(context: Context) = File(context.filesDir, "saved_hits")

    /** Escribe el índice de la 3.x y un vídeo de mentira por HIT. */
    fun write(context: Context) {
        val dir = dir(context).apply { mkdirs() }
        File(dir, "index.json").writeText(INDEX_JSON)
        listOf("hit_1.mp4", "hit_2.mp4", "hit_3.mp4").forEach { File(dir, it).writeBytes(byteArrayOf(0, 1, 2)) }
    }

    fun clear(context: Context) {
        dir(context).deleteRecursively()
    }
}

/** HitRepository que solo atiende la subida y guarda los campos que recibe. */
class RecordingHitRepository : HitRepository {
    val uploads = mutableListOf<Map<String, String>>()

    override suspend fun uploadHit(
        videoFile: File,
        fields: Map<String, String>,
        onProgress: ((Float) -> Unit)?,
    ): Result<UploadHitResult> {
        synchronized(uploads) { uploads += fields }
        return Result.success(UploadHitResult(hitId = 1, videoUrl = "https://cdn.example/v.mp4"))
    }

    override suspend fun getHit(hitId: Int, unit: MeasureSystem?): Result<HitDetail> = error("no se usa")
    override suspend fun reportHit(hitId: Int, reason: ReportReason, comment: String?): Result<Unit> = error("no se usa")
    override suspend fun deleteHit(hitId: Int): Result<Unit> = error("no se usa")
    override suspend fun toggleHitVisibility(hitId: Int, hidden: Boolean): Result<Unit> = error("no se usa")
    override suspend fun getHiddenHits(unit: String): Result<List<Participation>> = error("no se usa")
    override suspend fun editHit(
        hitId: Int,
        performedAt: Double,
        videoFile: File?,
        onProgress: ((Float) -> Unit)?,
    ): Result<Unit> = error("no se usa")
}
