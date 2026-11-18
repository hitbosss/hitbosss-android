package com.hitbosss.presentation.designsystem.components

import android.content.res.Configuration
import android.os.Build
import android.view.WindowManager
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import coil.compose.AsyncImage
import com.hitbosss.R
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.designsystem.theme.HbBorder
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme
import kotlinx.coroutines.launch
import kotlin.math.abs

/** Desde dónde se abre el visor (variante «Origen» de la ficha 7.06). */
enum class HbPhotoViewerOrigin { Ranking, Profile }

/**
 * Foto de perfil a pantalla completa (ds-content.md 7.06), en su propia ventana (`Dialog` a sangre): tapa la barra
 * de pestañas, el fondo `bg/canvas` (#111111) llega detrás de las barras del sistema, que pasan a iconos claros, y
 * siempre en oscuro (B9: `HbTheme(darkTheme = true)`). Ábrelo solo si hay foto (sin foto, tocar las iniciales no abre
 * nada: B8).
 *
 * - **Ranking**: foto circular de 296 con 10 de separación y el anillo de 2 del puesto ([ring], el del Avatar: Ø 320),
 *   el usuario (Display/M) y el detalle (Body/M, `content/secondary`) centrados, y «Ver perfil» (Button Primary L a todo
 *   el ancho) abajo. Los huecos libres de arriba y de abajo se reparten en la proporción del Figma (92 : 154); si la
 *   pantalla no da para todo, el contenido se desplaza.
 * - **Perfil**: la foto cuadrada a todo el ancho (como mucho, el alto de la pantalla), centrada en la pantalla, sin
 *   anillo ni textos.
 * - **Cerrar**: X de 24 (zona de 48) arriba a la derecha, atrás del sistema, o deslizar en vertical: la foto sigue al
 *   dedo y el fondo se aclara; al soltar se cierra si bajó más del 25 % del alto o con velocidad hacia abajo; si no,
 *   vuelve con un muelle (propuesta de la spec; el Figma solo dice «deslizando hacia abajo»).
 * - Se abre con un fundido de 200 ms (propuesta). Mientras carga la foto no se pinta nada; si falla, el hueco de
 *   imagen del DS ([HbImagePlaceholder]).
 *
 * @param photoUrl URL de la foto (`profilePic`), la carga Coil con el `ImageLoader` de la app.
 * @param username se pinta en Ranking; en los dos da la etiqueta de la foto («Foto de {usuario}»).
 * @param detail solo Ranking: «ES · Élite · #1 en Sentadilla».
 * @param ring solo Ranking: anillo del puesto ([HbAvatarRing.forRank]).
 * @param onViewProfile solo Ranking; `null` = sin botón.
 * @param modifier va al contenido a pantalla completa.
 */
@Composable
fun HbProfilePhotoViewer(
    photoUrl: String,
    origin: HbPhotoViewerOrigin,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    username: String? = null,
    detail: String? = null,
    ring: HbAvatarRing = HbAvatarRing.None,
    onViewProfile: (() -> Unit)? = null,
) {
    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        ViewerWindow()
        HbTheme(darkTheme = true) {
            ViewerContent(photoUrl, origin, onClose, modifier, username, detail, ring, onViewProfile)
        }
    }
}

/**
 * La ventana del diálogo: a sangre (detrás de las barras del sistema y del recorte de la cámara), sin velo (al
 * deslizar se ve la pantalla de debajo) y con iconos claros en las barras. Desde la API 31 Compose deja el diálogo
 * flotante y el sistema lo coloca debajo de la barra de estado (comprobado en el emulador, API 35): por eso se quitan
 * los márgenes de las barras a la ventana.
 */
@Composable
private fun ViewerWindow() {
    val view = LocalView.current
    val window = (view.parent as? DialogWindowProvider)?.window ?: return
    DisposableEffect(window, view) {
        window.setDimAmount(0f)
        window.attributes = window.attributes.apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                fitInsetsTypes = 0
                fitInsetsSides = 0
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }
        onDispose { }
    }
}

