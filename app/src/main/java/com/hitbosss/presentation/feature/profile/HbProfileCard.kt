package com.hitbosss.presentation.feature.profile

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.paddingFromBaseline
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import coil.request.ImageRequest
import com.hitbosss.R
import com.hitbosss.core.format.symbol
import com.hitbosss.domain.model.ProfileTotals
import com.hitbosss.domain.model.UserSummary
import com.hitbosss.presentation.designsystem.components.HbAsyncImage
import com.hitbosss.presentation.designsystem.components.HbFlag
import com.hitbosss.presentation.designsystem.components.HbLogo
import com.hitbosss.presentation.designsystem.components.HbLogoVariant
import com.hitbosss.presentation.designsystem.components.hbCountryName
import com.hitbosss.presentation.designsystem.components.hbInitials
import com.hitbosss.presentation.designsystem.icons.HbFlags
import com.hitbosss.presentation.designsystem.theme.HbElevation
import com.hitbosss.presentation.designsystem.theme.HbPalette
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTextStyle
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.hbResourceLocale
import com.hitbosss.presentation.designsystem.theme.hbShadow

/**
 * Lo que enseña el cromo (profile.md C8), ya en texto.
 *
 * @param countryCode para la bandera; [country] = el nombre completo en el idioma de la app («España»). Sin país, ni
 *   bandera ni nombre (Q8).
 * @param starExercise el ejercicio estrella; `null` = sin Hits («Primer Hit en camino» y un guion, PRF-03.7).
 * @param starValue su marca sin unidad («262,5») y [starUnit] su unidad («kg»; el estilo la pasa a mayúsculas).
 */
@Immutable
data class HbProfileCardContent(
    val username: String,
    val photoUrl: String?,
    val countryCode: String?,
    val country: String?,
    val weight: HbProfileFigure,
    val height: HbProfileFigure,
    val age: HbProfileFigure,
    val starExercise: String?,
    val starValue: String?,
    val starUnit: String?,
)

/**
 * El cromo de tu perfil (profile.md C8, `HbProfileCard`): Story 9:16 que se exporta a 1080 × 1920 y se previsualiza en la
 * hoja Compartir perfil a ≈198 × 352. Siempre oscuro (B9). Se dibuja sobre un lienzo de 360 × 640 (el Figma lo pinta al
 * 55 % en la hoja: todas las medidas salen de ahí) escalado al ancho que le den, así la vista previa y el PNG son el
 * mismo dibujo.
 *
 * Capas: fondo `bg/canvas` (#111111); marco de 4 con el degradado del Figma a 14 de los lados y 18 arriba y abajo;
 * dentro, la foto a sangre en los 353 de arriba fundiéndose a #0A0A0A (sin foto: `bg/surface` con las iniciales en un
 * círculo `bg/muted` de 190, PRF-03.8); logo y bandera con el país; el usuario (Display/XL en cursiva, se encoge si no
 * cabe); peso · altura · edad en tres columnas con divisores; una línea con degradado; «Ejercicio estrella», su nombre y
 * la marca en rojo de marca (88) con la unidad. Sin Hits, «Primer Hit en camino» en dos líneas y un guion gris (PRF-03.7).
 *
 * @param export el PNG: sin esquinas redondeadas ni sombra (son solo de la vista previa) y la foto en software, para
 *   poder copiarla a un mapa de bits.
 * @param onPhotoSettled la foto ya está pintada o ha fallado (el PNG espera a la foto).
 */
