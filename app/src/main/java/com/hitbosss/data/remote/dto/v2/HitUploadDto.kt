package com.hitbosss.data.remote.dto.v2

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// Subida de HITs v2 (`createHit`, `renewUploadUrl`, `completeHit`). La respuesta 200 de `createHit` es `oneOf`
// (`CreateHitResponse` o `HitDetail`): llega como `JsonObject` y la separa `toCreateHitOutcome()` por `status`.

/** `CreateHitRequest`: el desglose (`load`) en `unit`; `trainingId` solo al convertir un registro (F5.8). */
@Serializable
data class CreateHitRequestDto(
    val clientHitId: String,
    val sport: String,
    val exercise: String,
    val unit: String? = null,
    val load: List<LoadInputDto>,
    val performedAt: Long,
    val segments: SegmentsDto,
    val video: VideoInputDto,
    val trainingId: Long? = null,
)

/** `LoadInputItem`: `{type, weight}` con el peso en la unidad de la petición. */
@Serializable
data class LoadInputDto(val type: String, val weight: Double)

/** `VideoInput`: `sizeBytes` = tamaño exacto del fichero que se va a subir (va firmado en la URL). */
@Serializable
data class VideoInputDto(val contentType: String, val sizeBytes: Long, val durationSeconds: Double)

/** `CreateHitResponse` (201, y 200 si sigue pendiente). */
@Serializable
data class CreateHitResponseDto(val hitId: Int, val status: String, val upload: UploadInfoDto)

/** `UploadUrlResponse`. */
@Serializable
data class UploadUrlResponseDto(val upload: UploadInfoDto)

/**
 * `UploadInfo`: URL firmada (**no se loguea**), método (`PUT`), las cabeceras que hay que mandar tal cual
 * (`Content-Type`, `Content-Length`) y cuándo caduca (Unix s).
 */
@Serializable
data class UploadInfoDto(
    val url: String,
    val method: String = "PUT",
    val headers: Map<String, String> = emptyMap(),
    val expiresAt: Long,
) {
    // La URL lleva la firma: que no salga en un log por un `toString()` accidental.
    override fun toString(): String = "UploadInfoDto(method=$method, headers=$headers, expiresAt=$expiresAt)"
}

/** `UnitBody` de `completeHit`: solo cambia la unidad de la respuesta. */
@Serializable
data class UnitBodyDto(@SerialName("unit") val unit: String? = null)
