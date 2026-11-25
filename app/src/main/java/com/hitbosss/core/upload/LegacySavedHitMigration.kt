package com.hitbosss.core.upload

import android.content.Context
import com.hitbosss.domain.model.MeasureSystem
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.io.File
import java.io.IOException
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.min
import kotlin.math.roundToLong

/**
 * HIT guardado por la 3.x en `filesDir/saved_hits/index.json` (su almacén local, ya borrado), tal y como se
 * escribía. Los de Comunidad traen campos de contexto que se ignoran al leer (`ignoreUnknownKeys`).
 */
@Serializable
data class SavedHit(
    val id: String,
    val videoFileName: String,
    val userId: String,
    val sport: String,
    val exercise: String,
    val lift: Double,
    /** `kg` | `lbs`. */
    val unit: String,
    val bodyWeightKg: Double,
    val gender: String,
    /** Segundo del pin sobre el vídeo ya recortado (no es una fecha). */
    val performedAt: Double,
    /** Segundos Unix del guardado. */
    val createdAt: Long,
    val clientRequestId: String? = null,
    val status: String = "pending",
)

/**
 * Migración única (B38): cada [SavedHit] de la 3.x pasa a [PendingHitStore] como `Draft` migrado, con el peso
 * repartido por defecto (barra 20 kg + discos el resto, API·P12) y, como sugerencia de segmentos, el pin de la 3.x
 * (`liftStart`; la revisión se sigue pidiendo por `migrated`). El vídeo se **mueve**. Orden por Hit: `meta` + vídeo en
 * el almacén nuevo → quitar del índice viejo; si el proceso muere en medio, la siguiente vez se repite con el mismo
 * `clientHitId` y termina sin duplicar ni perder. La marca solo se pone cuando no ha fallado ninguno. Es código de una
 * vez: lee y reescribe el índice viejo por su cuenta (la 4.0 ya no escribe en él).
 */
@Singleton
class LegacySavedHitMigration @Inject constructor(
    @ApplicationContext context: Context,
    private val store: PendingHitStore,
) {
    private val marker = File(context.filesDir, MARKER)
    private val legacyDir = File(context.filesDir, LEGACY_DIR)
    private val legacyIndex = File(legacyDir, "index.json")

    val isDone: Boolean get() = marker.exists()

    /** Se llama tras pasar cada Hit al almacén nuevo y antes de tocar el índice viejo; se cambia en los tests. */
    internal var afterMove: (SavedHit) -> Unit = {}

    /** Devuelve cuántos Hits ha pasado al almacén nuevo en esta ejecución. */
    @Synchronized
    fun runOnce(): Int {
        if (isDone) return 0
        // Un índice que existe pero no se lee: sin marca y sin tocar nada, para no dejar huérfanos sus vídeos.
        val legacy = readLegacyIndex() ?: return 0
        var migrated = 0
        var failed = false
        for (old in legacy) {
            val result = runCatching { migrate(old) }
            if (result.isFailure) failed = true
            if (result.getOrDefault(false)) migrated++
            // El índice dejó de leerse a mitad: no se sigue (ni se reescribe ni se pone la marca).
            if (result.exceptionOrNull() is UnreadableLegacyIndex) break
        }
        if (!failed) runCatching { marker.createNewFile() }
        return migrated
    }

    /** Lo que hay en el índice viejo; vacío si no existe, `null` si existe y no se puede leer. */
    private fun readLegacyIndex(): List<SavedHit>? {
        if (!legacyIndex.exists()) return emptyList()
        return runCatching { LEGACY_JSON.decodeFromString(LEGACY_LIST, legacyIndex.readText()) }.getOrNull()
    }

    /**
     * Quita [old] del índice viejo (y su vídeo, si aún quedara allí). Si el índice ya no se puede leer, lanza sin
     * escribir: reescribirlo vacío perdería los Hits que quedan por migrar.
     */
    private fun removeFromLegacy(old: SavedHit) {
        runCatching { File(legacyDir, old.videoFileName).delete() }
        val current = readLegacyIndex() ?: throw UnreadableLegacyIndex()
        val rest = current.filterNot { it.id == old.id }
        legacyIndex.writeText(LEGACY_JSON.encodeToString(LEGACY_LIST, rest))
    }

    /** `true` si quedó en el almacén nuevo; `false` si no tenía vídeo en ningún sitio (se deja como estaba). */
    private fun migrate(old: SavedHit): Boolean {
        val hit = old.toPendingHit()
        val oldVideo = File(legacyDir, old.videoFileName)
        if (!oldVideo.exists() && !store.videoFile(hit.clientHitId).exists()) return false
        // Si un intento anterior ya lo movió, `create` conserva ese vídeo y reescribe el mismo `meta`.
        store.create(hit, oldVideo)
        afterMove(old)
        removeFromLegacy(old)
        return true
    }

    private class UnreadableLegacyIndex : IOException("Índice de la 3.x ilegible")

    companion object {
        const val MARKER = "pending_migration_3x.done"
        /** Carpeta del almacén de la 3.x dentro de `filesDir`. */
        const val LEGACY_DIR = "saved_hits"
        // El mismo Json con el que la 3.x leía y escribía el índice.
        private val LEGACY_JSON = Json { ignoreUnknownKeys = true }
        private val LEGACY_LIST = ListSerializer(SavedHit.serializer())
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
