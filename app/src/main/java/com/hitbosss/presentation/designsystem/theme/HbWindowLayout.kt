package com.hitbosss.presentation.designsystem.theme

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Clase de ancho de la ventana (adaptive.md, «Clases de tamaño en Android»). */
enum class HbWidthClass { Compact, Medium, Expanded, Large }

/**
 * Clase de la ventana, calculada en un solo sitio ([HbWindow], en la raíz) y leída con [LocalHbWindowLayout]
 * (adaptive.md, «Una sola fuente para la clase de ventana»). En la 4.0.0 todo sale con el layout compact (A15): en
 * ventanas de 600 dp o más el contenido va centrado con [contentMaxWidth] (B32). Lo adaptativo (rail, paneles) es de
 * F11.
 *
 * @param heightCompact alto < 480 dp (móvil en horizontal): un solo panel aunque el ancho dé para dos.
 */
@Immutable
data class HbWindowLayout(val width: HbWidthClass, val heightCompact: Boolean) {

    /** Ancho máximo del contenido: `null` en compact (todo el ancho); 480 dp centrado en las demás (B32). */
    val contentMaxWidth: Dp?
        get() = if (width == HbWidthClass.Compact) null else CONTENT_MAX_WIDTH

    companion object {
        /** Cortes de adaptive.md (600 / 840 / 1200 de ancho; 480 de alto), escritos a mano: sin material3-adaptive. */
        fun of(widthDp: Int, heightDp: Int) = HbWindowLayout(
            width = when {
                widthDp >= 1200 -> HbWidthClass.Large
                widthDp >= 840 -> HbWidthClass.Expanded
                widthDp >= 600 -> HbWidthClass.Medium
                else -> HbWidthClass.Compact
            },
            heightCompact = heightDp < 480,
        )
    }
}

/** La clase de la ventana. Solo la da [HbWindow]: fuera de ella, error (para que nadie la calcule por su cuenta). */
val LocalHbWindowLayout = staticCompositionLocalOf<HbWindowLayout> {
    error("HbWindowLayout no provisto: falta HbWindow en la raíz")
}

/**
 * Raíz de la ventana de la app: calcula la clase con `LocalConfiguration.current.screenWidthDp`/`screenHeightDp` (la
 * ventana, no el dispositivo: cambia en caliente con la multiventana o al plegar), la publica en
 * [LocalHbWindowLayout] y coloca [content] a todo el ancho (compact) o centrado con el ancho máximo (B32), sobre
 * `bg/canvas`.
 *
 * También aparta el contenido de lo que haya en los laterales (barra de 3 botones o recorte de la cámara en horizontal):
 * la parte que ya cae en el margen del centrado no se vuelve a sumar. Arriba y abajo, cada pantalla aplica sus insets
 * (el Header la barra de estado; la Tab Bar la de navegación). Lo que queda fuera de la columna es `bg/canvas`, salvo
 * que una pantalla pida otro color con [HbWindowBackdrop].
 */
@Composable
fun HbWindow(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val configuration = LocalConfiguration.current
    val layout = remember(configuration.screenWidthDp, configuration.screenHeightDp) {
        HbWindowLayout.of(configuration.screenWidthDp, configuration.screenHeightDp)
    }
    val backdrops = remember { HbWindowBackdrops() }
    val canvas = HbTheme.colors.bgCanvas
    CompositionLocalProvider(LocalHbWindowLayout provides layout, LocalHbWindowBackdrops provides backdrops) {
        BoxWithConstraints(
            // Se lee al dibujar: cambiar el color no recompone la ventana.
            modifier = modifier.fillMaxSize().drawBehind { drawRect(backdrops.color ?: canvas) },
            contentAlignment = Alignment.TopCenter,
        ) {
            val width = layout.contentMaxWidth?.coerceAtMost(maxWidth) ?: maxWidth
            val side = (maxWidth - width) / 2
            Box(
                Modifier
                    .width(width)
                    .fillMaxHeight()
                    .consumeWindowInsets(PaddingValues(horizontal = side))
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
            ) {
                content()
            }
        }
    }
}

private val CONTENT_MAX_WIDTH = 480.dp

/**
 * Pide a [HbWindow] que pinte con [color] lo que queda fuera de la columna (ventanas de 600 dp o más, B32; y detrás de
 * las barras laterales del sistema) mientras quien lo llama esté en la composición: una pantalla oscura a sangre (el
 * Splash) no queda entre dos bandas de `bg/canvas`. Si hay varias, manda la última que entró; al salir vuelve la
 * anterior o `bg/canvas`. Fuera de [HbWindow] no hace nada.
 */
@Composable
fun HbWindowBackdrop(color: Color) {
    val backdrops = LocalHbWindowBackdrops.current ?: return
    val request = remember { BackdropRequest(color) }
    request.color = color
    DisposableEffect(backdrops, request) {
        backdrops.requests += request
        onDispose { backdrops.requests -= request }
    }
}

@Stable
private class BackdropRequest(color: Color) {
    var color by mutableStateOf(color)
}

/** Peticiones de [HbWindowBackdrop] de una ventana; la última manda. */
@Stable
private class HbWindowBackdrops {
    val requests = mutableStateListOf<BackdropRequest>()
    val color: Color? get() = requests.lastOrNull()?.color
}

private val LocalHbWindowBackdrops = staticCompositionLocalOf<HbWindowBackdrops?> { null }
