package com.hitbosss.presentation.navigation

import androidx.lifecycle.ViewModelStore
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph
import androidx.navigation.compose.ComposeNavigator
import androidx.navigation.compose.DialogNavigator
import androidx.navigation.createGraph
import androidx.navigation.testing.TestNavHostController
import androidx.navigation.toRoute
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hitbosss.core.deeplink.AppLink
import com.hitbosss.presentation.designsystem.components.HbMainTab
import com.hitbosss.presentation.feature.auth.AccessViewModel
import com.hitbosss.presentation.feature.auth.NewPasswordViewModel
import com.hitbosss.presentation.feature.auth.RecoverPasswordViewModel
import com.hitbosss.presentation.feature.auth.SignInNavigation
import com.hitbosss.presentation.feature.auth.SignInViewModel
import com.hitbosss.presentation.feature.auth.signInNavigation
import com.hitbosss.presentation.feature.auth.openRecoverPasswordForNewLink
import com.hitbosss.presentation.feature.auth.openSignInAfterPasswordChange
import com.hitbosss.presentation.feature.auth.openSignInInsteadOfSignUp
import com.hitbosss.presentation.feature.auth.openSignUpInsteadOfSignIn
import com.hitbosss.presentation.feature.auth.openSignUpLeavingApp
import com.hitbosss.presentation.feature.auth.returnToAppAfterExpiry
import com.hitbosss.presentation.feature.hit.VISIBLE_HIT_ID
import com.hitbosss.presentation.feature.ranking.RANKING_UPLOAD_EXERCISE
import com.hitbosss.presentation.feature.upload.openUploadHit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.reflect.KClass

/**
 * El grafo real de la app (los grafos de cada área, [appGraph]) con `TestNavHostController`, sin pintar pantallas:
 * pestañas, atrás, salir de la sesión, adónde llevan los enlaces y argumentos de las rutas tipadas que leen los ViewModels
 * de la 3.x.
 */
@RunWith(AndroidJUnit4::class)
class AppNavGraphTest {

    private lateinit var nav: TestNavHostController

    @Before
    fun setUp() {
        nav = TestNavHostController(ApplicationProvider.getApplicationContext())
        nav.navigatorProvider.addNavigator(ComposeNavigator())
        nav.navigatorProvider.addNavigator(DialogNavigator())
        // El `SavedStateHandle` de una entrada (Subir Hit lee el de Ranking) necesita el ViewModelStore del NavHost.
        nav.setViewModelStore(ViewModelStore())
        nav.graph = nav.createGraph(startDestination = Routes.Launch) { appGraph(nav) }
    }

    /** Lo que hace Launch con sesión: entra en las pestañas y se quita de la pila. */
    private fun enterApp() {
        nav.navigate(Routes.RankingTab) { popUpTo<Routes.Launch> { inclusive = true } }
    }

    private fun assertCurrent(route: KClass<*>) {
        val destination = nav.currentDestination!!
        assertTrue("destino actual: ${destination.route}", destination.hasRoute(route))
    }

    /** Las pantallas de la pila, sin los grafos anidados. */
    private fun screens(): List<String?> =
        nav.currentBackStack.value.map { it.destination }.filterNot { it is NavGraph }
            .map { it.route?.substringAfterLast('.')?.substringBefore('/')?.substringBefore('?') }

    @Test
    fun `al entrar la app empieza en Ranking, con su barra, y Launch sale de la pila`() {
        enterApp()

        assertCurrent(Routes.RankingHome::class)
        assertEquals(HbMainTab.Ranking, nav.currentDestination!!.mainTab())
        assertEquals(listOf("RankingHome"), screens())
    }

    @Test
    fun `cada pestaña abre su pantalla raiz y atras desde Progreso o Perfil vuelve a Ranking`() {
        enterApp()

        nav.navigateToTab(HbMainTab.Progress)
        assertCurrent(Routes.ProgressHome::class)
        assertEquals(listOf("RankingHome", "ProgressHome"), screens())
        nav.popBackStack()
        assertCurrent(Routes.RankingHome::class)

        nav.navigateToTab(HbMainTab.Profile)
        nav.navigateToTab(HbMainTab.Progress)
        nav.navigateToTab(HbMainTab.Profile)
        assertEquals(listOf("RankingHome", "ProfileHome"), screens())
        nav.popBackStack()
        assertCurrent(Routes.RankingHome::class)
        assertEquals(listOf("RankingHome"), screens())
    }

