package com.hitbosss.presentation.feature.auth

import android.content.res.Configuration
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.hitbosss.R
import com.hitbosss.core.dev.devTestTagsAsResourceId
import com.hitbosss.presentation.designsystem.components.HbButton
import com.hitbosss.presentation.designsystem.components.HbEdgeToEdgeDialogWindow
import com.hitbosss.presentation.designsystem.components.HbSystemBars
import com.hitbosss.presentation.designsystem.theme.HbElevation
import com.hitbosss.presentation.designsystem.theme.HbRadius
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.hbShadow

/**
 * Modal de bienvenida de la ficha (login.md LOG-06.1; medido en Login/Flujo 06 x520): en su propia ventana, sobre el
 * paso del nombre con el velo `bg/overlay`, como el Dialog del DS (y como él, centrado en el área segura y como mucho de
 * 360). No es el Dialog del DS: lleva una imagen a sangre arriba y un titular de dos líneas.
 *
 * No se cierra tocando fuera (propuesta de la spec: es la entrada del flujo); atrás es [onBack], lo mismo que la flecha
 * del paso (sale de la ficha).
 */
@Composable
internal fun ProfileSetupWelcome(onContinue: () -> Unit, onBack: () -> Unit) {
    Dialog(
        onDismissRequest = onBack,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        HbEdgeToEdgeDialogWindow()
        HbSystemBars()
        Box(
            Modifier
                .fillMaxSize()
                .devTestTagsAsResourceId()
                .background(HbTheme.colors.bgOverlay)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(WELCOME_MARGIN),
            contentAlignment = Alignment.Center,
        ) {
            ProfileSetupWelcomeCard(onContinue)
        }
    }
}

/**
 * La tarjeta: 326 de ancho en 390, radio 24, `bg/surface`. Arriba la imagen a sangre (188 de alto: la cabecera del Figma
 * aplanada, las filas de ranking de muestra detrás del brazo con polvo rojo; `.claude/tools/flatten_welcome.sh`);
 * debajo, con 24 a los lados, 20 arriba y 24 abajo: sobretítulo Label/M SemiBold `content/brand`, a 4 el titular en
 * Display/L (la segunda línea en `content/brand`) y a 16 el Button Primary a todo el ancho. Si no cabe (letra grande),
 * el texto se desplaza.
 */
@Composable
private fun ProfileSetupWelcomeCard(onContinue: () -> Unit, modifier: Modifier = Modifier) {
    val colors = HbTheme.colors
    val shape = RoundedCornerShape(HbRadius.xl)
    val title = stringResource(R.string.auth_profile_welcome_title_lead)
    Column(
        modifier
            .widthIn(max = WELCOME_MAX_WIDTH)
            .fillMaxWidth()
            // La sombra suave que dibuja el Figma bajo el modal (05 · Elevation, Floating).
            .hbShadow(HbElevation.Floating, shape)
            .clip(shape)
            .background(colors.bgSurface)
            .semantics { paneTitle = title }
            .verticalScroll(rememberScrollState()),
    ) {
        HbTheme(darkTheme = true) {
            Image(
                painter = painterResource(R.drawable.im_profile_setup_welcome),
                contentDescription = null,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(WELCOME_IMAGE_HEIGHT)
                    .background(HbTheme.colors.bgCanvas),
                contentScale = ContentScale.Crop,
            )
        }
        Column(
            Modifier.padding(
                start = HbSpacing.xl,
                end = HbSpacing.xl,
                top = HbSpacing.lg,
                bottom = HbSpacing.xl,
            ),
        ) {
            HbText(
                stringResource(R.string.auth_profile_welcome_overline),
                HbTheme.type.labelMSemiBold,
                color = colors.contentBrand,
            )
            Spacer(Modifier.height(HbSpacing.xs2))
            Column(Modifier.semantics(mergeDescendants = true) { heading() }) {
                HbText(title, HbTheme.type.displayL)
                HbText(
                    stringResource(R.string.auth_profile_welcome_title_accent),
                    HbTheme.type.displayL,
                    color = colors.contentBrand,
                )
            }
            Spacer(Modifier.height(HbSpacing.md))
            HbButton(
                text = stringResource(R.string.auth_profile_welcome_action),
                onClick = onContinue,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(ProfileSetupTags.WELCOME_CONTINUE),
            )
        }
    }
}

/** Como el Dialog del DS: 32 a cada lado en 390 y como mucho 360 de ancho. */
private val WELCOME_MARGIN = HbSpacing.xl2
private val WELCOME_MAX_WIDTH = 360.dp
private val WELCOME_IMAGE_HEIGHT = 188.dp

// El modal vive en su propia ventana y no se pinta en la vista previa: aquí, su tarjeta.
@Preview(name = "Claro", widthDp = 390)
@Preview(name = "Oscuro", widthDp = 390, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ProfileSetupWelcomePreview() {
    HbTheme {
        Box(Modifier.background(HbTheme.colors.bgOverlay).padding(WELCOME_MARGIN)) {
            ProfileSetupWelcomeCard(onContinue = {})
        }
    }
}
