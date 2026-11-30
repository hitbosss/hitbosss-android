package com.hitbosss.presentation.feature.upload

import android.content.Context
import android.os.Build
import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.accessibility.AccessibilityManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.hitbosss.R
import com.hitbosss.core.format.formatCount
import com.hitbosss.core.format.formatHitPointsFixed2
import com.hitbosss.core.format.formatWeight
import com.hitbosss.core.format.formatWeightValue
import com.hitbosss.core.format.symbol
import com.hitbosss.domain.model.WeightUnit
import com.hitbosss.presentation.designsystem.components.HbAvatar
import com.hitbosss.presentation.designsystem.components.HbAvatarSize
import com.hitbosss.presentation.designsystem.components.HbButton
import com.hitbosss.presentation.designsystem.components.HbButtonType
import com.hitbosss.presentation.designsystem.components.HbDivider
import com.hitbosss.presentation.designsystem.components.HbDividerOrientation
import com.hitbosss.presentation.designsystem.components.HbLogo
import com.hitbosss.presentation.designsystem.components.HbLogoVariant
import com.hitbosss.presentation.designsystem.components.HbStatsUnit
import com.hitbosss.presentation.designsystem.components.HbTag
import com.hitbosss.presentation.designsystem.components.HbTagType
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.designsystem.theme.HbBorder
import com.hitbosss.presentation.designsystem.theme.HbMotion
import com.hitbosss.presentation.designsystem.theme.HbRadius
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTextStyle
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.hbResourceLocale
import com.hitbosss.presentation.feature.ranking.heroTitleRes
import com.hitbosss.presentation.feature.ranking.nameRes
import java.util.Locale

/**
 * Modal «Hit publicado» (upload.md UPL-09.9 y su animación ANI-HP), a pantalla completa sobre lo que haya: velo negro
 * (≈ 78 %) y tarjeta de 340 × 666 (o lo que quepa) con borde de marca, cabecera con el logo y el sello «Nueva marca
 * personal», foto por disciplina fundida a oscuro, atleta, ejercicio, peso, mejora, Puesto · HitPoints · Nivel y «Ver
 * mi Hit en el ranking». Siempre oscuro (el Figma solo lo dibuja así).
 *
 * - Animación de 3,0 s de [HitPublishedMotion] (marca personal: contador, golpe, resplandor y sello; si no, zoom,
 *   contador y acciones). Con «Quitar animaciones» (escala de animaciones 0) aparece con un fundido de 220 ms ya
 *   compuesto, con el resplandor fijo al 45 % (ANI-HP §9).
 * - «Ver mi Hit en el ranking» cierra con un fundido de 220 ms y llama a [onViewRanking]; atrás del sistema cierra igual
 *   y llama a [onDismiss] (Preguntas P2, sin ×: el Flujo 09 no la dibuja). «Compartir» llama a [onShare] (el vídeo de
 *   Compartir Hit, profile.md ANI-SH) sin cerrar el modal.
 * - TalkBack lee una sola frase al abrir (título del panel: «Nueva marca personal. Sentadilla, 180 kilos, 7,5 kilos
 *   más. Puesto 9»).
 * - Háptica (Preguntas P28, propuesta): un toque por cifra del contador, uno fuerte en el impacto y `CONFIRM` al sellar.
 *
 * @param startMs instante de la animación por el que empieza (capturas de los fotogramas del Storyboard).
 */
