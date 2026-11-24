package com.hitbosss.presentation.feature.upload

import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.LoadPart
import com.hitbosss.domain.model.LoadType
import com.hitbosss.domain.model.StrengthMark
import com.hitbosss.domain.model.Weight
import java.time.LocalDate
import kotlin.math.abs

/**
 * Registro recién guardado desde Subir Hit (upload.md UPL-11.1): el desglose y el total son lo que escribió el usuario
 * (el servidor guarda solo el total, D19).
 *
 * @param performedAt fecha del registro en segundos Unix (la de hoy al guardarlo).
 * @param trainingId id para «Editar»: el que devuelve el API (G4) o, mientras no lo dé, el localizado en la evolución
 *   (B19); `null` si no se pudo saber (entonces no hay «Editar»).
 * @param mark etiqueta contra la mejor marca previa (Hits y registros); `null` = sin etiqueta (inferior o sin saberla).
 */
data class SavedRecord(
    val exercise: ExerciseId,
    val plates: Weight,
    val bar: Weight,
    val total: Weight,
    val performedAt: Long,
    val trainingId: Long?,
    val mark: RecordMark?,
)

/** Etiqueta de «Registro guardado» (Figma, Diseño: «Marca personal, Igualada, Inferior (sin etiqueta) o Primer registro»). */
sealed interface RecordMark {
    /** «Nueva marca personal · +7,5 KG» ([difference] sin signo). */
    data class NewBest(val difference: Weight) : RecordMark

    /** Iguala la mejor marca previa (texto no dibujado, P30). */
    data object Equal : RecordMark

    /** Primer registro del ejercicio (texto no dibujado, P30). */
    data object First : RecordMark
}

/**
 * Hoja «Editar registro» (UPL-12.1) con B20: solo el total y la fecha (el API guarda solo el total y no cambia el
 * ejercicio).
 *
 * @param total texto del campo, como se escribe.
 * @param error mensaje del último intento fallido de guardar (se pinta en la hoja; un Toast quedaría debajo de ella).
 */
data class RecordEdit(
    val total: String,
    val date: LocalDate,
    val datePicker: Boolean = false,
    val saving: Boolean = false,
    val error: String? = null,
) {
    val totalValue: Double? get() = UploadWeights.parse(total)?.takeIf { it > 0.0 }

    /** «Guardar cambios» activo (B45): total > 0 y sin otra petición en curso. */
    val canSave: Boolean get() = totalValue != null && !saving
}

/** Reglas de B19 para el registro recién guardado (puras; las prueba `SavedRecordsTest`). */
internal object SavedRecords {

    /** Diferencia por debajo de la cual dos pesos son iguales (el servidor redondea a 2 decimales y convierte lbs). */
    private const val SAME_WEIGHT = 0.05

    /** Margen entre la fecha enviada y la que devuelve la evolución para el mismo registro, en segundos. */
    private const val SAME_TIME_SECONDS = 120L

    /**
     * Etiqueta según la mejor marca previa del ejercicio ([before] = la evolución leída antes de guardar, Hits y
     * registros, en la unidad del total). Sin evolución (falló la lectura) no se sabe: sin etiqueta.
     */
    fun mark(total: Weight, before: List<StrengthMark>?): RecordMark? {
        before ?: return null
        val best = before.maxOfOrNull { it.weightKg } ?: return RecordMark.First
        val diff = UploadWeights.sum(total.value, -best)
        return when {
            abs(diff) < SAME_WEIGHT -> RecordMark.Equal
            diff > 0 -> RecordMark.NewBest(Weight(diff, total.unit))
            else -> null
        }
    }

    /**
     * Desglose que acompaña al total en «Editar» (B20): con el total sin cambios, el original; con otro total, la barra
     * original y los discos = total − barra si quedan discos > 0; si no, `null` (solo el total).
     */
    fun editLoad(record: SavedRecord, total: Double): List<LoadPart>? {
        val unit = record.total.unit
        val bar = record.bar.value
        val plates = if (abs(total - record.total.value) < SAME_WEIGHT) record.plates.value else UploadWeights.sum(total, -bar)
        if (plates <= 0.0) return null
        return listOf(LoadPart(LoadType.Bar, Weight(bar, unit)), LoadPart(LoadType.Plates, Weight(plates, unit)))
    }

    /**
     * Id del registro recién creado (B19, mientras el API no lo devuelva): en la evolución leída después ([after]), los
     * registros que no estaban antes ([before]) y, entre ellos, el del mismo total; si no hay ninguno con ese total y
     * solo apareció uno, ese. Sin la lectura de antes, el registro del mismo total con la fecha enviada
     * ([performedAt]). Si hay varios candidatos, el de id mayor (el último creado). `null` si no se encuentra.
     */
    fun locateNew(before: List<StrengthMark>?, after: List<StrengthMark>, total: Double, performedAt: Long): Long? {
        val trainings = after.filter { !it.isHit && it.trainingId != null }
        fun List<StrengthMark>.sameTotal() = filter { abs(it.weightKg - total) < SAME_WEIGHT }
        if (before == null) {
            return trainings.sameTotal()
                .filter { abs(it.performedAt - performedAt) <= SAME_TIME_SECONDS }
                .maxOfOrNull { it.trainingId!! }
        }
        val known = before.mapNotNull { it.trainingId }.toSet()
        val fresh = trainings.filter { it.trainingId !in known }
        return fresh.sameTotal().maxOfOrNull { it.trainingId!! } ?: fresh.singleOrNull()?.trainingId
    }
}
