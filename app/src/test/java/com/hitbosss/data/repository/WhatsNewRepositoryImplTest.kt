package com.hitbosss.data.repository

import android.content.Context
import android.content.pm.PackageInfo
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hitbosss.domain.model.WhatsNew
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf

/**
 * La regla de las novedades en el móvil (B16): instalación nueva frente a actualización con lo que dice el sistema
 * (`firstInstallTime`/`lastUpdateTime`, cambiados con el `PackageManager` de Robolectric), una vez por versión y
 * recordada entre arranques (otra instancia del repositorio = otro arranque).
 */
@RunWith(AndroidJUnit4::class)
class WhatsNewRepositoryImplTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()

    /** La app instalada como [versionName]: [updatedAt] distinto de [installedAt] = actualizada desde otra versión. */
    private fun installed(versionName: String, installedAt: Long, updatedAt: Long = installedAt) {
        @Suppress("DEPRECATION")
        val info: PackageInfo = context.packageManager.getPackageInfo(context.packageName, 0)
        info.versionName = versionName
        info.firstInstallTime = installedAt
        info.lastUpdateTime = updatedAt
        shadowOf(context.packageManager).installPackage(info)
    }

    /** Un arranque de la app: el splash fija la instalación y el Ranking pregunta. */
    private fun launch(): WhatsNewRepositoryImpl = WhatsNewRepositoryImpl(context).also { it.recordInstall() }

    @Test
    fun `instalacion nueva no la ve ni al actualizar despues a otra version sin novedad nueva`() {
        installed("4.0.0", installedAt = 1_000)
        assertNull(launch().pending())

        installed("4.0.1", installedAt = 1_000, updatedAt = 9_000)
        assertNull(launch().pending())
    }

    @Test
    fun `instalacion nueva que se actualiza antes de llegar al Ranking sigue siendo nueva`() {
        installed("4.0.0", installedAt = 1_000)
        launch() // primer arranque: Acceso, sin entrar

        installed("4.0.2", installedAt = 1_000, updatedAt = 9_000)
        assertNull(WhatsNewRepositoryImpl(context).pending())
    }

    @Test
    fun `actualizacion desde la 3x la ve y la segunda apertura ya no`() {
        installed("4.0.0", installedAt = 1_000, updatedAt = 9_000)
        val first = launch()
        assertEquals(WhatsNew.Progress, first.pending())

        first.markSeen()

        assertNull(launch().pending())
    }

    @Test
    fun `si no la cierra vuelve a salir en el siguiente arranque`() {
        installed("4.0.0", installedAt = 1_000, updatedAt = 9_000)
        assertEquals(WhatsNew.Progress, launch().pending())

        assertEquals(WhatsNew.Progress, launch().pending())
    }

    @Test
    fun `una version anterior a la novedad no la ve y al actualizar a la 4_0 si`() {
        installed("3.0.2", installedAt = 1_000, updatedAt = 5_000)
        assertNull(launch().pending())

        installed("4.0.0", installedAt = 1_000, updatedAt = 9_000)
        assertEquals(WhatsNew.Progress, launch().pending())
    }

    @Test
    fun `instalada de cero en una version anterior y actualizada a la 4_0 la ve`() {
        installed("3.0.2", installedAt = 1_000)
        assertNull(launch().pending())

        installed("4.0.0", installedAt = 1_000, updatedAt = 9_000)
        assertEquals(WhatsNew.Progress, launch().pending())
    }

    @Test
    fun `vista en una version no vuelve en la siguiente`() {
        installed("4.0.0", installedAt = 1_000, updatedAt = 9_000)
        launch().markSeen()

        installed("4.0.1", installedAt = 1_000, updatedAt = 12_000)
        assertNull(launch().pending())
    }
}
