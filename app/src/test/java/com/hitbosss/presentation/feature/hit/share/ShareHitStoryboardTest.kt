package com.hitbosss.presentation.feature.hit.share

import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.Level
import com.hitbosss.domain.model.Segments
import com.hitbosss.domain.model.Weight
import com.hitbosss.domain.model.WeightUnit
import com.hitbosss.presentation.feature.hit.figmaHit
import com.hitbosss.presentation.feature.hit.share.ShareHitLayer.ClosingBackground
import com.hitbosss.presentation.feature.hit.share.ShareHitLayer.Desaturate
import com.hitbosss.presentation.feature.hit.share.ShareHitLayer.Flash
import com.hitbosss.presentation.feature.hit.share.ShareHitLayer.Header
import com.hitbosss.presentation.feature.hit.share.ShareHitLayer.HitPoints
import com.hitbosss.presentation.feature.hit.share.ShareHitLayer.Isotype
import com.hitbosss.presentation.feature.hit.share.ShareHitLayer.Medal
import com.hitbosss.presentation.feature.hit.share.ShareHitLayer.Ranking
import com.hitbosss.presentation.feature.hit.share.ShareHitLayer.RedCut
import com.hitbosss.presentation.feature.hit.share.ShareHitLayer.Stores
import com.hitbosss.presentation.feature.hit.share.ShareHitLayer.TagAndDate
import com.hitbosss.presentation.feature.hit.share.ShareHitLayer.Veil
import com.hitbosss.presentation.feature.hit.share.ShareHitLayer.Video
import com.hitbosss.presentation.feature.hit.share.ShareHitLayer.WeightGrow
import com.hitbosss.presentation.feature.hit.share.ShareHitLayer.WordmarkAndMotto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

/** La composición del vídeo de Compartir Hit (ANI-SH): capas, tiempos y datos para un `HitDetail`. */
class ShareHitStoryboardTest {

    /** El vídeo de Marcos: Press de banca 60 kg, 74,2 HP, #3, Principiante, +5 kg; el levantamiento acaba a los 7,07 s. */
    private val marcos = figmaHit(segments = Segments(0.0, 0.0, 0.0)).copy(
        exercise = ExerciseId.BenchPress,
        total = Weight(60.0, WeightUnit.Kg),
        hitPoints = 74.2,
        position = 3,
        levelWeight = Level.Beginner,
        levelHitPoints = Level.Advanced,
        improvement = Weight(5.0, WeightUnit.Kg),
        performedAt = LocalDate.of(2026, 11, 15).atStartOfDay().toEpochSecond(ZoneOffset.UTC) + 3_600,
    )

    private fun plan(
        hit: com.hitbosss.domain.model.HitDetail = marcos,
        duration: Double = 7.07,
        total: Int? = 10_482,
        format: ShareHitVideoFormat = ShareHitVideoFormat.Epic,
    ) = ShareHitStoryboard.plan(hit, duration, total, ZoneOffset.UTC, format)

    private fun ShareHitPlan.window(layer: ShareHitLayer) = timing(layer)!!.let { it.start to it.end }

    private fun assertWindow(plan: ShareHitPlan, layer: ShareHitLayer, start: Double, end: Double) {
        val (s, e) = plan.window(layer)
        assertEquals("$layer start", start, s, 1e-9)
        assertEquals("$layer end", end, e, 1e-9)
    }

    @Test
    fun `los tiempos de la linea del vídeo de Marcos`() {
        val p = plan()
        assertEquals(7.07, p.flashAt, 1e-9)
        assertEquals(17.20, p.duration, 1e-9)
        assertWindow(p, Video, 0.0, 7.07)
        assertWindow(p, Flash, 7.07, 7.23)
        assertWindow(p, Desaturate, 7.07, 7.23)
        assertWindow(p, Veil, 7.23, 7.75)
        assertWindow(p, WeightGrow, 7.75, 8.25)
        assertWindow(p, HitPoints, 8.25, 9.00)
        assertWindow(p, Ranking, 9.00, 9.75)
        assertWindow(p, Medal, 9.75, 10.25)
        assertWindow(p, ShareHitLayer.Level, 9.75, 10.25)
        assertWindow(p, TagAndDate, 10.25, 10.50)
        assertWindow(p, RedCut, 13.75, 14.00)
        assertWindow(p, Header, 0.0, 14.00)
        assertWindow(p, ClosingBackground, 13.75, 17.20)
        assertWindow(p, Isotype, 14.00, 14.75)
        assertWindow(p, WordmarkAndMotto, 14.75, 15.25)
        assertWindow(p, Stores, 15.25, 17.20)
    }

