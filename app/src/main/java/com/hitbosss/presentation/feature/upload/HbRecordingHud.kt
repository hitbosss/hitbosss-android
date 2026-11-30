package com.hitbosss.presentation.feature.upload

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.hitbosss.R
import com.hitbosss.presentation.designsystem.components.HbButtonSize
import com.hitbosss.presentation.designsystem.components.HbIconButton
import com.hitbosss.presentation.designsystem.components.HbRecordButton
import com.hitbosss.presentation.designsystem.components.HbRecordState
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.designsystem.theme.HbBorder
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme

/** Paso que se graba: tramo de la barra de progreso que va en rojo (UPL-09.4 / 09.5). */
enum class HbRecordingStep { Plates, Lift }

/**
 * HUD de la grabación (upload.md «Componentes propios del área», UPL-09.4/09.5), encima de la cámara y siempre en
 * oscuro: marco rojo con resplandor interior (graba), rejilla 3×3, arriba ← · píldora de tiempo (punto rojo + «00:09»)
 * · cambiar cámara y, debajo, la píldora del paso; abajo, degradado oscuro, barra de progreso de dos tramos (el paso
 * activo en rojo, el hecho en blanco, el que falta en gris) y el [HbRecordButton] del paso.
 *
 * Sin [step] es la cámara en espera tras aceptar la guía (F15.21, sin dibujo): sin marco rojo, sin píldoras ni barra de
 * progreso (no se graba), con la rejilla, ←, cambiar cámara y el Botón grabar en «Empezar grabación».
 *
 * Medidas del .fig (marco de 390 × 844): fila de arriba centrada a 72, píldoras de 27 de alto con 12 / 16 de margen
 * interior, píldora del paso a 16 de la fila; barra de 3 a 16 de los lados con 8 entre tramos, 20 por encima del botón.
 * Velos de la pantalla (los degradados de `#111111` del .fig, en todos los estados): arriba del 75 % a nada en el 22 %
 * del alto; abajo de nada en el 60 % al 90 % en el 95 %.
 */
@Composable
internal fun HbRecordingHud(
    step: HbRecordingStep?,
    elapsed: String?,
    stepLabel: String?,
    buttonState: HbRecordState,
    onBack: () -> Unit,
    onSwitchCamera: () -> Unit,
    onRecordButton: () -> Unit,
    modifier: Modifier = Modifier,
) {
    HbTheme(darkTheme = true) {
        val colors = HbTheme.colors
        val frame = if (step != null) Modifier.recordingFrame(colors.bgBrand) else Modifier
        Box(modifier.fillMaxSize().recordingScrims(colors.bgCanvas).then(frame).recordingGrid(colors.contentPrimary)) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(top = HbSpacing.xs),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(Modifier.fillMaxWidth().padding(horizontal = HbSpacing.xs2)) {
                    HbIconButton(
                        icon = painterResource(HbIcons.ArrowBack),
                        contentDescription = stringResource(R.string.common_back),
                        onClick = onBack,
                        modifier = Modifier.align(Alignment.CenterStart),
                        size = HbButtonSize.L,
                    )
                    if (elapsed != null) TimePill(elapsed, Modifier.align(Alignment.Center))
                    HbIconButton(
                        icon = painterResource(HbIcons.Cameraswitch),
                        contentDescription = stringResource(R.string.upload_record_switch_camera),
                        onClick = onSwitchCamera,
                        modifier = Modifier.align(Alignment.CenterEnd),
                        size = HbButtonSize.L,
                    )
                }
                if (stepLabel != null) {
                    Spacer(Modifier.height(STEP_PILL_GAP))
                    Pill(Modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
                        HbText(text = stepLabel, style = HbTheme.type.titleS, color = colors.contentPrimary, maxLines = 1)
                    }
                }
            }
            RecordControls(
                buttonState = buttonState,
                onRecordButton = onRecordButton,
                modifier = Modifier.align(Alignment.BottomCenter),
                progress = { if (step != null) StepProgress(step) else Spacer(Modifier.height(PROGRESS_HEIGHT)) },
            )
        }
    }
}

/**
 * Lo de abajo del HUD, en el mismo sitio en espera y en los dos pasos: [progress] (o su hueco), 20 y el Botón
 * grabar con su etiqueta, a 16 de la barra del sistema (el velo oscuro lo pinta el HUD).
 */
@Composable
internal fun RecordControls(
    buttonState: HbRecordState,
    onRecordButton: () -> Unit,
    modifier: Modifier = Modifier,
    progress: @Composable () -> Unit = { Spacer(Modifier.height(PROGRESS_HEIGHT)) },
) {
    Column(
        modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(top = HbSpacing.xl5, bottom = HbSpacing.md),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        progress()
        Spacer(Modifier.height(HbSpacing.lg))
        HbRecordButton(state = buttonState, onClick = onRecordButton)
    }
}

/** Píldora negra translúcida del HUD (tiempo y paso). */
@Composable
private fun Pill(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(
        modifier
            .height(PILL_HEIGHT)
            .background(HbTheme.colors.bgOverlay, CircleShape)
            .padding(horizontal = HbSpacing.md),
        contentAlignment = Alignment.Center,
    ) { content() }
}