@Composable
fun HbHitPublishedModal(
    hit: PublishedHitUi,
    onViewRanking: () -> Unit,
    onShare: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    reduceMotion: Boolean = rememberAnimationsRemoved(),
) {
    val time = remember(hit.key) { Animatable(0f) }
    val enter = remember(hit.key) { Animatable(if (reduceMotion) 0f else 1f) }
    val exit = remember(hit.key) { Animatable(1f) }
    var closing by remember(hit.key) { mutableStateOf<Boolean?>(null) }
    val currentOnViewRanking by rememberUpdatedState(onViewRanking)
    val currentOnDismiss by rememberUpdatedState(onDismiss)
    val actionFocus = remember(hit.key) { FocusRequester() }
    val context = LocalContext.current

    LaunchedEffect(hit.key) {
        if (reduceMotion) {
            enter.animateTo(1f, tween(HbMotion.durationFastMs, easing = LinearEasing))
        } else {
            time.animateTo(
                HitPublishedMotion.DURATION_MS.toFloat(),
                tween(HitPublishedMotion.DURATION_MS, easing = LinearEasing),
            )
        }
        // ANI-HP §9: con TalkBack, las acciones reciben el foco al terminar (sin él, no: se vería el anillo de foco).
        if (context.touchExplorationEnabled()) runCatching { actionFocus.requestFocus() }
    }
    LaunchedEffect(closing) {
        val toRanking = closing ?: return@LaunchedEffect
        exit.animateTo(0f, tween(HbMotion.durationFastMs, easing = LinearEasing))
        if (toRanking) currentOnViewRanking() else currentOnDismiss()
    }
    BackHandler(enabled = closing == null) { closing = false }

    val frame = if (reduceMotion) {
        HitPublishedMotion.final(hit.personalBest)
    } else {
        HitPublishedMotion.frame(time.value, hit.personalBest)
    }
    if (!reduceMotion) PublishedHaptics(frame, hit.personalBest)

    HbTheme(darkTheme = true) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .graphicsLayer { alpha = enter.value * exit.value }
                .background(HbTheme.colors.bgOverlay.copy(alpha = HitPublishedMotion.VEIL_ALPHA * frame.veilAlpha))
                // El velo no deja pasar los toques a la pantalla de debajo.
                .pointerInput(Unit) { awaitEachGesture { awaitFirstDown().consume() } },
            contentAlignment = Alignment.Center,
        ) {
            PublishedCard(
                hit = hit,
                frame = frame,
                onViewRanking = { if (closing == null) closing = true },
                onShare = { if (closing == null) onShare() },
                actionFocus = actionFocus,
                modifier = Modifier
                    .windowInsetsPadding(WindowInsets.systemBars)
                    .padding(horizontal = CARD_MARGIN, vertical = HbSpacing.xl)
                    .widthIn(max = CARD_WIDTH)
                    .heightIn(max = CARD_HEIGHT)
                    .fillMaxSize(),
            )
        }
    }
}

@Composable
private fun PublishedCard(
    hit: PublishedHitUi,
    frame: HitPublishedFrame,
    onViewRanking: () -> Unit,
    onShare: () -> Unit,
    actionFocus: FocusRequester,
    modifier: Modifier = Modifier,
) {
    val colors = HbTheme.colors
    val brand = colors.bgBrand
    val shape = RoundedCornerShape(HbRadius.xl)
    val announcement = publishedAnnouncement(hit)
    Box(
        modifier = modifier
            .semantics { paneTitle = announcement }
            .graphicsLayer {
                alpha = frame.modalAlpha
                scaleX = frame.modalScale
                scaleY = frame.modalScale
                translationX = frame.shakeX.dp.toPx()
                translationY = frame.shakeY.dp.toPx()
            }
            .drawBehind { drawGlow(brand, frame.glowAlpha, frame.glowRadius.dp, HbRadius.xl) }
            .clip(shape)
            .background(colors.bgSurface)
            // Con grosor 0 `border` pinta igual una línea de 1 px (Hairline): antes del impacto, sin borde.
            .then(if (frame.borderWidth > 0f) Modifier.border(frame.borderWidth.dp, colors.borderBrand, shape) else Modifier),
    ) {
        Column(Modifier.fillMaxSize()) {
            // Encima de la foto: el sello, al 180 % y girado, se sale de la franja (Storyboard 10).
            Box(Modifier.zIndex(1f)) { CardHeader(hit.personalBest, frame) }
            Box(Modifier.weight(1f).fillMaxWidth()) {
                HeaderPhoto(Modifier.matchParentSize())
                CardBody(hit, frame, onViewRanking, onShare, actionFocus, Modifier.align(Alignment.BottomStart))
            }
        }
    }
}