    @Test
    fun `desde el flash la secuencia es fija y solo cambia la fase 1`() {
        // Rustam: flash a los 8,0 s; Fran: a los 8,57 s.
        for (lift in listOf(8.0, 8.57)) {
            val p = plan(duration = lift)
            assertEquals(lift, p.flashAt, 1e-9)
            assertEquals(lift + 10.13, p.duration, 1e-9)
            assertWindow(p, HitPoints, lift + 1.18, lift + 1.93)
            assertWindow(p, Stores, lift + 8.18, lift + 10.13)
        }
    }

    @Test
    fun `la fase 1 empieza en el inicio del levantamiento`() {
        val p = plan(marcos.copy(segments = Segments(2.0, 8.0, 11.0)), duration = 20.0)
        assertEquals(11.0, p.clipStart, 1e-9)
        assertEquals(9.0, p.flashAt, 1e-9)
    }

    @Test
    fun `un inicio al final del video deja medio segundo de fase 1`() {
        val p = plan(marcos.copy(segments = Segments(0.0, 0.0, 30.0)), duration = 20.0)
        assertEquals(19.5, p.clipStart, 1e-9)
        assertEquals(0.5, p.flashAt, 1e-9)
    }

    @Test
    fun `los datos de la tarjeta salen del HitDetail`() {
        val p = plan()
        assertEquals("marcos_vidal", p.username)
        assertEquals(ExerciseId.BenchPress, p.exercise)
        assertEquals(Weight(60.0, WeightUnit.Kg), p.total)
        assertEquals(
            listOf(
                ShareHitRow.HitPoints(74.2),
                ShareHitRow.Ranking(3, 10_482, ShareHitMedal.Bronze),
                // El nivel por kilos (Q34), no el de HitPoints.
                ShareHitRow.Level(Level.Beginner),
            ),
            p.rows,
        )
        assertEquals(ShareHitTag.Beaten(Weight(5.0, WeightUnit.Kg)), p.tag)
        assertEquals(LocalDate.of(2026, 11, 15), p.date)
    }

    @Test
    fun `la medalla cambia con el puesto`() {
        assertEquals(ShareHitMedal.Gold, ShareHitStoryboard.medal(1))
        assertEquals(ShareHitMedal.Silver, ShareHitStoryboard.medal(2))
        assertEquals(ShareHitMedal.Bronze, ShareHitStoryboard.medal(3))
        assertNull(ShareHitStoryboard.medal(4))
        assertEquals(ShareHitRow.Ranking(187, 10_482, null), plan(marcos.copy(position = 187)).rows[1])
    }

    @Test
    fun `etiqueta de record segun B51`() {
        assertEquals(ShareHitTag.NewRecord, plan(marcos.copy(improvement = null)).tag)
        assertNull(plan(marcos.copy(improvement = Weight(0.0, WeightUnit.Kg))).tag)
        assertEquals(
            ShareHitTag.Beaten(Weight(11.0, WeightUnit.Lbs)),
            plan(marcos.copy(improvement = Weight(11.0, WeightUnit.Lbs))).tag,
        )
    }

    @Test
    fun `un Hit que ya no cuenta no lleva fila de ranking ni medalla`() {
        val p = plan(marcos.copy(position = null))
        assertEquals(listOf(ShareHitRow.HitPoints(74.2), ShareHitRow.Level(Level.Beginner)), p.rows)
        assertNull(p.timing(Medal))
    }

