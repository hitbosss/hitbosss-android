package com.hitbosss.presentation.feature.hit.share

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hitbosss.domain.model.Weight
import com.hitbosss.domain.model.WeightUnit
import com.hitbosss.presentation.designsystem.HbTestImages
import com.hitbosss.presentation.feature.hit.figmaHit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.ZoneOffset
import java.util.Locale

/**
 * Los datos de cada imagen de Compartir Hit (F15.13c): los de la tarjeta de Épico, con lo que falta sin pintar (sin
 * puesto, sin total, sin nivel), las tarjetas con avatar, nivel y etiqueta y Minimal sin ninguno de los tres, y las
 * cifras en la unidad del Hit (imperial).
 */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "es-rES")
class ShareHitImageContentTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val es = Locale.forLanguageTag("es-ES")

    private fun content(format: ShareHitImageFormat, hit: com.hitbosss.domain.model.HitDetail = figmaHit(), total: Int? = 10_482) =
        ShareHitImageContent.from(context, format, hit, total, es, ZoneOffset.UTC)

    @Test
    fun `la tarjeta lleva avatar, nivel, etiqueta, HitPoints y el puesto de N`() {
        listOf(ShareHitImageFormat.DarkCard, ShareHitImageFormat.LightCard).forEach { format ->
            val card = content(format)
            assertEquals("marcos_vidal", card.username)
            assertEquals(HbTestImages.PHOTO, card.photoUrl)
            // 1.700.000.000 s = 14 nov 2023 (UTC); el mes sin el punto de CLDR.
            assertEquals("14 nov 2023", card.date)
            assertEquals("Avanzado", card.level)
            assertEquals("Sentadilla", card.exercise)
            assertEquals("152,5", card.weight)
            assertEquals("kg", card.unit)
            // Sin marca anterior (`improvement` nulo): «Nuevo récord» (B51).
            assertEquals("Nuevo récord", card.tag)
            assertEquals("90,2", card.hitPoints)
            assertEquals(16, card.position)
            assertEquals("#16", card.positionText)
            assertNull(card.medal)
            assertEquals("de 10.482", card.ofTotal)
            assertEquals("10.482", card.totalNumber)
            assertEquals(listOf("Demuestra", "Compite", "Mejora"), card.motto)
        }
    }

    @Test
    fun `Minimal no lleva avatar, nivel ni etiqueta`() {
        val minimal = content(ShareHitImageFormat.Minimal)
        assertNull(minimal.photoUrl)
        assertNull(minimal.level)
        assertNull(minimal.tag)
        assertEquals("marcos_vidal", minimal.username)
        assertEquals("152,5", minimal.weight)
        assertEquals("90,2", minimal.hitPoints)
        assertEquals("#16", minimal.positionText)
        assertEquals("de 10.482", minimal.ofTotal)
    }

    @Test
    fun `sin puesto no hay ranking ni total`() {
        ShareHitImageFormat.entries.forEach { format ->
            val image = content(format, figmaHit().copy(position = null))
            assertNull(image.position)
            assertNull(image.positionText)
            assertNull(image.medal)
            assertNull(image.ofTotal)
            assertEquals("90,2", image.hitPoints)
        }
    }

    @Test
    fun `sin total el puesto va sin de N`() {
        val card = content(ShareHitImageFormat.DarkCard, total = null)
        assertEquals("#16", card.positionText)
        assertNull(card.ofTotal)
        assertNull(card.totalNumber)
    }

    @Test
    fun `sin nivel la tarjeta no lo pinta`() {
        val card = content(ShareHitImageFormat.LightCard, figmaHit().copy(levelWeight = null))
        assertNull(card.level)
    }

    @Test
    fun `del 1 al 3 lleva medalla`() {
        assertEquals(ShareHitMedal.Gold, content(ShareHitImageFormat.DarkCard, figmaHit().copy(position = 1)).medal)
        assertEquals(ShareHitMedal.Silver, content(ShareHitImageFormat.DarkCard, figmaHit().copy(position = 2)).medal)
        assertEquals(ShareHitMedal.Bronze, content(ShareHitImageFormat.Minimal, figmaHit().copy(position = 3)).medal)
    }

    @Test
    fun `en imperial el peso y la mejora van en lbs`() {
        val hit = figmaHit().copy(total = Weight(336.2, WeightUnit.Lbs), improvement = Weight(10.0, WeightUnit.Lbs))
        val card = content(ShareHitImageFormat.DarkCard, hit)
        assertEquals("336,2", card.weight)
        assertEquals("lbs", card.unit)
        assertEquals("Superas tu récord · +10 lbs", card.tag)
        val minimal = content(ShareHitImageFormat.Minimal, hit)
        assertEquals("336,2", minimal.weight)
        assertEquals("lbs", minimal.unit)
    }

    @Test
    fun `sin mejora sobre la marca no hay etiqueta`() {
        val card = content(ShareHitImageFormat.DarkCard, figmaHit().copy(improvement = Weight(0.0, WeightUnit.Kg)))
        assertNull(card.tag)
    }

    @Test
    fun `sin foto el avatar va sin url`() {
        val hit = figmaHit().let { it.copy(user = it.user.copy(ref = it.user.ref.copy(profilePic = null))) }
        assertNull(content(ShareHitImageFormat.DarkCard, hit).photoUrl)
    }
}
