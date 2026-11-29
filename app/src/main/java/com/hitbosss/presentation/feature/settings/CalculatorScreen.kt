package com.hitbosss.presentation.feature.settings

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hitbosss.R
import com.hitbosss.core.format.formatHitPointsTrimmed
import com.hitbosss.core.format.formatWeightValue
import com.hitbosss.core.format.symbol
import com.hitbosss.domain.model.Gender
import com.hitbosss.domain.model.Level
import com.hitbosss.domain.model.MeasureSystem
import com.hitbosss.domain.model.Sport
import com.hitbosss.domain.model.WeightUnit
import com.hitbosss.presentation.designsystem.components.HbExerciseSelector
import com.hitbosss.presentation.designsystem.components.HbHeader
import com.hitbosss.presentation.designsystem.components.HbHeaderType
import com.hitbosss.presentation.designsystem.components.HbSegmentedControl
import com.hitbosss.presentation.designsystem.components.HbStatusBarStyle
import com.hitbosss.presentation.designsystem.components.HbSwitch
import com.hitbosss.presentation.designsystem.components.HbSystemBars
import com.hitbosss.presentation.designsystem.components.HbTag
import com.hitbosss.presentation.designsystem.components.HbTagType
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.designsystem.theme.HbBorder
import com.hitbosss.presentation.designsystem.theme.HbRadius
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTextStyle
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.hbResourceLocale
import com.hitbosss.presentation.feature.ranking.heroTitleRes
import com.hitbosss.presentation.feature.ranking.nameRes
import com.hitbosss.presentation.feature.upload.UploadExerciseSheet
import java.text.DecimalFormatSymbols
import java.util.Locale

/** Etiquetas de la calculadora (tests). */
const val CALCULATOR_RESULT_TAG = "calculator_result"
const val CALCULATOR_BODY_TAG = "calculator_body_weight"
const val CALCULATOR_LIFTED_TAG = "calculator_lifted_weight"
const val CALCULATOR_PROFILE_SWITCH_TAG = "calculator_profile_switch"
const val CALCULATOR_ERROR_TAG = "calculator_error"
const val CALCULATOR_EXERCISE_TAG = "calculator_exercise"

@Composable
fun CalculatorRoute(onBack: () -> Unit, viewModel: CalculatorViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CalculatorScreen(state = state, onAction = viewModel::onAction, onBack = onBack)
}

