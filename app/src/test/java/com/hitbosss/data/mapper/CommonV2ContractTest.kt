package com.hitbosss.data.mapper

import com.hitbosss.core.di.NetworkModule
import com.hitbosss.data.remote.dto.v2.LoadItemDto
import com.hitbosss.data.remote.dto.v2.PageDto
import com.hitbosss.data.remote.dto.v2.SegmentsDto
import com.hitbosss.data.remote.dto.v2.UserRefDto
import com.hitbosss.data.remote.dto.v2.UsernameAvailabilityDto
import com.hitbosss.data.remote.dto.v2.WeightDto
import com.hitbosss.domain.model.LoadPart
import com.hitbosss.domain.model.LoadType
import com.hitbosss.domain.model.Segments
import com.hitbosss.domain.model.UserRef
import com.hitbosss.domain.model.Weight
import com.hitbosss.domain.model.WeightUnit
import com.hitbosss.testing.OpenApiFixtures
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** DTOs comunes v2 + mappers contra los ejemplos del OpenAPI, con el `Json` de la app. */
class CommonV2ContractTest {

    private val json = NetworkModule.provideJson()

    private fun fixture(name: String): JsonObject = json.parseToJsonElement(OpenApiFixtures.read(name)).jsonObject

    private val kg = WeightUnit.Kg

    @Test
    fun `checkUsernameAvailability disponible y cogido`() {
        val available = json.decodeFromString<UsernameAvailabilityDto>(
            OpenApiFixtures.read("checkUsernameAvailability.200.available.json"),
        )
        val taken = json.decodeFromString<UsernameAvailabilityDto>(
            OpenApiFixtures.read("checkUsernameAvailability.200.taken.json"),
        )
        assertTrue(available.available)
        assertFalse(taken.available)
    }

    @Test
    fun `HIT publicado da peso, desglose, segmentos y usuario`() {
        val hit = fixture("getHit.200.published.json")

        assertEquals(Weight(152.5, kg), json.decodeFromJsonElement<WeightDto>(hit["total"]!!).toDomain())
        assertEquals(
            listOf(LoadPart(LoadType.Bar, Weight(20.0, kg)), LoadPart(LoadType.Plates, Weight(132.5, kg))),
            json.decodeFromJsonElement<List<LoadItemDto>>(hit["load"]!!).map { it.toDomain() },
        )
        assertEquals(Segments(2.0, 8.0, 11.0), json.decodeFromJsonElement<SegmentsDto>(hit["segments"]!!).toDomain())
        // HitUser (con hitsCount) se lee como UserRef.
        val user = json.decodeFromJsonElement<UserRefDto>(hit["user"]!!).toDomain()
        assertEquals("p3Lq8XvN2kRt7WmZc4Yb9Hs1Df6A", user.id)
        assertEquals("laser", user.username)
        assertTrue(user.profilePic!!.startsWith("https://"))
        assertEquals("ES", user.countryCode)
    }

    @Test
    fun `HIT pendiente conserva segmentos con decimales`() {
        val hit = fixture("getHit.200.pending.json")

        assertEquals(Weight(107.5, kg), json.decodeFromJsonElement<WeightDto>(hit["total"]!!).toDomain())
        assertEquals(Segments(1.5, 6.0, 9.5), json.decodeFromJsonElement<SegmentsDto>(hit["segments"]!!).toDomain())
    }

    @Test
    fun `último peso con desglose y sin HITs`() {
        val last = json.decodeFromJsonElement<List<LoadItemDto>?>(fixture("getLastLoad.200.lastLoad.json")["load"]!!)
        val none = json.decodeFromJsonElement<List<LoadItemDto>?>(fixture("getLastLoad.200.noHits.json")["load"]!!)

        assertEquals(
            listOf(LoadPart(LoadType.Bar, Weight(20.0, kg)), LoadPart(LoadType.Plates, Weight(132.5, kg))),
            last!!.map { it.toDomain() },
        )
        assertNull(none)
    }

    @Test
    fun `página del ranking con usuarios sin foto o sin país`() {
        val page = json.decodeFromString<PageDto<JsonObject>>(OpenApiFixtures.read("getRanking.200.squat.json"))
            .toDomain { row -> json.decodeFromJsonElement<UserRefDto>(row["user"]!!).toDomain() }

        assertEquals(37, page.total)
        assertEquals(0, page.offset)
        assertEquals(50, page.limit)
        assertEquals(listOf("barbender", "chalkdust", "platecrusher"), page.items.map { it.username })
        assertEquals(UserRef("Zr5Yk1Nq8Ws3Fd7Gh2Lm9Xc4Bv6T", "chalkdust", null, "PT"), page.items[1])
        assertEquals(UserRef("Qd4Mx9Lr2Tc7Vn1Kb8Sh3Wf6Yj5P", "platecrusher", null, null), page.items[2])
    }

    @Test
    fun `todas las listas paginadas del OpenAPI se leen como PageDto`() {
        val paged = OpenApiFixtures.names().filter {
            it.startsWith("getRanking.200.") || it.startsWith("listHiddenHits.200") || it.startsWith("listUserHits.200.")
        }
        assertEquals(4, paged.size)
        for (name in paged) {
            val page = json.decodeFromString<PageDto<JsonObject>>(OpenApiFixtures.read(name)).toDomain { it }
            assertTrue(name, page.items.isNotEmpty())
            assertTrue(name, page.total >= page.items.size)
            assertEquals(name, 50, page.limit)
        }
    }

    @Test
    fun `una fila que no se entiende se descarta sin tocar el total`() {
        val page = PageDto(items = listOf(WeightDto(1.0, "kg"), WeightDto(2.0, "stone")), total = 2, offset = 0, limit = 50)
            .toDomain { it.toDomain() }

        assertEquals(listOf(Weight(1.0, kg)), page.items)
        assertEquals(2, page.total)
    }

    @Test
    fun `unidad desconocida da null y un tipo de carga nuevo se conserva en crudo`() {
        assertNull(WeightDto(10.0, "stone").toDomain())
        assertNull(LoadItemDto("bar", WeightDto(10.0, "stone")).toDomain())
        assertEquals(
            LoadPart(LoadType.Other("bodyweight"), Weight(80.0, kg)),
            LoadItemDto("bodyweight", WeightDto(80.0, "kg")).toDomain(),
        )
        assertEquals(
            LoadPart(LoadType.Bar, Weight(45.0, WeightUnit.Lbs)),
            LoadItemDto("BAR", WeightDto(45.0, "LBS")).toDomain(),
        )
    }
}