@Composable
fun HbProfileCard(
    content: HbProfileCardContent,
    modifier: Modifier = Modifier,
    export: Boolean = false,
    onPhotoSettled: () -> Unit = {},
) {
    HbTheme(darkTheme = true) {
        val shape = RoundedCornerShape(PREVIEW_RADIUS)
        val frame = if (export) Modifier else Modifier.hbShadow(HbElevation.Floating, shape).clip(shape)
        val description = stringResource(R.string.profile_card_description, content.username)
        BoxWithConstraints(
            modifier
                .aspectRatio(CARD_WIDTH / CARD_HEIGHT)
                .then(frame)
                .background(HbTheme.colors.bgCanvas)
                .clearAndSetSemantics { contentDescription = description },
        ) {
            // Un dp del lienzo de 360 = el ancho real / 360 píxeles; letra sin escalar (es una imagen).
            val scale = constraints.maxWidth / CARD_WIDTH
            CompositionLocalProvider(LocalDensity provides Density(scale, fontScale = 1f)) {
                Box(Modifier.size(CARD_WIDTH.dp, CARD_HEIGHT.dp)) {
                    CardFrame(content, export, onPhotoSettled)
                }
            }
        }
    }
}

@Composable
private fun CardFrame(content: HbProfileCardContent, export: Boolean, onPhotoSettled: () -> Unit) {
    val frameBrush = remember { Brush.sweepGradient(*HbPalette.ProfileCardFrame.toTypedArray()) }
    Box(
        Modifier
            .fillMaxSize()
            .padding(horizontal = FRAME_INSET_X, vertical = FRAME_INSET_Y)
            .border(FRAME_WIDTH, frameBrush, RoundedCornerShape(FRAME_RADIUS))
            .padding(FRAME_WIDTH)
            .clip(RoundedCornerShape(FRAME_RADIUS - FRAME_WIDTH)),
    ) {
        PhotoZone(content, export, onPhotoSettled)
        TopRow(content)
        FittedText(
            text = content.username,
            style = italic(HbTheme.type.displayXl),
            maxWidth = INNER_WIDTH - NAME_MARGIN * 2,
            modifier = Modifier.align(Alignment.TopCenter).paddingFromBaseline(top = NAME_BASELINE),
        )
        StatsRow(content, Modifier.padding(top = STATS_TOP))
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .padding(top = LINE_TOP)
                .size(LINE_WIDTH, LINE_HEIGHT)
                // Los colores del marco en fila, al 80 % (medido en el Figma).
                .background(
                    remember {
                        Brush.horizontalGradient(
                            *HbPalette.ProfileCardFrame.map { (at, color) -> at to color.copy(alpha = LINE_ALPHA) }.toTypedArray(),
                        )
                    },
                ),
        )
        StarExercise(content)
    }
}

/** Foto a sangre con el fundido a #0A0A0A o, sin foto, las iniciales en un círculo (PRF-03.8). */
@Composable
private fun PhotoZone(content: HbProfileCardContent, export: Boolean, onPhotoSettled: () -> Unit) {
    val colors = HbTheme.colors
    if (content.photoUrl == null) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(PHOTO_HEIGHT)
                .background(colors.bgSurface),
        ) {
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = INITIALS_TOP)
                    .size(INITIALS_DIAMETER)
                    .clip(CircleShape)
                    .background(colors.bgMuted),
                contentAlignment = Alignment.Center,
            ) {
                val base = HbTheme.type.displayM
                HbText(
                    text = hbInitials(content.username, hbResourceLocale()),
                    style = base.copy(style = base.style.copy(fontSize = INITIALS_SIZE, lineHeight = INITIALS_SIZE)),
                    color = colors.contentPrimary,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
        return
    }
    val context = LocalContext.current
    val request = remember(content.photoUrl, export) {
        ImageRequest.Builder(context)
            .data(content.photoUrl)
            // El PNG se copia a un mapa de bits en software: una foto en memoria de vídeo no se podría leer.
            .allowHardware(!export)
            // Sin fundido al exportar: el PNG no puede salir con la foto a medias.
            .apply { if (export) crossfade(false) }
            .build()
    }
    Box(
        Modifier
            .fillMaxWidth()
            .height(PHOTO_HEIGHT)
            .background(HbPalette.ProfileCardShade),
    ) {
        HbAsyncImage(
            model = request,
            contentScale = ContentScale.Crop,
            onSuccess = { onPhotoSettled() },
            onError = { onPhotoSettled() },
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        FADE_START to Color.Transparent,
                        FADE_END to HbPalette.ProfileCardShade,
                        1f to HbPalette.ProfileCardShade,
                    ),
                ),
        )
    }
}

