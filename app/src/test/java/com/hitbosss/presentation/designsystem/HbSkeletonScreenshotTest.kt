package com.hitbosss.presentation.designsystem

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hitbosss.presentation.designsystem.components.HbSkeleton
import com.hitbosss.presentation.designsystem.components.HbSkeletonBlock
import com.hitbosss.presentation.designsystem.components.HbSkeletonType
import com.hitbosss.presentation.designsystem.components.hbShimmer
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * `HbSkeleton` con el reloj congelado ([captureFrozenSheet]) a [SHIMMER_AT] ms, cuando la banda del brillo está donde
 * la dibuja el Figma (su borde izquierdo al 45 % del ancho), para `/figma-check` contra `Feedback/Ficha · Skeleton`,
 * sección 04: tarjetas Light (X 80) y Dark (X 812), Y 1896, 708 × 640, con Fila ranking en (25, 57), Hero en (25, 133),
 * Tarjeta en (25, 345) y Texto en (25, 555). La hoja `Feedback/Skeleton` recorta la Tarjeta y el Texto (marcos sin
 * actualizar): se compara con la ficha.
 *
 * Sin dibujo: «Quitar animaciones» (bloques sin brillo) y un esqueleto propio con [HbSkeletonBlock] + `hbShimmer`.
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HbSkeletonScreenshotTest {

    private val motion = object : MotionDurationScale {
        override var scaleFactor = 1f
    }

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>(effectContext = motion)

    @Test @Config(qualifiers = LIGHT)
    fun cardLight() = compose.captureFrozenSheet(708, 640, SHIMMER_AT) { Card("Light") }

    @Test @Config(qualifiers = DARK)
    fun cardDark() = compose.captureFrozenSheet(708, 640, SHIMMER_AT) { Card("Dark") }

    @Test @Config(qualifiers = DARK)
    fun reducedMotionDark() {
        motion.scaleFactor = 0f
        compose.captureFrozenSheet(708, 640, SHIMMER_AT) { Card("Dark") }
    }

    @Test @Config(qualifiers = LIGHT)
    fun customBlocksLight() = compose.captureFrozenSheet(390, 120, SHIMMER_AT) { CustomBlocks() }

    @Test @Config(qualifiers = DARK)
    fun customBlocksDark() = compose.captureFrozenSheet(390, 120, SHIMMER_AT) { CustomBlocks() }

    private companion object {
        const val LIGHT = "es-rES-w720dp-h844dp-xxhdpi"
        const val DARK = "es-rES-w720dp-h844dp-night-xxhdpi"

        /** Banda de 120 de −120 a 358 en 1,2 s: su borde izquierdo en 161 (45 % de 358) hacia los 704 ms. */
        const val SHIMMER_AT = 704L
    }
}

private val CONTENT_WIDTH = 358.dp

@Composable
private fun Card(label: String) {
    Box {
        ThemeCard(708.dp, 640.dp, label)
        At(25, 57) { HbSkeleton(HbSkeletonType.RankingRow, Modifier.width(CONTENT_WIDTH)) }
        At(25, 133) { HbSkeleton(HbSkeletonType.Hero, Modifier.width(390.dp)) }
        At(25, 345) { HbSkeleton(HbSkeletonType.Card, Modifier.width(CONTENT_WIDTH)) }
        At(25, 555) { HbSkeleton(HbSkeletonType.Text, Modifier.width(CONTENT_WIDTH)) }
    }
}

/** Fila de lista montada con bloques sueltos (avatar, dos líneas y una cifra) y un solo brillo en el contenedor. */
@Composable
private fun CustomBlocks() {
    Row(
        modifier = Modifier.padding(HbSpacing.md).width(CONTENT_WIDTH).hbShimmer(),
        horizontalArrangement = Arrangement.spacedBy(HbSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HbSkeletonBlock(48.dp, 48.dp, shape = CircleShape)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(HbSpacing.xs)) {
            HbSkeletonBlock(160.dp, 12.dp)
            HbSkeletonBlock(96.dp, 10.dp)
        }
        HbSkeletonBlock(56.dp, 20.dp)
    }
}
