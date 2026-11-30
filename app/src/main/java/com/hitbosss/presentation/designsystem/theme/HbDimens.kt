package com.hitbosss.presentation.designsystem.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.debugInspectorInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Escala de espacio (foundations.md §3.1): todo padding y gap sale de aquí, por su nombre. Kotlin no admite
 * identificadores que empiecen por cifra: [xs3] = «3xs», [xl2] = «2xl».
 */
object HbSpacing {
    val none = 0.dp

    /** 2 dp: solo como excepción para detalles muy pequeños (badge, icono-texto en tags). */
    val xs3 = 2.dp
    val xs2 = 4.dp
    val xs = 8.dp
    val sm = 12.dp
    val md = 16.dp
    val lg = 20.dp
    val xl = 24.dp
    val xl2 = 32.dp
    val xl3 = 40.dp
    val xl4 = 48.dp
    val xl5 = 64.dp
    val xl6 = 80.dp

    /** Margen lateral de pantalla medido en el Figma (§3.5, P13). */
    val screenHorizontal = md
}

/**
 * Radios (foundations.md §3.2). `radius/lg` = 20 sí está en la LIBRARY (P4 decía que no; `design/fig-tokens.md`).
 * `radius/full` es [full] (círculo o cápsula).
 */
object HbRadius {
    val none = 0.dp
    val xs2 = 4.dp
    val xs = 8.dp
    val sm = 12.dp
    val md = 16.dp
    val lg = 20.dp
    val xl = 24.dp
    val full: Shape = CircleShape
}

/** Grosores de borde (foundations.md §3.3). */
object HbBorder {
    /** Contornos y divisores. */
    val thin = 1.dp

    /** Foco y selección. */
    val thick = 2.dp
}

/** Sombra del Figma: desplazamiento vertical, desenfoque y opacidad de #111111 (medidos, §3.4). */
@Immutable
data class HbShadow(val offsetY: Dp, val blur: Dp, val alpha: Float)

/**
 * Los tres niveles de 05 · Elevation. En claro la superficie es `bg/surface`; en oscuro la elevación se expresa con
 * una superficie más clara (`bg/subtle`) y la sombra apenas se percibe.
 */
enum class HbElevation(val shadow: HbShadow?) {
    /** Cards en listas: sin sombra, con borde `border/default`. */
    Flat(null),

    /** Cards destacadas, barras fijas. */
    Raised(HbShadow(offsetY = 2.dp, blur = 8.dp, alpha = 0.08f)),

    /** FAB, bottom sheet, barra flotante. */
    Floating(HbShadow(offsetY = 8.dp, blur = 24.dp, alpha = 0.16f)),
}

/**
 * Elevación de 05 · Elevation con su superficie: Flat = `bg/surface` con borde fino `border/default`; Raised y
 * Floating = sombra y `bg/surface` (claro) o `bg/subtle` (oscuro).
 *
 * El BOM actual (Compose UI 1.7) no trae sombras con desenfoque y desplazamiento (`dropShadow`, UI 1.9): se aproxima
 * con la sombra de Android (luz ambiente + foco) con #111111 y la elevación ajustada contra las capturas del Figma.
 */
fun Modifier.hbElevation(level: HbElevation, shape: Shape): Modifier = composed(
    inspectorInfo = debugInspectorInfo {
        name = "hbElevation"
        properties["level"] = level
        properties["shape"] = shape
    },
) {
    val colors = HbTheme.colors
    when (level) {
        HbElevation.Flat -> background(colors.bgSurface, shape).border(HbBorder.thin, colors.borderDefault, shape)
        HbElevation.Raised, HbElevation.Floating ->
            hbShadow(level, shape).background(if (colors.isDark) colors.bgSubtle else colors.bgSurface, shape)
    }
}

/**
 * Solo la sombra de [level] (la misma aproximación que [hbElevation]), para superficies que no son `bg/surface`: el
 * Toast sobre `bg/inverse`. Flat no tiene sombra.
 */
internal fun Modifier.hbShadow(level: HbElevation, shape: Shape): Modifier {
    val approx = when (level) {
        HbElevation.Flat -> return this
        HbElevation.Raised -> RaisedApprox
        HbElevation.Floating -> FloatingApprox
    }
    return shadow(
        elevation = approx.elevation,
        shape = shape,
        clip = false,
        ambientColor = HbPalette.Black.copy(alpha = approx.ambientAlpha),
        spotColor = HbPalette.Black.copy(alpha = approx.spotAlpha),
    )
}

/**
 * Parámetros de la sombra de Android que más se parecen a cada [HbShadow]: ajustados con Roborazzi contra la sombra
 * gaussiana del Figma (σ = blur / 2) con una card de 280 × 160 centrada en una pantalla de 390 × 844 (error medio de
 * 2,5 y 3,9 niveles de gris debajo, a los lados y encima). La sombra de Android se desplaza según la posición respecto
 * a la luz (arriba en el centro de la ventana): lejos del centro varía algo.
 */
private data class ShadowApprox(val elevation: Dp, val ambientAlpha: Float, val spotAlpha: Float)

private val RaisedApprox = ShadowApprox(elevation = 4.dp, ambientAlpha = 0.3f, spotAlpha = 0.6f)
private val FloatingApprox = ShadowApprox(elevation = 16.dp, ambientAlpha = 0.15f, spotAlpha = 1f)

/** Duraciones de la colección «Motion» de la LIBRARY (§3.6, `design/fig-tokens.md`). */
object HbMotion {
    const val durationInstantMs = 120

    /** Fundido rápido (Splash, «Reducir movimiento»). */
    const val durationFastMs = 220
    const val durationBaseMs = 320
    const val durationModerateMs = 430
    const val durationSlowMs = 570

    /** Animaciones en bucle. */
    const val durationLoopMs = 1900

    /** Una vuelta del Spinner, lineal. */
    const val durationSpinnerMs = 800
}

/** `Shapes` de Material 3 derivadas de los radios (§7). */
internal val HbShapes = Shapes(
    extraSmall = RoundedCornerShape(HbRadius.xs2),
    small = RoundedCornerShape(HbRadius.xs),
    medium = RoundedCornerShape(HbRadius.sm),
    large = RoundedCornerShape(HbRadius.md),
    extraLarge = RoundedCornerShape(HbRadius.xl),
)
