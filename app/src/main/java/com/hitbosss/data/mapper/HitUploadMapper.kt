package com.hitbosss.data.mapper

import com.hitbosss.data.remote.dto.v2.CreateHitResponseDto
import com.hitbosss.data.remote.dto.v2.HitDetailDto
import com.hitbosss.data.remote.dto.v2.UploadInfoDto
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/** Respuesta de `POST /v2/hits`: pendiente (hay que subir el vídeo) o ya publicado (repetición de un Hit publicado). */
sealed interface CreateHitOutcome {
    data class Pending(val hitId: Int, val upload: UploadInfoDto) : CreateHitOutcome
    data class Published(val detail: HitDetailDto) : CreateHitOutcome
}

/**
 * Separa el `oneOf` de `createHit` por `status` (`pending` → `CreateHitResponse`, `published` → `HitDetail`). Otro
 * valor o un cuerpo que no encaja → [SerializationException].
 */
fun JsonObject.toCreateHitOutcome(json: Json): CreateHitOutcome =
    when (val status = (get("status") as? JsonPrimitive)?.takeIf { it.isString }?.content) {
        "pending" -> json.decodeFromJsonElement(CreateHitResponseDto.serializer(), this)
            .let { CreateHitOutcome.Pending(it.hitId, it.upload) }
        "published" -> CreateHitOutcome.Published(json.decodeFromJsonElement(HitDetailDto.serializer(), this))
        else -> throw SerializationException("createHit: unknown status '$status'")
    }
