package com.hitbosss.core.deeplink

import android.content.Intent
import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Enlaces que abre la app (F2.4, A17, F15.18): `hitbosss://hit/<id>`, `hitbosss://profile/<id>` y
 * `hitbosss://savedhits` (los de compartir son del API, `<api>/deeplink/hit|profile/<id>`, que redirige a ellos);
 * `group`, `event` y el resto no llevan a nada. Con el `Uri` de Android (Robolectric), el mismo que llega en el intent.
 */
@RunWith(AndroidJUnit4::class)
class AppLinkTest {

    private fun parse(url: String?): AppLink? = AppLink.from(url?.let(Uri::parse))

    @Test
    fun `el enlace de un Hit lleva su id`() {
        assertEquals(AppLink.Hit(123), parse("hitbosss://hit/123"))
        assertEquals(AppLink.Hit(7), parse("hitbosss://hit/7/?utm_source=whatsapp"))
        assertEquals(AppLink.Hit(Int.MAX_VALUE), parse("hitbosss://hit/2147483647"))
        assertEquals(AppLink.Hit(9), parse("HITBOSSS://HIT/9"))
    }

    @Test
    fun `un Hit con un id que no es un entero positivo es Enlace no disponible`() {
        listOf(
            "hitbosss://hit",
            "hitbosss://hit/",
            "hitbosss://hit/abc",
            "hitbosss://hit/0",
            "hitbosss://hit/007",
            "hitbosss://hit/-4",
            "hitbosss://hit/+4",
            "hitbosss://hit/1.5",
            "hitbosss://hit/%20",
            "hitbosss://hit/2147483648",
            "hitbosss://hit/99999999999",
            "hitbosss://hit/12/extra",
        ).forEach { url -> assertEquals(url, AppLink.UnavailableHit, parse(url)) }
    }

    @Test
    fun `el enlace de un perfil lleva su id`() {
        assertEquals(AppLink.Profile("aB3dE9"), parse("hitbosss://profile/aB3dE9"))
        assertEquals(AppLink.Profile("aB3dE9"), parse("hitbosss://profile/aB3dE9/"))
    }

    @Test
    fun `los enlaces que se comparten son los del API del buildType y abren lo mismo al redirigir`() {
        // La redirección del API (F6.19): <api>/deeplink/hit/<id> → hitbosss://hit/<id> (y profile igual).
        fun redirect(url: String) = "hitbosss://" + url.substringAfter("/api/deeplink/")
        mapOf(
            "http://10.0.2.2:3001/api/" to "http://10.0.2.2:3001/api/deeplink/",
            "https://pre.api.hitbosss.com/api/" to "https://pre.api.hitbosss.com/api/deeplink/",
            "https://api.hitbosss.com/api/" to "https://api.hitbosss.com/api/deeplink/",
            // Sin la barra final, igual (sin `/api/` duplicado ni barras de más).
            "https://api.hitbosss.com/api" to "https://api.hitbosss.com/api/deeplink/",
        ).forEach { (base, deeplink) ->
            assertEquals(deeplink + "hit/812", AppLink.hitUrl(812, base))
            assertEquals(deeplink + "profile/aB3dE9", AppLink.profileUrl("aB3dE9", base))
            assertEquals(AppLink.Hit(812), parse(redirect(AppLink.hitUrl(812, base))))
            assertEquals(AppLink.Profile("aB3dE9"), parse(redirect(AppLink.profileUrl("aB3dE9", base))))
        }
        // Por defecto, la del buildType (debug: el Docker local).
        assertEquals("http://10.0.2.2:3001/api/deeplink/hit/812", AppLink.hitUrl(812))
        assertEquals("http://10.0.2.2:3001/api/deeplink/profile/aB3dE9", AppLink.profileUrl("aB3dE9"))
    }

    @Test
    fun `los enlaces de hitbosss_app ya no llevan a nada`() {
        listOf(
            "https://hitbosss.app",
            "https://hitbosss.app/tester",
            "https://hitbosss.app/hit/123",
            "https://hitbosss.app/__/auth/action?mode=resetPassword&oobCode=c0d3",
        ).forEach { url -> assertNull(url, parse(url)) }
    }

    @Test
    fun `savedhits abre Hits pendientes`() {
        assertEquals(AppLink.PendingHits, parse("hitbosss://savedhits"))
    }

    @Test
    fun `grupos, eventos, desconocidos y el perfil sin id abren la app sin destino`() {
        listOf(
            "hitbosss://group/5",
            "hitbosss://event/3",
            "hitbosss://profile",
            "hitbosss://profile/",
            "hitbosss://profile/a/b",
            "hitbosss://ranking",
            "hitbosss://",
        ).forEach { url -> assertNull(url, parse(url)) }
    }

    @Test
    fun `el intent con el que se abre la app trae su enlace salvo si se repite desde Recientes`() {
        val view = Intent(Intent.ACTION_VIEW, Uri.parse("hitbosss://hit/812"))
        assertEquals(AppLink.Hit(812), AppLink.from(view))

        view.addFlags(Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY)
        assertNull(AppLink.from(view))

        assertNull(AppLink.from(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)))
        assertNull(AppLink.from(null as Intent?))
    }

    @Test
    fun `Ver Hit de la notificacion de publicado abre el modal de ese Hit, no desde Recientes`() {
        val viewHit = Intent(Intent.ACTION_MAIN)
            .putExtra(AppLink.EXTRA_PUBLISHED_HIT_ID, 812)
            .putExtra(AppLink.EXTRA_PUBLISHED_CLIENT_HIT_ID, "6F1C2B9E")
        assertEquals(AppLink.PublishedHit(812, "6F1C2B9E"), AppLink.from(viewHit))

        // Sin la copia local (o sin decirla): se pedirá el Hit.
        assertEquals(
            AppLink.PublishedHit(812, null),
            AppLink.from(Intent(Intent.ACTION_MAIN).putExtra(AppLink.EXTRA_PUBLISHED_HIT_ID, 812)),
        )
        // Un id que no vale no es nada.
        assertNull(AppLink.from(Intent(Intent.ACTION_MAIN).putExtra(AppLink.EXTRA_PUBLISHED_HIT_ID, 0)))

        viewHit.addFlags(Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY)
        assertNull(AppLink.from(viewHit))
    }

    @Test
    fun `lo que no es un enlace de la app no hace nada`() {
        assertNull(parse(null))
        assertNull(parse("https://otra.app/tester"))
        assertNull(parse("https://api.hitbosss.com/api/deeplink/hit/1"))
        assertNull(parse("http://hitbosss.app/tester"))
        assertNull(parse("mailto:hola@hitbosss.app"))
        assertNull(parse("tester"))
    }
}
