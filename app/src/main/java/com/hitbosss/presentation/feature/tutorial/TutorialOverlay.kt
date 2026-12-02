package com.hitbosss.presentation.feature.tutorial

import android.content.res.Configuration
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.hitbosss.R
import com.hitbosss.presentation.designsystem.components.HbButton
import com.hitbosss.presentation.designsystem.components.HbCoachMarkOverlay
import com.hitbosss.presentation.designsystem.components.HbCoachMarkSpot
import com.hitbosss.presentation.designsystem.components.HbCoachMarkTooltip
import com.hitbosss.presentation.designsystem.components.HbLogo
import com.hitbosss.presentation.designsystem.components.HbLogoVariant
import com.hitbosss.presentation.designsystem.components.LocalHbCoachMarkTargets
import com.hitbosss.presentation.designsystem.components.hbTouchHeight
import com.hitbosss.presentation.designsystem.theme.HbRadius
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.rememberAnimationsRemoved
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest

/**
 * El paso de [state] sobre la pantalla (login.md TUT): la bienvenida de TUT-01 o el coach-mark con sus recortes y su
 * tarjeta. Un coach-mark espera a que todo lo que resalta esté en pantalla (p. ej. la hoja que abre TUT-02.4); hasta
 * entonces no se pinta nada. El paso que enseña una hoja va en otra ventana, creada después de la de la hoja, para
 * quedar encima de ella.
 *
 * @param visible la pantalla está en primer plano (sin otra encima ni un diálogo del sistema delante).
 */
@Composable
fun TutorialOverlay(state: TutorialUiState?, visible: Boolean, onNext: () -> Unit, onSkip: () -> Unit) {
    if (state == null || !visible) return
    val targets = LocalHbCoachMarkTargets.current ?: return
    when (val step = state.current) {
        TutorialStep.Welcome -> HbCoachMarkOverlay(spots = emptyList(), onBack = onSkip) {
            RankingTutorialWelcome(
                heroTop = targets[TutorialTarget.RankingHero]?.top,
                onStart = onNext,
                onSkip = onSkip,
            )
        }
        is TutorialStep.CoachMark -> {
            val spots = step.highlights.mapNotNull { highlight ->
                targets[highlight.target]?.let { HbCoachMarkSpot(it, highlight.shape, highlight.filled) }
            }
            val anchor = step.anchor?.let { targets[it] }
            if (spots.size != step.highlights.size || (step.anchor != null && anchor == null)) return
            // La hoja que abre el paso entra deslizándose: el velo sale cuando se ha quedado quieta (y su ventana, encima).
            if (step.showsProfileCard && !rememberSettled(spots)) return
            key(step.showsProfileCard) {
                HbCoachMarkOverlay(
                    spots = spots,
                    onBack = onSkip,
                    placement = step.placement,
                    anchor = anchor,
                    gesture = step.gesture,
                    gestureMotion = !rememberAnimationsRemoved(),
                ) {
                    HbCoachMarkTooltip(
                        title = stringResource(step.title),
                        text = step.textArg?.let { pluralStringResource(step.text, it, it) } ?: stringResource(step.text),
                        step = state.dot ?: 0,
                        stepCount = state.dotCount,
                        onSkip = onSkip,
                        onNext = onNext,
                    )
                }
            }
        }
    }
}

/** `true` cuando [spots] llevan [SETTLE_MS] sin moverse. */
@Composable
private fun rememberSettled(spots: List<HbCoachMarkSpot>): Boolean {
    var settled by remember { mutableStateOf(false) }
    val current by rememberUpdatedState(spots)
    LaunchedEffect(Unit) {
        snapshotFlow { current }.collectLatest {
            settled = false
            delay(SETTLE_MS)
            settled = true
        }
    }
    return settled
}