/**
 * Calculadora de HitPoints (settings.md SET-08.1), pasiva: Header Nav sobre fondo `bg/canvas`; la tarjeta del resultado
 * (siempre oscura, con la foto del brazo); «Género» con el Segmented; los bloques «Peso corporal» y «Peso levantado»
 * (el corporal, bloqueado con el peso del perfil mientras el interruptor está encendido; cualquiera de los dos, con
 * borde y aviso de error fuera de 20–500 kg, como iOS); la fila «Usar mi peso del perfil» con su Switch y la nota. El marcador se recalcula al escribir
 * (sin botón). Arriba, el selector de ejercicio de Subir Hit, que abre su hoja «Elige el ejercicio» y solo cambia el `Tag`
 * de nivel de la tarjeta (F15.11, D5; sin dibujo en el Figma: como iOS, encima de la tarjeta).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalculatorScreen(
    state: CalculatorUiState,
    onAction: (CalculatorAction) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    HbSystemBars(style = HbStatusBarStyle.Default)
    val colors = HbTheme.colors
    val locale = hbResourceLocale()
    val unit = if (state.system == MeasureSystem.Imperial) WeightUnit.Lbs else WeightUnit.Kg
    val unitText = unit.symbol.uppercase(locale)
    val focus = LocalFocusManager.current
    Column(
        modifier
            .fillMaxSize()
            .background(colors.bgCanvas),
    ) {
        HbHeader(title = stringResource(R.string.settings_calculator), type = HbHeaderType.Nav, onBack = onBack)
        Column(
            Modifier
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = HbSpacing.screenHorizontal)
                .padding(top = HbSpacing.xs, bottom = HbSpacing.xl)
                .navigationBarsPadding(),
        ) {
            HbExerciseSelector(
                exerciseName = stringResource(heroTitleRes(state.exercise.sport ?: Sport.Powerlifting, state.exercise)),
                onClick = {
                    focus.clearFocus()
                    onAction(CalculatorAction.OpenExercises)
                },
                fillWidth = false,
                modifier = Modifier.testTag(CALCULATOR_EXERCISE_TAG),
            )
            ResultCard(
                value = formatHitPointsTrimmed(state.hitPoints ?: 0.0, locale),
                level = state.level,
                modifier = Modifier.padding(top = HbSpacing.xs),
            )

            HbText(
                text = stringResource(R.string.settings_calculator_gender),
                style = HbTheme.type.labelSSemiBold,
                color = colors.contentSecondary,
                modifier = Modifier.padding(top = HbSpacing.md, bottom = HbSpacing.xs),
            )
            HbSegmentedControl(
                items = listOf(stringResource(R.string.common_male), stringResource(R.string.common_female)),
                selectedIndex = if (state.gender == Gender.Female) 1 else 0,
                onSelect = { onAction(CalculatorAction.SelectGender(if (it == 1) Gender.Female else Gender.Male)) },
            )

            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(top = HbSpacing.md),
                horizontalArrangement = Arrangement.spacedBy(HbSpacing.xs),
            ) {
                WeightBlock(
                    label = stringResource(R.string.settings_calculator_body_weight),
                    value = state.bodyWeightText,
                    unit = unitText,
                    locale = locale,
                    enabled = !state.useProfileWeight,
                    error = state.bodyWeightError,
                    onValueChange = { onAction(CalculatorAction.BodyWeightChanged(it)) },
                    imeAction = ImeAction.Next,
                    onIme = { focus.moveFocus(FocusDirection.Next) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag(CALCULATOR_BODY_TAG),
                )
                WeightBlock(
                    label = stringResource(R.string.settings_calculator_lifted_weight),
                    value = state.liftedWeight,
                    unit = unitText,
                    locale = locale,
                    enabled = true,
                    error = state.liftedWeightError,
                    onValueChange = { onAction(CalculatorAction.LiftedWeightChanged(it)) },
                    imeAction = ImeAction.Done,
                    onIme = { focus.clearFocus() },
                    modifier = Modifier
                        .weight(1f)
                        .testTag(CALCULATOR_LIFTED_TAG),
                )
            }

            if (state.bodyWeightError || state.liftedWeightError) {
                val range = state.weightRange
                RangeError(
                    stringResource(
                        R.string.settings_calculator_range_error,
                        formatWeightValue(range.start, locale),
                        formatWeightValue(range.endInclusive, locale),
                        unitText,
                    ),
                )
            }

            ProfileWeightRow(
                checked = state.useProfileWeight,
                enabled = state.canUseProfileWeight,
                onCheckedChange = { onAction(CalculatorAction.SetUseProfileWeight(it)) },
                modifier = Modifier.padding(top = HbSpacing.md),
            )

            Row(
                Modifier.padding(top = HbSpacing.sm),
                horizontalArrangement = Arrangement.spacedBy(HbSpacing.xs),
            ) {
                Icon(
                    painter = painterResource(HbIcons.InfoFill),
                    contentDescription = null,
                    tint = colors.contentPrimary,
                    modifier = Modifier
                        .offset(y = NOTE_ICON_TOP)
                        .size(NOTE_ICON),
                )
                HbText(
                    text = stringResource(R.string.settings_calculator_note),
                    style = HbTheme.type.bodyS,
                    color = colors.contentSecondary,
                )
            }
        }
    }
    if (state.exerciseSheet) {
        UploadExerciseSheet(
            selected = state.exercise,
            onSelect = { onAction(CalculatorAction.SelectExercise(it)) },
            onDismissRequest = { onAction(CalculatorAction.CloseExercises) },
        )
    }
}

/**
 * Tarjeta del resultado (358 × 178, radio 24): siempre oscura (B9), con la foto del brazo a sangre y su borde de 1;
 * arriba «Tus HitPoints» (Label/S SemiBold `content/secondary`) y debajo la cifra condensada a 96, que se encoge si no
 * cabe. Con resultado, arriba a la derecha el `Tag` del nivel (oscuro: el Inverse del tema claro, como la tarjeta de
 * Subir Hit). TalkBack la lee entera: «Tus HitPoints 101,65, Avanzado».
 */
