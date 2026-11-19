package com.hitbosss.domain.model

/** Nivel de un HIT o una fila (`levelWeight` / `levelHitPoints`); también filtro `levels` (CSV). */
enum class Level(override val apiName: String) : ApiEnum {
    Beginner("beginner"),
    Noob("noob"),
    Intermediate("intermediate"),
    Advanced("advanced"),
    Elite("elite");

    companion object {
        fun fromApi(value: String?): Level? = apiEnumOf<Level>(value)
    }
}

/** Grupo de edad del filtro `ages` (CSV, unión). */
enum class AgeGroup(override val apiName: String) : ApiEnum {
    Subjunior("subjunior"),
    Junior("junior"),
    Open("open"),
    Masters("masters");

    companion object {
        fun fromApi(value: String?): AgeGroup? = apiEnumOf<AgeGroup>(value)
    }
}

/** Ámbito del ranking (`place`). `Near` = 50 km de la ubicación guardada (API·P9). */
enum class Place(override val apiName: String) : ApiEnum {
    World("world"),
    National("national"),
    Near("near");

    companion object {
        fun fromApi(value: String?): Place? = apiEnumOf<Place>(value)
    }
}

/** Orden del ranking (`order`): por kilos o por HitPoints. */
enum class RankingOrder(override val apiName: String) : ApiEnum {
    Kg("kg"),
    HitPoints("hitpoints");

    companion object {
        fun fromApi(value: String?): RankingOrder? = apiEnumOf<RankingOrder>(value)
    }
}

/**
 * Lo que pide la pantalla del ranking v2 (`GET /v2/ranking/{sport}/{exercise}`): deporte, ejercicio (o `official`),
 * orden y filtros (ranking.md «Correspondencia Figma ↔ API v2»). Por defecto, por kilos y sin filtros: Ambos
 * ([gender] `null`), todos los niveles y edades (conjuntos vacíos), Global ([Place.World]) y sin búsqueda. Cada
 * cambio es un ranking nuevo con puestos 1..N calculados en el servidor (API·P6); [q] no cambia los puestos.
 * Que [exercise] sea del [sport] lo comprueba el servidor (`RANK_EXERCISE_NOT_ALLOWED`).
 */
data class RankingQuery(
    val sport: Sport,
    val exercise: ExerciseId,
    val order: RankingOrder = RankingOrder.Kg,
    val gender: Gender? = null,
    val levels: Set<Level> = emptySet(),
    val ages: Set<AgeGroup> = emptySet(),
    val place: Place = Place.World,
    /** Subcadena del nombre de usuario; en blanco = sin búsqueda. */
    val q: String? = null,
)