/**
 * Franja casi negra de 44 dentro del borde de 2 (.fig «Barra»): logo a la izquierda y, si es marca personal, el sello
 * (Label/S/SemiBold) a la derecha, a 16 del borde interior.
 */
@Composable
private fun CardHeader(personalBest: Boolean, frame: HitPublishedFrame) {
    val colors = HbTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .background(colors.bgCanvas)
            .padding(top = HbBorder.thick, start = HbBorder.thick + HbSpacing.md, end = HbBorder.thick + HbSpacing.md)
            .height(HEADER_HEIGHT),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HbLogo(HbLogoVariant.Horizontal, Modifier.width(LOGO_WIDTH))
        Spacer(Modifier.weight(1f))
        if (personalBest) {
            HbText(
                text = stringResource(R.string.upload_published_record),
                style = HbTheme.type.labelSSemiBold,
                color = colors.contentBrand,
                maxLines = 1,
                modifier = Modifier.graphicsLayer {
                    alpha = frame.sealAlpha
                    rotationZ = frame.sealRotation
                    scaleX = frame.sealScale
                    scaleY = frame.sealScale
                    // Crece y gira desde su borde derecho: al 180 % no se sale de la tarjeta.
                    transformOrigin = TransformOrigin(1f, 0.5f)
                },
            )
        }
    }
}

/**
 * Foto de fondo por disciplina (pesas: Powerhit y Crosshit, B3): `hit-publicado` del Figma con su recorte («Foto de
 * fondo», de la franja del logo al fondo de la tarjeta), con el «Degradado para legibilidad» hacia la superficie.
 */
@Composable
private fun HeaderPhoto(modifier: Modifier = Modifier) {
    val surface = HbTheme.colors.bgSurface
    Box(modifier) {
        Image(
            painter = painterResource(R.drawable.im_upload_published_lifts),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alignment = Alignment.TopCenter,
            modifier = Modifier.matchParentSize(),
        )
        Box(
            Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(*PHOTO_FADE.map { (stop, alpha) -> stop to surface.copy(alpha = alpha) }.toTypedArray()),
                ),
        )
    }
}

