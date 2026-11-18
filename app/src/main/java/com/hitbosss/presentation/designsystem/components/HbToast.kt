package com.hitbosss.presentation.designsystem.components

import android.content.res.Configuration
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SnackbarVisuals
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.GlobalPositionAwareModifierNode
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.node.invalidateMeasurement
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
import com.hitbosss.R
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.designsystem.theme.HbElevation
import com.hitbosss.presentation.designsystem.theme.HbRadius
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.LocalHbColors
import com.hitbosss.presentation.designsystem.theme.hbShadow
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/** Tipo del Toast (ficha 9.02, eje Type): da el color de la franja y el icono por defecto. */
enum class HbToastType(@DrawableRes internal val defaultIcon: Int) {
    Success(HbIcons.Check),
    Error(HbIcons.Error),
    Info(HbIcons.InfoFill),
}

/**
 * Lo que pinta un Toast, para la cola de un `SnackbarHostState` ([showHbToast]).
 *
 * @param icon `HbIcons.X`; `null` = el del tipo (`check`, `error`, `info`). Info lleva el del mensaje (p. ej.
 *   `WifiOff` en «Sin conexión»).
 * @param duration Short = 4 s y Long = 8 s (B31; no los 10 s de M3), con el tiempo que pida la accesibilidad del
 *   sistema si es mayor. Por defecto, Short sin acción y Long con acción.
 * @param withDismissAction el Toast de Android no tiene aspa: se ignora.
 */
data class HbToastVisuals(
    val type: HbToastType,
    override val message: String,
    override val actionLabel: String? = null,
    @DrawableRes val icon: Int? = null,
    override val duration: SnackbarDuration =
        if (actionLabel == null) SnackbarDuration.Short else SnackbarDuration.Long,
    override val withDismissAction: Boolean = false,
) : SnackbarVisuals

/**
 * Pone un Toast en la cola de [HbToastHost] y espera a que se vaya: `ActionPerformed` si se tocó la acción;
 * `Dismissed` si pasó su tiempo.
 */
suspend fun SnackbarHostState.showHbToast(
    type: HbToastType,
    message: String,
    actionLabel: String? = null,
    @DrawableRes icon: Int? = null,
): SnackbarResult = showSnackbar(HbToastVisuals(type, message, actionLabel, icon))

/**
 * La cola del [HbToastHost] global de la app (lo pone el shell, F2.1): `LocalHbToastHostState.current.showHbToast(…)`
 * desde la `Route` de una pantalla. Sin shell no hay sitio donde pintar el Toast: error.
 */
val LocalHbToastHostState = staticCompositionLocalOf<SnackbarHostState> {
    error("Sin HbToastHost: el SnackbarHostState global lo da el shell de la app")
}

/** Valores por defecto de [HbToastHost]. */
object HbToastHostDefaults {
    /** Barra de navegación del sistema, teclado y recortes laterales: lo que el Toast no puede tapar ni quedar debajo. */
    val windowInsets: WindowInsets
        @Composable get() = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
}

/**
 * Sitio de los Toast (ds-navigation-feedback.md, Toast; B31): snackbar inferior, de uno en uno (la cola de
 * [hostState]), con la entrada y salida de `SnackbarHost` de M3 y el anuncio a TalkBack sin mover el foco
 * (`liveRegion` educado). Cada Toast se va a los 4 s (sin acción) o a los 8 s (con acción), o tras el tiempo de
 * lectura que tenga puesto el usuario en Accesibilidad si es mayor.
 *
 * Va anclado abajo, a todo el ancho: en el hueco `snackbarHost` del `Scaffold` (que lo pone encima de la barra de
 * pestañas y del FAB) o alineado abajo (`Alignment.BottomCenter`) en una caja a pantalla completa; en otro sitio los
 * insets no cuadran. Deja el Toast a 10 de lo que tenga debajo (medido sobre la barra de pestañas, Metricas/Fisico/
 * Flujo 01) y a 16 de los lados (como mucho 448 de ancho: B32), y fuera de [windowInsets]: de cada lado (abajo,
 * izquierda, derecha) solo aplica la parte del inset que llega más adentro que el borde del host. Con la barra de
 * pestañas debajo no vuelve a sumar la barra del sistema; con el teclado abierto sube por encima de él; y si el
 * `Scaffold` ya lo apartó de la barra de 3 botones lateral (apaisado), no lo aparta otra vez. En ese caso el margen del
 * otro lado sale mayor que 16: el `Scaffold` de M3 centra el hueco del snackbar en todo el ancho y luego lo corre el
 * inset izquierdo.
 *
 * @param modifier va al contenedor (a todo el ancho; no es tocable fuera del Toast).
 */
