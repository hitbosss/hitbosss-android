package com.hitbosss.presentation.navigation

import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.union
import androidx.compose.material3.FabPosition
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import com.hitbosss.presentation.designsystem.components.HbFab
import com.hitbosss.presentation.designsystem.components.HbMainTab
import com.hitbosss.presentation.designsystem.components.HbNavigationBar
import com.hitbosss.presentation.designsystem.components.HbToastAnchors
import com.hitbosss.presentation.designsystem.components.HbToastHost
import com.hitbosss.presentation.designsystem.components.HbToastHostDefaults
import com.hitbosss.presentation.designsystem.components.LocalHbToastAnchors
import com.hitbosss.presentation.designsystem.components.hbCoachMarkTarget
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.feature.tutorial.TutorialTarget

/**
 * Shell de la app (01-architecture §3): la barra de pestañas del DS abajo (Ranking · Progreso · Perfil, B1), el FAB
 * «Subir Hit» 16 dp sobre la barra y del borde derecho (solo en Ranking) y el sitio de los Toast (encima de la barra y
 * del FAB). Pasiva: qué se muestra lo decide quien la llama según el destino actual.
 *
 * A sangre: no reserva la barra de estado (la aplica el Header de cada pantalla) y a [content] le da el alto que queda
 * sobre la barra de pestañas, con su inset ya consumido; sin barra, la pantalla llega hasta abajo y aplica ella el
 * inset de la barra del sistema. Una pantalla puede pedir que los Toast salgan encima de su acción principal y con su
 * tema (`Modifier.hbToastAnchor()`, [LocalHbToastAnchors]).
 *
 * @param selectedTab pestaña activa; `null` = sin barra (pantallas a pantalla completa).
 * @param showUploadHit muestra el FAB «Subir Hit» (B1: solo en Ranking).
 * @param containerColor lo que se ve detrás de las pantallas (en los fundidos de las transiciones).
 */
@Composable
fun MainScaffold(
    selectedTab: HbMainTab?,
    onSelectTab: (HbMainTab) -> Unit,
    showUploadHit: Boolean,
    onUploadHit: () -> Unit,
    toastHostState: SnackbarHostState,
    modifier: Modifier = Modifier,
    containerColor: Color = HbTheme.colors.bgCanvas,
    content: @Composable () -> Unit,
) {
    val toastAnchors = remember { HbToastAnchors() }
    CompositionLocalProvider(LocalHbToastAnchors provides toastAnchors) {
        Scaffold(
            modifier = modifier,
            bottomBar = {
                // Al entrar en una pantalla a pantalla completa (o volver de ella) la barra baja (o sube) a la vez que
                // la transición de la pantalla, en vez de desaparecer de golpe sobre la que sale. Al bajar sigue
                // pintando la última pestaña.
                var lastTab by remember { mutableStateOf(selectedTab ?: HbMainTab.Ranking) }
                SideEffect { if (selectedTab != null) lastTab = selectedTab }
                AnimatedVisibility(
                    visible = selectedTab != null,
                    // Desliza y a la vez cambia de alto, para que la pantalla de encima crezca o mengüe con ella.
                    enter = slideInVertically(tween(PUSH_TRANSITION_MS)) { it } +
                        expandVertically(tween(PUSH_TRANSITION_MS)),
                    exit = slideOutVertically(tween(PUSH_TRANSITION_MS)) { it } +
                        shrinkVertically(tween(PUSH_TRANSITION_MS)),
                ) {
                    HbNavigationBar(selected = selectedTab ?: lastTab, onSelect = onSelectTab)
                }
            },
            snackbarHost = {
                // Con zona de apoyo, el Toast toma el tema de esa pantalla (invertido respecto a lo que tiene detrás).
                HbTheme(darkTheme = toastAnchors.darkTheme ?: HbTheme.colors.isDark) {
                    HbToastHost(
                        hostState = toastHostState,
                        windowInsets = HbToastHostDefaults.windowInsets.union(toastAnchors.insets),
                    )
                }
            },
            floatingActionButton = {
                if (showUploadHit) {
                    HbFab(onClick = onUploadHit, modifier = Modifier.hbCoachMarkTarget(TutorialTarget.UploadFab))
                }
            },
            floatingActionButtonPosition = FabPosition.End,
            containerColor = containerColor,
            contentColor = HbTheme.colors.contentPrimary,
            contentWindowInsets = WindowInsets(0),
        ) { padding ->
            Box(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)) { content() }
        }
    }
}

@Preview(name = "Claro", widthDp = 390, heightDp = 844)
@Preview(name = "Oscuro", widthDp = 390, heightDp = 844, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun MainScaffoldPreview() {
    HbTheme {
        MainScaffold(
            selectedTab = HbMainTab.Ranking,
            onSelectTab = {},
            showUploadHit = true,
            onUploadHit = {},
            toastHostState = remember { SnackbarHostState() },
        ) {}
    }
}
