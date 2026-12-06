package com.hitbosss.data.mapper

import com.hitbosss.core.di.NetworkModule
import com.hitbosss.data.remote.dto.v2.HitDetailDto
import com.hitbosss.data.remote.dto.v2.ReportResponseDto
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.Gender
import com.hitbosss.domain.model.HitDetail
import com.hitbosss.domain.model.HitStatus
import com.hitbosss.domain.model.HitUser
import com.hitbosss.domain.model.Level
import com.hitbosss.domain.model.LoadPart
import com.hitbosss.domain.model.LoadType
import com.hitbosss.domain.model.OwnerBest
import com.hitbosss.domain.model.Segments
import com.hitbosss.domain.model.Sport
import com.hitbosss.domain.model.UserRef
import com.hitbosss.domain.model.Weight
import com.hitbosss.domain.model.WeightUnit
import com.hitbosss.domain.model.weighIn
import com.hitbosss.testing.OpenApiFixtures
import kotlinx.serialization.SerializationException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** `getHit` y `reportHit`: DTOs + mapper contra los ejemplos del OpenAPI, con el `Json` de la app. */
class HitContractTest {

    private val json = NetworkModule.provideJson()

    private fun hit(name: String) = hitJson(OpenApiFixtures.read(name))

    private fun hitJson(body: String) = json.decodeFromString<HitDetailDto>(body).toDomain()

    private val kg = WeightUnit.Kg

    private val laser = HitUser(
        UserRef(
            id = "p3Lq8XvN2kRt7WmZc4Yb9Hs1Df6A",
            username = "laser",
            profilePic = "https://hitbosss-media.s3.eu-south-2.amazonaws.com/users/p3Lq8XvN2kRt7WmZc4Yb9Hs1Df6A/photos/profilePic.jpg?v=1699000000",
            countryCode = "ES",
        ),
        hitsCount = 4,
        gender = Gender.Male,
    )

    @Test
    fun `HIT publicado con desglose, segmentos y niveles`() {
        assertEquals(
            HitDetail(
                hitId = 812,
                status = HitStatus.Published,
                user = laser,
                sport = Sport.Powerlifting,
                exercise = ExerciseId.Squat,
                position = 16,
                previousPosition = 21,
                improvement = Weight(7.5, kg),
                total = Weight(152.5, kg),
                load = listOf(LoadPart(LoadType.Bar, Weight(20.0, kg)), LoadPart(LoadType.Plates, Weight(132.5, kg))),
                hitPoints = 101.37,
                levelWeight = Level.Advanced,
                levelHitPoints = Level.Advanced,
                videoUrl = "https://hitbosss-media.s3.eu-south-2.amazonaws.com/users/p3Lq8XvN2kRt7WmZc4Yb9Hs1Df6A/videos/3b6f0c2e-8d41-4a7b-9f15-2c9e7d4a6b10.mp4",
                segments = Segments(2.0, 8.0, 11.0),
                performedAt = 1_700_000_000,
                publishedAt = 1_700_000_400,
                isOwn = true,
                isHidden = false,
                ownerBests = LASER_BESTS,
                improvementHitPoints = 4.65,
            ),
            hit("getHit.200.published.json"),
        )
    }

    /** F6.19: `improvementHitPoints` tal cual (puede ser ≤ 0) y `null` si no viene (HITs de antes de la `0014`). */
    @Test
    fun `improvementHitPoints tal cual, negativo y sin la clave`() {
        val body = OpenApiFixtures.read("getHit.200.published.json")
        fun with(value: String) = hitJson(body.replace("\"improvementHitPoints\": 4.65", value)).improvementHitPoints
        assertEquals(4.65, hit("getHit.200.published.json").improvementHitPoints)
        assertEquals(-1.2, with("\"improvementHitPoints\": -1.2"))
        assertNull(with("\"improvementHitPoints\": null"))
        assertNull(with("\"_\": 0"))
    }

    /** F6.27: el género del dueño viene en el `user` del HIT; sin la clave o desconocido, `null` (Ver Hit lo pide al perfil). */
    @Test
    fun `genero del dueño, sin la clave y con un valor desconocido`() {
        val body = OpenApiFixtures.read("getHit.200.published.json")
        val gender = "\"gender\": \"male\","
        check(body.contains(gender))
        fun with(value: String) = hitJson(body.replace(gender, value)).user

        assertEquals(Gender.Male, hit("getHit.200.published.json").user.gender)
        assertEquals(Gender.Female, with("\"gender\": \"female\",").gender)
        // El API de antes de F6.27 no trae la clave: el HIT se lee igual.
        assertEquals(laser.copy(gender = null), with(""))
        assertNull(with("\"gender\": \"other\",").gender)
        assertNull(with("\"gender\": null,").gender)
    }

