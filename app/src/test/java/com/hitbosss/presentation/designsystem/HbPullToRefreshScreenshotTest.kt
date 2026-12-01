package com.hitbosss.presentation.designsystem

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hitbosss.presentation.designsystem.components.HbPullToRefreshBox
import com.hitbosss.presentation.designsystem.theme.HbRadius
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * `HbPullToRefreshBox` recargando (sin ficha en el DS, F15.41): el indicador arriba, círculo `bg/surface` y arco
 * `content/brand`, sobre un fondo de tarjetas (`bg/subtle`, como Progreso; las tarjetas empiezan más abajo para que el
 * círculo quede sobre el fondo) para ver el contraste en claro y oscuro. Reloj congelado a los 200 ms.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HbPullToRefreshScreenshotTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test @Config(qualifiers = LIGHT)
    fun refreshingLight() = compose.captureFrozenSheet(390, 300, atMillis = 200) { Refreshing() }

    @Test @Config(qualifiers = DARK)
    fun refreshingDark() = compose.captureFrozenSheet(390, 300, atMillis = 200) { Refreshing() }

    private companion object {
        const val LIGHT = "es-rES-w390dp-h844dp-xxhdpi"
        const val DARK = "es-rES-w390dp-h844dp-night-xxhdpi"
    }
}

@Composable
private fun Refreshing() {
    val c = HbTheme.colors
    HbPullToRefreshBox(isRefreshing = true, onRefresh = {}, modifier = Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .background(c.bgSubtle)
                .verticalScroll(rememberScrollState())
                .padding(start = HbSpacing.md, top = 120.dp, end = HbSpacing.md, bottom = HbSpacing.md),
            verticalArrangement = Arrangement.spacedBy(HbSpacing.sm),
        ) {
            repeat(3) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .background(c.bgSurface, RoundedCornerShape(HbRadius.sm)),
                ) {}
            }
        }
    }
}
