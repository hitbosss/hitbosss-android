package com.hitbosss.presentation.feature.upload

import android.content.res.Configuration
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.AlignmentLine
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.hitbosss.R
import com.hitbosss.core.format.formatWeightValue
import com.hitbosss.core.format.symbol
import com.hitbosss.domain.model.WeightUnit
import com.hitbosss.presentation.designsystem.components.hbRipple
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.designsystem.theme.HbBorder
import com.hitbosss.presentation.designsystem.theme.HbRadius
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.hbResourceLocale

/**
 * Desglose del peso de Subir Hit (upload.md «Componentes propios del área», UPL-09.1, UPL-10): tarjeta con borde y
 * radio 24 (.fig: 1 + 16 de margen, 8 entre filas), cabecera de 20 «Desglose del peso» con la «i» de 20 y su zona de
 * 48 (abre la ayuda, UPL-10.A2) y los dos campos, Discos + Barra
 * ([HbWeightTile]). Discos pasa a Barra con «Siguiente» y Barra cierra el teclado con «Listo» (UPL-10.1–10.5). Con
 * [platesError], el tile de Discos con el borde de error y la línea «Añade el peso de los discos» (UPL-10.A1). Con
 * [maxError] (el total pasa del tope, F15.17, sin Figma), los dos tiles con el borde de error y esa línea, igual que
 * UPL-10.A1.
 *
 * @param unit la del usuario: su símbolo («kg»/«lbs», en mayúsculas por el estilo) y, para TalkBack, su nombre.
 * @param onFocusChange un campo gana o pierde el foco (el ViewModel redondea al perderlo).
 * @param onDone «Listo» en Barra: quien llama quita el foco.
 */
@Composable
internal fun HbWeightBreakdown(
    plates: String,
    bar: String,
    unit: WeightUnit,
    platesError: Boolean,
    maxError: String?,
    onWeightChange: (WeightField, String) -> Unit,
    onFocusChange: (WeightField, Boolean) -> Unit,
    onInfo: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = HbTheme.colors
    val shape = RoundedCornerShape(HbRadius.xl)
    val barFocus = remember { FocusRequester() }
    val infoLabel = stringResource(R.string.upload_help_title)
    val symbol = unit.symbol
    val platesRequired = stringResource(R.string.upload_plates_required)
    Column(
        modifier
            .fillMaxWidth()
            // Sin recorte: la zona táctil de la «i» sobresale 3 por encima de la tarjeta (fondo y borde ya van con forma).
            .background(c.bgSurface, shape)
            .border(HbBorder.thin, c.borderDefault, shape)
            // El .fig cuenta el borde dentro del padding.
            .padding(HbBorder.thin + HbSpacing.md),
    ) {
        Row(Modifier.fillMaxWidth().height(HEADER_HEIGHT), verticalAlignment = Alignment.CenterVertically) {
            HbText(
                stringResource(R.string.upload_weight_breakdown),
                HbTheme.type.labelSSemiBold,
                color = c.contentSecondary,
                modifier = Modifier.weight(1f),
            )
            Box(
                Modifier
                    // Zona de 48 × 48 que no baja de los 8 que hay hasta los tiles (no pisa el de Barra): sobresale 20 por
                    // arriba, sobre el margen de la tarjeta y el hueco entre tarjetas, donde no hay nada tocable.
                    .touchTargetOverflow(top = INFO_TOUCH_TOP, bottom = HbSpacing.xs)
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClickLabel = infoLabel, onClick = onInfo)
                    .semantics { contentDescription = infoLabel }
                    .testTag(UPLOAD_INFO_TAG),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painterResource(HbIcons.InfoFill),
                    contentDescription = null,
                    tint = c.contentSecondary,
                    // La zona es asimétrica: el icono, centrado en ella, vuelve a su sitio.
                    modifier = Modifier.offset(y = (INFO_TOUCH_TOP - HbSpacing.xs) / 2).size(INFO_ICON),
                )
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(top = HbSpacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HbWeightTile(
                text = plates,
                unit = symbol,
                label = stringResource(R.string.upload_plates),
                valueDescription = spokenValue(plates, unit),
                image = painterResource(R.drawable.im_upload_plates),
                imageWidth = PLATES_WIDTH,
                errorMessage = if (platesError) platesRequired else maxError,
                imeAction = ImeAction.Next,
                onImeAction = { barFocus.requestFocus() },
                onTextChange = { onWeightChange(WeightField.Plates, it) },
                onFocusChange = { onFocusChange(WeightField.Plates, it) },
                modifier = Modifier.weight(1f).testTag(UPLOAD_PLATES_TAG),
            )
            HbText(
                stringResource(R.string.upload_plus),
                HbTheme.type.figureL,
                color = c.contentSecondary,
                modifier = Modifier.width(PLUS_WIDTH),
                textAlign = TextAlign.Center,
            )
            HbWeightTile(
                text = bar,
                unit = symbol,
                label = stringResource(R.string.upload_bar),
                valueDescription = spokenValue(bar, unit),
                image = painterResource(R.drawable.im_upload_bar),
                imageWidth = BAR_WIDTH,
                errorMessage = maxError,
                imeAction = ImeAction.Done,
                onImeAction = onDone,
                onTextChange = { onWeightChange(WeightField.Bar, it) },
                onFocusChange = { onFocusChange(WeightField.Bar, it) },
                focusRequester = barFocus,
                modifier = Modifier.weight(1f).testTag(UPLOAD_BAR_TAG),
            )
        }
        if (platesError) ErrorLine(platesRequired)
        if (maxError != null) ErrorLine(maxError)
    }
}