    @Test
    fun `volver a Ranking desde otra pestaña no apila otra vez Ranking`() {
        enterApp()

        repeat(3) {
            nav.navigateToTab(HbMainTab.Profile)
            nav.navigateToTab(HbMainTab.Ranking)
        }
        nav.navigateToTab(HbMainTab.Ranking)

        assertEquals(listOf("RankingHome"), screens())
    }

    @Test
    fun `al volver a una pestaña se restaura lo que tenia apilado`() {
        enterApp()
        nav.navigateToTab(HbMainTab.Progress)
        nav.navigate(Routes.StrengthEvolution("squat"))

        nav.navigateToTab(HbMainTab.Ranking)
        assertEquals(listOf("RankingHome"), screens())
        nav.navigateToTab(HbMainTab.Profile)
        nav.navigateToTab(HbMainTab.Progress)

        assertEquals(listOf("RankingHome", "ProgressHome", "StrengthEvolution"), screens())
        assertEquals("squat", nav.currentBackStackEntry!!.toRoute<Routes.StrengthEvolution>().exercise)
    }

    /** La pestaña que pinta el shell ([AppShell]) en la pantalla actual. */
    private fun shownTab(): HbMainTab? = nav.tabOf(nav.currentDestination!!)

    @Test
    fun `la barra sale en las tres pantallas raiz y en la ficha apilada, no a pantalla completa`() {
        enterApp()
        assertEquals(HbMainTab.Ranking, shownTab())
        nav.navigateToTab(HbMainTab.Progress)
        assertEquals(HbMainTab.Progress, shownTab())
        nav.navigateToTab(HbMainTab.Profile)
        assertEquals(HbMainTab.Profile, shownTab())

        listOf(Routes.Settings, Routes.StrengthEvolution("snatch"), Routes.PendingHits).forEach { route ->
            nav.navigate(route)
            assertNull("con barra: ${nav.currentDestination!!.route}", shownTab())
        }
        // Las raíces no cambian: la ficha toma la pestaña de la pila, no la suya.
        nav.navigate(Routes.UserProfile("u1"))
        assertNull(nav.currentDestination!!.mainTab())
        assertEquals(HbMainTab.Profile, shownTab())
    }

    @Test
    fun `la ficha apilada lleva la pestaña de origen, tambien detras de Ver Hit o de otra ficha`() {
        enterApp()
        nav.navigate(Routes.UserProfile("u1", origin = "Ranking"))
        assertEquals(HbMainTab.Ranking, shownTab())
        nav.navigate(Routes.HitDetail(7))
        assertNull(shownTab())
        nav.navigate(Routes.UserProfile("u2", origin = "Hit"))
        assertEquals(HbMainTab.Ranking, shownTab())
        nav.navigate(Routes.UserProfile("u3"))
        assertEquals(HbMainTab.Ranking, shownTab())

        nav.navigateToTab(HbMainTab.Progress)
        nav.navigate(Routes.UserProfile("u4"))
        assertEquals(HbMainTab.Progress, shownTab())
    }

    @Test
    fun `una ficha abierta en frio sin pestaña debajo lleva Ranking`() {
        nav.navigate(Routes.UserProfile(username = "Marcos_82")) { popUpTo<Routes.Launch> { inclusive = true } }
        assertEquals(listOf("UserProfile"), screens())
        assertEquals(HbMainTab.Ranking, shownTab())

        // Tocar Ranking abre su raíz sin la ficha debajo: atrás no vuelve a ella.
        nav.selectTab(HbMainTab.Ranking, shownTab())
        assertCurrent(Routes.RankingHome::class)
        assertEquals(listOf("RankingHome"), screens())
    }

    @Test
    fun `tocar la pestaña de origen desde la ficha vuelve a su raiz y en la raiz no hace nada`() {
        enterApp()
        nav.navigate(Routes.HitDetail(7))
        nav.navigate(Routes.UserProfile("u1", origin = "Hit"))
        nav.navigate(Routes.UserProfile("u2"))

        nav.selectTab(HbMainTab.Ranking, shownTab())
        assertEquals(listOf("RankingHome"), screens())
        val home = nav.currentBackStackEntry
        nav.selectTab(HbMainTab.Ranking, shownTab())
        assertSame(home, nav.currentBackStackEntry)

        // Desde la ficha, otra pestaña se abre como siempre y, al volver, la ficha sigue apilada en la suya.
        nav.navigateToTab(HbMainTab.Profile)
        nav.navigate(Routes.UserProfile("u3"))
        nav.selectTab(HbMainTab.Progress, shownTab())
        assertCurrent(Routes.ProgressHome::class)
        nav.navigateToTab(HbMainTab.Profile)
        assertEquals(listOf("RankingHome", "ProfileHome", "UserProfile"), screens())
        nav.selectTab(HbMainTab.Profile, shownTab())
        assertEquals(listOf("RankingHome", "ProfileHome"), screens())
    }