@Composable
fun HbToastHost(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier,
    windowInsets: WindowInsets = HbToastHostDefaults.windowInsets,
) {
    val current = hostState.currentSnackbarData
    val accessibilityManager = LocalAccessibilityManager.current
    // El tiempo lo pone el DS (B31). El de M3 sigue corriendo (Short = 4 s, Long = 10 s) y nunca llega antes.
    LaunchedEffect(current) {
        val visuals = current?.visuals ?: return@LaunchedEffect
        val millis = visuals.hbToastMillis() ?: return@LaunchedEffect
        delay(
            accessibilityManager?.calculateRecommendedTimeoutMillis(
                originalTimeoutMillis = millis,
                containsIcons = true,
                containsText = true,
                containsControls = visuals.actionLabel != null,
            ) ?: millis,
        )
        current.dismiss()
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .uncoveredInsetsPadding(windowInsets)
            .padding(start = HbSpacing.md, end = HbSpacing.md, bottom = HOST_BOTTOM_GAP),
        contentAlignment = Alignment.BottomCenter,
    ) {
        SnackbarHost(hostState, Modifier.widthIn(max = TOAST_MAX_WIDTH)) { data -> HbToast(data) }
    }
}

/**
 * Toast del DS en Android para un [SnackbarData] (lo pinta [HbToastHost]). Con [HbToastVisuals] toma su tipo e icono;
 * con otros `SnackbarVisuals`, Info. La acción lo cierra con `ActionPerformed`.
 */
@Composable
fun HbToast(data: SnackbarData, modifier: Modifier = Modifier) {
    val visuals = data.visuals
    val hb = visuals as? HbToastVisuals
    HbToastContent(
        type = hb?.type ?: HbToastType.Info,
        message = visuals.message,
        modifier = modifier,
        actionLabel = visuals.actionLabel,
        icon = hb?.icon,
        onAction = data::performAction,
    )
}

/**
 * El Toast pintado (ficha 9.02, Android): ancho del hueco, alto mínimo 48 (la hoja de variantes y las pantallas; la
 * ficha lo dibuja a 56, Preguntas 11) que crece con el texto, radio 8, fondo `bg/inverse` y sombra Floating. Franja recta
 * de 4 a la izquierda del color del tipo (la recortan las esquinas), icono de 20 a 20 del borde, mensaje Body/M/SemiBold
 * a 52 con 4 arriba y abajo (dos líneas caben en 48) y la acción opcional a la derecha, en mayúsculas (Label/M/Bold,
 * `content/inverse`). La acción es el [HbButton] Secondary M: su fondo es el mismo `bg/inverse` del Toast (solo se ve
 * al pulsarlo), la etiqueta acaba a 20 del borde, queda a 16 del mensaje como mínimo y se toca en 48. Sin acción, el
 * texto acaba a 20.
 */
@Composable
internal fun HbToastContent(
    type: HbToastType,
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    @DrawableRes icon: Int? = null,
    onAction: () -> Unit = {},
) {
    val colors = HbTheme.colors
    val stripe = when (type) {
        HbToastType.Success -> colors.contentSuccess
        HbToastType.Error -> colors.bgError
        HbToastType.Info -> colors.bgBrand
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .hbShadow(HbElevation.Floating, SHAPE)
            .clip(SHAPE)
            .background(colors.bgInverse)
            .drawBehind {
                val width = STRIPE_WIDTH.toPx()
                val x = if (layoutDirection == LayoutDirection.Rtl) size.width - width else 0f
                drawRect(stripe, topLeft = Offset(x, 0f), size = Size(width, size.height))
            }
            .heightIn(min = MIN_HEIGHT)
            .padding(start = STRIPE_WIDTH + HbSpacing.md, end = if (actionLabel != null) HbSpacing.xs2 else HbSpacing.lg),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(icon ?: type.defaultIcon),
            contentDescription = null,
            modifier = Modifier.size(ICON_SIZE),
            tint = colors.contentInverse,
        )
        Spacer(Modifier.width(HbSpacing.sm))
        HbText(
            text = message,
            style = HbTheme.type.bodyMSemiBold,
            modifier = Modifier
                .weight(1f)
                .padding(vertical = HbSpacing.xs2),
            color = colors.contentInverse,
        )
        if (actionLabel != null) {
            HbButton(text = actionLabel, onClick = onAction, type = HbButtonType.Secondary, size = HbButtonSize.M)
        }
    }
}

