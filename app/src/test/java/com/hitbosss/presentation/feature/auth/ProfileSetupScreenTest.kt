package com.hitbosss.presentation.feature.auth

import androidx.activity.ComponentActivity
import androidx.activity.ComponentDialog
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.click
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hitbosss.domain.model.BodyWeight
import com.hitbosss.domain.model.Gender
import com.hitbosss.domain.model.Height
import com.hitbosss.domain.model.HeightUnit
import com.hitbosss.domain.model.WeightUnit
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.feature.settings.CountryData
import com.hitbosss.presentation.designsystem.theme.HbWindow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog
import java.time.LocalDate
import java.util.Locale

/**
 * Lo que hace cada toque en la ficha (LOG-06.1–06.12 y la hoja LOG-07.3 encima): escribir el nombre, «Continuar» solo con
 * el dato del paso (B45) y «Hecho» del teclado, el foco en el nombre al cerrar la bienvenida, la flecha y atrás del sistema,
 * el error del nombre para TalkBack, los botones de la hoja de términos y, en los pasos: las filas de la foto y «Ahora
 * no», el buscador y la rueda de países, las tarjetas de género, la fecha, la rueda numérica (con el dedo y con TalkBack)
 * y su selector de unidad; guardada, «¡Ficha completa!» (LOG-06.13) con «Aceptar» y atrás.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
class ProfileSetupScreenTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val actions = mutableListOf<ProfileSetupAction>()

    private var state by mutableStateOf(ProfileSetupUiState())
    private var shown = false

    /** La pantalla con [newState] (la primera vez la monta; después cambia su estado). */
    private fun show(newState: ProfileSetupUiState) {
        state = newState
        if (!shown) {
            shown = true
            compose.setContent { HbTheme { HbWindow { ProfileSetupScreen(state, onAction = { actions += it }) } } }
        }
        compose.waitForIdle()
    }

    @Test
    fun `escribir manda cada cambio del nombre tal cual`() {
        show(ProfileSetupUiState())

        compose.onNodeWithTag(ProfileSetupTags.USERNAME).performTextInput("Marcos_82")

        assertEquals(ProfileSetupAction.UsernameChanged("Marcos_82"), actions.last())
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `un caracter rechazado no mueve el cursor`() {
        show(ProfileSetupUiState(username = "marcos"))
        val field = compose.onNodeWithTag(ProfileSetupTags.USERNAME)
        field.performTextInputSelection(TextRange(3))
        actions.clear()

        field.performTextInput(" ")

        assertTrue(actions.isEmpty())
        field.assert(SemanticsMatcher.expectValue(SemanticsProperties.TextSelectionRange, TextRange(3)))
    }

    @Test
    fun `continuar solo con el nombre libre`() {
        listOf(
            UsernameStatus.Editing, UsernameStatus.Checking, UsernameStatus.Invalid,
            UsernameStatus.Taken, UsernameStatus.Failed,
        ).forEach { status ->
            show(ProfileSetupUiState(username = "marcos_82", status = status))
            compose.onNodeWithTag(ProfileSetupTags.CONTINUE).assertIsNotEnabled()
        }

        show(ProfileSetupUiState(username = "marcos_82", status = UsernameStatus.Available))
        compose.onNodeWithTag(ProfileSetupTags.CONTINUE).assertIsEnabled().performClick()

        assertEquals(ProfileSetupAction.Continue, actions.last())
    }

    @Test
    fun `hecho en el teclado con el nombre libre continua`() {
        show(ProfileSetupUiState(username = "marcos_82", status = UsernameStatus.Available))

        compose.onNodeWithTag(ProfileSetupTags.USERNAME).performImeAction()

        assertEquals(ProfileSetupAction.Continue, actions.last())
    }

    @Test
    fun `hecho en el teclado sin el nombre libre no continua`() {
        show(ProfileSetupUiState(username = "marcos_82", status = UsernameStatus.Taken))

        compose.onNodeWithTag(ProfileSetupTags.USERNAME).performImeAction()

        assertFalse(actions.contains(ProfileSetupAction.Continue))
    }

    /** LOG-06.1: «Completar mi ficha» cierra el modal y deja 06.2 con el foco en el nombre. */
    @Test
    fun `el boton de la bienvenida la cierra y el foco queda en el nombre`() {
        compose.setContent {
            HbTheme {
                HbWindow {
                    var state by remember { mutableStateOf(ProfileSetupUiState(welcome = true)) }
                    ProfileSetupScreen(state, onAction = { action ->
                        actions += action
                        if (action == ProfileSetupAction.WelcomeContinue) state = state.copy(welcome = false)
                    })
                }
            }
        }
        compose.waitForIdle()

        compose.onNodeWithText("COMPLETAR MI FICHA").performClick()
        compose.waitForIdle()

        assertTrue(actions.contains(ProfileSetupAction.WelcomeContinue))
        compose.onNodeWithTag(ProfileSetupTags.USERNAME).assertIsFocused()
    }

    @Test
    fun `la flecha y atras del sistema piden salir`() {
        show(ProfileSetupUiState())

        compose.onNodeWithContentDescription("Volver").performClick()
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }

        assertEquals(listOf(ProfileSetupAction.Back, ProfileSetupAction.Back), actions)
    }

    @Test
    fun `el nombre cogido o con formato no valido se anuncia como error`() {
        show(ProfileSetupUiState(username = "marcos_82", status = UsernameStatus.Taken))
        compose.onNodeWithTag(ProfileSetupTags.USERNAME)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Error, "Ese nombre de usuario ya existe"))

        show(ProfileSetupUiState(username = "ma", status = UsernameStatus.Invalid))
        compose.onNodeWithTag(ProfileSetupTags.USERNAME).assert(
            SemanticsMatcher.expectValue(
                SemanticsProperties.Error,
                "Usa de 3 a 16 letras o números. Puedes poner . o _ en medio, sin repetirlos.",
            ),
        )

        show(ProfileSetupUiState(username = "marcos_82", status = UsernameStatus.Available))
        compose.onNodeWithTag(ProfileSetupTags.USERNAME).assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Error))
        compose.onNodeWithText("Nombre disponible").assert(
            SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion),
        )
    }

    /** LOG-07.3 sobre el nombre: sus casillas, «Continuar» y «Cerrar» van al ViewModel. */
    @Test
    fun `la hoja de terminos manda sus casillas, continuar y cerrar`() {
        show(ProfileSetupUiState(termsSheet = true, consent = TermsConsent(privacy = true, terms = true)))

        // La casilla (no el enlace de su etiqueta).
        compose.onNodeWithTag(ConsentTags.PRIVACY).performTouchInput { click(centerLeft + Offset(12.dp.toPx(), 0f)) }
        compose.waitForIdle()
        compose.onNodeWithText("CERRAR").performClick()
        compose.waitForIdle()

        assertTrue(actions.contains(ProfileSetupAction.PrivacyChanged(false)))
        assertTrue(actions.contains(ProfileSetupAction.TermsClose))
    }

    // LOG-06.5 Foto

    @Test
    fun `las filas de la foto piden la camara y la galeria, y ahora no salta el paso`() {
        show(STEP.copy(step = ProfileSetupStep.Photo))

        compose.onNodeWithText("HACER UNA FOTO").performClick()
        compose.onNodeWithText("ELEGIR DE LA GALERÍA").performClick()
        compose.onNodeWithTag(ProfileSetupTags.SKIP_PHOTO).performClick()

        assertEquals(
            listOf(ProfileSetupAction.TakePhoto, ProfileSetupAction.ChoosePhoto, ProfileSetupAction.SkipPhoto),
            actions,
        )
    }

    @Test
    fun `con la foto ya puesta sale continuar en vez de ahora no`() {
        show(STEP.copy(step = ProfileSetupStep.Photo, photo = "/cache/profile_setup/photo-1.jpg"))

        compose.onNodeWithTag(ProfileSetupTags.SKIP_PHOTO).assertDoesNotExist()
        compose.onNodeWithTag(ProfileSetupTags.CONTINUE).assertIsEnabled().performClick()

        assertEquals(ProfileSetupAction.Continue, actions.last())
    }

    // LOG-06.6–06.8 País

    @Test
    fun `escribir en el buscador filtra y tocar un pais lo elige desde el buscador`() {
        show(COUNTRY)
        compose.onNodeWithTag(ProfileSetupTags.COUNTRY_SEARCH).performTextInput("Fra")
        assertEquals(ProfileSetupAction.CountryQueryChanged("Fra"), actions.last())

        show(COUNTRY.copy(countryQuery = "Fra", countryResults = CountryData.search(COUNTRY.countries, "Fra")))
        compose.onNodeWithText("¿A QUIÉN REPRESENTAS?").assertDoesNotExist()
        compose.onNodeWithTag(ProfileSetupTags.CONTINUE).assertDoesNotExist()
        compose.onNodeWithText("FRANCIA").performClick()

        assertEquals(ProfileSetupAction.CountrySelected("FR", fromSearch = true), actions.last())
    }

    @Test
    fun `tocar la vecina de la rueda la centra y la elige, y TalkBack la lee como un control ajustable`() {
        show(COUNTRY)
        val wheel = compose.onNodeWithTag(ProfileSetupTags.COUNTRY_WHEEL)
        wheel.assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "España"))
        wheel.assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo))

        // La fila de debajo de la central: 50 dp por debajo del centro.
        wheel.performTouchInput { click(center + Offset(0f, 50.dp.toPx())) }
        compose.waitForIdle()

        val next = COUNTRY.countries[COUNTRY.countries.indexOfFirst { it.code == "ES" } + 1].code
        assertEquals(ProfileSetupAction.CountrySelected(next, fromSearch = false), actions.last())
    }

    // LOG-06.9 Género

    @Test
    fun `tocar una tarjeta de genero la elige`() {
        show(COUNTRY.copy(step = ProfileSetupStep.Gender, gender = Gender.Male))
        compose.onNodeWithTag(ProfileSetupTags.gender(Gender.Male)).assertIsSelected()
        compose.onNodeWithTag(ProfileSetupTags.gender(Gender.Female)).assertIsNotSelected().performClick()

        assertEquals(ProfileSetupAction.GenderSelected(Gender.Female), actions.last())
        compose.onNodeWithTag(ProfileSetupTags.CONTINUE).assertDoesNotExist()
    }

    // LOG-06.10 Fecha

    @Test
    fun `sin fecha continuar no se puede pulsar y tocar la fecha abre el selector`() {
        show(STEP.copy(step = ProfileSetupStep.BirthDate))
        compose.onNodeWithTag(ProfileSetupTags.CONTINUE).assertIsNotEnabled()

        compose.onNodeWithTag(ProfileSetupTags.BIRTH_DATE).performClick()

        assertEquals(ProfileSetupAction.OpenDatePicker, actions.last())
    }

    @Test
    fun `aceptar en el selector manda el dia elegido`() {
        show(STEP.copy(step = ProfileSetupStep.BirthDate, birthDate = LocalDate.of(1995, 12, 22), datePicker = true))

        compose.onNodeWithText("ACEPTAR").performClick()

        assertEquals(ProfileSetupAction.BirthDateSelected(LocalDate.of(1995, 12, 22)), actions.last())
    }

    // LOG-06.11 / 06.12 Altura y peso

    @Test
    fun `la rueda de la altura se mueve con el dedo y con TalkBack, y FT cambia de unidad`() {
        show(STEP.copy(step = ProfileSetupStep.Height, height = Height(183, HeightUnit.Cm)))
        val wheel = compose.onNodeWithTag(ProfileSetupTags.MEASURE_WHEEL)
        wheel.assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "183 centímetros"))

        // La fila de encima de la central: 52 dp por encima del centro.
        wheel.performTouchInput { click(center - Offset(0f, 52.dp.toPx())) }
        compose.waitForIdle()
        assertEquals(ProfileSetupAction.HeightChanged(182), actions.last())

        wheel.performSemanticsAction(SemanticsActions.SetProgress) { it(190f - 130f) }
        compose.waitForIdle()
        assertEquals(ProfileSetupAction.HeightChanged(190), actions.last())

        compose.onNodeWithTag(ProfileSetupTags.unit("FT")).assertIsNotSelected().performClick()
        assertEquals(ProfileSetupAction.HeightUnitChanged(HeightUnit.Ft), actions.last())
        compose.onNodeWithTag(ProfileSetupTags.unit("CM")).assertIsSelected()
    }

    @Test
    fun `en el peso LB cambia de unidad y continuar guarda`() {
        show(STEP.copy(step = ProfileSetupStep.Weight, height = Height(183, HeightUnit.Cm), weight = BodyWeight(75, WeightUnit.Kg)))

        compose.onNodeWithTag(ProfileSetupTags.unit("LB")).performClick()
        compose.onNodeWithTag(ProfileSetupTags.CONTINUE).performClick()

        assertEquals(
            listOf(ProfileSetupAction.WeightUnitChanged(WeightUnit.Lbs), ProfileSetupAction.Continue),
            actions,
        )
    }

    /** Con el alta hecha (falta el PATCH de la foto), el peso ya está guardado: ni la rueda ni la unidad responden. */
    @Test
    fun `con el alta hecha la rueda y la unidad del peso no responden y continuar si`() {
        show(
            STEP.copy(
                step = ProfileSetupStep.Weight,
                height = Height(183, HeightUnit.Cm),
                weight = BodyWeight(75, WeightUnit.Kg),
                created = true,
            ),
        )
        val wheel = compose.onNodeWithTag(ProfileSetupTags.MEASURE_WHEEL)
        wheel.assertIsNotEnabled()

        wheel.performTouchInput { click(center - Offset(0f, 52.dp.toPx())) }
        compose.waitForIdle()
        compose.onNodeWithTag(ProfileSetupTags.unit("LB")).assertIsNotEnabled().performClick()
        compose.onNodeWithTag(ProfileSetupTags.CONTINUE).performClick()

        assertEquals(listOf(ProfileSetupAction.Continue), actions)
        wheel.assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "75 kilos"))
    }

    @Test
    fun `la flecha de un paso vuelve al anterior`() {
        show(STEP.copy(step = ProfileSetupStep.Height, height = Height(183, HeightUnit.Cm)))

        compose.onNodeWithContentDescription("Volver").performClick()

        assertEquals(ProfileSetupAction.Back, actions.last())
    }

    /** LOG-06.13: guardada, «¡Ficha completa!» con un solo botón encima del peso; «Aceptar» entra en la app. */
    @Test
    fun `con la ficha guardada sale ficha completa y aceptar entra en la app`() {
        val weight = STEP.copy(step = ProfileSetupStep.Weight, height = Height(183, HeightUnit.Cm), weight = BodyWeight(75, WeightUnit.Kg))
        show(weight)
        compose.onNodeWithText("¡FICHA COMPLETA!").assertDoesNotExist()

        show(weight.copy(created = true, completed = true))

        compose.onNodeWithText("¡FICHA COMPLETA!").assertExists()
        compose.onNodeWithText("Ya puedes competir. Sube tu primer Hit y entra en el ranking.").assertExists()
        compose.onNodeWithText("CANCELAR").assertDoesNotExist()
        compose.onNodeWithText("ACEPTAR").performClick()

        assertEquals(listOf(ProfileSetupAction.EnterApp), actions)
    }

    /** Atrás del sistema con «¡Ficha completa!» abierta también entra (el diálogo lo atiende, no la pantalla). */
    @Test
    fun `atras con ficha completa entra en la app`() {
        show(
            STEP.copy(
                step = ProfileSetupStep.Weight,
                height = Height(183, HeightUnit.Cm),
                weight = BodyWeight(75, WeightUnit.Kg),
                created = true,
                completed = true,
            ),
        )

        compose.runOnUiThread { (ShadowDialog.getLatestDialog() as ComponentDialog).onBackPressedDispatcher.onBackPressed() }

        assertEquals(listOf(ProfileSetupAction.EnterApp), actions)
    }

    private companion object {
        /** El nombre ya libre, en un paso cualquiera. */
        val STEP = ProfileSetupUiState(username = "marcos_82", status = UsernameStatus.Available, today = LocalDate.of(2026, 11, 18))
        val COUNTRY = STEP.copy(
            step = ProfileSetupStep.Country,
            countries = CountryData.countries(Locale.forLanguageTag("es")),
            countryCode = "ES",
        )
    }
}
