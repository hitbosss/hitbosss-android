package com.hitbosss.presentation.designsystem.components

import android.content.res.Configuration
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.hitbosss.R
import com.hitbosss.core.dev.devTestTagsAsResourceId
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.designsystem.theme.HbMotion
import com.hitbosss.presentation.designsystem.theme.HbRadius
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme

/** Tipo del diálogo (ficha 9.03, eje Type): Destructive para acciones que no se pueden deshacer. */
enum class HbDialogType { Default, Destructive }

/**
 * Diálogo de confirmación o aviso del DS (ds-navigation-feedback.md, Dialog; sustituye a `HitPopup`): «diálogo de
 * Material con identidad HitBosss», en su propia ventana, encima de todo y con el velo `bg/overlay` (#111111 al 56 % en
 * claro, al 72 % en oscuro) también detrás de las barras del sistema.
 *
 * Tarjeta de 326 en una pantalla de 390 (32 a cada lado; como mucho 360), centrada en el área segura, radio 16, fondo
 * `bg/surface`, sin borde y padding 24: en Destructive el icono `error` de 28 en `content/error` y 16 por debajo; el
 * título (Title/M, mayúsculas), el mensaje 8 por debajo (Body/M, `content/secondary`) y, 16 por debajo, los botones en
 * fila, de igual ancho y con 8 entre ellos ([HbButton] M): «Cancelar» Tertiary y la acción Primary (Default) o
 * Destructive. Si el texto no cabe (letra grande, horizontal), título y mensaje se desplazan y los botones se quedan; si
 * una etiqueta no cabe en su mitad, los botones se apilan a todo el ancho con la acción arriba (sin dibujo).
 *
 * Atrás cierra (como Cancelar, con [onDismissRequest]). Tocar el velo también, salvo en Destructive (propuesta de la
 * spec, Preguntas 18). Entra con un fundido del velo y un fundido con escala de la tarjeta (no está especificado:
 * `HbMotion.durationFastMs`; con «Quitar animaciones», sin animación) y desaparece en cuanto quien lo llama lo quita de
 * la composición. TalkBack anuncia el título al abrirse (`paneTitle`) y el foco vuelve a la pantalla al cerrarse.
 *
 * @param title en frase («¿Quieres cerrar sesión?»); se pinta en mayúsculas.
 * @param confirmText la acción concreta («Cerrar sesión», «Eliminar»), no un «Confirmar» genérico.
 * @param onDismissRequest atrás, tocar fuera y, por defecto, «Cancelar». Quien llama quita el diálogo.
 * @param modifier va a la tarjeta.
 * @param dismissText `null` = un solo botón, la acción a todo el ancho (no está en el Figma: Preguntas 16).
 * @param onDismiss lo que hace «Cancelar» si no es lo mismo que [onDismissRequest].
 */
@Composable
fun HbDialog(
    type: HbDialogType,
    title: String,
    message: String,
    confirmText: String,
    onConfirm: () -> Unit,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    dismissText: String? = stringResource(R.string.common_cancel),
    onDismiss: () -> Unit = onDismissRequest,
    dismissOnClickOutside: Boolean = type == HbDialogType.Default,
) {
    val currentOnDismissRequest by rememberUpdatedState(onDismissRequest)
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            dismissOnBackPress = true,
            // El velo es nuestro y ocupa toda la ventana: el «fuera» lo decide él.
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        HbEdgeToEdgeDialogWindow()
        HbSystemBars()
        val appear = remember { Animatable(0f) }
        LaunchedEffect(Unit) { appear.animateTo(1f, tween(HbMotion.durationFastMs)) }
        Box(Modifier.fillMaxSize().devTestTagsAsResourceId()) {
            Box(
                Modifier
                    .matchParentSize()
                    .graphicsLayer { alpha = appear.value }
                    .background(HbTheme.colors.bgOverlay)
                    .pointerInput(dismissOnClickOutside) {
                        if (dismissOnClickOutside) detectTapGestures { currentOnDismissRequest() }
                    },
            )
            Box(
                Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(CARD_MARGIN),
                contentAlignment = Alignment.Center,
            ) {
                HbDialogCard(
                    type = type,
                    title = title,
                    message = message,
                    confirmText = confirmText,
                    onConfirm = onConfirm,
                    dismissText = dismissText,
                    onDismiss = onDismiss,
                    modifier = modifier.graphicsLayer {
                        alpha = appear.value
                        val scale = ENTER_SCALE + (1f - ENTER_SCALE) * appear.value
                        scaleX = scale
                        scaleY = scale
                    },
                )
            }
        }
    }
}

