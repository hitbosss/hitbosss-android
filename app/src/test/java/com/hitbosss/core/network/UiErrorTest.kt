package com.hitbosss.core.network

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hitbosss.R
import com.hitbosss.testing.OpenApiFixtures
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException
import java.net.SocketTimeoutException

/**
 * De un fallo de red al [UiError] que pintan las pantallas (F2.3): sin respuesta HTTP = sin conexión (lo que decide
 * entre el Empty State «Sin conexión» y «Algo ha fallado»); un 401 que llega a la pantalla, genérico.
 */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "es-rES")
class UiErrorTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()

    private fun http(status: Int, fixture: String) = HttpException(
        Response.error<Any>(status, OpenApiFixtures.read(fixture).toResponseBody("application/json".toMediaType())),
    )

    @Test
    fun `sin respuesta del API es sin conexion`() {
        val error = IOException("unreachable").toUiError(context)

        assertTrue(error.offline)
        assertEquals("Sin conexión", error.title)
        assertEquals("No hay conexión. Comprueba tu internet e inténtalo de nuevo.", error.message)
    }

    @Test
    fun `un tiempo agotado tambien cuenta como sin conexion`() {
        assertTrue(SocketTimeoutException().toUiError(context).offline)
    }

    /**
     * Un 401 solo llega a la pantalla si no se pudo renovar el token: la caducidad de verdad la explica el shell en
     * Acceso; si renovar falló por algo pasajero, la sesión sigue. La pantalla pinta el genérico (no «Sesión caducada»,
     * que sigue siendo el texto de la referencia compartida en `apiErrorCopy`).
     */
    @Test
    fun `un 401 de sesion llega a la pantalla con el texto generico`() {
        listOf(
            "checkUsernameAvailability.401.AUTH_INVALID.json",
            "checkUsernameAvailability.401.AUTH_REQUIRED.json",
        ).forEach { fixture ->
            val error = http(401, fixture).toUiError(context)

            assertFalse(fixture, error.offline)
            assertEquals(fixture, "Error inesperado", error.title)
            assertEquals(
                fixture,
                "Ha ocurrido un problema al procesar tu solicitud. Por favor, vuelve a intentarlo más tarde.",
                error.message,
            )
        }
    }

    @Test
    fun `un 401 de sesion usa el texto propio de la pantalla si lo hay, como el generico`() {
        val error = http(401, "checkUsernameAvailability.401.AUTH_INVALID.json")
            .toUiError(context, fallbackMessage = R.string.err_generic_action)

        assertEquals("Error inesperado", error.title)
        assertEquals("No se pudo completar la acción", error.message)
    }

    @Test
    fun `un error del API con texto propio lo conserva`() {
        val error = http(429, "checkUsernameAvailability.429.RATE_LIMITED.json")
            .toUiError(context, fallbackMessage = R.string.err_generic_action)

        assertFalse(error.offline)
        assertEquals("Demasiados intentos", error.title)
        assertEquals("Demasiados intentos. Espera unos minutos e inténtalo de nuevo.", error.message)
    }

    /** El `errorBody` solo se lee una vez: quien mira antes el `errorCode` le pasa el [ApiError] ya leído. */
    @Test
    fun `con el ApiError ya leido conserva el texto propio`() {
        val failure = http(429, "checkUsernameAvailability.429.RATE_LIMITED.json")
        val apiError = failure.toApiError()

        val error = failure.toUiError(context, apiError, R.string.err_generic_action)

        assertEquals("RATE_LIMITED", apiError?.errorCode)
        assertEquals("Demasiados intentos. Espera unos minutos e inténtalo de nuevo.", error.message)
    }

    @Test
    fun `cualquier otro fallo es generico`() {
        val error = IllegalStateException("boom").toUiError(context)

        assertFalse(error.offline)
        assertEquals("Error inesperado", error.title)
    }
}