@Composable
private fun ResultCard(value: String, level: Level?, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(RESULT_CARD_RADIUS)
    val label = stringResource(R.string.settings_calculator_result)
    val levelName = level?.let { stringResource(it.nameRes()) }
    val description = if (levelName != null) {
        stringResource(R.string.settings_calculator_result_level_description, value, levelName)
    } else {
        stringResource(R.string.settings_calculator_result_description, value)
    }
    HbTheme(darkTheme = true) {
        Box(
            modifier
                .fillMaxWidth()
                .height(RESULT_CARD_HEIGHT)
                .clip(shape)
                .background(HbTheme.colors.bgCanvas)
                .border(HbBorder.thin, HbTheme.colors.borderDefault, shape)
                .testTag(CALCULATOR_RESULT_TAG)
                .clearAndSetSemantics { contentDescription = description },
        ) {
            Image(
                painter = painterResource(R.drawable.im_calculator_arm),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Column(Modifier.padding(horizontal = HbSpacing.lg, vertical = HbSpacing.xl)) {
                Row(Modifier.fillMaxWidth().height(RESULT_LABEL_ROW), verticalAlignment = Alignment.CenterVertically) {
                    HbText(
                        label,
                        HbTheme.type.labelSSemiBold,
                        color = HbTheme.colors.contentSecondary,
                        modifier = Modifier.weight(1f),
                    )
                    if (levelName != null) HbTheme(darkTheme = false) { HbTag(levelName, type = HbTagType.Inverse) }
                }
                FittedFigure(value, Modifier.padding(top = RESULT_FIGURE_TOP))
            }
        }
    }
}

/** La cifra del resultado a [RESULT_FIGURE_SIZE] o, si no cabe en el ancho, a la escala que quepa. */
@Composable
private fun FittedFigure(value: String, modifier: Modifier = Modifier) {
    val base = HbTheme.type.figureXl
    val full = base.copy(style = base.style.copy(fontSize = RESULT_FIGURE_SIZE.sp, lineHeight = RESULT_FIGURE_SIZE.sp))
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val width = remember(value, full, maxWidth) {
            measurer.measure(AnnotatedString(value), full.style, maxLines = 1).size.width
        }
        val available = with(density) { maxWidth.toPx() }
        val style: HbTextStyle = if (width <= available || width == 0) {
            full
        } else {
            val size = RESULT_FIGURE_SIZE * available / width
            base.copy(style = base.style.copy(fontSize = size.sp, lineHeight = size.sp))
        }
        HbText(value, style, maxLines = 1)
    }
}

/**
 * Bloque de entrada de peso (175 × 84, radio 20, `bg/muted`): etiqueta en Label/S SemiBold `content/secondary` y la cifra en
 * Figure/XL con la unidad pegada (Label/M). Tocar cualquier punto abre el teclado decimal. Foco: borde 2 de marca y
 * cursor rojo; error: borde 2 `border/error` (manda sobre el foco). Desactivado (peso del perfil): cifra en
 * `content/secondary`, sin foco. Vacío: «0» en `content/tertiary`.
 */
@Composable
private fun WeightBlock(
    label: String,
    value: String,
    unit: String,
    locale: Locale,
    enabled: Boolean,
    error: Boolean,
    onValueChange: (String) -> Unit,
    imeAction: ImeAction,
    onIme: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = HbTheme.colors
    val source = remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    val shape = RoundedCornerShape(WEIGHT_BLOCK_RADIUS)
    val border = when {
        error -> colors.borderError
        focused && enabled -> colors.borderBrand
        else -> null
    }
    val separator = remember(locale) { DecimalFormatSymbols.getInstance(locale).decimalSeparator }
    val figure = HbTheme.type.figureXl.style
    val textStyle: TextStyle = figure.copy(color = if (enabled) colors.contentPrimary else colors.contentSecondary)
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        enabled = enabled,
        singleLine = true,
        textStyle = textStyle,
        cursorBrush = remember(colors.borderBrand) { caretBrush(colors.borderBrand) },
        visualTransformation = remember(separator, colors.contentTertiary) {
            WeightInputTransformation(separator, colors.contentTertiary)
        },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = imeAction),
        keyboardActions = KeyboardActions(onNext = { onIme() }, onDone = { onIme() }),
        interactionSource = source,
        modifier = modifier
            .height(WEIGHT_BLOCK_HEIGHT)
            .semantics {
                contentDescription = label
                if (error) error(label)
            },
        decorationBox = { innerTextField ->
            Box(
                Modifier
                    .fillMaxSize()
                    .background(colors.bgMuted, shape)
                    .then(if (border != null) Modifier.border(HbBorder.thick, border, shape) else Modifier)
                    .padding(horizontal = HbSpacing.sm),
            ) {
                HbText(
                    text = label,
                    style = HbTheme.type.labelSSemiBold,
                    color = colors.contentSecondary,
                    maxLines = 1,
                    modifier = Modifier.padding(top = HbSpacing.sm),
                )
                Row(
                    Modifier
                        .align(Alignment.BottomStart)
                        .padding(bottom = WEIGHT_FIGURE_BOTTOM),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Box(Modifier.width(IntrinsicSize.Max).alignByBaseline()) {
                        innerTextField()
                    }
                    Spacer(Modifier.width(WEIGHT_UNIT_GAP))
                    HbText(
                        text = unit,
                        style = HbTheme.type.labelM,
                        color = colors.contentSecondary,
                        maxLines = 1,
                        modifier = Modifier.alignByBaseline(),
                    )
                }
            }
        },
    )
}

