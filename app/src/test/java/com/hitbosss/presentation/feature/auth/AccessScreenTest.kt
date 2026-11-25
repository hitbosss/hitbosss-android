package com.hitbosss.presentation.feature.auth

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hitbosss.presentation.designsystem.components.HbToastType
import com.hitbosss.presentation.designsystem.components.HbToastVisuals
import com.hitbosss.presentation.designsystem.theme.DarkHbColors
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.HbWindow
import com.hitbosss.presentation.feature.legal.LegalSheet
import com.hitbosss.presentation.navigation.MainScaffold
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Lo que hace cada toque en Acceso (LOG-01.2) y en su estado sin conexión (LOG-01.A), los enlaces de la nota legal y dónde
 * sale un Toast del shell sobre Acceso.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
class AccessScreenTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val actions = mutableListOf<AccessAction>()

    private fun show(state: AccessUiState) {
        compose.setContent { HbTheme { HbWindow { AccessScreen(state, onAction = { actions += it }) } } }
        compose.waitForIdle()
    }

    /** Toca la palabra [word] dentro de la nota legal (un enlace de `LinkAnnotation`). */
    private fun tapInLegalNote(word: String) {
        val note = compose.onNodeWithText(word, substring = true)
        val layouts = mutableListOf<TextLayoutResult>()
        note.fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action!!(layouts)
        val layout = layouts.first()
        val box = layout.getBoundingBox(layout.layoutInput.text.text.indexOf(word) + word.length / 2)
        note.performTouchInput { click(box.center) }
        compose.waitForIdle()
    }

    @Test
    fun `crear cuenta e iniciar sesion piden su pantalla`() {
        show(AccessUiState())

        compose.onNodeWithText("CREAR CUENTA").performClick()
        compose.onNodeWithText("INICIAR SESIÓN").performClick()

        assertEquals(listOf(AccessAction.CreateAccount, AccessAction.SignIn), actions)
    }

    @Test
    fun `los enlaces de la nota abren las condiciones de uso y la politica de privacidad`() {
        show(AccessUiState())

        tapInLegalNote("condiciones de uso")
        tapInLegalNote("política de privacidad")

        assertEquals(
            listOf(AccessAction.OpenLegal(LegalSheet.Terms), AccessAction.OpenLegal(LegalSheet.Privacy)),
            actions,
        )
    }

    @Test
    fun `el logo se anuncia como HitBosss`() {
        show(AccessUiState())

        compose.onNodeWithContentDescription("HitBosss").assertExists()
    }

    @Test
    fun `sin conexion solo ofrece Reintentar, con el texto de LOG-01A`() {
        show(AccessUiState(offline = true))

        compose.onNodeWithText("SIN CONEXIÓN").assertExists()
        compose.onNodeWithText("Necesitamos internet para cargar el ranking la primera vez. Revisa tu conexión.")
            .assertExists()
        compose.onNodeWithText("CREAR CUENTA").assertDoesNotExist()
        compose.onNodeWithText("REINTENTAR").performClick()

        assertEquals(listOf(AccessAction.Retry), actions)
    }

    /**
     * Con el sistema en claro (Acceso siempre es oscuro), un Toast del shell sale 10 por encima de «Crear cuenta» y con
     * el tema de Acceso: fondo `bg/inverse` oscuro (#F4F4F4), no el negro del tema claro, que no se vería sobre el negro.
     */
    @Test
    fun `en el shell un Toast sale 10 por encima de Crear cuenta y con el tema oscuro de Acceso`() {
        compose.setContent {
            HbTheme {
                HbWindow {
                    val state = remember { SnackbarHostState() }
                    LaunchedEffect(Unit) {
                        state.showSnackbar(
                            HbToastVisuals(HbToastType.Info, "Tu sesión ha expirado", duration = SnackbarDuration.Indefinite),
                        )
                    }
                    MainScaffold(
                        selectedTab = null,
                        onSelectTab = {},
                        showUploadHit = false,
                        onUploadHit = {},
                        toastHostState = state,
                    ) {
                        AccessScreen(AccessUiState(), onAction = {})
                    }
                }
            }
        }
        compose.waitForIdle()

        val button = compose.onNodeWithText("CREAR CUENTA").fetchSemanticsNode().boundsInRoot
        // El Toast que se ve: la caja con el anuncio que pone `SnackbarHost`.
        val toast = compose.onNode(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite), true)
            .fetchSemanticsNode().boundsInRoot
        val density = compose.activity.resources.displayMetrics.density
        assertEquals(button.top - 10 * density, toast.bottom, 1f)

        // Un punto del fondo del Toast, a 8 de su borde derecho (sin texto ni acción ahí).
        val root = compose.activity.findViewById<View>(android.R.id.content)
        val bitmap = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888).also { root.draw(Canvas(it)) }
        val pixel = bitmap.getPixel((toast.right - 8 * density).toInt(), toast.center.y.toInt())
        assertEquals("%08X".format(DarkHbColors.bgInverse.toArgb()), "%08X".format(pixel))
    }
}
