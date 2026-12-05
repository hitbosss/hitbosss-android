package com.hitbosss.presentation.feature.profile

import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.ExerciseProgress
import com.hitbosss.domain.model.Gender
import com.hitbosss.domain.model.Height
import com.hitbosss.domain.model.HeightUnit
import com.hitbosss.domain.model.HitRankStatus
import com.hitbosss.domain.model.HitSummary
import com.hitbosss.domain.model.ProgressPoint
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

    /** Ajustes 04.8 «Perfil con 4 redes»: las del Figma más Facebook y YouTube. */
    val fourSocials = socials + listOf(
        SocialNetwork("facebook", "https://facebook.com/marcos_vidal", "marcos_vidal"),
        SocialNetwork("youtube", "https://youtube.com/marcos_vidal", "marcos_vidal"),
    )

    fun user(
        bests: List<UserBest> = ProfileFixtures.bests,
        isOwn: Boolean = true,
        id: String = "uid-marcos",
        officialPositions: Map<Sport, Int> = positions,
        totalLifted: Weight? = null,
    ) = UserSummary(
        ref = UserRef(id, "marcos_vidal", profilePic = null, countryCode = "ES"),
        gender = Gender.Male,
        weight = Weight(92.4, WeightUnit.Kg),
        age = 27,
        bests = bests,
        isOwn = isOwn,
        height = Height(183, HeightUnit.Cm),
        socialNetworks = socials,
        officialPositions = officialPositions,
        totalLifted = totalLifted,
    )

    /** RK de disciplina del Figma (`officialPositions`): PowerHIT #3, CrossHIT #31. */
    val positions = mapOf(Sport.Powerlifting to 3, Sport.Crossfit to 31)

    fun data(user: UserSummary = user()) = ProfileData(user, ProfileStats.totals(user.bests, WeightUnit.Kg, user.totalLifted))

    fun hit(
        id: Int,
        exercise: ExerciseId,
        kg: Double,
        performedAt: Long,
        status: HitRankStatus = HitRankStatus.Ranked,
        hidden: Boolean = false,
        videoUrl: String? = null,
    ) = HitSummary(
        hitId = id,
        sport = checkNotNull(exercise.sport),
        exercise = exercise,
        total = Weight(kg, WeightUnit.Kg),
        hitPoints = null,
        videoUrl = videoUrl,
        performedAt = performedAt,
        publishedAt = performedAt + 3600,
        status = if (hidden) HitRankStatus.Beaten else status,
        position = if (status == HitRankStatus.Ranked && !hidden) 9 else null,
        isHidden = hidden,
    )

    /** «En ranking» del Figma (PRF-01.3) sin StreetHIT: seis marcas con sus fechas (28 jul 2026…). */
    fun rankedHits(videoUrl: String? = null) = listOf(
        hit(1, ExerciseId.Squat, 215.0, 1_785_240_000, videoUrl = videoUrl),
        hit(2, ExerciseId.BenchPress, 147.5, 1_785_844_800, videoUrl = videoUrl),
        hit(3, ExerciseId.Deadlift, 262.5, 1_786_536_000, videoUrl = videoUrl),
        hit(4, ExerciseId.SumoDeadlift, 250.0, 1_785_412_800, videoUrl = videoUrl),
        hit(5, ExerciseId.Snatch, 92.5, 1_782_129_600, videoUrl = videoUrl),
        hit(6, ExerciseId.Clean, 120.0, 1_783_252_800, videoUrl = videoUrl),
    )

    /** «Superados» del Figma: 205, 140 y 250 kg (02 jun, 18 may y 11 may 2026). */
    fun beatenHits(videoUrl: String? = null) = listOf(
        hit(11, ExerciseId.Squat, 205.0, 1_780_401_600, HitRankStatus.Beaten, videoUrl = videoUrl),
        hit(12, ExerciseId.BenchPress, 140.0, 1_779_105_600, HitRankStatus.Beaten, videoUrl = videoUrl),
        hit(13, ExerciseId.Deadlift, 250.0, 1_778_500_800, HitRankStatus.Beaten, videoUrl = videoUrl),
    )

    fun progress(exercise: ExerciseId, first: Double, current: Double, goal: Double? = null, unit: WeightUnit = WeightUnit.Kg) =
        ExerciseProgress(
            exercise = exercise,
            sport = checkNotNull(exercise.sport),
            first = ProgressPoint(Weight(first, unit), 1_760_000_000),
            current = ProgressPoint(Weight(current, unit), 1_785_000_000),
            goal = goal?.let { Weight(it, unit) },
        )

    /** «Mi progreso» del Figma (02.2) sin StreetHIT: objetivo cumplido en Press banca, sin objetivo en Sumo y Clean. */
    val progressItems = listOf(
        progress(ExerciseId.Squat, 150.0, 227.5, goal = 260.0),
        progress(ExerciseId.BenchPress, 115.0, 140.0, goal = 130.0),
        progress(ExerciseId.Deadlift, 195.0, 270.0, goal = 290.0),
        progress(ExerciseId.SumoDeadlift, 185.0, 242.5),
        progress(ExerciseId.Snatch, 72.5, 100.0, goal = 120.0),
        progress(ExerciseId.Clean, 100.0, 132.5),
        progress(ExerciseId.CleanAndJerk, 95.0, 115.0, goal = 130.0),
    )

    /** El mismo progreso sin ningún objetivo (columna Objetivo con «-» en todas las tarjetas). */
    val progressItemsWithoutGoals = progressItems.map { it.copy(goal = null) }
}
