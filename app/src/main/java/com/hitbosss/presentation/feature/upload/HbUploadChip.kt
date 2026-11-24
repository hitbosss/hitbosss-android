package com.hitbosss.presentation.feature.upload

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.absolutePadding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.view.ViewCompat
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.hitbosss.R
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.hbResourceLocale
import java.text.NumberFormat

/**
 * Indicador de la subida en curso dentro de la app (UPL-09.7/09.8). El Figma lo dibuja como el chip de la barra de
 * estado de la Live Update de Android 16 (ds-forms.md «Notificación de subida», columna Chip): sin Live Update (B30)
 * la app pinta el mismo chip (cápsula 62 × 24; logo + «65 %» en blanco): rojo de marca subiendo y negro con el logo en
 * un círculo rojo esperando conexión (% congelado). Solo informa: no se toca.
 */
@Composable
fun HbUploadChip(chip: UploadChip, modifier: Modifier = Modifier) {
    val colors = HbTheme.colors
    val percent = NumberFormat.getPercentInstance(hbResourceLocale()).format(percentOf(chip.fraction) / 100.0)
    val spoken = stringResource(
        if (chip.waiting) R.string.upload_notif_waiting_network else R.string.upload_notif_uploading,
        percent,
    )
    // Siempre los colores del Figma (rojo / negro con texto blanco), en claro y en oscuro.
    val container = if (chip.waiting) WAITING_CONTAINER else colors.bgBrand
    Row(
        modifier = modifier
            .height(CHIP_HEIGHT)
            .background(container, CircleShape)
            .padding(start = HbSpacing.xs2, end = HbSpacing.xs)
            // Sin región en vivo: anunciaría cada 1 %. TalkBack lo lee al llegar a él.
            .clearAndSetSemantics { contentDescription = spoken },
        horizontalArrangement = Arrangement.spacedBy(HbSpacing.xs2),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(LOGO_CIRCLE)
                .background(if (chip.waiting) colors.bgBrand else Color.Transparent, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_stat_hitbosss),
                contentDescription = null,
                tint = colors.contentOnBrand,
                modifier = Modifier.size(LOGO),
            )
        }
        HbText(percent, HbTheme.type.bodySBold, color = colors.contentOnBrand, maxLines = 1)
    }
}

/**
 * El chip en la raíz de la app, donde lo pone el Figma: en la barra de estado, centrado en su alto y a 64 dp del borde
 * **izquierdo** físico (justo tras la hora, también en RTL: Flujo 09 r0c4/r0c5). Si un recorte de cámara cae en ese
 * hueco, se corre a su derecha; con un recorte lateral (apaisado), se aparta de él. Va encima de lo que pinte ahí el
 * sistema (los primeros iconos de notificación, entre ellos el de la propia subida) y no tapa el contenido de ninguna
 * pantalla. Provisional: upload.md UPL-09.7 dice que el chip lo pinta el sistema (Live Update, B30); lo decide José.
 */
@Composable
internal fun UploadChipOverlay(chip: UploadChip, modifier: Modifier = Modifier) {
    val view = LocalView.current
    val density = LocalDensity.current
    // Se vuelve a leer cuando llegan (o cambian) los insets del recorte.
    val cutoutTop = WindowInsets.displayCutout.getTop(density)
    val cutoutLeft = WindowInsets.displayCutout.getLeft(density, LayoutDirection.Ltr)
    val cutouts = remember(view, cutoutTop, cutoutLeft) {
        ViewCompat.getRootWindowInsets(view)?.displayCutout?.boundingRects.orEmpty()
    }
    val start = with(density) { chipStart(cutouts.map { it.left.toDp() to it.right.toDp() }) }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
                .windowInsetsTopHeight(WindowInsets.statusBars)
                .heightIn(min = CHIP_HEIGHT),
            contentAlignment = Alignment.CenterStart,
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides view.layoutDirectionCompat()) {
                HbUploadChip(chip, Modifier.absolutePadding(left = start))
            }
        }
    }
}

/**
 * Borde izquierdo del chip: [CHIP_START] salvo que un recorte de cámara (sus bordes izquierdo y derecho) se cruce con
 * el chip; entonces, a [HbSpacing.xs] a la derecha de ese recorte.
 */
internal fun chipStart(cutouts: List<Pair<Dp, Dp>>): Dp {
    var start = CHIP_START
    cutouts.sortedBy { it.first.value }.forEach { (left, right) ->
        if (left < start + CHIP_WIDTH && right > start) start = right + HbSpacing.xs
    }
    return start
}

private fun android.view.View.layoutDirectionCompat(): LayoutDirection =
    if (layoutDirection == android.view.View.LAYOUT_DIRECTION_RTL) LayoutDirection.Rtl else LayoutDirection.Ltr

/** % entero hacia abajo (no enseña 100 % hasta que se publica); NaN → 0. */
internal fun percentOf(fraction: Float): Int =
    if (fraction.isNaN()) 0 else (fraction.coerceIn(0f, 1f) * 100).toInt()

private val CHIP_HEIGHT = 24.dp
private val LOGO_CIRCLE = 16.dp
private val LOGO = 10.dp

/** x del chip en el Flujo 09 (tras la hora). */
private val CHIP_START = 64.dp

/** Ancho del chip de la ficha (62), para apartarlo de los recortes. */
private val CHIP_WIDTH = 62.dp

/**
 * Chip de «Sin conexión» de la ficha: #111111 (`bg/inverse` en claro). En oscuro, ese negro desaparecería sobre el
 * fondo de la app: `bg/subtle` (propuesta, sin dibujo).
 */
private val WAITING_CONTAINER: Color
    @Composable get() = if (HbTheme.colors.isDark) HbTheme.colors.bgSubtle else HbTheme.colors.bgInverse

@Preview(name = "Claro")
@Preview(name = "Oscuro", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HbUploadChipPreview() {
    HbTheme {
        Column(
            Modifier.background(HbTheme.colors.bgCanvas).padding(HbSpacing.md),
            verticalArrangement = Arrangement.spacedBy(HbSpacing.xs),
        ) {
            HbUploadChip(UploadChip(0.65f, waiting = false))
            HbUploadChip(UploadChip(0.65f, waiting = true))
        }
    }
}
