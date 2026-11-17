package com.hitbosss.presentation.designsystem

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.hitbosss.presentation.designsystem.components.HbLogo
import com.hitbosss.presentation.designsystem.components.HbLogoVariant
import com.hitbosss.presentation.designsystem.icons.HbBrand
import com.hitbosss.presentation.designsystem.theme.HbBorder
import com.hitbosss.presentation.designsystem.theme.HbRadius
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Lámina de marca: la tarjeta «Light y Dark» (04) de cada ficha de Brand, en claro y en oscuro, para `/figma-check`.
 * Tarjetas de 708 de ancho; la clara está en x 80 de cada ficha y la oscura en x 812.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HbBrandScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private fun capture(content: @Composable () -> Unit) {
        compose.setContent {
            HbTheme {
                Box(Modifier.testTag(SHEET).background(HbTheme.colors.bgCanvas)) { BrandCard(content) }
            }
        }
        compose.onNodeWithTag(SHEET).captureRoboImage()
    }

    // Ficha · Marca/Logo (11.01): tarjeta en y 1683, alto 232.

    @Test @Config(qualifiers = CARD)
    fun logoLight() = capture { Logos() }

    @Test @Config(qualifiers = CARD_NIGHT)
    fun logoDark() = capture { Logos() }

    // Ficha · Isotipo (11.02): y 1448, alto 106.

    @Test @Config(qualifiers = CARD)
    fun isotipoLight() = capture { Isotipo() }

    @Test @Config(qualifiers = CARD_NIGHT)
    fun isotipoDark() = capture { Isotipo() }

    // Ficha · Icono de app (11.03): y 1501, alto 106.

    @Test @Config(qualifiers = CARD)
    fun appIconLight() = capture { AppIcons() }

    @Test @Config(qualifiers = CARD_NIGHT)
    fun appIconDark() = capture { AppIcons() }

    // Ficha · Ilustración (11.04): y 1448, alto 122. En claro es blanca sobre blanco, como en el Figma.

    @Test @Config(qualifiers = CARD)
    fun illustrationLight() = capture { Illustration() }

    @Test @Config(qualifiers = CARD_NIGHT)
    fun illustrationDark() = capture { Illustration() }

    private companion object {
        const val SHEET = "sheet"
        const val CARD = "es-rES-w720dp-h400dp-xxhdpi"
        const val CARD_NIGHT = "es-rES-w720dp-h400dp-night-xxhdpi"
    }
}

/** Tarjeta «Light»/«Dark» de las fichas: radio md, borde border/default, 24 de margen dentro del borde. */
@Composable
private fun BrandCard(content: @Composable () -> Unit) {
    val colors = HbTheme.colors
    val shape = RoundedCornerShape(HbRadius.md)
    Column(
        Modifier
            .width(708.dp)
            .background(colors.bgCanvas, shape)
            .border(HbBorder.thin, colors.borderDefault, shape)
            .padding(HbBorder.thin + HbSpacing.xl),
    ) {
        HbText(if (colors.isDark) "Dark" else "Light", HbTheme.type.labelSSemiBold, color = colors.contentTertiary)
        Spacer(Modifier.height(HbSpacing.md))
        content()
    }
}

/** Las tres variantes centradas en una fila de 150 (tarjeta de 232, como la ficha), en la x de su dibujo en la ficha. */
@Composable
private fun Logos() {
    Box(Modifier.fillMaxWidth().height(150.dp)) {
        HbLogo(HbLogoVariant.Horizontal, Modifier.align(Alignment.CenterStart).offset(x = (-2).dp))
        HbLogo(HbLogoVariant.Vertical, Modifier.align(Alignment.CenterStart).offset(x = 243.dp))
        HbLogo(HbLogoVariant.Isotipo, Modifier.align(Alignment.CenterStart).offset(x = 509.dp))
    }
}

@Composable
private fun Isotipo() {
    Icon(painterResource(HbBrand.Isotipo), contentDescription = null, tint = HbTheme.colors.bgBrand)
}

@Composable
private fun AppIcons() {
    Row(horizontalArrangement = Arrangement.spacedBy(HbSpacing.sm)) {
        Image(painterResource(HbBrand.AppIcon), contentDescription = null)
        Image(painterResource(HbBrand.AppIconCircle), contentDescription = null)
    }
}

@Composable
private fun Illustration() {
    Icon(painterResource(HbBrand.Lift), contentDescription = null, tint = HbTheme.colors.contentOnBrand)
}
