package com.hitbosss.presentation.feature.auth

import android.app.Application
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf

/**
 * La foto de la ficha (LOG-06.5) en un móvil sin app que atienda la cámara o el selector de fotos (la cámara no es
 * obligatoria en el manifiesto): [launchOrElse] avisa en vez de dejar que `ActivityNotFoundException` cierre la app. Con
 * `checkActivities`, Robolectric lanza la excepción como un móvil cuando nadie atiende el intent.
 */
@RunWith(AndroidJUnit4::class)
class PhotoLaunchTest {

    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
    private val camera = activity.activityResultRegistry.register("camera", ActivityResultContracts.TakePicture()) {}
    private val gallery = activity.activityResultRegistry.register("gallery", ActivityResultContracts.PickVisualMedia()) {}
    private val target = Uri.parse("content://com.hitbosss.fileprovider/profile_setup/camera.jpg")

    @Test
    fun `sin app de camara ni selector avisa en vez de cerrar la app`() {
        shadowOf(app).checkActivities(true)
        var missing = 0

        camera.launchOrElse(target) { missing++ }
        gallery.launchOrElse(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) { missing++ }

        assertEquals(2, missing)
    }

    @Test
    fun `con una app que la atiende abre la camara sin avisar`() {
        var missing = false

        camera.launchOrElse(target) { missing = true }

        assertFalse(missing)
        assertTrue(shadowOf(activity).nextStartedActivityForResult.intent.action == "android.media.action.IMAGE_CAPTURE")
    }
}
