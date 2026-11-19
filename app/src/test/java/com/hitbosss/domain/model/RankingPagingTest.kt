package com.hitbosss.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/** Paginación manual del ranking (A21, sin Paging 3): siguiente página, ventana de «Tu puesto» y su `offset`. */
class RankingPagingTest {

    private fun row(position: Int, userId: String = "u$position") = RankingRow(
        position = position,
        user = UserRef(userId, "user_$position", profilePic = null, countryCode = null),
        total = Weight(100.0, WeightUnit.Kg),
        hitPoints = 70.0,
        levelWeight = Level.Advanced,
        levelHitPoints = Level.Advanced,
        hitId = position,
        hits = emptyList(),
    )

    /** Página del servidor sin búsqueda: la fila del índice `i` tiene el puesto `offset + i + 1`. */
    private fun page(
        offset: Int,
        total: Int,
        limit: Int = RankingPaging.LIMIT,
        count: Int = minOf(limit, (total - offset).coerceAtLeast(0)),
        me: RankingRow? = null,
    ) = RankingPage(
        rows = Page(items = (offset + 1..offset + count).map { row(it) }, total = total, offset = offset, limit = limit),
        me = me,
    )

    @Test
    fun `la página de tu puesto es la que lo contiene`() {
        assertEquals(0, RankingPaging.pageOffsetOf(1))
        assertEquals(0, RankingPaging.pageOffsetOf(16))
        assertEquals(0, RankingPaging.pageOffsetOf(50))
        assertEquals(50, RankingPaging.pageOffsetOf(51))
        assertEquals(50, RankingPaging.pageOffsetOf(100))
        assertEquals(100, RankingPaging.pageOffsetOf(101))
        assertEquals(100, RankingPaging.pageOffsetOf(137))
        assertEquals(9950, RankingPaging.pageOffsetOf(10000))
        assertEquals(40, RankingPaging.pageOffsetOf(41, limit = 20))
        assertEquals(20, RankingPaging.pageOffsetOf(40, limit = 20))
    }

    @Test
    fun `un puesto o un limit imposibles no rompen el calculo`() {
        assertEquals(0, RankingPaging.pageOffsetOf(0))
        assertEquals(0, RankingPaging.pageOffsetOf(-3))
        assertEquals(4, RankingPaging.pageOffsetOf(5, limit = 0))
    }

    @Test
    fun `la primera página deja pedir la siguiente y no la anterior`() {
        val window = RankingWindow.of(page(offset = 0, total = 120))

        assertEquals(50, window.rows.size)
        assertEquals(0, window.start)
        assertEquals(50, window.end)
        assertEquals(50, window.nextOffset)
        assertNull(window.previousOffset)
        assertFalse(window.shouldLoadPrevious(firstVisibleIndex = 0))
    }

    @Test
    fun `la siguiente se pide a 10 filas del final, no antes`() {
        val window = RankingWindow.of(page(offset = 0, total = 120))

        assertFalse(window.shouldLoadNext(lastVisibleIndex = 0))
        assertFalse(window.shouldLoadNext(lastVisibleIndex = 38))
        assertTrue(window.shouldLoadNext(lastVisibleIndex = 39))
        assertTrue(window.shouldLoadNext(lastVisibleIndex = 49))
    }

    @Test
    fun `con todo cargado no se pide nada más`() {
        val window = RankingWindow.of(page(offset = 0, total = 37))

        assertEquals(37, window.end)
        assertNull(window.nextOffset)
        assertFalse(window.shouldLoadNext(lastVisibleIndex = 36))
    }

    @Test
    fun `un ranking vacío no pide páginas`() {
        val window = RankingWindow.of(page(offset = 0, total = 0))

        assertTrue(window.rows.isEmpty())
        assertNull(window.nextOffset)
        assertNull(window.previousOffset)
        assertFalse(window.shouldLoadNext(lastVisibleIndex = -1))
    }

    @Test
    fun `cada página siguiente se añade al final hasta el total`() {
        var window = RankingWindow.of(page(offset = 0, total = 120))

        window = window.append(page(offset = 50, total = 120))
        assertEquals((1..100).toList(), window.rows.map { it.position })
        assertEquals(100, window.nextOffset)
        assertFalse(window.shouldLoadNext(lastVisibleIndex = 88))
        assertTrue(window.shouldLoadNext(lastVisibleIndex = 89))

        window = window.append(page(offset = 100, total = 120))
        assertEquals((1..120).toList(), window.rows.map { it.position })
        assertEquals(120, window.end)
        assertNull(window.nextOffset)
    }

