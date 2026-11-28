package com.hitbosss.presentation.feature.launch

import android.content.Context
import android.os.Build
import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hitbosss.BuildConfig
import com.hitbosss.R
import com.hitbosss.presentation.designsystem.components.HbLogo
import com.hitbosss.presentation.designsystem.components.HbLogoVariant
import com.hitbosss.presentation.designsystem.components.HbStatusBarStyle
import com.hitbosss.presentation.designsystem.components.HbSystemBars
import com.hitbosss.presentation.designsystem.icons.HbBrand
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.HbWindowBackdrop
import com.hitbosss.presentation.navigation.ExpiredSession
import kotlinx.coroutines.withContext

/**
 * Splash de arranque (login.md ANI-SPL; LOG-01.1 = su composición final): anima la entrada de la marca mientras
 * [LaunchViewModel] decide el destino, y llama a [onFinished] cuando acaban las dos cosas (la animación no se corta;
 * si la decisión tarda más, se queda en el último fotograma). La animación solo en el primer splash del proceso y sin
 * «Quitar animaciones» (B15). Con [LaunchTarget.SIGN_IN_EXPIRED] pasa también la cuenta cuya sesión caducó.
 */
@Composable
fun SplashRoute(
    onFinished: (LaunchTarget, expired: ExpiredSession?) -> Unit,
    viewModel: LaunchViewModel = hiltViewModel(),
) {
    val target by viewModel.target.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val motion = remember {
        when {
            !viewModel.takeIntro() -> SplashMotion.None
            context.animationsRemoved() -> SplashMotion.Reduced
            else -> SplashMotion.Full
        }
    }
    val view = LocalView.current
    SplashContent(
        target = target,
        motion = motion,
        version = BuildConfig.VERSION_NAME,
        onImpact = view::performSplashImpact,
        onFinished = { onFinished(it, viewModel.expiredSession) },
    )
}

/**
 * El splash con su reloj: llama a [onFinished] una sola vez, cuando la animación ha terminado y [target] ya no es
 * `LOADING` (lo que llegue después). Mientras, se queda en el último fotograma.
 */
@Composable
internal fun SplashContent(
    target: LaunchTarget,
    motion: SplashMotion,
    version: String,
    onImpact: () -> Unit,
    onFinished: (LaunchTarget) -> Unit,
) {
    var introDone by remember { mutableStateOf(motion == SplashMotion.None) }
    val clock = rememberSplashClock(motion, onImpact = onImpact, onFinished = { introDone = true })
    SplashScreen(timeMs = { clock.value }, motion = motion, version = version)

    val finish by rememberUpdatedState(onFinished)
    // Con los valores de las claves, no con el estado al ejecutarse: si el reloj acaba en el mismo frame, no se llama
    // dos veces (una con las claves viejas y otra con las nuevas).
    val done = introDone
    LaunchedEffect(target, done) {
        if (done && target != LaunchTarget.LOADING) finish(target)
    }
}

/**
 * Pantalla del splash, pasiva: pinta el fotograma del instante [timeMs] (ms desde que empieza, lo lee en la fase de
 * dibujo: el reloj no recompone) según [motion]. Siempre en oscuro (foto). De fondo a frente: fondo, franjas, isotipo
 * + nombre + lema (con el temblor), versión, líneas de velocidad y destello. Todo se mueve con `graphicsLayer`
 * (traslación, escala, giro y opacidad). TalkBack lo lee como «HitBosss».
 *
 * Franjas y líneas se dibujan en el marco del Figma (390 × 844) escalado para cubrir la pantalla (como una foto a
 * sangre): en cualquier tamaño empiezan fuera y la cuña final queda en la esquina inferior derecha. La marca, el lema y
 * la versión van a su tamaño, colocados respecto al centro y al borde inferior.
 *
 * Foto del podio («Fondo · imagen» del Figma: a sangre, recortada al centro, al 90 % sobre el negro de sus bordes),
 * quieta en todos los fotogramas y también sin animación. Iconos claros en las barras del sistema y, en ventanas anchas
 * (columna de 480, B32), el mismo negro a los lados ([HbWindowBackdrop]).
 *
 * @param version `versionName` («Versión {versionName}»).
 */
