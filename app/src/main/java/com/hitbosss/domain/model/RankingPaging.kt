package com.hitbosss.domain.model

/**
 * Paginación manual del ranking por `offset` (A21; sin Paging 3). Todo puro: quien pinta la lista guarda la
 * [RankingWindow] y no pide una página mientras otra está en camino (sin precargar de más: 50 peticiones/min, H19).
 */
object RankingPaging {

    /** Filas por página (`limit`, A21). */
    const val LIMIT = 50

    /**
     * La página siguiente (o la anterior) se pide cuando la última (o la primera) fila visible está a esta distancia
     * o menos del borde de lo cargado (propuesta de ranking.md «Paginación y carga incremental»).
     */
    const val PREFETCH_DISTANCE = 10

    /**
     * `offset` de la página que contiene el puesto [position] (≥ 1): `((position − 1) / limit) * limit`, para «Tu
     * posición → Ver» con `me.position` (RNK-06). Vale sin búsqueda: con `q`, los offsets ya no son puestos.
     */
    fun pageOffsetOf(position: Int, limit: Int = LIMIT): Int {
        val size = limit.coerceAtLeast(1)
        return ((position.coerceAtLeast(1) - 1) / size) * size
    }
}

/**
 * Tramo continuo del ranking cargado: las filas servidas desde [start] (offset de la primera página) hasta [end]
 * (offset tras la última). Empieza en la primera página o, con «Ver», en la de tu puesto
 * ([RankingPaging.pageOffsetOf]); crece hacia abajo con [nextOffset] y hacia arriba con [previousOffset].
 * [total] y [me] son los de la última página recibida.
 */
data class RankingWindow(
    val rows: List<RankingRow>,
    val start: Int,
    val end: Int,
    val total: Int,
    val limit: Int,
    val me: RankingRow?,
) {
    /** `offset` de la página siguiente, o `null` si ya está cargado hasta el final. */
    val nextOffset: Int? get() = end.takeIf { it < total }

    /** `offset` de la página anterior, o `null` si la ventana ya empieza en el puesto 1. */
    val previousOffset: Int? get() = if (start > 0) (start - limit).coerceAtLeast(0) else null

    /** ¿Toca pedir [nextOffset]? [lastVisibleIndex] = índice en [rows] de la última fila visible. */
    fun shouldLoadNext(lastVisibleIndex: Int): Boolean =
        nextOffset != null && lastVisibleIndex >= rows.size - 1 - RankingPaging.PREFETCH_DISTANCE

    /** ¿Toca pedir [previousOffset]? [firstVisibleIndex] = índice en [rows] de la primera fila visible. */
    fun shouldLoadPrevious(firstVisibleIndex: Int): Boolean =
        previousOffset != null && firstVisibleIndex <= RankingPaging.PREFETCH_DISTANCE

    /**
     * Añade la página siguiente. Si [page] no es la de [nextOffset] (llega tarde o repetida), no cambia nada. Las
     * filas de un usuario que ya está en la ventana (el ranking se ha movido entre páginas) no se repiten.
     */
    fun append(page: RankingPage): RankingWindow {
        if (nextOffset == null || page.rows.offset != end) return this
        return copy(
            rows = rows + page.rows.items.withoutUsersIn(rows),
            end = page.endOffset(),
            total = page.rows.total,
            me = page.me,
        )
    }

    /** Añade delante la página anterior (la de [previousOffset]); cualquier otra no cambia nada. */
    fun prepend(page: RankingPage): RankingWindow {
        if (previousOffset == null || page.rows.offset != previousOffset) return this
        return copy(
            rows = page.rows.items.withoutUsersIn(rows) + rows,
            start = page.rows.offset,
            total = page.rows.total,
            me = page.me,
        )
    }

    /** Índice en [rows] de la fila de [userId] (la tuya, para «Ver»), o `null` si no está cargada. */
    fun indexOfUser(userId: String): Int? = rows.indexOfFirst { it.user.id == userId }.takeIf { it >= 0 }

    companion object {
        /** Ventana nueva con una sola página (al entrar, al cambiar filtros, orden o búsqueda, o con «Ver»). */
        fun of(page: RankingPage): RankingWindow = RankingWindow(
            rows = page.rows.items.distinctBy { it.user.id },
            start = page.rows.offset,
            end = page.endOffset(),
            total = page.rows.total,
            limit = page.rows.limit.coerceAtLeast(1),
            me = page.me,
        )
    }
}

/**
 * Offset tras la página: el servidor sirve `limit` filas salvo en la última. Sale de `offset`/`limit`/`total` y no
 * del número de filas leídas, porque el mapper puede descartar alguna (y entonces se repetiría la siguiente página).
 */
private fun RankingPage.endOffset(): Int =
    minOf(rows.offset + rows.limit.coerceAtLeast(1), rows.total).coerceAtLeast(rows.offset)

private fun List<RankingRow>.withoutUsersIn(loaded: List<RankingRow>): List<RankingRow> {
    val ids = loaded.mapTo(HashSet()) { it.user.id }
    return filter { ids.add(it.user.id) }
}
