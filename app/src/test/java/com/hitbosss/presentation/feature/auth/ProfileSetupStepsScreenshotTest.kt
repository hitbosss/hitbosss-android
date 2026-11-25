package com.hitbosss.presentation.feature.auth

import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.requestFocus
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import coil.Coil
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import com.hitbosss.domain.model.BodyWeight
import com.hitbosss.domain.model.Gender
import com.hitbosss.domain.model.Height
import com.hitbosss.domain.model.HeightUnit
import com.hitbosss.domain.model.WeightUnit
import com.hitbosss.presentation.designsystem.HbFontScale
import com.hitbosss.presentation.designsystem.HbTestImages
import com.hitbosss.presentation.designsystem.hbTestImageLoader
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.HbWindow
import com.hitbosss.presentation.feature.settings.CountryData
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate
import java.util.Locale

/**
 * Pasos de la ficha (Login/Flujo 06, y264): foto (LOG-06.5, x2560), país preseleccionado (06.6, x3070), buscador (06.7,
 * x3580), país elegido con la tarjeta compacta (06.8, x4090), género (06.9, x4600), fecha (06.10, x5110), altura (06.11,
 * x5620) y peso (06.12, x6130), con los datos del Figma (marcos_82, Francia, hombre, 22/12/1995, 183 cm, 75 kg) y una
 * foto sintética (la del Figma es de una persona). Y sin dibujo: la foto ya puesta (vuelta atrás), el buscador sin
 * resultados, la fecha sin elegir, la altura en pies, el peso en libras guardando y el selector de fecha del sistema.
 * «¡Ficha completa!» (06.13, x6640) encima del peso, también con la letra al 200 %. 390 × 844 con los insets del Figma
 * Android, en claro y en oscuro.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ProfileSetupStepsScreenshotTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Before
    fun setUpCoil() = Coil.setImageLoader(hbTestImageLoader(ApplicationProvider.getApplicationContext()))

    @After
    fun resetCoil() = Coil.reset()

    /** [screen]: la pantalla entera, para el selector de fecha (vive en otra ventana). [prepare] antes de capturar. */
    @OptIn(ExperimentalRoborazziApi::class)
    private fun capture(screen: Boolean = false, prepare: () -> Unit = {}, content: @Composable () -> Unit) {
        compose.runOnUiThread { WindowCompat.setDecorFitsSystemWindows(compose.activity.window, false) }
        compose.setContent { HbTheme { HbWindow { content() } } }
        compose.runOnUiThread {
            val decor = compose.activity.window.decorView
            val density = decor.resources.displayMetrics.density
            val insets = WindowInsetsCompat.Builder()
                .setInsets(WindowInsetsCompat.Type.statusBars(), Insets.of(0, (40 * density).toInt(), 0, 0))
                .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, 0, (16 * density).toInt()))
                .build()
            ViewCompat.dispatchApplyWindowInsets(decor, insets)
        }
        compose.waitForIdle()
        prepare()
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false
        if (screen) captureScreenRoboImage() else compose.onRoot().captureRoboImage()
    }

    private fun setup(state: ProfileSetupUiState, screen: Boolean = false, prepare: () -> Unit = {}) =
        capture(screen, prepare) { ProfileSetupScreen(state, onAction = {}) }

    // LOG-06.5 Foto

    @Test @Config(qualifiers = LIGHT)
    fun photoLight() = setup(PHOTO)

    @Test @Config(qualifiers = DARK)
    fun photoDark() = setup(PHOTO)

    // Letra del sistema al 130 % (F9.2): nada cortado.

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi", fontScale = 1.3f)
    fun photo130() = setup(PHOTO)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi", fontScale = 1.3f)
    fun weight130() = setup(WEIGHT)

    /** Sin dibujo: de vuelta en la foto con la foto ya puesta, «Continuar» en vez de «Ahora no». */
    @Test @Config(qualifiers = LIGHT)
    fun photoChosenLight() = setup(PHOTO.copy(photo = HbTestImages.PHOTO))

    @Test @Config(qualifiers = DARK)
    fun photoChosenDark() = setup(PHOTO.copy(photo = HbTestImages.PHOTO))

    // LOG-06.6 / 06.7 / 06.8 País

    @Test @Config(qualifiers = LIGHT)
    fun countryLight() = setup(COUNTRY)

    @Test @Config(qualifiers = DARK)
    fun countryDark() = setup(COUNTRY)

    @Test @Config(qualifiers = LIGHT)
    fun countrySearchLight() = setup(COUNTRY_SEARCH, prepare = ::focusSearch)

    @Test @Config(qualifiers = DARK)
    fun countrySearchDark() = setup(COUNTRY_SEARCH, prepare = ::focusSearch)

    @Test @Config(qualifiers = LIGHT)
    fun countryChosenLight() = setup(COUNTRY_CHOSEN)

    @Test @Config(qualifiers = DARK)
    fun countryChosenDark() = setup(COUNTRY_CHOSEN)

    /** Sin dibujo: el buscador sin resultados (Empty State Sin resultados, B6). */
    @Test @Config(qualifiers = LIGHT)
    fun countryNoResultsLight() = setup(COUNTRY.search("Narnia"), prepare = ::focusSearch)

    @Test @Config(qualifiers = DARK)
    fun countryNoResultsDark() = setup(COUNTRY.search("Narnia"), prepare = ::focusSearch)

    // LOG-06.9 Género

    @Test @Config(qualifiers = LIGHT)
    fun genderLight() = setup(GENDER)

    @Test @Config(qualifiers = DARK)
    fun genderDark() = setup(GENDER)

    /** Sin dibujo: al llegar, sin género elegido (el «—» del paso en rojo). */
    @Test @Config(qualifiers = LIGHT)
    fun genderEmptyLight() = setup(GENDER.copy(gender = null))

    // LOG-06.10 Fecha

    @Test @Config(qualifiers = LIGHT)
    fun birthLight() = setup(BIRTH)

    @Test @Config(qualifiers = DARK)
    fun birthDark() = setup(BIRTH)

    /** Sin dibujo: al llegar, sin fecha («Continuar» deshabilitado). */
    @Test @Config(qualifiers = LIGHT)
    fun birthEmptyLight() = setup(BIRTH.copy(birthDate = null))

    @Test @Config(qualifiers = DARK)
    fun birthEmptyDark() = setup(BIRTH.copy(birthDate = null))

    /** El selector de fecha del sistema (Material 3 con los tokens), abierto en la fecha elegida. */
    @Test @Config(qualifiers = LIGHT)
    fun birthPickerLight() = setup(BIRTH.copy(datePicker = true), screen = true)

    @Test @Config(qualifiers = DARK)
    fun birthPickerDark() = setup(BIRTH.copy(datePicker = true), screen = true)

    // LOG-06.11 / 06.12 Altura y peso

    @Test @Config(qualifiers = LIGHT)
    fun heightLight() = setup(HEIGHT)

    @Test @Config(qualifiers = DARK)
    fun heightDark() = setup(HEIGHT)

    /** Sin dibujo: la altura en pies y pulgadas (5'11"). */
    @Test @Config(qualifiers = LIGHT)
    fun heightFeetLight() = setup(HEIGHT.copy(height = Height(71, HeightUnit.Ft)))

    @Test @Config(qualifiers = LIGHT)
    fun weightLight() = setup(WEIGHT)

    @Test @Config(qualifiers = DARK)
    fun weightDark() = setup(WEIGHT)

    /** Sin dibujo: en libras y guardando («Continuar» girando). */
    @Test @Config(qualifiers = LIGHT)
    fun weightPoundsSavingLight() = setup(WEIGHT.copy(weight = BodyWeight(165, WeightUnit.Lbs), saving = true))

    @Test @Config(qualifiers = LIGHT)
    fun weightLargeFont() = capture { HbFontScale(2f) { ProfileSetupScreen(WEIGHT, onAction = {}) } }

    // LOG-06.13 «¡Ficha completa!» (el diálogo vive en otra ventana: la pantalla entera)

    @Test @Config(qualifiers = LIGHT)
    fun completeLight() = setup(COMPLETE, screen = true)

    @Test @Config(qualifiers = DARK)
    fun completeDark() = setup(COMPLETE, screen = true)

    /** Sin dibujo: la letra al 200 % (el mensaje se desplaza; el botón se queda). */
    @Test @Config(qualifiers = LIGHT, fontScale = 2f)
    fun completeLargeFont() = setup(COMPLETE, screen = true)

    private fun focusSearch() {
        compose.onNodeWithTag(ProfileSetupTags.COUNTRY_SEARCH).requestFocus()
    }

    private companion object {
        const val LIGHT = "es-rES-w390dp-h844dp-xxhdpi"
        const val DARK = "es-rES-w390dp-h844dp-night-xxhdpi"

        val TODAY: LocalDate = LocalDate.of(2026, 11, 18)
        val COUNTRIES = CountryData.countries(Locale.forLanguageTag("es"))

        /** 06.5: el nombre del Figma, libre, sin foto. */
        val PHOTO = ProfileSetupUiState(
            username = "marcos_82",
            status = UsernameStatus.Available,
            step = ProfileSetupStep.Photo,
            today = TODAY,
        )

        /** 06.6: con foto (el dibujo la pinta) y España preseleccionada. */
        val COUNTRY = PHOTO.copy(
            step = ProfileSetupStep.Country,
            photo = HbTestImages.PHOTO,
            countries = COUNTRIES,
            countryCode = "ES",
        )

        /** 06.7: «Fra» en el buscador (la tarjeta ya enseña Francia, como el dibujo). */
        val COUNTRY_SEARCH = COUNTRY.copy(countryCode = "FR").search("Fra")

        /** 06.8: Francia elegida en el buscador: tarjeta compacta. */
        val COUNTRY_CHOSEN = COUNTRY.copy(countryCode = "FR", countryChosen = true)

        val GENDER = COUNTRY.copy(step = ProfileSetupStep.Gender, countryCode = "FR", gender = Gender.Male)
        val BIRTH = GENDER.copy(step = ProfileSetupStep.BirthDate, birthDate = LocalDate.of(1995, 12, 22))
        val HEIGHT = BIRTH.copy(step = ProfileSetupStep.Height, height = Height(183, HeightUnit.Cm))
        val WEIGHT = HEIGHT.copy(step = ProfileSetupStep.Weight, weight = BodyWeight(75, WeightUnit.Kg))

        /** 06.13: guardada, con la tarjeta llena (Peso en rojo) bajo el diálogo. */
        val COMPLETE = WEIGHT.copy(created = true, completed = true)

        fun ProfileSetupUiState.search(query: String) =
            copy(countryQuery = query, countryResults = CountryData.search(countries, query))
    }
}
