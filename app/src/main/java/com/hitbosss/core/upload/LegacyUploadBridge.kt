package com.hitbosss.core.upload

import android.util.Log
import com.hitbosss.core.upload.LegacySavedHitMigration.Companion.toPendingHit
import com.hitbosss.data.local.SavedHitStore
import com.hitbosss.domain.model.SavedHit
import kotlinx.coroutines.flow.Flow
import java.io.File
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/**
 * **Provisional** (hasta F5.5 y F5.7): las pantallas de la 3.x que suben un HIT (editar vídeo, «HITS guardados») ya no
 * tienen `HitUploadManager`; suben por la 4.0. El HIT pasa a [PendingHitStore] en `Queued`, con el desglose por
 * defecto y el pin de la 3.x como `liftStart` (la misma conversión que la migración, B38), y se encola en
 * [UploadScheduler]. F5.5 (revisar y publicar) y F5.7 (Hits pendientes) sustituyen esas pantallas y borran esto.
 *
 * Bloqueante (ficheros): llamar desde un hilo de fondo.
 */
@Singleton
class LegacyUploadBridge @Inject constructor(
    private val store: PendingHitStore,
    private val legacy: SavedHitStore,
    private val scheduler: UploadScheduler,
) {
    /** Progreso (0–1) de la subida en curso, `null` si no hay ninguna (banner y «HITS guardados» de la 3.x). */
    val runningProgress: Flow<Float?> get() = scheduler.observeRunningProgress()

    /**
     * HIT nuevo de la 3.x con su [video] ya recortado: se mueve al almacén y se encola. Si no se puede guardar en el
     * almacén, lanza y [video] vuelve a estar donde estaba (el llamador lo guarda en «HITS guardados»).
     */
    @Throws(IOException::class)
    fun uploadNew(hit: SavedHit, video: File): String {
        val pending = hit.toQueued()
        storeOrRestore(pending, video)
        enqueueSafely(pending.clientHitId)
        return pending.clientHitId
    }

    /**
     * HIT de «HITS guardados»: su vídeo se mueve al almacén nuevo (sale de esa lista) y se encola. Si no se puede
     * guardar en el almacén, lanza y el HIT sigue en «HITS guardados» con su vídeo.
     */
    @Throws(IOException::class)
    fun uploadSaved(hit: SavedHit): String {
        val pending = hit.toQueued()
        storeOrRestore(pending, legacy.videoFile(hit))
        legacy.delete(hit.id)
        enqueueSafely(pending.clientHitId)
        return pending.clientHitId
    }

    /**
     * [PendingHitStore.create] mueve el vídeo y después escribe el `meta`: si lo segundo falla (disco lleno), el vídeo
     * quedaría en `pending/` sin `meta` (nadie lo lista). Se devuelve a [video] y se quita la carpeta.
     */
    private fun storeOrRestore(pending: PendingHit, video: File) {
        try {
            store.create(pending, video)
        } catch (e: Exception) {
            val moved = store.videoFile(pending.clientHitId)
            if (!video.exists() && moved.exists()) PendingHitStore.moveVideo(moved, video)
            if (!moved.exists()) store.delete(pending.clientHitId)
            throw e as? IOException ?: IOException(e)
        }
    }

    /**
     * El Hit ya está a salvo en el almacén (en `Queued`): un fallo al encolar no lo devuelve a «HITS guardados» (lo
     * duplicaría). Lo vuelve a encolar el «Reintentar» de Hits pendientes (F5.7).
     */
    private fun enqueueSafely(clientHitId: String) {
        try {
            scheduler.enqueue(clientHitId)
        } catch (e: Exception) {
            Log.w(TAG, "No se pudo encolar la subida: ${e.javaClass.simpleName}")
        }
    }

    private fun SavedHit.toQueued(): PendingHit =
        toPendingHit().copy(state = PendingHitState.Queued, migrated = false)

    private companion object {
        const val TAG = "HitbosssUpload"
    }
}