@Composable
fun SplashScreen(timeMs: () -> Float, motion: SplashMotion, version: String, modifier: Modifier = Modifier) {
    val appName = stringResource(R.string.app_name)
    // Manda hasta que el splash se desmonta, también mientras la pantalla nueva entra por encima con su fundido.
    HbSystemBars(style = HbStatusBarStyle.Light, navigationBarStyle = HbStatusBarStyle.Light, keepOnTop = true)
    HbWindowBackdrop(colorResource(R.color.hb_splash_background))
    HbTheme(darkTheme = true) {
        BoxWithConstraints(
            modifier
                .fillMaxSize()
                .background(colorResource(R.color.hb_splash_background))
                .clipToBounds()
                .clearAndSetSemantics { contentDescription = appName },
        ) {
            val colors = HbTheme.colors
            val frameScale = maxOf(maxWidth / FRAME_WIDTH, maxHeight / FRAME_HEIGHT)
            // Sin animación (ya vista en este proceso): la composición final de la animación entera.
            val time: () -> Float = if (motion == SplashMotion.None) ({ motion.endMs }) else timeMs
            val full = motion != SplashMotion.Reduced
            Image(
                painter = painterResource(R.drawable.im_splash_podium),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                alpha = PODIUM_ALPHA,
            )
            if (full) {
                FigmaFrame(frameScale) {
                    Stripe(SplashTimeline.diagonal, colors.bgBrand, time)
                    Stripe(SplashTimeline.white, colors.contentOnBrand, time)
                    Stripe(SplashTimeline.thinRed, colors.bgBrand, time)
                }
            }
            Brand(time, full)
            Version(version)
            if (full) {
                FigmaFrame(frameScale) {
                    SplashTimeline.speedLines.forEach { SpeedLine(it, colors.contentOnBrand, time) }
                }
                Box(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = SplashTimeline.flashAlpha(time()) }
                        .background(colors.contentOnBrand),
                )
            }
        }
    }
}

/**
 * El marco del Figma (390 × 844) centrado y escalado por [scale] (lo justo para cubrir la pantalla): lo de dentro se
 * coloca en dp del Figma respecto a su centro. No recorta (lo hace el splash, al borde de la pantalla).
 */
@Composable
private fun BoxScope.FigmaFrame(scale: Float, content: @Composable BoxScope.() -> Unit) {
    Box(
        Modifier
            .align(Alignment.Center)
            .requiredSize(FRAME_WIDTH, FRAME_HEIGHT)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        content = content,
    )
}

/** Una franja: rectángulo centrado en vertical, girado 20° y trasladado en X en coordenadas de la pantalla. */
@Composable
private fun BoxScope.Stripe(stripe: SplashStripe, color: Color, time: () -> Float) {
    Box(
        Modifier
            .align(Alignment.Center)
            .requiredSize(stripe.width.dp, SplashTimeline.STRIPE_LENGTH.dp)
            .graphicsLayer {
                translationX = SplashTimeline.stripeX(stripe, time()).dp.toPx()
                rotationZ = SplashTimeline.STRIPE_ANGLE
            }
            .background(color),
    )
}

@Composable
private fun BoxScope.SpeedLine(line: SplashSpeedLine, color: Color, time: () -> Float) {
    Box(
        Modifier
            .align(Alignment.Center)
            .requiredSize(line.length.dp, SPEED_LINE_HEIGHT)
            .graphicsLayer {
                val t = time()
                translationX = SplashTimeline.speedLineCenterX(line, t).dp.toPx()
                translationY = line.centerY.dp.toPx()
                alpha = SplashTimeline.speedLineAlpha(line, t)
            }
            .background(color),
    )
}

