package com.hitbosss.presentation.feature.upload

import android.content.Context
import androidx.lifecycle.viewModelScope
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.WorkManager
import androidx.work.testing.WorkManagerTestInitHelper
import com.hitbosss.core.deeplink.AppLink
import com.hitbosss.core.network.ConnectivityObserver
import com.hitbosss.core.upload.PendingHit
import com.hitbosss.core.upload.PendingHitState
import com.hitbosss.core.upload.PendingHitStore
import com.hitbosss.core.upload.UploadActivity
import com.hitbosss.core.upload.UploadScheduler
import com.hitbosss.data.remote.dto.v2.HitDetailDto
import com.hitbosss.data.remote.dto.v2.HitUserDto
import com.hitbosss.data.remote.dto.v2.WeightDto
import com.hitbosss.domain.model.AuthUser
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.HitDetail
import com.hitbosss.domain.model.HitStatus
import com.hitbosss.domain.model.HitUser
import com.hitbosss.domain.model.Level
import com.hitbosss.domain.model.LoadPart
import com.hitbosss.domain.model.MeasureSystem
import com.hitbosss.domain.model.ReportReason
import com.hitbosss.domain.model.Segments
import com.hitbosss.domain.model.Sport
import com.hitbosss.domain.model.UserRef
import com.hitbosss.domain.model.Weight
import com.hitbosss.domain.model.WeightUnit
import com.hitbosss.domain.repository.AuthRepository
import com.hitbosss.domain.repository.HitRepository
import com.hitbosss.testing.UploadTestKit
import java.io.File
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.concurrent.CopyOnWriteArrayList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * La subida vista desde la app (F5.6): chip de la subida en curso (UPL-09.7/09.8), avisos de pausa, error y cancelada
 * (UPL-09.A2–A4) y modal «Hit publicado» (UPL-09.9): sale una sola vez, también si se publicó con la app fuera, no
 * encima de la cámara, desde «Ver Hit» de la notificación, y con los datos que falten ocultos (B17).
 *
 * El almacén es el real (Robolectric) y emite desde `Dispatchers.IO`: se espera al estado con un tope de tiempo.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class UploadStatusViewModelTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val store = PendingHitStore(context)
    private lateinit var workManager: WorkManager
    private val activity = MutableStateFlow<UploadActivity?>(null)
    private val online = MutableStateFlow(true)
    private val viewModels = CopyOnWriteArrayList<UploadStatusViewModel>()
    private var uid: String? = UploadTestKit.UID
    private val hits = FakeHits()
    private val scope = CoroutineScope(Dispatchers.Unconfined)

    /** Reloj virtual de la cuenta atrás: el dispatcher donde corre y la hora salen del mismo planificador. */
    private val timeScheduler = TestCoroutineScheduler()
    private val timer = StandardTestDispatcher(timeScheduler)
    private val clock = object : Clock() {
        override fun millis() = now()
        override fun instant(): Instant = Instant.ofEpochMilli(millis())
        override fun getZone(): ZoneId = ZoneOffset.UTC
        override fun withZone(zone: ZoneId?): Clock = this
    }

    private fun now() = BASE_TIME_MS + timeScheduler.currentTime

    /** No queda ninguna cuenta atrás programada: correr todo lo pendiente no mueve el reloj virtual. */
    private fun assertNoTimerPending() {
        val before = timeScheduler.currentTime
        timeScheduler.advanceUntilIdle()
        assertEquals(before, timeScheduler.currentTime)
    }

    /** Avanza el reloj virtual [ms] y corre lo que toque en ese instante. */
    private fun tick(ms: Long) {
        timeScheduler.advanceTimeBy(ms)
        timeScheduler.runCurrent()
    }
    private val jobs = mutableListOf<Job>()

    private val scheduler by lazy {
        object : UploadScheduler(workManager, UploadTestKit.pipeline(store, "http://localhost:9/api/"), store) {
            override fun observeActivity(): Flow<UploadActivity?> = activity
        }
    }

    private val auth = object : AuthRepository {
        override fun currentUser() = uid?.let { AuthUser(it, null, null, null) }
        override suspend fun signInWithEmailPassword(email: String, password: String) = error("no")
        override suspend fun createUserWithEmailPassword(email: String, password: String) = error("no")
        override suspend fun sendPasswordReset(email: String) = error("no")
        override suspend fun signInWithGoogle(googleIdToken: String) = error("no")
        override fun signOut() = Unit
    }

    private class FakeHits : HitRepository {
        var hit: Result<HitDetail> = Result.failure(IllegalStateException("sin red"))
        val gets = mutableListOf<Int>()
        override suspend fun getHit(hitId: Int, unit: MeasureSystem?): Result<HitDetail> {
            gets += hitId
            return hit
        }
        override suspend fun getLastLoad(exercise: ExerciseId, unit: MeasureSystem?): Result<List<LoadPart>?> = error("no usado")
        override suspend fun reportHit(hitId: Int, reason: ReportReason, comment: String?): Result<Unit> = error("no usado")
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        WorkManagerTestInitHelper.initializeTestWorkManager(context)
        workManager = WorkManager.getInstance(context)
        File(context.filesDir, PendingHitStore.DIR).deleteRecursively()
    }

    @After
    fun tearDown() {
        jobs.forEach { it.cancel() }
        // Sin esto, viewModelScope sigue vivo y un bloque en IO que vuelve a Main al terminar choca con resetMain():
        // «Dispatchers.Main is used concurrently with setting it». Cancelar no basta: hay que esperar a que acabe.
        // La cuenta atrás corre en el planificador virtual: para que su cancelación termine, hay que hacerlo avanzar.
        runBlocking {
            withTimeout(TIMEOUT_MS) {
                viewModels.forEach { vm ->
                    val job = vm.viewModelScope.coroutineContext.job
                    job.cancel()
                    while (!job.isCompleted) {
                        timeScheduler.advanceUntilIdle()
                        kotlinx.coroutines.delay(10)
                    }
                    job.join()
                }
            }
        }
        Dispatchers.resetMain()
        WorkManagerTestInitHelper.closeWorkDatabase()
        File(context.filesDir, PendingHitStore.DIR).deleteRecursively()
    }

    // ── Datos ──────────────────────────────────────────────────────────────────────────────────────────────────

    private fun detail(
        hitId: Int = 812,
        position: Int? = 9,
        previousPosition: Int? = 16,
        improvement: Double? = 7.5,
        improvementHitPoints: Double? = null,
        hitPoints: Double? = 96.4,
        levelWeight: String? = "elite",
        levelHitPoints: String? = "advanced",
    ) = HitDetailDto(
        hitId = hitId,
        status = "published",
        user = HitUserDto(id = "u-marcos", username = "marcos_vidal", profilePic = null),
        sport = "powerlifting",
        exercise = "squat",
        position = position,
        previousPosition = previousPosition,
        improvement = improvement?.let { WeightDto(it, "kg") },
        improvementHitPoints = improvementHitPoints,
        total = WeightDto(180.0, "kg"),
        hitPoints = hitPoints,
        levelWeight = levelWeight,
        levelHitPoints = levelHitPoints,
        isOwn = true,
    )

    private fun stored(
        id: String = UploadTestKit.ID,
        state: PendingHitState,
        published: HitDetailDto? = null,
        owner: String = UploadTestKit.UID,
        updatedAt: Long = 1_700_000_000L,
    ): PendingHit {
        val hit = UploadTestKit.prepared(state, hitId = published?.hitId).copy(
            clientHitId = id,
            uid = owner,
            published = published,
        )
        store.create(hit, File(context.cacheDir, "v-$id.mp4").apply { writeBytes(ByteArray(16)) })
        store.clock = { updatedAt }
        store.save(store.get(id)!!)
        return hit
    }

    private fun setState(id: String, state: PendingHitState) {
        store.update(id) { it.copy(state = state) }
    }

    private fun viewModel(): Pair<UploadStatusViewModel, MutableList<UploadStatusEvent>> {
        val vm = UploadStatusViewModel(store, scheduler, ConnectivityObserver(online), auth, hits, clock, timer)
        viewModels += vm
        val events = CopyOnWriteArrayList<UploadStatusEvent>()
        jobs += scope.launch { vm.events.collect { events += it } }
        jobs += scope.launch { vm.state.collect {} }
        return vm to events
    }

    /**
     * Espera a un estado. Corre lo que esté en el instante actual del reloj virtual (sin avanzarlo): al cambiar de
     * estado, `flatMapLatest` espera a que acabe la cuenta atrás anterior, que vive en ese planificador.
     */
    private fun UploadStatusViewModel.awaitState(predicate: (UploadStatusUiState) -> Boolean): UploadStatusUiState =
        runBlocking {
            withTimeout(TIMEOUT_MS) {
                timeScheduler.runCurrent()
                while (!predicate(state.value)) {
                    kotlinx.coroutines.delay(10)
                    timeScheduler.runCurrent()
                }
                state.value
            }
        }

    private fun awaitTrue(condition: () -> Boolean) = runBlocking {
        withTimeout(TIMEOUT_MS) { while (!condition()) kotlinx.coroutines.delay(10) }
    }

    /** Da tiempo a que el almacén emita (desde `Dispatchers.IO`) antes de comprobar que algo **no** ha pasado. */
    private fun settle() = Thread.sleep(SETTLE_MS)

    // ── Sesión caducada (Login/Flujo 10.3) ───────────────────────────────────────────────────────────────────────

    /**
     * Con la sesión caducada la pasada se salta (sin sesión) y el Hit queda activo sin trabajo; al volver a entrar con
     * la misma cuenta (en el mismo proceso) se vuelve a encolar.
     */
    @Test
    fun `al volver a entrar tras salir de la app se recoge el Hit que se quedo sin trabajo`() {
        val (vm, _) = viewModel()
        vm.onLocationChanged(inApp = true, modalAllowed = true)
        settle()
        stored(state = PendingHitState.Uploading)
        val work = { workManager.getWorkInfosForUniqueWork(UploadScheduler.workName(UploadTestKit.ID)).get() }

        vm.onLocationChanged(inApp = true, modalAllowed = true) // misma cuenta, sin salir: no se repite el barrido
        settle()
        assertTrue(work().isEmpty())

        vm.onLocationChanged(inApp = false, modalAllowed = false) // Iniciar sesión
        vm.onLocationChanged(inApp = true, modalAllowed = true)

        awaitTrue { work().isNotEmpty() }
    }

    // ── Hit publicado ─────────────────────────────────────────────────────────────────────────────────────────

    @Test
    fun `el publicado con la app fuera sale al volver a la app con los datos del HitDetail guardado`() {
        stored(state = PendingHitState.Published, published = detail())
        val (vm, _) = viewModel()

        // En el splash (o fuera de la app) no se enseña.
        vm.onLocationChanged(inApp = false, modalAllowed = true)
        settle()
        assertNull(vm.state.value.published)

        vm.onLocationChanged(inApp = true, modalAllowed = true)
        val hit = vm.awaitState { it.published != null }.published!!
        assertEquals(UploadTestKit.ID, hit.clientHitId)
        assertEquals(812, hit.hitId)
        assertEquals("marcos_vidal", hit.username)
        assertEquals(Sport.Powerlifting, hit.sport)
        assertEquals(ExerciseId.Squat, hit.exercise)
        assertEquals(Weight(180.0, WeightUnit.Kg), hit.total)
        assertEquals(Weight(7.5, WeightUnit.Kg), hit.improvement)
        assertTrue(hit.personalBest)
        assertEquals(9, hit.position)
        assertEquals(16, hit.previousPosition)
        assertEquals(96.4, hit.hitPoints!!, 0.0)
        // P4: el nivel de peso; el de HitPoints solo si no hay.
        assertEquals(Level.Elite, hit.level)
    }

    @Test
    fun `el modal sale una sola vez - al cerrarlo se borra su copia y no vuelve ni con otro ViewModel`() {
        stored(state = PendingHitState.Published, published = detail())
        val (vm, events) = viewModel()
        vm.onLocationChanged(inApp = true, modalAllowed = true)
        vm.awaitState { it.published != null }

        vm.onPublishedClosed(viewRanking = true)

        assertNull(vm.state.value.published)
        awaitTrue { store.get(UploadTestKit.ID) == null }
        awaitTrue { events.isNotEmpty() }
        assertEquals(listOf(UploadStatusEvent.ShowRanking(Sport.Powerlifting, ExerciseId.Squat)), events)
        // Lo que tarde el almacén en emitir el borrado no lo vuelve a sacar.
        settle()
        assertNull(vm.state.value.published)

        // La app vuelve a abrirse (otro ViewModel): ya no hay nada que enseñar.
        val (again, _) = viewModel()
        again.onLocationChanged(inApp = true, modalAllowed = true)
        settle()
        assertNull(again.state.value.published)
    }

    @Test
    fun `atras cierra sin llevar al ranking`() {
        stored(state = PendingHitState.Published, published = detail())
        val (vm, events) = viewModel()
        vm.onLocationChanged(inApp = true, modalAllowed = true)
        vm.awaitState { it.published != null }

        vm.onPublishedClosed(viewRanking = false)

        awaitTrue { store.get(UploadTestKit.ID) == null }
        settle()
        assertNull(vm.state.value.published)
        assertTrue(events.isEmpty())
    }

    @Test
    fun `publicado mientras la app esta abierta aparece al momento y no encima de la camara`() {
        stored(state = PendingHitState.Completing)
        val (vm, _) = viewModel()
        vm.onLocationChanged(inApp = true, modalAllowed = false)
        settle()

        store.update(UploadTestKit.ID) { it.copy(state = PendingHitState.Published, published = detail()) }
        settle()
        assertNull(vm.state.value.published)

        vm.onLocationChanged(inApp = true, modalAllowed = true)
        assertEquals(812, vm.awaitState { it.published != null }.published!!.hitId)
    }

    @Test
    fun `dos publicados salen de uno en uno, el mas antiguo primero`() {
        stored(id = "B", state = PendingHitState.Published, published = detail(hitId = 2), updatedAt = 2_000)
        stored(id = "A", state = PendingHitState.Published, published = detail(hitId = 1), updatedAt = 1_000)
        val (vm, _) = viewModel()
        vm.onLocationChanged(inApp = true, modalAllowed = true)

        assertEquals(1, vm.awaitState { it.published != null }.published!!.hitId)
        vm.onPublishedClosed(viewRanking = false)
        assertEquals(2, vm.awaitState { it.published != null }.published!!.hitId)
    }

    @Test
    fun `datos nulos - sin puesto, sin mejora, sin HitPoints ni nivel se ocultan (B17)`() {
        stored(
            state = PendingHitState.Published,
            published = detail(
                position = null,
                previousPosition = 16,
                improvement = null,
                hitPoints = null,
                levelWeight = null,
                levelHitPoints = null,
            ),
        )
        val (vm, _) = viewModel()
        vm.onLocationChanged(inApp = true, modalAllowed = true)

        val hit = vm.awaitState { it.published != null }.published!!
        assertNull(hit.position)
        // Sin puesto no hay «desde #16».
        assertNull(hit.previousPosition)
        assertNull(hit.improvement)
        assertFalse(hit.personalBest)
        assertNull(hit.hitPoints)
        assertNull(hit.level)
    }

    /** F15.18: «Nueva marca personal» = en el ranking y mejora en peso o en HitPoints (`improvementHitPoints`). */
    @Test
    fun `mas HitPoints sin mas peso es marca personal, sin el tag de la mejora`() {
        stored(state = PendingHitState.Published, published = detail(improvement = 0.0, improvementHitPoints = 4.65))
        val (vm, _) = viewModel()
        vm.onLocationChanged(inApp = true, modalAllowed = true)

        val hit = vm.awaitState { it.published != null }.published!!
        assertTrue(hit.personalBest)
        assertNull(hit.improvement)
    }

    @Test
    fun `sin puesto no es marca personal aunque mejore`() {
        stored(
            state = PendingHitState.Published,
            published = detail(position = null, improvement = 7.5, improvementHitPoints = 4.65),
        )
        val (vm, _) = viewModel()
        vm.onLocationChanged(inApp = true, modalAllowed = true)

        assertFalse(vm.awaitState { it.published != null }.published!!.personalBest)
    }

    @Test
    fun `una mejora de 0 no es marca personal y un puesto que no sube no lleva el desde`() {
        stored(
            state = PendingHitState.Published,
            published = detail(improvement = 0.0, position = 9, previousPosition = 9, levelWeight = null),
        )
        val (vm, _) = viewModel()
        vm.onLocationChanged(inApp = true, modalAllowed = true)

        val hit = vm.awaitState { it.published != null }.published!!
        assertNull(hit.improvement)
        assertFalse(hit.personalBest)
        assertNull(hit.previousPosition)
        // Sin nivel de peso, el de HitPoints.
        assertEquals(Level.Advanced, hit.level)
    }

    @Test
    fun `un publicado sin HitDetail guardado no saca modal y se limpia su copia`() {
        stored(state = PendingHitState.Published, published = null)
        val (vm, _) = viewModel()
        vm.onLocationChanged(inApp = true, modalAllowed = true)

        awaitTrue { store.get(UploadTestKit.ID) == null }
        assertNull(vm.state.value.published)
    }

    @Test
    fun `los publicados de otra cuenta no salen`() {
        stored(state = PendingHitState.Published, published = detail(), owner = "otra-cuenta")
        val (vm, _) = viewModel()
        vm.onLocationChanged(inApp = true, modalAllowed = true)

        settle()
        assertNull(vm.state.value.published)
        assertNotNull(store.get(UploadTestKit.ID))
    }

    // ── «Ver Hit» de la notificación ──────────────────────────────────────────────────────────────────────────

    @Test
    fun `Ver Hit con la copia aun guardada abre su modal sin pedir nada`() {
        stored(state = PendingHitState.Published, published = detail())
        val (vm, _) = viewModel()
        vm.onLocationChanged(inApp = true, modalAllowed = true)

        vm.onOpenPublished(AppLink.PublishedHit(812, UploadTestKit.ID))

        assertEquals(812, vm.awaitState { it.published != null }.published!!.hitId)
        assertTrue(hits.gets.isEmpty())
    }

    @Test
    fun `Ver Hit ya visto pide el Hit y abre el modal si es del usuario`() {
        hits.hit = Result.success(domainHit(isOwn = true))
        val (vm, _) = viewModel()
        vm.onLocationChanged(inApp = true, modalAllowed = true)

        vm.onOpenPublished(AppLink.PublishedHit(812, UploadTestKit.ID))

        val hit = vm.awaitState { it.published != null }.published!!
        assertEquals(812, hit.hitId)
        assertNull(hit.clientHitId)
        assertEquals(listOf(812), hits.gets)
    }

    @Test
    fun `Ver Hit de un Hit ajeno o que no se puede leer abre Ver Hit`() {
        hits.hit = Result.success(domainHit(isOwn = false))
        val (vm, events) = viewModel()
        vm.onLocationChanged(inApp = true, modalAllowed = true)

        vm.onOpenPublished(AppLink.PublishedHit(812, null))

        awaitTrue { events.isNotEmpty() }
        assertEquals(listOf(UploadStatusEvent.OpenHit(812)), events.toList())
        assertNull(vm.state.value.published)
    }

    // ── Avisos ────────────────────────────────────────────────────────────────────────────────────────────────

    @Test
    fun `de subiendo a fallido avisa del error y a cancelado de la cancelacion, una vez cada uno`() {
        stored(id = "A", state = PendingHitState.Uploading)
        stored(id = "B", state = PendingHitState.Creating)
        val (vm, events) = viewModel()
        vm.onLocationChanged(inApp = true, modalAllowed = true)
        settle()

        setState("A", PendingHitState.Failed)
        awaitTrue { events.size == 1 }
        setState("B", PendingHitState.Cancelled)
        awaitTrue { events.size == 2 }
        // Otra escritura del mismo Hit fallido no repite el aviso.
        store.update("A") { it.copy(attempts = 9) }
        settle()

        assertEquals(listOf(UploadStatusEvent.Failed, UploadStatusEvent.Cancelled), events.toList())
    }

    @Test
    fun `lo que ya estaba fallido o cancelado al abrir la app no avisa`() {
        stored(id = "A", state = PendingHitState.Failed)
        stored(id = "B", state = PendingHitState.Cancelled)
        val (vm, events) = viewModel()
        vm.onLocationChanged(inApp = true, modalAllowed = true)

        settle()
        assertTrue(events.isEmpty())
    }

    // ── Chip ──────────────────────────────────────────────────────────────────────────────────────────────────

    @Test
    fun `el chip sigue el progreso, congela el ultimo al esperar y se pone negro sin red con un aviso por corte`() {
        val (vm, events) = viewModel()
        vm.onLocationChanged(inApp = true, modalAllowed = true)
        assertNull(vm.state.value.chip)

        activity.value = UploadActivity(running = true, progress = null)
        assertEquals(UploadChip(0f, waiting = false), vm.awaitState { it.chip != null }.chip)
        activity.value = UploadActivity(running = true, progress = 0.65f)
        assertEquals(UploadChip(0.65f, waiting = false), vm.awaitState { it.chip?.fraction == 0.65f }.chip)

        // Se va la red: WorkManager para el trabajo (sin progreso) y el chip se queda en el 65 %, negro.
        online.value = false
        activity.value = UploadActivity(running = false, progress = null)
        assertEquals(UploadChip(0.65f, waiting = true), vm.awaitState { it.chip?.waiting == true }.chip)
        awaitTrue { events.isNotEmpty() }
        online.value = true
        online.value = false
        awaitTrue { events.size == 2 }
        assertEquals(listOf(UploadStatusEvent.Paused, UploadStatusEvent.Paused), events.toList())

        activity.value = null
        assertNull(vm.awaitState { it.chip == null }.chip)
    }

    @Test
    fun `publicar sin red ensena el chip negro y el aviso de pausa`() {
        online.value = false
        val (vm, events) = viewModel()
        vm.onLocationChanged(inApp = true, modalAllowed = true)

        activity.value = UploadActivity(running = false, progress = null)

        assertEquals(UploadChip(0f, waiting = true), vm.awaitState { it.chip != null }.chip)
        awaitTrue { events.isNotEmpty() }
        assertEquals(listOf(UploadStatusEvent.Paused), events.toList())
    }

    @Test
    fun `esperando el reintento con red y hora conocida - Reintentando en, y la cuenta baja`() {
        val (vm, events) = viewModel()
        vm.onLocationChanged(inApp = true, modalAllowed = true)
        activity.value = UploadActivity(running = true, progress = 1f)
        vm.awaitState { it.chip?.fraction == 1f }

        activity.value = UploadActivity(running = false, progress = null, retrying = true, nextRunAt = now() + 45_000)
        timeScheduler.runCurrent()
        assertEquals(UploadChip(1f, waiting = false, retrying = true, retryInSeconds = 45), vm.state.value.chip)

        tick(1_000)
        assertEquals(44L, vm.state.value.chip!!.retryInSeconds)
        // Hacia arriba: con 43,5 s por delante aún dice 0:44.
        tick(500)
        assertEquals(44L, vm.state.value.chip!!.retryInSeconds)
        tick(500)
        assertEquals(43L, vm.state.value.chip!!.retryInSeconds)
        // Llega la hora y la pasada aún no ha arrancado: «Reintentando…», y la cuenta se acaba.
        tick(43_000)
        assertEquals(UploadChip(1f, waiting = false, retrying = true), vm.state.value.chip)
        assertNoTimerPending()
        assertTrue(events.isEmpty())
    }

    @Test
    fun `esperando el reintento sin saber cuando - Reintentando sin cuenta`() {
        val (vm, _) = viewModel()
        vm.onLocationChanged(inApp = true, modalAllowed = true)

        activity.value = UploadActivity(running = false, progress = null, retrying = true, nextRunAt = null)
        timeScheduler.runCurrent()

        assertEquals(UploadChip(0f, waiting = false, retrying = true), vm.awaitState { it.chip != null }.chip)
        assertNoTimerPending()
    }

    @Test
    fun `al arrancar la pasada vuelve el porcentaje y la cuenta anterior ya no emite`() {
        val (vm, _) = viewModel()
        val chips = CopyOnWriteArrayList<UploadChip?>()
        jobs += scope.launch { vm.state.collect { chips += it.chip } }
        vm.onLocationChanged(inApp = true, modalAllowed = true)
        activity.value = UploadActivity(running = false, progress = null, retrying = true, nextRunAt = now() + 30_000)
        timeScheduler.runCurrent()
        assertEquals(30L, vm.state.value.chip!!.retryInSeconds)
        tick(1_000)
        assertEquals(29L, vm.state.value.chip!!.retryInSeconds)

        activity.value = UploadActivity(running = true, progress = null)
        assertEquals(UploadChip(0f, waiting = false), vm.awaitState { it.chip?.retrying == false }.chip)
        activity.value = UploadActivity(running = true, progress = 0.4f)
        assertEquals(UploadChip(0.4f, waiting = false), vm.awaitState { it.chip?.fraction == 0.4f }.chip)
        val seen = chips.size

        // Ni el segundo siguiente ni los que quedaban: la cuenta se canceló y no queda nada programado.
        tick(1_000)
        assertNoTimerPending()
        assertEquals(seen, chips.size)
        assertEquals(UploadChip(0.4f, waiting = false), vm.state.value.chip)
    }

    @Test
    fun `sin red, aunque espere un reintento, es el chip negro de siempre con el aviso`() {
        val (vm, events) = viewModel()
        vm.onLocationChanged(inApp = true, modalAllowed = true)
        activity.value = UploadActivity(running = true, progress = 0.65f)
        vm.awaitState { it.chip?.fraction == 0.65f }

        online.value = false
        activity.value = UploadActivity(running = false, progress = null, retrying = true, nextRunAt = now() + 45_000)
        timeScheduler.runCurrent()

        assertEquals(UploadChip(0.65f, waiting = true), vm.awaitState { it.chip?.waiting == true }.chip)
        awaitTrue { events.isNotEmpty() }
        assertEquals(listOf(UploadStatusEvent.Paused), events.toList())
        // Sin cuenta atrás.
        assertNoTimerPending()
        tick(5_000)
        assertEquals(UploadChip(0.65f, waiting = true), vm.state.value.chip)
    }

    @Test
    fun `fuera de la app no hay chip ni aviso`() {
        online.value = false
        val (vm, events) = viewModel()
        vm.onLocationChanged(inApp = false, modalAllowed = false)

        activity.value = UploadActivity(running = false, progress = null)

        settle()
        assertNull(vm.state.value.chip)
        assertTrue(events.isEmpty())
    }

    private fun domainHit(isOwn: Boolean) = HitDetail(
        hitId = 812,
        status = HitStatus.Published,
        user = HitUser(UserRef("u-marcos", "marcos_vidal", null, "ES"), hitsCount = 4),
        sport = Sport.Powerlifting,
        exercise = ExerciseId.Squat,
        position = 9,
        previousPosition = 16,
        improvement = Weight(7.5, WeightUnit.Kg),
        total = Weight(180.0, WeightUnit.Kg),
        load = emptyList(),
        hitPoints = 96.4,
        levelWeight = Level.Elite,
        levelHitPoints = Level.Advanced,
        videoUrl = null,
        segments = Segments(0.0, 2.0, 2.0),
        performedAt = 1_700_000_000,
        publishedAt = 1_700_000_400,
        isOwn = isOwn,
        isHidden = false,
    )

    private companion object {
        const val TIMEOUT_MS = 5_000L
        const val SETTLE_MS = 300L
        const val BASE_TIME_MS = 1_700_000_000_000L
    }
}