@Composable
private fun CardBody(
    hit: PublishedHitUi,
    frame: HitPublishedFrame,
    onViewRanking: () -> Unit,
    onShare: () -> Unit,
    actionFocus: FocusRequester,
    modifier: Modifier = Modifier,
) {
    val locale = hbResourceLocale()
    Column(
        modifier
            .fillMaxWidth()
            .padding(start = BODY_PADDING, end = BODY_PADDING, bottom = BODY_PADDING_BOTTOM),
    ) {
        Row(
            Modifier.fadeUp(frame.athleteAlpha, frame.athleteOffsetY),
            horizontalArrangement = Arrangement.spacedBy(HbSpacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HbAvatar(hit.username, hit.profilePic, HbAvatarSize.S, Modifier.size(AVATAR))
            HbText(hit.username, HbTheme.type.labelLSemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.height(ATHLETE_GAP))
        HbText(
            text = stringResource(heroTitleRes(hit.sport, hit.exercise)),
            style = HbTheme.type.displayM,
            maxLines = 1,
            modifier = Modifier.fadeUp(frame.exerciseAlpha, frame.exerciseOffsetY),
        )
        WeightFigure(hit, frame, locale)
        hit.improvement?.let { improvement ->
            HbTag(
                text = stringResource(R.string.upload_published_improvement, formatWeight(improvement, locale)),
                type = HbTagType.Brand,
                icon = painterResource(HbIcons.ArrowUpward),
                modifier = Modifier.fadeUp(frame.improvementAlpha, frame.improvementOffsetY),
            )
        }
        PublishedData(hit, locale, Modifier.padding(top = DATA_TOP).graphicsLayer { alpha = frame.dataAlpha })
        HbButton(
            text = stringResource(R.string.upload_published_view_ranking),
            onClick = onViewRanking,
            // Con letra grande no cabe en una línea (F5.fix-5): parte en dos en vez de cortarse.
            maxLines = 2,
            modifier = Modifier
                .padding(top = HbSpacing.xl)
                .fillMaxWidth()
                .focusRequester(actionFocus)
                .graphicsLayer { alpha = frame.actionsAlpha },
        )
        // «Compartir»: secundario de contorno a 8 bajo el primario (UPL-09.9).
        HbButton(
            text = stringResource(R.string.upload_published_share),
            onClick = onShare,
            // «Secundario contorno» del Figma = el Tertiary del DS (borde gris, fondo de la superficie).
            type = HbButtonType.Tertiary,
            maxLines = 2,
            modifier = Modifier
                .padding(top = HbSpacing.xs)
                .fillMaxWidth()
                .testTag("published_share")
                .graphicsLayer { alpha = frame.actionsAlpha },
        )
    }
}

/** La cifra que cuenta (sin «KG» hasta después del golpe) y la unidad pegada a 8 dp, en la misma línea base. */
@Composable
private fun WeightFigure(hit: PublishedHitUi, frame: HitPublishedFrame, locale: Locale) {
    val colors = HbTheme.colors
    val step = frame.counterStep
    val value = HitPublishedMotion.counterValue(step.coerceAtLeast(0), hit.total.value)
    Row(verticalAlignment = Alignment.Bottom) {
        HbText(
            text = formatWeightValue(value, locale),
            style = FigureStyle,
            maxLines = 1,
            modifier = Modifier
                .alignByBaseline()
                .graphicsLayer {
                    alpha = if (step >= 0) 1f else 0f
                    scaleX = frame.figureScale
                    scaleY = frame.figureScale
                    transformOrigin = TransformOrigin(0f, 0.5f)
                },
        )
        Spacer(Modifier.width(HbSpacing.xs))
        HbText(
            text = hit.total.unit.symbol,
            style = HbTheme.type.displayM,
            color = colors.contentSecondary,
            maxLines = 1,
            modifier = Modifier
                .alignByBaseline()
                .graphicsLayer { alpha = frame.unitAlpha },
        )
    }
}

/** Un dato de Puesto · HitPoints · Nivel. */
private data class PublishedStatUi(val label: String, val value: String, val unit: String? = null, val note: String? = null)

/**
 * Puesto · HitPoints · Nivel con separadores; cada columna solo si hay dato (B17: sin puesto si es `null`). Como el
 * Figma, tres huecos iguales aunque falte alguno; si un dato no cabe en el suyo (F5.fix-5: «PRINCIPIANTE» a 360 dp o
 * con la letra grande), las columnas que hay se reparten todo el ancho y, si aun así no cabe, encogen las cifras más
 * anchas (hasta el 60 %); si no basta, etiquetas y notas parten línea por palabras y, como último recurso, también las
 * cifras. Nunca se cortan.
 */
@Composable
private fun PublishedData(hit: PublishedHitUi, locale: Locale, modifier: Modifier = Modifier) {
    val stats = buildList {
        hit.position?.let { position ->
            add(
                PublishedStatUi(
                    label = stringResource(R.string.upload_published_position),
                    value = stringResource(R.string.upload_published_position_value, formatCount(position, locale)),
                    note = hit.previousPosition?.let {
                        stringResource(R.string.upload_published_previous, formatCount(it, locale))
                    },
                ),
            )
        }
        hit.hitPoints?.let { hitPoints ->
            add(
                PublishedStatUi(
                    label = stringResource(R.string.upload_published_hitpoints),
                    value = formatHitPointsFixed2(hitPoints, locale),
                    unit = HbStatsUnit.HP.symbol,
                ),
            )
        }
        hit.level?.let { level ->
            add(PublishedStatUi(label = stringResource(R.string.upload_published_level), value = stringResource(level.nameRes())))
        }
    }
    if (stats.isEmpty()) return
    val type = HbTheme.type
    val valueStyle = ValueStyle
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val layout = remember(stats, constraints.maxWidth, density, locale, valueStyle) {
            fun width(text: String, style: HbTextStyle) = measurer.measure(
                if (style.allCaps) text.uppercase(locale) else text,
                style.style,
                maxLines = 1,
                softWrap = false,
            ).size.width
            with(density) {
                val gap = (HbBorder.thin + HbSpacing.sm).roundToPx()
                val unitGap = HbSpacing.xs2.roundToPx()
                // Lo que no encoge: unidad, etiqueta y nota; y aire antes del separador de la derecha.
                val noteGap = HbSpacing.xs3.roundToPx()
                val units = stats.map { stat -> stat.unit?.let { width(it, type.labelMSemiBold) + unitGap } ?: 0 }
                val fixed = stats.map { stat ->
                    maxOf(
                        width(stat.label, type.labelSSemiBold),
                        stat.note?.let { NOTE_ICON.roundToPx() + noteGap + width(it, type.labelSSemiBold) } ?: 0,
                    )
                }
                // Partiendo línea por palabras: la palabra más ancha.
                fun widestWord(text: String, style: HbTextStyle) = text.split(' ').maxOf { width(it, style) }
                val fixedWrapped = stats.map { stat ->
                    maxOf(
                        widestWord(stat.label, type.labelSSemiBold),
                        stat.note?.let { NOTE_ICON.roundToPx() + noteGap + widestWord(it, type.labelSSemiBold) } ?: 0,
                    )
                }
                val margins = stats.indices.map { if (it < stats.lastIndex) unitGap else 0 }
                publishedDataLayout(
                    available = constraints.maxWidth - gap * (stats.size - 1),
                    units = units,
                    fixed = fixed,
                    fixedWrapped = fixedWrapped,
                    margins = margins,
                    slots = DATA_COLUMNS,
                ) { index, scale -> width(stats[index].value, scaledValueStyle(valueStyle, scale)) }
            }
        }
        Row(Modifier.height(IntrinsicSize.Min)) {
            stats.forEachIndexed { index, stat ->
                if (index > 0) {
                    HbDivider(Modifier.fillMaxHeight(), HbDividerOrientation.Vertical)
                    Spacer(Modifier.width(HbSpacing.sm))
                }
                PublishedStat(
                    stat = stat,
                    valueStyle = with(density) { scaledValueStyle(valueStyle, layout.valueScales[index]) },
                    wrapLabels = layout.wrapLabels,
                    wrapValues = layout.wrapValues,
                    modifier = Modifier
                        .width(with(density) { layout.widths[index].toDp() })
                        .padding(end = with(density) { layout.margins[index].toDp() }),
                )
            }
        }
    }
}

/**
 * Anchos (px, con su margen derecho) de las columnas de [publishedDataLayout], escala de cada cifra (1 = sin encoger)
 * y si etiquetas y notas, o también las cifras (último recurso), tienen que partir línea.
 */
internal data class PublishedDataLayout(
    val widths: List<Int>,
    val valueScales: List<Float>,
    val margins: List<Int>,
    val wrapLabels: Boolean = false,
    val wrapValues: Boolean = false,
)

/**
 * Reparte [available] px entre las columnas que hay. La columna `i` necesita su cifra (`valueWidth(i, escala)`, px)
 * más [units], al menos [fixed] (etiqueta y nota en una línea), y además [margins] (aire antes del separador).
 * 1. Si todas caben en `available / slots`: huecos iguales de ese ancho (el Figma; sobra el resto a la derecha).
 * 2. Si no, pero caben todas juntas: cada una lo suyo y lo que sobra, a partes iguales.
 * 3. Si ni así: encogen solo las cifras más anchas que un tope (el mayor con el que todo cabe), nunca por debajo de
 *    [MIN_VALUE_SCALE].
 * 4. Si ni con todas al mínimo: lo mismo con etiquetas y notas partiendo línea por palabras ([fixedWrapped]).
 * 5. Si ni así: cifras al mínimo, anchos proporcionales y todo parte línea.
 *
 * Las escalas se comprueban midiendo: con la letra grande del sistema el ancho no es proporcional al tamaño.
 */
internal fun publishedDataLayout(
    available: Int,
    units: List<Int>,
    fixed: List<Int>,
    fixedWrapped: List<Int>,
    margins: List<Int>,
    slots: Int,
    valueWidth: (index: Int, scale: Float) -> Int,
): PublishedDataLayout {
    val columns = units.indices
    val natural = columns.map { valueWidth(it, 1f) }
    fun need(i: Int, value: Int, minimum: List<Int>) = maxOf(value + units[i], minimum[i]) + margins[i]
    fun spread(widths: List<Int>, scales: List<Float>, wrapLabels: Boolean): PublishedDataLayout {
        val extra = (available - widths.sum()) / widths.size
        return PublishedDataLayout(widths.map { it + extra }, scales, margins, wrapLabels)
    }

    val needs = columns.map { need(it, natural[it], fixed) }
    val slot = available / slots
    if (needs.all { it <= slot }) return PublishedDataLayout(List(needs.size) { slot }, List(needs.size) { 1f }, margins)
    if (needs.sum() <= available) return spread(needs, List(needs.size) { 1f }, wrapLabels = false)

    // Mayor escala (≥ el mínimo) con la que la cifra `i` no pasa de `cap` px: estimada y comprobada midiendo.
    fun scaleFor(i: Int, cap: Int): Pair<Float, Int> {
        if (natural[i] <= cap) return 1f to natural[i]
        var scale = (cap.toFloat() / natural[i]).coerceAtLeast(MIN_VALUE_SCALE)
        var width = valueWidth(i, scale)
        while (width > cap && scale > MIN_VALUE_SCALE) {
            scale = (scale * FIT_STEP).coerceAtLeast(MIN_VALUE_SCALE)
            width = valueWidth(i, scale)
        }
        return scale to width
    }
    fun fit(cap: Int) = columns.map { scaleFor(it, cap) }
    val floor = fit(0)

    // Pasos 3 y 4: el mayor tope de cifra con el que todo cabe, o null si ni con todas al mínimo.
    fun shrink(minimum: List<Int>, wrapLabels: Boolean): PublishedDataLayout? {
        fun total(fit: List<Pair<Float, Int>>) = columns.sumOf { need(it, fit[it].second, minimum) }
        if (total(floor) > available) return null
        var low = 0
        var high = natural.max()
        repeat(FIT_STEPS) {
            val mid = (low + high + 1) / 2
            if (total(fit(mid)) <= available) low = mid else high = mid - 1
        }
        val best = fit(low)
        return spread(columns.map { need(it, best[it].second, minimum) }, best.map { it.first }, wrapLabels)
    }
    shrink(fixed, wrapLabels = false)?.let { return it }
    shrink(fixedWrapped, wrapLabels = true)?.let { return it }

    val needsAtFloor = columns.map { need(it, floor[it].second, fixedWrapped) }
    val sum = needsAtFloor.sum()
    return PublishedDataLayout(
        widths = needsAtFloor.map { (it.toLong() * available / sum).toInt() },
        valueScales = floor.map { it.first },
        margins = margins,
        wrapLabels = true,
        wrapValues = true,
    )
}

/** [base] con la letra a [scale] de su tamaño en px (no en sp: con la letra grande del sistema no es lo mismo). */
private fun Density.scaledValueStyle(base: HbTextStyle, scale: Float): HbTextStyle =
    if (scale >= 1f) base else base.copy(style = base.style.copy(fontSize = (base.style.fontSize.toPx() * scale).toSp()))

@Composable
private fun PublishedStat(
    stat: PublishedStatUi,
    valueStyle: HbTextStyle,
    wrapLabels: Boolean,
    wrapValues: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = HbTheme.colors
    val lines = if (wrapLabels) Int.MAX_VALUE else 1
    Column(modifier) {
        HbText(stat.label, HbTheme.type.labelSSemiBold, color = colors.contentSecondary, maxLines = lines)
        Spacer(Modifier.height(HbSpacing.xs3))
        Row(verticalAlignment = Alignment.Bottom) {
            HbText(
                text = stat.value,
                style = valueStyle,
                maxLines = if (wrapValues) Int.MAX_VALUE else 1,
                softWrap = wrapValues,
                // Sin `fill`: la unidad conserva su sitio si la cifra parte línea.
                modifier = Modifier.weight(1f, fill = false).alignByBaseline(),
            )
            stat.unit?.let {
                Spacer(Modifier.width(HbSpacing.xs2))
                HbText(it, HbTheme.type.labelMSemiBold, color = colors.contentSecondary, modifier = Modifier.alignByBaseline())
            }
        }
        stat.note?.let {
            Row(
                Modifier.padding(top = HbSpacing.xs3),
                horizontalArrangement = Arrangement.spacedBy(HbSpacing.xs3),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painter = painterResource(HbIcons.ArrowUpward),
                    contentDescription = null,
                    tint = colors.contentBrand,
                    modifier = Modifier.size(NOTE_ICON),
                )
                HbText(it, HbTheme.type.labelSSemiBold, Modifier.weight(1f, fill = false), maxLines = lines)
            }
        }
    }
}

