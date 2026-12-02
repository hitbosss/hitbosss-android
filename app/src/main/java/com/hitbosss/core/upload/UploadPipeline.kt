package com.hitbosss.core.upload

import com.hitbosss.core.RefreshCoordinator
import com.hitbosss.core.network.ApiError
import com.hitbosss.core.network.parseApiError
import com.hitbosss.core.network.toApiError
import com.hitbosss.data.mapper.CreateHitOutcome
import com.hitbosss.data.mapper.toCreateHitOutcome
import com.hitbosss.data.mapper.toDomain
import com.hitbosss.data.remote.HitbosssApiV2
import com.hitbosss.data.remote.dto.v2.CreateHitRequestDto
import com.hitbosss.data.remote.dto.v2.HitDetailDto
import com.hitbosss.data.remote.dto.v2.LoadInputDto
import com.hitbosss.data.remote.dto.v2.SegmentsDto
import com.hitbosss.data.remote.dto.v2.UnitBodyDto
import com.hitbosss.data.remote.dto.v2.UploadInfoDto
import com.hitbosss.data.remote.dto.v2.VideoInputDto
import com.hitbosss.domain.model.HitDetail
import com.hitbosss.domain.repository.AuthRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import retrofit2.HttpException
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import javax.inject.Inject
import javax.inject.Named
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** Cómo acaba una pasada de [UploadPipeline]; el worker (F5.2b) lo traduce a `Result`. */
sealed interface UploadOutcome {
    /** Publicado: el `meta` guarda el `HitDetail` y el vídeo local ya está borrado. [detail] `null` si no se pudo leer. */
    data class Published(val hit: PendingHit, val detail: HitDetail?) : UploadOutcome

    /** El usuario tiene que corregir algo (peso corporal, desglose, tamaño): sin reintento automático. */
    data class NeedsAction(val hit: PendingHit) : UploadOutcome

    /** Fallo pasajero (red, 5xx, 429, S3 que aún no tiene el vídeo): reintentar con espera; el estado dice por dónde seguir. */
    data class Retry(val hit: PendingHit) : UploadOutcome

    /** Fallo que no se arregla reintentando solo; el Hit queda en Hits pendientes. */
    data class Failed(val hit: PendingHit) : UploadOutcome

    /** Cancelado por el usuario (la copia local se queda). */
    data class Cancelled(val hit: PendingHit) : UploadOutcome

    /** No se ha hecho nada. */
    data class Skipped(val reason: SkipReason) : UploadOutcome
}

enum class SkipReason {
    /** No hay ese Hit en el almacén. */
    NotFound,

    /** El Hit es de otra cuenta, o no hay sesión: nunca se sube con la cuenta equivocada (01-architecture §7). */
    OtherUser,

    /** Está en un estado que no se sube solo (borrador, necesita corrección, fallido, cancelado): hay que encolarlo. */
    NotQueued,
}

/**
 * Pasos de la subida (01-architecture §5) sobre un [PendingHit] del [PendingHitStore], cada uno idempotente y con el
 * estado guardado **antes** de seguir: si el proceso muere, la siguiente pasada retoma por `state`.
 *
 * `Queued` → exportar/remuxar (fija `sizeBytes` y duración del fichero final) → `Creating` (`POST /v2/hits`, mismo
 * `clientHitId`) → `Uploading` (`PUT` a la URL firmada con el cliente S3) → `Completing` (`POST /complete`) →
 * `Published` (guarda el `HitDetail` y **solo entonces** borra el vídeo). La URL firmada no se guarda en disco: al
 * retomar en `Uploading` se pide otra (`upload-url`).
 *
 * Ficheros: `video.mp4` es la grabación hasta que hay `video` en el `meta`; desde ahí es el fichero final. El export se
 * escribe en un temporal, se renombra a `final.mp4`, se guarda el `meta` y después `final.mp4` pasa a `video.mp4`:
 * en ningún momento falta un vídeo completo ni se recorta dos veces.
 *
 * Se llama desde un hilo de fondo (las escrituras del almacén son bloqueantes y pequeñas); una pasada a la vez por Hit.
 */
