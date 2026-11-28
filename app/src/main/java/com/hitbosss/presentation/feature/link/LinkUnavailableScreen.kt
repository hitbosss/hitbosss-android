package com.hitbosss.presentation.feature.link

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.hitbosss.R
import com.hitbosss.presentation.designsystem.components.HbEmptyAction
import com.hitbosss.presentation.designsystem.components.HbEmptyState
import com.hitbosss.presentation.designsystem.components.HbEmptyStateDefaults
import com.hitbosss.presentation.designsystem.components.HbEmptyStateType
import com.hitbosss.presentation.designsystem.components.HbHeader
import com.hitbosss.presentation.designsystem.components.HbHeaderType
import com.hitbosss.presentation.designsystem.components.HbStatusBarStyle
import com.hitbosss.presentation.designsystem.components.HbSystemBars
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbTheme

/** Lo que abría el enlace (variante Contenido de «Pantalla / Enlace no disponible»). */
enum class LinkTarget(@StringRes val header: Int, @StringRes val title: Int, @StringRes val message: Int) {
    Profile(R.string.profile_title, R.string.profile_link_unavailable_title, R.string.profile_link_unavailable_message),
    Hit(R.string.hit_link_header, R.string.hit_link_unavailable_title, R.string.hit_link_unavailable_message),
}

/**
 * Por qué no se puede mostrar lo enlazado: [Unavailable] (borrado, cambiado de nombre, archivado o no visible: un único
 * mensaje que no dice el motivo) o [Offline] (sin respuesta del API al abrirlo).
 */
enum class LinkProblem { Unavailable, Offline }

/**
 * «Pantalla / Enlace no disponible» (Novedades para desarrollo, peticiones 09 y 10: Perfil · Flujo 04, 04.2 y 04.7;
 * Compartir · Flujo 18, 18.2 y 18.4), pasiva. Solo cuando el perfil o el Hit se abren **por un enlace**; desde la app,
 * Perfil y Ver Hit siguen con lo suyo.
 *
 * Header Nav sin acciones («Perfil», «Hit» o, sin conexión, «Enlace») y el Empty State de la librería centrado en el
 * hueco que queda sobre los 96 de abajo del marco: no disponible = Invitado con su emblema (`person` en Perfil,
 * `videocam_off` en Hit) y «Ir al ranking»; sin conexión = Sin conexión con «Reintentar». La flecha atrás (y el atrás
 * del sistema) llevan al ranking, como «Ir al ranking».
 */
@Composable
fun LinkUnavailableScreen(
    target: LinkTarget,
    problem: LinkProblem,
    onGoToRanking: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    HbSystemBars(style = HbStatusBarStyle.Default)
    BackHandler(onBack = onGoToRanking)
    val offline = problem == LinkProblem.Offline
    Column(modifier.fillMaxSize().background(HbTheme.colors.bgCanvas)) {
        HbHeader(
            title = stringResource(if (offline) R.string.link_offline_header else target.header),
            type = HbHeaderType.Nav,
            onBack = onGoToRanking,
        )
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = maxHeight)
                    .padding(start = HbSpacing.md, end = HbSpacing.md, bottom = CONTENT_BOTTOM),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (offline) {
                    HbEmptyStateDefaults.Offline(
                        onRetry = onRetry,
                        modifier = Modifier.fillMaxWidth(),
                        message = stringResource(R.string.link_offline_message),
                    )
                } else {
                    HbEmptyState(
                        type = HbEmptyStateType.Guest,
                        title = stringResource(target.title),
                        message = stringResource(target.message),
                        modifier = Modifier.fillMaxWidth(),
                        systemIcon = if (target == LinkTarget.Hit) painterResource(HbIcons.VideocamOffFill) else null,
                        primaryAction = HbEmptyAction(stringResource(R.string.link_go_to_ranking), onGoToRanking),
                    )
                }
            }
        }
    }
}

/** «Contenido» del marco: 96 de relleno abajo (el Empty State se centra en lo que queda encima). */
private val CONTENT_BOTTOM = HbSpacing.xl6 + HbSpacing.md

@Preview(name = "Claro", widthDp = 390, heightDp = 844)
@Preview(name = "Oscuro", widthDp = 390, heightDp = 844, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun LinkUnavailableScreenPreview() {
    HbTheme { LinkUnavailableScreen(LinkTarget.Profile, LinkProblem.Unavailable, onGoToRanking = {}, onRetry = {}) }
}
