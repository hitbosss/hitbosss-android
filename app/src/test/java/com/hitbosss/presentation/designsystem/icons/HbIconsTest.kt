package com.hitbosss.presentation.designsystem.icons

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hitbosss.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.lang.reflect.Modifier
import kotlin.math.roundToInt

/**
 * Iconos y marca de la 4.0 (foundations.md §4–§5): `HbIcons` cubre la tabla de equivalencias y todos los vectores
 * generados, cada uno es un vector de 24 dp, y el icono del launcher y el de notificación son los de B43.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
class HbIconsTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    /** Los `@DrawableRes` de un objeto de accesos (`HbIcons`, `HbBrand`), por nombre de propiedad. */
    private fun resourcesOf(owner: Any): Map<String, Int> =
        owner.javaClass.declaredFields
            // `$stable` lo añade el compilador de Compose.
            .filter { Modifier.isStatic(it.modifiers) && it.type == Int::class.javaPrimitiveType && !it.name.startsWith("$") }
            .associate { field -> field.isAccessible = true; field.name to field.getInt(null) }

    private fun entryName(id: Int) = context.resources.getResourceEntryName(id)

    private fun dp(value: Int) = (value * context.resources.displayMetrics.density).roundToInt()

    @Test
    fun `la tabla de equivalencias tiene los 85 conceptos del Figma en sus tres columnas`() {
        assertEquals(listOf(29, 27, 29), equivalenceColumns.map { it.size })
        val concepts = equivalenceColumns.flatten().map { it.concept }
        assertEquals(85, concepts.toSet().size)
        assertEquals(40, mostUsedIcons.size)
    }

    @Test
    fun `HbIcons son exactamente los vectores ic_ms e ic_hb de res`() {
        val drawableDir = File("src/main/res/drawable")
        assertTrue("No se encuentra $drawableDir (los tests corren desde app/)", drawableDir.isDirectory)
        val files = drawableDir.list().orEmpty()
            .filter { it.startsWith("ic_ms_") || it.startsWith("ic_hb_") }
            .map { it.removeSuffix(".xml") }
            .toSet()

        val accessors = resourcesOf(HbIcons).values.map(::entryName).toSet()

        assertEquals(files, accessors)
        assertEquals(86, accessors.size)
    }

    @Test
    fun `las laminas ensenan todos los HbIcons`() {
        val shown = equivalenceColumns.flatten().map { it.icon } + outlineOnlyIcons.map { it.second }

        assertEquals(resourcesOf(HbIcons).values.toSet(), shown.toSet())
    }

    @Test
    fun `cada icono y pieza de marca de 24 dp es un vector de 24 dp`() {
        val all = resourcesOf(HbIcons) + resourcesOf(HbBrand).filterKeys { it != "Lift" && it != "Wordmark" }
        all.forEach { (name, id) ->
            val drawable: Drawable = checkNotNull(context.getDrawable(id)) { name }
            assertEquals("$name ancho", dp(24), drawable.intrinsicWidth)
            assertEquals("$name alto", dp(24), drawable.intrinsicHeight)
        }
        val lift = checkNotNull(context.getDrawable(HbBrand.Lift))
        assertEquals(dp(40), lift.intrinsicWidth)
        val wordmark = checkNotNull(context.getDrawable(HbBrand.Wordmark))
        assertEquals(dp(255), wordmark.intrinsicWidth)
        assertEquals(dp(38), wordmark.intrinsicHeight)
    }

    @Test
    fun `el icono de notificacion es una silueta blanca`() {
        val xml = File("src/main/res/drawable/${entryName(HbBrand.NotificationIcon)}.xml").readText()
        val colors = Regex("""android:fillColor="(#[0-9A-Fa-f]+)"""").findAll(xml).map { it.groupValues[1] }.toList()

        assertTrue(colors.isNotEmpty())
        assertTrue("Colores: $colors", colors.all { it.equals("#FFFFFF", ignoreCase = true) })
    }

    @Test
    fun `el launcher es un adaptive icon rojo con el isotipo blanco y capa monocroma`() {
        val icon = context.getDrawable(R.mipmap.ic_launcher) as AdaptiveIconDrawable
        val round = context.getDrawable(R.mipmap.ic_launcher_round) as AdaptiveIconDrawable

        listOf(icon, round).forEach {
            assertNotNull("capa monocroma (Android 13+)", it.monochrome)
            // Centro del lienzo de 108 dp: el fondo es bg/brand y el isotipo pasa por el centro.
            assertEquals(0xFFE00038.toInt(), centerPixel(it.background))
            assertEquals(0xFFFFFFFF.toInt(), centerPixel(it.foreground))
        }
    }

    private fun centerPixel(drawable: Drawable): Int {
        val size = dp(108)
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        drawable.setBounds(0, 0, size, size)
        drawable.draw(Canvas(bitmap))
        return bitmap.getPixel(size / 2, size / 2)
    }
}