class UploadPipeline @Inject constructor(
    private val store: PendingHitStore,
    private val api: HitbosssApiV2,
    private val json: Json,
    @Named("s3") private val s3: OkHttpClient,
    private val exporter: VideoExporter,
    private val auth: AuthRepository,
    private val refresh: RefreshCoordinator,
) {
    /** Unix s; se cambia en los tests. */
    internal var clock: () -> Long = { System.currentTimeMillis() / 1000 }

    /** Espera entre reintentos de `complete` con `RANK_VIDEO_NOT_RECEIVED`. */
    internal var videoNotReceivedDelayMs: Long = 3_000

    /**
     * Una pasada completa sobre el Hit [clientHitId]. [onProgress] recibe la fracción (0–1) de bytes del `PUT`
     * entregados a la red (el 100 % de verdad es [UploadOutcome.Published]).
     */
    suspend fun run(clientHitId: String, onProgress: (Float) -> Unit = {}): UploadOutcome {
        val stored = store.get(clientHitId) ?: return UploadOutcome.Skipped(SkipReason.NotFound)
        if (stored.uid != auth.currentUser()?.uid) return UploadOutcome.Skipped(SkipReason.OtherUser)
        if (stored.state == PendingHitState.Published) return finalize(stored, stored.published)
        if (stored.state !in RUNNABLE) return UploadOutcome.Skipped(SkipReason.NotQueued)
        return try {
            // El aviso de mantenimiento de la pasada anterior no se arrastra: si esta acaba en `Retry` sin error propio
            // (disco), debe contar para el tope de reintentos del worker.
            val started = persist(clientHitId) {
                it.copy(attempts = it.attempts + 1, lastError = it.lastError.takeUnless { e -> e.isMaintenance() })
            }
            Pass(started, onProgress).execute()
        } catch (e: HitGone) {
            UploadOutcome.Skipped(SkipReason.NotFound)
        } catch (e: CancelledMeanwhile) {
            UploadOutcome.Cancelled(store.get(clientHitId) ?: stored)
        } catch (e: IOException) {
            // Disco (escribir el `meta`, mover el export): nada se ha borrado; se reintenta con espera.
            UploadOutcome.Retry(store.get(clientHitId) ?: stored)
        }
    }

    /**
     * Cancelar (UPL-09.A4): pasa a `Cancelled` (una pasada en curso se para en su siguiente escritura) y, si hay
     * pendiente en el servidor, `DELETE ?onlyPending=true` (**nunca** sin él: borraría un Hit publicado). La copia local
     * se queda. `RANK_HIT_NOT_PENDING` → ya estaba publicado. `HIT_NOT_FOUND` o sin red → se ignora.
     * Se llama **antes** de parar el trabajo (`UploadScheduler.cancel`): un `POST` en vuelo guarda su `hitId` igual.
     */
    suspend fun cancel(clientHitId: String): UploadOutcome {
        val stored = store.get(clientHitId) ?: return UploadOutcome.Skipped(SkipReason.NotFound)
        if (stored.uid != auth.currentUser()?.uid) return UploadOutcome.Skipped(SkipReason.OtherUser)
        if (stored.state == PendingHitState.Published) return finalize(stored, stored.published)
        val cancelled = store.update(clientHitId) { it.copy(state = PendingHitState.Cancelled) }
            ?: return UploadOutcome.Skipped(SkipReason.NotFound)
        val hitId = cancelled.hitId ?: return UploadOutcome.Cancelled(cancelled)
        val error: ApiError? = try {
            val response = api.deleteHit(hitId, onlyPending = true)
            if (response.isSuccessful) null
            else parseApiError(response.code(), runCatching { response.errorBody()?.string() }.getOrNull())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null // sin red: el barrido del servidor lo limpia; reintentar con el mismo `clientHitId` lo reactiva
        }
        if (error?.errorCode != NOT_PENDING) return UploadOutcome.Cancelled(cancelled)
        // Se publicó antes de cancelar: manda el servidor.
        return try {
            val detail = api.getHit(hitId, cancelled.unit)
            if (detail.status == PUBLISHED) finalize(cancelled, detail)
            else UploadOutcome.Cancelled(cancelled)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Publicado pero sin leerlo: `Completing` hace que la siguiente pasada lo recoja (`complete` es idempotente).
            UploadOutcome.Retry(store.update(clientHitId) { it.copy(state = PendingHitState.Completing) } ?: cancelled)
        }
    }

    /**
     * «Borrar» de Hits pendientes (UPL-14.4): borra vídeo y `meta` del móvil **antes** de nada (una pasada en curso se
     * para en su siguiente escritura; un `POST` en vuelo cancela él mismo el pendiente que cree) y después, si había
     * pendiente en el servidor, `DELETE ?onlyPending=true` sin mirar la respuesta (404/409/sin red se ignoran; **nunca**
     * sin `onlyPending`: borraría un Hit publicado, API·D24). `false` si no existe o es de otra cuenta.
     */
    suspend fun discard(clientHitId: String): Boolean {
        val stored = store.get(clientHitId) ?: return false
        if (stored.uid != auth.currentUser()?.uid) return false
        store.delete(clientHitId)
        stored.hitId?.let { cancelOnServer(it) }
        return true
    }

    /** `DELETE ?onlyPending=true` sin mirar la respuesta (404/409/sin red se ignoran, como en «Borrar»). */
    private suspend fun cancelOnServer(hitId: Int) {
        try {
            api.deleteHit(hitId, onlyPending = true)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // El barrido de 14 días del servidor lo limpia.
        }
    }

    /** Estado y URL de una pasada. */
    private inner class Pass(private var hit: PendingHit, private val onProgress: (Float) -> Unit) {
        private val id = hit.clientHitId
        private var upload: UploadInfoDto? = null

        suspend fun execute(): UploadOutcome {
            promoteFinal(id)
            repeat(MAX_STEPS) {
                if (hit.video == null && hit.state in AFTER_PREPARE) hit = persist(id) { it.copy(state = PendingHitState.Queued) }
                val step = when (hit.state) {
                    PendingHitState.Queued -> prepare()
                    PendingHitState.Creating -> create()
                    PendingHitState.Uploading -> putVideo()
                    PendingHitState.Completing -> complete()
                    PendingHitState.Published -> return finalize(hit, hit.published)
                    else -> return UploadOutcome.Skipped(SkipReason.NotQueued)
                }
                when (step) {
                    is Step.Next -> hit = step.hit
                    is Step.Done -> return step.outcome
                }
            }
            // Un bucle (p. ej. expirado → crear → expirado): se para y lo reintenta el worker con espera.
            return retry(hit, PendingError(message = "too many steps"))
        }

        /** Paso 1: exportar con el recorte guardado. Fija `sizeBytes` y duración del fichero **final**. */
        private suspend fun prepare(): Step {
            val video = store.videoFile(id)
            if (!video.exists()) return Step.Done(failed(hit, PendingError(message = "local video missing")))
            var current = hit
            if (current.video == null) {
                val dir = store.dir(id)
                val tmp = File(dir, EXPORT_TMP).apply { delete() }
                val exported = try {
                    exporter.export(video, current.trim, tmp)
                } catch (e: IOException) {
                    tmp.delete()
                    return Step.Done(failed(current, PendingError(message = "export failed")))
                }
                if (!tmp.exists() || tmp.length() == 0L) {
                    return Step.Done(failed(current, PendingError(message = "export failed")))
                }
                val final = File(dir, FINAL)
                Files.move(tmp.toPath(), final.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
                current = persist(id) {
                    it.copy(video = PendingVideo(CONTENT_TYPE, final.length(), exported.durationSeconds), trim = null)
                }
                promoteFinal(id)
            }
            val size = store.videoFile(id).length()
            if (size != current.video?.sizeBytes) {
                current = persist(id) { it.copy(video = it.video?.copy(sizeBytes = size)) }
            }
            if (size > MAX_VIDEO_BYTES) {
                return Step.Done(needsAction(current, PendingError(PAYLOAD_TOO_LARGE)))
            }
            return Step.Next(persist(id) { it.copy(state = PendingHitState.Creating) })
        }

        /** Paso 2: `POST /v2/hits` con el mismo `clientHitId` (idempotente). */
        private suspend fun create(): Step {
            val segments = hit.segments
                ?: return Step.Done(needsAction(hit, PendingError(message = "segments missing")))
            val video = requireNotNull(hit.video)
            val request = CreateHitRequestDto(
                clientHitId = hit.clientHitId,
                sport = hit.sport,
                exercise = hit.exercise,
                unit = hit.unit,
                load = hit.load.map { LoadInputDto(it.type, it.weight) },
                performedAt = hit.performedAt,
                segments = SegmentsDto(segments.weighInStart, segments.weighInEnd, segments.liftStart),
                video = VideoInputDto(video.contentType, video.sizeBytes, video.durationSeconds),
                trainingId = hit.trainingId,
            )
            // Sin cancelación desde el POST hasta guardar el `hitId` (y cancelarlo en el servidor si toca): si el
            // trabajo se para con el POST en vuelo (Cancelar, el sistema), el pendiente que se cree no queda huérfano.
            return withContext(NonCancellable) { createAndRecord(request) }
        }

        private suspend fun createAndRecord(request: CreateHitRequestDto): Step {
            val outcome = try {
                api.createHit(request).toCreateHitOutcome(json)
            } catch (e: Exception) {
                val problem = problem(e)
                return Step.Done(
                    if (problem.api?.errorCode in NEEDS_ACTION) needsAction(hit, problem.error)
                    else settle(hit, problem),
                )
            }
            return when (outcome) {
                is CreateHitOutcome.Pending -> {
                    upload = outcome.upload
                    // El `hitId` se guarda aunque el usuario haya cancelado (o borrado) durante el POST: si no, el
                    // pendiente se quedaría huérfano en el servidor. En ese caso se cancela allí también.
                    val saved = store.update(id) {
                        if (it.state == PendingHitState.Cancelled) it.copy(hitId = outcome.hitId)
                        else it.copy(hitId = outcome.hitId, state = PendingHitState.Uploading, lastError = null)
                    }
                    if (saved == null || saved.state == PendingHitState.Cancelled) {
                        cancelOnServer(outcome.hitId)
                        throw if (saved == null) HitGone() else CancelledMeanwhile()
                    }
                    Step.Next(saved)
                }
                is CreateHitOutcome.Published -> Step.Done(finalize(hit, outcome.detail))
            }
        }

        /** Paso 3: `PUT` a la URL firmada. 403/400 de S3 (caducada) → URL nueva y otro `PUT`, una vez. */
        private suspend fun putVideo(): Step {
            val hitId = hit.hitId ?: return Step.Next(persist(id) { it.copy(state = PendingHitState.Creating) })
            var renewedAfterRejection = false
            while (true) {
                val target = upload?.takeIf { it.expiresAt > clock() + EXPIRY_MARGIN_S }
                    ?: when (val renewed = renew(hitId)) {
                        is Renewal.Ok -> renewed.upload
                        is Renewal.Stop -> return renewed.step
                    }
                upload = target
                // El tamaño va firmado: si no es el del fichero, S3 daría 403 en bucle. Una repetición de `POST /hits`
                // con el pendiente vivo conserva los datos del primero, así que recrear no lo arregla.
                val signedLength = target.headers.entries
                    .firstOrNull { it.key.equals(CONTENT_LENGTH_HEADER, true) }?.value?.trim()?.toLongOrNull()
                val fileLength = store.videoFile(id).length()
                if (signedLength != null && signedLength != fileLength) {
                    return Step.Done(
                        failed(hit, PendingError(message = "$SIGNED_SIZE_MISMATCH $signedLength != file $fileLength")),
                    )
                }
                val code = try {
                    put(target, store.videoFile(id), requireNotNull(hit.video).contentType)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: IOException) {
                    return Step.Done(retry(hit, PendingError(message = "S3 ${e.javaClass.simpleName}")))
                }
                when {
                    code in 200..299 -> return Step.Next(
                        persist(id) { it.copy(state = PendingHitState.Completing, lastError = null) },
                    )
                    (code == 403 || code == 400) && !renewedAfterRejection -> {
                        renewedAfterRejection = true
                        upload = null
                    }
                    code == 403 || code == 400 || code.isTransient() ->
                        return Step.Done(retry(hit, PendingError(message = "S3 HTTP $code")))
                    else -> return Step.Done(failed(hit, PendingError(message = "S3 HTTP $code")))
                }
            }
        }

        private suspend fun renew(hitId: Int): Renewal {
            val problem = try {
                return Renewal.Ok(api.renewUploadUrl(hitId).upload)
            } catch (e: Exception) {
                problem(e)
            }
            return Renewal.Stop(
                when (problem.api?.errorCode) {
                    NOT_PENDING -> fetchPublished(hitId)
                    EXPIRED, HIT_NOT_FOUND -> recreate()
                    else -> Step.Done(settle(hit, problem))
                },
            )
        }

        /** Paso 4: `POST /complete`. `RANK_VIDEO_NOT_RECEIVED` → espera y reintenta; si sigue, vuelve a subir. */
        private suspend fun complete(): Step {
            val hitId = hit.hitId ?: return recreate()
            var lastError = PendingError(VIDEO_NOT_RECEIVED)
            for (attempt in 0..VIDEO_NOT_RECEIVED_RETRIES) {
                if (attempt > 0) delay(videoNotReceivedDelayMs)
                val detail = try {
                    api.completeHit(hitId, UnitBodyDto(hit.unit))
                } catch (e: Exception) {
                    val problem = problem(e)
                    when (problem.api?.errorCode) {
                        VIDEO_NOT_RECEIVED -> {
                            lastError = problem.error
                            continue
                        }
                        NOT_PENDING -> return fetchPublished(hitId)
                        EXPIRED, HIT_NOT_FOUND -> return recreate()
                        else -> return Step.Done(settle(hit, problem))
                    }
                }
                return if (detail.status == PUBLISHED) Step.Done(finalize(hit, detail))
                else Step.Done(retry(hit, PendingError(message = "complete status ${detail.status}")))
            }
            // El `PUT` no llegó: la siguiente pasada vuelve a subir (URL nueva) y a completar.
            return Step.Done(retry(hit, lastError, PendingHitState.Uploading))
        }

        /** `RANK_HIT_NOT_PENDING`: el servidor ya lo publicó → `GET /hits/{id}`. */
        private suspend fun fetchPublished(hitId: Int): Step {
            val detail = try {
                api.getHit(hitId, hit.unit)
            } catch (e: Exception) {
                val problem = problem(e)
                return Step.Done(
                    if (problem.api?.errorCode == HIT_NOT_FOUND) failed(hit, problem.error)
                    else settle(hit, problem, PendingHitState.Completing),
                )
            }
            return if (detail.status == PUBLISHED) Step.Done(finalize(hit, detail))
            else Step.Done(retry(hit, PendingError(message = "hit status ${detail.status}"), PendingHitState.Completing))
        }

        /** `RANK_HIT_EXPIRED` (o cancelado en el servidor): crear de nuevo con el mismo `clientHitId`, sin avisar. */
        private fun recreate(): Step {
            upload = null
            return Step.Next(persist(id) { it.copy(state = PendingHitState.Creating) })
        }

        /** `PUT` con el cliente S3: solo las cabeceras firmadas; `Content-Type`/`Content-Length` los pone el cuerpo. */
        private suspend fun put(target: UploadInfoDto, file: File, fallbackType: String): Int {
            if (!file.exists()) throw IOException("local video missing")
            val signedType = target.headers.entries.firstOrNull { it.key.equals(CONTENT_TYPE_HEADER, true) }?.value
            val body = S3PutBody(file, (signedType ?: fallbackType).toMediaType()) { written, total ->
                if (total > 0) onProgress((written.toDouble() / total).toFloat().coerceIn(0f, 1f))
            }
            val request = Request.Builder().url(target.url).apply {
                target.headers.forEach { (name, value) -> if (name.lowercase() !in BODY_HEADERS) header(name, value) }
            }.put(body).build()
            return s3.newCall(request).await().use { it.code }
        }
    }

    private sealed interface Step {
        data class Next(val hit: PendingHit) : Step
        data class Done(val outcome: UploadOutcome) : Step
    }

    private sealed interface Renewal {
        data class Ok(val upload: UploadInfoDto) : Renewal
        data class Stop(val step: Step) : Renewal
    }

    /** Un fallo de una llamada al API, leído una sola vez (el cuerpo de error solo se puede leer una vez). */
    private class Problem(val api: ApiError?, val transient: Boolean, val error: PendingError)

    private fun problem(e: Exception): Problem {
        if (e is CancellationException) throw e
        if (e is HttpException) {
            val api = e.toApiError()
            val status = api?.httpStatus ?: e.code()
            return Problem(api, status.isTransient(), PendingError(api?.errorCode, api?.serverMessage ?: "HTTP $status"))
        }
        // Red (IOException) o respuesta que no se entiende: pasajero, se reintenta con espera.
        return Problem(null, true, PendingError(message = e.javaClass.simpleName))
    }

    private fun settle(hit: PendingHit, problem: Problem, state: PendingHitState = hit.state): UploadOutcome =
        if (problem.transient) retry(hit, problem.error, state) else failed(hit, problem.error)

    private fun retry(hit: PendingHit, error: PendingError, state: PendingHitState = hit.state) =
        UploadOutcome.Retry(persist(hit.clientHitId) { it.copy(state = state, lastError = error) })

    private fun failed(hit: PendingHit, error: PendingError) =
        UploadOutcome.Failed(persist(hit.clientHitId) { it.copy(state = PendingHitState.Failed, lastError = error) })

    private fun needsAction(hit: PendingHit, error: PendingError) =
        UploadOutcome.NeedsAction(persist(hit.clientHitId) { it.copy(state = PendingHitState.NeedsAction, lastError = error) })

    /**
     * Paso 5: guarda el `HitDetail` y `Published` y **después** borra el vídeo (y los temporales). Sin el detalle (un
     * `Published` antiguo) solo limpia. No mira si se canceló: si el servidor lo publicó, está publicado. La primera
     * vez (no al repetir la pasada de uno ya `Published`) invalida ranking y perfil ([RefreshCoordinator]).
     */
    private fun finalize(hit: PendingHit, detail: HitDetailDto?): UploadOutcome.Published {
        val id = hit.clientHitId
        val newlyPublished = store.get(id)?.state != PendingHitState.Published
        val saved = store.update(id) {
            it.copy(
                state = PendingHitState.Published,
                hitId = detail?.hitId ?: it.hitId,
                published = detail ?: it.published,
                lastError = null,
            )
        } ?: hit
        store.deleteVideo(id)
        File(store.dir(id), FINAL).delete()
        File(store.dir(id), EXPORT_TMP).delete()
        // Cambian el ranking y el perfil del usuario: los que estén abiertos recargan (UPL-09.10). Una vez por Hit.
        if (newlyPublished) refresh.onHitUploaded()
        return UploadOutcome.Published(saved, saved.published?.let { runCatching { it.toDomain() }.getOrNull() })
    }

    /** `final.mp4` (export ya anotado en el `meta`) pasa a ser `video.mp4`. Atómico. */
    private fun promoteFinal(id: String) {
        val final = File(store.dir(id), FINAL)
        if (!final.exists() || store.get(id)?.video == null) return
        Files.move(
            final.toPath(),
            store.videoFile(id).toPath(),
            StandardCopyOption.ATOMIC_MOVE,
            StandardCopyOption.REPLACE_EXISTING,
        )
    }

    /** Escribe el `meta` salvo que el usuario lo haya cancelado (o borrado) mientras tanto. */
    private fun persist(id: String, transform: (PendingHit) -> PendingHit): PendingHit {
        var cancelled = false
        val next = store.update(id) { current ->
            if (current.state == PendingHitState.Cancelled) current.also { cancelled = true } else transform(current)
        } ?: throw HitGone()
        if (cancelled) throw CancelledMeanwhile()
        return next
    }

    private class HitGone : RuntimeException()
    private class CancelledMeanwhile : RuntimeException()

    companion object {
        const val FINAL = "final.mp4"
        const val EXPORT_TMP = "export.tmp.mp4"
        const val CONTENT_TYPE = "video/mp4"

        /**
         * Principio del `lastError.message` de un `Failed` porque el tamaño firmado no es el del fichero: el pendiente
         * del servidor conserva los datos del primer `POST`, así que el reintento manual lo cancela antes
         * ([UploadScheduler.retry]) para que el siguiente `POST` lo reactive con los de ahora.
         */
        const val SIGNED_SIZE_MISMATCH = "signed size"

        /** API·D10: el servidor rechaza más de 200 MB con `PAYLOAD_TOO_LARGE`; la app no llega a pedirlo. */
        const val MAX_VIDEO_BYTES = 200L * 1024 * 1024

        private const val MAX_STEPS = 12
        private const val VIDEO_NOT_RECEIVED_RETRIES = 3
        /** Una URL a punto de caducar se renueva antes de empezar a subir. */
        private const val EXPIRY_MARGIN_S = 60

        private const val PUBLISHED = "published"
        private const val NOT_PENDING = "RANK_HIT_NOT_PENDING"
        private const val EXPIRED = "RANK_HIT_EXPIRED"
        private const val VIDEO_NOT_RECEIVED = "RANK_VIDEO_NOT_RECEIVED"
        private const val HIT_NOT_FOUND = "HIT_NOT_FOUND"
        private const val PAYLOAD_TOO_LARGE = "PAYLOAD_TOO_LARGE"
        private val NEEDS_ACTION = setOf("USER_BODYWEIGHT_REQUIRED", "RANK_LOAD_INVALID", PAYLOAD_TOO_LARGE)

        private const val CONTENT_TYPE_HEADER = "Content-Type"
        private const val CONTENT_LENGTH_HEADER = "Content-Length"
        private val BODY_HEADERS = setOf("content-type", "content-length", "host")

        private val RUNNABLE = setOf(
            PendingHitState.Queued,
            PendingHitState.Creating,
            PendingHitState.Uploading,
            PendingHitState.Completing,
        )
        private val AFTER_PREPARE = setOf(PendingHitState.Creating, PendingHitState.Uploading, PendingHitState.Completing)

        private fun Int.isTransient() = this == 408 || this == 429 || this >= 500
    }
}

/** `enqueue` que se cancela con la corrutina (un `PUT` largo se corta al parar el trabajo). */
private suspend fun Call.await(): Response = suspendCancellableCoroutine { cont ->
    cont.invokeOnCancellation { cancel() }
    enqueue(object : Callback {
        override fun onResponse(call: Call, response: Response) {
            if (cont.isActive) cont.resume(response) else response.close()
        }

        override fun onFailure(call: Call, e: IOException) {
            if (cont.isActive) cont.resumeWithException(e)
        }
    })
}
