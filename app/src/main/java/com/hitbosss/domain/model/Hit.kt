package com.hitbosss.domain.model

/** Estado de un HIT (`GET /v2/hits/{id}`): `pending` solo lo ve su dueño. */
enum class HitStatus(override val apiName: String) : ApiEnum {
    Published("published"),
    Pending("pending");

    companion object {
        fun fromApi(value: String?): HitStatus? = apiEnumOf<HitStatus>(value)
    }
}

/** Dueño de un HIT: [UserRef] y sus HITs publicados y visibles («4 Hits subidos»). */
data class HitUser(val ref: UserRef, val hitsCount: Int)

/**
 * Un HIT tal como lo da el servidor (Ver Hit y Comprobar peso, ranking.md RNK-07). Nada se recalcula: puesto (sin
 * filtros, solo si es el HIT que cuenta), total, HitPoints y niveles son los del servidor.
 *
 * - Pendiente (solo el dueño): [position], [previousPosition], [improvement], [hitPoints], niveles, [videoUrl] y
 *   [publishedAt] son `null`.
 * - [segments] nunca falta: en los HITs de antes de la 4.0 es `{0, s, s}` (s = segundo donde empieza el levantamiento)
 *   o `{0, 0, 0}` si no se sabe.
 * - [performedAt] y [publishedAt]: segundos Unix.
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
) {
    /** Peso de la barra y de los discos del desglose; una entrada de peso 0 no viene del servidor (= 0). */
    fun loadOf(type: LoadType): Weight = load.firstOrNull { it.type == type }?.weight ?: Weight(0.0, total.unit)
}

/**
 * Tramo del pesaje para la etiqueta de Comprobar peso («0:02 – 0:08», RNK-07.2): `null` si no hay pesaje marcado
 * (`weighInEnd ≤ weighInStart`, p. ej. los HITs antiguos sin segundo del levantamiento, B50).
 */
val Segments.weighIn: ClosedFloatingPointRange<Double>?
    get() = (weighInStart..weighInEnd).takeIf { weighInEnd > weighInStart }