    @Test
    fun `sin total de competidores el puesto va sin de N`() {
        assertEquals(ShareHitRow.Ranking(3, null, ShareHitMedal.Bronze), plan(total = null).rows[1])
        // Un total menor que el puesto (ranking con retraso) no se pinta.
        assertEquals(ShareHitRow.Ranking(3, null, ShareHitMedal.Bronze), plan(total = 2).rows[1])
    }

    @Test
    fun `sin HitPoints ni nivel solo queda el ranking`() {
        val p = plan(marcos.copy(hitPoints = null, levelWeight = null))
        assertEquals(listOf(ShareHitRow.Ranking(3, 10_482, ShareHitMedal.Bronze)), p.rows)
    }

    @Test
    fun `avance de una capa`() {
        val p = plan()
        assertEquals(0f, p.progress(HitPoints, 8.0), 0f)
        assertEquals(0.5f, p.progress(HitPoints, 8.625), 1e-4f)
        assertEquals(1f, p.progress(HitPoints, 12.0), 0f)
        assertTrue(p.isActive(Video, 3.0))
        assertFalse(p.isActive(Video, 7.07))
        assertTrue(p.isActive(Stores, 17.0))
    }

    // Limpio A y Limpio B (F15.13b)

    @Test
    fun `Limpio A - el video con el logo y al acabar el corte y el cierre con los tiempos de Epico`() {
        val p = plan(format = ShareHitVideoFormat.CleanA)
        assertEquals(ShareHitVideoFormat.CleanA, p.format)
        assertEquals(7.07, p.flashAt, 1e-9)
        // 7,07 s de levantamiento + 3,45 s de corte y cierre (17,20 − 13,75 en el vídeo de Marcos).
        assertEquals(10.52, p.duration, 1e-9)
        assertEquals(listOf(Video, ShareHitLayer.Logo, RedCut, ClosingBackground, Isotype, WordmarkAndMotto, Stores), p.layers.map { it.layer })
        assertWindow(p, Video, 0.0, 7.07)
        assertWindow(p, ShareHitLayer.Logo, 0.0, 7.32)
        assertWindow(p, RedCut, 7.07, 7.32)
        assertWindow(p, ClosingBackground, 7.07, 10.52)
        assertWindow(p, Isotype, 7.32, 8.07)
        assertWindow(p, WordmarkAndMotto, 8.07, 8.57)
        assertWindow(p, Stores, 8.57, 10.52)
        assertNull(p.timing(Header))
    }

    @Test
    fun `Limpio B - la cabecera de la fase 1 fija y sin tarjeta`() {
        val p = plan(format = ShareHitVideoFormat.CleanB)
        assertEquals(listOf(Video, Header, RedCut, ClosingBackground, Isotype, WordmarkAndMotto, Stores), p.layers.map { it.layer })
        assertWindow(p, Header, 0.0, 7.32)
        assertWindow(p, Stores, 8.57, 10.52)
        // Nombre, ejercicio y peso, sí; filas, etiqueta, flash ni velo, no.
        assertEquals("marcos_vidal", p.username)
        assertEquals(Weight(60.0, WeightUnit.Kg), p.total)
        assertTrue(p.rows.isEmpty())
        assertNull(p.tag)
        listOf(Flash, Desaturate, Veil, WeightGrow, HitPoints, Ranking, Medal, TagAndDate).forEach { assertNull(p.timing(it)) }
    }

    @Test
    fun `los Limpios tambien empiezan en el inicio del levantamiento`() {
        val p = plan(marcos.copy(segments = Segments(2.0, 8.0, 11.0)), duration = 20.0, format = ShareHitVideoFormat.CleanB)
        assertEquals(11.0, p.clipStart, 1e-9)
        assertEquals(9.0, p.flashAt, 1e-9)
        assertEquals(12.45, p.duration, 1e-9)
    }

    @Test
    fun `un fichero por Hit y formato`() {
        assertEquals("hitbosss-hit-812-epic.mp4", ShareHitVideoFormat.Epic.fileName(812))
        assertEquals("hitbosss-hit-812-clean-a.mp4", ShareHitVideoFormat.CleanA.fileName(812))
        assertEquals("hitbosss-hit-812-clean-b.mp4", ShareHitVideoFormat.CleanB.fileName(812))
    }
}
