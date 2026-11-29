package com.hitbosss.presentation.feature.profile

import androidx.activity.ComponentActivity
import androidx.annotation.StringRes
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.roundToIntRect
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import coil.Coil
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import com.hitbosss.R
import com.hitbosss.core.network.UiError
import com.hitbosss.domain.model.Sport
import com.hitbosss.presentation.designsystem.HbTestImages
import com.hitbosss.presentation.designsystem.components.HbMainTab
import com.hitbosss.presentation.designsystem.components.HbToastType
import com.hitbosss.presentation.designsystem.components.HbToastVisuals
import com.hitbosss.presentation.designsystem.hbTestImageLoader
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.HbWindow
import com.hitbosss.presentation.feature.hit.OwnHitActionsSheets
import com.hitbosss.presentation.feature.hit.OwnHitActionsUiState
import com.hitbosss.presentation.feature.hit.toOwnHitTarget
import com.hitbosss.presentation.navigation.MainScaffold
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Mi ficha (Perfil/Flujo 01 y 04, marco x520 de 390 de ancho) en el shell con la barra (Perfil seleccionado), con los
 * insets del Figma Android (barra de estado de 40 y zona de gestos de 16), en claro y en oscuro, con los datos del Figma
 * sin StreetHIT (B3; totales con la regla de Official, B34): 01.1 Resumen en KG, 01.2 en HP, 04.1 (el mismo punto de
 * partida, para tocar el engranaje), la ficha entera en un lienzo alto (el marco del Figma mide 1.510 sin la barra) y
 * los estados sin dibujo (B6, Q6): cargando, error y sin marcas. La foto es la sintética de los tests. El perfil de otro
 * competidor está en [OtherProfileScreenshotTest].
 *
 * F6.2b: pestaña Hits (01.3 Todos, entera en un lienzo alto; 01.4 En ranking; 01.5 Superados; 01.6 la hoja de filtro;
 * 01.7 con CrossHIT; 01.8 usuario nuevo; 01.9 CrossHIT sin Hits; cargando y error) y Progreso (02.1, entera; cargando y
 * sin marcas), con los Hits del Figma sin StreetHIT y la foto sintética como fotograma.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ProfileScreenshotTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Before
    fun setUpCoil() = Coil.setImageLoader(hbTestImageLoader(ApplicationProvider.getApplicationContext()))

    @After
    fun resetCoil() = Coil.reset()

    private val user = ProfileFixtures.user().let { it.copy(ref = it.ref.copy(profilePic = HbTestImages.PHOTO)) }
    private val loaded = ProfileUiState(content = ProfileContent.Loaded(ProfileFixtures.data(user)))
    private val error = UiError(title = "Algo ha fallado", message = "Inténtalo de nuevo en unos segundos.")

    /** «Menú · Hit» y su Dialog (Perfil · Flujos 11–13), encima de la ficha; el menú, sobre la miniatura real. */
    private var own by mutableStateOf<OwnHitActionsUiState?>(null)

    /**
     * @param toast Toast de éxito abierto (11.3, 12.4, 13.3), con la acción [toastAction] si la tiene («Deshacer», 11.3).
     * @param menuOn descripción de la miniatura que se mantiene pulsada: [ownState] recibe sus límites en la ventana.
     */
    private fun capture(
        state: ProfileUiState,
        sheet: Boolean = false,
        tab: HbMainTab = HbMainTab.Profile,
        @StringRes toast: Int? = null,
        @StringRes toastAction: Int? = null,
        menuOn: String? = null,
        ownState: ((IntRect?) -> OwnHitActionsUiState)? = null,
    ) {
        compose.runOnUiThread { WindowCompat.setDecorFitsSystemWindows(compose.activity.window, false) }
        compose.setContent {
            HbTheme {
                HbWindow {
                    val host = remember { SnackbarHostState() }
                    if (toast != null) {
                        val message = stringResource(toast)
                        val action = toastAction?.let { stringResource(it) }
                        LaunchedEffect(Unit) {
                            host.showSnackbar(
                                HbToastVisuals(HbToastType.Success, message, action, duration = SnackbarDuration.Indefinite),
                            )
                        }
                    }
                    MainScaffold(
                        selectedTab = tab,
                        onSelectTab = {},
                        showUploadHit = false,
                        onUploadHit = {},
                        toastHostState = host,
                    ) {
                        ProfileScreen(state = state, onAction = {})
                        own?.let { OwnHitActionsSheets(state = it, onAction = {}) }
                    }
                }
            }
        }
        compose.runOnUiThread {
            val decor = compose.activity.window.decorView
            val density = decor.resources.displayMetrics.density
            val insets = WindowInsetsCompat.Builder()
                .setInsets(WindowInsetsCompat.Type.statusBars(), Insets.of(0, (40 * density).toInt(), 0, 0))
                .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, 0, (16 * density).toInt()))
                .build()
            ViewCompat.dispatchApplyWindowInsets(decor, insets)
        }
        compose.mainClock.advanceTimeBy(2_000)
        compose.waitForIdle()
        if (ownState != null) {
            val anchor = menuOn?.let { compose.onNodeWithContentDescription(it).fetchSemanticsNode().boundsInWindow.roundToIntRect() }
            own = ownState(anchor)
            compose.mainClock.advanceTimeBy(1_000)
            compose.waitForIdle()
        }
        if (sheet || ownState != null) captureScreenRoboImage() else compose.onRoot().captureRoboImage()
    }

    // 01.1 apilada (sin dibujo; F6.fix-1): mi ficha abierta desde el ranking, con flecha atrás y la barra en Ranking
    // (lo que pinta `AppShell` en `Routes.UserProfile`, AppShellTest).

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun apiladaEnRanking() = capture(loaded.copy(stacked = true, origin = ProfileOrigin.Ranking), tab = HbMainTab.Ranking)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun apiladaEnRankingOscuro() =
        capture(loaded.copy(stacked = true, origin = ProfileOrigin.Ranking), tab = HbMainTab.Ranking)

    // 01.1

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun resumenKg() = capture(loaded)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun resumenKgOscuro() = capture(loaded)

    /** La ficha entera: el marco PRF-01.1 mide 1.510 hasta la barra; con ella, 1.600. */
    @Test
    @Config(qualifiers = "es-rES-w390dp-h1600dp-xxhdpi")
    fun resumenKgEntera() = capture(loaded)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h1600dp-night-xxhdpi")
    fun resumenKgEnteraOscuro() = capture(loaded)

    // Letra del sistema al 130 % (F9.2): nada cortado.

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi", fontScale = 1.3f)
    fun resumenKg130() = capture(loaded)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h2100dp-xxhdpi", fontScale = 1.3f)
    fun resumenKgEntera130() = capture(loaded)

    // 01.2

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun resumenHp() = capture(loaded.copy(statsMode = ProfileStatsMode.HitPoints))

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun resumenHpOscuro() = capture(loaded.copy(statsMode = ProfileStatsMode.HitPoints))

    // Ajustes 04.8: con 4 redes caben en una fila.

    private val fourSocials = ProfileUiState(
        content = ProfileContent.Loaded(ProfileFixtures.data(user.copy(socialNetworks = ProfileFixtures.fourSocials))),
    )

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun cuatroRedes() = capture(fourSocials)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun cuatroRedesOscuro() = capture(fourSocials)

    // 04.1 (el punto de partida de Ir a Ajustes: la misma ficha)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun irAAjustes() = capture(loaded)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun irAAjustesOscuro() = capture(loaded)

    // Sin dibujo (B6, Q6)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun cargando() = capture(ProfileUiState())

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun cargandoOscuro() = capture(ProfileUiState())

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun error() = capture(ProfileUiState(content = ProfileContent.Error(error)))

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun errorOscuro() = capture(ProfileUiState(content = ProfileContent.Error(error)))

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun sinConexion() = capture(ProfileUiState(content = ProfileContent.Error(error.copy(offline = true))))

    private val newUser = ProfileFixtures.user(bests = emptyList()).let {
        it.copy(ref = it.ref.copy(countryCode = null), height = null, socialNetworks = emptyList())
    }
    private val empty = ProfileUiState(content = ProfileContent.Loaded(ProfileFixtures.data(newUser, positions = emptyMap())))

    @Test
    @Config(qualifiers = "es-rES-w390dp-h1600dp-xxhdpi")
    fun sinMarcas() = capture(empty)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h1600dp-night-xxhdpi")
    fun sinMarcasOscuro() = capture(empty)

    // F6.2b · Hits

    private val hitsData = HitsData(
        ranked = ProfileFixtures.rankedHits(HbTestImages.PHOTO),
        rankedCount = 6,
        beaten = ProfileFixtures.beatenHits(HbTestImages.PHOTO),
        beatenCount = 3,
        beatenNextOffset = 3,
        beatenServerTotal = 3,
        sportCounts = mapOf(Sport.Powerlifting to 8, Sport.Crossfit to 4),
    )
    private val hits = loaded.copy(tab = ProfileTab.Hits, hits = HitsContent.Loaded(hitsData))
    private val crossfit = hits.copy(
        sportFilter = setOf(Sport.Crossfit),
        hits = HitsContent.Loaded(
            hitsData.copy(
                ranked = hitsData.ranked.filter { it.sport == Sport.Crossfit },
                rankedCount = 2,
                beaten = emptyList(),
                beatenCount = 0,
            ),
        ),
    )
    private val newUserHits = loaded.copy(
        tab = ProfileTab.Hits,
        hits = HitsContent.Loaded(hitsData.copy(ranked = emptyList(), rankedCount = 0, beaten = emptyList(), beatenCount = 0, sportCounts = emptyMap())),
    )
    private val noResults = hits.copy(
        sportFilter = setOf(Sport.Crossfit),
        hits = HitsContent.Loaded(hitsData.copy(sportCounts = mapOf(Sport.Powerlifting to 8, Sport.Crossfit to 0))),
    )

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun hitsTodos() = capture(hits)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun hitsTodosOscuro() = capture(hits)

    /** 01.3 entera (el marco mide 1.430 hasta la barra). */
    @Test
    @Config(qualifiers = "es-rES-w390dp-h1520dp-xxhdpi")
    fun hitsTodosEntera() = capture(hits)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h1520dp-night-xxhdpi")
    fun hitsTodosEnteraOscuro() = capture(hits)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun hitsEnRanking() = capture(hits.copy(hitsChip = HitsChip.Ranked))

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun hitsEnRankingOscuro() = capture(hits.copy(hitsChip = HitsChip.Ranked))

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun hitsSuperados() = capture(hits.copy(hitsChip = HitsChip.Beaten))

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun hitsSuperadosOscuro() = capture(hits.copy(hitsChip = HitsChip.Beaten))

    // Perfil · Flujos 11–13 (Mis Hits): «Menú · Hit» sobre «Press banca» en Superados (11.2, 12.1, 13.1), el Dialog de
    // eliminar (13.2: tu Sentadilla de 205 kg, superada; y la que cuenta en el ranking) y los Toast (11.3, 12.4, 13.3).

    private val beaten = hits.copy(hitsChip = HitsChip.Beaten)
    private val bench = "Press banca, 140 KG, 18 may 2026, Superado"
    private fun menuOn(hitId: Int, hidden: Boolean = false): (IntRect?) -> OwnHitActionsUiState = { anchor ->
        val hit = ProfileFixtures.beatenHits().first { it.hitId == hitId }.copy(isHidden = hidden)
        OwnHitActionsUiState(menu = hit.toOwnHitTarget(), menuAnchor = anchor)
    }
    private fun deleting(ranked: Boolean): (IntRect?) -> OwnHitActionsUiState = {
        OwnHitActionsUiState(confirmDelete = ProfileFixtures.beatenHits().first().toOwnHitTarget().copy(ranked = ranked))
    }

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun menuHit() = capture(beaten, menuOn = bench, ownState = menuOn(12))

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun menuHitOscuro() = capture(beaten, menuOn = bench, ownState = menuOn(12))

    /** Un archivado (contexto Archivados de la ficha; aquí, sobre la misma miniatura). */
    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun menuHitArchivado() = capture(beaten, menuOn = bench, ownState = menuOn(12, hidden = true))

    /** La tercera columna: el menú se pega al margen derecho. */
    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun menuHitTerceraColumna() =
        capture(beaten, menuOn = "Peso muerto, 250 KG, 11 may 2026, Superado", ownState = menuOn(13))

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun eliminarHit() = capture(beaten, ownState = deleting(ranked = false))

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun eliminarHitOscuro() = capture(beaten, ownState = deleting(ranked = false))

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun eliminarHitEnRanking() = capture(beaten, ownState = deleting(ranked = true))

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun hitArchivado() = capture(beaten, toast = R.string.hit_own_archived, toastAction = R.string.hit_own_undo)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun hitArchivadoOscuro() = capture(beaten, toast = R.string.hit_own_archived, toastAction = R.string.hit_own_undo)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun inicioGuardado() = capture(beaten, toast = R.string.hit_edit_start_saved)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun hitEliminado() = capture(beaten, toast = R.string.hit_own_deleted)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun hitEliminadoOscuro() = capture(beaten, toast = R.string.hit_own_deleted)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun hitsHojaFiltro() = capture(hits.copy(filterDraft = setOf(Sport.Crossfit)), sheet = true)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun hitsHojaFiltroOscuro() = capture(hits.copy(filterDraft = setOf(Sport.Crossfit)), sheet = true)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun hitsConFiltro() = capture(crossfit)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun hitsConFiltroOscuro() = capture(crossfit)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun hitsUsuarioNuevo() = capture(newUserHits)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun hitsUsuarioNuevoOscuro() = capture(newUserHits)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun hitsSinResultados() = capture(noResults)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun hitsSinResultadosOscuro() = capture(noResults)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun hitsCargando() = capture(loaded.copy(tab = ProfileTab.Hits, hits = HitsContent.Loading))

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun hitsCargandoOscuro() = capture(loaded.copy(tab = ProfileTab.Hits, hits = HitsContent.Loading))

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun hitsError() = capture(loaded.copy(tab = ProfileTab.Hits, hits = HitsContent.Error(error.copy(offline = true))))

    // F6.2b · Progreso

    private val progress = loaded.copy(tab = ProfileTab.Progress, progress = ProgressContent.Loaded(ProfileFixtures.progressItems))

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun progreso() = capture(progress)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun progresoOscuro() = capture(progress)

    /** 02.1 entera (con StreetHIT el marco mide 1.380 hasta la barra; sin él, menos). */
    @Test
    @Config(qualifiers = "es-rES-w390dp-h1400dp-xxhdpi")
    fun progresoEntera() = capture(progress)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h1400dp-night-xxhdpi")
    fun progresoEnteraOscuro() = capture(progress)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun progresoCargando() = capture(loaded.copy(tab = ProfileTab.Progress, progress = ProgressContent.Loading))

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
    fun progresoSinMarcas() = capture(loaded.copy(tab = ProfileTab.Progress, progress = ProgressContent.Loaded(emptyList())))

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun progresoSinMarcasOscuro() = capture(loaded.copy(tab = ProfileTab.Progress, progress = ProgressContent.Loaded(emptyList())))
}
