package com.hitbosss.data.mapper

import com.hitbosss.core.di.NetworkModule
import com.hitbosss.core.network.parseApiError
import com.hitbosss.data.remote.dto.v2.RankingResponseDto
import com.hitbosss.data.remote.dto.v2.RankingSummaryDto
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.Level
import com.hitbosss.domain.model.OfficialHit
import com.hitbosss.domain.model.RankingRow
import com.hitbosss.domain.model.RankingSummaryItem
import com.hitbosss.domain.model.UserRef
import com.hitbosss.domain.model.Weight
import com.hitbosss.domain.model.WeightUnit
import com.hitbosss.testing.OpenApiFixtures
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** `getRanking` y `getRankingSummary`: DTOs + mappers contra los ejemplos del OpenAPI, con el `Json` de la app. */
class RankingContractTest {

    private val json = NetworkModule.provideJson()

    private fun ranking(name: String) = json.decodeFromString<RankingResponseDto>(OpenApiFixtures.read(name)).toDomain()

    private fun rankingJson(body: String) = json.decodeFromString<RankingResponseDto>(body).toDomain()

    private val kg = WeightUnit.Kg

    private val laser = UserRef(
        id = "p3Lq8XvN2kRt7WmZc4Yb9Hs1Df6A",
        username = "laser",
        profilePic = "https://hitbosss-media.s3.eu-south-2.amazonaws.com/users/p3Lq8XvN2kRt7WmZc4Yb9Hs1Df6A/photos/profilePic.jpg?v=1699000000",
        countryCode = "ES",
    )

    @Test
    fun `ranking de un ejercicio con filas, total y me`() {
        val page = ranking("getRanking.200.squat.json")

        assertEquals(37, page.rows.total)
        assertEquals(0, page.rows.offset)
        assertEquals(50, page.rows.limit)
        assertEquals(listOf(1, 2, 3), page.rows.items.map { it.position })
        assertEquals(
            RankingRow(
                position = 1,
                user = UserRef(
                    "Hn7Ts2Wq9Lk4Xc8Vb1Mz6Pr3Jd5F",
                    "barbender",
                    "https://hitbosss-media.s3.eu-south-2.amazonaws.com/users/Hn7Ts2Wq9Lk4Xc8Vb1Mz6Pr3Jd5F/photos/profilePic.jpg?v=1695000000",
                    "ES",
                ),
                total = Weight(230.0, kg),
                hitPoints = 137.67,
                levelWeight = Level.Elite,
                levelHitPoints = Level.Elite,
                hitId = 731,
                hits = emptyList(),
            ),
            page.rows.items[0],
        )
        // Sin foto y sin país: nulos, la fila se queda.
        assertEquals(UserRef("Zr5Yk1Nq8Ws3Fd7Gh2Lm9Xc4Bv6T", "chalkdust", null, "PT"), page.rows.items[1].user)
        assertEquals(UserRef("Qd4Mx9Lr2Tc7Vn1Kb8Sh3Wf6Yj5P", "platecrusher", null, null), page.rows.items[2].user)
        assertEquals(Weight(222.5, kg), page.rows.items[1].total)
        assertEquals(listOf(731, 768, 702), page.rows.items.map { it.hitId })
        assertEquals(
            RankingRow(16, laser, Weight(152.5, kg), 101.37, Level.Advanced, Level.Advanced, hitId = 812, hits = emptyList()),
            page.me,
        )
    }

    @Test
    fun `official trae hits en vez de hitId`() {
        val page = ranking("getRanking.200.official.json")

        assertEquals(12, page.rows.total)
        assertTrue(page.rows.items.all { it.hitId == null })
        assertEquals(
            listOf(
                OfficialHit(ExerciseId.Squat, 731),
                OfficialHit(ExerciseId.BenchPress, 733),
                OfficialHit(ExerciseId.Deadlift, 735),
            ),
            page.rows.items[0].hits,
        )
        assertEquals(Weight(640.0, kg), page.rows.items[0].total)
        assertEquals(383.08, page.rows.items[0].hitPoints, 0.0)
        // El sumatorio de chalkdust cuenta el peso muerto sumo.
        assertEquals(
            listOf(ExerciseId.Squat, ExerciseId.BenchPress, ExerciseId.SumoDeadlift),
            page.rows.items[2].hits.map { it.exercise },
        )
        assertEquals(listOf(768, 770, 772), page.rows.items[2].hits.map { it.hitId })
        val me = page.me!!
        assertEquals(7, me.position)
        assertEquals(laser, me.user)
        assertEquals(Weight(447.5, kg), me.total)
        assertNull(me.hitId)
        assertEquals(listOf(812, 805, 808), me.hits.map { it.hitId })
    }

    @Test
    fun `cada ejemplo 200 del ranking se lee entero`() {
        val names = OpenApiFixtures.names().filter { it.startsWith("getRanking.200.") }
        assertEquals(listOf("getRanking.200.official.json", "getRanking.200.squat.json"), names)
        for (name in names) {
            val raw = json.decodeFromString<RankingResponseDto>(OpenApiFixtures.read(name))
            val page = raw.toDomain()
            assertEquals(name, raw.items.size, page.rows.items.size)
            assertNotNull(name, page.me)
        }
    }

