package com.hitbosss.presentation.feature.metrics

import com.hitbosss.presentation.feature.metrics.ProgressFixtures.DEC_14_2025
import com.hitbosss.presentation.feature.metrics.ProgressFixtures.FEB_28_2026
import com.hitbosss.presentation.feature.metrics.ProgressFixtures.OCT_12_2025
import com.hitbosss.presentation.feature.metrics.ProgressFixtures.photo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

/**
 * Fotos de progreso (M5): orden de la más antigua a la más reciente, Comparado (primera y última; otra miniatura cambia la
 * izquierda), Stat de una foto (grasa en % con su peso, B21), pasos del Page Indicator y día del chip.
 */
class PhysicalPhotosTest {

    @Test
    fun `las fotos del API se ordenan de la mas antigua a la mas reciente y la nueva va al final`() {
        val photos = PhysicalPhotos.fromApi(listOf(photo(3, FEB_28_2026), photo(1, OCT_12_2025), photo(2, DEC_14_2025)))
        assertEquals(listOf(1L, 2L, 3L), photos.photos.map { it.id })
        assertEquals(listOf(1L, 2L, 3L, 99L), photos.plus(ProgressFixtures.uploadedPhoto).photos.map { it.id })
    }

    @Test
    fun `Comparado necesita dos fotos y empieza con la primera y la ultima`() {
        assertNull(PhotoView().comparison(0))
        assertNull(PhotoView().comparison(1))
        assertEquals(0 to 1, PhotoView().comparison(2))
        assertEquals(0 to 5, PhotoView(PhotoMode.Compare).comparison(6))
    }

    @Test
    fun `otra miniatura pasa a la izquierda y la de la derecha no cambia nada`() {
        val view = PhotoView(PhotoMode.Compare).select(2, 6)
        assertEquals(2 to 5, view.comparison(6))
        assertEquals(view, view.select(5, 6))
        assertEquals(view, view.select(9, 6))
        // Con una foto nueva la derecha pasa a ser la nueva y la izquierda se queda.
        assertEquals(2 to 6, view.comparison(7))
    }

    @Test
    fun `una izquierda que ya no vale vuelve a la primera`() {
        assertEquals(0 to 1, PhotoView(left = 4).comparison(2))
    }

    @Test
    fun `los Stat de una foto llevan la grasa en porcentaje con el peso de la foto`() {
        val stats = PhotoStats.of(photo(1, OCT_12_2025))
        assertEquals(81.2, stats.weight!!, 0.0)
        assertEquals(17.8, stats.fatPercent!!, 0.01)
        assertEquals(38.9, stats.muscle!!, 0.0)
        assertNull(PhotoStats.of(photo(1, OCT_12_2025, weight = null)).fatPercent)
    }

    @Test
    fun `el Page Indicator lleva un paso por foto hasta 13 y despues las reparte`() {
        assertEquals(6 to 2, photoIndicator(2, 6))
        assertEquals(1 to 0, photoIndicator(0, 1))
        assertEquals(13 to 12, photoIndicator(12, 13))
        assertEquals(13 to 0, photoIndicator(0, 30))
        assertEquals(13 to 12, photoIndicator(29, 30))
        assertEquals(13 to 6, photoIndicator(15, 31))
    }

    @Test
    fun `el dia del chip es el de la zona del movil`() {
        assertEquals(LocalDate.of(2026, 2, 28), photoDay(FEB_28_2026, ZoneOffset.UTC))
        // 23:30 UTC del 28 es ya el 1 de marzo en Madrid.
        assertEquals(LocalDate.of(2026, 3, 1), photoDay(FEB_28_2026 + 11 * 3600 + 1800, ZoneId.of("Europe/Madrid")))
    }
}
