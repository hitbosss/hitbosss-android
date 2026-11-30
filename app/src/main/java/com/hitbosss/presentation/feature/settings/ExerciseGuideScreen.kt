package com.hitbosss.presentation.feature.settings

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hitbosss.R
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.Gender
import com.hitbosss.domain.model.MeasureSystem
import com.hitbosss.domain.model.Sport
import com.hitbosss.presentation.designsystem.components.HbAlert
import com.hitbosss.presentation.designsystem.components.HbAlertType
import com.hitbosss.presentation.designsystem.components.HbButtonSize
import com.hitbosss.presentation.designsystem.components.HbButtonType
import com.hitbosss.presentation.designsystem.components.HbDivider
import com.hitbosss.presentation.designsystem.components.HbHeader
import com.hitbosss.presentation.designsystem.components.HbHeaderType
import com.hitbosss.presentation.designsystem.components.HbIconButton
import com.hitbosss.presentation.designsystem.components.HbSegmentedControl
import com.hitbosss.presentation.designsystem.components.HbStatusBarStyle
import com.hitbosss.presentation.designsystem.components.HbSystemBars
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.designsystem.theme.HbRadius
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.feature.hit.VideoPlayer
import com.hitbosss.presentation.feature.profile.ProfileSectionTitle
import com.hitbosss.presentation.feature.profile.disciplineName
import com.hitbosss.presentation.feature.profile.exerciseName

/** Etiquetas para tests. */
const val EXERCISE_GUIDE_VIDEO_TAG = "exercise_guide_video"
const val EXERCISE_GUIDE_PLAYER_TAG = "exercise_guide_player"

/** Guía de un ejercicio (SET-07.2) con su ViewModel; [onBack] vuelve a la lista o a Subir Hit. */
@Composable
fun ExerciseGuideRoute(onBack: () -> Unit, viewModel: ExerciseGuideViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ExerciseGuideScreen(state = state, onAction = viewModel::onAction, onBack = onBack)
}

/**
 * Guía de un ejercicio (settings.md SET-07.2), pasiva, sobre `bg/canvas`: Header Nav con el ejercicio; la disciplina
 * (Label/S SemiBold `content/brand`), el ejercicio en Display/M y la descripción; la tarjeta del vídeo tutorial; el Alert
 * Info «Criterios obligatorios»; las viñetas de técnica y de cómo grabar, y los umbrales (Segmented por género, peso de
 * referencia y tabla con la columna de peso en el sistema del usuario). Tocar el vídeo lo abre a pantalla completa.
 */
@Composable
fun ExerciseGuideScreen(
    state: ExerciseGuideUiState,
    onAction: (ExerciseGuideAction) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val guide = state.guide
    val exercise = guide.exercise
    val exerciseName = stringResource(exercise.exerciseName())
    Box(modifier.fillMaxSize()) {
        HbSystemBars(style = HbStatusBarStyle.Default)
        Column(Modifier.fillMaxSize().background(HbTheme.colors.bgCanvas)) {
            HbHeader(title = exerciseName, type = HbHeaderType.Nav, onBack = onBack)
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = HbSpacing.screenHorizontal)
                    .padding(top = HbSpacing.xs, bottom = HbSpacing.xl3)
                    .navigationBarsPadding(),
            ) {
                exercise.sport?.let { sport -> Intro(sport, exerciseName, guide.description) }
                VideoCard(onClick = { onAction(ExerciseGuideAction.OpenVideo) })
                HbAlert(
                    type = HbAlertType.Info,
                    title = stringResource(R.string.settings_guide_criteria_title),
                    message = stringResource(R.string.settings_guide_criteria_message),
                    modifier = Modifier.padding(top = HbSpacing.xl),
                )
                BulletSection(R.string.settings_guide_technique, stringArrayResource(guide.technique).toList())
                BulletSection(R.string.settings_guide_recording, stringArrayResource(guide.recording).toList())
                Thresholds(state, onAction)
            }
        }
        if (state.videoOpen) {
            BackHandler { onAction(ExerciseGuideAction.CloseVideo) }
            TutorialPlayer(url = guide.videoUrl, onClose = { onAction(ExerciseGuideAction.CloseVideo) })
        }
    }
}

