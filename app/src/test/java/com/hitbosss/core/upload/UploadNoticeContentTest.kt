package com.hitbosss.core.upload

import android.content.res.Resources
import androidx.compose.ui.graphics.toArgb
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hitbosss.R
import com.hitbosss.core.di.NetworkModule
import com.hitbosss.data.remote.dto.v2.HitDetailDto
import com.hitbosss.presentation.designsystem.theme.LightHbColors
import com.hitbosss.testing.OpenApiFixtures
import com.hitbosss.testing.UploadTestKit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * [uploadNoticeContent]: título, texto, progreso, acciones, canal e icono de los 8 estados de la notificación de subida
 * (UPL-NOT.1–5 y LIBRARY «11 · Notifications») con los literales del Figma en español, y los mismos formatos en inglés.
 * Solo suenan (canal de avisos) Hit publicado y Error.
 */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "es-rES")
class UploadNoticeContentTest {

    private val res: Resources get() = ApplicationProvider.getApplicationContext<android.content.Context>().resources

    /** Sentadilla, barra 20 + discos 132,5 = 152,5 kg. */
    private val hit = UploadTestKit.prepared(PendingHitState.Uploading, hitId = 812)
    private val brand = LightHbColors.bgBrand.toArgb()

    @Test
    fun `Subiendo enseña ejercicio y peso, el porcentaje del idioma, la barra y Cancelar`() {
        val content = uploadNoticeContent(UploadNotice.Uploading(hit, 0.656f), res)

        assertEquals("Sentadilla · 152,5 kg", content.title)
        assertEquals("Subiendo tu Hit · 65 %", content.text)
        assertEquals(65, content.progress)
        assertEquals(UploadNoticeAction("Cancelar", UploadNoticeTarget.Cancel), content.action)
        assertEquals(UploadNoticeTarget.OpenApp, content.tap)
        assertEquals(UploadNoticeChannel.Progress, content.channel)
        assertTrue(content.ongoing)
        assertEquals(R.drawable.ic_stat_hitbosss, content.smallIcon)
        assertEquals(brand, content.color)
    }

    @Test
    fun `Sin conexion congela el ultimo porcentaje y sigue fija con Cancelar`() {
        val content = uploadNoticeContent(UploadNotice.WaitingNetwork(hit, 0.65f), res)

        assertEquals("Sentadilla · 152,5 kg", content.title)
        assertEquals("Esperando conexión · 65 %", content.text)
        assertEquals(65, content.progress)
        assertEquals(UploadNoticeTarget.Cancel, content.action?.target)
        assertEquals(UploadNoticeChannel.Progress, content.channel)
        assertTrue(content.ongoing)
    }

    /**
     * F15.34: entre intentos con red (5xx, `RANK_VIDEO_NOT_RECEIVED`, 503 `MAINTENANCE`) la subida espera su reintento:
     * «Reintentando…», fija, con la barra gris en el último % y Cancelar. Sin cifra en el chip (el intento siguiente
     * puede repetir el `PUT` desde 0) y sin cuenta atrás (la hora la decide WorkManager).
     */
    @Test
    fun `Reintentando congela la barra en gris, sigue fija con Cancelar y sin cifra en el chip`() {
        val content = uploadNoticeContent(UploadNotice.Retrying(hit, 0.65f), res)

        assertEquals("Sentadilla · 152,5 kg", content.title)
        assertEquals("Reintentando…", content.text)
        assertEquals(65, content.progress)
        assertEquals(UploadNoticeAction("Cancelar", UploadNoticeTarget.Cancel), content.action)
        assertEquals(UploadNoticeTarget.OpenApp, content.tap)
        assertEquals(UploadNoticeChannel.Progress, content.channel)
        assertTrue(content.ongoing)
        assertEquals(R.drawable.ic_stat_hitbosss, content.smallIcon)
        assertNull(content.chipText)
        assertEquals(LightHbColors.contentTertiary.toArgb(), content.progressColor)
        assertTrue(requestsLiveUpdate(content, sdkInt = 36))
    }

    @Test
    @Config(qualifiers = "en")
    fun `en ingles Reintentando es Retrying`() {
        assertEquals("Retrying…", uploadNoticeContent(UploadNotice.Retrying(hit, 0f), res).text)
    }

    @Test
    fun `el porcentaje va de 0 a 100 hacia abajo y NaN es 0`() {
        assertEquals(0, uploadNoticeContent(UploadNotice.Uploading(hit, 0f), res).progress)
        assertEquals(99, uploadNoticeContent(UploadNotice.Uploading(hit, 0.999f), res).progress)
        assertEquals(100, uploadNoticeContent(UploadNotice.Uploading(hit, 1.4f), res).progress)
        assertEquals(0, uploadNoticeContent(UploadNotice.Uploading(hit, Float.NaN), res).progress)
        assertEquals("Subiendo tu Hit · 0 %", uploadNoticeContent(UploadNotice.Uploading(hit, -1f), res).text)
    }

