package com.hitbosss.core.dev

import android.content.Intent
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowLog

@RunWith(AndroidJUnit4::class)
class DevLoginTest {

    private lateinit var activity: ComponentActivity
    private val tokens = mutableListOf<String>()

    @Before
    fun setUp() {
        ShadowLog.clear()
        activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
    }

    private fun handle(intent: Intent?, result: Result<Unit> = Result.success(Unit)) {
        DevLogin.handle(activity, intent) { token -> tokens += token; result }
        shadowOf(Looper.getMainLooper()).idle()
    }

    private fun devIntent(token: String) = Intent(Intent.ACTION_MAIN).putExtra(DevLogin.EXTRA_CUSTOM_TOKEN, token)

    @Test
    fun `sin el extra no inicia sesion ni reinicia la app`() {
        handle(Intent(Intent.ACTION_MAIN))
        handle(null)

        assertTrue(tokens.isEmpty())
        assertNull(shadowOf(activity).nextStartedActivity)
    }

    @Test
    fun `con el extra vacio no inicia sesion`() {
        handle(devIntent("  "))

        assertTrue(tokens.isEmpty())
        assertNull(shadowOf(activity).nextStartedActivity)
    }

    @Test
    fun `con el extra inicia sesion con ese token y lo quita del intent`() {
        val intent = devIntent("custom.token.value")

        handle(intent)

        assertEquals(listOf("custom.token.value"), tokens)
        assertFalse(intent.hasExtra(DevLogin.EXTRA_CUSTOM_TOKEN))
    }

    @Test
    fun `tras iniciar sesion reinicia la app en una tarea limpia y sin el token`() {
        handle(devIntent("custom.token.value"))

        val restart = shadowOf(activity).nextStartedActivity
        assertNotNull(restart)
        assertEquals(activity.javaClass.name, restart.component?.className)
        val flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        assertEquals(flags, restart.flags and flags)
        assertFalse(restart.hasExtra(DevLogin.EXTRA_CUSTOM_TOKEN))
    }

    @Test
    fun `si Firebase falla no reinicia y el token no sale en el log`() {
        val token = "custom.token.value"

        handle(devIntent(token), Result.failure(IllegalStateException("bad token $token")))

        assertNull(shadowOf(activity).nextStartedActivity)
        val logs = ShadowLog.getLogs()
        assertTrue(logs.any { it.tag == DevLogin.TAG })
        assertTrue(logs.none { it.msg.orEmpty().contains(token) || it.throwable?.message.orEmpty().contains(token) })
    }

    @Test
    fun `un segundo intent con el mismo objeto no vuelve a iniciar sesion`() {
        val intent = devIntent("custom.token.value")

        handle(intent)
        handle(intent)

        assertEquals(1, tokens.size)
    }
}
