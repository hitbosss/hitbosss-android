package com.hitbosss.presentation.designsystem.components

import android.content.res.Configuration
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.decode.DataSource
import coil.request.ImageRequest
import com.hitbosss.R
import com.hitbosss.presentation.designsystem.theme.HbBorder
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.hbResourceLocale
import kotlinx.coroutines.launch
import java.util.Locale

/** Tamaños del Avatar (ficha 5.05): diámetro del círculo y tamaño de las iniciales (Saira Condensed ExtraBold). */
enum class HbAvatarSize(val diameter: Dp, val initialsSize: TextUnit) {
    XL(96.dp, 28.sp),
    L(56.dp, 20.sp),
    M(40.dp, 16.sp),
    S(32.dp, 14.sp),
}

/**
 * Anillo del Avatar: lo elige quien lo usa. Regla de Ranking/Flujo 08: puesto 1 oro, 2 plata, 3 bronce y el resto rojo
 * de marca ([forRank]); «Tu posición» usa [Brand]. [Neutral] (`border/strong`) es el gris de la hoja `Ranking Card`
 * (ds-content.md P5: lo decide `ranking.md`).
 */
enum class HbAvatarRing {
    None, Gold, Silver, Bronze, Brand, Neutral;

    companion object {
        fun forRank(rank: Int?): HbAvatarRing = when (rank) {
            null -> None
            1 -> Gold
            2 -> Silver
            3 -> Bronze
            else -> Brand
        }
    }
}

/**
 * Avatar del DS (ds-content.md 5.05): foto circular recortada al centro o, sin foto, las iniciales del usuario en
 * `content/inverse` sobre un círculo `bg/inverse` (B8; nunca un icono genérico). Igual en Android e iOS.
 *
 * - **Anillo**: va **por fuera** del diámetro: separación de 2 en [ringGapColor] + anillo de 2 (medido en `Tu posición`:
 *   foto Ø40 → Ø48). Con anillo el avatar mide `diameter + 8`.
 * - **Foto** (Coil, caché del `ImageLoader` de la app): mientras carga y si falla se ven las iniciales; cuando llega
 *   se funde encima en 150 ms (sin fundido si sale de la caché en memoria: al volver a una fila no parpadea). El
 *   Figma no dibuja carga ni error (P2): es la propuesta de la spec.
 * - **Iniciales** ([hbInitials]): no crecen con el tamaño de letra del sistema (el círculo no crece; el nombre va
 *   escrito al lado o en la etiqueta accesible).
 * - **Toque**: solo con foto y [onClick] (abre el visor). Sin foto se ignora [onClick]: no se toca ni se anuncia
 *   (B8). Clicable → rol botón, etiqueta «Ver foto de {usuario}» (o [contentDescription]), zona táctil de 48, ripple y
 *   anillo de foco por fuera.
 *
 * @param username para las iniciales (y la etiqueta por defecto si es clicable).
 * @param photoUrl `null` o vacía = sin foto.
 * @param onClick se ignora sin foto ([photoUrl] `null` o vacía).
 * @param ringGapColor color de la separación: el de la superficie de detrás (`bg/surface`; en las filas de metal del
 *   ranking también blanco).
 * @param contentDescription `null` = decorativo (el nombre ya está escrito al lado). Descríbelo cuando el avatar sea
 *   la única identificación.
 * @param interactionSource para observar o simular el foco (capturas); si es `null`, uno propio.
 */