@Composable
private fun Intro(sport: Sport, exerciseName: String, @StringRes description: Int) {
    val colors = HbTheme.colors
    HbText(stringResource(sport.disciplineName()), HbTheme.type.labelSSemiBold, color = colors.contentBrand)
    HbText(
        text = exerciseName,
        style = HbTheme.type.displayM,
        modifier = Modifier
            .padding(top = HbSpacing.xs)
            .semantics { heading() },
    )
    HbText(
        text = stringResource(description),
        style = HbTheme.type.bodyM,
        color = colors.contentSecondary,
        modifier = Modifier.padding(top = HbSpacing.xs, bottom = HbSpacing.xl),
    )
}

/**
 * Tarjeta del vídeo tutorial: 16:9 a todo el ancho, radio 12, siempre oscura (negra en claro; `bg/surface` oscuro sobre
 * el lienzo negro del modo oscuro, para que se vea su borde), con el botón ▷ del DS (Primary L, círculo de 48) y
 * «Vídeo tutorial» 8 por debajo, centrados. Toda la tarjeta es el botón; sin miniatura, como el Figma (Pregunta 15).
 */
@Composable
private fun VideoCard(onClick: () -> Unit) {
    val outerDark = HbTheme.colors.isDark
    val label = stringResource(R.string.settings_guide_video)
    HbTheme(darkTheme = true) {
        val colors = HbTheme.colors
        val shape = RoundedCornerShape(HbRadius.sm)
        Column(
            Modifier
                .fillMaxWidth()
                .aspectRatio(VIDEO_ASPECT)
                .clip(shape)
                .background(if (outerDark) colors.bgSurface else colors.bgCanvas, shape)
                .clickable(role = Role.Button, onClickLabel = label, onClick = onClick)
                .testTag(EXERCISE_GUIDE_VIDEO_TAG),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            HbIconButton(
                icon = painterResource(HbIcons.PlayArrow),
                contentDescription = label,
                onClick = onClick,
                type = HbButtonType.Primary,
                size = HbButtonSize.L,
                modifier = Modifier.clearAndSetSemantics { },
            )
            Spacer(Modifier.height(HbSpacing.xs))
            HbText(label, HbTheme.type.labelSSemiBold)
        }
    }
}

/** Título de sección con línea (como los del Perfil) y sus viñetas: punto de 6 `content/brand` y Body/M a 12 de él. */
@Composable
private fun BulletSection(@StringRes title: Int, bullets: List<String>) {
    Spacer(Modifier.height(HbSpacing.sm))
    ProfileSectionTitle(stringResource(title))
    Column(verticalArrangement = Arrangement.spacedBy(HbSpacing.sm)) {
        bullets.forEach { Bullet(it) }
    }
}

@Composable
private fun Bullet(text: String) {
    val style = HbTheme.type.bodyM
    Row(Modifier.fillMaxWidth()) {
        // El punto, centrado en la primera línea.
        Box(Modifier.height(with(LocalDensity.current) { style.style.lineHeight.toDp() })) {
            Box(
                Modifier
                    .align(Alignment.Center)
                    .size(BULLET_SIZE)
                    .background(HbTheme.colors.contentBrand, CircleShape),
            )
        }
        Spacer(Modifier.width(HbSpacing.sm))
        HbText(text, style, Modifier.weight(1f))
    }
}

/**
 * Umbrales: el Segmented Masculino/Femenino, la nota del peso corporal de referencia (80 kg o su equivalente en lb, como
 * el Figma) y la tabla en una tarjeta de Ajustes: cabecera de 40 en `bg/subtle` (Label/S SemiBold `content/secondary`)
 * y 5 filas de 44 con divisor: el nivel en Label/M `content/secondary` y los rangos en Figure/S alineados a la derecha
 * (HitPoints en una columna de 96, el peso justo a su izquierda).
 */
@Composable
private fun Thresholds(state: ExerciseGuideUiState, onAction: (ExerciseGuideAction) -> Unit) {
    val colors = HbTheme.colors
    val imperial = state.system == MeasureSystem.Imperial
    val unit = stringResource(if (imperial) R.string.settings_guide_unit_lb else R.string.settings_guide_unit_kg)
    Spacer(Modifier.height(HbSpacing.sm))
    ProfileSectionTitle(stringResource(R.string.settings_guide_thresholds))
    val genders = listOf(Gender.Male, Gender.Female)
    HbSegmentedControl(
        items = listOf(stringResource(R.string.settings_guide_male), stringResource(R.string.settings_guide_female)),
        selectedIndex = genders.indexOf(state.gender).coerceAtLeast(0),
        onSelect = { onAction(ExerciseGuideAction.SelectGender(genders[it])) },
    )
    HbText(
        text = stringResource(
            R.string.settings_guide_reference,
            "${if (imperial) REFERENCE_BODYWEIGHT_LB else REFERENCE_BODYWEIGHT_KG} $unit",
        ),
        style = HbTheme.type.bodyS,
        color = colors.contentSecondary,
        modifier = Modifier.padding(vertical = HbSpacing.sm),
    )
    SettingsCardSurface(clip = true) {
        ThresholdLine(
            level = stringResource(R.string.settings_guide_level),
            weight = unit,
            points = stringResource(R.string.settings_guide_hitpoints),
            header = true,
        )
        state.rows.forEach { row ->
            HbDivider()
            ThresholdLine(level = stringResource(row.level.labelRes()), weight = row.weight, points = row.points)
        }
    }
}

