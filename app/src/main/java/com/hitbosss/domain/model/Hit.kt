package com.hitbosss.domain.model

/** Estado de un HIT (`GET /v2/hits/{id}`): `pending` solo lo ve su dueño. */
enum class HitStatus(override val apiName: String) : ApiEnum {
    Published("published"),
    Pending("pending");

    companion object {
        fun fromApi(value: String?): HitStatus? = apiEnumOf<HitStatus>(value)
    }
}

/**
 * Dueño de un HIT: [UserRef] y sus HITs publicados y visibles («4 Hits subidos»).
 *
 * @param gender su género (API F6.27), para el umbral del nivel de Ver Hit; `null` si el API no lo trae (anterior a
 *   F6.27) o trae uno que la app no conoce.
 */
data class HitUser(val ref: UserRef, val hitsCount: Int, val gender: Gender? = null)

/**
 * Un HIT tal como lo da el servidor (Ver Hit y Comprobar peso, ranking.md RNK-07). Nada se recalcula: puesto (sin
 * filtros, solo si es el HIT que cuenta), total, HitPoints y niveles son los del servidor.
 *
 * - Pendiente (solo el dueño): [position], [previousPosition], [improvement], [improvementHitPoints], [hitPoints],
 *   niveles, [videoUrl] y [publishedAt] son `null`.
 * - [improvement] e [improvementHitPoints]: peso y HitPoints de más sobre el mejor anterior al publicar (pueden ser
 *   ≤ 0; `null` sin marca anterior y, los HitPoints, en los HITs publicados antes de F6.19).
 * - [segments] nunca falta: en los HITs de antes de la 4.0 es `{0, s, s}` (s = segundo donde empieza el levantamiento)
 *   o `{0, 0, 0}` si no se sabe.
 * - [performedAt] y [publishedAt]: segundos Unix.
 * - [ownerBests]: los HITs que cuentan de su dueño, en el orden de `bests` de su perfil (el carrusel de Ver Hit); puede
 *   no incluir este (superado, oculto o pendiente).
 */
data class HitDetail(
    val hitId: Int,
    val status: HitStatus,
    val user: HitUser,
    val sport: Sport,
    val exercise: ExerciseId,
    val position: Int?,
    val previousPosition: Int?,
    val improvement: Weight?,
    val total: Weight,
    val load: List<LoadPart>,
    val hitPoints: Double?,
    val levelWeight: Level?,
    val levelHitPoints: Level?,
    val videoUrl: String?,
    val segments: Segments,
    val performedAt: Long,
    val publishedAt: Long?,
    val isOwn: Boolean,
    val isHidden: Boolean,
    val ownerBests: List<OwnerBest> = emptyList(),
    val improvementHitPoints: Double? = null,
) {
    /**
     * «Nueva marca personal» (F15.18): está en el ranking y mejora la marca anterior en peso o en HitPoints. Un primer
     * Hit (sin marca anterior) no lo es.
     */
    val isNewPersonalHit: Boolean
        get() = position != null && ((improvement?.value ?: 0.0) > 0.0 || (improvementHitPoints ?: 0.0) > 0.0)

    /** Peso de la barra y de los discos del desglose; una entrada de peso 0 no viene del servidor (= 0). */
    fun loadOf(type: LoadType): Weight = load.firstOrNull { it.type == type }?.weight ?: Weight(0.0, total.unit)
}

/** Un HIT que cuenta del dueño de otro (`HitDetail.ownerBests`): su detalle es `GET /v2/hits/{hitId}`. */
data class OwnerBest(val sport: Sport, val exercise: ExerciseId, val hitId: Int)

/**
 * Tramo del pesaje para la etiqueta de Comprobar peso («0:02 – 0:08», RNK-07.2): `null` si no hay pesaje marcado
 * (`weighInEnd ≤ weighInStart`, p. ej. los HITs antiguos sin segundo del levantamiento, B50).
 */
val Segments.weighIn: ClosedFloatingPointRange<Double>?
    get() = (weighInStart..weighInEnd).takeIf { weighInEnd > weighInStart }

/** Estado de un Hit en las listas del perfil: `ranked` = el que cuenta en su ejercicio; `beaten` = superado u oculto. */
enum class HitRankStatus(override val apiName: String) : ApiEnum {
    Ranked("ranked"),
    Beaten("beaten");

    companion object {
        fun fromApi(value: String?): HitRankStatus? = apiEnumOf<HitRankStatus>(value)
    }
}

/** Filtro `status` de `GET /v2/users/{id}/hits` (chips Todos · En ranking · Superados). */
enum class HitStatusFilter(override val apiName: String) : ApiEnum {
    All("all"),
    Ranked("ranked"),
    Beaten("beaten"),
}

/**
 * Un Hit de una lista (`HitSummary`: pestaña Hits del perfil y Hits ocultos). Lo da el servidor tal cual: [position]
 * (ranking sin filtros) solo cuando es [HitRankStatus.Ranked]; un oculto llega como `beaten` con [isHidden] (solo lo ve
 * su dueño). [videoUrl] `null` si no tiene vídeo (la miniatura sale de él, B36). Fechas en segundos Unix.
 */
data class HitSummary(
    val hitId: Int,
    val sport: Sport,
    val exercise: ExerciseId,
    val total: Weight,
    val hitPoints: Double?,
    val videoUrl: String?,
    val performedAt: Long,
    val publishedAt: Long,
    val status: HitRankStatus,
    val position: Int?,
    val isHidden: Boolean,
)
