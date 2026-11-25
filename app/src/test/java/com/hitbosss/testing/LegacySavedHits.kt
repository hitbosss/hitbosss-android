package com.hitbosss.testing

import android.content.Context
import com.hitbosss.core.upload.SavedHit
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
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

    private val JSON = Json { ignoreUnknownKeys = true }

    fun dir(context: Context) = File(context.filesDir, "saved_hits")

    /** Escribe el índice de la 3.x y un vídeo de mentira por HIT. */
    fun write(context: Context) {
        val dir = dir(context).apply { mkdirs() }
        File(dir, "index.json").writeText(INDEX_JSON)
        listOf("hit_1.mp4", "hit_2.mp4", "hit_3.mp4").forEach { File(dir, it).writeBytes(byteArrayOf(0, 1, 2)) }
    }

    /** Lo que queda en el índice de la 3.x (vacío si ya no existe). */
    fun read(context: Context): List<SavedHit> {
        val index = File(dir(context), "index.json")
        if (!index.exists()) return emptyList()
        return JSON.decodeFromString(ListSerializer(SavedHit.serializer()), index.readText())
    }

    fun clear(context: Context) {
        dir(context).deleteRecursively()
    }
}
