package com.hitbosss.core.upload

import javax.inject.Inject
import javax.inject.Singleton

/** Puesto de un Hit en la tanda que se está subiendo: el [index] de [total]. */
data class UploadBatchPosition(val index: Int, val total: Int)

/**
 * La tanda de la notificación «Varios Hits» («Subiendo 2 Hits» · «1 de 2 · 40 %»): los Hits de la cuenta que se suben
 * solos (`Queued`…`Completing`) más los que ya acabaron desde que empezó la tanda (publicados o no). Empieza de cero
 * cuando no queda ninguno de la anterior por subir. Solo decide qué se notifica: no toca la subida. En memoria: si el
 * proceso muere, la tanda nueva cuenta solo los que quedan.
 */
@Singleton
class UploadBatch @Inject constructor(private val store: PendingHitStore) {

    private val members = LinkedHashSet<String>()
    private var uid: String? = null

    /** Dónde va [hit] en la tanda; con un solo Hit, `total` = 1. */
    @Synchronized
    fun positionOf(hit: PendingHit): UploadBatchPosition {
        val active = store.list(hit.uid)
            .filter { it.state.isActive }
            .sortedBy { it.createdAt }
            .map { it.clientHitId }
            .toMutableSet()
            .apply { add(hit.clientHitId) }
        if (uid != hit.uid || members.none { it in active }) {
            members.clear()
            uid = hit.uid
        }
        members += active
        val done = members.count { it !in active }
        return UploadBatchPosition(index = (done + 1).coerceAtMost(members.size), total = members.size)
    }
}
