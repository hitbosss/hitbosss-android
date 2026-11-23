package com.hitbosss.core.upload

import android.content.Context
import com.hitbosss.data.local.SavedHitStore
import com.hitbosss.domain.model.MeasureSystem
import com.hitbosss.domain.model.SavedHit
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.io.File
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.min
import kotlin.math.roundToLong

/**
 * Migración única (B38): cada `SavedHit` de la 3.x pasa a [PendingHitStore] como `Draft` migrado, con el peso
 * repartido por defecto (barra 20 kg + discos el resto, API·P12) y, como sugerencia de segmentos, el pin de la 3.x
 * (`liftStart`; la revisión se sigue pidiendo por `migrated`). El vídeo se **mueve**. Orden por Hit: `meta` + vídeo en el almacén nuevo → quitar del índice viejo; si
 * el proceso muere en medio, la siguiente vez se repite con el mismo `clientHitId` y termina sin duplicar ni perder.
 * La marca solo se pone cuando no ha fallado ninguno. `SavedHitStore` se borra en F10.
 */
@Singleton
class LegacySavedHitMigration @Inject constructor(
    @ApplicationContext context: Context,
    private val legacy: SavedHitStore,
    private val store: PendingHitStore,
) {
    private val marker = File(context.filesDir, MARKER)
    private val legacyIndex = File(context.filesDir, "saved_hits/index.json")

    val isDone: Boolean get() = marker.exists()

    /** Devuelve cuántos Hits ha pasado al almacén nuevo en esta ejecución. */
    @Synchronized
    fun runOnce(): Int {
        if (isDone) return 0
        var migrated = 0
        var failed = false
        for (old in legacy.getAll()) {
            val result = runCatching { migrate(old) }
            if (result.isFailure) failed = true
            if (result.getOrDefault(false)) migrated++
        }
        // Un índice que existe pero no se lee daría una lista vacía: sin marca, para no dejar huérfanos sus vídeos.
        if (!failed && legacyIndexReadable()) runCatching { marker.createNewFile() }
        return migrated
    }

    private fun legacyIndexReadable(): Boolean = !legacyIndex.exists() || runCatching {
        LEGACY_JSON.decodeFromString(ListSerializer(SavedHit.serializer()), legacyIndex.readText())
    }.isSuccess

    /** `true` si quedó en el almacén nuevo; `false` si no tenía vídeo en ningún sitio (se deja como estaba). */
    private fun migrate(old: SavedHit): Boolean {
        val hit = old.toPendingHit()
        val oldVideo = legacy.videoFile(old)
        if (!oldVideo.exists() && !store.videoFile(hit.clientHitId).exists()) return false
        // Si un intento anterior ya lo movió, `create` conserva ese vídeo y reescribe el mismo `meta`.
        store.create(hit, oldVideo)
        legacy.delete(old.id)
        return true
    }

    companion object {
        const val MARKER = "pending_migration_3x.done"
        // Mismo Json que `SavedHitStore`.
        private val LEGACY_JSON = Json { ignoreUnknownKeys = true }
        private const val BAR_KG = 20.0
        private const val LB_PER_KG = 2.20462

        /** Id estable: el del `SavedHit` si ya es un UUID; si no, uno derivado de él (siempre el mismo). */
        fun clientHitIdFor(old: SavedHit): String =
            runCatching { UUID.fromString(old.id).toString() }
                .getOrElse { UUID.nameUUIDFromBytes("saved-hit:${old.id}".toByteArray()).toString() }

        fun SavedHit.toPendingHit(): PendingHit {
            val imperial = unit.equals("lbs", ignoreCase = true)
            return PendingHit(
                clientHitId = clientHitIdFor(this),
                uid = userId,
                sport = sport,
                exercise = exercise,
                unit = (if (imperial) MeasureSystem.Imperial else MeasureSystem.Metric).apiName,
                load = defaultLoad(lift, imperial),
                // La 3.x no guardaba la fecha de grabación; la de guardado es la más cercana.
                performedAt = createdAt,
                // `performedAt` de la 3.x = segundo del pin sobre el vídeo ya recortado = `liftStart` (B55).
                segments = performedAt.coerceAtLeast(0.0).let { PendingSegments(0.0, it, it) },
                state = PendingHitState.Draft,
                migrated = true,
                createdAt = createdAt,
                updatedAt = createdAt,
            )
        }

        /**
         * Regla de API·P12 (`hit_default_load`): barra = mín(20 kg, total), discos = el resto, sin entradas de 0.
         * En imperial, los mismos 20 kg en libras (el servidor los vuelve a pasar a kg).
         */
        fun defaultLoad(total: Double, imperial: Boolean): List<PendingLoad> {
            if (total <= 0) return emptyList()
            val bar = round2(min(if (imperial) BAR_KG * LB_PER_KG else BAR_KG, total))
            val plates = round2(total - bar)
            return listOfNotNull(
                PendingLoad("bar", bar).takeIf { bar > 0 },
                PendingLoad("plates", plates).takeIf { plates > 0 },
            )
        }

        private fun round2(v: Double) = (v * 100).roundToLong() / 100.0
    }
}
