package com.hitbosss.presentation.navigation

import androidx.activity.ComponentActivity
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.lifecycle.Lifecycle
import androidx.navigation.NavGraph
import androidx.navigation.compose.ComposeNavigator
import androidx.navigation.compose.DialogNavigator
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import androidx.navigation.testing.TestNavHostController
import androidx.navigation.toRoute
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hitbosss.core.deeplink.AppLink
import com.hitbosss.core.deeplink.DeepLinkBus
import com.hitbosss.presentation.designsystem.components.HbMainTab
import com.hitbosss.presentation.designsystem.theme.HbTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * Enlaces en el shell (F2.4): [AppLinksEffect] + [AppLinksViewModel] sobre [AppShell] con las rutas reales y pantallas
 * de prueba. En frío, el enlace se abre cuando el splash ya no se ve (no en mitad de su fundido); sin sesión, después de
 * entrar (API·P3); si se sale de la sesión antes, se descarta; con la app abierta, al momento; con la actividad parada,
 * al volver.
 */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
class AppLinksEffectTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val bus = DeepLinkBus()
    private lateinit var nav: TestNavHostController

    /** Lo que [AppLinksEffect] ha mandado al modal «Hit publicado» del shell. */
    private val publishedOpened = mutableListOf<AppLink.PublishedHit>()

    /** El shell arrancando en el splash, que va a [launchTarget] en su primer frame. */
    private fun showShell(launchTarget: Any = Routes.RankingTab) {
        val links = AppLinksViewModel(bus)
        compose.setContent {
            val context = LocalContext.current
            nav = remember {
                TestNavHostController(context).apply {
                    navigatorProvider.addNavigator(ComposeNavigator())
                    navigatorProvider.addNavigator(DialogNavigator())
                }
            }
            HbTheme {
                AppLinksEffect(nav, links, onPublishedHit = { publishedOpened += it })
                AppShell(navController = nav, startDestination = Routes.Launch, onUploadHit = {}) {
                    composable<Routes.Launch> {
                        Text("splash")
                        LaunchedEffect(Unit) { nav.navigate(launchTarget) { popUpTo<Routes.Launch> { inclusive = true } } }
                    }
                    composable<Routes.Access> { Text("acceso") }
                    composable<Routes.SignIn> { Text("entrar") }
                    composable<Routes.NewPassword> { Text("nueva contraseña") }
                    composable<Routes.CompleteProfile> { Text("ficha") }
                    composable<Routes.ForceUpdate> { Text("actualizar") }
                    navigation<Routes.RankingTab>(startDestination = Routes.RankingHome) {
                        composable<Routes.RankingHome> { Text("ranking") }
                    }
                    navigation<Routes.ProgressTab>(startDestination = Routes.ProgressHome) {
                        composable<Routes.ProgressHome> { Text("progreso") }
                    }
                    navigation<Routes.ProfileTab>(startDestination = Routes.ProfileHome) {
                        composable<Routes.ProfileHome> { Text("perfil") }
                    }
                    composable<Routes.Settings> { Text("ajustes") }
                    composable<Routes.PendingHits> { Text("pendientes") }
                    composable<Routes.UserProfile> { entry -> Text("perfil de ${entry.toRoute<Routes.UserProfile>().userId}") }
                }
            }
        }
    }

    /** Las pantallas de la pila, sin los grafos anidados. */
    private fun screens(): List<String?> = nav.currentBackStack.value.map { it.destination }.filterNot { it is NavGraph }
        .map { it.route?.substringAfterLast('.')?.substringBefore('/')?.substringBefore('?') }

    private fun onUi(block: () -> Unit) {
        compose.runOnUiThread(block)
        compose.waitForIdle()
    }

    /** Lo que hace iniciar sesión: entra en las pestañas y el acceso sale de la pila. */
    private fun signIn() = onUi { nav.navigate(Routes.RankingTab) { popUpTo<Routes.Access> { inclusive = true } } }

    @Test
    fun `en frio el enlace se abre cuando acaba el fundido del splash, no durante`() {
        bus.post(AppLink.PendingHits)
        compose.mainClock.autoAdvance = false
        showShell()
        // Launch navega en su primer frame; el fundido de la pantalla nueva sobre el splash dura 220 ms.
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeBy(150)

        compose.onNodeWithText("splash").assertExists()
        assertEquals(listOf("RankingHome"), screens())
        assertEquals(AppLink.PendingHits, bus.pending.value)

        compose.mainClock.advanceTimeBy(1000)

        assertEquals(listOf("RankingHome", "PendingHits"), screens())
        assertNull(bus.pending.value)
    }

    @Test
    fun `sin sesion el enlace espera en Acceso y se abre al entrar`() {
        bus.post(AppLink.LegacyProfile("u1"))
        showShell(launchTarget = Routes.Access())
        compose.waitForIdle()
        onUi { nav.navigate(Routes.SignIn()) }

        assertEquals(listOf("Access", "SignIn"), screens())
        assertEquals(AppLink.LegacyProfile("u1"), bus.pending.value)

        signIn()

        assertEquals(listOf("RankingHome", "UserProfile"), screens())
        compose.onNodeWithText("perfil de u1").assertExists()
        assertNull(bus.pending.value)
    }

    @Test
    fun `en la ficha de competicion espera y se abre al terminarla`() {
        showShell(launchTarget = Routes.CompleteProfile)
        compose.waitForIdle()
        onUi { bus.post(AppLink.PendingHits) }

        assertEquals(listOf("CompleteProfile"), screens())

        onUi { nav.navigate(Routes.RankingTab) { popUpTo<Routes.CompleteProfile> { inclusive = true } } }

        assertEquals(listOf("RankingHome", "PendingHits"), screens())
    }

    @Test
    fun `si se sale de la sesion antes de abrirlo, se descarta`() {
        showShell(launchTarget = Routes.CompleteProfile)
        compose.waitForIdle()
        onUi { bus.post(AppLink.PendingHits) }

        // Cancelar la ficha (o cerrar sesión, o sesión caducada): vuelta a Acceso.
        onUi { nav.leaveMainTo(Routes.Access()) }
        assertNull(bus.pending.value)

        signIn()
        assertEquals(listOf("RankingHome"), screens())
    }

    @Test
    fun `con la app abierta se abre al momento, tambien fuera de las pestañas`() {
        showShell()
        compose.waitForIdle()
        onUi {
            nav.navigateToTab(HbMainTab.Profile)
            nav.navigate(Routes.Settings)
        }

        onUi { bus.post(AppLink.PendingHits) }

        assertEquals(listOf("RankingHome", "ProfileHome", "Settings", "PendingHits"), screens())
        assertNull(bus.pending.value)
    }

    /** F5.6: «Ver Hit» de la notificación no navega; lo abre el modal del shell. */
    @Test
    fun `Ver Hit de la notificacion de publicado va al modal del shell, sin navegar`() {
        showShell()
        compose.waitForIdle()

        onUi { bus.post(AppLink.PublishedHit(812, "6F1C2B9E")) }

        assertEquals(listOf(AppLink.PublishedHit(812, "6F1C2B9E")), publishedOpened)
        assertEquals(listOf("RankingHome"), screens())
        assertNull(bus.pending.value)
    }

    /** F3.5: el enlace del correo de recuperar contraseña no pide sesión; espera al fundido del splash. */
    @Test
    fun `sin sesion el enlace de recuperar contrasena se abre en Acceso al acabar el fundido del splash`() {
        bus.post(AppLink.ResetPassword("c0d3"))
        compose.mainClock.autoAdvance = false
        showShell(launchTarget = Routes.Access())
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeBy(150)

        assertEquals(listOf("Access"), screens())
        assertEquals(AppLink.ResetPassword("c0d3"), bus.pending.value)

        compose.mainClock.advanceTimeBy(1000)

        assertEquals(listOf("Access", "NewPassword"), screens())
        assertEquals("c0d3", nav.currentBackStackEntry!!.toRoute<Routes.NewPassword>().oobCode)
        assertNull(bus.pending.value)
    }

    @Test
    fun `en la actualizacion obligatoria no se abre`() {
        showShell(launchTarget = Routes.ForceUpdate)
        compose.waitForIdle()

        onUi { bus.post(AppLink.PendingHits) }

        assertEquals(listOf("ForceUpdate"), screens())
    }

    @Test
    fun `con la actividad parada espera a que vuelva a verse`() {
        showShell()
        compose.waitForIdle()
        compose.activityRule.scenario.moveToState(Lifecycle.State.CREATED)

        onUi { bus.post(AppLink.PendingHits) }
        assertEquals(listOf("RankingHome"), screens())
        assertEquals(AppLink.PendingHits, bus.pending.value)

        compose.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        compose.waitForIdle()

        assertEquals(listOf("RankingHome", "PendingHits"), screens())
    }
}
