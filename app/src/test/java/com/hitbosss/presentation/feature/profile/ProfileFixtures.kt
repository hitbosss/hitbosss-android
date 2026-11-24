package com.hitbosss.presentation.feature.profile

import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.Gender
import com.hitbosss.domain.model.Height
import com.hitbosss.domain.model.HeightUnit
import com.hitbosss.domain.model.ProfileStats
import com.hitbosss.domain.model.SocialNetwork
import com.hitbosss.domain.model.Sport
import com.hitbosss.domain.model.UserBest
import com.hitbosss.domain.model.UserRef
import com.hitbosss.domain.model.UserSummary
import com.hitbosss.domain.model.Weight
import com.hitbosss.domain.model.WeightUnit

/**
 * La ficha del Figma (Perfil/Flujo 01, «marcos_vidal», nombre inventado del Figma) sin StreetHIT (B3): las marcas y
 * puestos de la tabla «Mejores marcas», 92,4 kg, 1,83 m, 27 años, España, hombre, Instagram y TikTok.
 */
internal object ProfileFixtures {

    fun best(exercise: ExerciseId, kg: Double, hp: Double?, position: Int?, unit: WeightUnit = WeightUnit.Kg) = UserBest(
        sport = checkNotNull(exercise.sport),
        exercise = exercise,
        hitId = exercise.ordinal + 100,
        total = Weight(kg, unit),
        hitPoints = hp,
        position = position,
        levelWeight = null,
        levelHitPoints = null,
    )

    val bests = listOf(
        best(ExerciseId.Squat, 215.0, 1740.0, 9),
        best(ExerciseId.BenchPress, 147.5, 1310.0, 9),
        best(ExerciseId.Deadlift, 262.5, 1980.0, 2),
        best(ExerciseId.SumoDeadlift, 250.0, 1760.0, 5),
        best(ExerciseId.Snatch, 92.5, 780.0, 48),
        best(ExerciseId.Clean, 120.0, 880.0, 37),
        best(ExerciseId.CleanAndJerk, 115.0, 940.0, 41),
    )

    val socials = listOf(
        SocialNetwork("instagram", "https://instagram.com/marcos_vidal", "marcos_vidal"),
        SocialNetwork("tiktok", "https://tiktok.com/@marcos_vidal", "marcos_vidal"),
    )

    fun user(
        bests: List<UserBest> = ProfileFixtures.bests,
        isOwn: Boolean = true,
        id: String = "uid-marcos",
    ) = UserSummary(
        ref = UserRef(id, "marcos_vidal", profilePic = null, countryCode = "ES"),
        gender = Gender.Male,
        weight = Weight(92.4, WeightUnit.Kg),
        age = 27,
        bests = bests,
        isOwn = isOwn,
        height = Height(183, HeightUnit.Cm),
        socialNetworks = socials,
    )

    /** RK de disciplina del Figma: PowerHIT #3, CrossHIT #31. */
    val positions = mapOf(Sport.Powerlifting to 3, Sport.Crossfit to 31)

    fun data(user: UserSummary = user(), positions: Map<Sport, Int?> = ProfileFixtures.positions) =
        ProfileData(user, ProfileStats.totals(user.bests, WeightUnit.Kg), positions)
}
