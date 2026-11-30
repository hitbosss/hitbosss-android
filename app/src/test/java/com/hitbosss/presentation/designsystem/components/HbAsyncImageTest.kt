package com.hitbosss.presentation.designsystem.components

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.ObserverHandle
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import coil.Coil
import coil.compose.AsyncImage
import com.hitbosss.presentation.designsystem.HbTestImages
import com.hitbosss.presentation.designsystem.hbTestImageLoader
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.rules.TestRule
import org.junit.runner.Description
import org.junit.runner.RunWith
import org.junit.runners.model.Statement
import org.robolectric.annotation.Config

/**
 * F15.19: cierre «Unsupported concurrent change during composition» al componerse una fila con foto del Ranking durante
 * la transición a Subir Hit. Se reproduce lo que pasa en el móvil:
 * 1. En la medida, algo escribe estado global ([trigger]: en la app, las animaciones de la transición) y justo después
 *    se compone contenido nuevo en esa medida (una fila de la `LazyColumn`; aquí, un `BoxWithConstraints`).
 * 2. Al abrir el snapshot de esa composición, Compose reparte los avisos de lo escrito en 1 y un observador escribe
 *    estado compartido ([shared]: en la app, el `SeekableTransitionState` de NavHost) en el global.
 * 3. Dentro de la composición, el `AsyncImage` de Coil 2.7 lanza en línea un `snapshotFlow`, que al registrarse reparte
 *    otra vez los avisos, ahora desde dentro del snapshot de la composición: el observador vuelve a escribir [shared], esta
 *    vez dentro. Al aplicar la composición, [shared] cambió dentro y fuera: Compose lanza la excepción.
 */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
class HbAsyncImageTest {

    private val compose = createAndroidComposeRule<ComponentActivity>()
    private val crash = ExpectedCompositionCrash()

    // El cierre de Compose sale de la regla de Compose (al terminar la prueba), no del cuerpo: se espera por fuera.
    @get:Rule
    val rules: RuleChain = RuleChain.outerRule(crash).around(compose)

    private val trigger = mutableIntStateOf(0)
    private val shared = mutableIntStateOf(0)
    private var writesLeft = 0
    private var writes = 0
    private lateinit var observer: ObserverHandle

    @Before
    fun setUp() {
        Coil.setImageLoader(hbTestImageLoader(ApplicationProvider.getApplicationContext()))
        // Escribe en [shared] un valor nuevo cada vez que le avisan de [trigger] o de [shared], como el observador de la
        // transición (con el mismo valor dentro y fuera Compose no ve conflicto); con tope para que el aviso de su
        // propia escritura no lo haga seguir sin fin.
        observer = Snapshot.registerApplyObserver { changed, _ ->
            if (writesLeft > 0 && (trigger in changed || shared in changed)) {
                writesLeft--
                shared.intValue = ++writes
            }
        }
    }

    @After
    fun tearDown() {
        observer.dispose()
        Coil.reset()
    }

    /**
     * Monta [image] en una composición hecha durante la medida (el contenido de un `BoxWithConstraints`), con una
     * escritura global en esa misma medida justo antes.
     */
    @Suppress("UnusedBoxWithConstraintsScope")
    private fun composeDuringMeasure(image: @Composable () -> Unit) {
        var show by mutableStateOf(false)
        var firstMeasure = true
        compose.setContent {
            if (show) {
                BoxWithConstraints(
                    Modifier
                        .layout { measurable, constraints ->
                            if (firstMeasure) {
                                firstMeasure = false
                                writesLeft = 2
                                // Sin leerlo: si la medida dependiera de [trigger], escribirlo la volvería a lanzar.
                                Snapshot.withoutReadObservation { trigger.intValue++ }
                            }
                            val placeable = measurable.measure(constraints)
                            layout(placeable.width, placeable.height) { placeable.place(0, 0) }
                        }
                        .size(40.dp),
                ) { image() }
            }
        }
        compose.waitForIdle()
        compose.runOnIdle { show = true }
        compose.waitForIdle()
    }

    @Test
    fun coilAsyncImage_reproducesTheCrash() {
        // Control: con el AsyncImage de coil-compose 2.7 el escenario da el cierre del móvil.
        crash.expected = true
        composeDuringMeasure {
            AsyncImage(HbTestImages.LOADING, contentDescription = null, modifier = Modifier.fillMaxSize())
        }
    }

    @Test
    fun hbAsyncImage_doesNotNotifyFromInsideTheComposition() {
        // Lo mismo con HbAsyncImage: nada reparte avisos desde dentro de la composición y se aplica sin conflicto.
        composeDuringMeasure {
            HbAsyncImage(HbTestImages.LOADING, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        }
        assertTrue("el observador no llegó a escribir: el escenario no se montó", writes >= 1)
    }

    @Test
    fun hbAsyncImage_reportsSuccessAndError() {
        val events = mutableListOf<String>()
        compose.setContent {
            Box(Modifier.size(40.dp)) {
                HbAsyncImage(
                    HbTestImages.PHOTO_CACHED,
                    onLoading = { events += "loading" },
                    onSuccess = { fromMemoryCache -> events += "success:$fromMemoryCache" },
                    onError = { events += "error" },
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Box(Modifier.size(40.dp)) {
                HbAsyncImage(HbTestImages.BROKEN, onError = { events += "broken" }, modifier = Modifier.fillMaxSize())
            }
        }
        compose.waitForIdle()
        assertEquals(listOf("loading", "success:true", "broken"), events)
    }
}

/** Con [expected], la prueba tiene que acabar con el cierre «Unsupported concurrent change during composition». */
private class ExpectedCompositionCrash : TestRule {
    var expected = false

    override fun apply(base: Statement, description: Description) = object : Statement() {
        override fun evaluate() {
            try {
                base.evaluate()
            } catch (error: IllegalStateException) {
                if (expected && error.message.orEmpty().startsWith("Unsupported concurrent change")) return
                throw error
            }
            if (expected) throw AssertionError("se esperaba el cierre por cambio concurrente durante la composición")
        }
    }
}