@Composable
private fun ViewerContent(
    photoUrl: String,
    origin: HbPhotoViewerOrigin,
    onClose: () -> Unit,
    modifier: Modifier,
    username: String?,
    detail: String?,
    ring: HbAvatarRing,
    onViewProfile: (() -> Unit)?,
) {
    val colors = HbTheme.colors
    val opening = remember { Animatable(0f) }
    LaunchedEffect(Unit) { opening.animateTo(1f, tween(OPEN_FADE_MS)) }
    val photoLabel = username?.let { stringResource(R.string.ds_photo_viewer_photo_of, it) }

    BoxWithConstraints(modifier.fillMaxSize()) {
        val fullHeight = maxHeight
        val heightPx = constraints.maxHeight.toFloat()
        val offset = remember { mutableFloatStateOf(0f) }
        val dismiss = rememberDismissConnection(offset, heightPx, onClose)

        // Fondo: se aclara al arrastrar (con la ventana sin velo, deja ver la pantalla de debajo).
        Box(
            Modifier
                .matchParentSize()
                .graphicsLayer { alpha = opening.value * backdropAlpha(offset.floatValue, heightPx) }
                .background(colors.bgCanvas),
        )
        Column(
            Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = opening.value }
                .nestedScroll(dismiss)
                .verticalScroll(rememberScrollState()),
        ) {
            val dragOffset = { offset.floatValue }
            when (origin) {
                HbPhotoViewerOrigin.Ranking -> RankingLayout(
                    photoUrl = photoUrl,
                    photoLabel = photoLabel,
                    username = username,
                    detail = detail,
                    ring = ring,
                    onViewProfile = onViewProfile,
                    minHeight = fullHeight,
                    dragOffset = dragOffset,
                )
                HbPhotoViewerOrigin.Profile -> Box(Modifier.fillMaxWidth().height(fullHeight), contentAlignment = Alignment.Center) {
                    ViewerPhoto(
                        photoUrl = photoUrl,
                        shape = RectangleShape,
                        label = photoLabel,
                        modifier = Modifier
                            .graphicsLayer { translationY = dragOffset() }
                            .widthIn(max = fullHeight)
                            .fillMaxWidth()
                            .aspectRatio(1f),
                    )
                }
            }
        }
        HbIconButton(
            icon = painterResource(HbIcons.Close),
            contentDescription = stringResource(R.string.common_close),
            onClick = onClose,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .graphicsLayer { alpha = opening.value }
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                .padding(end = CLOSE_END),
        )
    }
}

/**
 * Origen Ranking, de arriba abajo (medidas del Figma dentro del área segura): fila de la X (48), hueco libre, foto con
 * anillo (320), usuario y detalle, hueco libre, «Ver perfil» y 16 hasta el borde seguro.
 */
@Composable
private fun RankingLayout(
    photoUrl: String,
    photoLabel: String?,
    username: String?,
    detail: String?,
    ring: HbAvatarRing,
    onViewProfile: (() -> Unit)?,
    minHeight: Dp,
    dragOffset: () -> Float,
) {
    val colors = HbTheme.colors
    val ringColor = ring.color()
    Column(
        Modifier
            .fillMaxWidth()
            .heightIn(min = minHeight)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(CLOSE_ROW))
        Spacer(Modifier.weight(TOP_SPACE_WEIGHT))
        Column(
            Modifier
                .graphicsLayer { translationY = dragOffset() }
                .padding(horizontal = HbSpacing.md),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                Modifier
                    .size(RING_OUTER)
                    .then(
                        if (ringColor == null) {
                            Modifier
                        } else {
                            Modifier.drawBehind {
                                val width = HbBorder.thick.toPx()
                                drawCircle(ringColor, radius = size.minDimension / 2 - width / 2, style = Stroke(width))
                            }
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                ViewerPhoto(photoUrl, CircleShape, photoLabel, Modifier.size(PHOTO_DIAMETER))
            }
            if (username != null) {
                Spacer(Modifier.height(USERNAME_GAP))
                HbText(username, HbTheme.type.displayM, color = colors.contentPrimary, textAlign = TextAlign.Center, maxLines = 1)
            }
            if (detail != null) {
                Spacer(Modifier.height(DETAIL_GAP))
                HbText(detail, HbTheme.type.bodyM, color = colors.contentSecondary, textAlign = TextAlign.Center)
            }
        }
        Spacer(Modifier.weight(BOTTOM_SPACE_WEIGHT))
        if (onViewProfile != null) {
            HbButton(
                text = stringResource(R.string.ds_photo_viewer_view_profile),
                onClick = onViewProfile,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = HbSpacing.md),
            )
        }
        Spacer(Modifier.height(HbSpacing.md))
    }
}

/** La foto recortada a [shape] (`Crop` centrado). Cargando: nada; error: el hueco de imagen del DS. */
@Composable
private fun ViewerPhoto(photoUrl: String, shape: Shape, label: String?, modifier: Modifier) {
    var failed by remember(photoUrl) { mutableStateOf(false) }
    Box(
        modifier
            .clip(shape)
            .semantics {
                if (label != null) {
                    contentDescription = label
                    role = Role.Image
                }
            },
    ) {
        if (failed) HbImagePlaceholder(Modifier.matchParentSize())
        AsyncImage(
            model = photoUrl,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            onSuccess = { failed = false },
            onError = { failed = true },
            modifier = Modifier.matchParentSize(),
        )
    }
}