/** La frase de TalkBack al abrir (ANI-HP §9): sello, ejercicio y peso, mejora y puesto, lo que haya. */
@Composable
private fun publishedAnnouncement(hit: PublishedHitUi): String {
    val locale = hbResourceLocale()
    val lbs = hit.total.unit == WeightUnit.Lbs
    val exercise = stringResource(heroTitleRes(hit.sport, hit.exercise))
    return buildString {
        if (hit.personalBest) append(stringResource(R.string.upload_published_a11y_record)).append(' ')
        append(
            stringResource(
                if (lbs) R.string.upload_published_a11y_hit_lbs else R.string.upload_published_a11y_hit_kg,
                exercise,
                formatWeightValue(hit.total.value, locale),
            ),
        )
        hit.improvement?.let {
            append(
                stringResource(
                    if (lbs) R.string.upload_published_a11y_improvement_lbs else R.string.upload_published_a11y_improvement_kg,
                    formatWeightValue(it.value, locale),
                ),
            )
        }
        hit.position?.let { append(stringResource(R.string.upload_published_a11y_position, formatCount(it, locale))) }
    }
}

/** Un toque por cifra, uno fuerte en el impacto (marca personal) y `CONFIRM` al sellar (Preguntas P28). */
@Composable
private fun PublishedHaptics(frame: HitPublishedFrame, personalBest: Boolean) {
    val view = LocalView.current
    val step = frame.counterStep
    LaunchedEffect(step) {
        if (step < 0) return@LaunchedEffect
        if (step == HitPublishedMotion.FINAL_STEP && personalBest) view.hitImpact() else view.hitTick()
    }
    val sealed = personalBest && frame.sealAlpha > 0f
    LaunchedEffect(sealed) { if (sealed) view.hitConfirm() }
}

