package com.hitbosss.core.upload

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hitbosss.core.upload.LegacySavedHitMigration.Companion.clientHitIdFor
import com.hitbosss.testing.LegacySavedHits
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/** Los `SavedHit` de la 3.x (uno de grupo, uno de evento a medio subir y uno global) pasan a Hits pendientes. */
@RunWith(AndroidJUnit4::class)
class LegacySavedHitMigrationTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val marker get() = File(context.filesDir, LegacySavedHitMigration.MARKER)

    @Before
    fun setUp() {
        // La app ya corrió la migración al arrancar (con el almacén vacío): se parte de cero.
        clean()
        LegacySavedHits.write(context)
    }

    @After
    fun tearDown() = clean()

    private fun clean() {
        marker.delete()
        File(context.filesDir, PendingHitStore.DIR).deleteRecursively()
        LegacySavedHits.clear(context)
    }

    private fun migration(store: PendingHitStore = PendingHitStore(context)) =
        LegacySavedHitMigration(context, store)

    @Test
    fun `convierte los guardados de la 3x en borradores sin perder ningun video`() {
        val legacyBefore = LegacySavedHits.read(context)
        val store = PendingHitStore(context)

        assertEquals(3, migration(store).runOnce())

        val pending = store.list("uid-1")
        assertEquals(3, pending.size)
        legacyBefore.forEach { old ->
            val hit = store.get(clientHitIdFor(old))!!
            assertEquals(PendingHitState.Draft, hit.state)
            assertTrue(hit.migrated)
            // El pin de la 3.x queda como sugerencia de `liftStart`.
            assertEquals(PendingSegments(0.0, old.performedAt, old.performedAt), hit.segments)
            assertEquals(old.exercise, hit.exercise)
            assertEquals("metric", hit.unit)
            assertEquals(old.createdAt, hit.performedAt)
            // El vídeo está en el almacén nuevo y ya no en el viejo (movido, no copiado).
            assertArrayEquals(byteArrayOf(0, 1, 2), store.videoFile(hit.clientHitId).readBytes())
            assertFalse(File(LegacySavedHits.dir(context), old.videoFileName).exists())
        }
        assertTrue(LegacySavedHits.read(context).isEmpty())
    }

    @Test
    fun `el de grupo de la 3x reparte el peso en barra de 20 y discos`() {
        val store = PendingHitStore(context)
        val id = clientHitIdFor(groupHit())
        migration(store).runOnce()

        val group = store.get(id)!!
        assertEquals("squat", group.exercise)
        assertEquals("powerlifting", group.sport)
        assertEquals(listOf(PendingLoad("bar", 20.0), PendingLoad("plates", 120.0)), group.load)
    }

    @Test
    fun `no se repite al relanzar`() {
        migration().runOnce()
        assertTrue(marker.exists())
        // Relanzar con un índice viejo que aún tuviera algo no lo vuelve a migrar.
        LegacySavedHits.write(context)

        assertEquals(0, migration().runOnce())
        assertEquals(3, PendingHitStore(context).list("uid-1").size)
        assertEquals(3, LegacySavedHits.read(context).size)
    }

    @Test
    fun `si murio a mitad, la siguiente vez termina sin duplicar ni perder`() {
        // Primer intento: el vídeo del de grupo llegó al almacén nuevo pero el índice viejo no se actualizó.
        val store = PendingHitStore(context)
        val group = groupHit()
        val id = clientHitIdFor(group)
        PendingHitStore.moveVideo(File(LegacySavedHits.dir(context), group.videoFileName), store.videoFile(id))

        assertEquals(3, migration(store).runOnce())

        assertEquals(3, store.list("uid-1").size)
        assertArrayEquals(byteArrayOf(0, 1, 2), store.videoFile(id).readBytes())
        assertTrue(marker.exists())
    }

    @Test
    fun `un guardado sin video en ningun sitio se deja como estaba`() {
        val group = groupHit()
        File(LegacySavedHits.dir(context), group.videoFileName).delete()

        assertEquals(2, migration().runOnce())

        assertNull(PendingHitStore(context).get(clientHitIdFor(group)))
        assertEquals(listOf(group.id), LegacySavedHits.read(context).map { it.id })
    }

    @Test
    fun `un indice viejo ilegible no pone la marca ni toca sus videos`() {
        File(LegacySavedHits.dir(context), "index.json").writeText("[{\"id\":\"roto\",")

        assertEquals(0, migration().runOnce())

        assertFalse(marker.exists())
        assertTrue(File(LegacySavedHits.dir(context), "hit_1.mp4").exists())
    }

    @Test
    fun `si el indice se vuelve ilegible a mitad, no se vacia ni se pone la marca`() {
        val index = File(LegacySavedHits.dir(context), "index.json")
        val store = PendingHitStore(context)
        val migration = migration(store)
        // Se corrompe tras pasar el primero al almacén nuevo, antes de quitarlo del índice viejo.
        migration.afterMove = { index.writeText("[{\"id\":\"roto\",") }

        migration.runOnce()

        assertEquals("[{\"id\":\"roto\",", index.readText())
        assertFalse(marker.exists())
        // El que se movió está en el almacén nuevo; los demás siguen con su vídeo en el viejo.
        assertEquals(1, store.list("uid-1").size)
        assertTrue(File(LegacySavedHits.dir(context), "hit_2.mp4").exists())
        assertTrue(File(LegacySavedHits.dir(context), "hit_3.mp4").exists())

        // Arreglado el índice, la siguiente vez termina sin duplicar.
        LegacySavedHits.write(context)
        File(LegacySavedHits.dir(context), "hit_1.mp4").delete()
        migration.afterMove = {}
        assertEquals(3, migration.runOnce())
        assertEquals(3, store.list("uid-1").size)
        assertTrue(marker.exists())
    }

    @Test
    fun `en imperial el peso queda en libras`() {
        File(LegacySavedHits.dir(context), "index.json").writeText(
            """[{"id":"6f1c2b3a-1111-4222-8333-944455556666","videoFileName":"hit_1.mp4","userId":"uid-1",
               "sport":"powerlifting","exercise":"deadlift","lift":405.0,"unit":"lbs","bodyWeightKg":90.0,
               "gender":"male","performedAt":1.0,"createdAt":1700000400}]""",
        )
        val store = PendingHitStore(context)
        migration(store).runOnce()

        val hit = store.get("6f1c2b3a-1111-4222-8333-944455556666")!!
        assertEquals("imperial", hit.unit)
        assertEquals(listOf(PendingLoad("bar", 44.09), PendingLoad("plates", 360.91)), hit.load)
    }

    @Test
    fun `peso por defecto con totales pequenos o nulos`() {
        assertEquals(listOf(PendingLoad("bar", 15.0)), LegacySavedHitMigration.defaultLoad(15.0, imperial = false))
        assertEquals(emptyList<PendingLoad>(), LegacySavedHitMigration.defaultLoad(0.0, imperial = false))
        assertEquals(listOf(PendingLoad("bar", 20.0)), LegacySavedHitMigration.defaultLoad(20.0, imperial = false))
    }

    @Test
    fun `el id es estable y siempre un UUID`() {
        val group = groupHit()
        assertEquals(clientHitIdFor(group), clientHitIdFor(group))
        java.util.UUID.fromString(clientHitIdFor(group))
    }

    private fun groupHit(): SavedHit = LegacySavedHits.read(context).first { it.id == LegacySavedHits.GROUP_ID }
}