/**
 * TUT-01.1 (Tutorial 01 · x520): tarjeta negra (siempre oscura, como las piezas de B9) de 16 a los lados, desde arriba
 * del hero ([heroTop], en píxeles de la pantalla; sin él, bajo la cabecera) hasta 52 sobre la barra de gestos (deja ver
 * la barra de pestañas), radio 24, con la ilustración a sangre (placeholder del PDF, GA-ASSETS). Arriba el logo y
 * «Saltar»; abajo «DEMUESTRA / TU FUERZA.» (Display/XL, «FUERZA.» en el rojo de marca, `bg/brand`: en esta pieza oscura `content/brand` sería el rojo claro), «Sube tu Hit y compite.» (Body/L) y
 * Button Primary L «Empezar» a todo el ancho, con 24 de margen.
 */
@Composable
fun RankingTutorialWelcome(heroTop: Float?, onStart: () -> Unit, onSkip: () -> Unit, modifier: Modifier = Modifier) {
    val density = LocalDensity.current
    val top = heroTop?.let { with(density) { it.toDp() } }
        ?: with(density) { WindowInsets.statusBars.getTop(this).toDp() } + WELCOME_FALLBACK_TOP
    val bottom = with(density) { WindowInsets.navigationBars.getBottom(this).toDp() } + WELCOME_BOTTOM
    val headline = stringResource(R.string.tutorial_welcome_line1)
    HbTheme(darkTheme = true) {
        val colors = HbTheme.colors
        Box(
            modifier
                .fillMaxSize()
                .padding(start = HbSpacing.md, end = HbSpacing.md, top = top, bottom = bottom)
                .clip(RoundedCornerShape(HbRadius.xl))
                .background(colors.bgCanvas)
                .semantics { paneTitle = headline },
        ) {
            Image(
                painter = painterResource(R.drawable.im_tutorial_welcome),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
            Column(Modifier.fillMaxSize().padding(start = HbSpacing.xl, top = HbSpacing.lg, end = HbSpacing.xl, bottom = HbSpacing.xl)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    HbLogo(
                        HbLogoVariant.Horizontal,
                        Modifier.height(LOGO_HEIGHT),
                        contentDescription = stringResource(R.string.app_name),
                    )
                    Spacer(Modifier.weight(1f))
                    HbText(
                        text = stringResource(R.string.ds_coachmark_skip),
                        style = HbTheme.type.bodyMSemiBold,
                        color = colors.contentPrimary,
                        // Zona táctil de 48 sin mover el dibujo (la fila sigue midiendo lo que el texto).
                        modifier = Modifier
                            .hbTouchHeight()
                            .clickable(role = Role.Button, onClick = onSkip)
                            .wrapContentHeight()
                            .padding(horizontal = HbSpacing.md, vertical = HbSpacing.xs),
                    )
                }
                Spacer(Modifier.weight(1f))
                HbText(
                    text = buildAnnotatedString {
                        append(headline)
                        append('\n')
                        val highlight = stringResource(R.string.tutorial_welcome_highlight)
                        val line = stringResource(R.string.tutorial_welcome_line2, highlight)
                        val at = line.indexOf(highlight)
                        append(line)
                        if (at >= 0) {
                            addStyle(SpanStyle(color = colors.bgBrand), headline.length + 1 + at, headline.length + 1 + at + highlight.length)
                        }
                    },
                    style = HbTheme.type.displayXl,
                    color = colors.contentPrimary,
                )
                Spacer(Modifier.height(HbSpacing.md))
                HbText(stringResource(R.string.tutorial_welcome_message), HbTheme.type.bodyL, color = colors.contentPrimary)
                Spacer(Modifier.height(HbSpacing.md))
                HbButton(
                    text = stringResource(R.string.tutorial_welcome_start),
                    onClick = onStart,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

/** Medidas del marco TUT-01.1 (tarjeta de y ≈ 96 a 776 en 844, logo de 22 de alto). */
private val WELCOME_BOTTOM = 52.dp
private val WELCOME_FALLBACK_TOP = 56.dp
private val LOGO_HEIGHT = 22.dp
private const val SETTLE_MS = 250L

@Preview(name = "Claro", widthDp = 390, heightDp = 844)
@Preview(name = "Oscuro", widthDp = 390, heightDp = 844, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun RankingTutorialWelcomePreview() {
    HbTheme {
        Box(Modifier.fillMaxSize().background(HbTheme.colors.bgOverlay)) {
            RankingTutorialWelcome(heroTop = null, onStart = {}, onSkip = {})
        }
    }
}