/**
 * Deslizar para cerrar sobre el desplazamiento del contenido: lo que el contenido no consume (no hay más que desplazar)
 * mueve la foto; al volver hacia su sitio se recoge primero el desplazamiento de la foto. Al soltar, cierra si bajó más
 * de [CLOSE_FRACTION] del alto o con velocidad hacia abajo; si no, vuelve con un muelle.
 */
@Composable
private fun rememberDismissConnection(offset: MutableFloatState, heightPx: Float, onClose: () -> Unit): NestedScrollConnection {
    val scope = rememberCoroutineScope()
    val currentOnClose by rememberUpdatedState(onClose)
    val closeVelocity = with(LocalDensity.current) { CLOSE_VELOCITY.toPx() }
    return remember(offset, heightPx, closeVelocity) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val current = offset.floatValue
                // Volviendo hacia el sitio: primero se recoge la foto (sin pasarse del cero).
                if (current == 0f || available.y == 0f || (current > 0f) == (available.y > 0f)) return Offset.Zero
                val consumed = if (current > 0f) maxOf(available.y, -current) else minOf(available.y, -current)
                offset.floatValue = current + consumed
                return Offset(0f, consumed)
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (source != NestedScrollSource.UserInput) return Offset.Zero
                offset.floatValue += available.y
                return Offset(0f, available.y)
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                val current = offset.floatValue
                if (current == 0f) return Velocity.Zero
                // Distance closes unless released with a clear upward fling; a fast downward fling closes from any distance.
                val farEnough = current > heightPx * CLOSE_FRACTION && available.y > -closeVelocity
                if (farEnough || (current > 0f && available.y > closeVelocity)) {
                    scope.launch {
                        animate(current, heightPx, animationSpec = tween(EXIT_MS)) { value, _ -> offset.floatValue = value }
                        currentOnClose()
                    }
                } else {
                    animate(current, 0f, initialVelocity = available.y, animationSpec = spring()) { value, _ ->
                        offset.floatValue = value
                    }
                }
                return available
            }
        }
    }
}

/** Opacidad del fondo al arrastrar: 1 en reposo y 0 a la mitad del alto (a la distancia de cierre, 0,5). */
private fun backdropAlpha(offset: Float, heightPx: Float): Float =
    if (heightPx <= 0f) 1f else 1f - (abs(offset) / (heightPx * FADE_DISTANCE_FRACTION)).coerceIn(0f, 1f)

/**
 * Medidas de la ficha (pantalla de 390 × 844): fila de la X de 48 (X a 12 del borde: centro a 36), foto de 296 con
 * 10 de separación y anillo de 2 (Ø 320), huecos entre la foto, el usuario y el detalle (líneas base 562 y 592) y
 * reparto del espacio libre de arriba y de abajo (92 y 154). Gesto y fundidos: propuestas de la spec.
 */
private val CLOSE_ROW = 48.dp
private val CLOSE_END = 12.dp
private val PHOTO_DIAMETER = 296.dp
private val RING_OUTER = 320.dp
private val USERNAME_GAP = 29.dp
private val DETAIL_GAP = 7.dp
private const val TOP_SPACE_WEIGHT = 92f
private const val BOTTOM_SPACE_WEIGHT = 154f
private const val CLOSE_FRACTION = 0.25f
private const val FADE_DISTANCE_FRACTION = 0.5f
private val CLOSE_VELOCITY = 1000.dp
private const val OPEN_FADE_MS = 200
private const val EXIT_MS = 150

// Previews del contenido (el diálogo no se pinta en la vista previa). Sin red, la foto sale como el hueco de imagen.
@Preview(name = "Ranking · claro", widthDp = 390, heightDp = 844)
@Preview(name = "Ranking · oscuro", widthDp = 390, heightDp = 844, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HbProfilePhotoViewerRankingPreview() {
    HbTheme(darkTheme = true) {
        val detail = "ES · #1 · ${stringResource(R.string.exercise_squat)}"
        ViewerContent("", HbPhotoViewerOrigin.Ranking, {}, Modifier, "rafabruto", detail, HbAvatarRing.Gold) {}
    }
}

@Preview(name = "Perfil · claro", widthDp = 390, heightDp = 844)
@Preview(name = "Perfil · oscuro", widthDp = 390, heightDp = 844, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HbProfilePhotoViewerProfilePreview() {
    HbTheme(darkTheme = true) {
        ViewerContent("", HbPhotoViewerOrigin.Profile, {}, Modifier, "rafabruto", null, HbAvatarRing.None, null)
    }
}
