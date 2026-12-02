package com.hitbosss.data.mapper

import com.hitbosss.core.di.NetworkModule
import com.hitbosss.data.remote.dto.v2.HitDetailDto
import com.hitbosss.data.remote.dto.v2.HitSummaryDto
import com.hitbosss.data.remote.dto.v2.PageDto
import com.hitbosss.data.remote.dto.v2.ProgressResponseDto
import com.hitbosss.data.remote.dto.v2.ReportResponseDto
import com.hitbosss.data.remote.dto.v2.UserProfileDto
import com.hitbosss.data.remote.dto.v2.VisibilityResponseDto
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.ExerciseProgress
import com.hitbosss.domain.model.Height
import com.hitbosss.domain.model.HeightUnit
import com.hitbosss.domain.model.HitRankStatus
import com.hitbosss.domain.model.HitStatus
import com.hitbosss.domain.model.HitSummary
import com.hitbosss.domain.model.ProgressPoint
import com.hitbosss.domain.model.Segments
import com.hitbosss.domain.model.Sport
import com.hitbosss.domain.model.Weight
import com.hitbosss.domain.model.WeightUnit
import com.hitbosss.testing.OpenApiFixtures
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Operaciones del Perfil (F6.1) contra los ejemplos del OpenAPI con el `Json` de la app: `listUserHits`,
 * `listHiddenHits`, `getUserProgress`, `reportUser`, `setHitVisibility` y `editHit`. (`getUser` está en
 * [UserV2ContractTest]; `deleteHit` no tiene cuerpo.)
 */
class ProfileContractTest {

    private val json = NetworkModule.provideJson()
    private val kg = WeightUnit.Kg

    private fun hits(body: String) =
        json.decodeFromString<PageDto<HitSummaryDto>>(body).toDomain { it.toDomain() }

    private fun videoOf(path: String) = "https://hitbosss-media.s3.eu-south-2.amazonaws.com/users/p3Lq8XvN2kRt7WmZc4Yb9Hs1Df6A/videos/$path"

    @Test
    fun `altura en pulgadas, sin altura y con una unidad que no se entiende`() {
        val base = OpenApiFixtures.read("getUser.200.laser.json")
        val inches = base.replace(Regex("\"height\": \\{[^}]*\\}"), "\"height\": {\"value\": 70.87, \"unit\": \"in\"}")
        assertEquals(Height(71, HeightUnit.Ft), json.decodeFromString<UserProfileDto>(inches).toDomain().height)
        val none = base.replace(Regex("\"height\": \\{[^}]*\\}"), "\"height\": null")
        assertNull(json.decodeFromString<UserProfileDto>(none).toDomain().height)
        val odd = base.replace(Regex("\"height\": \\{[^}]*\\}"), "\"height\": {\"value\": 6, \"unit\": \"ft\"}")
        assertNull(json.decodeFromString<UserProfileDto>(odd).toDomain().height)
    }

    @Test
    fun `Hits de laser vistos por su duenio, sin los ocultos (F6_19)`() {
        val page = hits(OpenApiFixtures.read("listUserHits.200.ownerView.json"))

        assertEquals(4, page.total)
        assertEquals(0, page.offset)
        assertEquals(50, page.limit)
        assertEquals(listOf(812, 808, 805, 799), page.items.map { it.hitId })
        assertEquals(
            HitSummary(
                hitId = 812,
                sport = Sport.Powerlifting,
                exercise = ExerciseId.Squat,
                total = Weight(152.5, kg),
                hitPoints = 101.37,
                videoUrl = videoOf("3b6f0c2e-8d41-4a7b-9f15-2c9e7d4a6b10.mp4"),
                performedAt = 1_700_000_000,
                publishedAt = 1_700_000_400,
                status = HitRankStatus.Ranked,
                position = 16,
                isHidden = false,
            ),
            page.items.first(),
        )
        val beaten = page.items.last()
        assertEquals(HitRankStatus.Beaten, beaten.status)
        assertNull(beaten.position)
        // Los ocultos ya no vienen en esta lista, tampoco al dueño (están en `GET /v2/hits/hidden`).
        assertTrue(page.items.none { it.isHidden })
        assertEquals(listOf(16, 9, 22, null), page.items.map { it.position })
    }

    @Test
    fun `una fila que la app no sabe pintar se descarta y el total es el del servidor`() {
        val body = OpenApiFixtures.read("listUserHits.200.ownerView.json")
            .replaceFirst("\"exercise\": \"squat\"", "\"exercise\": \"pullUp\"")
            .replaceFirst("\"status\": \"beaten\"", "\"status\": \"archived\"")
            .replaceFirst(Regex("\"videoUrl\": \"[^\"]*deadlift-1699500000.mp4\""), "\"videoUrl\": null")
        val page = hits(body)
        assertEquals(4, page.total)
        assertEquals(listOf(808, 805), page.items.map { it.hitId })
        assertNull(page.items.first().videoUrl)
    }

