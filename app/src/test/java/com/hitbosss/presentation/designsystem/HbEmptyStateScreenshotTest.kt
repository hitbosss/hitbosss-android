package com.hitbosss.presentation.designsystem

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.hitbosss.presentation.designsystem.components.HbEmptyAction
import com.hitbosss.presentation.designsystem.components.HbEmptyState
import com.hitbosss.presentation.designsystem.components.HbEmptyStateDefaults
import com.hitbosss.presentation.designsystem.components.HbEmptyStateType
import com.hitbosss.presentation.designsystem.components.HbGhostContent
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * `HbEmptyState` con la disposición de la hoja `Feedback/Empty State` (812 × 1642), partida en dos para `/figma-check`
 * (bloques de 358 en X 25 y 407, con su margen de 40 arriba incluido):
 * - Contenido (zona 0, 0, 812, 748): Vacío en (25, 24), Primero en (407, 24), Sin resultados en (25, 364) y Error en
 *   (407, 364).
 * - Sistema (zona 0, 748, 812, 894): Sin conexión en (25, 0), Permiso en (407, 0) e Invitado en (25, 436).
 * El oscuro se compara bloque a bloque con la tarjeta Dark de `Feedback/Ficha · Empty State`, sección 04 (sin
 * Invitado).
 * Error y Sin conexión salen de [HbEmptyStateDefaults]. Sin dibujo: fantasmas de Fotos y Tarjetas y letra al 200 %.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HbEmptyStateScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private fun capture(width: Int, height: Int, content: @Composable () -> Unit) {
        compose.setContent { HbSheet(width.dp, height.dp) { content() } }
        compose.onNodeWithTag(SHEET).captureRoboImage()
    }

    @Test @Config(qualifiers = LIGHT)
    fun contentTypesLight() = capture(812, 748) { ContentTypes() }

    @Test @Config(qualifiers = DARK)
    fun contentTypesDark() = capture(812, 748) { ContentTypes() }

    @Test @Config(qualifiers = LIGHT)
    fun systemTypesLight() = capture(812, 894) { SystemTypes() }

    @Test @Config(qualifiers = DARK)
    fun systemTypesDark() = capture(812, 894) { SystemTypes() }

    @Test @Config(qualifiers = LIGHT)
    fun otherGhostsLight() = capture(812, 360) { OtherGhosts() }

    @Test @Config(qualifiers = DARK)
    fun otherGhostsDark() = capture(812, 360) { OtherGhosts() }

    @Test @Config(qualifiers = LIGHT)
    fun largeFontLight() = capture(390, 900) {
        HbFontScale(2f) {
            Column(Modifier.padding(horizontal = HbSpacing.md)) {
                HbEmptyStateDefaults.Error(ERROR_MESSAGE, onRetry = {})
            }
        }
    }

    private companion object {
        const val LIGHT = "es-rES-w820dp-h900dp-xxhdpi"
        const val DARK = "es-rES-w820dp-h900dp-night-xxhdpi"
    }
}

private const val ERROR_MESSAGE = "No hemos podido cargar el ranking. Inténtalo de nuevo en unos segundos."
private val BLOCK = Modifier.width(358.dp)

@Composable
private fun ContentTypes() {
    At(25, 24) {
        HbEmptyState(
            type = HbEmptyStateType.Empty,
            title = "Todavía no hay Hits",
            message = "Nadie ha subido un Hit en este ejercicio. Graba el tuyo y abre el ranking.",
            modifier = BLOCK,
        )
    }
    At(407, 24) {
        HbEmptyState(
            type = HbEmptyStateType.First,
            title = "Sé el primero",
            message = "El primer Hit marca el récord a batir. Todos los que vengan detrás irán a por ti.",
            modifier = BLOCK,
        )
    }
    At(25, 364) {
        HbEmptyState(
            type = HbEmptyStateType.NoResults,
            title = "Sin resultados",
            message = "Ningún Hit coincide con estos filtros. Prueba a quitar alguno.",
            modifier = BLOCK,
        )
    }
    At(407, 364) { HbEmptyStateDefaults.Error(ERROR_MESSAGE, onRetry = {}, modifier = BLOCK) }
}

@Composable
private fun SystemTypes() {
    At(25, 0) { HbEmptyStateDefaults.Offline(onRetry = {}, modifier = BLOCK) }
    At(407, 0) {
        HbEmptyState(
            type = HbEmptyStateType.Permission,
            title = "Necesitamos tu cámara",
            message = "Para grabar un Hit, HitBosss necesita acceso a la cámara. Puedes cambiarlo en Ajustes.",
            modifier = BLOCK,
            primaryAction = HbEmptyAction("Dar permiso") {},
            secondaryAction = HbEmptyAction("Ahora no") {},
        )
    }
    At(25, 436) {
        HbEmptyState(
            type = HbEmptyStateType.Guest,
            title = "Crea tu cuenta",
            message = "Con una cuenta subes Hits, entras en el ranking y sigues tu progreso. Sin ella puedes ver el " +
                "ranking y los Hits de otros.",
            modifier = BLOCK,
            primaryAction = HbEmptyAction("Crear cuenta") {},
            secondaryAction = HbEmptyAction("Iniciar sesión") {},
        )
    }
}

/** Vacío con el fantasma de Fotos y Sin resultados con el de Tarjetas (la lupa, centrada en el fantasma). */
@Composable
private fun OtherGhosts() {
    At(25, 0) {
        HbEmptyState(
            type = HbEmptyStateType.Empty,
            title = "Todavía no hay Hits",
            message = "Cuando subas tu primer Hit aparecerá aquí.",
            modifier = BLOCK,
            ghost = HbGhostContent.Photos,
        )
    }
    At(407, 0) {
        HbEmptyState(
            type = HbEmptyStateType.NoResults,
            title = "Sin resultados",
            message = "Ningún objetivo coincide con estos filtros. Prueba a quitar alguno.",
            modifier = BLOCK,
            ghost = HbGhostContent.Cards,
        )
    }
}