/** Tiempo base de un Toast (B31): Short 4 s, Long 8 s; Indefinite, `null` (hasta que se toque o se quite). */
internal fun SnackbarVisuals.hbToastMillis(): Long? = when (duration) {
    SnackbarDuration.Short -> TOAST_SHORT_MS
    SnackbarDuration.Long -> TOAST_LONG_MS
    SnackbarDuration.Indefinite -> null
}

internal const val TOAST_SHORT_MS = 4_000L
internal const val TOAST_LONG_MS = 8_000L

private val SHAPE = RoundedCornerShape(HbRadius.xs)
private val MIN_HEIGHT = 48.dp
private val STRIPE_WIDTH = 4.dp
private val ICON_SIZE = 20.dp

/** Separación con lo que haya debajo (medida: 10 sobre la barra de pestañas en Metricas/Fisico/Flujo 01). */
private val HOST_BOTTOM_GAP = 10.dp

/** Ancho máximo en pantallas anchas: el layout compact de 480 (B32) menos los 16 de cada lado. */
private val TOAST_MAX_WIDTH = 448.dp

/**
 * Zonas de las pantallas sobre las que se apoyan los Toast de la ventana ([hbToastAnchor]): una pantalla puede pedir
 * que el Toast salga encima de su acción principal en vez de en el borde de abajo (LOG-02.B: el snackbar va «justo
 * encima del botón principal»; sigue siendo inferior, B31). La da el shell con [LocalHbToastAnchors] y su [HbToastHost]
 * suma [insets] a los suyos: trata la zona como una barra más de abajo y deja el Toast a 10 de su borde superior; y lo
 * pinta con el tema de la pantalla de la zona ([darkTheme]): el Toast va invertido respecto a lo que tiene detrás,
 * también en una pantalla siempre oscura con el sistema en claro (Acceso). Si hay varias zonas a la vez (la pantalla
 * que entra y la que sale), manda la última que entró.
 */
@Stable
class HbToastAnchors {
    private val anchors = mutableStateListOf<HbToastAnchorNode>()

    /** Inset de abajo: del borde inferior de la ventana al superior de la zona que manda; 0 sin zona. */
    val insets: WindowInsets = object : WindowInsets {
        override fun getLeft(density: Density, layoutDirection: LayoutDirection) = 0
        override fun getTop(density: Density) = 0
        override fun getRight(density: Density, layoutDirection: LayoutDirection) = 0
        override fun getBottom(density: Density) = anchors.lastOrNull()?.spaceAbove ?: 0
    }

    /** Tema (oscuro o no) de la pantalla de la zona que manda; `null` sin zona (el de la ventana). */
    val darkTheme: Boolean?
        get() = anchors.lastOrNull()?.darkTheme

    internal fun add(node: HbToastAnchorNode) {
        anchors += node
    }

    internal fun remove(node: HbToastAnchorNode) {
        anchors -= node
    }
}

/** Las zonas de apoyo de los Toast de la ventana; `null` fuera del shell ([hbToastAnchor] no hace nada). */
val LocalHbToastAnchors = staticCompositionLocalOf<HbToastAnchors?> { null }

/**
 * Los Toast de la ventana salen encima de este elemento (su borde superior) mientras esté en pantalla, en vez de en el
 * borde de abajo: la zona de la acción principal de la pantalla (LOG-02.B). Ver [HbToastAnchors].
 */
fun Modifier.hbToastAnchor(): Modifier = this then HbToastAnchorElement()

// Clase normal y no `data class`/`data object`: ver HbLineBoxElement (lint).
private class HbToastAnchorElement : ModifierNodeElement<HbToastAnchorNode>() {
    override fun create() = HbToastAnchorNode()

    override fun update(node: HbToastAnchorNode) = Unit

    override fun InspectorInfo.inspectableProperties() {
        name = "hbToastAnchor"
    }

    override fun equals(other: Any?): Boolean = other is HbToastAnchorElement

    override fun hashCode(): Int = HbToastAnchorElement::class.hashCode()
}