@Composable
private fun ThresholdLine(level: String, weight: String, points: String, header: Boolean = false) {
    val colors = HbTheme.colors
    val valueStyle = if (header) HbTheme.type.labelSSemiBold else HbTheme.type.figureS
    val valueColor = if (header) colors.contentSecondary else colors.contentPrimary
    Row(
        Modifier
            .fillMaxWidth()
            .then(if (header) Modifier.background(colors.bgSubtle) else Modifier)
            .semantics(mergeDescendants = true) { }
            .heightIn(min = if (header) THRESHOLD_HEADER_HEIGHT else THRESHOLD_ROW_HEIGHT)
            .padding(horizontal = HbSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HbText(
            text = level,
            style = if (header) HbTheme.type.labelSSemiBold else HbTheme.type.labelM,
            color = colors.contentSecondary,
            modifier = Modifier.weight(1f),
        )
        HbText(weight, valueStyle, color = valueColor, textAlign = TextAlign.End, maxLines = 1)
        HbText(
            text = points,
            style = valueStyle,
            color = valueColor,
            textAlign = TextAlign.End,
            maxLines = 1,
            modifier = Modifier.width(THRESHOLD_POINTS_COLUMN),
        )
    }
}

@StringRes
private fun ThresholdLevel.labelRes(): Int = when (this) {
    ThresholdLevel.Beginner -> R.string.ds_level_beginner
    ThresholdLevel.Noob -> R.string.ds_level_noob
    ThresholdLevel.Intermediate -> R.string.ds_level_intermediate
    ThresholdLevel.Advanced -> R.string.ds_level_advanced
    ThresholdLevel.Elite -> R.string.ds_level_elite
}

/**
 * El vídeo tutorial a pantalla completa, siempre oscuro (B9): el reproductor de la 3.x (controles de Media3 al tocar,
 * Spinner hasta el primer fotograma) y el botón de cerrar arriba a la izquierda, como el visor de Hits pendientes.
 */
@Composable
private fun TutorialPlayer(url: String, onClose: () -> Unit) {
    HbTheme(darkTheme = true) {
        HbSystemBars(style = HbStatusBarStyle.Light, navigationBarStyle = HbStatusBarStyle.Light)
        Box(
            Modifier
                .fillMaxSize()
                .background(HbTheme.colors.bgCanvas)
                .testTag(EXERCISE_GUIDE_PLAYER_TAG),
        ) {
            VideoPlayer(url = url)
            HbIconButton(
                icon = painterResource(HbIcons.Close),
                contentDescription = stringResource(R.string.common_close),
                onClick = onClose,
                type = HbButtonType.Secondary,
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(start = HbSpacing.xs, top = HbSpacing.xs),
            )
        }
    }
}

private const val VIDEO_ASPECT = 16f / 9f
private val BULLET_SIZE = 6.dp
private val THRESHOLD_HEADER_HEIGHT = 40.dp
private val THRESHOLD_ROW_HEIGHT = 44.dp
private val THRESHOLD_POINTS_COLUMN = 96.dp

/** Peso corporal de referencia de la nota de umbrales (literal del Figma, «80 KG»; en imperial, 80 kg en lb). */
private const val REFERENCE_BODYWEIGHT_KG = 80
private const val REFERENCE_BODYWEIGHT_LB = 176

@Preview(widthDp = 390, heightDp = 1400)
@Composable
private fun ExerciseGuideScreenPreview() {
    HbTheme {
        ExerciseGuideScreen(
            state = ExerciseGuideUiState(guide = ExerciseGuide.of(ExerciseId.Squat.apiName)),
            onAction = {},
            onBack = {},
        )
    }
}
