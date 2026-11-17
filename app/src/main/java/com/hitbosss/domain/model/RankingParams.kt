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