private fun View.hitTick() {
    performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
}

private fun View.hitImpact() {
    performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
}

private fun View.hitConfirm() {
    performHapticFeedback(
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) HapticFeedbackConstants.CONFIRM
        else HapticFeedbackConstants.CONTEXT_CLICK,
    )
}

/**
 * Resplandor neón de marca alrededor del borde (ANI-HP §6, §10): sombra de color sin desplazamiento. Desde la API 28,
 * con `setShadowLayer`; antes (el lienzo por hardware no pinta sombras de figuras), unos anillos que se desvanecen.
 */
private fun DrawScope.drawGlow(color: Color, alpha: Float, radius: Dp, corner: Dp) {
    if (alpha <= 0f || radius <= 0.dp) return
    val radiusPx = radius.toPx()
    val cornerPx = corner.toPx()
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        drawIntoCanvas { canvas ->
            val paint = android.graphics.Paint().apply {
                isAntiAlias = true
                this.color = color.copy(alpha = alpha).toArgb()
                setShadowLayer(radiusPx / 2f, 0f, 0f, color.copy(alpha = alpha).toArgb())
            }
            canvas.nativeCanvas.drawRoundRect(0f, 0f, size.width, size.height, cornerPx, cornerPx, paint)
        }
    } else {
        val rings = GLOW_RINGS
        for (i in 1..rings) {
            val spread = radiusPx * i / rings
            drawRoundRect(
                color = color.copy(alpha = alpha * (1f - i.toFloat() / (rings + 1)) / rings),
                topLeft = androidx.compose.ui.geometry.Offset(-spread / 2f, -spread / 2f),
                size = androidx.compose.ui.geometry.Size(size.width + spread, size.height + spread),
                cornerRadius = CornerRadius(cornerPx + spread / 2f),
                style = Stroke(width = spread),
            )
        }
    }
}

