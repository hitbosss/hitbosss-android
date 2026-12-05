package com.hitbosss.data.mapper

import com.hitbosss.core.di.NetworkModule
import com.hitbosss.data.remote.dto.v2.LastLoadResponseDto
import com.hitbosss.data.remote.dto.v2.UserProfileDto
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.Gender
import com.hitbosss.domain.model.Height
import com.hitbosss.domain.model.HeightUnit
import com.hitbosss.domain.model.Level
import com.hitbosss.domain.model.LoadPart
import com.hitbosss.domain.model.LoadType
import com.hitbosss.domain.model.SocialNetwork
import com.hitbosss.domain.model.Sport
import com.hitbosss.domain.model.UserBest
import com.hitbosss.domain.model.UserRef
import com.hitbosss.domain.model.UserSummary
import com.hitbosss.domain.model.Weight
import com.hitbosss.domain.model.WeightUnit
import com.hitbosss.testing.OpenApiFixtures
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * `getUser`, `getUserByUsername` y `getLastLoad`: DTOs + mapper contra los ejemplos del OpenAPI, con el `Json` de la app.
 */
class UserV2ContractTest {

    private val json = NetworkModule.provideJson()

    private fun user(body: String) = json.decodeFromString<UserProfileDto>(body).toDomain()

    private fun lastLoad(body: String) = json.decodeFromString<LastLoadResponseDto>(body).toDomain()

    private val kg = WeightUnit.Kg

    @Test
    fun `perfil de laser con peso corporal y sus tres records`() {
        assertEquals(
            UserSummary(
                ref = UserRef(
                    id = "p3Lq8XvN2kRt7WmZc4Yb9Hs1Df6A",
                    username = "laser",
                    profilePic = "https://hitbosss-media.s3.eu-south-2.amazonaws.com/users/p3Lq8XvN2kRt7WmZc4Yb9Hs1Df6A/photos/profilePic.jpg?v=1699000000",
                    countryCode = "ES",
                ),
                gender = Gender.Male,
                weight = Weight(82.3, kg),
                age = 27,
                bests = listOf(
                    UserBest(Sport.Powerlifting, ExerciseId.Squat, 812, Weight(152.5, kg), 101.37, 16, Level.Advanced, Level.Advanced),
                    UserBest(Sport.Powerlifting, ExerciseId.BenchPress, 805, Weight(105.0, kg), 70.04, 22, Level.Intermediate, Level.Intermediate),
                    UserBest(Sport.Powerlifting, ExerciseId.Deadlift, 808, Weight(190.0, kg), 126.73, 9, Level.Elite, Level.Elite),
                ),
                isOwn = false,
                height = Height(180, HeightUnit.Cm),
                socialNetworks = listOf(SocialNetwork(name = "instagram", url = "https://www.instagram.com/laser", username = "laser")),
                // Total completo de PowerHIT (squat, benchpress, deadlift); CrossHIT no viene (F15.45).
                officialPositions = mapOf(Sport.Powerlifting to 12),
                // Todos sus HITs publicados (F15.58), no solo los tres que cuentan (447,5).
                totalLifted = Weight(2740.0, kg),
            ),
            user(OpenApiFixtures.read("getUser.200.laser.json")),
        )
        assertEquals(
            user(OpenApiFixtures.read("getUser.200.laser.json")),
            user(OpenApiFixtures.read("getUserByUsername.200.laser.json")),
        )
    }

    @Test
    fun `officialPositions con los dos deportes, vacio, sin la clave y con un deporte que la app no conoce`() {
        val base = OpenApiFixtures.read("getUser.200.laser.json")
        val positions = Regex(""""officialPositions": \[[^\]]*\]""")
        check(positions.containsMatchIn(base))

        val both = base.replace(
            positions,
            "\"officialPositions\": [{\"sport\": \"powerlifting\", \"position\": 12}, {\"sport\": \"crossfit\", \"position\": 4}]",
        )
        assertEquals(mapOf(Sport.Powerlifting to 12, Sport.Crossfit to 4), user(both).officialPositions)

        assertEquals(emptyMap<Sport, Int>(), user(base.replace(positions, "\"officialPositions\": []")).officialPositions)

        // El API de antes de F6.20 (PRE hoy) no trae la clave: la ficha se lee igual, sin RK de disciplina.
        val withoutKey = base.replace(Regex(",\\s*${positions.pattern}"), "")
        check(!withoutKey.contains("officialPositions"))
        val legacy = user(withoutKey)
        assertEquals(emptyMap<Sport, Int>(), legacy.officialPositions)
        assertEquals(user(base).copy(officialPositions = emptyMap()), legacy)

        val odd = base.replace(
            positions,
            "\"officialPositions\": [{\"sport\": \"streetlifting\", \"position\": 2}, {\"sport\": \"crossfit\", \"position\": 0}]",
        )
        assertEquals(emptyMap<Sport, Int>(), user(odd).officialPositions)
    }

    @Test
    fun `totalLifted a cero, en libras, sin la clave y con una unidad que la app no conoce`() {
        val base = OpenApiFixtures.read("getUser.200.laser.json")
        val total = Regex(""""totalLifted": \{[^}]*\}""")
        check(total.containsMatchIn(base))

        // Sin HITs llega a 0, nunca null.
        assertEquals(Weight(0.0, kg), user(base.replace(total, "\"totalLifted\": {\"value\": 0, \"unit\": \"kg\"}")).totalLifted)
        assertEquals(
            Weight(6040.6, WeightUnit.Lbs),
            user(base.replace(total, "\"totalLifted\": {\"value\": 6040.6, \"unit\": \"lbs\"}")).totalLifted,
        )

        // El API de antes de F6.25 (PRE hoy) no trae la clave: el perfil se lee igual y la app suma los bests.
        val withoutKey = base.replace(Regex("${total.pattern},\\s*"), "")
        check(!withoutKey.contains("totalLifted"))
        val legacy = user(withoutKey)
        assertNull(legacy.totalLifted)
        assertEquals(user(base).copy(totalLifted = null), legacy)

        assertNull(user(base.replace(total, "\"totalLifted\": {\"value\": 12, \"unit\": \"stone\"}")).totalLifted)
    }

    @Test
    fun `sin peso, sin records y con un record de un ejercicio que la app no conoce`() {
        val body = OpenApiFixtures.read("getUser.200.laser.json")
            .replace(Regex("\"weight\": \\{[^}]*\\}"), "\"weight\": null")
            .replace("\"exercise\": \"benchpress\"", "\"exercise\": \"pullUp\"")
        val withoutWeight = user(body)
        assertNull(withoutWeight.weight)
        assertEquals(listOf(ExerciseId.Squat, ExerciseId.Deadlift), withoutWeight.bests.map { it.exercise })
        assertNull(withoutWeight.bestIn(ExerciseId.BenchPress))

        val minimal = user("""{"id":"u1","username":"marcos","profilePic":null,"countryCode":null,"gender":"female","weight":null,"height":null,"age":null,"socialNetworks":[],"bests":[],"isOwn":true}""")
        assertEquals(UserSummary(UserRef("u1", "marcos", null, null), Gender.Female, null, null, emptyList(), isOwn = true), minimal)
    }

    @Test
    fun `last-load con desglose y sin HITs`() {
        assertEquals(
            listOf(LoadPart(LoadType.Bar, Weight(20.0, kg)), LoadPart(LoadType.Plates, Weight(132.5, kg))),
            lastLoad(OpenApiFixtures.read("getLastLoad.200.lastLoad.json")),
        )
        assertNull(lastLoad(OpenApiFixtures.read("getLastLoad.200.noHits.json")))
    }
}