/** Línea de error bajo los tiles (UPL-10.A1): icono (!) y el texto en color de error; TalkBack la lee al salir. */
@Composable
private fun ErrorLine(message: String) {
    val c = HbTheme.colors
    Row(
        Modifier.padding(top = HbSpacing.xs).semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        horizontalArrangement = Arrangement.spacedBy(HbSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(HbIcons.Error), contentDescription = null, tint = c.contentError, modifier = Modifier.size(ERROR_ICON))
        HbText(message, HbTheme.type.bodyS, color = c.contentError)
    }
}

/** Lo que dice TalkBack del valor de un tile: la cifra escrita (vacío, «0», como se ve) y la unidad hablada. */
@Composable
private fun spokenValue(text: String, unit: WeightUnit): String {
    val value = text.ifEmpty { formatWeightValue(0.0, hbResourceLocale()) }
    return when (unit) {
        WeightUnit.Kg -> stringResource(R.string.upload_weight_tile_value_kg, value)
        WeightUnit.Lbs -> stringResource(R.string.upload_weight_tile_value_lbs, value)
    }
}

/**
 * Un campo del desglose (Discos o Barra): tile gris de radio 16 con la imagen arriba, el valor (Figure/XL) con la
 * unidad y la etiqueta abajo. Se toca el tile entero: gana el foco con el valor seleccionado, para que la primera
 * tecla lo sustituya (UPL-10.1); borde azul de 2 con el foco y rojo-anaranjado con [errorMessage]. Vacío, «0» en gris.
 * Teclado numérico con separador decimal.
 *
 * TalkBack (F15.17): sin foco, el tile es un solo nodo con [label] de nombre, [valueDescription] de valor, el error y
 * la acción de tocar (da el foco al campo); la capa que recibe el toque y lo de dentro no salen aparte. Con el foco, el
 * campo de texto (nombre [label], su texto, [valueDescription] con la unidad y el error).
 */
