package com.hitbosss.core.upload

import com.hitbosss.core.network.MaintenanceInterceptor
import com.hitbosss.data.remote.dto.v2.HitDetailDto
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.MeasureSystem
import com.hitbosss.domain.model.Sport
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Hit guardado en el móvil hasta que el servidor lo publica (A10, 01-architecture §5). Es el `meta.json` de
 * `filesDir/pending/<clientHitId>/`; el vídeo va al lado (`video.mp4`). Nombres de enums y pesos como en el API v2,
 * para que el worker los mande sin traducir. Sustituye al `SavedHit` de la 3.x.
 */
@Serializable
data class PendingHit(
    /** UUID creado al grabar: id local y clave de idempotencia de `POST /v2/hits`. */
    val clientHitId: String,
    /** Firebase uid del dueño: un Hit de otra cuenta en el mismo móvil nunca se lista ni se sube. */
    val uid: String,
    /** `Sport.apiName`. */
    val sport: String,
    /** `ExerciseId.apiName`. */
    val exercise: String,
    /** `MeasureSystem.apiName` (`metric`/`imperial`): unidad de [load]. */
    val unit: String,
    val load: List<PendingLoad> = emptyList(),
    /** Fecha de grabación, Unix s (A11, API·D5). */
    val performedAt: Long,
    /** Segundos del vídeo final; `null` hasta que el usuario los marca (los migrados de la 3.x). */
    val segments: PendingSegments? = null,
    /** Recorte que eligió la revisión sobre la grabación original; `null` = sin recortar. */
    val trim: PendingTrim? = null,
    /**
     * Datos del fichero final (tras exportar); `null` hasta que el worker lo prepara. Con `video != null`, `video.mp4`
     * ya es el fichero final y [trim] queda en `null` (el recorte ya está aplicado).
     */
    val video: PendingVideo? = null,
    /** Id del pendiente en el servidor, desde que `POST /v2/hits` responde. */
    val hitId: Int? = null,
    val state: PendingHitState = PendingHitState.Draft,
    val lastError: PendingError? = null,
    val attempts: Int = 0,
    /**
     * Pasadas automáticas que acabaron en un fallo pasajero **con red** (5xx, 429, vídeo no recibido…). Los
     * cortes de red no cuentan. Al llegar a `UploadWorker.MAX_NETWORK_RETRIES` el Hit pasa a `Failed`; el «Reintentar»
     * manual ([UploadScheduler.retry]) la pone a 0.
     */
    val networkRetries: Int = 0,
    /** El HIT publicado tal como lo dio el servidor (puesto, mejora, HitPoints): lo pinta «Hit publicado». */
    val published: HitDetailDto? = null,
    /**
     * Registro sin vídeo que este Hit convierte en Hit (UPL-13.1, F6.7): `trainingId` de `POST /v2/hits`. El servidor
     * lo borra al publicar el Hit (no se duplica el punto en la gráfica). `null` = Hit normal; los `meta.json`
     * guardados antes de este campo no lo traen y se leen así.
     */
    val trainingId: Long? = null,
    /** Viene de un `SavedHit` de la 3.x: hay que revisar segmentos y peso antes de subir (B38). */
    val migrated: Boolean = false,
    /** Unix s. */
    val createdAt: Long,
    /** Unix s. */
    val updatedAt: Long = createdAt,
) {
    val sportId: Sport? get() = Sport.fromApi(sport)
    val exerciseId: ExerciseId? get() = ExerciseId.fromApi(exercise)
    val measureSystem: MeasureSystem? get() = MeasureSystem.fromApi(unit)
}

/** Una entrada del desglose (`bar`, `plates`…) con el peso en la unidad del Hit. */
@Serializable
data class PendingLoad(val type: String, val weight: Double)

@Serializable
data class PendingSegments(val weighInStart: Double, val weighInEnd: Double, val liftStart: Double)

/** Inicio y fin, en segundos de la grabación original. */
@Serializable
data class PendingTrim(val start: Double, val end: Double)

@Serializable
data class PendingVideo(
    val contentType: String = "video/mp4",
    val sizeBytes: Long,
    val durationSeconds: Double,
)

@Serializable
data class PendingError(val errorCode: String? = null, val message: String? = null)

/** La última pasada acabó en un 503 `MAINTENANCE`: el API estaba en mantenimiento (F6.16), no es un fallo del Hit. */
fun PendingError?.isMaintenance(): Boolean = this?.errorCode == MaintenanceInterceptor.ERROR_CODE

/** Estados locales (01-architecture §5). Un valor desconocido al leer se lee como [Draft]: nunca se pierde el Hit. */
@Serializable
enum class PendingHitState {
    @SerialName("draft") Draft,
    @SerialName("queued") Queued,
    @SerialName("creating") Creating,
    @SerialName("uploading") Uploading,
    @SerialName("completing") Completing,
    @SerialName("published") Published,
    @SerialName("needs_action") NeedsAction,
    @SerialName("failed") Failed,
    /** Cancelado por el usuario: la copia local se queda en Hits pendientes (UPL-09.A4). */
    @SerialName("cancelled") Cancelled,
}

/** Los que sube el worker él solo, de `Queued` a `Completing` (tienen o deberían tener trabajo encolado). */
val PendingHitState.isActive: Boolean
    get() = this == PendingHitState.Queued || this == PendingHitState.Creating ||
        this == PendingHitState.Uploading || this == PendingHitState.Completing

/**
 * Los que esperan al usuario: salen en Hits pendientes (UPL-14.2) y cuentan en «Tienes {n} Hits sin subir» (UPL-14.1).
 * Los que se están subiendo no salen (la propuesta de UPL-14.2: el progreso va en la notificación).
 */
val PendingHitState.waitsForUser: Boolean
    get() = this == PendingHitState.Draft || this == PendingHitState.NeedsAction ||
        this == PendingHitState.Failed || this == PendingHitState.Cancelled