@Composable
fun HbAvatar(
    username: String,
    photoUrl: String?,
    size: HbAvatarSize,
    modifier: Modifier = Modifier,
    ring: HbAvatarRing = HbAvatarRing.None,
    ringGapColor: Color = HbTheme.colors.bgSurface,
    contentDescription: String? = null,
    onClick: (() -> Unit)? = null,
    interactionSource: MutableInteractionSource? = null,
) {
    val colors = HbTheme.colors
    val ringColor = ring.color()
    val outer = if (ringColor == null) size.diameter else size.diameter + (RING_WIDTH + RING_GAP) * 2
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()

    // Sin foto no se toca ni se anuncia «Ver foto de…» (B8), aunque llegue un onClick.
    val clickAction = onClick.takeUnless { photoUrl.isNullOrBlank() }
    val interaction = if (clickAction != null) {
        val label = contentDescription ?: stringResource(R.string.ds_avatar_view_photo, username)
        Modifier
            .minimumInteractiveComponentSize()
            .clickable(
                interactionSource = source,
                indication = null,
                role = Role.Button,
                onClick = clickAction,
            )
            .semantics { this.contentDescription = label }
    } else {
        Modifier.clearAndSetSemantics {
            if (contentDescription != null) {
                this.contentDescription = contentDescription
                role = Role.Image
            }
        }
    }

    // El nodo exterior recibe el modifier del llamador y la semántica; clicable, mide al menos 48 (zona táctil) y
    // centra el avatar. Dentro, la caja del tamaño visual con el anillo y la separación detrás, el ripple y el foco.
    Box(modifier = modifier.then(interaction), contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .size(outer)
                .hbFocusRing(focused, CircleShape)
                .then(if (ringColor != null) Modifier.hbAvatarRing(ringColor, ringGapColor) else Modifier)
                .clip(CircleShape)
                // Ripple de M3 sobre el círculo (la foto que abre el visor no tiene pulsado propio en el Figma).
                .then(if (clickAction != null) Modifier.indication(source, hbRipple(colors.contentPrimary)) else Modifier),
            contentAlignment = Alignment.Center,
        ) {
            AvatarCircle(username = username, photoUrl = photoUrl, size = size)
        }
    }
}

/** Color del anillo en el tema actual (`null` = sin anillo). Lo comparte el visor de la foto (origen Ranking). */
@Composable
@ReadOnlyComposable
internal fun HbAvatarRing.color(): Color? {
    val colors = HbTheme.colors
    return when (this) {
        HbAvatarRing.None -> null
        HbAvatarRing.Gold -> colors.borderGold
        HbAvatarRing.Silver -> colors.borderSilver
        HbAvatarRing.Bronze -> colors.borderBronze
        HbAvatarRing.Brand -> colors.borderBrand
        HbAvatarRing.Neutral -> colors.borderStrong
    }
}

/**
 * El círculo del avatar: iniciales debajo y la foto encima cuando llega. La opacidad de la foto solo se lee al pintar:
 * si la foto sale de la caché en memoria, `onSuccess` llega antes del primer dibujo y ese frame ya es la foto (con un
 * estado de composición haría falta otra recomposición y se verían las iniciales un par de frames).
 */
@Composable
private fun AvatarCircle(username: String, photoUrl: String?, size: HbAvatarSize) {
    val colors = HbTheme.colors
    val photoAlpha = remember(photoUrl) { mutableFloatStateOf(0f) }
    val scope = rememberCoroutineScope()
    Box(
        modifier = Modifier
            .size(size.diameter)
            .clip(CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        // Con la foto ya opaca no se pintan las iniciales (ni el círculo de debajo, que dejaría un filo oscuro).
        Box(
            modifier = Modifier
                .matchParentSize()
                .drawWithContent { if (photoAlpha.floatValue < 1f) drawContent() }
                .background(colors.bgInverse),
            contentAlignment = Alignment.Center,
        ) {
            Initials(username, size)
        }
        if (!photoUrl.isNullOrBlank()) {
            val context = LocalContext.current
            val request = remember(photoUrl, context) {
                // Sin el crossfade del ImageLoader de la app: el fundido lo hace el avatar sobre las iniciales.
                ImageRequest.Builder(context).data(photoUrl).crossfade(false).build()
            }
            AsyncImage(
                model = request,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                onLoading = { photoAlpha.floatValue = 0f },
                onSuccess = { state ->
                    if (state.result.dataSource == DataSource.MEMORY_CACHE) {
                        photoAlpha.floatValue = 1f
                    } else {
                        // Con el reloj de la composición: respeta «Quitar animaciones» (escala de duración 0).
                        scope.launch {
                            animate(photoAlpha.floatValue, 1f, animationSpec = tween(PHOTO_FADE_MS)) { value, _ ->
                                photoAlpha.floatValue = value
                            }
                        }
                    }
                },
                onError = { photoAlpha.floatValue = 0f },
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer { alpha = photoAlpha.floatValue },
            )
        }
    }
}

/**
 * Iniciales: Display/M (Saira Condensed ExtraBold, mayúsculas, sin tracking; coincide con XL) al tamaño de cada talla,
 * interlínea = tamaño (L, M y S no están en la escala: ds-content.md P2), con la escala de letra fija a 1.
 */
@Composable
private fun Initials(username: String, size: HbAvatarSize) {
    val initials = hbInitials(username, hbResourceLocale())
    if (initials.isEmpty()) return
    val base = HbTheme.type.displayM
    val style = remember(base, size) {
        base.copy(style = base.style.copy(fontSize = size.initialsSize, lineHeight = size.initialsSize))
    }
    val density = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 1f)) {
        HbText(
            text = initials,
            style = style,
            color = HbTheme.colors.contentInverse,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.clearAndSetSemantics {},
        )
    }
}

