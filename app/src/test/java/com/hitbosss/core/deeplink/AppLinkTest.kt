package com.hitbosss.core.deeplink

import android.content.Intent
import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Enlaces que abre la app (F2.4, A17): `https://hitbosss.app/<usuario>` (el nombre tal cual, B11, también los antiguos
 * fuera de D14), `…/hit/<id>` (provisional), el resto de `hitbosss.app` → Ranking, y los `hitbosss://` de la 3.x. Con
 * el `Uri` de Android (Robolectric), el mismo que llega en el intent.
 */
@RunWith(AndroidJUnit4::class)
class AppLinkTest {

    private fun parse(url: String?): AppLink? = AppLink.from(url?.let(Uri::parse))

    @Test
    fun `el enlace de un perfil lleva el nombre de usuario`() {
        assertEquals(AppLink.Profile("tester"), parse("https://hitbosss.app/tester"))
        assertEquals(AppLink.Profile("marcos.vidal_82"), parse("https://hitbosss.app/marcos.vidal_82"))
    }

    @Test
    fun `el nombre de usuario va exacto, con sus mayusculas`() {
        assertEquals(AppLink.Profile("Marcos_82"), parse("https://hitbosss.app/Marcos_82"))
        assertEquals(AppLink.Profile("MARCOS_VIDAL"), parse("https://hitbosss.app/MARCOS_VIDAL"))
    }

    @Test
    fun `la barra final, la query y el fragmento no cambian el perfil`() {
        assertEquals(AppLink.Profile("Marcos_82"), parse("https://hitbosss.app/Marcos_82/"))
        assertEquals(AppLink.Profile("Marcos_82"), parse("https://hitbosss.app/Marcos_82?utm_source=whatsapp#arriba"))
    }

    @Test
    fun `el nombre llega descodificado`() {
        assertEquals(AppLink.Profile("marcos_vidal"), parse("https://hitbosss.app/marcos%5Fvidal"))
    }

    @Test
    fun `el dominio no distingue mayusculas`() {
        assertEquals(AppLink.Profile("tester"), parse("https://HitBosss.App/tester"))
    }

    @Test
    fun `el enlace de un Hit lleva su id`() {
        assertEquals(AppLink.Hit(123), parse("https://hitbosss.app/hit/123"))
        assertEquals(AppLink.Hit(7), parse("https://hitbosss.app/hit/7/?utm_source=whatsapp"))
        // El que copia «Compartir Hit» (F15.13a) se abre como ese mismo Hit.
        assertEquals("https://hitbosss.app/hit/812", AppLink.hitUrl(812))
        assertEquals(AppLink.Hit(812), parse(AppLink.hitUrl(812)))
    }

    @Test
    fun `hit solo es el perfil de un usuario que se llama asi`() {
        assertEquals(AppLink.Profile("hit"), parse("https://hitbosss.app/hit"))
    }

    @Test
    fun `un nombre fuera del formato D14 tambien es un perfil, tal cual`() {
        // Hay nombres antiguos fuera de D14 y el API los busca sin validar el formato (si no existe, USER_NOT_FOUND).
        mapOf(
            "https://hitbosss.app/marcos-vidal" to "marcos-vidal",
            "https://hitbosss.app/_marcos" to "_marcos",
            "https://hitbosss.app/marcos." to "marcos.",
            "https://hitbosss.app/marcos__vidal" to "marcos__vidal",
            "https://hitbosss.app/marcos%20vidal" to "marcos vidal",
            "https://hitbosss.app/ab" to "ab",
            "https://hitbosss.app/abcdefghijklmnopq" to "abcdefghijklmnopq",
            "https://hitbosss.app/Old..Name" to "Old..Name",
            "https://hitbosss.app/marcos%2541" to "marcos%41", // se descodifica una sola vez
            "https://hitbosss.app/Jos%C3%A9" to "José",
            "https://hitbosss.app/José" to "José",
            "https://hitbosss.app/" + "a".repeat(64) to "a".repeat(64),
        ).forEach { (url, username) -> assertEquals(url, AppLink.Profile(username), parse(url)) }
    }