    @Test
    fun `summary da un total por ejercicio con official al final`() {
        val summary = json.decodeFromString<RankingSummaryDto>(OpenApiFixtures.read("getRankingSummary.200.json")).toDomain()

        assertEquals(
            listOf(
                RankingSummaryItem(ExerciseId.Squat, 37),
                RankingSummaryItem(ExerciseId.BenchPress, 41),
                RankingSummaryItem(ExerciseId.Deadlift, 29),
                RankingSummaryItem(ExerciseId.SumoDeadlift, 8),
                RankingSummaryItem(ExerciseId.Official, 12),
            ),
            summary,
        )
    }

    @Test
    fun `los errores de las dos operaciones se leen con su errorCode`() {
        val names = OpenApiFixtures.names().filter {
            (it.startsWith("getRanking.") || it.startsWith("getRankingSummary.")) && !it.contains(".200")
        }
        // Con los 503 MAINTENANCE de F6.16.
        assertEquals(15, names.size)
        for (name in names) {
            val (status, errorCode) = name.removeSuffix(".json").split('.').let { it[1].toInt() to it[2] }
            val error = parseApiError(status, OpenApiFixtures.read(name))
            assertEquals(name, errorCode, error.errorCode)
            assertNotNull(name, error.code)
        }
        val filter = parseApiError(400, OpenApiFixtures.read("getRanking.400.RANK_FILTER_INVALID.json"))
        assertEquals(3023, filter.code)
        assertEquals("order", filter.details?.param)
        assertEquals(3024, parseApiError(409, OpenApiFixtures.read("getRanking.409.RANK_NEAR_NO_LOCATION.json")).code)
    }

    @Test
    fun `me nulo cuando no compites con esos filtros`() {
        val page = rankingJson("""{"items":[],"total":0,"offset":0,"limit":50,"me":null}""")

        assertTrue(page.rows.items.isEmpty())
        assertEquals(0, page.rows.total)
        assertNull(page.me)
    }

    @Test
    fun `un nivel desconocido deja la fila sin nivel y un hits nulo queda vacío`() {
        val page = rankingJson(
            """{"items":[${row(position = 1, levels = "\"legend\"", extra = ""","hits":null""")}],
               "total":1,"offset":0,"limit":50}""",
        )

        val row = page.rows.items.single()
        assertNull(row.levelWeight)
        assertNull(row.levelHitPoints)
        assertTrue(row.hits.isEmpty())
        assertNull(page.me)
    }

    @Test
    fun `las filas que no se pueden pintar se descartan sin tocar total ni puestos`() {
        val page = rankingJson(
            """{"items":[
                 ${row(position = 1)},
                 ${row(position = 2, unit = "stone")},
                 ${row(position = null)},
                 ${row(position = 4, hitPoints = "null")},
                 ${row(position = 5, user = "null")},
                 ${row(position = 6)}
               ],"total":6,"offset":0,"limit":50,"me":${row(position = 0)}}""",
        )

        assertEquals(listOf(1, 6), page.rows.items.map { it.position })
        assertEquals(6, page.rows.total)
        assertNull(page.me)
    }

    @Test
    fun `un HIT de official con un ejercicio desconocido se descarta y la fila se queda`() {
        val page = rankingJson(
            """{"items":[${row(position = 1, extra = ""","hits":[
                 {"exercise":"squat","hitId":1},{"exercise":"pullup","hitId":2},{"exercise":"official","hitId":3},
                 {"exercise":"benchpress"},{"exercise":"DEADLIFT","hitId":5}]""")}],
               "total":1,"offset":0,"limit":50}""",
        )

        assertEquals(
            listOf(OfficialHit(ExerciseId.Squat, 1), OfficialHit(ExerciseId.Deadlift, 5)),
            page.rows.items.single().hits,
        )
    }

    @Test
    fun `summary descarta los ejercicios que no conoce`() {
        val summary = json.decodeFromString<RankingSummaryDto>(
            """{"items":[{"exercise":"squat","total":3},{"exercise":"pullup","total":9},{"exercise":"clean"},
                {"exercise":"official","total":1}]}""",
        ).toDomain()

        assertEquals(listOf(RankingSummaryItem(ExerciseId.Squat, 3), RankingSummaryItem(ExerciseId.Official, 1)), summary)
    }

    /** Una fila del ranking en JSON con lo que cambia cada caso. */
    private fun row(
        position: Int?,
        unit: String = "kg",
        hitPoints: String = "70.5",
        levels: String = "\"advanced\"",
        user: String = """{"id":"u$position","username":"user_$position","profilePic":null,"countryCode":null}""",
        extra: String = ""","hitId":${position ?: 0}""",
    ) = """{"position":${position ?: "null"},"user":$user,"total":{"value":100,"unit":"$unit"},
           "hitPoints":$hitPoints,"levelWeight":$levels,"levelHitPoints":$levels$extra}"""
}
