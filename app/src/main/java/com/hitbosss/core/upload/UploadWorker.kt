package com.hitbosss.core.upload

import android.content.Context
import android.os.Build
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ForegroundInfo
import androidx.work.WorkInfo
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.hitbosss.core.network.ConnectivityObserver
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
 * Notificación ([UploadNotifications], UPL-NOT): «Subiendo» mientras corre; al acabar, publicada, cancelada o error.
 * Si se va la red (WorkManager para el trabajo por la restricción, o la pasada acaba en `Retry` sin red), «Esperando
 * conexión» con el último %, sin límite. Un `Retry` con red (5xx, `RANK_VIDEO_NOT_RECEIVED`…) se reintenta con espera
 * hasta [MAX_NETWORK_RETRIES] veces ([PendingHit.networkRetries]); después pasa a `Failed` («reintentos
 * agotados», upload.md) y sale en Hits pendientes.
 *
 * `onStopped` es `final` en `CoroutineWorker`: al parar el trabajo (Cancelar, tope de 6 h de `dataSync` en Android 15,
 * restricciones) llega una `CancellationException`; el estado ya está guardado por la pasada (retoma por `state`) y
 * aquí solo se anota el motivo y se cambia la notificación.
 */
@HiltWorker
class UploadWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val pipeline: UploadPipeline,
    private val store: PendingHitStore,
    private val notifications: UploadNotifications,
    private val connectivity: ConnectivityObserver,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val id = inputData.getString(KEY_CLIENT_HIT_ID) ?: return Result.failure()
        // Solo hay notificación si la pasada va a subir algo (un Hit cancelado o publicado no la enseña).
        val hit = store.get(id)?.takeIf { it.state in RUNNING_STATES }
        if (hit != null) notifications.dismiss(id)
        val foreground = hit != null && tryStartForeground(hit)
        // Sin servicio en primer plano, la de «Subiendo» va como notificación de estado del Hit.
        if (hit != null && !foreground) notifications.show(UploadNotice.Uploading(hit, 0f))
        var lastFraction = 0f
        var lastPercent = -1
        val outcome = try {
            pipeline.run(id) { fraction ->
                lastFraction = fraction
                val percent = (fraction * 100).toInt()
                if (percent != lastPercent) {
                    lastPercent = percent
                    setProgressAsync(workDataOf(KEY_PROGRESS to fraction))
                    // El título (ejercicio y peso) no cambia en la pasada: vale el Hit leído al empezar.
                    if (hit != null) {
                        if (foreground) runCatching { setForegroundAsync(notifications.foregroundInfo(hit, fraction)) }
                        else notifications.show(UploadNotice.Uploading(hit, fraction))
                    }
                }
            }
        } catch (e: CancellationException) {
            withContext(NonCancellable) { afterStop(id, lastFraction, uploadingStatus = hit != null && !foreground) }
            throw e
        }
        return notify(id, outcome, lastFraction, shown = hit != null)
    }

    /** Lo exige `setExpedited` antes de Android 12 (el sistema lo pide para arrancar el servicio). */
    override suspend fun getForegroundInfo(): ForegroundInfo {
        val id = inputData.getString(KEY_CLIENT_HIT_ID).orEmpty()
        return notifications.foregroundInfo(store.get(id) ?: placeholderHit(id), 0f)
    }

    /** Enseña cómo acabó la pasada y la traduce a `Result` (aplicando el tope de reintentos). */
    private fun notify(id: String, outcome: UploadOutcome, lastFraction: Float, shown: Boolean): Result {
        when (outcome) {
            is UploadOutcome.Published -> notifications.show(UploadNotice.Published(outcome.hit))
            is UploadOutcome.Cancelled -> notifications.show(UploadNotice.Cancelled(id))
            is UploadOutcome.NeedsAction, is UploadOutcome.Failed -> notifications.show(UploadNotice.Failed(id))
            is UploadOutcome.Skipped -> if (shown) notifications.dismiss(id)
            is UploadOutcome.Retry -> {
                if (!connectivity.isOnline.value) {
                    notifications.show(UploadNotice.WaitingNetwork(outcome.hit, lastFraction))
                } else {
                    // Cuenta propia (no `runAttemptCount`, que también sube con cada corte de red).
                    val counted = store.update(id) {
                        if (it.state !in RUNNING_STATES) return@update it
                        val retries = it.networkRetries + 1
                        if (retries >= MAX_NETWORK_RETRIES) it.copy(state = PendingHitState.Failed, networkRetries = retries)
                        else it.copy(networkRetries = retries)
                    }
                    if (counted?.state == PendingHitState.Failed) {
                        notifications.show(UploadNotice.Failed(id))
                        return Result.failure(output(OUTCOME_FAILED))
                    }
                    notifications.dismiss(id)
                }
            }
        }
        return outcome.toResult()
    }

    /**
     * Parado por WorkManager: sin red (restricción) → «Esperando conexión» con el último %; cancelado por el usuario
     * ([UploadScheduler.cancel] ya lo marcó) → «Subida cancelada». Otras paradas (cuota, tope de `dataSync`, el
     * sistema): la de primer plano la quita WorkManager; la de «Subiendo» sin servicio ([uploadingStatus]) se quita
     * aquí para que no quede fija con un % viejo.
     */
    private fun afterStop(id: String, lastFraction: Float, uploadingStatus: Boolean) {
        noteStopped(id)
        val hit = store.get(id)
        when {
            hit?.state == PendingHitState.Cancelled -> notifications.show(UploadNotice.Cancelled(id))
            hit != null && hit.state in RUNNING_STATES &&
                (stopReasonOrNull() == WorkInfo.STOP_REASON_CONSTRAINT_CONNECTIVITY || !connectivity.isOnline.value) ->
                notifications.show(UploadNotice.WaitingNetwork(hit, lastFraction))
            uploadingStatus -> notifications.dismiss(id)
        }
    }

    /** Solo si el sistema pide la notificación sin que exista el Hit (no debería): la de «Subiendo» vacía. */
    private fun placeholderHit(id: String) = PendingHit(
        clientHitId = id,
        uid = "",
        sport = "",
        exercise = "",
        unit = "",
        performedAt = 0,
        createdAt = 0,
    )

    /**
     * Android 12+ no deja arrancar un servicio en primer plano desde segundo plano
     * (`ForegroundServiceStartNotAllowedException`, p. ej. en un reintento con la app cerrada): la subida sigue igual,
     * sin servicio, mientras el sistema deje correr el trabajo.
     */
    private suspend fun tryStartForeground(hit: PendingHit): Boolean = try {
        setForeground(notifications.foregroundInfo(hit, 0f))
        true
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        false
    }

    /** Motivo de la parada (`WorkInfo.STOP_REASON_*`); antes de Android 12 WorkManager no lo da. */
    private fun stopReasonOrNull(): Int? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) stopReason else null

    private fun noteStopped(id: String) {
        runCatching {
            store.update(id) {
                if (it.state in RUNNING_STATES) it.copy(lastError = PendingError(message = "stopped (${stopReasonOrNull()})")) else it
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

        /**
         * Pasadas automáticas acabadas en `Retry` **con red** ([PendingHit.networkRetries]) antes de pasar a `Failed`:
         * con el backoff de 30 s, unos 8 min. Los cortes de red no cuentan (la subida espera a que vuelva). El
         * «Reintentar» de Hits pendientes ([UploadScheduler.retry]) empieza la cuenta de nuevo.
         */
        const val MAX_NETWORK_RETRIES = 5

        private val RUNNING_STATES = setOf(
            PendingHitState.Queued,
            PendingHitState.Creating,
            PendingHitState.Uploading,
            PendingHitState.Completing,
        )
    }
}