    @Test
    fun `cerrar sesion deja solo Acceso y la siguiente sesion empieza las pestañas de cero`() {
        enterApp()
        nav.navigateToTab(HbMainTab.Progress)
        nav.navigate(Routes.StrengthEvolution("squat"))
        nav.navigateToTab(HbMainTab.Profile)
        nav.navigate(Routes.Settings)

        nav.leaveMainTo(Routes.Access())
        assertEquals(listOf("Access"), screens())

        // Entrar otra vez (como SignIn): Progreso abre su pantalla raíz, no lo que quedó de la sesión anterior.
        nav.navigate(Routes.RankingTab) { popUpTo<Routes.Access> { inclusive = true } }
        nav.navigateToTab(HbMainTab.Progress)
        assertEquals(listOf("RankingHome", "ProgressHome"), screens())
    }

    @Test
    fun `salir de la sesion desde la ficha o el acceso deja solo Acceso`() {
        // Launch → ficha (sesión de Firebase sin usuario en la API): no hay pestañas en la pila.
        nav.navigate(Routes.CompleteProfile) { popUpTo<Routes.Launch> { inclusive = true } }
        nav.leaveMainTo(Routes.Access())
        assertEquals(listOf("Access"), screens())

        nav.navigate(Routes.SignIn())
        nav.leaveMainTo(Routes.Access())
        assertEquals(listOf("Access"), screens())
    }

    @Test
    fun `Acceso sin conexion lleva la marca con el nombre que lee su ViewModel y es zona de Acceso`() {
        nav.navigate(Routes.Access(offline = true)) { popUpTo<Routes.Launch> { inclusive = true } }

        val entry = nav.currentBackStackEntry!!
        assertTrue(entry.arguments!!.getBoolean(AccessViewModel.OFFLINE_ARG))
        assertTrue(entry.toRoute<Routes.Access>().offline)
        assertEquals(SessionArea.Access, entry.destination.sessionArea())
        assertEquals(listOf("Access"), screens())

        nav.leaveMainTo(Routes.Access())
        assertFalse(nav.currentBackStackEntry!!.arguments!!.getBoolean(AccessViewModel.OFFLINE_ARG))
    }

    @Test
    fun `los argumentos de las rutas llegan como texto con el nombre que leen los ViewModels`() {
        enterApp()

        nav.navigate(Routes.RecordHit("squat", "kg", bar = 20.0, plates = 82.5))
        val record = nav.currentBackStackEntry!!.arguments!!
        assertEquals("squat", record.getString(Routes.RecordHit.EXERCISE))
        assertEquals("kg", record.getString(Routes.RecordHit.UNIT))
        assertEquals("20.0", record.getString(Routes.RecordHit.BAR))
        assertEquals("82.5", record.getString(Routes.RecordHit.PLATES))

        nav.navigate(Routes.ReviewHit("c-1"))
        assertEquals("c-1", nav.currentBackStackEntry!!.arguments!!.getString(Routes.ReviewHit.CLIENT_HIT_ID))

        nav.navigate(Routes.EditHitStart(7))
        assertEquals(7, nav.currentBackStackEntry!!.arguments!!.getInt(Routes.EditHitStart.HIT_ID))

        nav.navigate(Routes.UserProfile("Marcos_82"))
        assertEquals("Marcos_82", nav.currentBackStackEntry!!.arguments!!.getString("userId"))
        nav.navigate(Routes.UserProfile(userId = "u7", username = "Marcos_82", origin = "Ranking", countryCode = "ES"))
        nav.currentBackStackEntry!!.arguments!!.let { args ->
            assertEquals("u7", args.getString(Routes.UserProfile.USER_ID))
            assertEquals("Marcos_82", args.getString(Routes.UserProfile.USERNAME))
            assertEquals("Ranking", args.getString(Routes.UserProfile.ORIGIN))
            assertEquals("ES", args.getString(Routes.UserProfile.COUNTRY_CODE))
            assertNull(args.getString(Routes.UserProfile.PROFILE_PIC))
        }
        nav.navigate(Routes.StrengthEvolution("benchPress"))
        assertEquals("benchPress", nav.currentBackStackEntry!!.arguments!!.getString(Routes.StrengthEvolution.EXERCISE))
        nav.navigate(Routes.UploadHit("squat", unit = "kg", bar = "20.0", plates = "160.0"))
        nav.currentBackStackEntry!!.arguments!!.let { args ->
            assertEquals("kg", args.getString(Routes.UploadHit.UNIT))
            assertEquals("20.0", args.getString(Routes.UploadHit.BAR))
            assertEquals("160.0", args.getString(Routes.UploadHit.PLATES))
        }
        nav.navigate(Routes.ExerciseTutorial("snatch"))
        assertEquals("snatch", nav.currentBackStackEntry!!.arguments!!.getString("apiKey"))
        nav.navigate(Routes.RulesBlock("Errors"))
        assertEquals("Errors", nav.currentBackStackEntry!!.toRoute<Routes.RulesBlock>().block)
    }