@Composable
private fun TimePill(elapsed: String, modifier: Modifier = Modifier) {
    val colors = HbTheme.colors
    Row(
        modifier
            .height(PILL_HEIGHT)
            .background(colors.bgOverlay, CircleShape)
            .padding(horizontal = HbSpacing.sm),
        horizontalArrangement = Arrangement.spacedBy(HbSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(REC_DOT).background(colors.bgBrand, CircleShape))
        HbText(text = elapsed, style = HbTheme.type.figureS, color = colors.contentPrimary, maxLines = 1)
    }
}

/** Barra de dos tramos: Discos y barra · Levantamiento. */
@Composable
private fun StepProgress(step: HbRecordingStep) {
    val colors = HbTheme.colors
    val first = if (step == HbRecordingStep.Plates) colors.bgBrand else colors.contentPrimary
    val second = if (step == HbRecordingStep.Lift) colors.bgBrand else colors.bgMuted
    Row(
        Modifier.fillMaxWidth().padding(horizontal = HbSpacing.md),
        horizontalArrangement = Arrangement.spacedBy(HbSpacing.xs),
    ) {
        Box(Modifier.weight(1f).height(PROGRESS_HEIGHT).background(first))
        Box(Modifier.weight(1f).height(PROGRESS_HEIGHT).background(second))
    }
}

/** Velos de arriba y abajo de la pantalla de grabación (.fig «Pantalla / Grabar»). */
private fun Modifier.recordingScrims(base: Color): Modifier = drawBehind {
    drawRect(Brush.verticalGradient(0f to base.copy(alpha = TOP_SCRIM_ALPHA), TOP_SCRIM_END to Color.Transparent))
    drawRect(
        Brush.verticalGradient(
            BOTTOM_SCRIM_START to Color.Transparent,
            BOTTOM_SCRIM_END to base.copy(alpha = BOTTOM_SCRIM_ALPHA),
            1f to base.copy(alpha = BOTTOM_SCRIM_ALPHA),
        ),
    )
}

/** Marco rojo de [FRAME_WIDTH] con el halo interior del .fig (20 % de marca que se apaga a [GLOW] de cada borde). */
private fun Modifier.recordingFrame(brand: Color): Modifier = this
    .drawBehind {
        val glow = GLOW.toPx()
        val edge = brand.copy(alpha = GLOW_ALPHA)
        drawRect(Brush.verticalGradient(listOf(edge, Color.Transparent), endY = glow), size = Size(size.width, glow))
        drawRect(
            Brush.verticalGradient(listOf(Color.Transparent, edge), startY = size.height - glow, endY = size.height),
            topLeft = Offset(0f, size.height - glow),
            size = Size(size.width, glow),
        )
        drawRect(Brush.horizontalGradient(listOf(edge, Color.Transparent), endX = glow), size = Size(glow, size.height))
        drawRect(
            Brush.horizontalGradient(listOf(Color.Transparent, edge), startX = size.width - glow, endX = size.width),
            topLeft = Offset(size.width - glow, 0f),
            size = Size(glow, size.height),
        )
    }
    .border(FRAME_WIDTH, brand)

/** Rejilla 3×3 a todo el marco: líneas finas blancas al 30 %. */
private fun Modifier.recordingGrid(line: Color): Modifier = drawBehind {
    val color = line.copy(alpha = GRID_ALPHA)
    val stroke = HbBorder.thin.toPx()
    for (i in 1..2) {
        val x = size.width * i / 3
        val y = size.height * i / 3
        drawLine(color, Offset(x, 0f), Offset(x, size.height), stroke)
        drawLine(color, Offset(0f, y), Offset(size.width, y), stroke)
    }
}

private val PILL_HEIGHT = 27.dp
private val REC_DOT = 8.dp

/** De la fila de arriba (48) a la píldora del paso: centros a 72 y 125. */
private val STEP_PILL_GAP = 16.dp
private val PROGRESS_HEIGHT = 3.dp
private val GLOW = 56.dp
private const val GLOW_ALPHA = 0.2f
private val FRAME_WIDTH = 1.5.dp
private const val TOP_SCRIM_ALPHA = 0.75f
private const val TOP_SCRIM_END = 0.22f
private const val BOTTOM_SCRIM_START = 0.6f
private const val BOTTOM_SCRIM_END = 0.95f
private const val BOTTOM_SCRIM_ALPHA = 0.9f
private const val GRID_ALPHA = 0.3f

@Preview(name = "Paso 1", widthDp = 390, heightDp = 844)
@Preview(name = "Paso 2", widthDp = 390, heightDp = 844, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HbRecordingHudPreview() {
    HbTheme {
        Box(Modifier.fillMaxSize().background(HbTheme.colors.bgSubtle)) {
            HbRecordingHud(
                step = HbRecordingStep.Plates,
                elapsed = "00:09",
                stepLabel = stringResource(R.string.upload_record_hud_lift),
                buttonState = HbRecordState.Lift,
                onBack = {},
                onSwitchCamera = {},
                onRecordButton = {},
            )
        }
    }
}