private fun Modifier.fadeUp(alpha: Float, offsetY: Float): Modifier = graphicsLayer {
    this.alpha = alpha
    translationY = offsetY.dp.toPx()
}

/** «Quitar animaciones» (Ajustes › Accesibilidad) = escala de animaciones 0 (ANI-HP §9). */
@Composable
fun rememberAnimationsRemoved(): Boolean {
    val context = LocalContext.current
    return remember(context) { context.animationsRemoved() }
}

private fun Context.touchExplorationEnabled(): Boolean =
    getSystemService(AccessibilityManager::class.java)?.isTouchExplorationEnabled == true

private fun Context.animationsRemoved(): Boolean =
    Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f

/** Cifra del peso: Display/2XL (.fig), con cifras tabulares. */
private val FigureStyle: HbTextStyle
    @Composable get() = HbTheme.type.display2xl.let { base ->
        base.copy(style = base.style.copy(fontFeatureSettings = TABULAR))
    }

/**
 * Cifras de Puesto · HitPoints · Nivel: Title/L (.fig). «AVANZADO» no cabe en un tercio: el reparto da a cada columna lo
 * suyo (en el .fig el Nivel se ajusta a su texto y las otras dos crecen).
 */
private val ValueStyle: HbTextStyle
    @Composable get() = HbTheme.type.titleL

