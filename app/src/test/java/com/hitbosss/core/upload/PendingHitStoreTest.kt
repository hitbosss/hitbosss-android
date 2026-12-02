package com.hitbosss.core.upload

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import kotlinx.coroutines.test.runTest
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

@RunWith(AndroidJUnit4::class)
class PendingHitStoreTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private lateinit var store: PendingHitStore

    @Before
    fun setUp() {
        File(context.filesDir, PendingHitStore.DIR).deleteRecursively()
        store = PendingHitStore(context).apply { clock = { NOW } }
    }

    @After
    fun tearDown() {
        File(context.filesDir, PendingHitStore.DIR).deleteRecursively()
    }

    @Test
    fun `crear guarda meta y mueve el video sin dejar el original`() {
        val source = recording("rec.mp4")
        store.create(hit("a"), source)

        assertFalse(source.exists())
        assertArrayEquals(VIDEO_BYTES, store.videoFile("a").readBytes())
        assertTrue(File(store.dir("a"), PendingHitStore.META).exists())
        assertEquals(hit("a"), store.get("a"))
    }

    @Test
    fun `leer devuelve todos los campos tal cual`() {
        val full = hit("a").copy(
            load = listOf(PendingLoad("bar", 20.0), PendingLoad("plates", 120.5)),
            segments = PendingSegments(0.0, 3.2, 3.2),
            trim = PendingTrim(1.0, 9.5),
            video = PendingVideo(sizeBytes = 1234, durationSeconds = 8.5),
            hitId = 42,
            state = PendingHitState.NeedsAction,
            lastError = PendingError("USER_BODYWEIGHT_REQUIRED", "falta el peso"),
            attempts = 2,
            trainingId = 31,
        )
        store.create(full, recording("rec.mp4"))

        assertEquals(full, PendingHitStore(context).get("a"))
    }

    @Test
    fun `actualizar cambia el meta, fija updatedAt y no toca el video`() {
        store.create(hit("a"), recording("rec.mp4"))
        store.clock = { NOW + 60 }

        val updated = store.update("a") { it.copy(state = PendingHitState.Queued, segments = PendingSegments(0.0, 2.0, 2.0)) }

        assertEquals(PendingHitState.Queued, updated?.state)
        assertEquals(NOW + 60, store.get("a")?.updatedAt)
        assertEquals(PendingSegments(0.0, 2.0, 2.0), store.get("a")?.segments)
        assertArrayEquals(VIDEO_BYTES, store.videoFile("a").readBytes())
        assertNull(store.update("no-existe") { it })
    }

    @Test
    fun `borrar el video conserva el meta y borrar quita los dos`() {
        store.create(hit("a"), recording("rec.mp4"))

        store.deleteVideo("a")
        assertFalse(store.videoFile("a").exists())
        assertEquals(hit("a"), store.get("a"))

        store.delete("a")
        assertNull(store.get("a"))
        assertFalse(store.dir("a").exists())
    }

    @Test
    fun `un temporal huerfano de una escritura interrumpida no corrompe el meta`() {
        store.create(hit("a"), recording("rec.mp4"))
        // El proceso murió a mitad de reescribir el meta: queda un temporal a medias junto al bueno.
        File(store.dir("a"), "meta.json.tmp").writeText("{\"clientHitId\":\"a\",\"uid\":")

        val reopened = PendingHitStore(context)
        assertEquals(hit("a"), reopened.get("a"))
        assertEquals(listOf("a"), reopened.list(UID).map { it.clientHitId })

        // La siguiente escritura pisa el temporal y deja un meta válido.
        reopened.update("a") { it.copy(state = PendingHitState.Queued) }
        assertEquals(PendingHitState.Queued, PendingHitStore(context).get("a")?.state)
    }

    @Test
    fun `trainingId se guarda en el meta y un meta anterior sin el campo se lee sin el (F15-47)`() {
        store.create(hit("a").copy(trainingId = 31), recording("rec.mp4"))
        val meta = File(store.dir("a"), PendingHitStore.META)
        assertTrue(meta.readText().contains("\"trainingId\":31"))

        // `meta.json` escrito por una versión sin el campo (tal cual lo dejaba): se lee, sin registro que sustituir.
        meta.writeText(
            """{"clientHitId":"a","uid":"$UID","sport":"powerlifting","exercise":"squat","unit":"metric",""" +
                """"load":[{"type":"bar","weight":20.0},{"type":"plates","weight":120.5}],"performedAt":$NOW,""" +
                """"segments":{"weighInStart":0.0,"weighInEnd":3.2,"liftStart":3.2},"trim":null,"video":null,""" +
                """"hitId":null,"state":"queued","lastError":null,"attempts":0,"networkRetries":0,""" +
                """"published":null,"migrated":false,"createdAt":$NOW,"updatedAt":$NOW}""",
        )
        val old = store.get("a")!!
        assertNull(old.trainingId)
        assertEquals(PendingHitState.Queued, old.state)
        assertEquals(listOf(PendingLoad("bar", 20.0), PendingLoad("plates", 120.5)), old.load)
        assertEquals(1, store.list(UID).size)
    }

    @Test
    fun `un meta ilegible no se lista pero su video no se borra`() {
        store.create(hit("a"), recording("rec.mp4"))
        File(store.dir("a"), PendingHitStore.META).writeText("no es json")

        assertTrue(store.list(UID).isEmpty())
        assertTrue(store.videoFile("a").exists())
    }

    @Test
    fun `un estado desconocido se lee como borrador y el hit no se pierde`() {
        store.create(hit("a"), recording("rec.mp4"))
        val meta = File(store.dir("a"), PendingHitStore.META)
        meta.writeText(meta.readText().replace("\"draft\"", "\"waiting_network\""))

        assertEquals(PendingHitState.Draft, store.get("a")?.state)
    }

    @Test
    fun `dos uid no se mezclan`() {
        store.create(hit("a"), recording("a.mp4"))
        store.create(hit("b", uid = OTHER_UID), recording("b.mp4"))
        store.create(hit("c", createdAt = NOW + 10), recording("c.mp4"))

        assertEquals(listOf("c", "a"), store.list(UID).map { it.clientHitId })
        assertEquals(listOf("b"), store.list(OTHER_UID).map { it.clientHitId })
        // Actualizar no puede cambiar el dueño.
        store.update("b") { it.copy(uid = UID) }
        assertEquals(OTHER_UID, store.get("b")?.uid)
    }

    @Test
    fun `observe emite la lista de su uid con cada cambio`() = runTest {
        store.observe(UID).test {
            assertEquals(emptyList<PendingHit>(), awaitItem())
            store.create(hit("a"), recording("a.mp4"))
            assertEquals(listOf("a"), awaitItem().map { it.clientHitId })
            store.update("a") { it.copy(state = PendingHitState.Queued) }
            assertEquals(PendingHitState.Queued, awaitItem().single().state)
            store.delete("a")
            assertEquals(emptyList<PendingHit>(), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `si rename no se puede, copia entera antes de tocar el original`() {
        // Un directorio de solo lectura impide renombrar (y borrar) el original: se usa el camino de copia.
        val lockedDir = File(context.filesDir, "locked").apply { mkdirs() }
        val source = File(lockedDir, "rec.mp4").apply { writeBytes(VIDEO_BYTES) }
        val dest = File(store.dir("a"), PendingHitStore.VIDEO)
        lockedDir.setWritable(false)
        try {
            PendingHitStore.moveVideo(source, dest)

            assertArrayEquals(VIDEO_BYTES, dest.readBytes())
            assertArrayEquals(VIDEO_BYTES, source.readBytes())
            assertFalse(File(store.dir("a"), "video.mp4.tmp").exists())
        } finally {
            lockedDir.setWritable(true)
            lockedDir.deleteRecursively()
        }
    }

    private fun recording(name: String) =
        File(context.cacheDir, name).apply { writeBytes(VIDEO_BYTES) }

    private fun hit(id: String, uid: String = UID, createdAt: Long = NOW) = PendingHit(
        clientHitId = id,
        uid = uid,
        sport = "powerlifting",
        exercise = "squat",
        unit = "metric",
        performedAt = createdAt,
        createdAt = createdAt,
    )

    private companion object {
        const val UID = "uid-1"
        const val OTHER_UID = "uid-2"
        const val NOW = 1_700_000_000L
        val VIDEO_BYTES = byteArrayOf(0, 1, 2, 3, 4)
    }
}