internal class HbToastAnchorNode :
    Modifier.Node(), CompositionLocalConsumerModifierNode, GlobalPositionAwareModifierNode {

    /** Px del borde inferior de la ventana al superior de este elemento. */
    var spaceAbove by mutableIntStateOf(0)
        private set

    /** El tema de la pantalla donde está el elemento. */
    var darkTheme by mutableStateOf(false)
        private set

    private var anchors: HbToastAnchors? = null

    // Las CompositionLocal se leen al colocarse (cuando se usan), no en onAttach: ahí no llegarían sus cambios.
    override fun onGloballyPositioned(coordinates: LayoutCoordinates) {
        darkTheme = currentValueOf(LocalHbColors).isDark
        val current = currentValueOf(LocalHbToastAnchors)
        if (current !== anchors) {
            anchors?.remove(this)
            anchors = current?.also { it.add(this) }
        }
        val root = coordinates.findRootCoordinates()
        val bounds = root.localBoundingBoxOf(coordinates, clipBounds = false)
        spaceAbove = (root.size.height - bounds.top).roundToInt().coerceAtLeast(0)
    }

    override fun onDetach() {
        anchors?.remove(this)
        anchors = null
    }
}

/**
 * Padding con [insets] abajo, a la izquierda y a la derecha, pero de cada lado solo la parte del inset que llega más
 * adentro que ese borde de este nodo: lo que ya haya entre el nodo y el borde de la ventana (una barra, un FAB, el
 * apartado que pone el `Scaffold`) cuenta como separación de la barra del sistema, el teclado o el recorte.
 */
private fun Modifier.uncoveredInsetsPadding(insets: WindowInsets): Modifier = this then UncoveredInsetsPaddingElement(insets)

private class UncoveredInsetsPaddingElement(val insets: WindowInsets) :
    ModifierNodeElement<UncoveredInsetsPaddingNode>() {
    override fun create() = UncoveredInsetsPaddingNode(insets)

    override fun update(node: UncoveredInsetsPaddingNode) {
        node.insets = insets
        node.invalidateMeasurement()
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "uncoveredInsetsPadding"
        properties["insets"] = insets
    }

    override fun equals(other: Any?): Boolean =
        this === other || (other is UncoveredInsetsPaddingElement && insets == other.insets)

    override fun hashCode(): Int = insets.hashCode()
}

private class UncoveredInsetsPaddingNode(var insets: WindowInsets) :
    Modifier.Node(), LayoutModifierNode, GlobalPositionAwareModifierNode {

    // Px entre cada borde de este nodo y el de la ventana. Se leen al medir: si cambian, se vuelve a medir. El padding
    // no mueve los bordes exteriores del nodo (a lo ancho lo pone el padre; abajo, el Scaffold o la caja lo anclan).
    private var spaceLeft by mutableIntStateOf(0)
    private var spaceRight by mutableIntStateOf(0)
    private var spaceBelow by mutableIntStateOf(0)

    override fun onGloballyPositioned(coordinates: LayoutCoordinates) {
        val root = coordinates.findRootCoordinates()
        val bounds = root.localBoundingBoxOf(coordinates, clipBounds = false)
        spaceLeft = bounds.left.roundToInt().coerceAtLeast(0)
        spaceRight = (root.size.width - bounds.right).roundToInt().coerceAtLeast(0)
        spaceBelow = (root.size.height - bounds.bottom).roundToInt().coerceAtLeast(0)
    }

    override fun MeasureScope.measure(measurable: Measurable, constraints: Constraints): MeasureResult {
        val left = (insets.getLeft(this, layoutDirection) - spaceLeft).coerceAtLeast(0)
        val right = (insets.getRight(this, layoutDirection) - spaceRight).coerceAtLeast(0)
        val bottom = (insets.getBottom(this) - spaceBelow).coerceAtLeast(0)
        val placeable = measurable.measure(constraints.offset(horizontal = -(left + right), vertical = -bottom))
        val width = constraints.constrainWidth(placeable.width + left + right)
        val height = constraints.constrainHeight(placeable.height + bottom)
        return layout(width, height) { placeable.place(left, 0) }
    }
}

@Preview(name = "Claro", widthDp = 390)
@Preview(name = "Oscuro", widthDp = 390, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HbToastPreview() {
    HbTheme {
        Column(
            Modifier.background(HbTheme.colors.bgCanvas).padding(HbSpacing.md),
            verticalArrangement = Arrangement.spacedBy(HbSpacing.md),
        ) {
            val message = stringResource(R.string.common_unexpected_error_msg)
            HbToastContent(HbToastType.Success, stringResource(R.string.common_something_wrong))
            HbToastContent(HbToastType.Error, message, actionLabel = stringResource(R.string.common_continue))
            HbToastContent(HbToastType.Info, message, icon = HbIcons.WifiOff, actionLabel = stringResource(R.string.common_accept))
        }
    }
}
