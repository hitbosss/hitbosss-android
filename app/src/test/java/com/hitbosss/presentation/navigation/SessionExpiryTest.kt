package com.hitbosss.presentation.navigation

import androidx.activity.ComponentActivity
import androidx.activity.ComponentDialog
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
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
import androidx.navigation.toRoute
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
import org.robolectric.shadows.ShadowDialog

/**
 * Sesión caducada en mitad del uso en el shell (Login/Flujo 10.3): [SessionExpiryEffect] + [SessionViewModel] sobre
 * [AppShell] con las rutas reales y pantallas de prueba. Un aviso de [SessionEvents.expired] (o varios a la vez) abre el
 * diálogo **una vez**, sin Toast; atrás no lo cierra; «Iniciar sesión» cierra la sesión y abre Iniciar sesión encima de
 * la pantalla donde estaba, con el correo y el aviso. En Acceso no hace nada; durante el splash espera a su destino.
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
        var user: AuthUser? = AuthUser(uid = "u1", email = "marcos.vidal@email.com", displayName = null, photoUrl = null)
        override fun currentUser(): AuthUser? = user
        override suspend fun signInWithEmailPassword(email: String, password: String) = error("no usado")
        override suspend fun createUserWithEmailPassword(email: String, password: String) = error("no usado")
        override suspend fun sendPasswordReset(email: String) = error("no usado")
        override suspend fun confirmPasswordReset(code: String, newPassword: String) = error("no usado")
        override suspend fun verifyPasswordResetCode(code: String) = error("no usado")
        override suspend fun signInWithGoogle(googleIdToken: String) = error("no usado")
        override fun signOut() {
            signOuts++
            user = null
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
                SessionExpiryEffect(nav, session)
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
                    composable<Routes.RecordHit> { Text("grabar") }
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

    private fun assertDialogShown(times: Int) = compose.onAllNodesWithText(DIALOG_TITLE, ignoreCase = true).assertCountEquals(times)

    private fun tapSignIn() {
        compose.onNodeWithText("INICIAR SESIÓN").performClick()
        compose.waitForIdle()
    }

    @Test
    fun `varios 401 a la vez abren el dialogo una sola vez, sin toast y sin salir de la pantalla`() {
        showShell()
        compose.runOnUiThread {
            nav.navigateToTab(HbMainTab.Profile)
            nav.navigate(Routes.Settings)
        }
        compose.waitForIdle()

        expire(times = 3)
        expire() // otro que llega tarde

        assertDialogShown(1)
        compose.onNodeWithText(DIALOG_MESSAGE).assertExists()
        compose.onAllNodesWithText(OLD_TOAST).assertCountEquals(0)
        assertEquals("Settings", screens().last())
        assertEquals(0, auth.signOuts)
        assertEquals(0, arrivalsAtAccess)
    }

    @Test
    fun `atras no cierra el dialogo`() {
        showShell()
        expire()

        compose.runOnUiThread { (ShadowDialog.getLatestDialog() as ComponentDialog).onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()

        assertDialogShown(1)
        assertEquals("RankingHome", screens().last())
    }

    @Test
    fun `iniciar sesion abre iniciar sesion encima de donde estaba con el correo y el aviso`() {
        showShell()
        compose.runOnUiThread {
            nav.navigateToTab(HbMainTab.Profile)
            nav.navigate(Routes.Settings)
        }
        compose.waitForIdle()
        expire()

        tapSignIn()

        assertDialogShown(0)
        assertEquals(1, auth.signOuts)
        assertEquals(listOf("RankingHome", "ProfileHome", "Settings", "SignIn"), screens())
        val route = nav.currentBackStackEntry!!.toRoute<Routes.SignIn>()
        assertEquals(
            Routes.SignIn(email = "marcos.vidal@email.com", sessionExpired = true, returnUid = "u1"),
            route,
        )
        compose.onNodeWithText("entrar").assertExists()
    }

    @Test
    fun `grabando un Hit el dialogo espera a que se deje de grabar`() {
        showShell()
        compose.runOnUiThread { nav.navigate(Routes.RecordHit(exercise = "squat", unit = "metric", bar = "", plates = "")) }
        compose.waitForIdle()

        expire()
        assertDialogShown(0)
        compose.onNodeWithText("grabar").assertExists()

        compose.runOnUiThread { nav.popBackStack() }
        compose.waitForIdle()
        assertDialogShown(1)
    }

    @Test
    fun `en Acceso un 401 sin usuario no hace nada`() {
        auth.user = null
        showShell(launchTarget = Routes.Access())
        compose.runOnUiThread { nav.navigate(Routes.SignIn()) }
        compose.waitForIdle()

        expire()

        assertEquals(listOf("Access", "SignIn"), screens())
        assertEquals(0, auth.signOuts)
        assertDialogShown(0)
    }

    @Test
    fun `en la ficha de competicion tambien sale el dialogo`() {
        showShell(launchTarget = Routes.CompleteProfile)

        expire()
        assertDialogShown(1)
        tapSignIn()

        assertEquals(listOf("CompleteProfile", "SignIn"), screens())
        assertEquals(1, auth.signOuts)
    }

    @Test
    fun `en la actualizacion obligatoria no se sale de ella`() {
        showShell(launchTarget = Routes.ForceUpdate)

        expire()

        assertEquals(listOf("ForceUpdate"), screens())
        assertEquals(0, auth.signOuts)
        assertDialogShown(0)
    }

    @Test
    fun `si caduca durante el splash y aun asi entra en la app, sale el dialogo al entrar`() {
        val gate = CompletableDeferred<Unit>()
        showShell(launchGate = gate)

        expire()
        compose.onNodeWithText("splash").assertExists()
        assertDialogShown(0)

        gate.complete(Unit)
        compose.waitForIdle()

        assertDialogShown(1)
        assertEquals(listOf("RankingHome"), screens())
    }

    private companion object {
        const val DIALOG_TITLE = "Tu sesión ha caducado"
        const val DIALOG_MESSAGE =
            "Por seguridad, vuelve a iniciar sesión. Si estabas subiendo un Hit, lo tienes en Hits pendientes."
        const val OLD_TOAST = "Tu sesión ha expirado. Vuelve a iniciar sesión."
    }
}
