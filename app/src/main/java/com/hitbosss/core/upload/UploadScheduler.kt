package com.hitbosss.core.upload

import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequest
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.await
import androidx.work.workDataOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Programa la subida de cada Hit en WorkManager (A10, 01-architecture §5): un trabajo único `upload-<clientHitId>`
 * con [UploadWorker], red como restricción y backoff exponencial. La primera ejecución es *expedited* (si no queda
 * cuota, corre como trabajo normal).
 */
@Singleton
open class UploadScheduler @Inject constructor(
    private val workManager: WorkManager,
    private val pipeline: UploadPipeline,
    private val store: PendingHitStore,
) {
    /** Publicar: encola la subida; si ya hay un trabajo de ese Hit (en curso o esperando), se deja (`KEEP`). */
    open fun enqueue(clientHitId: String) {
        workManager.enqueueUniqueWork(workName(clientHitId), ExistingWorkPolicy.KEEP, request(clientHitId))
    }

    /**
     * «Subir» de Hits pendientes (UPL-14.2, upload.md «Reintentar desde Hits pendientes»): mismo `clientHitId`. Un Hit
     * que no se sube solo (`Draft`, `NeedsAction`, `Failed`, `Cancelled`) pasa a `Queued` (la pasada salta el export si
     * ya hay `video` preparado y repite el `POST`, que es idempotente) con el error borrado; la cuenta de reintentos
     * automáticos empieza de nuevo. Después sustituye (`REPLACE`) el trabajo que haya, para que uno en espera de backoff
     * arranque ya, salvo que esté `RUNNING` (sustituirlo cortaría una subida en marcha).
     *
     * Un `Failed` por tamaño firmado distinto del fichero ([UploadPipeline.SIGNED_SIZE_MISMATCH]) volvería a fallar
     * mientras siga vivo el pendiente del servidor (conserva los datos del primer `POST`): antes se cancela allí
     * ([UploadPipeline.cancel]) y el `POST` siguiente lo reactiva con los datos de ahora. Si resulta que ya estaba
     * publicado, no se encola nada.
     */
    open suspend fun retry(clientHitId: String) {
        val running = workInfos(clientHitId).any { it.state == WorkInfo.State.RUNNING }
        if (running) return
        val hit = withContext(Dispatchers.IO) { store.get(clientHitId) } ?: return
        val sizeMismatch = hit.state == PendingHitState.Failed && hit.hitId != null &&
            hit.lastError?.message?.startsWith(UploadPipeline.SIGNED_SIZE_MISMATCH) == true
        if (sizeMismatch) {
            val outcome = withContext(Dispatchers.IO) { pipeline.cancel(clientHitId) }
            if (outcome is UploadOutcome.Published) return
        }
        withContext(Dispatchers.IO) {
            store.update(clientHitId) {
                if (it.state.isActive) it.copy(networkRetries = 0)
                else it.copy(state = PendingHitState.Queued, networkRetries = 0, lastError = null)
            }
        } ?: return
        workManager.enqueueUniqueWork(workName(clientHitId), ExistingWorkPolicy.REPLACE, request(clientHitId)).await()
    }

    /**
     * «Borrar» de Hits pendientes (UPL-14.4): [UploadPipeline.discard] borra la copia local y, si había pendiente en el
     * servidor, lo cancela (`DELETE ?onlyPending=true`); **después** se quita el trabajo que quedara (al revés, un
     * `POST` en vuelo se cortaría sin guardar el `hitId` y el pendiente quedaría huérfano en el servidor).
     */
    open suspend fun discard(clientHitId: String) {
        val discarded = withContext(Dispatchers.IO) { pipeline.discard(clientHitId) }
        if (discarded) workManager.cancelUniqueWork(workName(clientHitId)).await()
    }

    /**
     * Barrido de Hits activos sin trabajo (upload.md «Al arrancar la app»): los de [uid] en `Queued`…`Completing` se
     * encolan con `KEEP`, que no toca los que ya tienen un trabajo sin terminar. Recoge los que se quedaron sin él: el
     * proceso murió entre guardar `Queued` y encolar, el encolado falló, o la pasada se saltó porque no había sesión o
     * era de otra cuenta. Devuelve cuántos ha mirado.
     */
    open suspend fun resumeOrphans(uid: String): Int {
        val active = withContext(Dispatchers.IO) { store.list(uid) }.filter { it.state.isActive }
        active.forEach { enqueue(it.clientHitId) }
        return active.size
    }

    /**
     * Ha terminado el mantenimiento del API (F6.16): los Hits activos de [uid] cuya última pasada acabó en 503
     * `MAINTENANCE` se relanzan ya ([retry]: `REPLACE` si no están `RUNNING`), sin esperar al backoff exponencial, que tras
     * horas de mantenimiento puede ir por otra hora. Devuelve cuántos.
     */
    open suspend fun resumeAfterMaintenance(uid: String): Int {
        val waiting = withContext(Dispatchers.IO) { store.list(uid) }
            .filter { it.state.isActive && it.lastError.isMaintenance() }
        waiting.forEach { hit ->
            // Se quita el aviso: la pasada nueva ya no espera por el mantenimiento y sus fallos cuentan para el tope.
            withContext(Dispatchers.IO) {
                store.update(hit.clientHitId) { if (it.lastError.isMaintenance()) it.copy(lastError = null) else it }
            }
            retry(hit.clientHitId)
        }
        return waiting.size
    }

    /**
     * Cancelar (UPL-09.A4): **primero** [UploadPipeline.cancel] (marca `Cancelled` y `DELETE ?onlyPending=true`) y
     * **después** se para el trabajo; al revés, un `POST /v2/hits` en vuelo se cortaría sin guardar el `hitId` y el
     * pendiente quedaría huérfano en el servidor. La copia local se queda en Hits pendientes.
     */
    suspend fun cancel(clientHitId: String): UploadOutcome {
        val outcome = withContext(Dispatchers.IO) { pipeline.cancel(clientHitId) }
        workManager.cancelUniqueWork(workName(clientHitId)).await()
        // Ya estaba publicado y no se pudo leer (`Retry`, queda en `Completing`): una pasada nueva lo recoge.
        if (outcome is UploadOutcome.Retry) enqueue(clientHitId)
        return outcome
    }

    /**
     * Cuenta eliminada (SET-13.1): quita todos los Hits locales de [uid] (vídeo y `meta`), estén como estén. Primero
     * para sus trabajos y después borra la copia; sin llamar al servidor (la cuenta ya no existe y el API borró sus
     * pendientes). Devuelve cuántos ha borrado.
     */
    open suspend fun forgetAccount(uid: String): Int {
        val hits = withContext(Dispatchers.IO) { store.list(uid) }
        hits.forEach { workManager.cancelUniqueWork(workName(it.clientHitId)).await() }
        withContext(Dispatchers.IO) { hits.forEach { store.delete(it.clientHitId) } }
        return hits.size
    }

    /** Progreso (0–1) de la subida que esté corriendo, o `null` si no hay ninguna. */
    fun observeRunningProgress(): Flow<Float?> =
        workManager.getWorkInfosByTagFlow(TAG)
            .map { infos ->
                infos.firstOrNull { it.state == WorkInfo.State.RUNNING }
                    ?.progress?.getFloat(UploadWorker.KEY_PROGRESS, 0f)
            }
            .distinctUntilChanged()

    /**
     * La subida que queda por hacer (UPL-09.7/09.8): `null` si no hay ningún trabajo sin terminar; si lo hay, si está
     * corriendo y su progreso (0–1). Un trabajo que espera a la red o a su reintento cuenta, sin progreso.
     */
    open fun observeActivity(): Flow<UploadActivity?> =
        workManager.getWorkInfosByTagFlow(TAG)
            .map { infos ->
                val pending = infos.filterNot { it.state.isFinished }
                if (pending.isEmpty()) return@map null
                val running = pending.firstOrNull { it.state == WorkInfo.State.RUNNING }
                // Ya lo intentó y vuelve a esperar: es su reintento (backoff), con la hora de la próxima pasada.
                val retry = if (running != null) null
                else pending.firstOrNull { it.state == WorkInfo.State.ENQUEUED && it.runAttemptCount > 0 }
                UploadActivity(
                    running = running != null,
                    progress = running?.progress?.takeIf { it.keyValueMap.containsKey(UploadWorker.KEY_PROGRESS) }
                        ?.getFloat(UploadWorker.KEY_PROGRESS, 0f),
                    retrying = retry != null,
                    nextRunAt = retry?.nextScheduleTimeMillis?.takeIf { it in 1 until Long.MAX_VALUE },
                )
            }
            .distinctUntilChanged()

    private suspend fun workInfos(clientHitId: String): List<WorkInfo> =
        workManager.getWorkInfosForUniqueWorkFlow(workName(clientHitId)).first()

    internal fun request(clientHitId: String): OneTimeWorkRequest =
        OneTimeWorkRequestBuilder<UploadWorker>()
            .setInputData(workDataOf(UploadWorker.KEY_CLIENT_HIT_ID to clientHitId))
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, BACKOFF_SECONDS, TimeUnit.SECONDS)
            .addTag(TAG)
            .build()

    companion object {
        const val TAG = "hit-upload"
        private const val BACKOFF_SECONDS = 30L

        fun workName(clientHitId: String) = "upload-$clientHitId"
    }
}

/**
 * Hay una subida sin terminar. [progress] (0–1) solo si está corriendo y ya ha avisado de algún progreso; `null` si
 * espera (red, reintento) o acaba de arrancar. [retrying]: no corre y espera a su siguiente intento tras uno fallido;
 * [nextRunAt] (epoch ms), cuándo toca según WorkManager (`WorkInfo.nextScheduleTimeMillis`), si se sabe.
 */
data class UploadActivity(
    val running: Boolean,
    val progress: Float?,
    val retrying: Boolean = false,
    val nextRunAt: Long? = null,
)
