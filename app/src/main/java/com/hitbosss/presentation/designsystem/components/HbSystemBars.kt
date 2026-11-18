package com.hitbosss.presentation.designsystem.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.View
import android.view.Window
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import com.hitbosss.presentation.designsystem.theme.HbTheme
import java.util.WeakHashMap

/** Color de los iconos de una barra del sistema (ds-navigation-feedback.md, Status Bar). */
enum class HbStatusBarStyle {
    /** Sigue el tema: iconos oscuros en claro y claros en oscuro. */
    Default,

    /** Iconos claros en los dos temas: con la Header Compact (#111111) o sobre foto o vídeo a sangre («On media»). */
    Light,
}

/**
 * Política de barras del sistema del DS (Status Bar: «la dibuja el sistema»; no es un componente). La app va
 * edge-to-edge (`enableEdgeToEdge()` en la actividad): las barras son transparentes, el contenido se pinta detrás y cada
 * Header aplica el inset dentro de su fondo. Esta llamada solo fija el color de los iconos de la ventana donde está
 * (`WindowInsetsControllerCompat.isAppearanceLight*`): la de la actividad o la de un diálogo.
 *
 * Cada pantalla la llama con lo que tiene arriba y abajo (la barra de gestos la pinta la Tab Bar o el fondo de la
 * pantalla, que siguen el tema; sobre un vídeo a sangre, `Light`). Si hay varias a la vez (la pantalla que entra y la
 * que sale en una transición, o una pantalla y una pieza suya), manda la última que entró en la composición; al salir
 * vuelve la anterior y, cuando no queda ninguna, los valores que había antes de la primera (las pantallas de la 3.x).
 *
 * @param style iconos de la barra de estado.
 * @param navigationBarStyle iconos de la barra de navegación (gestos o botones).
 */
@Composable
fun HbSystemBars(
    style: HbStatusBarStyle = HbStatusBarStyle.Default,
    navigationBarStyle: HbStatusBarStyle = HbStatusBarStyle.Default,
) {
    val view = LocalView.current
    if (view.isInEditMode) return
    val window = remember(view) { view.hostWindow() } ?: return
    val dark = HbTheme.colors.isDark
    val request = remember { SystemBarsRequest() }
    // «Appearance light» = barra clara = iconos oscuros.
    request.lightStatusBars = style == HbStatusBarStyle.Default && !dark
    request.lightNavigationBars = navigationBarStyle == HbStatusBarStyle.Default && !dark
    DisposableEffect(window) {
        val stack = SystemBarsStack.of(window)
        stack.push(window, request)
        onDispose { stack.remove(window, request) }
    }
    SideEffect { SystemBarsStack.of(window).update(window, request) }
}

/** Lo que pide una llamada a [HbSystemBars] (se actualiza en cada composición). */
private class SystemBarsRequest {
    var lightStatusBars = true
    var lightNavigationBars = true
}

/**
 * Peticiones activas de una ventana, la última manda. No guarda la ventana (es la clave débil del mapa): se pasa en
 * cada llamada.
 */
private class SystemBarsStack {
    private val requests = ArrayList<SystemBarsRequest>()
    private var initialStatus = true
    private var initialNavigation = true

    fun push(window: Window, request: SystemBarsRequest) {
        if (requests.isEmpty()) {
            val controller = WindowCompat.getInsetsController(window, window.decorView)
            initialStatus = controller.isAppearanceLightStatusBars
            initialNavigation = controller.isAppearanceLightNavigationBars
        }
        requests.remove(request)
        requests += request
        apply(window, request.lightStatusBars, request.lightNavigationBars)
    }

    fun update(window: Window, request: SystemBarsRequest) {
        if (requests.lastOrNull() === request) apply(window, request.lightStatusBars, request.lightNavigationBars)
    }

    fun remove(window: Window, request: SystemBarsRequest) {
        if (!requests.remove(request)) return
        val top = requests.lastOrNull()
        if (top == null) {
            apply(window, initialStatus, initialNavigation)
        } else {
            apply(window, top.lightStatusBars, top.lightNavigationBars)
        }
    }

    private fun apply(window: Window, lightStatusBars: Boolean, lightNavigationBars: Boolean) {
        WindowCompat.getInsetsController(window, window.decorView).apply {
            if (isAppearanceLightStatusBars != lightStatusBars) isAppearanceLightStatusBars = lightStatusBars
            if (isAppearanceLightNavigationBars != lightNavigationBars) isAppearanceLightNavigationBars = lightNavigationBars
        }
    }

    companion object {
        // Solo en el hilo principal (efectos de composición).
        private val stacks = WeakHashMap<Window, SystemBarsStack>()

        fun of(window: Window): SystemBarsStack = stacks.getOrPut(window) { SystemBarsStack() }
    }
}

/** La ventana donde se pinta esta vista: la del diálogo o la hoja si es su contenido; si no, la de la actividad. */
private fun View.hostWindow(): Window? = (parent as? DialogWindowProvider)?.window ?: context.findActivity()?.window

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