    @Test
    fun `una fila descartada por el mapper no hace repetir la siguiente página`() {
        // El servidor sirvió 50 (offset 0, limit 50), pero una no se pudo leer: la siguiente sigue siendo la 50.
        val window = RankingWindow.of(page(offset = 0, total = 120, count = 49))

        assertEquals(49, window.rows.size)
        assertEquals(50, window.nextOffset)
    }

    @Test
    fun `una página que no es la siguiente se ignora`() {
        val window = RankingWindow.of(page(offset = 0, total = 120))

        assertSame(window, window.append(page(offset = 0, total = 120)))
        assertSame(window, window.append(page(offset = 100, total = 120)))
    }

    @Test
    fun `una fila repetida entre páginas no se duplica`() {
        // Entre una página y otra alguien ha subido un HIT y las filas se han corrido un puesto.
        val first = RankingWindow.of(page(offset = 0, total = 120))
        val shifted = RankingPage(
            rows = Page(items = (50..99).map { row(it + 1, userId = "u$it") }, total = 121, offset = 50, limit = 50),
            me = null,
        )

        val window = first.append(shifted)

        assertEquals(99, window.rows.size)
        assertEquals(window.rows.size, window.rows.map { it.user.id }.toSet().size)
        assertEquals(100, window.end)
        assertEquals(121, window.total)
    }

    @Test
    fun `total y me son los de la última página`() {
        val me = row(16, userId = "me")
        val window = RankingWindow.of(page(offset = 0, total = 120))
            .append(page(offset = 50, total = 118, me = me))

        assertEquals(118, window.total)
        assertEquals(me, window.me)
    }

    @Test
    fun `Ver con tu puesto fuera de lo cargado abre la ventana en su página`() {
        val me = row(137, userId = "me")
        val firstPage = RankingWindow.of(page(offset = 0, total = 300, me = me))
        assertNull(firstPage.indexOfUser("me"))

        val offset = RankingPaging.pageOffsetOf(me.position)
        val window = RankingWindow.of(page(offset = offset, total = 300, me = me))

        assertEquals(100, offset)
        assertEquals(100, window.start)
        assertEquals(150, window.end)
        assertEquals(150, window.nextOffset)
        assertEquals(50, window.previousOffset)
        assertEquals(101, window.rows.first().position)
    }

    @Test
    fun `la anterior se pide a 10 filas del principio de la ventana`() {
        val window = RankingWindow.of(page(offset = 100, total = 300))

        assertTrue(window.shouldLoadPrevious(firstVisibleIndex = 0))
        assertTrue(window.shouldLoadPrevious(firstVisibleIndex = 10))
        assertFalse(window.shouldLoadPrevious(firstVisibleIndex = 11))
    }

    @Test
    fun `las páginas anteriores se añaden delante hasta el puesto 1`() {
        var window = RankingWindow.of(page(offset = 100, total = 300))

        window = window.prepend(page(offset = 50, total = 300))
        assertEquals((51..150).toList(), window.rows.map { it.position })
        assertEquals(50, window.start)
        assertEquals(0, window.previousOffset)

        window = window.prepend(page(offset = 0, total = 300))
        assertEquals((1..150).toList(), window.rows.map { it.position })
        assertNull(window.previousOffset)
        assertFalse(window.shouldLoadPrevious(firstVisibleIndex = 0))
        assertEquals(150, window.nextOffset)
    }

    @Test
    fun `una página anterior que no toca se ignora`() {
        val window = RankingWindow.of(page(offset = 100, total = 300))

        assertSame(window, window.prepend(page(offset = 0, total = 300)))
        assertSame(window, window.prepend(page(offset = 150, total = 300)))
        val fromTop = RankingWindow.of(page(offset = 0, total = 300))
        assertSame(fromTop, fromTop.prepend(page(offset = 0, total = 300)))
    }

    @Test
    fun `tu fila cargada se encuentra por tu usuario`() {
        val me = row(16, userId = "me")
        val rows = (1..50).map { if (it == 16) me else row(it) }
        val window = RankingWindow.of(RankingPage(Page(rows, total = 120, offset = 0, limit = 50), me = me))

        assertEquals(15, window.indexOfUser("me"))
        assertNull(window.indexOfUser("otro"))
    }

    @Test
    fun `el limit de la ventana es el que devolvió el servidor`() {
        val window = RankingWindow.of(page(offset = 40, total = 100, limit = 20))

        assertEquals(60, window.end)
        assertEquals(20, window.previousOffset)
        assertEquals(60, window.nextOffset)
    }
}