    @Test
    fun `un enlace desconocido lleva a Ranking y la otra pestaña conserva su pila`() {
        enterApp()
        nav.navigateToTab(HbMainTab.Profile)
        nav.navigate(Routes.Settings)

        nav.openAppLink(AppLink.Ranking)

        assertEquals(listOf("RankingHome"), screens())
        nav.navigateToTab(HbMainTab.Profile)
        assertEquals(listOf("RankingHome", "ProfileHome", "Settings"), screens())
    }

    @Test
    fun `un enlace de perfil apila su ficha por nombre encima de lo que haya, sin repetir la misma`() {
        enterApp()
        nav.navigateToTab(HbMainTab.Profile)
        nav.navigate(Routes.Settings)

        nav.openAppLink(AppLink.Profile("Marcos_82"))
        assertEquals(listOf("RankingHome", "ProfileHome", "Settings", "UserProfile"), screens())
        val route = nav.currentBackStackEntry!!.toRoute<Routes.UserProfile>()
        // Con sus mayúsculas (by-username es exacto, H16) y sin id ni origen.
        assertEquals("Marcos_82", route.username)
        assertNull(route.userId)
        assertNull(route.origin)
        assertNull(nav.currentDestination!!.mainTab())

        nav.openAppLink(AppLink.Profile("Marcos_82"))
        assertEquals(listOf("RankingHome", "ProfileHome", "Settings", "UserProfile"), screens())
        nav.openAppLink(AppLink.Profile("marcos_82"))
        assertEquals(listOf("RankingHome", "ProfileHome", "Settings", "UserProfile", "UserProfile"), screens())

        nav.popBackStack()
        nav.popBackStack()
        assertCurrent(Routes.Settings::class)
    }

    @Test
    fun `un enlace a Ranking estando en Ranking no apila nada`() {
        enterApp()

        nav.openAppLink(AppLink.Ranking)

        assertEquals(listOf("RankingHome"), screens())
    }

    @Test
    fun `un enlace a Ranking con una pantalla apilada sobre Ranking deja la pila igual`() {
        // Ranking restaura su propia pila: no se pierde lo que haya a medias encima (grabar un Hit, revisar el vídeo).
        enterApp()
        nav.navigate(Routes.RecordHit("squat", "kg", 20.0, 80.0))
        nav.navigate(Routes.ReviewHit("c-1"))

        val review = nav.currentBackStackEntry
        nav.openAppLink(AppLink.Ranking)
        assertEquals(listOf("RankingHome", "RecordHit", "ReviewHit"), screens())
        assertEquals("c-1", nav.currentBackStackEntry!!.toRoute<Routes.ReviewHit>().clientHitId)
        // La misma entrada, no una restaurada: las pantallas no se recrean (cámara, reproductor).
        assertSame(review, nav.currentBackStackEntry)

        // Un perfil se apila encima, sin sacar lo que había a medias.
        nav.openAppLink(AppLink.Profile("tester"))
        assertEquals(listOf("RankingHome", "RecordHit", "ReviewHit", "UserProfile"), screens())
        nav.popBackStack()
        assertSame(review, nav.currentBackStackEntry)
    }