    @Test
    fun `Hit publicado lleva el puesto y el total del servidor, Ver Hit y no es fija`() {
        val detail = published().copy(position = 1412)
        val content = uploadNoticeContent(UploadNotice.Published(hit.copy(published = detail)), res)

        assertEquals("Hit publicado · Puesto #1.412", content.title)
        assertEquals("Sentadilla · 152,5 kg", content.text)
        assertNull(content.progress)
        assertEquals(UploadNoticeAction("Ver Hit", UploadNoticeTarget.ViewHit(812)), content.action)
        assertEquals(UploadNoticeTarget.ViewHit(812), content.tap)
        assertEquals(UploadNoticeChannel.Alerts, content.channel)
        assertFalse(content.ongoing)
        assertEquals(brand, content.color)
    }

    @Test
    fun `Hit publicado sin puesto ni detalle usa el desglose local y el hitId del pendiente`() {
        val content = uploadNoticeContent(UploadNotice.Published(hit.copy(published = null)), res)

        assertEquals("Hit publicado", content.title)
        assertEquals("Sentadilla · 152,5 kg", content.text)
        assertEquals(UploadNoticeTarget.ViewHit(812), content.action?.target)

        val noId = uploadNoticeContent(UploadNotice.Published(hit.copy(hitId = null, published = null)), res)
        assertNull(noId.action)
        assertEquals(UploadNoticeTarget.OpenApp, noId.tap)
    }

    @Test
    fun `Cancelada no suena, con la S y Ver a Hits pendientes`() {
        val content = uploadNoticeContent(UploadNotice.Cancelled(UploadTestKit.ID), res)

        assertEquals("Subida cancelada", content.title)
        assertEquals("Tu Hit está en Hits pendientes", content.text)
        assertNull(content.progress)
        assertEquals(UploadNoticeAction("Ver", UploadNoticeTarget.PendingHits), content.action)
        assertEquals(UploadNoticeTarget.PendingHits, content.tap)
        assertEquals(UploadNoticeChannel.Progress, content.channel)
        assertFalse(content.ongoing)
        assertEquals(R.drawable.ic_stat_hitbosss, content.smallIcon)
        assertEquals(brand, content.color)
    }

    @Test
    fun `Error sale como aviso con el icono de error en content-error y Ver a Hits pendientes`() {
        val content = uploadNoticeContent(UploadNotice.Failed(UploadTestKit.ID), res)

        assertEquals("No se pudo subir tu Hit", content.title)
        assertEquals("Lo tienes en Hits pendientes", content.text)
        assertNull(content.progress)
        assertEquals(UploadNoticeAction("Ver", UploadNoticeTarget.PendingHits), content.action)
        assertEquals(UploadNoticeChannel.Alerts, content.channel)
        assertFalse(content.ongoing)
        assertEquals(R.drawable.ic_ms_error_o48, content.smallIcon)
        assertEquals(LightHbColors.contentError.toArgb(), content.color)
    }

    @Test
    fun `Preparando lleva ejercicio y peso, la barra a 0 y Cancelar, sin sonar`() {
        val content = uploadNoticeContent(UploadNotice.Preparing(hit), res)

        assertEquals("Sentadilla · 152,5 kg", content.title)
        assertEquals("Preparando tu vídeo", content.text)
        assertEquals(0, content.progress)
        assertEquals(UploadNoticeAction("Cancelar", UploadNoticeTarget.Cancel), content.action)
        assertEquals(UploadNoticeTarget.OpenApp, content.tap)
        assertEquals(UploadNoticeChannel.Progress, content.channel)
        assertTrue(content.ongoing)
        assertEquals(R.drawable.ic_stat_hitbosss, content.smallIcon)
    }

    @Test
    fun `Varios Hits cuenta la tanda con el porcentaje del que sube y Ver abre la app`() {
        val content = uploadNoticeContent(UploadNotice.UploadingMany(hit, 0.404f, index = 1, total = 2), res)

        assertEquals("Subiendo 2 Hits", content.title)
        assertEquals("1 de 2 · 40 %", content.text)
        assertEquals(40, content.progress)
        assertEquals(UploadNoticeAction("Ver", UploadNoticeTarget.OpenApp), content.action)
        assertEquals(UploadNoticeTarget.OpenApp, content.tap)
        assertEquals(UploadNoticeChannel.Progress, content.channel)
        assertTrue(content.ongoing)
        assertEquals(brand, content.color)
    }

    @Test
    fun `Detenida pide abrir la app, sin barra, sin sonar y no es fija`() {
        val content = uploadNoticeContent(UploadNotice.Stopped(UploadTestKit.ID), res)

        assertEquals("Subida detenida", content.title)
        assertEquals("Abre HitBosss para continuar", content.text)
        assertNull(content.progress)
        assertEquals(UploadNoticeAction("Abrir", UploadNoticeTarget.OpenApp), content.action)
        assertEquals(UploadNoticeTarget.OpenApp, content.tap)
        assertEquals(UploadNoticeChannel.Progress, content.channel)
        assertFalse(content.ongoing)
        assertEquals(R.drawable.ic_stat_hitbosss, content.smallIcon)
        assertEquals(brand, content.color)
    }