/**
 * Iniciales del Avatar (regla de Perfil/Flujo 03): la primera letra de las dos primeras partes del nombre; si solo
 * hay una parte, sus dos primeras letras. Se parte por `_`, `-`, `.` y espacios (el ejemplo «andrew-jhonson1903» →
 * «AJ» parte por «-»: ds-content.md P2). Por puntos de código (no rompe letras fuera del BMP). Nombre vacío → "".
 *
 * @param locale el de las mayúsculas (`hbResourceLocale()` en la UI).
 */
fun hbInitials(username: String, locale: Locale = Locale.ROOT): String {
    val parts = username.split('_', '-', '.', ' ', '\t', '\n').filter { it.isNotBlank() }
    val raw = when {
        parts.isEmpty() -> ""
        parts.size == 1 -> parts[0].firstCodePoints(2)
        else -> parts[0].firstCodePoints(1) + parts[1].firstCodePoints(1)
    }
    return raw.uppercase(locale)
}

private fun String.firstCodePoints(n: Int): String = substring(0, offsetByCodePoints(0, minOf(n, codePointCount(0, length))))

/** Separación (relleno en [gap]) y anillo de 2 por fuera del círculo, dentro de la caja de `diameter + 8`. */
private fun Modifier.hbAvatarRing(ring: Color, gap: Color): Modifier = drawBehind {
    val width = RING_WIDTH.toPx()
    val radius = size.minDimension / 2 - width / 2
    // La separación llega hasta debajo del anillo: sin rendija entre los dos bordes suavizados.
    drawCircle(color = gap, radius = radius)
    drawCircle(color = ring, radius = radius, style = Stroke(width))
}

/** Anillo y separación (medidos en `Tu posición` y `Ranking Card`, avatar M) y fundido de la foto (propuesta, P2). */
private val RING_WIDTH = HbBorder.thick
private val RING_GAP = 2.dp
private const val PHOTO_FADE_MS = 150

@Preview(name = "Claro")
@Preview(name = "Oscuro", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HbAvatarPreview() {
    HbTheme {
        Column(
            Modifier.background(HbTheme.colors.bgSurface).padding(HbSpacing.md),
            verticalArrangement = Arrangement.spacedBy(HbSpacing.md),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(HbSpacing.sm), verticalAlignment = Alignment.CenterVertically) {
                HbAvatarSize.entries.forEach { HbAvatar("marcos_vidal", photoUrl = null, size = it) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(HbSpacing.sm), verticalAlignment = Alignment.CenterVertically) {
                (1..4).forEach { rank ->
                    HbAvatar("iker_sola", photoUrl = null, size = HbAvatarSize.M, ring = HbAvatarRing.forRank(rank))
                }
            }
        }
    }
}
