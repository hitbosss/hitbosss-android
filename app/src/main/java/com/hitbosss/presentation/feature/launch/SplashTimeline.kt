package com.hitbosss.presentation.feature.launch

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.LinearEasing

/**
 * Cómo se anima el splash (login.md ANI-SPL, «Notas de Desarrollo» 6 y 7).
 *
 * @property endMs instante de la composición final (desde ahí el splash se queda quieto hasta que se navega).
 */
enum class SplashMotion(val endMs: Float) {
    /** Arranque en frío del proceso: la animación entera, un único reloj de 1,7 s. */
    Full(SplashTimeline.DURATION_MS),

    /**
     * «Quitar animaciones»: sin animación (B15): isotipo, nombre y lema quietos desde el principio, sin franjas, cuña,
     * líneas, destello ni temblor, y a la app en cuanto se decide el destino.
     */
    Reduced(0f),

    /** Ya se vio en este proceso (actividad recreada o app abierta otra vez): la composición final, quieta. */
    None(SplashTimeline.DURATION_MS),
}

/**
 * Una franja inclinada (rectángulo de [width] × [SplashTimeline.STRIPE_LENGTH] dp girado 20°, en «/»). Su centro sale
 * de [startX] (dp desde el centro de la pantalla, en horizontal; en vertical va centrada) y se mueve [distance] dp en X
 * entre [delayMs] y [delayMs] + [SplashTimeline.STRIPE_MS] con [easing]. Medidas exactas de los vectores de
 * «Storyboard · Splash» (marco de 390 × 844).
 */
internal class SplashStripe(
    val width: Float,
    val startX: Float,
    val distance: Float,
    val delayMs: Float,
    val easing: Easing,
)

/**
 * Una línea de velocidad (blanca, [length] × 2 dp): su borde izquierdo sale de [startLeft] y su centro vertical está a
 * [centerY] (dp desde el centro de la pantalla). Se mueve [distance] dp en X en 500 ms desde [delayMs], lineal, con la
 * opacidad 0 → 35 % a mitad → 0.
 */
internal class SplashSpeedLine(
    val length: Float,
    val centerY: Float,
    val startLeft: Float,
    val distance: Float,
    val delayMs: Float,
)

/**
 * Línea de tiempo de la animación de entrada (login.md ANI-SPL, «Tabla de movimiento» y «Tramos que la tabla no
 * detalla»): cada valor es una función pura del instante `t` en ms (0 → 1700), para pintar cada fotograma sin reloj
 * (capturas) y para el reloj real (`rememberSplashClock`). Posiciones en dp respecto al centro del marco del Figma
 * (390 × 844); franjas y líneas se pintan en ese marco escalado para cubrir la pantalla, la marca a su tamaño respecto
 * al centro de la pantalla.
 */
internal object SplashTimeline {
    const val DURATION_MS = 1700f

    /** Impacto: destello, temblor, nombre y háptico. */
    const val IMPACT_MS = 620f

    /** Inclinación de las franjas: 20° respecto a la vertical, la parte de arriba a la derecha («/»). */
    const val STRIPE_ANGLE = 20f
    const val STRIPE_LENGTH = 1500f
    const val STRIPE_MS = 550f