/** Aviso bajo los bloques (Validación): icono de alerta y el rango en Body/S SemiBold `content/error`. */
@Composable
private fun RangeError(text: String) {
    Row(
        Modifier
            .padding(top = HbSpacing.md)
            .testTag(CALCULATOR_ERROR_TAG),
        horizontalArrangement = Arrangement.spacedBy(HbSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(HbIcons.Error),
            contentDescription = null,
            tint = HbTheme.colors.contentPrimary,
            modifier = Modifier.size(ERROR_ICON),
        )
        HbText(text, HbTheme.type.bodySSemiBold, color = HbTheme.colors.contentError)
    }
}

/** «Usar mi peso del perfil» con su Switch: la fila entera conmuta (como las filas de Ajustes). */
@Composable
private fun ProfileWeightRow(
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier
            .fillMaxWidth()
            .toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onCheckedChange)
            .testTag(CALCULATOR_PROFILE_SWITCH_TAG),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HbText(
            text = stringResource(R.string.settings_calculator_use_profile),
            style = HbTheme.type.bodyS,
            modifier = Modifier.weight(1f),
        )
        HbSwitch(checked = checked, onCheckedChange = null, enabled = enabled)
    }
}

/**
 * Pinta el punto interno de los bloques con el separador decimal del idioma («60.45» → «60,45», mismo largo) y, vacío,
 * el «0» de ejemplo en [placeholder] (dentro del propio campo: así comparte línea base con la unidad).
 */
private class WeightInputTransformation(private val separator: Char, private val placeholder: Color) :
    VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText =
        if (text.isEmpty()) {
            TransformedText(
                buildAnnotatedString { withStyle(SpanStyle(color = placeholder)) { append(PLACEHOLDER) } },
                EmptyMapping,
            )
        } else {
            TransformedText(AnnotatedString(text.text.replace('.', separator)), OffsetMapping.Identity)
        }

    override fun equals(other: Any?) =
        other is WeightInputTransformation && other.separator == separator && other.placeholder == placeholder

    override fun hashCode() = separator.hashCode() * 31 + placeholder.hashCode()

    private object EmptyMapping : OffsetMapping {
        override fun originalToTransformed(offset: Int) = 0
        override fun transformedToOriginal(offset: Int) = 0
    }

    private companion object {
        const val PLACEHOLDER = "0"
    }
}

/**
 * Cursor de los bloques: Compose lo pinta del alto natural de la línea de Saira Condensed (1,574 em, más que el alto de
 * línea del estilo), así que solo se colorea la franja de las cifras (de [CARET_TOP] a [CARET_BOTTOM] de ese alto),
 * como el cursor del Figma.
 */
private fun caretBrush(color: Color): Brush = Brush.verticalGradient(
    CARET_TOP to Color.Transparent,
    CARET_TOP to color,
    CARET_BOTTOM to color,
    CARET_BOTTOM to Color.Transparent,
)

private const val CARET_TOP = 0.26f
private const val CARET_BOTTOM = 0.74f

/** Medidas de SET-08.1 (marco F08 x 2050 a escala 3). */
private val RESULT_CARD_HEIGHT = 178.dp
private val RESULT_CARD_RADIUS = 24.dp
private val RESULT_LABEL_ROW = 20.dp
private val RESULT_FIGURE_TOP = 13.dp
private const val RESULT_FIGURE_SIZE = 96f
private val WEIGHT_BLOCK_HEIGHT = 84.dp
private val WEIGHT_BLOCK_RADIUS = 20.dp
private val WEIGHT_FIGURE_BOTTOM = 0.dp
private val WEIGHT_UNIT_GAP = 6.dp
private val NOTE_ICON = 20.dp
private val NOTE_ICON_TOP = (-2).dp
private val ERROR_ICON = 20.dp

@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun CalculatorScreenPreview() {
    HbTheme {
        CalculatorScreen(
            state = CalculatorUiState(profileWeight = 60.45, profileLoading = false, liftedWeight = "120"),
            onAction = {},
            onBack = {},
        )
    }
}