    @Test
    fun `un enlace de Hit abre Ver Hit encima de lo que haya, sin sacar nada ni repetirlo`() {
        enterApp()
        nav.navigateToTab(HbMainTab.Profile)
        nav.navigate(Routes.Settings)
        val settings = nav.currentBackStackEntry

        nav.openAppLink(AppLink.Hit(7))
        assertEquals(listOf("RankingHome", "ProfileHome", "Settings", "HitDetail"), screens())
        assertEquals(7, nav.currentBackStackEntry!!.toRoute<Routes.HitDetail>().hitId)
        assertNull(nav.currentDestination!!.mainTab())

        // El mismo Hit otra vez no se apila; otro sí.
        nav.openAppLink(AppLink.Hit(7))
        assertEquals(listOf("RankingHome", "ProfileHome", "Settings", "HitDetail"), screens())
        nav.openAppLink(AppLink.Hit(8))
        assertEquals(listOf("RankingHome", "ProfileHome", "Settings", "HitDetail", "HitDetail"), screens())

        // Atrás vuelve a lo que había, la misma entrada.
        nav.popBackStack()
        nav.popBackStack()
        assertSame(settings, nav.currentBackStackEntry)

        // Con algo a medias encima de Ranking (grabar un Hit), tampoco se pierde.
        setUp()
        enterApp()
        nav.navigate(Routes.RecordHit("squat", "kg", 20.0, 80.0))
        nav.openAppLink(AppLink.Hit(7))
        assertEquals(listOf("RankingHome", "RecordHit", "HitDetail"), screens())
    }

    @Test
    fun `con el carrusel deslizado cuenta el Hit visible, no el de la ruta`() {
        enterApp()
        nav.openAppLink(AppLink.Hit(812))
        // Ver Hit lo apunta al asentarse en otra página (F13.2): ahora se ve el 805.
        nav.currentBackStackEntry!!.savedStateHandle[VISIBLE_HIT_ID] = 805

        // Al que se ve (también desde la notificación de publicado): nada.
        nav.openAppLink(AppLink.Hit(805))
        nav.openAppLink(AppLink.PublishedHit(805, null))
        assertEquals(listOf("RankingHome", "HitDetail"), screens())

        // Al de la ruta, que ya no se ve: se apila.
        nav.openAppLink(AppLink.Hit(812))
        assertEquals(listOf("RankingHome", "HitDetail", "HitDetail"), screens())
        assertEquals(812, nav.currentBackStackEntry!!.toRoute<Routes.HitDetail>().hitId)
    }

    @Test
    fun `los enlaces marcan la ficha y Ver Hit como abiertos por enlace y la app no`() {
        enterApp()
        nav.openAppLink(AppLink.Profile("Marcos_82"))
        assertTrue(nav.currentBackStackEntry!!.toRoute<Routes.UserProfile>().fromLink)
        nav.openAppLink(AppLink.Hit(7))
        assertTrue(nav.currentBackStackEntry!!.toRoute<Routes.HitDetail>().fromLink)
        nav.openAppLink(AppLink.LegacyProfile("aB3dE9"))
        assertTrue(nav.currentBackStackEntry!!.toRoute<Routes.UserProfile>().fromLink)
        // «Ver Hit» de la notificación de publicado: tu Hit, no un enlace compartido.
        nav.openAppLink(AppLink.PublishedHit(9, null))
        assertFalse(nav.currentBackStackEntry!!.toRoute<Routes.HitDetail>().fromLink)
        nav.navigate(Routes.HitDetail(10))
        assertFalse(nav.currentBackStackEntry!!.toRoute<Routes.HitDetail>().fromLink)
    }

    @Test
    fun `Ir al ranking desde un enlace no disponible quita su pantalla y abre Ranking`() {
        // Desde otra pestaña: Ranking como al cambiar de pestaña; la otra conserva su pila sin la pantalla del enlace.
        enterApp()
        nav.navigateToTab(HbMainTab.Profile)
        nav.navigate(Routes.Settings)
        nav.openAppLink(AppLink.Profile("no_existe"))
        nav.leaveLinkToRanking()
        assertEquals(listOf("RankingHome"), screens())
        nav.navigateToTab(HbMainTab.Profile)
        assertEquals(listOf("RankingHome", "ProfileHome", "Settings"), screens())

        // Ver Hit sobre Ranking: vuelve a Ranking.
        setUp()
        enterApp()
        nav.openAppLink(AppLink.Hit(7))
        nav.leaveLinkToRanking()
        assertEquals(listOf("RankingHome"), screens())

        // Con algo a medias encima de Ranking, no se pierde (como un enlace a Ranking).
        setUp()
        enterApp()
        nav.navigate(Routes.RecordHit("squat", "kg", 20.0, 80.0))
        nav.openAppLink(AppLink.Hit(7))
        nav.leaveLinkToRanking()
        assertEquals(listOf("RankingHome", "RecordHit"), screens())

        // Sin Ranking debajo: abre su raíz sin nada más.
        setUp()
        nav.navigate(Routes.UserProfile(username = "no_existe", fromLink = true)) { popUpTo<Routes.Launch> { inclusive = true } }
        nav.leaveLinkToRanking()
        assertEquals(listOf("RankingHome"), screens())
    }