private const val TABULAR = "tnum"
private const val DATA_COLUMNS = 3
private const val FIT_STEPS = 8
/** Las cifras de Puesto · HitPoints · Nivel no encogen por debajo del 60 % (F5.fix-5). */
internal const val MIN_VALUE_SCALE = 0.6f
private const val FIT_STEP = 0.97f
private const val GLOW_RINGS = 6
/** «Degradado para legibilidad» del Figma (Pantalla / Hit publicado): posición → opacidad de `bg/surface`. */
private val PHOTO_FADE = listOf(0f to 0.05f, 0.3f to 0.2f, 0.55f to 0.8f, 0.72f to 0.97f, 1f to 0.97f)

/** Medidas del .fig (09.11 «Modal»): 342 × 668 a 24 de los lados; borde de 2 y 20 de margen interior. */
private val CARD_WIDTH = 342.dp
private val CARD_HEIGHT = 668.dp
private val CARD_MARGIN = HbSpacing.xl
private val HEADER_HEIGHT = 44.dp
private val LOGO_WIDTH = 96.dp
private val BODY_PADDING = HbBorder.thick + HbSpacing.lg
private val BODY_PADDING_BOTTOM = HbBorder.thick + HbSpacing.lg
private val AVATAR = 24.dp
private val ATHLETE_GAP = 6.dp
private val DATA_TOP = 22.dp
private val NOTE_ICON = 14.dp