/** La tarjeta del diálogo, sin ventana ni velo (vista previa y [HbDialog]). */
@Composable
private fun HbDialogCard(
    type: HbDialogType,
    title: String,
    message: String,
    confirmText: String,
    onConfirm: () -> Unit,
    dismissText: String?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = HbTheme.colors
    Column(
        modifier = modifier
            .widthIn(max = CARD_MAX_WIDTH)
            .fillMaxWidth()
            .background(colors.bgSurface, SHAPE)
            // Un toque en la tarjeta (fuera de los botones) no llega al velo.
            .pointerInput(Unit) { detectTapGestures { } }
            .semantics { paneTitle = title }
            .padding(HbSpacing.xl),
    ) {
        Column(
            Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState()),
        ) {
            if (type == HbDialogType.Destructive) {
                // Decorativo: el título y el botón ya dicen que es destructivo.
                Icon(
                    painter = painterResource(HbIcons.Error),
                    contentDescription = null,
                    modifier = Modifier.size(DESTRUCTIVE_ICON),
                    tint = colors.contentError,
                )
                Spacer(Modifier.height(HbSpacing.md))
            }
            HbText(text = title, style = HbTheme.type.titleM, color = colors.contentPrimary)
            Spacer(Modifier.height(HbSpacing.xs))
            HbText(text = message, style = HbTheme.type.bodyM, color = colors.contentSecondary)
        }
        Spacer(Modifier.height(HbSpacing.md))
        DialogButtons(
            confirm = {
                HbButton(
                    text = confirmText,
                    onClick = onConfirm,
                    type = if (type == HbDialogType.Destructive) HbButtonType.Destructive else HbButtonType.Primary,
                    size = HbButtonSize.M,
                )
            },
            dismiss = dismissText?.let { text ->
                {
                    HbButton(
                        text = text,
                        onClick = onDismiss,
                        type = HbButtonType.Tertiary,
                        size = HbButtonSize.M,
                    )
                }
            },
        )
    }
}

/**
 * Botones del diálogo. Como la ficha: en fila, de igual ancho, con 8 entre ellos y «Cancelar» a la izquierda. Si alguna
 * etiqueta no cabe en su mitad (letra grande, textos largos; sin dibujo), uno encima de otro a todo el ancho, con la
 * acción arriba (el orden de la alerta de iOS de la ficha), para no cortar la etiqueta. Un solo botón va a todo el ancho.
 *
 * Los botones M miden 36 y reservan una zona táctil de 48: el layout mide lo visible (los huecos de la ficha son entre
 * botones visibles) y las zonas sobresalen 6 por arriba y por abajo, sobre el hueco de 16 y el padding de 24. Apilados,
 * se separan lo justo para que las dos zonas no se pisen (12).
 */
@Composable
private fun DialogButtons(confirm: @Composable () -> Unit, dismiss: (@Composable () -> Unit)?) {
    Layout(content = { confirm(); dismiss?.invoke() }) { measurables, constraints ->
        val width = constraints.maxWidth
        val gap = HbSpacing.xs.roundToPx()
        val visual = HbButtonSize.M.height.roundToPx()
        val confirmMeasurable = measurables[0]
        val dismissMeasurable = measurables.getOrNull(1)
        fun Measurable.measureWidth(w: Int) = measure(constraints.copy(minWidth = w, maxWidth = w))
        // Lo que sobresale la zona táctil por arriba (y por abajo) de lo visible.
        fun Placeable.overflow() = (height - visual.coerceAtMost(height)) / 2
        val half = (width - gap) / 2
        when {
            dismissMeasurable == null -> {
                val confirmButton = confirmMeasurable.measureWidth(width)
                layout(width, confirmButton.height - 2 * confirmButton.overflow()) {
                    confirmButton.placeRelative(0, -confirmButton.overflow())
                }
            }
            measurables.all { it.maxIntrinsicWidth(constraints.maxHeight) <= half } -> {
                val dismissButton = dismissMeasurable.measureWidth(half)
                val confirmButton = confirmMeasurable.measureWidth(width - half - gap)
                layout(width, confirmButton.height - 2 * confirmButton.overflow()) {
                    dismissButton.placeRelative(0, -dismissButton.overflow())
                    confirmButton.placeRelative(half + gap, -confirmButton.overflow())
                }
            }
            else -> {
                val confirmButton = confirmMeasurable.measureWidth(width)
                val dismissButton = dismissMeasurable.measureWidth(width)
                val confirmVisible = confirmButton.height - 2 * confirmButton.overflow()
                val dismissVisible = dismissButton.height - 2 * dismissButton.overflow()
                val stackGap = maxOf(gap, confirmButton.overflow() + dismissButton.overflow())
                layout(width, confirmVisible + stackGap + dismissVisible) {
                    confirmButton.placeRelative(0, -confirmButton.overflow())
                    dismissButton.placeRelative(0, confirmVisible + stackGap - dismissButton.overflow())
                }
            }
        }
    }
}

private val SHAPE = RoundedCornerShape(HbRadius.md)

/** Margen de la tarjeta (326 en 390) y ancho máximo en pantallas anchas (propuesta de la spec: 326–360). */
private val CARD_MARGIN = HbSpacing.xl2
private val CARD_MAX_WIDTH = 360.dp

private val DESTRUCTIVE_ICON = 28.dp

/** Escala de la tarjeta al empezar a entrar. */
private const val ENTER_SCALE = 0.9f

// El diálogo vive en su propia ventana: aquí, la tarjeta sobre el velo.
@Preview(name = "Claro", widthDp = 390)
@Preview(name = "Oscuro", widthDp = 390, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HbDialogPreview() {
    HbTheme {
        Column(
            Modifier
                .background(HbTheme.colors.bgCanvas)
                .background(HbTheme.colors.bgOverlay)
                .padding(CARD_MARGIN),
            verticalArrangement = Arrangement.spacedBy(HbSpacing.md),
        ) {
            HbDialogType.entries.forEach { type ->
                HbDialogCard(
                    type = type,
                    title = stringResource(R.string.settings_logout_title),
                    message = stringResource(R.string.settings_logout_message),
                    confirmText = stringResource(
                        if (type == HbDialogType.Destructive) R.string.common_delete else R.string.settings_logout,
                    ),
                    onConfirm = {},
                    dismissText = stringResource(R.string.common_cancel),
                    onDismiss = {},
                )
            }
        }
    }
}
