package com.hitbosss.data.repository

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.android.gms.tasks.Tasks
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Los fallos de Firebase llegan a las pantallas con su excepción y su `errorCode` (la tabla de errores de LOG-03.A los
 * necesita), no envueltos en la `ExecutionException` de `Tasks.await` (fallo de la 3.x: todo salía con el genérico).
 * Robolectric: las excepciones de Firebase y `Tasks.await` (fuera del hilo principal) necesitan Android.
 */
@RunWith(AndroidJUnit4::class)
class AuthRepositoryImplTest {

    private fun <T> awaitOffMain(block: () -> T): Result<T> = runBlocking {
        withContext(Dispatchers.IO) { runCatching(block) }
    }

    @Test
    fun `un fallo de firebase sale con su excepcion y no envuelto`() {
        val credentials = FirebaseAuthInvalidCredentialsException("ERROR_INVALID_CREDENTIAL", "credenciales")
        val network = FirebaseNetworkException("sin red")

        assertSame(credentials, awaitOffMain { Tasks.forException<Unit>(credentials).awaitOrThrowCause() }.exceptionOrNull())
        assertSame(network, awaitOffMain { Tasks.forException<Unit>(network).awaitOrThrowCause() }.exceptionOrNull())
    }

    @Test
    fun `un exito devuelve el resultado`() {
        assertEquals("ok", awaitOffMain { Tasks.forResult("ok").awaitOrThrowCause() }.getOrThrow())
    }
}