/** Logo arriba a la izquierda; bandera y país (nombre completo) arriba a la derecha, en la línea base del logo. */
@Composable
private fun TopRow(content: HbProfileCardContent) {
    Box(Modifier.fillMaxWidth()) {
        HbLogo(
            variant = HbLogoVariant.Horizontal,
            modifier = Modifier
                .padding(start = LOGO_START, top = LOGO_TOP)
                .size(LOGO_WIDTH, LOGO_HEIGHT),
        )
        val country = content.country ?: return@Box
        Row(
            Modifier
                .align(Alignment.TopEnd)
                .padding(end = COUNTRY_END)
                .paddingFromBaseline(top = COUNTRY_BASELINE),
        ) {
            if (HbFlags.forCode(content.countryCode) != null) {
                HbFlag(content.countryCode, Modifier.alignBy { it.measuredHeight })
                Spacer(Modifier.width(FLAG_GAP))
            }
            HbText(country, HbTheme.type.labelMBold, Modifier.alignByBaseline(), maxLines = 1, softWrap = false)
        }
    }
}

/** Peso · Altura · Edad: tres columnas iguales con divisores `border/default`. */
@Composable
private fun StatsRow(content: HbProfileCardContent, modifier: Modifier) {
    Row(
        modifier
            .fillMaxWidth()
            .height(STATS_HEIGHT)
            .padding(horizontal = STATS_PADDING),
    ) {
        CardStat(stringResource(R.string.profile_weight), content.weight, Modifier.weight(1f))
        StatDivider()
        CardStat(stringResource(R.string.profile_height), content.height, Modifier.weight(1f))
        StatDivider()
        CardStat(stringResource(R.string.profile_age), content.age, Modifier.weight(1f))
    }
}

@Composable
private fun StatDivider() {
    Box(
        Modifier
            .fillMaxHeight()
            .width(DIVIDER_WIDTH)
            .background(HbTheme.colors.borderDefault),
    )
}

