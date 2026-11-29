package com.hitbosss.presentation.navigation

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.ComposeNavigator
import androidx.navigation.compose.DialogNavigator
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import androidx.navigation.testing.TestNavHostController
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hitbosss.presentation.designsystem.components.HbToastType
import com.hitbosss.presentation.designsystem.components.LocalHbToastHostState
import com.hitbosss.presentation.designsystem.components.showHbToast
import com.hitbosss.presentation.designsystem.theme.HbTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * El shell ([AppShell]: barra, FAB, Toast y transiciones) con `TestNavHostController` y las rutas reales de las
 * pestañas; en vez de las pantallas de la 3.x (piden Hilt), una por pestaña con un contador que se guarda
 * (`rememberSaveable`), para ver que cambiar de pestaña conserva el estado de cada una, y la ficha apilada
 * (`Routes.UserProfile`) con la barra de la pestaña de origen.
 */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
class AppShellTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private lateinit var nav: TestNavHostController
    private var uploadRequests = 0

    private fun showShell() {
        compose.setContent {
            val context = LocalContext.current
            nav = remember {
                TestNavHostController(context).apply {
                    navigatorProvider.addNavigator(ComposeNavigator())
                    navigatorProvider.addNavigator(DialogNavigator())
                }
            }
            HbTheme {
                AppShell(navController = nav, startDestination = Routes.Launch, onUploadHit = { uploadRequests++ }) {
                    composable<Routes.Launch> {
                        // Lo que hace Launch con sesión.
                        LaunchedEffect(Unit) { nav.navigate(Routes.RankingTab) { popUpTo<Routes.Launch> { inclusive = true } } }
                    }
                    navigation<Routes.RankingTab>(startDestination = Routes.RankingHome) {
                        composable<Routes.RankingHome> {
                            Counter("ranking") {
                                Button(onClick = { nav.navigate(Routes.Settings) }) { Text("ajustes") }
                                Button(onClick = { nav.navigate(Routes.UserProfile("u1", origin = "Ranking")) }) { Text("ficha") }
                                Button(onClick = { nav.navigate(Routes.UserProfile(username = "u1", fromLink = true)) }) {
                                    Text("enlace")
                                }
                            }
                        }
                    }
                    navigation<Routes.ProgressTab>(startDestination = Routes.ProgressHome) {
                        composable<Routes.ProgressHome> { Counter("progreso") }
                    }
                    navigation<Routes.ProfileTab>(startDestination = Routes.ProfileHome) {
                        composable<Routes.ProfileHome> { Counter("perfil") }
                    }
                    composable<Routes.UserProfile> { entry ->
                        Column {
                            Text("pantalla ficha")
                            Button(onClick = { entry.savedStateHandle[HIDE_TAB_BAR] = true }) { Text("sin barra") }
                            Button(onClick = { entry.savedStateHandle[HIDE_TAB_BAR] = false }) { Text("con barra") }
                        }
                    }
                    composable<Routes.Settings> {
                        val toasts = LocalHbToastHostState.current
                        Column {
                            Text("pantalla ajustes")
                            Button(onClick = {}) { Text("nada") }
                        }
                        LaunchedEffect(Unit) { toasts.showHbToast(HbToastType.Success, "Guardado") }
                    }
                }
            }
        }
        compose.waitForIdle()
    }

    private fun tab(label: String) = compose.onNodeWithText(label, ignoreCase = true)

    /** Atrás del sistema, con la pantalla ya asentada (el `NavHost` activa su atrás en el frame siguiente). */
    private fun back() {
        compose.waitForIdle()
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
    }

    private fun tapPlus(name: String, times: Int) = repeat(times) { compose.onNodeWithText("+1 $name").performClick() }

    @Test
    fun `la barra sale con Ranking seleccionado y el FAB Subir Hit solo en Ranking`() {
        showShell()
        tab("Ranking").assertIsSelected()
        compose.onNodeWithContentDescription("Subir Hit").assertExists()

        tab("Progreso").performClick()
        compose.onNodeWithText("progreso: 0").assertExists()
        tab("Progreso").assertIsSelected()
        compose.onNodeWithContentDescription("Subir Hit").assertDoesNotExist()

        tab("Perfil").performClick()
        compose.onNodeWithText("perfil: 0").assertExists()
        compose.onNodeWithContentDescription("Subir Hit").assertDoesNotExist()

        tab("Ranking").performClick()
        compose.onNodeWithContentDescription("Subir Hit").performClick()
        assertEquals(1, uploadRequests)
    }

    @Test
    fun `al salir del splash la barra y el FAB no salen hasta que acaba el fundido`() {
        compose.mainClock.autoAdvance = false
        showShell()
        // Launch navega en su primer frame; el fundido de la pantalla nueva dura 220 ms.
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeBy(150)

        compose.onNodeWithText("ranking: 0").assertExists()
        compose.onNodeWithContentDescription("Subir Hit").assertDoesNotExist()
        tab("Ranking").assertDoesNotExist()

        compose.mainClock.advanceTimeBy(1000)
        compose.onNodeWithContentDescription("Subir Hit").assertExists()
        tab("Ranking").assertIsSelected()
    }

    @Test
    fun `cambiar de pestaña conserva el estado de cada una`() {
        showShell()
        tapPlus("ranking", 2)
        tab("Progreso").performClick()
        tapPlus("progreso", 3)
        tab("Perfil").performClick()
        tapPlus("perfil", 1)

        tab("Ranking").performClick()
        compose.onNodeWithText("ranking: 2").assertExists()
        tab("Progreso").performClick()
        compose.onNodeWithText("progreso: 3").assertExists()
        tab("Perfil").performClick()
        compose.onNodeWithText("perfil: 1").assertExists()
    }

    @Test
    fun `atras desde Progreso o Perfil vuelve a Ranking con su estado y desde Ranking sale de la app`() {
        showShell()
        tapPlus("ranking", 1)
        tab("Progreso").performClick()
        back()
        compose.onNodeWithText("ranking: 1").assertExists()
        tab("Ranking").assertIsSelected()

        tab("Progreso").performClick()
        tab("Perfil").performClick()
        back()
        compose.onNodeWithText("ranking: 1").assertExists()
        assertTrue(nav.currentDestination!!.hasRoute(Routes.RankingHome::class))

        assertFalse(compose.activity.isFinishing)
        back()
        assertTrue(compose.activity.isFinishing)
    }

    @Test
    fun `tocar la pestaña activa no cambia nada`() {
        showShell()
        tapPlus("ranking", 2)
        val stack = nav.currentBackStack.value.size

        tab("Ranking").performClick()

        compose.onNodeWithText("ranking: 2").assertExists()
        assertEquals(stack, nav.currentBackStack.value.size)
    }

    @Test
    fun `la ficha apilada lleva la barra con su pestaña de origen, sin FAB, y tocarla vuelve a la raiz`() {
        showShell()
        tapPlus("ranking", 2)
        compose.onNodeWithText("ficha").performClick()

        compose.onNodeWithText("pantalla ficha").assertExists()
        tab("Ranking").assertIsSelected()
        compose.onNodeWithContentDescription("Subir Hit").assertDoesNotExist()

        tab("Ranking").performClick()
        compose.onNodeWithText("ranking: 2").assertExists()
        assertTrue(nav.currentDestination!!.hasRoute(Routes.RankingHome::class))
        compose.onNodeWithContentDescription("Subir Hit").assertExists()
    }

    @Test
    fun `la ficha que pide ir sin barra (Enlace no disponible) la quita y al volver a pedirla sale`() {
        showShell()
        compose.onNodeWithText("ficha").performClick()
        tab("Ranking").assertIsSelected()

        compose.onNodeWithText("sin barra").performClick()
        compose.waitForIdle()
        tab("Progreso").assertDoesNotExist()
        compose.onNodeWithContentDescription("Subir Hit").assertDoesNotExist()

        compose.onNodeWithText("con barra").performClick()
        compose.waitForIdle()
        tab("Ranking").assertIsSelected()

        // Lo pide esa entrada: al volver a la raíz, la barra sigue.
        compose.onNodeWithText("sin barra").performClick()
        back()
        tab("Ranking").assertIsSelected()
        compose.onNodeWithContentDescription("Subir Hit").assertExists()
    }

    @Test
    fun `la ficha abierta por un enlace empieza sin barra hasta que la pide`() {
        showShell()
        compose.onNodeWithText("enlace").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("pantalla ficha").assertExists()
        tab("Ranking").assertDoesNotExist()

        compose.onNodeWithText("con barra").performClick()
        compose.waitForIdle()
        tab("Ranking").assertIsSelected()
    }

    @Test
    fun `una pantalla a pantalla completa va sin barra ni FAB y sus Toast salen en el host global`() {
        showShell()
        compose.onNodeWithText("ajustes").performClick()

        compose.onNodeWithText("pantalla ajustes").assertExists()
        tab("Progreso").assertDoesNotExist()
        compose.onNodeWithContentDescription("Subir Hit").assertDoesNotExist()
        compose.onNodeWithText("Guardado").assertExists()

        back()
        tab("Ranking").assertIsSelected()
        compose.onNodeWithContentDescription("Subir Hit").assertExists()
    }
}

/** Contenido de prueba de una pestaña: un contador que sobrevive al cambio de pestaña si se guarda su estado. */
@Composable
private fun Counter(name: String, extra: @Composable () -> Unit = {}) {
    var count by rememberSaveable { mutableIntStateOf(0) }
    Column {
        Text("$name: $count")
        Button(onClick = { count++ }) { Text("+1 $name") }
        extra()
    }
}

