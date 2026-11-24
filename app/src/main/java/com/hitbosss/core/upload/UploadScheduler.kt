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
     * «Reintentar» de Hits pendientes: sustituye (`REPLACE`) el trabajo que haya, para que uno en espera de backoff
     * arranque ya, salvo que esté `RUNNING` (sustituirlo cortaría una subida en marcha).
     */
    suspend fun retry(clientHitId: String) {
        val running = workInfos(clientHitId).any { it.state == WorkInfo.State.RUNNING }
        if (running) return
        // Reintento manual: la cuenta del tope de reintentos automáticos empieza de nuevo.
        withContext(Dispatchers.IO) { store.update(clientHitId) { it.copy(networkRetries = 0) } }
        workManager.enqueueUniqueWork(workName(clientHitId), ExistingWorkPolicy.REPLACE, request(clientHitId)).await()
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
                UploadActivity(
                    running = running != null,
                    progress = running?.progress?.takeIf { it.keyValueMap.containsKey(UploadWorker.KEY_PROGRESS) }
                        ?.getFloat(UploadWorker.KEY_PROGRESS, 0f),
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
 * espera (red, reintento) o acaba de arrancar.
 */
data class UploadActivity(val running: Boolean, val progress: Float?)
