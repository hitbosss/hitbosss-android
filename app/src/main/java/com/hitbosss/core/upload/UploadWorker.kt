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
 * Notificación ([UploadNotifications], UPL-NOT): «Preparando» hasta el primer byte del `PUT`, luego «Subiendo» (o
 * «Varios Hits» si hay más de uno en la tanda, [UploadBatch]); al acabar, publicada, cancelada o error. «Subida
 * detenida» si no se puede ir en primer plano o si el sistema para el trabajo por otro motivo que la red (Android 12+).
 * Si se va la red (WorkManager para el trabajo por la restricción, o la pasada acaba en `Retry` sin red), «Esperando
 * conexión» con el último %, sin límite. Un `Retry` con red (5xx, `RANK_VIDEO_NOT_RECEIVED`…) se reintenta con espera,
 * con «Reintentando…» y el último % (F15.34), hasta [MAX_NETWORK_RETRIES] veces ([PendingHit.networkRetries]); después pasa a `Failed` («reintentos
 * agotados», upload.md) y sale en Hits pendientes. Un 503 `MAINTENANCE` (el API en mantenimiento) no gasta el tope: nunca
 * da el Hit por fallido.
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
    private val batch: UploadBatch,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val id = inputData.getString(KEY_CLIENT_HIT_ID) ?: return Result.failure()
        // Solo hay notificación si la pasada va a subir algo (un Hit cancelado o publicado no la enseña).
        val hit = store.get(id)?.takeIf { it.state in RUNNING_STATES }
        if (hit != null) notifications.dismiss(id)
        val foreground = hit != null && tryStartForeground(progressNotice(hit, null))
        // Sin servicio en primer plano (Android 12+ desde segundo plano), el sistema puede congelar el proceso en
        // cualquier momento y una «Subiendo» se quedaría fija con un % viejo: «Subida detenida» (abrir la app la
        // reanuda). La pasada sigue igual y su final (publicada, error, sin conexión) la sustituye.
        if (hit != null && !foreground) notifications.show(UploadNotice.Stopped(id))
        // Una pasada que retoma en `Completing` ya entregó el vídeo: 100 % (como su «Subiendo»), también si acaba en espera.
        var lastFraction = if (hit?.state == PendingHitState.Completing) 1f else 0f
        var lastPercent = -1
        val outcome = try {
            pipeline.run(id) { fraction ->
                lastFraction = fraction
                val percent = (fraction * 100).toInt()
                if (percent != lastPercent) {
                    lastPercent = percent
                    setProgressAsync(workDataOf(KEY_PROGRESS to fraction))
                    // El título (ejercicio y peso) no cambia en la pasada: vale el Hit leído al empezar.
                    if (hit != null && foreground) {
                        runCatching { setForegroundAsync(notifications.foregroundInfo(progressNotice(hit, fraction))) }
                    }
                }
            }
        } catch (e: CancellationException) {
            withContext(NonCancellable) { afterStop(id, lastFraction, stoppedStatus = hit != null && !foreground) }
            throw e
        }
        return notify(id, outcome, lastFraction, shown = hit != null)
    }

    /** Lo exige `setExpedited` antes de Android 12 (el sistema lo pide para arrancar el servicio). */
    override suspend fun getForegroundInfo(): ForegroundInfo {
        val id = inputData.getString(KEY_CLIENT_HIT_ID).orEmpty()
        return notifications.foregroundInfo(UploadNotice.Preparing(store.get(id) ?: placeholderHit(id)))
    }

    /**
     * La notificación en curso de [hit] con la [fraction] del `PUT` (`null` = aún no ha empezado): «Varios Hits» si la
     * tanda tiene más de uno; si no, «Preparando» antes del `PUT` y «Subiendo» desde su primer byte (una pasada que
     * retoma en `Completing` ya lo entregó todo: 100 %).
     */
    private fun progressNotice(hit: PendingHit, fraction: Float?): UploadNotice {
        val shown = fraction ?: if (hit.state == PendingHitState.Completing) 1f else null
        val position = runCatching { batch.positionOf(hit) }.getOrNull()
        return when {
            position != null && position.total > 1 ->
                UploadNotice.UploadingMany(hit, shown ?: 0f, position.index, position.total)
            shown == null -> UploadNotice.Preparing(hit)
            else -> UploadNotice.Uploading(hit, shown)
        }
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
                    // Cuenta propia (no `runAttemptCount`, que también sube con cada corte de red). El mantenimiento
                    // del API (503 `MAINTENANCE`, F6.16) no cuenta: puede durar horas y el Hit no ha fallado; se
                    // reintenta con la espera de siempre y, al acabar, la app lo relanza (`resumeAfterMaintenance`).
                    val counted = store.update(id) {
                        if (it.state !in RUNNING_STATES || it.lastError.isMaintenance()) return@update it
                        val retries = it.networkRetries + 1
                        if (retries >= MAX_NETWORK_RETRIES) it.copy(state = PendingHitState.Failed, networkRetries = retries)
                        else it.copy(networkRetries = retries)
                    }
                    if (counted?.state == PendingHitState.Failed) {
                        notifications.show(UploadNotice.Failed(id))
                        return Result.failure(output(OUTCOME_FAILED))
                    }
                    // Parada a media llamada que la pasada devuelve como `Retry` (WorkManager para y luego cancela).
                    // Si no, «Reintentando…» hasta el intento siguiente, que la quita al ir a primer plano (F15.34).
                    when {
                        isStopped && stoppedBySystem() -> notifications.show(UploadNotice.Stopped(id))
                        // Parada por la app (quitar el trabajo, cuenta eliminada): no hay intento siguiente.
                        isStopped -> notifications.dismiss(id)
                        counted != null && counted.state in RUNNING_STATES ->
                            notifications.show(UploadNotice.Retrying(counted, lastFraction))
                        else -> notifications.dismiss(id)
                    }
                }
            }
        }
        return outcome.toResult()
    }

    /**
     * Parado por WorkManager: sin red (restricción) → «Esperando conexión» con el último %; cancelado por el usuario
     * ([UploadScheduler.cancel] ya lo marcó) → «Subida cancelada». Parado por el sistema (cuota, tiempo del trabajo o
     * tope de `dataSync`, segundo plano; Android 12+, que da el motivo) → «Subida detenida» (WorkManager lo repite y al
     * abrir la app arranca en primer plano). Si no (la app quitó el trabajo, o no se sabe el motivo): la de primer
     * plano la quita WorkManager; la «Subida detenida» de una pasada sin servicio ([stoppedStatus]) se quita aquí.
     */
    private fun afterStop(id: String, lastFraction: Float, stoppedStatus: Boolean) {
        noteStopped(id)
        val hit = store.get(id)
        when {
            hit?.state == PendingHitState.Cancelled -> notifications.show(UploadNotice.Cancelled(id))
            hit != null && hit.state in RUNNING_STATES &&
                (stopReasonOrNull() == WorkInfo.STOP_REASON_CONSTRAINT_CONNECTIVITY || !connectivity.isOnline.value) ->
                notifications.show(UploadNotice.WaitingNetwork(hit, lastFraction))
            hit != null && hit.state in RUNNING_STATES && stoppedBySystem() -> notifications.show(UploadNotice.Stopped(id))
            stoppedStatus -> notifications.dismiss(id)
        }
    }

    /** Lo paró el sistema y no la app (`cancelUniqueWork`, `REPLACE`) ni la red; antes de Android 12, no se sabe. */
    private fun stoppedBySystem(): Boolean {
        val reason = stopReasonOrNull() ?: return false
        // Los motivos del sistema son > 0 (los de `JobParameters`) y el tope del servicio `dataSync` (Android 15), < 0.
        return reason == WorkInfo.STOP_REASON_FOREGROUND_SERVICE_TIMEOUT ||
            (reason > 0 && reason != WorkInfo.STOP_REASON_CANCELLED_BY_APP &&
                reason != WorkInfo.STOP_REASON_CONSTRAINT_CONNECTIVITY)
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
     * sin servicio, mientras el sistema deje correr el trabajo (y el proceso no se congele), con «Subida detenida».
     */
    private suspend fun tryStartForeground(notice: UploadNotice): Boolean = try {
        setForeground(notifications.foregroundInfo(notice))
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
