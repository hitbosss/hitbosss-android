package com.hitbosss.presentation.navigation

import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph
import androidx.navigation.compose.ComposeNavigator
import androidx.navigation.compose.DialogNavigator
import androidx.navigation.createGraph
import androidx.navigation.testing.TestNavHostController
import androidx.navigation.toRoute
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hitbosss.presentation.designsystem.components.HbMainTab
import com.hitbosss.presentation.feature.main.LegacyUploadHitRequests
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.reflect.KClass

/**
 * El grafo real de la app (los grafos de cada área, [appGraph]) con `TestNavHostController`, sin pintar pantallas:
 * pestañas, atrás, salir de la sesión y argumentos de las rutas tipadas que leen los ViewModels de la 3.x.
 */
@RunWith(AndroidJUnit4::class)
class AppNavGraphTest {

    private lateinit var nav: TestNavHostController

    @Before
    fun setUp() {
        nav = TestNavHostController(ApplicationProvider.getApplicationContext())
        nav.navigatorProvider.addNavigator(ComposeNavigator())
        nav.navigatorProvider.addNavigator(DialogNavigator())
        nav.graph = nav.createGraph(startDestination = Routes.Launch) { appGraph(nav, LegacyUploadHitRequests()) }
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
        nav.currentBackStack.value.map { it.destination }.filterNot { it is NavGraph }.map { it.route?.substringAfterLast('.')?.substringBefore('/') }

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
        nav.navigate(Routes.MetricDetail("weight"))

        nav.navigateToTab(HbMainTab.Ranking)
        assertEquals(listOf("RankingHome"), screens())
        nav.navigateToTab(HbMainTab.Profile)
        nav.navigateToTab(HbMainTab.Progress)

        assertEquals(listOf("RankingHome", "ProgressHome", "MetricDetail"), screens())
        assertEquals("weight", nav.currentBackStackEntry!!.toRoute<Routes.MetricDetail>().type)
    }

    @Test
    fun `la barra sale solo en las tres pantallas raiz de las pestañas`() {
        enterApp()
        assertEquals(HbMainTab.Ranking, nav.currentDestination!!.mainTab())
        nav.navigateToTab(HbMainTab.Progress)
        assertEquals(HbMainTab.Progress, nav.currentDestination!!.mainTab())
        nav.navigateToTab(HbMainTab.Profile)
        assertEquals(HbMainTab.Profile, nav.currentDestination!!.mainTab())

        listOf(Routes.Settings, Routes.UserProfile("u1"), Routes.MetricDetail("fat"), Routes.SavedHits).forEach { route ->
            nav.navigate(route)
            assertNull("con barra: ${nav.currentDestination!!.route}", nav.currentDestination!!.mainTab())
        }
    }

    @Test
    fun `cerrar sesion deja solo la bienvenida y la siguiente sesion empieza las pestañas de cero`() {
        enterApp()
        nav.navigateToTab(HbMainTab.Progress)
        nav.navigate(Routes.MetricDetail("weight"))
        nav.navigateToTab(HbMainTab.Profile)
        nav.navigate(Routes.Settings)

        nav.leaveMainTo(Routes.Welcome)
        assertEquals(listOf("Welcome"), screens())

        // Entrar otra vez (como SignIn): Progreso abre su pantalla raíz, no lo que quedó de la sesión anterior.
        nav.navigate(Routes.RankingTab) { popUpTo<Routes.Welcome> { inclusive = true } }
        nav.navigateToTab(HbMainTab.Progress)
        assertEquals(listOf("RankingHome", "ProgressHome"), screens())
    }

    @Test
    fun `salir de la sesion desde la ficha o el acceso deja solo la bienvenida`() {
        // Launch → ficha (sesión de Firebase sin usuario en la API): no hay pestañas en la pila.
        nav.navigate(Routes.CompleteProfile) { popUpTo<Routes.Launch> { inclusive = true } }
        nav.leaveMainTo(Routes.Welcome)
        assertEquals(listOf("Welcome"), screens())

        nav.navigate(Routes.SignIn)
        nav.leaveMainTo(Routes.Welcome)
        assertEquals(listOf("Welcome"), screens())
    }

    @Test
    fun `los argumentos de las rutas llegan como texto con el nombre que leen los ViewModels`() {
        enterApp()
        val path = "/data/user/0/com.hitbosss/files/hits/Hit 1/vídeo #2.mp4"

        nav.navigate(Routes.RecordHit("squat", 102.5))
        assertEquals("squat", nav.currentBackStackEntry!!.arguments!!.getString("exercise"))
        assertEquals("102.5", nav.currentBackStackEntry!!.arguments!!.getString("weight"))

        nav.navigate(Routes.EditVideo.newHit("squat", "102.5", path))
        val newHit = nav.currentBackStackEntry!!.arguments!!
        assertEquals(path, newHit.getString("video"))
        assertEquals("global", newHit.getString("context"))
        assertEquals("102.5", newHit.getString("weight"))

        nav.navigate(Routes.EditVideo.uploadedHit("deadlift", 200.0, hitId = 7, performedAt = 12.5, videoPath = path))
        val edit = nav.currentBackStackEntry!!.toRoute<Routes.EditVideo>()
        assertEquals("edit7@12.5", edit.context)
        assertEquals("200.0", edit.weight)
        assertEquals(path, edit.video)

        nav.navigate(Routes.UserProfile("Marcos_82"))
        assertEquals("Marcos_82", nav.currentBackStackEntry!!.arguments!!.getString("userId"))
        nav.navigate(Routes.MetricDetail("benchPress"))
        assertEquals("benchPress", nav.currentBackStackEntry!!.arguments!!.getString("type"))
        nav.navigate(Routes.ExerciseTutorial("officialPowerlifting"))
        assertEquals("officialPowerlifting", nav.currentBackStackEntry!!.toRoute<Routes.ExerciseTutorial>().apiKey)
    }

    @Test
    fun `tras subir un Hit nuevo se vuelve a la pantalla de antes de grabar`() {
        enterApp()
        nav.navigate(Routes.RecordHit("squat", 100.0))
        nav.navigate(Routes.EditVideo.newHit("squat", "100.0", "/v.mp4"))

        nav.popBackStack<Routes.RecordHit>(inclusive = true)

        assertCurrent(Routes.RankingHome::class)
    }
}