    @Test
    fun `HIT pendiente propio con los nulos del servidor`() {
        val pending = hit("getHit.200.pending.json")

        assertEquals(HitStatus.Pending, pending.status)
        assertEquals(ExerciseId.BenchPress, pending.exercise)
        assertNull(pending.position)
        assertNull(pending.improvement)
        assertNull(pending.improvementHitPoints)
        assertNull(pending.hitPoints)
        assertNull(pending.levelWeight)
        assertNull(pending.levelHitPoints)
        assertNull(pending.videoUrl)
        assertNull(pending.publishedAt)
        assertEquals(Weight(107.5, kg), pending.total)
        assertEquals(Weight(87.5, kg), pending.loadOf(LoadType.Plates))
        assertEquals(Segments(1.5, 6.0, 9.5), pending.segments)
        // El pendiente no cuenta: no está en los que cuentan de su dueño.
        assertEquals(LASER_BESTS, pending.ownerBests)
    }

    @Test
    fun `ownerBests en el orden del servidor, vacio y sin lo que la app no sabe pintar`() {
        val published = OpenApiFixtures.read("getHit.200.published.json")
        val bests = Regex(""""ownerBests": \[[\s\S]*\]""").find(published)!!.value

        assertEquals(emptyList<OwnerBest>(), hitJson(published.replace(bests, """"ownerBests": []""")).ownerBests)
        // Sin la clave (un API anterior): sin carrusel.
        assertEquals(emptyList<OwnerBest>(), hitJson(published.replace(",\n  $bests", "")).ownerBests)
        val unknown = hitJson(
            published.replace(
                bests,
                """"ownerBests": [{"sport": "streethit", "exercise": "pullup", "hitId": 900},
                   {"sport": "crossfit", "exercise": "clean", "hitId": 901},
                   {"sport": "powerlifting", "exercise": "official", "hitId": 902},
                   {"sport": "powerlifting", "exercise": "squat", "hitId": 812}]""",
            ),
        )
        assertEquals(
            listOf(OwnerBest(Sport.Crossfit, ExerciseId.Clean, 901), OwnerBest(Sport.Powerlifting, ExerciseId.Squat, 812)),
            unknown.ownerBests,
        )
    }

    @Test
    fun `las respuestas de editar, completar y repetir la subida traen ownerBests`() {
        listOf("editHit.200.json", "completeHit.200.published.json").forEach { name ->
            assertEquals(name, LASER_BESTS, hit(name).ownerBests)
        }
    }

    @Test
    fun `HIT antiguo con segmentos 0 s s o 0 0 0 y desglose por defecto`() {
        val published = OpenApiFixtures.read("getHit.200.published.json")
        val withSecond = hitJson(published.replace(SEGMENTS, """"segments": {"weighInStart": 0, "weighInEnd": 7, "liftStart": 7}"""))
        val unknown = hitJson(published.replace(SEGMENTS, """"segments": {"weighInStart": 0, "weighInEnd": 0, "liftStart": 0}"""))

        assertEquals(7.0, withSecond.segments.liftStart, 0.0)
        assertEquals(0.0..7.0, withSecond.segments.weighIn)
        assertEquals(0.0, unknown.segments.liftStart, 0.0)
        assertNull(unknown.segments.weighIn)
    }

    @Test
    fun `una entrada del desglose que no viene vale 0 y un tipo nuevo se conserva`() {
        val onlyPlates = hitJson(
            OpenApiFixtures.read("getHit.200.published.json")
                .replace(""""type": "bar"""", """"type": "bodyweight""""),
        )

        assertEquals(Weight(0.0, kg), onlyPlates.loadOf(LoadType.Bar))
        assertEquals(LoadType.Other("bodyweight"), onlyPlates.load.first().type)
    }

    @Test
    fun `nivel desconocido es null y un ejercicio desconocido no se puede pintar`() {
        val published = OpenApiFixtures.read("getHit.200.published.json")

        assertNull(hitJson(published.replace(""""levelWeight": "advanced"""", """"levelWeight": "legend"""")).levelWeight)
        val unknownExercise = runCatching {
            hitJson(published.replace(""""exercise": "squat"""", """"exercise": "pullup""""))
        }.exceptionOrNull()
        assertEquals(SerializationException::class, unknownExercise!!::class)
    }

    @Test
    fun `respuesta de la denuncia`() {
        assertEquals(1543, json.decodeFromString<ReportResponseDto>(OpenApiFixtures.read("reportHit.201.json")).reportId)
    }

    private companion object {
        val LASER_BESTS = listOf(
            OwnerBest(Sport.Powerlifting, ExerciseId.Squat, 812),
            OwnerBest(Sport.Powerlifting, ExerciseId.BenchPress, 805),
            OwnerBest(Sport.Powerlifting, ExerciseId.Deadlift, 808),
        )

        /** Los segmentos del ejemplo publicado, tal como los escribe el generador de ejemplos. */
        val SEGMENTS = Regex(""""segments": \{[^}]*\}""").let { regex ->
            regex.find(OpenApiFixtures.read("getHit.200.published.json"))!!.value
        }
    }
}