    @Test
    fun `los enlaces de la 3x abren el perfil por id y Hits pendientes sin repetirlos`() {
        enterApp()

        nav.openAppLink(AppLink.LegacyProfile("aB3dE9"))
        assertEquals("aB3dE9", nav.currentBackStackEntry!!.toRoute<Routes.UserProfile>().userId)

        nav.openAppLink(AppLink.PendingHits)
        nav.openAppLink(AppLink.PendingHits)
        assertEquals(listOf("RankingHome", "UserProfile", "PendingHits"), screens())
    }

    @Test
    fun `los enlaces solo se abren en la app, no en el splash, Acceso, la ficha ni la actualizacion`() {
        assertFalse(nav.currentDestination.opensAppLinks()) // Launch
        listOf(
            Routes.Access(), Routes.SignIn(), Routes.SignUp, Routes.RecoverPassword(), Routes.NewPassword("codigo"),
            Routes.CompleteProfile, Routes.ForceUpdate,
        )
            .forEach { route ->
                nav.navigate(route)
                assertFalse("${nav.currentDestination!!.route}", nav.currentDestination.opensAppLinks())
            }
        enterApp()
        listOf(Routes.Settings, Routes.UserProfile("u1"), Routes.PendingHits, Routes.StrengthEvolution("snatch")).forEach { route ->
            nav.navigate(route)
            assertTrue("${nav.currentDestination!!.route}", nav.currentDestination.opensAppLinks())
        }
        nav.navigateToTab(HbMainTab.Progress)
        assertTrue(nav.currentDestination.opensAppLinks())
    }

    // Recuperar contraseña (F3.5)

    /** Lo que hace el splash sin sesión: Acceso, y Launch sale de la pila. */
    private fun toAccess() {
        nav.navigate(Routes.Access()) { popUpTo<Routes.Launch> { inclusive = true } }
    }

    /** LOG-02/LOG-05: los pies se sustituyen la una a la otra en la pila; atrás siempre vuelve a Acceso. */
    @Test
    fun `iniciar sesion y crear cuenta se sustituyen la una a la otra sobre Acceso`() {
        toAccess()
        nav.navigate(Routes.SignUp)

        nav.openSignInInsteadOfSignUp()
        assertEquals(listOf("Access", "SignIn"), screens())

        nav.openSignUpInsteadOfSignIn()
        assertEquals(listOf("Access", "SignUp"), screens())
        assertEquals(SessionArea.Access, nav.currentDestination.sessionArea())

        nav.popBackStack()
        assertCurrent(Routes.Access::class)
    }

    @Test
    fun `olvidado lleva el correo a confirma tu correo con el nombre que lee su ViewModel`() {
        toAccess()
        nav.navigate(Routes.SignIn())
        nav.navigate(Routes.RecoverPassword("correodeprueba@gmail.com"))

        val entry = nav.currentBackStackEntry!!
        assertEquals("correodeprueba@gmail.com", entry.arguments!!.getString(RecoverPasswordViewModel.EMAIL_ARG))
        assertEquals(SessionArea.Access, entry.destination.sessionArea())
        assertEquals(listOf("Access", "SignIn", "RecoverPassword"), screens())
    }

    @Test
    fun `el enlace del correo abre crea una nueva contrasena en Acceso y uno nuevo la sustituye`() {
        toAccess()
        nav.navigate(Routes.SignIn())

        nav.openAppLink(AppLink.ResetPassword("c0d3"))
        val entry = nav.currentBackStackEntry!!
        assertEquals("c0d3", entry.arguments!!.getString(NewPasswordViewModel.OOB_CODE_ARG))
        assertEquals(SessionArea.Access, entry.destination.sessionArea())
        assertEquals(listOf("Access", "SignIn", "NewPassword"), screens())

        nav.openAppLink(AppLink.ResetPassword("otro"))
        assertEquals(listOf("Access", "SignIn", "NewPassword"), screens())
        val route = nav.currentBackStackEntry!!.toRoute<Routes.NewPassword>()
        assertEquals("otro", route.oobCode)
        assertEquals("el código no sale al imprimir la ruta", "NewPassword", route.toString())

        nav.popBackStack()
        assertCurrent(Routes.SignIn::class)
    }

