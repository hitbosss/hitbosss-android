package com.hitbosss.presentation.feature.metrics

import com.hitbosss.domain.model.ProgressPhoto
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** «Individual | Comparado» de la tarjeta de fotos (M5, MTF-14.1). */
enum class PhotoMode { Individual, Compare }

/**
 * Fotos de progreso (M5) de la más antigua a la más reciente: así las recorre Individual y así se montan las miniaturas
 * de Comparado (el API las da al revés, `taken_at DESC`). Peso, grasa (masa, B21) y músculo de cada foto van en la
 * unidad del usuario.
 */
data class PhysicalPhotos(val photos: List<ProgressPhoto> = emptyList()) {

    /** La foto nueva (la más reciente) al final. */
    fun plus(photo: ProgressPhoto): PhysicalPhotos = PhysicalPhotos((photos + photo).sortedBy { it.takenAt })

    /** La foto [id] con su imagen nueva ([photo]: misma fecha, así que no cambia de sitio). */
    fun replacing(id: Long, photo: ProgressPhoto): PhysicalPhotos =
        PhysicalPhotos(photos.map { if (it.id == id) photo else it }.sortedBy { it.takenAt })

    /** Sin la foto [id] (borrada). */
    fun without(id: Long): PhysicalPhotos = PhysicalPhotos(photos.filterNot { it.id == id })

    companion object {
        fun fromApi(photos: List<ProgressPhoto>): PhysicalPhotos = PhysicalPhotos(photos.sortedBy { it.takenAt })
    }
}

/**
 * Lo que enseña la tarjeta de fotos: el modo y, en Comparado, la foto de la izquierda (índice en
 * [PhysicalPhotos.photos]; `null` = la primera). La de la derecha es siempre la más reciente (MTF-14.2/14.3: tocar otra
 * miniatura solo cambia la izquierda; el Figma no dibuja cómo cambiar la derecha).
 */
data class PhotoView(val mode: PhotoMode = PhotoMode.Individual, val left: Int? = null) {

    /** Las dos fotos de Comparado (izquierda, derecha); con menos de 2 fotos no hay comparación. */
    fun comparison(count: Int): Pair<Int, Int>? {
        if (count < 2) return null
        val right = count - 1
        val l = left?.takeIf { it in 0 until right } ?: 0
        return l to right
    }

    /**
     * Se borró la foto [index]: la de la izquierda sigue siendo la misma foto (las de detrás bajan un puesto); si era
     * ella, vuelve a la primera.
     */
    fun without(index: Int): PhotoView {
        val l = left ?: return this
        return when {
            index < l -> copy(left = l - 1)
            index == l -> copy(left = null)
            else -> this
        }
    }

    /** Toca la miniatura [index]: pasa a la izquierda (MTF-14.3). La de la derecha no cambia nada. */
    fun select(index: Int, count: Int): PhotoView {
        val (_, right) = comparison(count) ?: return this
        return if (index in 0 until right) copy(left = index) else this
    }
}

/** Los tres Stat de una foto (M5): peso, grasa en % (con el peso de la foto, B21) y músculo; `null` = sin dato. */
data class PhotoStats(val weight: Double?, val fatPercent: Double?, val muscle: Double?) {
    companion object {
        fun of(photo: ProgressPhoto) = PhotoStats(photo.weightKg, photo.fatPercent, photo.muscleKg)
    }
}

/**
 * Paso activo del Page Indicator de Individual: uno por foto; el del DS admite como mucho [MAX_INDICATOR_STEPS], así que
 * con más fotos se reparten en ese número de pasos (primera foto = primer paso, última = último). Devuelve
 * (pasos, activo).
 */
internal fun photoIndicator(page: Int, count: Int): Pair<Int, Int> {
    if (count <= MAX_INDICATOR_STEPS) return count to page.coerceIn(0, (count - 1).coerceAtLeast(0))
    val active = Math.round(page.coerceIn(0, count - 1) * (MAX_INDICATOR_STEPS - 1).toDouble() / (count - 1)).toInt()
    return MAX_INDICATOR_STEPS to active
}

/** Día de una foto en la zona del móvil (`takenAt` en segundos Unix): el del chip de fecha. */
internal fun photoDay(epochSeconds: Long, zone: ZoneId = ZoneId.systemDefault()): LocalDate =
    Instant.ofEpochSecond(epochSeconds).atZone(zone).toLocalDate()

/** Pasos del Page Indicator del DS. */
private const val MAX_INDICATOR_STEPS = 13