@Composable
internal fun HbWeightTile(
    text: String,
    unit: String,
    label: String,
    valueDescription: String,
    image: Painter,
    imageWidth: Dp,
    errorMessage: String?,
    imeAction: ImeAction,
    onImeAction: () -> Unit,
    onTextChange: (String) -> Unit,
    onFocusChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester = remember { FocusRequester() },
) {
    val c = HbTheme.colors
    val shape = RoundedCornerShape(HbRadius.md)
    var focused by remember { mutableStateOf(false) }
    var field by remember { mutableStateOf(TextFieldValue(text, TextRange(text.length))) }
    // El texto lo decide el ViewModel (filtra lo que no vale y redondea al salir): se sigue sin perder la selección.
    if (field.text != text) field = TextFieldValue(text, TextRange(text.length))
    val borderColor = when {
        focused -> c.borderFocus
        errorMessage != null -> c.borderError
        else -> null
    }
    val figure = HbTheme.type.figureXlExtraBold.style
    val tileSemantics = if (focused) {
        Modifier
    } else {
        Modifier.clearAndSetSemantics {
            contentDescription = label
            stateDescription = valueDescription
            if (errorMessage != null) error(errorMessage)
            onClick { focusRequester.requestFocus(); true }
        }
    }
    Box(modifier.height(TILE_HEIGHT).then(tileSemantics)) {
        Column(
            Modifier
                .matchParentSize()
                .clip(shape)
                .background(c.bgMuted, shape)
                .then(if (borderColor != null) Modifier.border(HbBorder.thick, borderColor, shape) else Modifier),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.padding(top = HbSpacing.sm).height(IMAGE_HEIGHT), contentAlignment = Alignment.Center) {
                Image(image, contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.width(imageWidth))
            }
            Spacer(Modifier.height(HbSpacing.xs2))
            Box(Modifier.fillMaxWidth().height(VALUE_BOX), contentAlignment = Alignment.TopCenter) {
                // La base de la cifra a 113 del borde del tile (el campo mide más que la línea: la fuente es alta).
                Row(Modifier.baselineAt(VALUE_BASELINE), verticalAlignment = Alignment.Bottom) {
                    CompositionLocalProvider(LocalTextSelectionColors provides TextSelectionColors(c.contentBrand, c.bgBrandSubtle)) {
                        BasicTextField(
                            value = field,
                            onValueChange = { value ->
                                field = value
                                if (value.text != text) onTextChange(value.text)
                            },
                            modifier = Modifier
                                .width(IntrinsicSize.Min)
                                .alignByBaseline()
                                .focusRequester(focusRequester)
                                .onFocusChanged { state ->
                                    if (state.isFocused != focused) {
                                        focused = state.isFocused
                                        // Al entrar, todo seleccionado: la primera tecla sustituye el valor (UPL-10.1).
                                        if (state.isFocused) field = field.copy(selection = TextRange(0, field.text.length))
                                        onFocusChange(state.isFocused)
                                    }
                                }
                                .semantics {
                                    contentDescription = label
                                    // La cifra la lee TalkBack del texto; la unidad, de aquí («172,5 kilos»).
                                    stateDescription = valueDescription
                                    if (errorMessage != null) error(errorMessage)
                                },
                            textStyle = figure.copy(color = c.contentPrimary),
                            singleLine = true,
                            cursorBrush = SolidColor(c.contentBrand),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = imeAction),
                            keyboardActions = KeyboardActions(onNext = { onImeAction() }, onDone = { onImeAction() }),
                            decorationBox = { inner ->
                                Box {
                                    if (field.text.isEmpty()) HbText(formatWeightValue(0.0, hbResourceLocale()), HbTheme.type.figureXlExtraBold, color = c.contentTertiary)
                                    inner()
                                }
                            },
                        )
                    }
                    Spacer(Modifier.width(HbSpacing.xs2))
                    HbText(
                        unit,
                        HbTheme.type.labelMSemiBold,
                        color = c.contentSecondary,
                        modifier = Modifier.alignByBaseline().clearAndSetSemantics {},
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            // El nombre ya lo lleva el tile (sin foco) o el campo (con foco).
            HbText(
                label,
                HbTheme.type.labelSSemiBold,
                color = c.contentSecondary,
                modifier = Modifier.padding(bottom = HbSpacing.sm).clearAndSetSemantics {},
            )
        }
        // Sin foco, el tile entero recibe el toque (y no el campo: así no coloca el cursor y se queda todo seleccionado).
        if (!focused) {
            Box(
                Modifier
                    .matchParentSize()
                    .clip(shape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = hbRipple(c.contentPrimary),
                        onClickLabel = label,
                        onClick = { focusRequester.requestFocus() },
                    ),
            )
        }
    }
}

/**
 * Coloca el contenido con su primera línea base a [y] del borde de arriba, sin crecer: el campo de texto mide más que la
 * línea (la fuente condensada es alta) y con un padding normal la cifra quedaría más baja que en el Figma.
 */
private fun Modifier.baselineAt(y: Dp): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity))
    val baseline = placeable[FirstBaseline].takeIf { it != AlignmentLine.Unspecified } ?: placeable.height
    val height = if (constraints.hasBoundedHeight) constraints.maxHeight else placeable.height
    layout(placeable.width, height) { placeable.place(0, y.roundToPx() - baseline) }
}

/** Etiquetas de prueba (tests de interacción y `emu.py`). */
internal const val UPLOAD_PLATES_TAG = "upload_plates"
internal const val UPLOAD_BAR_TAG = "upload_bar"
internal const val UPLOAD_INFO_TAG = "upload_weight_info"

/**
 * Medidas del desglose (marco UPL-09.1 del .fig): «i» de 20; «+» de 14 con 8 a cada lado; tile de 152 (12 + imagen 64 +
 * 4 + cifra 40 + 4 + etiqueta 16 + 12); los dibujos (recortados) ocupan menos que su hueco de 100 / 150 × 64.
 */
private val INFO_ICON = 20.dp

/** Lo que la zona táctil de la «i» sobresale por arriba: con los 8 de abajo y el icono, 48. */
private val INFO_TOUCH_TOP = 20.dp

/** Cabecera del desglose: la fila de la «i» (20). */
private val HEADER_HEIGHT = INFO_ICON
private val PLUS_WIDTH = 30.dp
private val ERROR_ICON = 16.dp
private val TILE_HEIGHT = 152.dp
private val IMAGE_HEIGHT = 64.dp
private val PLATES_WIDTH = 63.dp
private val BAR_WIDTH = 125.dp
/** Hueco de la cifra (Figure/XL, 40) y su línea base dentro de él (la base queda a 113 del borde del tile). */
private val VALUE_BOX = 40.dp
private val VALUE_BASELINE = 33.dp

@Preview(name = "Claro", widthDp = 390)
@Preview(name = "Oscuro", widthDp = 390, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HbWeightBreakdownPreview() {
    HbTheme {
        Column(Modifier.background(HbTheme.colors.bgCanvas).padding(HbSpacing.md)) {
            HbWeightBreakdown("160", "20", WeightUnit.Kg, platesError = false, maxError = null, { _, _ -> }, { _, _ -> }, {}, {})
            Spacer(Modifier.height(HbSpacing.md))
            HbWeightBreakdown("", "20", WeightUnit.Kg, platesError = true, maxError = null, { _, _ -> }, { _, _ -> }, {}, {})
        }
    }
}
