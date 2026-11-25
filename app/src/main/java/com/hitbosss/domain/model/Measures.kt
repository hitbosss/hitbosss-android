package com.hitbosss.domain.model

/** `{value, unit}` del API v1 (perfil y métricas): [unit] tal cual llega (`kg`, `lbs`, `cm`, `in`…). */
data class Measurement(
    val value: Double,
    val unit: String,
)

/** Sistema de medida del usuario = parámetro `unit` de cada petición v2 (A19). No se llama `Unit` (choca con kotlin.Unit). */
enum class MeasureSystem(override val apiName: String) : ApiEnum {
    Metric("metric"),
    Imperial("imperial");

    companion object {
        fun fromApi(value: String?): MeasureSystem? = apiEnumOf<MeasureSystem>(value)
    }
}

enum class WeightUnit(override val apiName: String) : ApiEnum {
    Kg("kg"),
    Lbs("lbs");

    companion object {
        fun fromApi(value: String?): WeightUnit? = apiEnumOf<WeightUnit>(value)
    }
}

/** Peso tal como lo da el servidor (2 decimales, en la unidad pedida). La app no recalcula totales. */
data class Weight(val value: Double, val unit: WeightUnit)

/**
 * Tipo de una entrada del desglose. Un tipo que la app aún no conoce (p. ej. `bodyweight` en el futuro) no se
 * descarta: llega como [Other] con su nombre en crudo para pintarlo tal cual (02-api-client §4).
 */
sealed interface LoadType {
    val apiName: String

    data object Bar : LoadType {
        override val apiName = "bar"
    }

    data object Plates : LoadType {
        override val apiName = "plates"
    }

    data class Other(override val apiName: String) : LoadType

    companion object {
        private val known = listOf(Bar, Plates)

        fun fromApi(value: String): LoadType {
            val v = value.trim()
            return known.firstOrNull { it.apiName.equals(v, ignoreCase = true) } ?: Other(v)
        }
    }
}

/** Una entrada del desglose del peso (API·P11): el servidor suma el total. */
data class LoadPart(val type: LoadType, val weight: Weight)
