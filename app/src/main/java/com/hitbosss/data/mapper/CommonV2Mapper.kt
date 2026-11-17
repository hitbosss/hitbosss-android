package com.hitbosss.data.mapper

import android.util.Log
import com.hitbosss.data.remote.dto.v2.LoadItemDto
import com.hitbosss.data.remote.dto.v2.PageDto
import com.hitbosss.data.remote.dto.v2.SegmentsDto
import com.hitbosss.data.remote.dto.v2.UserRefDto
import com.hitbosss.data.remote.dto.v2.WeightDto
import com.hitbosss.domain.model.LoadPart
import com.hitbosss.domain.model.LoadType
import com.hitbosss.domain.model.Page
import com.hitbosss.domain.model.Segments
import com.hitbosss.domain.model.UserRef
import com.hitbosss.domain.model.Weight
import com.hitbosss.domain.model.WeightUnit

// Mappers de los tipos comunes v2. Tolerantes: un valor que la app no entiende devuelve `null` (y quien llama
// decide si descarta la fila) en vez de romper toda la respuesta. Nunca recalculan lo que da el servidor.

/** `null` si la unidad no es `kg`/`lbs`. */
fun WeightDto.toDomain(): Weight? = WeightUnit.fromApi(unit)?.let { Weight(value, it) }

/** Tipo desconocido → [LoadType.Other] (se pinta en crudo); `null` solo si el peso no se entiende. */
fun LoadItemDto.toDomain(): LoadPart? = weight.toDomain()?.let { LoadPart(LoadType.fromApi(type), it) }

fun SegmentsDto.toDomain(): Segments = Segments(weighInStart, weighInEnd, liftStart)

fun UserRefDto.toDomain(): UserRef = UserRef(id, username, profilePic, countryCode)

/**
 * Las filas que [transform] no sabe leer (`null`) se descartan con un aviso en el log (sin datos de la fila);
 * `total`/`offset`/`limit` son los del servidor.
 */
fun <D, T : Any> PageDto<D>.toDomain(transform: (D) -> T?): Page<T> {
    val mapped = items.mapNotNull(transform)
    val dropped = items.size - mapped.size
    if (dropped > 0) {
        // runCatching: en los tests de JVM `android.util.Log` no existe (lanza «not mocked»).
        runCatching { Log.w("HitbosssApi", "$dropped of ${items.size} rows dropped (unknown server value), offset=$offset") }
    }
    return Page(items = mapped, total = total, offset = offset, limit = limit)
}
