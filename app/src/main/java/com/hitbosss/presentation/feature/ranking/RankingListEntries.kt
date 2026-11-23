package com.hitbosss.presentation.feature.ranking

import com.hitbosss.domain.model.Gender
import com.hitbosss.domain.model.Level
import com.hitbosss.domain.model.LevelRange
import com.hitbosss.domain.model.LevelTable
import com.hitbosss.domain.model.RankingOrder
import com.hitbosss.domain.model.RankingQuery
import com.hitbosss.domain.model.RankingRow
import com.hitbosss.domain.model.RankingWindow
import com.hitbosss.domain.model.WeightUnit

/** Unidad de los rangos de nivel: la del peso de las filas o, por HitPoints, HP. */
enum class RankingRangeUnit { Kg, Lbs, HitPoints }

/** Lo que va en la lista del ranking, en orden. */
sealed interface RankingListItem {
    /** Franja pegajosa de un nivel con filas (RNK-04.5, RNK-05): nombre y rango. [firstUserId] la hace única. */
    data class LevelHeader(val range: LevelRange, val unit: RankingRangeUnit, val firstUserId: String) : RankingListItem

    /** Nivel sin nadie con estos filtros («niveles libres», RNK-01.4). */
    data class FreeLevel(val range: LevelRange, val unit: RankingRangeUnit) : RankingListItem

    /** Fila [windowIndex] de la [RankingWindow]. */
    data class Row(val windowIndex: Int, val row: RankingRow) : RankingListItem
}

/**
 * [item] y su tramo del contenedor de la lista: [first] y [last] de su contenedor (esquinas de arriba y de abajo) y
 * [dashed] si es el bloque discontinuo de los niveles libres.
 */
data class RankingListEntry(val item: RankingListItem, val first: Boolean, val last: Boolean, val dashed: Boolean)

/**
 * Lista que pinta la pantalla para [window] con la [query] que la pidió.
 *
 * - **Género = Ambos**: solo las filas (ranking mixto, sin cabeceras: B37).
 * - **Hombre o Mujer** (B47): una franja delante de las filas de cada nivel, con el rango de la tabla local (B18,
 *   [LevelTable.ranges]) en la unidad de las filas (kg o lbs) o en HitPoints. El nivel de una fila es el que da el
 *   servidor para el orden (`levelWeight` o `levelHitPoints`); si no lo da, se calcula con la tabla.
 * - **Niveles libres** (RNK-01.4): un nivel sin filas se pinta atenuado en su sitio (de Élite a Principiante) cuando
 *   se sabe que está vacío: por encima de la primera fila si la ventana empieza en el puesto 1, entre dos niveles
 *   cargados y por debajo de la última si la ventana llega al final. Con filtro de nivel solo cuentan los elegidos.
 *   Los seguidos van en un bloque discontinuo; las franjas y las filas, en el contenedor de borde continuo.
 */
fun rankingListEntries(window: RankingWindow, query: RankingQuery): List<RankingListEntry> {
    val gender = query.gender
    val items = if (gender == null) {
        window.rows.mapIndexed { index, row -> RankingListItem.Row(index, row) }
    } else {
        withLevels(window, query, gender)
    }
    return items.mapIndexed { index, item ->
        val dashed = item is RankingListItem.FreeLevel
        RankingListEntry(
            item = item,
            first = index == 0 || (items[index - 1] is RankingListItem.FreeLevel) != dashed,
            last = index == items.lastIndex || (items[index + 1] is RankingListItem.FreeLevel) != dashed,
            dashed = dashed,
        )
    }
}

private fun withLevels(window: RankingWindow, query: RankingQuery, gender: Gender): List<RankingListItem> {
    val unit = when {
        query.order == RankingOrder.HitPoints -> RankingRangeUnit.HitPoints
        window.rows.firstOrNull()?.total?.unit == WeightUnit.Lbs -> RankingRangeUnit.Lbs
        else -> RankingRangeUnit.Kg
    }
    val ranges = LevelTable.ranges(
        sport = query.sport,
        exercise = query.exercise,
        gender = gender,
        order = query.order,
        unit = if (unit == RankingRangeUnit.Lbs) WeightUnit.Lbs else WeightUnit.Kg,
    ).associateBy { it.level }
    // De Élite a Principiante; con filtro de nivel, solo los elegidos.
    val shown = Level.entries.reversed().filter { query.levels.isEmpty() || it in query.levels }

    // Cada nivel libre una sola vez: con niveles no monótonos (respaldo de la tabla) la clave se repetiría.
    val emittedFree = mutableSetOf<Level>()
    fun freeBetween(above: Level?, below: Level?): List<RankingListItem> = shown
        .filter { (above == null || it < above) && (below == null || it > below) && emittedFree.add(it) }
        .map { RankingListItem.FreeLevel(ranges.getValue(it), unit) }

    val items = mutableListOf<RankingListItem>()
    var current: Level? = null
    window.rows.forEachIndexed { index, row ->
        val level = row.level(query, gender)
        if (level != current) {
            val knownAbove = current != null || window.start == 0
            if (knownAbove) items += freeBetween(above = current, below = level)
            items += RankingListItem.LevelHeader(ranges.getValue(level), unit, row.user.id)
            current = level
        }
        items += RankingListItem.Row(index, row)
    }
    if (window.end >= window.total && current != null) items += freeBetween(above = current, below = null)
    return items
}

/** Nivel de la fila en el orden del ranking; sin el del servidor, el de la tabla local. */
private fun RankingRow.level(query: RankingQuery, gender: Gender): Level = when (query.order) {
    RankingOrder.Kg -> levelWeight ?: LevelTable.levelFor(total, query.sport, query.exercise, gender)
    RankingOrder.HitPoints -> levelHitPoints
        ?: LevelTable.thresholds(query.sport, query.exercise, gender, RankingOrder.HitPoints).levelOf(hitPoints)
}