    @Test
    fun `en libras el peso va en lbs`() {
        val imperial = hit.copy(unit = "imperial", load = listOf(PendingLoad("bar", 45.0), PendingLoad("plates", 290.5)))

        assertEquals("Sentadilla · 335,5 lbs", uploadNoticeContent(UploadNotice.Uploading(imperial, 0f), res).title)
    }

    @Test
    @Config(qualifiers = "en")
    fun `en ingles los mismos formatos con las cifras del ingles`() {
        val uploading = uploadNoticeContent(UploadNotice.Uploading(hit, 0.65f), res)
        assertEquals("Squat · 152.5 kg", uploading.title)
        assertEquals("Uploading your Hit · 65%", uploading.text)

        val published = uploadNoticeContent(UploadNotice.Published(hit.copy(published = published().copy(position = 1412))), res)
        assertEquals("Hit published · Rank #1,412", published.title)

        assertEquals("Preparing your video", uploadNoticeContent(UploadNotice.Preparing(hit), res).text)
        val many = uploadNoticeContent(UploadNotice.UploadingMany(hit, 0.4f, index = 2, total = 3), res)
        assertEquals("Uploading 3 Hits", many.title)
        assertEquals("2 of 3 · 40%", many.text)
        val stopped = uploadNoticeContent(UploadNotice.Stopped(UploadTestKit.ID), res)
        assertEquals("Upload stopped", stopped.title)
        assertEquals("Open HitBosss to continue", stopped.text)
        assertEquals("Open", stopped.action?.label)
    }

    @Test
    fun `Subiendo y Varios Hits llevan el porcentaje corto en el chip y la barra en rojo de marca`() {
        val uploading = uploadNoticeContent(UploadNotice.Uploading(hit, 0.656f), res)
        assertEquals("65 %", uploading.chipText)
        assertEquals(brand, uploading.progressColor)

        val many = uploadNoticeContent(UploadNotice.UploadingMany(hit, 0.404f, index = 1, total = 2), res)
        assertEquals("40 %", many.chipText)
        assertEquals(brand, many.progressColor)
    }

    @Test
    fun `Preparando pide la Live Update pero sin cifra en el chip`() {
        val preparing = uploadNoticeContent(UploadNotice.Preparing(hit), res)

        assertNull(preparing.chipText)
        assertEquals(brand, preparing.progressColor)
        assertTrue(requestsLiveUpdate(preparing, sdkInt = 36))
    }

    @Test
    fun `Sin conexion lleva el chip con el porcentaje congelado y la barra gris`() {
        val content = uploadNoticeContent(UploadNotice.WaitingNetwork(hit, 0.65f), res)

        assertEquals("65 %", content.chipText)
        assertEquals(LightHbColors.contentTertiary.toArgb(), content.progressColor)
    }

    @Test
    fun `los estados finales no llevan chip`() {
        val finals = listOf(
            UploadNotice.Published(hit.copy(published = published())),
            UploadNotice.Cancelled(UploadTestKit.ID),
            UploadNotice.Stopped(UploadTestKit.ID),
            UploadNotice.Failed(UploadTestKit.ID),
        )
        finals.forEach { assertNull(it.toString(), uploadNoticeContent(it, res).chipText) }
    }

    @Test
    fun `solo se pide la Live Update en Android 16 y con la subida en curso`() {
        val uploading = uploadNoticeContent(UploadNotice.Uploading(hit, 0.65f), res)
        val waiting = uploadNoticeContent(UploadNotice.WaitingNetwork(hit, 0.65f), res)
        val published = uploadNoticeContent(UploadNotice.Published(hit.copy(published = published())), res)
        val stopped = uploadNoticeContent(UploadNotice.Stopped(UploadTestKit.ID), res)

        assertTrue(requestsLiveUpdate(uploading, sdkInt = 36))
        assertTrue(requestsLiveUpdate(waiting, sdkInt = 37))
        assertFalse(requestsLiveUpdate(uploading, sdkInt = 35))
        assertFalse(requestsLiveUpdate(published, sdkInt = 36))
        assertFalse(requestsLiveUpdate(stopped, sdkInt = 36))
    }

    @Test
    @Config(qualifiers = "en")
    fun `en ingles el chip lleva el porcentaje del ingles`() {
        assertEquals("65%", uploadNoticeContent(UploadNotice.Uploading(hit, 0.65f), res).chipText)
    }

    private fun published(): HitDetailDto =
        NetworkModule.provideJson().decodeFromString(OpenApiFixtures.read("completeHit.200.published.json"))
}
