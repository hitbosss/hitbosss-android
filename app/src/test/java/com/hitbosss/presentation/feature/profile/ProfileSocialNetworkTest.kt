package com.hitbosss.presentation.feature.profile

import com.hitbosss.presentation.designsystem.components.HbSocialNetwork
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Red del perfil por el `name` del API: las 9, sin mayúsculas ni espacios, `twitter` = X; WhatsApp y otras, fuera (D3). */
class ProfileSocialNetworkTest {

    @Test
    fun `las 9 redes del API tienen su logo`() {
        val names = listOf("instagram", "tiktok", "facebook", "x", "youtube", "strava", "threads", "snapchat", "telegram")
        val expected = listOf(
            HbSocialNetwork.Instagram, HbSocialNetwork.TikTok, HbSocialNetwork.Facebook, HbSocialNetwork.X,
            HbSocialNetwork.YouTube, HbSocialNetwork.Strava, HbSocialNetwork.Threads, HbSocialNetwork.Snapchat,
            HbSocialNetwork.Telegram,
        )
        assertEquals(expected, names.map(::profileSocialNetwork))
    }

    @Test
    fun `sin distinguir mayusculas ni espacios y twitter es X`() {
        assertEquals(HbSocialNetwork.Instagram, profileSocialNetwork(" Instagram "))
        assertEquals(HbSocialNetwork.X, profileSocialNetwork("Twitter"))
    }

    @Test
    fun `WhatsApp no es red del perfil y un nombre desconocido no se pinta`() {
        assertNull(profileSocialNetwork("whatsapp"))
        assertNull(profileSocialNetwork("myspace"))
        assertNull(profileSocialNetwork(""))
    }
}
