package com.hitbosss.presentation.designsystem.components

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.hitbosss.presentation.designsystem.theme.HbTheme

/**
 * Tirar para recargar (sin ficha en el DS): el `PullToRefreshBox` de Material 3 con el indicador en los colores de la
 * app (F15.41): círculo `bg/surface` (como las superficies elevadas, también en oscuro) y la flecha/arco en
 * `content/brand`, el color del [HbSpinner] de pantalla. Lo usan Ranking, Perfil y Progreso (Físico y Fuerza).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HbPullToRefreshBox(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val state = rememberPullToRefreshState()
    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier,
        state = state,
        indicator = {
            PullToRefreshDefaults.Indicator(
                state = state,
                isRefreshing = isRefreshing,
                modifier = Modifier.align(Alignment.TopCenter),
                containerColor = HbTheme.colors.bgSurface,
                color = HbTheme.colors.contentBrand,
            )
        },
        content = content,
    )
}