    @Test
    fun `Hits ocultos`() {
        val page = hits(OpenApiFixtures.read("listHiddenHits.200.json"))
        assertEquals(1, page.total)
        val hit = page.items.single()
        assertEquals(790, hit.hitId)
        assertEquals(ExerciseId.Deadlift, hit.exercise)
        assertEquals(Weight(180.0, kg), hit.total)
        assertEquals(HitRankStatus.Beaten, hit.status)
        assertNull(hit.position)
        assertTrue(hit.isHidden)
    }

    @Test
    fun `progreso con primera y mejor marca por ejercicio`() {
        val items = json.decodeFromString<ProgressResponseDto>(OpenApiFixtures.read("getUserProgress.200.json")).toDomain()
        assertEquals(
            listOf(
                ExerciseProgress(
                    ExerciseId.Squat, Sport.Powerlifting, ProgressPoint(Weight(100.0, kg), 1_690_000_000),
                    ProgressPoint(Weight(152.5, kg), 1_700_000_000), goal = Weight(160.0, kg),
                ),
                ExerciseProgress(ExerciseId.BenchPress, Sport.Powerlifting, ProgressPoint(Weight(80.0, kg), 1_690_500_000), ProgressPoint(Weight(105.0, kg), 1_699_100_250)),
                ExerciseProgress(
                    ExerciseId.Deadlift, Sport.Powerlifting, ProgressPoint(Weight(140.0, kg), 1_690_000_000),
                    ProgressPoint(Weight(190.0, kg), 1_699_500_350), goal = Weight(180.0, kg),
                ),
            ),
            items,
        )
        // Sin marcas y con una fila de un ejercicio que la app no conoce.
        assertTrue(json.decodeFromString<ProgressResponseDto>("""{"items":[]}""").toDomain().isEmpty())
        val unknown = OpenApiFixtures.read("getUserProgress.200.json").replaceFirst("\"exercise\": \"squat\"", "\"exercise\": \"pullUp\"")
        assertEquals(listOf(ExerciseId.BenchPress, ExerciseId.Deadlift), json.decodeFromString<ProgressResponseDto>(unknown).toDomain().map { it.exercise })
    }

    @Test
    fun `progreso sin goal (API anterior) o con un objetivo en otra unidad sale sin objetivo`() {
        val old = """{"items":[{"exercise":"squat","sport":"powerlifting","first":{"total":{"value":100,"unit":"kg"},"date":1},""" +
            """"current":{"total":{"value":150,"unit":"kg"},"date":2}}]}"""
        assertNull(json.decodeFromString<ProgressResponseDto>(old).toDomain().single().goal)
        val otherUnit = OpenApiFixtures.read("getUserProgress.200.json")
            .replaceFirst("\"value\": 160,\n          \"unit\": \"kg\"", "\"value\": 160,\n          \"unit\": \"lbs\"")
        assertNull(json.decodeFromString<ProgressResponseDto>(otherUnit).toDomain().first().goal)
        val lbs = """{"items":[{"exercise":"squat","sport":"powerlifting","first":{"total":{"value":220,"unit":"lbs"},"date":1},""" +
            """"current":{"total":{"value":330.7,"unit":"lbs"},"date":2},"goal":{"target":{"value":352.74,"unit":"lbs"}}}]}"""
        assertEquals(Weight(352.74, WeightUnit.Lbs), json.decodeFromString<ProgressResponseDto>(lbs).toDomain().single().goal)
    }

    @Test
    fun `denuncia de usuario, visibilidad y edicion`() {
        assertEquals(1544, json.decodeFromString<ReportResponseDto>(OpenApiFixtures.read("reportUser.201.json")).reportId)

        val visibility = json.decodeFromString<VisibilityResponseDto>(OpenApiFixtures.read("setHitVisibility.200.json"))
        assertEquals(790, visibility.hitId)
        assertTrue(visibility.hidden)

        val edited = json.decodeFromString<HitDetailDto>(OpenApiFixtures.read("editHit.200.json")).toDomain()
        assertEquals(812, edited.hitId)
        assertEquals(HitStatus.Published, edited.status)
        assertEquals(Segments(2.0, 8.0, 12.0), edited.segments)
        assertEquals(Weight(152.5, kg), edited.total)
    }
}
