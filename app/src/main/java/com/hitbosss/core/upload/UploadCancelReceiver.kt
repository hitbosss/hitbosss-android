package com.hitbosss.core.upload

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject

/**
 * «Cancelar» de la notificación de subida (UPL-NOT.1/2 → UPL-09.A4). Va **siempre** por [UploadScheduler.cancel]
 * (primero el pipeline, después el trabajo): parar el trabajo a pelo dejaría un pendiente huérfano en el servidor.
 * Termina con la notificación del resultado: cancelada o, si el servidor ya lo había publicado, publicada.
 */
@AndroidEntryPoint
class UploadCancelReceiver : BroadcastReceiver() {

    @Inject lateinit var scheduler: UploadScheduler

    @Inject lateinit var notifications: UploadNotifications

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_CANCEL) return
        val clientHitId = intent.getStringExtra(EXTRA_CLIENT_HIT_ID) ?: return
        val pending = goAsync()
        scope.launch {
            try {
                // Dentro del plazo de `goAsync` (~10 s). El `Cancelled` ya queda guardado al principio; si el `DELETE`
                // tarda más, el barrido de 14 días del servidor limpia el pendiente.
                withTimeoutOrNull(HANDLE_TIMEOUT_MS) { handle(clientHitId) }
            } finally {
                pending.finish()
            }
        }
    }

    internal suspend fun handle(clientHitId: String) {
        when (val outcome = scheduler.cancel(clientHitId)) {
            is UploadOutcome.Cancelled -> notifications.show(UploadNotice.Cancelled(clientHitId))
            is UploadOutcome.Published -> notifications.show(UploadNotice.Published(outcome.hit))
            // Publicado sin poder leerlo (`Completing`): el scheduler ya lo ha vuelto a encolar y su pasada avisará.
            is UploadOutcome.Retry -> Unit
            // Otra cuenta o ya no existe: nada que enseñar.
            else -> notifications.dismiss(clientHitId)
        }
    }

    companion object {
        const val ACTION_CANCEL = "com.hitbosss.upload.CANCEL"
        const val EXTRA_CLIENT_HIT_ID = "clientHitId"
        private const val HANDLE_TIMEOUT_MS = 8_000L

        /** Lo que dura la cancelación (un `DELETE`) más allá de `onReceive`; `goAsync` mantiene vivo el proceso. */
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

        fun intent(context: Context, clientHitId: String): Intent =
            Intent(context, UploadCancelReceiver::class.java)
                .setAction(ACTION_CANCEL)
                .putExtra(EXTRA_CLIENT_HIT_ID, clientHitId)
    }
}
