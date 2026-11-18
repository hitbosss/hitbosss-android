package com.hitbosss.presentation.designsystem

import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import com.hitbosss.presentation.designsystem.theme.HbBorder
import com.hitbosss.presentation.designsystem.theme.HbRadius
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme

/** Estado de interacción que dibuja una hoja de variantes del Figma (columnas Default · Pressed · Disabled · Focused). */
internal enum class Shown { Default, Pressed, Disabled, Focused }

/**
 * Fuente de interacción que deja el componente en el estado [shown], como lo pinta el Figma: Pressed = pulsación
 * mantenida en la esquina superior izquierda (con su ripple), Focused = foco de teclado.
 */
@Composable
internal fun rememberShownInteraction(shown: Shown): MutableInteractionSource {
    val source = remember { MutableInteractionSource() }
    LaunchedEffect(shown) {
        // Un frame de espera: la fuente no guarda lo emitido y el componente y su ripple se suscriben en sus efectos.
        withFrameNanos { }
        when (shown) {
            Shown.Pressed -> source.emit(PressInteraction.Press(Offset.Zero))
            Shown.Focused -> source.emit(FocusInteraction.Focus())
            Shown.Default, Shown.Disabled -> Unit
        }
    }
    return source
}

internal const val SHEET = "sheet"

/**
 * Lienzo de [width] × [height] dp con `bg/canvas` para colocar las variantes en las mismas coordenadas (pt) que la hoja
 * del Figma. Sin la reserva de 48 dp de zona táctil, para que cada componente ocupe su caja visual (la zona táctil se
 * prueba aparte).
 */
@Composable
internal fun HbSheet(width: Dp, height: Dp, content: @Composable BoxScope.() -> Unit) {
    HbTheme {
        CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
            Box(Modifier.testTag(SHEET).size(width, height).background(HbTheme.colors.bgCanvas), content = content)
        }
    }
}

/** Coloca [content] en (x, y) del lienzo. */
@Composable
internal fun At(x: Number, y: Number, content: @Composable () -> Unit) {
    Box(Modifier.offset(x.toFloat().dp, y.toFloat().dp)) { content() }
}

/**
 * Tarjeta «Light»/«Dark» de las secciones 04 de las fichas: borde 1 `border/default`, radio md, rótulo Label/S/SemiBold
 * `content/tertiary` con la tinta a (26, 30) del borde exterior, como en las fichas. [width] × [height] incluye el
 * borde.
 */
@Composable
internal fun BoxScope.ThemeCard(width: Dp, height: Dp, label: String) {
    val colors = HbTheme.colors
    val shape = RoundedCornerShape(HbRadius.md)
    Box(Modifier.size(width, height).background(colors.bgCanvas, shape).border(HbBorder.thin, colors.borderDefault, shape))
    At(LABEL_X, LABEL_Y) {
        HbText(label, HbTheme.type.labelSSemiBold, color = colors.contentTertiary)
    }
}

private const val LABEL_X = 26
private const val LABEL_Y = 25.5f

/**
 * Tamaño de letra del sistema [scale] con escalado no lineal (Android 14+), como en Ajustes › Tamaño de fuente.
 *
 * Solo cambia `LocalDensity` en la composición donde se llama. **No sirve para lo que vive en otra ventana**
 * (`Dialog`, `ModalBottomSheet`, `Popup`: [com.hitbosss.presentation.designsystem.components.HbDialog],
 * `HbModalSheet`, el visor de foto): su `AndroidComposeView` vuelve a fijar `LocalDensity` con la configuración de su
 * ventana y sale a escala 1. Para esas capturas, `@Config(qualifiers = …, fontScale = 2f)` en el test.
 */
@Composable
internal fun HbFontScale(scale: Float, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val density = remember(scale) {
        val config = Configuration(context.resources.configuration).apply { fontScale = scale }
        Density(context.createConfigurationContext(config))
    }
    CompositionLocalProvider(LocalDensity provides density, content = content)
}

/**
 * Captura de [HbSheet] con el **reloj congelado** a [atMillis] ms del primer frame (animaciones infinitas como el
 * Spinner o el brillo del Skeleton en un fotograma fijo). `captureToImage` no termina con el reloj parado: se pinta la
 * vista raíz en un `Bitmap`, se recorta al lienzo (en (0, 0)) y se guarda con Roborazzi con el nombre del test. La
 * ventana (qualifiers) tiene que ser al menos del tamaño del lienzo.
 */
internal fun AndroidComposeTestRule<*, ComponentActivity>.captureFrozenSheet(
    width: Int,
    height: Int,
    atMillis: Long,
    content: @Composable BoxScope.() -> Unit,
) {
    mainClock.autoAdvance = false
    setContent { HbSheet(width.dp, height.dp, content) }
    mainClock.advanceTimeByFrame()
    if (atMillis > 0) mainClock.advanceTimeBy(atMillis)
    waitForIdle()
    val root = activity.findViewById<View>(android.R.id.content)
    val density = root.resources.displayMetrics.density
    val window = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888).also { root.draw(Canvas(it)) }
    Bitmap.createBitmap(window, 0, 0, (width * density).toInt(), (height * density).toInt()).captureRoboImage()
}
