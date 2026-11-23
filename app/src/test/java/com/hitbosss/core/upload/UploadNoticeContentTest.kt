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
 * [uploadNoticeContent]: título, texto, progreso, acciones, canal e icono de los 5 estados de la notificación de subida
 * (UPL-NOT.1–5) con los literales del Figma en español, y los mismos formatos en inglés.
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
        assertEquals(UploadNoticeChannel.Progress, content.channel)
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
    fun `Cancelada sale como aviso con la S y Ver a Hits pendientes`() {
        val content = uploadNoticeContent(UploadNotice.Cancelled(UploadTestKit.ID), res)

        assertEquals("Subida cancelada", content.title)
        assertEquals("Tu Hit está en Hits pendientes", content.text)
        assertNull(content.progress)
        assertEquals(UploadNoticeAction("Ver", UploadNoticeTarget.PendingHits), content.action)
        assertEquals(UploadNoticeTarget.PendingHits, content.tap)
        assertEquals(UploadNoticeChannel.Alerts, content.channel)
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
    }

    private fun published(): HitDetailDto =
        NetworkModule.provideJson().decodeFromString(OpenApiFixtures.read("completeHit.200.published.json"))
}
