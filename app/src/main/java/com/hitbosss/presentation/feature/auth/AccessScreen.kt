package com.hitbosss.presentation.feature.auth

import android.content.res.Configuration
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.fromHtml
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.hitbosss.R
import com.hitbosss.presentation.designsystem.components.HbButton
import com.hitbosss.presentation.designsystem.components.HbButtonType
import com.hitbosss.presentation.designsystem.components.HbEmptyStateDefaults
import com.hitbosss.presentation.designsystem.components.HbLogo
import com.hitbosss.presentation.designsystem.components.HbLogoVariant
import com.hitbosss.presentation.designsystem.components.HbStatusBarStyle
import com.hitbosss.presentation.designsystem.components.HbSystemBars
import com.hitbosss.presentation.designsystem.components.hbToastAnchor
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.HbWindowBackdrop
import com.hitbosss.presentation.feature.legal.LegalSheet
import com.hitbosss.presentation.feature.legal.LegalSheetHost

/**
 * Acceso: conecta [AccessViewModel] con la pantalla, la navegación que pide y la hoja de los textos legales.
 *
 * @param onSignUp «Crear cuenta» (LOG-05.2).
 * @param onSignIn «Iniciar sesión» (LOG-02.2).
 * @param onForceUpdate «Reintentar» de LOG-01.A consiguió respuesta y la versión instalada es menor que la mínima.
 */
@Composable
fun AccessRoute(
    onSignUp: () -> Unit,
    onSignIn: () -> Unit,
    onForceUpdate: () -> Unit,
    viewModel: AccessViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val signUp by rememberUpdatedState(onSignUp)
    val signIn by rememberUpdatedState(onSignIn)
    val forceUpdate by rememberUpdatedState(onForceUpdate)
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(viewModel, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            viewModel.events.collect { event ->
                when (event) {
                    AccessEvent.OpenSignUp -> signUp()
                    AccessEvent.OpenSignIn -> signIn()
                    AccessEvent.ForceUpdate -> forceUpdate()
                }
            }
        }
    }
    AccessScreen(state = state, onAction = viewModel::onAction)
    LegalSheetHost(state.legalSheet, onDismiss = { viewModel.onAction(AccessAction.CloseLegal) })
}

/**
 * Acceso (login.md LOG-01.2): logo arriba, foto de marca a sangre y abajo «Crear cuenta», «Iniciar sesión» y la nota
 * legal con enlaces a los textos legales (como hoy; el Figma no la dibuja como enlace, Pregunta 26). Siempre en oscuro
 * (foto). Sin Google ni Apple: el Figma no los pone aquí (están en Iniciar sesión y Crear cuenta) y Apple no va en
 * Android (B12). Con [AccessUiState.offline], LOG-01.A.
 *
 * Los Toast de la app (la sesión caducada al volver aquí) salen encima de «Crear cuenta» (LOG-02.B), no sobre los
 * botones.
 */
@Composable
fun AccessScreen(state: AccessUiState, onAction: (AccessAction) -> Unit, modifier: Modifier = Modifier) {
    if (state.offline) {
        AccessOffline(onRetry = { onAction(AccessAction.Retry) }, modifier = modifier)
    } else {
        AccessContent(onAction = onAction, modifier = modifier)
    }
}

/**
 * Medidas de LOG-01.2 (marco Android de 390 × 844: barra de estado de 40 y zona de gestos de 16): logo de 30 de alto
 * centrado en una franja de 44 bajo la barra de estado (centro a 62); botones de 44 a 16 de los lados y 8 entre ellos;
 * nota (Body/S, 2 líneas) a 8 del segundo botón y a 16 de la zona de gestos.
 *
 * Foto de marca (dos atletas ante la «S» roja con brillo, fundida a negro arriba y abajo): la composición del Figma
 * (fondo, isotipo con su resplandor, la foto en modo trama, la pareja recortada encima y los dos degradados) aplanada
 * en una imagen de 390 × 844 a ×3. Cubre la pantalla entera desde arriba (Crop), como el marco del Figma.
 */
