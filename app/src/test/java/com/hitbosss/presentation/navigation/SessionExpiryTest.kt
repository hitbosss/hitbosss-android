package com.hitbosss.presentation.navigation

import androidx.activity.ComponentActivity
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph
import androidx.navigation.compose.ComposeNavigator
import androidx.navigation.compose.DialogNavigator
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import androidx.navigation.testing.TestNavHostController
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hitbosss.core.SessionEvents
import com.hitbosss.domain.model.AuthUser
import com.hitbosss.domain.repository.AuthRepository
import com.hitbosss.presentation.designsystem.components.HbMainTab
import com.hitbosss.presentation.designsystem.theme.HbTheme
import kotlinx.coroutines.CompletableDeferred
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * Sesión caducada en el shell (F2.3): [SessionExpiryEffect] + [SessionViewModel] sobre [AppShell] con las rutas reales y
 * pantallas de prueba. Un aviso de [SessionEvents.expired] (o varios a la vez) cierra la sesión, lleva a Acceso **una
 * vez** con la pila limpia y enseña el Toast; en Acceso no hace nada; durante el splash espera a su destino.
 */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
class SessionExpiryTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val events = SessionEvents()
    private val auth = FakeAuth()
    private val store = ViewModelStore()
    private lateinit var nav: TestNavHostController
    private var arrivalsAtAccess = 0

    private class FakeAuth : AuthRepository {
        var signOuts = 0
        override fun currentUser(): AuthUser? = null
        override suspend fun signInWithEmailPassword(email: String, password: String) = error("no usado")
        override suspend fun createUserWithEmailPassword(email: String, password: String) = error("no usado")
        override suspend fun sendPasswordReset(email: String) = error("no usado")
        override suspend fun confirmPasswordReset(code: String, newPassword: String) = error("no usado")
        override suspend fun verifyPasswordResetCode(code: String) = error("no usado")
        override suspend fun signInWithGoogle(googleIdToken: String) = error("no usado")
        override fun signOut() {
            signOuts++
        }
    }

    @After
    fun tearDown() = store.clear()

    /**
     * El shell arrancando en el splash, que va a [launchTarget] cuando se completa [launchGate] (al momento, si no se
     * pasa).
     */
    private fun showShell(launchTarget: Any = Routes.RankingTab, launchGate: CompletableDeferred<Unit>? = null) {
        val session = ViewModelProvider(store, viewModelFactory { initializer { SessionViewModel(events, auth) } })[
            SessionViewModel::class.java,
        ]
        compose.setContent {
            val context = LocalContext.current
            nav = remember {
                TestNavHostController(context).apply {
                    navigatorProvider.addNavigator(ComposeNavigator())
                    navigatorProvider.addNavigator(DialogNavigator())
                    addOnDestinationChangedListener { _, destination, _ ->
                        if (destination.hasRoute(Routes.Access::class)) arrivalsAtAccess++
                    }
                }
            }
            val toasts = remember { SnackbarHostState() }
            HbTheme {
                SessionExpiryEffect(nav, session, toasts)
                AppShell(navController = nav, startDestination = Routes.Launch, onUploadHit = {}, toastHostState = toasts) {
                    composable<Routes.Launch> {
                        Text("splash")
                        LaunchedEffect(Unit) {
                            launchGate?.await()
                            nav.navigate(launchTarget) { popUpTo<Routes.Launch> { inclusive = true } }
                        }
                    }
                    composable<Routes.Access> { Text("acceso") }
                    composable<Routes.SignIn> { Text("entrar") }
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
                }
            }
        }
        compose.waitForIdle()
    }

    /** Las pantallas de la pila, sin los grafos anidados. */
    private fun screens(): List<String?> = nav.currentBackStack.value.map { it.destination }.filterNot { it is NavGraph }
        .map { it.route?.substringAfterLast('.')?.substringBefore('/')?.substringBefore('?') }

    private fun expire(times: Int = 1) {
        compose.runOnUiThread { repeat(times) { events.sessionExpired() } }
        compose.waitForIdle()
    }

    private fun assertToastShown(times: Int) =
        compose.onAllNodesWithText(EXPIRED_MESSAGE).assertCountEquals(times)

    @Test
    fun `varios 401 a la vez llevan a Acceso una sola vez, con la pila limpia y el aviso`() {
        showShell()
        compose.runOnUiThread {
            nav.navigateToTab(HbMainTab.Profile)
            nav.navigate(Routes.Settings)
        }
        compose.waitForIdle()

        expire(times = 3)
        expire() // otro que llega tarde, ya en Acceso

        assertEquals(listOf("Access"), screens())
        assertEquals(1, arrivalsAtAccess)
        assertEquals(1, auth.signOuts)
        compose.onNodeWithText("acceso").assertExists()
        assertToastShown(1)
    }

    @Test
    fun `en Acceso un 401 sin usuario no hace nada`() {
        showShell(launchTarget = Routes.Access())
        compose.runOnUiThread { nav.navigate(Routes.SignIn()) }
        compose.waitForIdle()

        expire()

        assertEquals(listOf("Access", "SignIn"), screens())
        assertEquals(0, auth.signOuts)
        assertToastShown(0)
    }

    @Test
    fun `desde la ficha de competicion tambien vuelve a Acceso sin dejar la ficha debajo`() {
        showShell(launchTarget = Routes.CompleteProfile)

        expire()

        assertEquals(listOf("Access"), screens())
        assertEquals(1, auth.signOuts)
        assertToastShown(1)
    }

    @Test
    fun `en la actualizacion obligatoria no se sale de ella`() {
        showShell(launchTarget = Routes.ForceUpdate)

        expire()

        assertEquals(listOf("ForceUpdate"), screens())
        assertEquals(0, auth.signOuts)
    }

    @Test
    fun `si caduca durante el splash, sale a Acceso cuando el splash entra en la app`() {
        val gate = CompletableDeferred<Unit>()
        showShell(launchGate = gate)

        expire()
        compose.onNodeWithText("splash").assertExists()
        assertEquals(0, arrivalsAtAccess)

        gate.complete(Unit)
        compose.waitForIdle()

        assertEquals(listOf("Access"), screens())
        assertEquals(1, arrivalsAtAccess)
        assertEquals(1, auth.signOuts)
        assertToastShown(1)
    }

    private companion object {
        const val EXPIRED_MESSAGE = "Tu sesión ha expirado. Vuelve a iniciar sesión."
    }
}
