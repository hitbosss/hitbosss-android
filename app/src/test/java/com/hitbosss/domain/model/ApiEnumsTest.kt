package com.hitbosss.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** `fromApi`: valores del contrato v2, valores nuevos del servidor (no rompen) y mayúsculas. */
class ApiEnumsTest {

    @Test
    fun `cada valor conocido vuelve a su enum`() {
        Sport.entries.forEach { assertEquals(it, Sport.fromApi(it.apiName)) }
        ExerciseId.entries.forEach { assertEquals(it, ExerciseId.fromApi(it.apiName)) }
        MeasureSystem.entries.forEach { assertEquals(it, MeasureSystem.fromApi(it.apiName)) }
        WeightUnit.entries.forEach { assertEquals(it, WeightUnit.fromApi(it.apiName)) }
        Level.entries.forEach { assertEquals(it, Level.fromApi(it.apiName)) }
        AgeGroup.entries.forEach { assertEquals(it, AgeGroup.fromApi(it.apiName)) }
        Place.entries.forEach { assertEquals(it, Place.fromApi(it.apiName)) }
        RankingOrder.entries.forEach { assertEquals(it, RankingOrder.fromApi(it.apiName)) }
        ReportReason.entries.forEach { assertEquals(it, ReportReason.fromApi(it.apiName)) }
        assertEquals(LoadType.Bar, LoadType.fromApi("bar"))
        assertEquals(LoadType.Plates, LoadType.fromApi("plates"))
    }

    @Test
    fun `los nombres del API son los del contrato v2`() {
        assertEquals(listOf("powerlifting", "crossfit"), Sport.entries.map { it.apiName })
        assertEquals(
            listOf("squat", "benchpress", "deadlift", "sumoDeadlift", "snatch", "clean", "cleanAndJerk", "official"),
            ExerciseId.entries.map { it.apiName },
        )
        assertEquals(listOf("metric", "imperial"), MeasureSystem.entries.map { it.apiName })
        assertEquals(listOf("kg", "lbs"), WeightUnit.entries.map { it.apiName })
        assertEquals(
            listOf("beginner", "noob", "intermediate", "advanced", "elite"),
            Level.entries.map { it.apiName },
        )
        assertEquals(listOf("subjunior", "junior", "open", "masters"), AgeGroup.entries.map { it.apiName })
        assertEquals(listOf("world", "national", "near"), Place.entries.map { it.apiName })
        assertEquals(listOf("kg", "hitpoints"), RankingOrder.entries.map { it.apiName })
        assertEquals(
            listOf("inappropriate_content", "spam", "offensive_language", "other"),
            ReportReason.entries.map { it.apiName },
        )
    }

    @Test
    fun `un valor desconocido, vacío o nulo da null`() {
        assertNull(Sport.fromApi("streethit"))
        assertNull(ExerciseId.fromApi("pullup"))
        assertNull(MeasureSystem.fromApi("si"))
        assertNull(WeightUnit.fromApi("stone"))
        assertNull(Level.fromApi("legend"))
        assertNull(AgeGroup.fromApi("veteran"))
        assertNull(Place.fromApi("circle"))
        assertNull(RankingOrder.fromApi("reps"))
        assertNull(ReportReason.fromApi("abuse"))
        assertNull(Level.fromApi(""))
        assertNull(Level.fromApi("  "))
        assertNull(Level.fromApi(null))
    }

    @Test
    fun `un tipo de carga desconocido se conserva con su nombre`() {
        assertEquals(LoadType.Other("bodyweight"), LoadType.fromApi("bodyweight"))
        assertEquals("ballast", LoadType.fromApi(" ballast ").apiName)
    }

    @Test
    fun `no distingue mayúsculas ni espacios alrededor`() {
        assertEquals(Sport.Powerlifting, Sport.fromApi("Powerlifting"))
        assertEquals(ExerciseId.SumoDeadlift, ExerciseId.fromApi("SUMODEADLIFT"))
        assertEquals(ExerciseId.CleanAndJerk, ExerciseId.fromApi("cleanandjerk"))
        assertEquals(ExerciseId.Official, ExerciseId.fromApi("OFFICIAL"))
        assertEquals(MeasureSystem.Imperial, MeasureSystem.fromApi("IMPERIAL"))
        assertEquals(WeightUnit.Lbs, WeightUnit.fromApi("LBS"))
        assertEquals(Level.Elite, Level.fromApi(" Elite "))
        assertEquals(RankingOrder.HitPoints, RankingOrder.fromApi("HitPoints"))
        assertEquals(ReportReason.OffensiveLanguage, ReportReason.fromApi("OFFENSIVE_LANGUAGE"))
        assertEquals(LoadType.Plates, LoadType.fromApi("PLATES"))
    }

    @Test
    fun `ejercicios por deporte, sin official`() {
        assertEquals(
            listOf(ExerciseId.Squat, ExerciseId.BenchPress, ExerciseId.Deadlift, ExerciseId.SumoDeadlift),
            ExerciseId.forSport(Sport.Powerlifting),
        )
        assertEquals(
            listOf(ExerciseId.Snatch, ExerciseId.Clean, ExerciseId.CleanAndJerk),
            ExerciseId.forSport(Sport.Crossfit),
        )
    }
}