@Composable
private fun AccessContent(onAction: (AccessAction) -> Unit, modifier: Modifier = Modifier) {
    HbTheme(darkTheme = true) {
        val colors = HbTheme.colors
        HbSystemBars(style = HbStatusBarStyle.Light, navigationBarStyle = HbStatusBarStyle.Light)
        // Ventanas anchas (B32): los lados de la columna de 480, del mismo negro.
        HbWindowBackdrop(colors.bgCanvas)
        BoxWithConstraints(modifier.fillMaxSize().background(colors.bgCanvas)) {
            Image(
                painter = painterResource(R.drawable.im_access_photo),
                contentDescription = null,
                modifier = Modifier.matchParentSize(),
                contentScale = ContentScale.Crop,
                alignment = Alignment.TopCenter,
            )
            Column(
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = maxHeight)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical))
                    .padding(bottom = HbSpacing.md),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Box(Modifier.fillMaxWidth().height(LOGO_BAR_HEIGHT), contentAlignment = Alignment.Center) {
                    HbLogo(
                        variant = HbLogoVariant.Horizontal,
                        modifier = Modifier.height(LOGO_HEIGHT),
                        contentDescription = stringResource(R.string.app_name),
                    )
                }
                Column(
                    Modifier
                        .fillMaxWidth()
                        .hbToastAnchor()
                        .padding(horizontal = HbSpacing.screenHorizontal),
                ) {
                    HbButton(
                        text = stringResource(R.string.auth_create_account),
                        onClick = { onAction(AccessAction.CreateAccount) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(HbSpacing.xs))
                    HbButton(
                        text = stringResource(R.string.auth_sign_in),
                        onClick = { onAction(AccessAction.SignIn) },
                        modifier = Modifier.fillMaxWidth(),
                        type = HbButtonType.Tertiary,
                    )
                    Spacer(Modifier.height(HbSpacing.xs))
                    LegalNote(onOpen = { onAction(AccessAction.OpenLegal(it)) })
                }
            }
        }
    }
}

/** «Al continuar aceptas las condiciones de uso y la política de privacidad.», con los dos textos legales enlazados. */
@Composable
private fun LegalNote(onOpen: (LegalSheet) -> Unit) {
    val html = stringResource(R.string.auth_access_legal)
    val open by rememberUpdatedState(onOpen)
    val text = remember(html) {
        AnnotatedString.fromHtml(
            htmlString = html,
            linkStyles = TextLinkStyles(SpanStyle(textDecoration = TextDecoration.Underline)),
            linkInteractionListener = { link ->
                when ((link as? LinkAnnotation.Url)?.url) {
                    LEGAL_LINK_TERMS -> open(LegalSheet.Terms)
                    LEGAL_LINK_PRIVACY -> open(LegalSheet.Privacy)
                }
            },
        )
    }
    HbText(
        text = text,
        style = HbTheme.type.bodyS,
        modifier = Modifier.fillMaxWidth(),
        color = HbTheme.colors.contentTertiary,
        textAlign = TextAlign.Center,
    )
}

/**
 * LOG-01.A: Empty State «Sin conexión» con el texto de la pantalla y «Reintentar», centrado en la pantalla entera (como
 * el Figma; los mismos insets arriba y abajo, para no quedar bajo las barras) y con desplazamiento si no cabe. Sigue el
 * tema del sistema (el Figma lo dibuja en claro).
 */
@Composable
private fun AccessOffline(onRetry: () -> Unit, modifier: Modifier = Modifier) {
    HbSystemBars()
    BoxWithConstraints(modifier.fillMaxSize().background(HbTheme.colors.bgCanvas)) {
        val density = LocalDensity.current
        val insets = WindowInsets.safeDrawing
        val vertical = with(density) { maxOf(insets.getTop(density), insets.getBottom(density)).toDp() }
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .heightIn(min = maxHeight)
                .padding(horizontal = HbSpacing.screenHorizontal, vertical = vertical),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            HbEmptyStateDefaults.Offline(
                onRetry = onRetry,
                modifier = Modifier.fillMaxWidth(),
                message = stringResource(R.string.auth_access_offline_message),
            )
        }
    }
}

/** `href` de los enlaces de `auth_access_legal`. */
private const val LEGAL_LINK_TERMS = "terms"
private const val LEGAL_LINK_PRIVACY = "privacy"

/** Logo horizontal de LOG-01.2: 30 de alto, centrado en una franja de 44 bajo la barra de estado (medido). */
private val LOGO_HEIGHT = 30.dp
private val LOGO_BAR_HEIGHT = 44.dp

@Preview(name = "Acceso", widthDp = 390, heightDp = 844)
@Composable
private fun AccessScreenPreview() {
    HbTheme { AccessScreen(state = AccessUiState(), onAction = {}) }
}

@Preview(name = "Sin conexión · claro", widthDp = 390, heightDp = 844)
@Preview(name = "Sin conexión · oscuro", widthDp = 390, heightDp = 844, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun AccessOfflinePreview() {
    HbTheme { AccessScreen(state = AccessUiState(offline = true), onAction = {}) }
}