    @Test
    fun `cambiada la contrasena queda iniciar sesion con el aviso y Acceso debajo, tambien desde la app`() {
        toAccess()
        nav.navigate(Routes.SignIn())
        nav.openAppLink(AppLink.ResetPassword("c0d3"))

        nav.openSignInAfterPasswordChange("correodeprueba@gmail.com")

        assertEquals(listOf("Access", "SignIn"), screens())
        val signIn = nav.currentBackStackEntry!!.arguments!!
        assertTrue(signIn.getBoolean(SignInViewModel.PASSWORD_CHANGED_ARG))
        assertEquals("correodeprueba@gmail.com", signIn.getString(SignInViewModel.EMAIL_ARG))

        setUp()
        enterApp()
        nav.navigateToTab(HbMainTab.Profile)
        nav.openAppLink(AppLink.ResetPassword("c0d3"))
        assertEquals(listOf("RankingHome", "ProfileHome", "NewPassword"), screens())

        nav.openSignInAfterPasswordChange("correodeprueba@gmail.com")

        assertEquals(listOf("Access", "SignIn"), screens())
        assertEquals(SessionArea.Access, nav.currentDestination.sessionArea())
    }

    @Test
    fun `pedir otro enlace cambia crea una nueva contrasena por confirma tu correo`() {
        toAccess()
        nav.openAppLink(AppLink.ResetPassword("c0d3"))

        nav.openRecoverPasswordForNewLink()

        assertEquals(listOf("Access", "RecoverPassword"), screens())
        assertEquals("", nav.currentBackStackEntry!!.toRoute<Routes.RecoverPassword>().email)
    }

    @Test
    fun `tras grabar se revisa sin la grabacion en la pila y al publicar se vuelve al Ranking`() {
        enterApp()
        nav.openUploadHit()
        nav.navigate(Routes.RecordHit("squat", "kg", 20.0, 80.0))
        // Lo que hace el grafo al terminar de grabar (UploadGraph): la grabación sale de la pila.
        nav.navigate(Routes.ReviewHit("c-1")) {
            popUpTo<Routes.RecordHit> { inclusive = true }
        }
        assertEquals(listOf("RankingHome", "UploadHit", "ReviewHit"), screens())

        // Lo que hace el grafo al publicar (UploadGraph): se quita también Subir Hit y se va al Ranking.
        nav.popBackStack<Routes.UploadHit>(inclusive = true)
        nav.navigateToTab(HbMainTab.Ranking)

        assertCurrent(Routes.RankingHome::class)
    }

    @Test
    fun `el FAB abre Subir Hit a pantalla completa con el ejercicio del Ranking`() {
        enterApp()
        nav.getBackStackEntry<Routes.RankingHome>().savedStateHandle[RANKING_UPLOAD_EXERCISE] = "benchpress"

        nav.openUploadHit()
        nav.openUploadHit()

        assertEquals(listOf("RankingHome", "UploadHit"), screens())
        assertEquals("benchpress", nav.currentBackStackEntry!!.toRoute<Routes.UploadHit>().exercise)
        assertNull(nav.currentDestination!!.mainTab())
        nav.popBackStack()
        assertCurrent(Routes.RankingHome::class)
    }

    @Test
    fun `sin ejercicio guardado por el Ranking, Subir Hit abre con Sentadilla`() {
        enterApp()

        nav.openUploadHit()

        assertEquals("squat", nav.currentBackStackEntry!!.toRoute<Routes.UploadHit>().exercise)
    }

    // Sesión caducada (Login/Flujo 10.3 y 10.4, F15.5)

    private val expired = ExpiredSession(uid = "u1", email = "marcos.vidal@email.com", google = true)

    @Test
    fun `al abrir con la sesion caducada queda iniciar sesion con el aviso y Acceso debajo`() {
        nav.openSignInAtLaunchExpired(expired)

        assertEquals(listOf("Access", "SignIn"), screens())
        val entry = nav.currentBackStackEntry!!
        assertEquals(SessionArea.Access, entry.destination.sessionArea())
        val args = entry.arguments!!
        assertEquals("marcos.vidal@email.com", args.getString(SignInViewModel.EMAIL_ARG))
        assertTrue(args.getBoolean(SignInViewModel.SESSION_EXPIRED_ARG))
        assertTrue(args.getBoolean(SignInViewModel.EXPIRED_WITH_GOOGLE_ARG))
        // Desde el arranque no hay pantalla a la que volver.
        assertEquals("", args.getString(SignInViewModel.RETURN_UID_ARG))

        nav.popBackStack()
        assertCurrent(Routes.Access::class)
    }

