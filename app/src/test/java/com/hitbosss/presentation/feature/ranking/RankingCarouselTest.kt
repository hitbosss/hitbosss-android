package com.hitbosss.presentation.feature.ranking

import com.hitbosss.R
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.Sport
import org.junit.Assert.assertEquals
import org.junit.Test

/** Fotos del hero (ranking «Hero · Los 12 ejercicios»: cada Hero lleva su foto; sin StreetHIT, B3). */
class RankingCarouselTest {

    @Test
    fun everyPageHasItsOwnPhoto() {
        val photos = RankingCarousel.pages.map { it.heroPhoto() }
        assertEquals(RankingCarousel.pages.size, photos.toSet().size)
    }

    @Test
    fun eachSportTotalUsesItsDisciplinePhoto() {
        assertEquals(R.drawable.im_hero_powerhit, RankingExercise(Sport.Powerlifting, ExerciseId.Official).heroPhoto())
        assertEquals(R.drawable.im_hero_crosshit, RankingExercise(Sport.Crossfit, ExerciseId.Official).heroPhoto())
    }
}
