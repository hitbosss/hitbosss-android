package com.hitbosss.presentation.feature.upload

import com.hitbosss.domain.model.StrengthMark
import com.hitbosss.domain.model.Weight
import com.hitbosss.domain.model.WeightUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** B19: etiqueta contra la mejor marca previa (Hits y registros) y el registro recién creado en la evolución. */
class SavedRecordsTest {

    private val kg = WeightUnit.Kg

    private fun training(id: Long, weight: Double, at: Long = 1_000) =
        StrengthMark(weightKg = weight, performedAt = at, isHit = false, trainingId = id)

    private fun hit(weight: Double) = StrengthMark(weightKg = weight, performedAt = 900, isHit = true, hitId = 1)

    @Test
    fun `la etiqueta compara con la mejor marca previa, Hits incluidos`() {
        val before = listOf(hit(172.5), training(1, 175.0))
        assertEquals(RecordMark.NewBest(Weight(5.0, kg)), SavedRecords.mark(Weight(180.0, kg), before))
        assertEquals(RecordMark.Equal, SavedRecords.mark(Weight(175.0, kg), before))
        assertNull(SavedRecords.mark(Weight(170.0, kg), before))
        assertEquals(RecordMark.First, SavedRecords.mark(Weight(60.0, kg), emptyList()))
        // Sin la lectura previa no se sabe.
        assertNull(SavedRecords.mark(Weight(180.0, kg), null))
    }

    @Test
    fun `el registro nuevo es el que no estaba antes y tiene el total`() {
        val before = listOf(training(1, 180.0), hit(172.5))
        val after = before + training(9, 150.0) + training(12, 180.0)
        assertEquals(12L, SavedRecords.locateNew(before, after, 180.0, 1_000))
        // Ninguno nuevo con ese total pero solo uno nuevo: ese (el servidor pudo redondear).
        assertEquals(9L, SavedRecords.locateNew(before, before + training(9, 150.0), 180.0, 1_000))
        // Nada nuevo.
        assertNull(SavedRecords.locateNew(before, before, 180.0, 1_000))
    }

    @Test
    fun `solo el id que dio el API sirve para convertir en Hit (F15-47)`() {
        val record = SavedRecord(
            exercise = com.hitbosss.domain.model.ExerciseId.Squat,
            plates = Weight(160.0, kg),
            bar = Weight(20.0, kg),
            total = Weight(180.0, kg),
            performedAt = 1_000,
            trainingId = 31,
            mark = null,
        )
        // Localizado por B19 (por defecto): vale para «Editar», no para el `trainingId` del Hit.
        assertNull(record.convertibleId)
        assertEquals(31L, record.copy(idFromApi = true).convertibleId)
        assertNull(record.copy(idFromApi = true, trainingId = null).convertibleId)
    }

    @Test
    fun `el desglose de editar conserva la barra y solo cambia los discos`() {
        val record = SavedRecord(
            exercise = com.hitbosss.domain.model.ExerciseId.Squat,
            plates = Weight(160.0, kg),
            bar = Weight(20.0, kg),
            total = Weight(180.0, kg),
            performedAt = 1_000,
            trainingId = 1,
            mark = null,
        )
        fun load(bar: Double, plates: Double) = listOf(
            com.hitbosss.domain.model.LoadPart(com.hitbosss.domain.model.LoadType.Bar, Weight(bar, kg)),
            com.hitbosss.domain.model.LoadPart(com.hitbosss.domain.model.LoadType.Plates, Weight(plates, kg)),
        )
        assertEquals(load(20.0, 160.0), SavedRecords.editLoad(record, 180.0))
        assertEquals(load(20.0, 162.5), SavedRecords.editLoad(record, 182.5))
        // Total por debajo de la barra (o igual): sin discos, solo el total.
        assertNull(SavedRecords.editLoad(record, 20.0))
        assertNull(SavedRecords.editLoad(record, 15.0))
    }

    @Test
    fun `sin la lectura previa busca el total con la fecha enviada`() {
        val after = listOf(training(3, 180.0, at = 500), training(8, 180.0, at = 1_010), training(4, 175.0, at = 1_000))
        assertEquals(8L, SavedRecords.locateNew(null, after, 180.0, 1_000))
        assertNull(SavedRecords.locateNew(null, after, 190.0, 1_000))
    }
}
