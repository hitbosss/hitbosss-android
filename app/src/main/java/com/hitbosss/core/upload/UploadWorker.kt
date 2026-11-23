package com.hitbosss.core.upload

import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

/**
 * Trabajo de subida de un Hit (A10, 01-architecture §5): una pasada de [UploadPipeline] como servicio en primer plano
 * de tipo `dataSync`, con el progreso del `PUT` en `setProgress` y en la notificación. Lo encola [UploadScheduler]
 * (trabajo único `upload-<clientHitId>`, con red y backoff exponencial).
 *
 * `onStopped` es `final` en `CoroutineWorker`: al parar el trabajo (Cancelar, tope de 6 h de `dataSync` en Android 15,
 * restricciones) llega una `CancellationException`; el estado ya está guardado por la pasada (retoma por `state`) y
 * aquí solo se anota el motivo.
 */
@HiltWorker
class UploadWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val pipeline: UploadPipeline,
    private val store: PendingHitStore,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val id = inputData.getString(KEY_CLIENT_HIT_ID) ?: return Result.failure()
        // Solo en primer plano si la pasada va a subir algo (un Hit cancelado o publicado no enseña la notificación).
        val foreground = store.get(id)?.state in RUNNING_STATES && tryStartForeground()
        var lastPercent = -1
        val outcome = try {
            pipeline.run(id) { fraction ->
                val percent = (fraction * 100).toInt()
                if (percent != lastPercent) {
                    lastPercent = percent
                    setProgressAsync(workDataOf(KEY_PROGRESS to fraction))
                    if (foreground) runCatching { setForegroundAsync(foregroundInfo(fraction)) }
                }
            }
        } catch (e: CancellationException) {
            withContext(NonCancellable) { noteStopped(id) }
            throw e
        }
        return outcome.toResult()
    }

    /** Lo exige `setExpedited` antes de Android 12 (el sistema lo pide para arrancar el servicio). */
    override suspend fun getForegroundInfo(): ForegroundInfo = foregroundInfo(null)

    private fun foregroundInfo(progress: Float?): ForegroundInfo {
        val notification = UploadForegroundNotification.build(applicationContext, progress)
        val id = UploadForegroundNotification.NOTIFICATION_ID
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ForegroundInfo(id, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            ForegroundInfo(id, notification)
        }
    }

    /**
     * Android 12+ no deja arrancar un servicio en primer plano desde segundo plano
     * (`ForegroundServiceStartNotAllowedException`, p. ej. en un reintento con la app cerrada): la subida sigue igual,
     * sin servicio, mientras el sistema deje correr el trabajo.
     */
    private suspend fun tryStartForeground(): Boolean = try {
        setForeground(getForegroundInfo())
        true
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        false
    }

    private fun noteStopped(id: String) {
        runCatching {
            store.update(id) {
                if (it.state in RUNNING_STATES) it.copy(lastError = PendingError(message = "stopped ($stopReason)")) else it
            }
        }
    }

    private fun UploadOutcome.toResult(): Result = when (this) {
        is UploadOutcome.Retry -> Result.retry()
        is UploadOutcome.Published -> Result.success(output(OUTCOME_PUBLISHED))
        is UploadOutcome.Cancelled -> Result.success(output(OUTCOME_CANCELLED))
        is UploadOutcome.Skipped -> Result.success(output(OUTCOME_SKIPPED))
        is UploadOutcome.NeedsAction -> Result.failure(output(OUTCOME_NEEDS_ACTION))
        is UploadOutcome.Failed -> Result.failure(output(OUTCOME_FAILED))
    }

    private fun output(outcome: String): Data = workDataOf(KEY_OUTCOME to outcome)

    companion object {
        const val KEY_CLIENT_HIT_ID = "clientHitId"

        /** Progreso del `PUT` (0–1, `Float`), en `WorkInfo.progress`. */
        const val KEY_PROGRESS = "progress"

        /** Cómo acabó (`WorkInfo.outputData`): uno de los `OUTCOME_*`. */
        const val KEY_OUTCOME = "outcome"
        const val OUTCOME_PUBLISHED = "published"
        const val OUTCOME_CANCELLED = "cancelled"
        const val OUTCOME_SKIPPED = "skipped"
        const val OUTCOME_NEEDS_ACTION = "needs_action"
        const val OUTCOME_FAILED = "failed"

        private val RUNNING_STATES = setOf(
            PendingHitState.Queued,
            PendingHitState.Creating,
            PendingHitState.Uploading,
            PendingHitState.Completing,
        )
    }
}
