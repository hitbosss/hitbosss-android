package com.hitbosss.presentation.feature.upload

import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.LoadPart
import com.hitbosss.domain.model.LoadType
import com.hitbosss.domain.model.MeasureSystem
import com.hitbosss.domain.model.StrengthMark
import com.hitbosss.domain.model.Weight
import com.hitbosss.domain.model.WeightUnit
import com.hitbosss.domain.repository.MetricsRepository
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.abs

/**
 * Registro recién guardado desde Subir Hit (upload.md UPL-11.1): el desglose y el total son lo que escribió el usuario
 * (el servidor guarda solo el total, D19).
 *
 * @param performedAt fecha del registro en segundos Unix (la de hoy al guardarlo).
 * @param trainingId id para «Editar»: el que devuelve el API (G4) o, mientras no lo dé, el localizado en la evolución
 *   (B19); `null` si no se pudo saber (entonces no hay «Editar»).
 * @param mark etiqueta contra la mejor marca previa (Hits y registros); `null` = sin etiqueta (inferior o sin saberla).
 * @param idFromApi [trainingId] es el que devolvió el API al crearlo (no el localizado por B19).
 */
data class SavedRecord(
    val exercise: ExerciseId,
    val plates: Weight,
    val bar: Weight,
    val total: Weight,
    val performedAt: Long,
    val trainingId: Long?,
    val mark: RecordMark?,
    val idFromApi: Boolean = false,
) {
    /**
     * Id que «Convertir en Hit» manda como `trainingId` (UPL-13.1): solo el que dio el API. El localizado por B19 vale
     * para «Editar», pero no para que el servidor borre un registro al publicar el Hit (podría ser otro).
     */
    val convertibleId: Long? get() = trainingId?.takeIf { idFromApi && it > 0 }
}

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

    /** «Guardar cambios» activo (B45): total > 0 y sin otra petición en curso (el tope se mira con [exceedsMax]). */
    val canSave: Boolean get() = totalValue != null && !saving

    /**
     * El total, redondeado como se guardará, pasa del tope del Hit en [unit] (F15.17: 500 kg / 1102 lb; el registro se
     * puede convertir en Hit): error en el campo y «Guardar cambios» desactivado.
     */
    fun exceedsMax(unit: WeightUnit): Boolean =
        totalValue?.let { UploadWeights.round(it, unit) > UploadWeights.maxTotal(unit) } ?: false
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

/** Toda la evolución del ejercicio (para la mejor marca previa y localizar el registro, B19). */
private const val EVOLUTION_ALL = "all"

/**
 * «Guardar registro» (Subir Hit UPL-11.1 y Progreso › Fuerza MTS-20.1, API·P14): `POST` del registro con su desglose
 * [load] (en la unidad de [total]) y la fecha [performedAt] (segundos Unix). Mientras el API no devuelva el id ni la
 * marca previa (G4), B19: lee la evolución del ejercicio antes (mejor marca previa, para la etiqueta) y, si hace falta,
 * después (localiza el registro nuevo, para «Editar»). Quien llama invalida las métricas si sale bien.
 */
internal suspend fun MetricsRepository.saveRecord(
    exercise: ExerciseId,
    load: List<LoadPart>,
    total: Weight,
    performedAt: Long,
): Result<SavedRecord> {
    val unit = total.unit.systemApiName
    val before = getStrengthEvolution(exercise.apiName, EVOLUTION_ALL, unit).getOrNull()
    return createTraining(exercise, load, performedAt).map { id ->
        val trainingId = id ?: getStrengthEvolution(exercise.apiName, EVOLUTION_ALL, unit)
            .getOrNull()?.let { SavedRecords.locateNew(before, it, total.value, performedAt) }
        SavedRecord(
            exercise = exercise,
            plates = Weight(load.sumOf(LoadType.Plates), total.unit),
            bar = Weight(load.sumOf(LoadType.Bar), total.unit),
            total = total,
            performedAt = performedAt,
            trainingId = trainingId,
            mark = SavedRecords.mark(total, before),
            idFromApi = id != null,
        )
    }
}

/**
 * «Guardar cambios» de «Editar registro» sobre el registro recién guardado (UPL-12.2, MTS-20.2 → 22.1): PATCH con el
 * total redondeado y, si cambió el día, la fecha nueva (a la misma hora del registro), más el desglose que conoce la app
 * ([SavedRecords.editLoad]) para que un API que lo guarda no lo cambie por el de por defecto. `null` si no se puede
 * (sin id, total no válido o ya guardando).
 */
internal suspend fun MetricsRepository.updateSavedRecord(
    record: SavedRecord,
    edit: RecordEdit,
    zone: ZoneId = ZoneId.systemDefault(),
): Result<Unit>? {
    val trainingId = record.trainingId ?: return null
    val value = edit.totalValue?.takeIf { !edit.saving } ?: return null
    val rounded = UploadWeights.round(value, record.total.unit).takeIf { it > 0.0 } ?: value
    return updateTraining(
        trainingId,
        rounded,
        record.total.unit.systemApiName,
        edit.performedAt(record.performedAt, zone),
        SavedRecords.editLoad(record, rounded),
    )
}

/**
 * La fecha que manda «Guardar cambios»: si el día de [RecordEdit.date] no es el del registro ([original], segundos
 * Unix), ese día a la misma hora; si es el mismo, `null` (no se cambia).
 */
internal fun RecordEdit.performedAt(original: Long, zone: ZoneId = ZoneId.systemDefault()): Long? {
    val at = Instant.ofEpochSecond(original).atZone(zone)
    return date.takeIf { it != at.toLocalDate() }?.atTime(at.toLocalTime())?.atZone(zone)?.toEpochSecond()
}

/** Suma de las entradas del desglose de [type] (0 si no hay ninguna). */
internal fun List<LoadPart>.sumOf(type: LoadType): Double =
    UploadWeights.sum(*filter { it.type == type }.map { it.weight.value }.toDoubleArray())

/** Unidad de peso de un sistema de medida. */
internal val MeasureSystem.weightUnit: WeightUnit
    get() = when (this) {
        MeasureSystem.Metric -> WeightUnit.Kg
        MeasureSystem.Imperial -> WeightUnit.Lbs
    }

/** `unit` de las peticiones v1 (`metric`/`imperial`) para una unidad de peso. */
internal val WeightUnit.systemApiName: String
    get() = when (this) {
        WeightUnit.Kg -> MeasureSystem.Metric.apiName
        WeightUnit.Lbs -> MeasureSystem.Imperial.apiName
    }
