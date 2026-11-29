package com.hitbosss.domain.model

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * «Nueva marca personal» (F15.18): `position != null` y (`improvement > 0` o `improvementHitPoints > 0`). Un primer Hit
 * (sin marca anterior: los dos `null`) no lo es.
 */
class HitDetailTest {

    private fun hit(position: Int? = 9, improvement: Double? = null, improvementHitPoints: Double? = null) = HitDetail(
        hitId = 812,
        status = HitStatus.Published,
        user = HitUser(UserRef("u-1", "marcos_vidal", null, "ES"), hitsCount = 4),
        sport = Sport.Powerlifting,
        exercise = ExerciseId.Squat,
        position = position,
        previousPosition = null,
        improvement = improvement?.let { Weight(it, WeightUnit.Kg) },
        total = Weight(180.0, WeightUnit.Kg),
        load = emptyList(),
        hitPoints = 96.4,
        levelWeight = null,
        levelHitPoints = null,
        videoUrl = null,
        segments = Segments(0.0, 0.0, 0.0),
        performedAt = 1_700_000_000,
        publishedAt = 1_700_000_100,
        isOwn = true,
        isHidden = false,
        improvementHitPoints = improvementHitPoints,
    )

    @Test
    fun `mas peso o mas HitPoints con puesto es marca personal`() {
        assertTrue(hit(improvement = 7.5).isNewPersonalHit)
        assertTrue(hit(improvement = 0.0, improvementHitPoints = 4.65).isNewPersonalHit)
        assertTrue(hit(improvement = -2.5, improvementHitPoints = 0.1).isNewPersonalHit)
        assertTrue(hit(improvement = 7.5, improvementHitPoints = -1.0).isNewPersonalHit)
        // HITs de antes de F6.19: sin HitPoints de mejora, manda el peso.
        assertTrue(hit(improvement = 2.5, improvementHitPoints = null).isNewPersonalHit)
    }

    @Test
    fun `sin mejora, sin marca anterior o sin puesto no lo es`() {
        assertFalse(hit(improvement = 0.0, improvementHitPoints = 0.0).isNewPersonalHit)
        assertFalse(hit(improvement = -2.5, improvementHitPoints = -1.0).isNewPersonalHit)
        assertFalse(hit(improvement = null, improvementHitPoints = null).isNewPersonalHit)
        assertFalse(hit(position = null, improvement = 7.5, improvementHitPoints = 4.65).isNewPersonalHit)
    }
}