    private val EaseOut = CubicBezierEasing(0f, 0f, 0.58f, 1f)
    private val EaseInOut = CubicBezierEasing(0.42f, 0f, 0.58f, 1f)
    private val StripeSweep = CubicBezierEasing(0.7f, 0f, 0.3f, 1f)
    private val StripeFast = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)
    private val BrandDrop = CubicBezierEasing(0.7f, 0f, 0.9f, 0.3f)

    /** De fondo a frente: diagonal roja ancha, blanca y roja fina (la que deja la cuña abajo a la derecha). */
    val diagonal = SplashStripe(width = 170f, startX = -525f, distance = 1100f, delayMs = 0f, easing = StripeSweep)
    val white = SplashStripe(width = 22f, startX = -735f, distance = 1200f, delayMs = 60f, easing = StripeFast)
    val thinRed = SplashStripe(width = 46f, startX = -925f, distance = 1200f, delayMs = 120f, easing = StripeFast)

    /**
     * Las 7 líneas: largos y alturas del storyboard; todas empiezan con el borde derecho 17 dp fuera de la pantalla
     * (−212 desde el centro) y recorren su largo + 520 (tabla: 640, 693, 746, 799, 692, 745, 798).
     */
    val speedLines: List<SplashSpeedLine> = listOf(
        120f to -281f, 173f to -171f, 226f to -97f, 279f to 13f, 172f to 87f, 225f to 197f, 278f to 271f,
    ).mapIndexed { i, (length, centerY) ->
        SplashSpeedLine(length, centerY, startLeft = -212f - length, distance = length + 520f, delayMs = 80f + i * 45f)
    }

    private const val SPEED_LINE_MS = 500f
    private const val SPEED_LINE_PEAK = 0.35f

    /** Progreso 0..1 de un tramo [start, start + duration] en el instante [t]. */
    private fun progress(t: Float, start: Float, duration: Float): Float = ((t - start) / duration).coerceIn(0f, 1f)

    private fun lerp(from: Float, to: Float, fraction: Float) = from + (to - from) * fraction

    /** Centro de [stripe] en X (dp desde el centro de la pantalla). */
    fun stripeX(stripe: SplashStripe, t: Float): Float =
        stripe.startX + stripe.distance * stripe.easing.transform(progress(t, stripe.delayMs, STRIPE_MS))

    /** Centro de [line] en X (dp desde el centro de la pantalla). */
    fun speedLineCenterX(line: SplashSpeedLine, t: Float): Float =
        line.startLeft + line.length / 2 + line.distance * progress(t, line.delayMs, SPEED_LINE_MS)

    fun speedLineAlpha(line: SplashSpeedLine, t: Float): Float {
        if (t <= line.delayMs || t >= line.delayMs + SPEED_LINE_MS) return 0f
        val p = progress(t, line.delayMs, SPEED_LINE_MS)
        return SPEED_LINE_PEAK * (1f - kotlin.math.abs(2f * p - 1f))
    }

    /** Isotipo: aparece de golpe entre 0,34 y 0,36 s. */
    fun brandAlpha(t: Float): Float = progress(t, 340f, 20f)

    /** Isotipo: 170 % hasta 0,36 s, cae a 100 % en 0,62 s, 96 % en 0,70 s y vuelve a 100 % en 0,88 s. */
    fun brandScale(t: Float): Float = when {
        t <= 360f -> 1.7f
        t <= IMPACT_MS -> lerp(1.7f, 1f, BrandDrop.transform(progress(t, 360f, 260f)))
        t <= 700f -> lerp(1f, 0.96f, EaseOut.transform(progress(t, IMPACT_MS, 80f)))
        t <= 880f -> lerp(0.96f, 1f, EaseInOut.transform(progress(t, 700f, 180f)))
        else -> 1f
    }

    /** Nombre «HitBosss» (las 8 letras a la vez): 0,61 → 0,72 s. */
    fun wordmarkAlpha(t: Float): Float = EaseOut.transform(progress(t, 610f, 110f))

    /** Destello blanco: 0 → 55 % entre 0,60 y 0,62 s y de vuelta a 0 en 0,76 s (ease-out). */
    fun flashAlpha(t: Float): Float = when {
        t <= 600f || t >= 760f -> 0f
        t <= IMPACT_MS -> 0.55f * progress(t, 600f, 20f)
        else -> 0.55f * (1f - EaseOut.transform(progress(t, IMPACT_MS, 140f)))
    }

    private val shakeTimes = floatArrayOf(620f, 660f, 700f, 740f, 790f, 860f)
    private val shakeXs = floatArrayOf(0f, 9f, -7.2f, 4.5f, -2.7f, 0f)
    private val shakeYs = floatArrayOf(0f, -6f, 4.8f, -3f, 1.8f, 0f)

    /** Temblor del contenido (isotipo, nombre y lema) en X, dp: lineal entre los fotogramas de la tabla. */
    fun shakeX(t: Float): Float = keyframes(t, shakeXs)

    /** Temblor del contenido en Y, dp. */
    fun shakeY(t: Float): Float = keyframes(t, shakeYs)

    private fun keyframes(t: Float, values: FloatArray): Float {
        if (t <= shakeTimes.first() || t >= shakeTimes.last()) return 0f
        val i = shakeTimes.indexOfLast { it <= t }
        val fraction = LinearEasing.transform(progress(t, shakeTimes[i], shakeTimes[i + 1] - shakeTimes[i]))
        return lerp(values[i], values[i + 1], fraction)
    }

    /** Lema: 1,25 → 1,65 s (ease-out). */
    fun sloganAlpha(t: Float): Float = EaseOut.transform(progress(t, 1250f, 400f))
}
