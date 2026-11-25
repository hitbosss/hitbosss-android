package com.hitbosss.core.cache

import com.hitbosss.testing.MutableClock
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

/** [MemoryCache]: aciertos, caducidad, vaciado, una petición por clave en camino y fallos sin guardar. */
@OptIn(ExperimentalCoroutinesApi::class)
class MemoryCacheTest {

    private val clock = MutableClock()
    private val cache = MemoryCache<String, Int>(ttlMs = 60_000, clock = clock)
    private var loads = 0

    private suspend fun get(key: String = "a", value: Int = 1) = cache.get(key) { loads++; value }

    @Test
    fun `dos peticiones iguales hacen una llamada`() = runTest {
        assertEquals(1, get())
        assertEquals(1, get())
        assertEquals(1, loads)
    }

    @Test
    fun `claves distintas no se mezclan`() = runTest {
        assertEquals(1, get("a", 1))
        assertEquals(2, get("b", 2))
        assertEquals(2, loads)
    }

    @Test
    fun `tras vaciar se vuelve a pedir`() = runTest {
        get()
        cache.clear()
        get()
        assertEquals(2, loads)
    }

    @Test
    fun `tras caducar se vuelve a pedir`() = runTest {
        get()
        clock.advance(59_999)
        get()
        assertEquals(1, loads)
        clock.advance(1)
        get()
        assertEquals(2, loads)
    }

    @Test
    fun `con la misma peticion en camino se espera a esa`() = runTest {
        val gate = CompletableDeferred<Unit>()
        val first = async { cache.get("a") { loads++; gate.await(); 7 } }
        val second = async { cache.get("a") { loads++; 8 } }
        runCurrent()
        gate.complete(Unit)

        assertEquals(7, first.await())
        assertEquals(7, second.await())
        assertEquals(1, loads)
    }

    @Test
    fun `un fallo no se guarda pero le llega a quien esperaba`() = runTest {
        val gate = CompletableDeferred<Unit>()
        val first = async { runCatching { cache.get("a") { loads++; gate.await(); throw IOException("sin red") } } }
        val second = async { runCatching { cache.get("a") { loads++; 9 } } }
        runCurrent()
        gate.complete(Unit)

        assertTrue(first.await().exceptionOrNull() is IOException)
        assertTrue(second.await().exceptionOrNull() is IOException)
        assertEquals(9, get("a", 9))
        assertEquals(2, loads)
    }

    @Test
    fun `si se cancela quien pidio, quien esperaba lo pide`() = runTest {
        val first = launch { cache.get("a") { loads++; CompletableDeferred<Int>().await() } }
        val second = async { cache.get("a") { loads++; 5 } }
        runCurrent()
        first.cancel()

        assertEquals(5, second.await())
        assertEquals(2, loads)
    }

    @Test
    fun `lo que estaba en camino al vaciar no se guarda`() = runTest {
        val gate = CompletableDeferred<Unit>()
        val old = async { cache.get("a") { loads++; gate.await(); 1 } }
        runCurrent()
        cache.clear()
        // Quien llega después del vaciado no se une a la de antes.
        val fresh = async { cache.get("a") { loads++; 2 } }
        runCurrent()
        gate.complete(Unit)

        assertEquals(1, old.await())
        assertEquals(2, fresh.await())
        assertEquals(2, get("a", 3))
        assertEquals(2, loads)
    }

    @Test
    fun `al guardar se quitan las caducadas`() = runTest {
        get("a")
        get("b")
        clock.advance(60_000)
        get("c")

        assertEquals(1, cache.size)
    }

    @Test
    fun `con el tope lleno sale la mas antigua`() = runTest {
        val small = MemoryCache<String, Int>(ttlMs = 60_000, clock = clock, maxEntries = 2)
        small.get("a") { loads++; 1 }
        clock.advance(1)
        small.get("b") { loads++; 2 }
        clock.advance(1)
        small.get("c") { loads++; 3 }
        assertEquals(2, small.size)

        small.get("b") { loads++; 20 }
        small.get("a") { loads++; 10 }

        // b seguía; a salió y se pidió de nuevo.
        assertEquals(4, loads)
    }
}