/**
 * Isotipo, nombre y lema, centrados en horizontal y colocados respecto al centro de la pantalla como en «Animaciones ·
 * Splash» (marco de 390 × 844 con la barra de estado arriba). Tiemblan juntos en el impacto.
 */
@Composable
private fun Brand(time: () -> Float, full: Boolean) {
    val colors = HbTheme.colors
    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer {
                if (full) {
                    val t = time()
                    translationX = SplashTimeline.shakeX(t).dp.toPx()
                    translationY = SplashTimeline.shakeY(t).dp.toPx()
                }
            },
    ) {
        HbLogo(
            variant = HbLogoVariant.Isotipo,
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = ISOTIPO_CENTER_Y)
                .size(ISOTIPO_WIDTH, ISOTIPO_HEIGHT)
                .graphicsLayer {
                    val t = time()
                    val scale = if (full) SplashTimeline.brandScale(t) else 1f
                    scaleX = scale
                    scaleY = scale
                    alpha = if (full) SplashTimeline.brandAlpha(t) else 1f
                },
        )
        Image(
            painter = painterResource(HbBrand.Wordmark),
            contentDescription = null,
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = WORDMARK_CENTER_Y)
                .size(WORDMARK_WIDTH, WORDMARK_HEIGHT)
                .graphicsLayer {
                    val t = time()
                    alpha = if (full) SplashTimeline.wordmarkAlpha(t) else 1f
                },
            colorFilter = ColorFilter.tint(colors.contentOnBrand),
        )
        Slogan(
            Modifier
                .align(Alignment.Center)
                .offset(y = SLOGAN_CENTER_Y)
                .graphicsLayer {
                    val t = time()
                    alpha = if (full) SplashTimeline.sloganAlpha(t) else 1f
                },
        )
    }
}

/**
 * «DEMUESTRA ■ COMPITE ■ MEJORA»: Label/S/Bold con el espaciado amplio del Figma y cuadrados de 5 en `bg/brand`. Una
 * línea siempre; la letra del sistema lo agranda como mucho ×1,3 (a ×1,3 mide ~345 dp y cabe en 358; más grande se
 * cortaría por los lados en vez de partirse, y es una pieza de marca de 1,7 s, no texto que haya que leer).
 */
@Composable
private fun Slogan(modifier: Modifier) {
    val colors = HbTheme.colors
    val base = HbTheme.type.labelSBold
    val style = base.copy(style = base.style.copy(letterSpacing = SLOGAN_TRACKING))
    val density = LocalDensity.current
    val capped =
        if (density.fontScale <= SLOGAN_MAX_FONT_SCALE) density else Density(density.density, SLOGAN_MAX_FONT_SCALE)
    CompositionLocalProvider(LocalDensity provides capped) {
        Row(modifier.wrapContentWidth(unbounded = true), verticalAlignment = Alignment.CenterVertically) {
            SLOGAN_WORDS.forEachIndexed { i, word ->
                if (i > 0) {
                    Spacer(Modifier.width(SLOGAN_GAP_BEFORE_SQUARE))
                    Box(Modifier.size(SLOGAN_SQUARE).background(colors.bgBrand))
                    Spacer(Modifier.width(SLOGAN_GAP_AFTER_SQUARE))
                }
                HbText(stringResource(word), style, color = colors.contentPrimary, softWrap = false, maxLines = 1)
            }
        }
    }
}

/** «Versión x.y.z» abajo, centrada, en `content/tertiary`; nunca debajo de la barra de navegación del sistema. */
@Composable
private fun BoxScope.Version(version: String) {
    val navigationBar = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    HbText(
        text = stringResource(R.string.launch_version, version),
        style = HbTheme.type.labelS,
        color = HbTheme.colors.contentTertiary,
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .padding(bottom = maxOf(VERSION_BOTTOM, navigationBar + HbSpacing.xs)),
    )
}