    @Test
    fun `las rutas desconocidas de hitbosss_app llevan a Ranking`() {
        listOf(
            "https://hitbosss.app",
            "https://hitbosss.app/",
            "https://hitbosss.app/hit/abc",
            "https://hitbosss.app/hit/0",
            "https://hitbosss.app/hit/-4",
            "https://hitbosss.app/hit/+4",
            "https://hitbosss.app/hit/99999999999",
            "https://hitbosss.app/hit/12/extra",
            "https://hitbosss.app/Hit/12",
            "https://hitbosss.app/invita/marcos_vidal",
            "https://hitbosss.app/.well-known/assetlinks.json",
            // Un segmento que no puede ser un nombre: vacío, `.`/`..`, con `/` (de `%2F`), con control o demasiado largo.
            "https://hitbosss.app/%20",
            "https://hitbosss.app/.",
            "https://hitbosss.app/..",
            "https://hitbosss.app/a%2Fb",
            "https://hitbosss.app/marcos%0Avidal",
            "https://hitbosss.app/marcos%00",
            "https://hitbosss.app/" + "a".repeat(65),
        ).forEach { url -> assertEquals(url, AppLink.Ranking, parse(url)) }
    }

    /** F3.5 (B13, GA-LINKS): el enlace del correo de Firebase, con la ruta que tenga la plantilla. */
    @Test
    fun `el enlace de recuperar contrasena de Firebase lleva su codigo`() {
        assertEquals(
            AppLink.ResetPassword("AbC-123_x"),
            parse("https://hitbosss.app/__/auth/action?mode=resetPassword&oobCode=AbC-123_x&apiKey=k&lang=es"),
        )
        assertEquals(AppLink.ResetPassword("c0d3"), parse("https://hitbosss.app/?oobCode=c0d3&mode=resetPassword"))
        assertEquals(AppLink.ResetPassword("c0d3"), parse("https://hitbosss.app/tester?mode=resetPassword&oobCode=c0d3"))
        assertEquals(AppLink.ResetPassword("a+b/c="), parse("https://hitbosss.app/accion?mode=resetPassword&oobCode=a%2Bb%2Fc%3D"))
    }

    @Test
    fun `otros enlaces de Firebase o sin codigo siguen las reglas de siempre`() {
        assertEquals(AppLink.Ranking, parse("https://hitbosss.app/__/auth/action?mode=verifyEmail&oobCode=c0d3"))
        assertEquals(AppLink.Ranking, parse("https://hitbosss.app/__/auth/action?mode=resetPassword"))
        assertEquals(AppLink.Ranking, parse("https://hitbosss.app/__/auth/action?mode=resetPassword&oobCode="))
        assertEquals(AppLink.Profile("tester"), parse("https://hitbosss.app/tester?oobCode=c0d3"))
        assertNull(parse("https://hitbosss-app.firebaseapp.com/__/auth/action?mode=resetPassword&oobCode=c0d3"))
    }

    @Test
    fun `el codigo no sale al imprimir el enlace`() {
        assertEquals("ResetPassword", AppLink.ResetPassword("secreto").toString())
    }

    @Test
    fun `los enlaces de la 3x abren Hits pendientes y el perfil por id`() {
        assertEquals(AppLink.PendingHits, parse("hitbosss://savedhits"))
        assertEquals(AppLink.LegacyProfile("aB3dE9"), parse("hitbosss://profile/aB3dE9"))
    }

    @Test
    fun `los hitbosss desconocidos o sin id llevan a Ranking`() {
        assertEquals(AppLink.Ranking, parse("hitbosss://profile"))
        assertEquals(AppLink.Ranking, parse("hitbosss://group/5"))
        assertEquals(AppLink.Ranking, parse("hitbosss://"))
    }

    @Test
    fun `el intent con el que se abre la app trae su enlace salvo si se repite desde Recientes`() {
        val view = Intent(Intent.ACTION_VIEW, Uri.parse("https://hitbosss.app/Marcos_82"))
        assertEquals(AppLink.Profile("Marcos_82"), AppLink.from(view))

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
        assertNull(parse("https://www.hitbosss.app/tester"))
        assertNull(parse("http://hitbosss.app/tester"))
        assertNull(parse("mailto:hola@hitbosss.app"))
        assertNull(parse("tester"))
    }
}
