package com.hitbosss.presentation.feature.forceupdate

import android.app.Application
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.ResolveInfo
import androidx.activity.ComponentActivity
import androidx.core.net.toUri
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf

/**
 * El botón de la actualización obligatoria abre la ficha de la app en Google Play (`market://`); sin la tienda, la web
 * de Play; sin nada que lo abra, no falla. Con `checkActivities`, Robolectric lanza `ActivityNotFoundException` como un
 * móvil cuando nadie atiende el intent.
 */
@RunWith(AndroidJUnit4::class)
class StoreListingTest {

    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
    private val market = "market://details?id=${app.packageName}"
    private val web = "https://play.google.com/store/apps/details?id=${app.packageName}"

    @Before
    fun setUp() = shadowOf(app).checkActivities(true)

    private fun handledBy(uri: String, packageName: String) {
        val info = ResolveInfo().apply {
            activityInfo = ActivityInfo().apply {
                this.packageName = packageName
                name = "$packageName.Main"
            }
        }
        shadowOf(app.packageManager).addResolveInfoForIntent(Intent(Intent.ACTION_VIEW, uri.toUri()), info)
    }

    @Test
    fun `con la tienda abre la ficha de la app en Play`() {
        handledBy(market, "com.android.vending")
        handledBy(web, "com.android.chrome")

        activity.openStoreListing()

        assertEquals(market, shadowOf(activity).nextStartedActivity.dataString)
    }

    @Test
    fun `sin la tienda abre la web de Play`() {
        handledBy(web, "com.android.chrome")

        activity.openStoreListing()

        assertEquals(web, shadowOf(activity).nextStartedActivity.dataString)
    }

    @Test
    fun `sin tienda ni navegador no hace nada y no falla`() {
        activity.openStoreListing()

        assertNull(shadowOf(activity).nextStartedActivity)
    }
}