@Composable
private fun CardStat(label: String, figure: HbProfileFigure, modifier: Modifier) {
    val colors = HbTheme.colors
    Box(modifier.fillMaxHeight()) {
        HbText(
            label,
            HbTheme.type.labelSBold,
            Modifier.align(Alignment.TopCenter).paddingFromBaseline(top = STAT_LABEL_BASELINE),
            color = colors.contentSecondary,
            maxLines = 1,
        )
        Row(Modifier.align(Alignment.TopCenter).paddingFromBaseline(top = STAT_VALUE_BASELINE)) {
            HbText(figure.value, HbTheme.type.figureL, Modifier.alignByBaseline(), maxLines = 1, softWrap = false)
            figure.unit?.let {
                Spacer(Modifier.width(STAT_UNIT_GAP))
                HbText(
                    it,
                    HbTheme.type.labelSBold,
                    Modifier.alignByBaseline(),
                    color = colors.contentSecondary,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

/** «Ejercicio estrella», el nombre y la marca; sin Hits, «Primer Hit en camino» y el guion. */
@Composable
private fun StarExercise(content: HbProfileCardContent) {
    val colors = HbTheme.colors
    Box(Modifier.fillMaxWidth()) {
        HbText(
            stringResource(R.string.ds_stats_star_exercise),
            HbTheme.type.labelSBold,
            Modifier.align(Alignment.TopCenter).paddingFromBaseline(top = STAR_LABEL_BASELINE),
            color = colors.contentSecondary,
            maxLines = 1,
        )
        val nameStyle = italic(HbTheme.type.displayM, STAR_NAME_SIZE, STAR_NAME_LINE)
        val exercise = content.starExercise
        if (exercise == null) {
            HbText(
                stringResource(R.string.profile_card_first_hit),
                nameStyle,
                Modifier.align(Alignment.TopCenter).paddingFromBaseline(top = STAR_NAME_BASELINE),
                textAlign = TextAlign.Center,
                maxLines = 2,
            )
        } else {
            FittedText(
                text = exercise,
                style = nameStyle,
                maxWidth = INNER_WIDTH - NAME_MARGIN * 2,
                modifier = Modifier.align(Alignment.TopCenter).paddingFromBaseline(top = STAR_NAME_BASELINE),
            )
        }
        val markStyle = italic(HbTheme.type.displayXl, MARK_SIZE, MARK_SIZE).let {
            it.copy(style = it.style.copy(letterSpacing = MARK_TRACKING))
        }
        val unitRaise = with(LocalDensity.current) { MARK_UNIT_RAISE.roundToPx() }
        val mark = content.starValue?.takeIf { exercise != null }
        Row(Modifier.align(Alignment.TopCenter).paddingFromBaseline(top = if (mark == null) DASH_BASELINE else MARK_BASELINE)) {
            if (mark == null) {
                HbText(stringResource(R.string.profile_no_value), markStyle, Modifier.alignByBaseline(), color = colors.contentTertiary)
            } else {
                // Una marca larga (p. ej. «1.102,3» en lbs) se encoge para dejar sitio a la unidad.
                FittedText(mark, markStyle, INNER_WIDTH - NAME_MARGIN * 2 - MARK_UNIT_RESERVE, Modifier.alignByBaseline(), colors.bgBrand)
                content.starUnit?.let {
                    Spacer(Modifier.width(MARK_UNIT_GAP))
                    // La unidad, con su línea base 7 por encima de la de la cifra (marco PRF-03.1).
                    HbText(
                        it,
                        HbTheme.type.titleL,
                        Modifier.alignBy { measured -> measured[FirstBaseline] + unitRaise },
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}

/** Texto de una línea que se encoge (letra y su interlínea) si no cabe en [maxWidth]. */
@Composable
private fun FittedText(
    text: String,
    style: HbTextStyle,
    maxWidth: Dp,
    modifier: Modifier = Modifier,
    color: Color = HbTheme.colors.contentPrimary,
) {
    val measurer = rememberTextMeasurer()
    val locale = hbResourceLocale()
    val density = LocalDensity.current
    val fitted = remember(text, style, maxWidth, density, locale) {
        val shown = if (style.allCaps) text.uppercase(locale) else text
        val width = measurer.measure(shown, style.style, maxLines = 1, softWrap = false).size.width
        val max = with(density) { maxWidth.toPx() }
        if (width <= max) {
            style
        } else {
            val factor = max / width
            style.copy(style = style.style.copy(fontSize = style.style.fontSize * factor, lineHeight = style.style.lineHeight * factor))
        }
    }
    HbText(text, fitted, modifier, color = color, maxLines = 1, softWrap = false)
}

/** [base] en cursiva (sintética: Saira Condensed no trae cursiva) y, si se pide, a otro tamaño. */
private fun italic(base: HbTextStyle, size: TextUnit = base.style.fontSize, lineHeight: TextUnit = base.style.lineHeight) =
    base.copy(style = base.style.copy(fontStyle = FontStyle.Italic, fontSize = size, lineHeight = lineHeight))

/**
 * El cromo de [user] con los datos de la ficha: los de la cabecera (peso, altura, edad: «—» si faltan, Q8), el país
 * entero y el ejercicio estrella en peso (C3 en KG) de [totals].
 */
@Composable
fun profileCardContent(user: UserSummary, totals: ProfileTotals): HbProfileCardContent {
    val locale = hbResourceLocale()
    val header = headerContent(user)
    val code = HbFlags.normalize(user.ref.countryCode)
    val star = totals.cardStar(locale)
    return HbProfileCardContent(
        username = user.ref.username,
        photoUrl = user.ref.profilePic?.takeIf { it.isNotBlank() },
        countryCode = code,
        country = hbCountryName(code, locale),
        weight = header.weight,
        height = header.height,
        age = header.age,
        starExercise = star?.let { stringResource(it.exercise.exerciseName()) },
        starValue = star?.value,
        starUnit = star?.unit?.symbol,
    )
}

// Lienzo del cromo: 360 × 640 (el Figma lo pinta al 55 % en la hoja; medidas del marco PRF-03.1 / 03.7 / 03.8).
private const val CARD_WIDTH = 360f
private const val CARD_HEIGHT = 640f

/** Esquinas de la vista previa en la hoja (en dp reales, no del lienzo). */
private val PREVIEW_RADIUS = 16.dp

private val FRAME_INSET_X = 14.dp
private val FRAME_INSET_Y = 18.dp
private val FRAME_WIDTH = 4.dp
private val FRAME_RADIUS = 22.dp
private val INNER_WIDTH = 324.dp

private val PHOTO_HEIGHT = 352.dp
private const val FADE_START = 0.6f
private const val FADE_END = 0.89f
private val INITIALS_TOP = 70.dp
private val INITIALS_DIAMETER = 190.dp
private val INITIALS_SIZE = 96.sp

private val LOGO_START = 15.dp
private val LOGO_TOP = 16.dp
private val LOGO_WIDTH = 105.dp
private val LOGO_HEIGHT = 22.5.dp
private val COUNTRY_END = 17.dp
private val COUNTRY_BASELINE = 30.7.dp
private val FLAG_GAP = 8.dp

private val NAME_BASELINE = 329.dp
private val NAME_MARGIN = 16.dp

private val STATS_TOP = 357.dp
private val STATS_HEIGHT = 57.dp
private val STATS_PADDING = 6.dp
private val DIVIDER_WIDTH = 1.dp
private val STAT_LABEL_BASELINE = 15.5.dp
private val STAT_VALUE_BASELINE = 46.5.dp
private val STAT_UNIT_GAP = 3.dp

private val LINE_TOP = 422.dp
private val LINE_WIDTH = 260.dp
private val LINE_HEIGHT = 1.dp
private const val LINE_ALPHA = 0.8f

private val STAR_LABEL_BASELINE = 449.dp
private val STAR_NAME_BASELINE = 480.dp
private val STAR_NAME_SIZE = 30.sp
private val STAR_NAME_LINE = 31.sp
private val MARK_BASELINE = 552.dp
private val DASH_BASELINE = 558.dp
private val MARK_SIZE = 88.sp
private val MARK_TRACKING = (-0.035).em
private val MARK_UNIT_GAP = 12.dp
private val MARK_UNIT_RESERVE = 56.dp
private val MARK_UNIT_RAISE = 7.dp

@Preview(name = "Cromo", widthDp = 240, heightDp = 400)
@Preview(name = "Cromo · oscuro", widthDp = 240, heightDp = 400, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HbProfileCardPreview() {
    val figure = { value: String, unit: String? -> HbProfileFigure(value, unit) }
    HbTheme {
        Box(Modifier.background(HbTheme.colors.bgSurface).padding(20.dp)) {
            HbProfileCard(
                HbProfileCardContent(
                    username = "marcos_vidal",
                    photoUrl = null,
                    countryCode = "ES",
                    country = "España",
                    weight = figure("92,4", "kg"),
                    height = figure("1,83", "m"),
                    age = figure("27", pluralStringResource(R.plurals.profile_age_years, 27)),
                    starExercise = "Peso muerto",
                    starValue = "262,5",
                    starUnit = "kg",
                ),
                Modifier.width(198.dp),
            )
        }
    }
}