/**
 * Reloj del splash: con la animación entera, de 0 a 1,7 s en tiempo real, con [onImpact] al pasar por 0,62 s y
 * [onFinished] al terminar. Va a la velocidad del Figma aunque el sistema escale las animaciones (con «Quitar
 * animaciones» ya no hay animación). Sin animación, se queda en el final y [onFinished] enseguida.
 */
@Composable
internal fun rememberSplashClock(motion: SplashMotion, onImpact: () -> Unit, onFinished: () -> Unit): State<Float> {
    val animate = motion == SplashMotion.Full
    val clock = remember { Animatable(if (animate) 0f else motion.endMs) }
    val impact by rememberUpdatedState(onImpact)
    val finished by rememberUpdatedState(onFinished)
    LaunchedEffect(motion) {
        if (animate) {
            var impactDone = false
            withContext(RealTimeMotion) {
                clock.animateTo(motion.endMs, tween(motion.endMs.toInt(), easing = LinearEasing)) {
                    if (!impactDone && value >= SplashTimeline.IMPACT_MS) {
                        impactDone = true
                        impact()
                    }
                }
            }
        }
        finished()
    }
    return clock.asState()
}

/** Escala de duración 1: el reloj del splash va siempre a la velocidad del Figma. */
private object RealTimeMotion : MotionDurationScale {
    override val scaleFactor: Float get() = 1f
}

/** «Quitar animaciones» (Ajustes › Accesibilidad) = escala de animaciones 0 (login.md, «Reducir movimiento»). */
private fun Context.animationsRemoved(): Boolean =
    Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f

/**
 * Háptico del impacto (`motion/haptic/impact-light`): `CONFIRM` desde la API 30, `CONTEXT_CLICK` antes. Sin vibrador
 * o con la respuesta táctil desactivada no hace nada (no pide permiso ni falla).
 */
internal fun View.performSplashImpact() {
    performHapticFeedback(
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.CONFIRM
        } else {
            HapticFeedbackConstants.CONTEXT_CLICK
        },
    )
}

/** Opacidad de la foto del podio en la animación (Storyboard · Splash, «Fondo · imagen»). */
private const val PODIUM_ALPHA = 0.9f

/** Marco de «Animaciones · Splash» y del storyboard. */
private val FRAME_WIDTH = 390.dp
private val FRAME_HEIGHT = 844.dp

// Medidas del marco de «Animaciones · Splash» (390 × 844), en dp desde el centro de la pantalla.
/** Isotipo de 80,2 × 85,5 de tinta (el dibujo de `HbLogo` Isotipo deja 0,2 de margen alrededor). */
private val ISOTIPO_WIDTH = 80.53.dp
private val ISOTIPO_HEIGHT = 85.78.dp
private val ISOTIPO_CENTER_Y = (-62.25).dp
private val WORDMARK_WIDTH = 255.dp
private val WORDMARK_HEIGHT = 38.dp
private val WORDMARK_CENTER_Y = 32.5.dp
private val SLOGAN_CENTER_Y = 90.5.dp
private val SLOGAN_TRACKING = 0.285.em
private const val SLOGAN_MAX_FONT_SCALE = 1.3f
private val SLOGAN_WORDS =
    listOf(R.string.launch_slogan_prove, R.string.launch_slogan_compete, R.string.launch_slogan_improve)

/**
 * Huecos entre palabra y cuadrado: en el Figma, 11 entre cajas (de tinta a tinta, 14,25 antes del cuadrado y 11,45
 * después, porque el Figma suma el espaciado también tras la última letra). Android solo deja ~1 dp de espaciado tras
 * la última letra y nada antes de la primera: ajustados contra la captura para dar los huecos de tinta del Figma.
 */
private val SLOGAN_GAP_BEFORE_SQUARE = 13.dp
private val SLOGAN_GAP_AFTER_SQUARE = 11.25.dp
private val SLOGAN_SQUARE = 5.dp
private val SPEED_LINE_HEIGHT = 2.dp

/** Del borde inferior de la pantalla a la caja de la versión (la tinta acaba a 44 del borde, como en el Figma). */
private val VERSION_BOTTOM = 40.dp