    @Test
    fun `en mitad del uso iniciar sesion queda encima y al volver a entrar con la misma cuenta vuelve donde estaba`() {
        enterApp()
        nav.navigateToTab(HbMainTab.Profile)
        nav.navigate(Routes.Settings)

        nav.openSignInAfterExpiry(expired)
        nav.openSignInAfterExpiry(expired) // un doble toque no la apila dos veces
        assertEquals(listOf("RankingHome", "ProfileHome", "Settings", "SignIn"), screens())
        assertEquals("u1", nav.currentBackStackEntry!!.arguments!!.getString(SignInViewModel.RETURN_UID_ARG))
        assertEquals(SessionArea.Access, nav.currentDestination.sessionArea())

        nav.navigate(Routes.RecoverPassword("marcos.vidal@email.com"))
        nav.popBackStack()
        nav.returnToAppAfterExpiry()

        assertEquals(listOf("RankingHome", "ProfileHome", "Settings"), screens())
        assertEquals(SessionArea.Session, nav.currentDestination.sessionArea())
    }

    @Test
    fun `en mitad del uso salir de iniciar sesion o entrar con otra cuenta limpia la pila`() {
        enterApp()
        nav.navigate(Routes.Settings)
        nav.openSignInAfterExpiry(expired)

        // Atrás: a Acceso, sin la app debajo.
        nav.leaveMainTo(Routes.Access())
        assertEquals(listOf("Access"), screens())

        nav.navigate(Routes.Settings)
        nav.openSignInAfterExpiry(expired)
        // Otra cuenta: la app desde el principio.
        nav.leaveMainTo(Routes.RankingTab)
        assertEquals(listOf("RankingHome"), screens())
    }

    @Test
    fun `en mitad del uso crear cuenta saca la app de la pila y atras vuelve a Acceso`() {
        enterApp()
        nav.navigate(Routes.Settings)
        nav.openSignInAfterExpiry(expired)

        nav.openSignUpLeavingApp()

        assertEquals(listOf("Access", "SignUp"), screens())
        nav.popBackStack()
        assertCurrent(Routes.Access::class)
    }

    @Test
    fun `sin la cuenta de la sesion caducada iniciar sesion se abre como al arrancar, sin la app debajo`() {
        enterApp()
        nav.navigate(Routes.Settings)

        nav.openSignInAfterExpiry(ExpiredSession(uid = null, email = "", google = false))

        assertEquals(listOf("Access", "SignIn"), screens())
        assertEquals("", nav.currentBackStackEntry!!.arguments!!.getString(SignInViewModel.RETURN_UID_ARG))
    }

    /** Lo que hace cada salida de Iniciar sesión abierta encima de la app ([SignInNavigation], con el grafo real). */
    private fun signInOverApp(): SignInNavigation {
        enterApp()
        nav.navigateToTab(HbMainTab.Profile)
        nav.navigate(Routes.Settings)
        nav.openSignInAfterExpiry(expired)
        return nav.signInNavigation(nav.currentBackStackEntry!!)
    }

    @Test
    fun `encima de la app atras de iniciar sesion va a Acceso sin la app`() {
        signInOverApp().back()
        assertEquals(listOf("Access"), screens())
    }

    @Test
    fun `encima de la app entrar con otra cuenta deja Ranking con la pila limpia`() {
        signInOverApp().openApp()
        assertEquals(listOf("RankingHome"), screens())
        nav.navigateToTab(HbMainTab.Profile)
        assertEquals(listOf("RankingHome", "ProfileHome"), screens()) // sin el Ajustes de antes
    }

    @Test
    fun `encima de la app una cuenta sin ficha va a la ficha con la pila limpia`() {
        signInOverApp().openCompleteProfile()
        assertEquals(listOf("CompleteProfile"), screens())
    }

    @Test
    fun `encima de la app con la misma cuenta vuelve a donde estaba`() {
        signInOverApp().returnToApp()
        assertEquals(listOf("RankingHome", "ProfileHome", "Settings"), screens())
    }

    @Test
    fun `encima de la app crear cuenta saca la app de la pila`() {
        signInOverApp().createAccount()
        assertEquals(listOf("Access", "SignUp"), screens())
    }

    @Test
    fun `desde Acceso las salidas de iniciar sesion son las de siempre`() {
        toAccess()
        nav.navigate(Routes.SignIn())
        val navigation = nav.signInNavigation(nav.currentBackStackEntry!!)

        navigation.openApp()
        assertEquals(listOf("RankingHome"), screens())

        nav.leaveMainTo(Routes.Access())
        nav.navigate(Routes.SignIn())
        nav.signInNavigation(nav.currentBackStackEntry!!).back()
        assertEquals(listOf("Access"), screens())
    }
}
