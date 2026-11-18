package com.hitbosss.domain.usecase

import com.hitbosss.domain.model.LoginResult
import com.hitbosss.domain.repository.LoginRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

/**
 * La segunda capa de la auth (flujo crítico, ADR 002): tras entrar en Firebase, `GET /login` decide entre la app y la
 * ficha. Si la primera respuesta no es «existe», se vuelve a preguntar a 1 s y manda la segunda; un fallo de `/login`
 * nunca lleva a la ficha (no se asume «no registrado»). Un `/login` sin `isUserInApi` es un fallo (lo decide
 * `LoginRepositoryImpl`, con su test).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ResolvePostLoginUseCaseTest {

    /** Devuelve las respuestas en orden (la última se repite). */
    private class FakeLogin(private val answers: List<Result<LoginResult>>) : LoginRepository {
        var calls = 0
        override suspend fun checkUserExists(): Result<LoginResult> = answers[minOf(calls++, answers.lastIndex)]
    }

    private fun inApi(value: Boolean) = Result.success(LoginResult(isUserInApi = value, measurementSystem = "metric"))

    private val offline = IOException("sin red")

    @Test
    fun `si el usuario existe va a la app sin volver a preguntar`() = runTest {
        val login = FakeLogin(listOf(inApi(true)))

        val destination = ResolvePostLoginUseCase(login)()

        assertEquals(PostLoginDestination.Main, destination)
        assertEquals(1, login.calls)
        assertEquals(0L, currentTime)
    }

    @Test
    fun `un no registrado vuelve a preguntar a 1 s y si sigue igual va a la ficha`() = runTest {
        val login = FakeLogin(listOf(inApi(false), inApi(false)))

        val destination = async { ResolvePostLoginUseCase(login)() }
        runCurrent()
        assertEquals(1, login.calls)
        advanceTimeBy(ResolvePostLoginUseCase.RETRY_DELAY_MILLIS - 1)
        runCurrent()
        assertEquals(1, login.calls)
        advanceTimeBy(1)
        runCurrent()

        assertEquals(2, login.calls)
        assertEquals(PostLoginDestination.CompleteProfile, destination.await())
    }

    @Test
    fun `un no registrado que en el reintento ya existe va a la app`() = runTest {
        val login = FakeLogin(listOf(inApi(false), inApi(true)))

        assertEquals(PostLoginDestination.Main, ResolvePostLoginUseCase(login)())
        assertEquals(2, login.calls)
    }

    @Test
    fun `si login falla dos veces se queda con el error y nunca va a la ficha`() = runTest {
        val login = FakeLogin(listOf(Result.failure(offline)))

        val destination = ResolvePostLoginUseCase(login)()

        assertTrue(destination is PostLoginDestination.Stay)
        assertSame(offline, (destination as PostLoginDestination.Stay).error)
        assertEquals(2, login.calls)
    }

    @Test
    fun `si login falla y el reintento confirma que existe va a la app`() = runTest {
        val login = FakeLogin(listOf(Result.failure(offline), inApi(true)))

        assertEquals(PostLoginDestination.Main, ResolvePostLoginUseCase(login)())
    }

    /** Solo un `false` explícito en la última respuesta lleva a la ficha. */
    @Test
    fun `si login falla y el reintento dice no registrado va a la ficha`() = runTest {
        val login = FakeLogin(listOf(Result.failure(offline), inApi(false)))

        assertEquals(PostLoginDestination.CompleteProfile, ResolvePostLoginUseCase(login)())
    }

    @Test
    fun `un no registrado cuyo reintento falla se queda y no va a la ficha`() = runTest {
        val login = FakeLogin(listOf(inApi(false), Result.failure(offline)))

        val destination = ResolvePostLoginUseCase(login)()

        assertFalse(destination == PostLoginDestination.CompleteProfile)
        assertTrue(destination is PostLoginDestination.Stay)
    }
}
