package com.hitbosss.presentation.feature.settings

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import com.hitbosss.core.RefreshCoordinator
import com.hitbosss.domain.model.CreateUserData
import com.hitbosss.domain.model.Gender
import com.hitbosss.domain.model.MeasureSystem
import com.hitbosss.domain.model.Measurement
import com.hitbosss.domain.model.PersonalInfo
import com.hitbosss.domain.model.SocialNetwork
import com.hitbosss.domain.model.UserSummary
import com.hitbosss.domain.repository.ProfilePhotoRepository
import com.hitbosss.domain.repository.UserRepository
import com.hitbosss.domain.repository.UsernameRepository
import com.hitbosss.presentation.feature.auth.UsernameStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import retrofit2.HttpException
import retrofit2.Response
import java.io.File
import java.io.IOException
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.concurrent.CopyOnWriteArrayList

/**
 * Editar perfil (F8.2, SET-01.1–01.5): carga del formulario, nombre de usuario (sin cambios no consulta, disponible,
 * cogido, formato en local y del API, espera de 400 ms), salir sin guardar, redes (añadir, quitar también la última, campo
 * vacío), foto y el `PATCH` con solo lo que cambió (y sus fallos: Toast con «Reintentar», nombre cogido en el campo).
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "es-rES")
class EditProfileViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val auth = SettingsFakeAuth(UID)
    private val users = FakeUsers()
    private val usernames = FakeUsernames()
    private val photos = FakePhotos()
    private val refresh = RefreshCoordinator()
    private val refreshed = CopyOnWriteArrayList<String>()
    private val jobs = mutableListOf<Job>()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        val scope = CoroutineScope(Dispatchers.Unconfined)
        jobs += scope.launch { refresh.profile.collect { refreshed += "profile:$it" } }
        jobs += scope.launch { refresh.ranking.collect { refreshed += "ranking:$it" } }
        jobs += scope.launch { refresh.metrics.collect { refreshed += "metrics" } }
    }

    @After
    fun tearDown() {
        jobs.forEach { it.cancel() }
        Dispatchers.resetMain()
    }

    private class FakeUsers : UserRepository {
        var info: Result<PersonalInfo> = Result.success(FIGMA)
        val patches = CopyOnWriteArrayList<Pair<Map<String, String>, File?>>()
        var patchAnswer: Result<Unit> = Result.success(Unit)

        override suspend fun getPersonalInfo(userId: String): Result<PersonalInfo> = info
        override suspend fun updateProfile(
            userId: String,
            fields: Map<String, String>,
            profilePic: File?,
            coverPic: File?,
        ): Result<Unit> {
            patches += fields to profilePic
            return patchAnswer
        }

        override suspend fun getUserGender(userId: String): Result<Gender?> = error("no usado")
        override suspend fun getUser(userId: String, unit: MeasureSystem?): Result<UserSummary> = error("no usado")
        override suspend fun createUser(userId: String, data: CreateUserData): Result<Unit> = error("no usado")
        override suspend fun deleteAccount(userId: String): Result<Unit> = error("no usado")
    }

    /** Como el repositorio real: `runCatching` también convierte la cancelación en un fallo. */
    private class FakeUsernames : UsernameRepository {
        val asked = CopyOnWriteArrayList<String>()
        var answer: (String) -> Result<Boolean> = { Result.success(true) }
        override suspend fun isAvailable(username: String): Result<Boolean> = runCatching {
            asked += username
            answer(username).getOrThrow()
        }
    }

    private class FakePhotos : ProfilePhotoRepository {
        val files = mutableSetOf<String>()
        var clears = 0
        var fails = false
        override fun cameraTarget() = CAMERA_TARGET
        override suspend fun prepare(source: String): Result<String> {
            if (fails) return Result.failure(IOException("no es una imagen"))
            val path = File.createTempFile("photo", ".jpg").absolutePath
            files += path
            return Result.success(path)
        }
        override suspend fun exists(path: String) = path in files
        override suspend fun clear() {
            clears++
            files.clear()
        }
    }

    private fun viewModel() = EditProfileViewModel(
        auth = auth,
        users = users,
        usernames = usernames,
        photos = photos,
        refresh = refresh,
        context = context,
        defaultDispatcher = dispatcher,
        clock = Clock.fixed(Instant.parse("2026-11-25T10:00:00Z"), ZoneOffset.UTC),
    )

    private fun TestScope.loaded(): EditProfileViewModel = viewModel().also { advanceUntilIdle() }

    private fun EditProfileViewModel.type(value: String) = onAction(EditProfileAction.UsernameChanged(value))

    private fun httpError(code: Int, body: String) = HttpException(
        Response.error<Any>(code, body.toResponseBody("application/json".toMediaType())),
    )

    private fun socialsOf(fields: Map<String, String>): List<Pair<String, String>> =
        Json.parseToJsonElement(fields.getValue("socialNetworks")).let { it as JsonArray }.map {
            val o = it.jsonObject
            o.getValue("name").jsonPrimitive.content to o.getValue("username").jsonPrimitive.content
        }

    // Carga

    @Test
    fun `carga el formulario con la ficha guardada y sin cambios`() = runTest(dispatcher) {
        val vm = loaded()
        val state = vm.state.value

        assertFalse(state.loading)
        assertEquals("marcos_vidal", state.form.username)
        assertEquals(
            listOf(SocialField(SocialPlatform.Instagram, "marcos_vidal"), SocialField(SocialPlatform.TikTok, "marcosvidal.lifts")),
            state.form.socials,
        )
        assertEquals(Gender.Male, state.form.gender)
        assertEquals(LocalDate.of(1999, 3, 14), state.form.birthDate)
        assertEquals("ES", state.form.countryCode)
        assertEquals("https://cdn/profilePic.jpg", state.shownPhoto)
        assertTrue(state.hasPhoto)
        assertFalse(state.hasChanges)
        assertEquals(UsernameStatus.Available, state.usernameStatus)
    }

    @Test
    fun `una fecha guardada a medianoche local se lee como su dia`() {
        // 14/03/1999 a las 00:00 de Madrid = 13/03/1999 23:00 UTC (3.x).
        val local = Instant.parse("1999-03-13T23:00:00Z").epochSecond
        assertEquals(LocalDate.of(1999, 3, 14), FIGMA.copy(birthDate = local).toForm().birthDate)
        assertNull(FIGMA.copy(birthDate = 0).toForm().birthDate)
    }

    @Test
    fun `si la carga falla sale el error y reintentar vuelve a pedirla`() = runTest(dispatcher) {
        users.info = Result.failure(IOException("sin red"))
        val vm = loaded()
        assertTrue(vm.state.value.loadError != null)
        assertNull(vm.state.value.original)

        users.info = Result.success(FIGMA)
        vm.onAction(EditProfileAction.RetryLoad)
        advanceUntilIdle()

        assertNull(vm.state.value.loadError)
        assertEquals("marcos_vidal", vm.state.value.form.username)
    }

    // Nombre de usuario

    @Test
    fun `volver al nombre guardado no consulta al API`() = runTest(dispatcher) {
        val vm = loaded()
        vm.type("marcos_vidal2")
        vm.type("marcos_vidal")
        advanceUntilIdle()

        assertTrue(usernames.asked.isEmpty())
        assertEquals(UsernameStatus.Available, vm.state.value.usernameStatus)
        assertFalse(vm.state.value.hasChanges)
    }

    @Test
    fun `un nombre libre se consulta una vez 400 ms despues de la ultima tecla`() = runTest(dispatcher) {
        val vm = loaded()
        vm.type("marcos")
        advanceTimeBy(200)
        vm.type("marcos_v")
        advanceTimeBy(399)
        runCurrent()
        assertTrue(usernames.asked.isEmpty())
        assertEquals(UsernameStatus.Editing, vm.state.value.usernameStatus)

        advanceTimeBy(2)
        advanceUntilIdle()

        assertEquals(listOf("marcos_v"), usernames.asked)
        assertEquals(UsernameStatus.Available, vm.state.value.usernameStatus)
        assertTrue(vm.state.value.hasChanges)
    }

    @Test
    fun `un nombre cogido sale como error`() = runTest(dispatcher) {
        usernames.answer = { Result.success(false) }
        val vm = loaded()
        vm.type("laser")
        advanceUntilIdle()

        assertEquals(UsernameStatus.Taken, vm.state.value.usernameStatus)
        assertTrue(vm.state.value.usernameError)
    }

    @Test
    fun `un formato no valido es error sin llamar al API`() = runTest(dispatcher) {
        val vm = loaded()
        vm.type("ab")
        advanceUntilIdle()
        assertEquals(UsernameStatus.Invalid, vm.state.value.usernameStatus)

        vm.type("ab..cd")
        advanceUntilIdle()
        assertEquals(UsernameStatus.Invalid, vm.state.value.usernameStatus)

        // Lo que no vale se descarta al escribir (espacios, «!»): «rafa bruto!» queda «rafabruto».
        vm.type("rafa bruto!")
        assertEquals("rafabruto", vm.state.value.form.username)
        advanceUntilIdle()
        assertEquals(listOf("rafabruto"), usernames.asked)
    }

    @Test
    fun `USERNAME_INVALID del API es error de formato y otro fallo es no comprobado`() = runTest(dispatcher) {
        usernames.answer = {
            Result.failure(httpError(400, """{"error":"Invalid username format","code":7015,"errorCode":"USERNAME_INVALID"}"""))
        }
        val vm = loaded()
        vm.type("marcos_v")
        advanceUntilIdle()
        assertEquals(UsernameStatus.Invalid, vm.state.value.usernameStatus)

        usernames.answer = { Result.failure(httpError(500, """{"error":"boom"}""")) }
        vm.type("marcos_vi")
        advanceUntilIdle()
        assertEquals(UsernameStatus.Failed, vm.state.value.usernameStatus)
        assertTrue(vm.state.value.usernameFailure != null)
    }

    // Salir sin guardar

    @Test
    fun `atras sin cambios sale sin preguntar`() = runTest(dispatcher) {
        val vm = loaded()
        vm.events.test {
            vm.onAction(EditProfileAction.Back)
            assertEquals(EditProfileEvent.Leave, awaitItem())
        }
        assertFalse(vm.state.value.leaveDialog)
    }

    @Test
    fun `atras con cambios pregunta y cancelar sigue editando`() = runTest(dispatcher) {
        val vm = loaded()
        vm.onAction(EditProfileAction.GenderSelected(Gender.Female))
        vm.events.test {
            vm.onAction(EditProfileAction.Back)
            assertTrue(vm.state.value.leaveDialog)
            vm.onAction(EditProfileAction.DismissLeave)
            expectNoEvents()
        }
        assertFalse(vm.state.value.leaveDialog)
        assertEquals(Gender.Female, vm.state.value.form.gender)
    }

    @Test
    fun `no guardar descarta, borra la foto preparada y sale sin guardar`() = runTest(dispatcher) {
        val vm = loaded()
        vm.onAction(EditProfileAction.PhotoPicked("content://media/1"))
        advanceUntilIdle()
        vm.onAction(EditProfileAction.Back)
        assertTrue(vm.state.value.leaveDialog)

        vm.events.test {
            vm.onAction(EditProfileAction.ConfirmLeave)
            assertEquals(EditProfileEvent.Leave, awaitItem())
        }
        advanceUntilIdle()
        assertEquals(1, photos.clears)
        assertTrue(users.patches.isEmpty())
    }

    @Test
    fun `atras con una hoja abierta solo la cierra`() = runTest(dispatcher) {
        val vm = loaded()
        vm.onAction(EditProfileAction.OpenSocialSheet)
        vm.events.test {
            vm.onAction(EditProfileAction.Back)
            expectNoEvents()
        }
        assertNull(vm.state.value.sheet)
    }

    // Redes

    @Test
    fun `anadir una red pone su campo vacio con el foco y un campo vacio no es un cambio`() = runTest(dispatcher) {
        val vm = loaded()
        vm.onAction(EditProfileAction.OpenSocialSheet)
        vm.onAction(EditProfileAction.AddSocial(SocialPlatform.Facebook))

        val state = vm.state.value
        assertNull(state.sheet)
        assertEquals(SocialField(SocialPlatform.Facebook, ""), state.form.socials.last())
        assertEquals(SocialPlatform.Facebook, state.focusSocial)
        assertFalse(state.hasChanges)

        vm.onAction(EditProfileAction.SocialFocused)
        assertNull(vm.state.value.focusSocial)

        // Una ya añadida no se repite.
        vm.onAction(EditProfileAction.AddSocial(SocialPlatform.Instagram))
        assertEquals(3, vm.state.value.form.socials.size)
    }

    @Test
    fun `al guardar las redes van completas, sin la arroba ni las vacias`() = runTest(dispatcher) {
        val vm = loaded()
        vm.onAction(EditProfileAction.AddSocial(SocialPlatform.Facebook))
        vm.onAction(EditProfileAction.SocialChanged(SocialPlatform.Facebook, "@marcos vidal"))
        vm.onAction(EditProfileAction.AddSocial(SocialPlatform.X))
        vm.onAction(EditProfileAction.Save)
        advanceUntilIdle()

        val fields = users.patches.single().first
        assertEquals(setOf("socialNetworks"), fields.keys)
        assertEquals(
            listOf("instagram" to "marcos_vidal", "tiktok" to "marcosvidal.lifts", "facebook" to "marcosvidal"),
            socialsOf(fields),
        )
        val facebook = Json.parseToJsonElement(fields.getValue("socialNetworks")).let { it as JsonArray }[2].jsonObject
        assertEquals("https://www.facebook.com/marcosvidal", facebook.getValue("url").jsonPrimitive.content)
    }

    @Test
    fun `se ofrecen las 9 redes del API, las del Figma primero`() {
        assertEquals(
            listOf("instagram", "tiktok", "facebook", "x", "youtube", "strava", "threads", "snapchat", "telegram"),
            SocialPlatform.entries.map { it.apiName },
        )
    }

    @Test
    fun `las redes nuevas del servidor se leen en el formulario`() {
        val form = FIGMA.copy(
            socialNetworks = listOf(
                SocialNetwork("threads", "https://www.threads.net/@marcos", "marcos"),
                SocialNetwork("snapchat", "https://www.snapchat.com/add/marcos", "marcos"),
                SocialNetwork("telegram", "https://t.me/marcos", "marcos"),
            ),
        ).toForm()
        assertEquals(
            listOf(SocialPlatform.Threads, SocialPlatform.Snapchat, SocialPlatform.Telegram),
            form.socials.map { it.platform },
        )
    }

    @Test
    fun `con 4 redes no se pueden anadir mas hasta quitar una`() = runTest(dispatcher) {
        val vm = loaded()
        assertTrue(vm.state.value.canAddSocial)
        vm.onAction(EditProfileAction.AddSocial(SocialPlatform.YouTube))
        vm.onAction(EditProfileAction.AddSocial(SocialPlatform.Strava))
        assertEquals(4, vm.state.value.form.socials.size)
        assertFalse(vm.state.value.canAddSocial)

        // Ni la hoja se abre ni una quinta entra (aunque el campo esté vacío, ocupa su sitio).
        vm.onAction(EditProfileAction.OpenSocialSheet)
        assertNull(vm.state.value.sheet)
        vm.onAction(EditProfileAction.AddSocial(SocialPlatform.Telegram))
        assertEquals(4, vm.state.value.form.socials.size)
        assertNull(vm.state.value.form.socials.firstOrNull { it.platform == SocialPlatform.Telegram })

        vm.onAction(EditProfileAction.RemoveSocial(SocialPlatform.YouTube))
        assertTrue(vm.state.value.canAddSocial)
        vm.onAction(EditProfileAction.AddSocial(SocialPlatform.Telegram))
        assertEquals(SocialPlatform.Telegram, vm.state.value.form.socials.last().platform)
    }

    @Test
    fun `al guardar YouTube y Strava van con su base_url`() = runTest(dispatcher) {
        val vm = loaded()
        vm.onAction(EditProfileAction.AddSocial(SocialPlatform.YouTube))
        vm.onAction(EditProfileAction.SocialChanged(SocialPlatform.YouTube, "@marcosvidal"))
        vm.onAction(EditProfileAction.AddSocial(SocialPlatform.Strava))
        vm.onAction(EditProfileAction.SocialChanged(SocialPlatform.Strava, "12345"))
        vm.onAction(EditProfileAction.Save)
        advanceUntilIdle()

        val fields = users.patches.single().first
        assertEquals(
            listOf(
                "instagram" to "marcos_vidal",
                "tiktok" to "marcosvidal.lifts",
                "youtube" to "marcosvidal",
                "strava" to "12345",
            ),
            socialsOf(fields),
        )
        val list = Json.parseToJsonElement(fields.getValue("socialNetworks")) as JsonArray
        assertEquals("https://www.youtube.com/marcosvidal", list[2].jsonObject.getValue("url").jsonPrimitive.content)
        assertEquals("https://www.strava.com/athletes/12345", list[3].jsonObject.getValue("url").jsonPrimitive.content)
    }

    @Test
    fun `quitar todas las redes envia la lista vacia`() = runTest(dispatcher) {
        val vm = loaded()
        vm.onAction(EditProfileAction.RemoveSocial(SocialPlatform.Instagram))
        vm.onAction(EditProfileAction.RemoveSocial(SocialPlatform.TikTok))
        assertTrue(vm.state.value.form.socials.isEmpty())
        vm.onAction(EditProfileAction.Save)
        advanceUntilIdle()

        assertEquals(mapOf("socialNetworks" to "[]"), users.patches.single().first)
    }

    // Guardado

    @Test
    fun `guardar envia solo lo que cambio, recarga perfil y ranking y vuelve`() = runTest(dispatcher) {
        val vm = loaded()
        vm.type("marcos_v")
        advanceUntilIdle()
        vm.onAction(EditProfileAction.GenderSelected(Gender.Female))
        vm.onAction(EditProfileAction.BirthDateSelected(LocalDate.of(2000, 1, 2)))
        vm.onAction(EditProfileAction.CountrySelected("fr"))

        vm.events.test {
            vm.onAction(EditProfileAction.Save)
            assertTrue(vm.state.value.saving)
            advanceUntilIdle()
            assertEquals(EditProfileEvent.Saved, awaitItem())
        }

        assertEquals(
            mapOf(
                "username" to "marcos_v",
                "gender" to "female",
                "birthDate" to Instant.parse("2000-01-02T00:00:00Z").epochSecond.toString(),
                "countryCode" to "FR",
            ),
            users.patches.single().first,
        )
        assertNull(users.patches.single().second)
        assertEquals(listOf("profile:Info", "ranking:Info"), refreshed)
        assertFalse(vm.state.value.saving)
    }

    @Test
    fun `guardar sin cambios vuelve sin llamar al API`() = runTest(dispatcher) {
        val vm = loaded()
        vm.events.test {
            vm.onAction(EditProfileAction.Save)
            assertEquals(EditProfileEvent.Leave, awaitItem())
        }
        assertTrue(users.patches.isEmpty())
    }

    @Test
    fun `la foto nueva se prepara, lleva anillo y se sube al guardar`() = runTest(dispatcher) {
        users.info = Result.success(FIGMA.copy(profilePicUrl = null))
        val vm = loaded()
        assertFalse(vm.state.value.hasPhoto)

        vm.onAction(EditProfileAction.OpenPhotoSheet)
        vm.events.test {
            vm.onAction(EditProfileAction.ChooseGallery)
            assertEquals(EditProfileEvent.OpenGallery, awaitItem())
        }
        assertNull(vm.state.value.sheet)
        vm.onAction(EditProfileAction.PhotoPicked("content://media/1"))
        advanceUntilIdle()
        val path = vm.state.value.newPhoto
        assertTrue(path != null && vm.state.value.hasPhoto && vm.state.value.hasChanges)

        vm.onAction(EditProfileAction.Save)
        advanceUntilIdle()

        val (fields, photo) = users.patches.single()
        assertTrue(fields.isEmpty())
        assertEquals(path, photo?.absolutePath)
        assertEquals(1, photos.clears)
    }

    @Test
    fun `la camara escribe en el destino del repositorio y una foto que no vale avisa`() = runTest(dispatcher) {
        val vm = loaded()
        vm.events.test {
            vm.onAction(EditProfileAction.TakePhoto)
            assertEquals(EditProfileEvent.OpenCamera(CAMERA_TARGET), awaitItem())
            photos.fails = true
            vm.onAction(EditProfileAction.CameraResult(saved = true))
            advanceUntilIdle()
            assertEquals(EditProfileEvent.ErrorToast(com.hitbosss.R.string.auth_profile_photo_failed), awaitItem())
        }
        assertNull(vm.state.value.newPhoto)
    }

    // SET-N02 (Figma nuevo, Ajustes · Flujo 02, F15.15): «Eliminar foto» sin diálogo, se aplica con «Guardar cambios».

    @Test
    fun `eliminar foto deja las iniciales y al guardar manda removeProfilePic sin fichero`() = runTest(dispatcher) {
        val vm = loaded()
        assertTrue(vm.state.value.hasPhoto)

        vm.onAction(EditProfileAction.RemovePhoto)
        val removed = vm.state.value
        assertNull(removed.shownPhoto)
        assertFalse(removed.hasPhoto)
        assertTrue(removed.hasChanges)
        assertTrue(users.patches.isEmpty())

        vm.events.test {
            vm.onAction(EditProfileAction.Save)
            advanceUntilIdle()
            assertEquals(EditProfileEvent.Saved, awaitItem())
        }
        val (fields, photo) = users.patches.single()
        assertEquals(mapOf("removeProfilePic" to "true"), fields)
        assertNull(photo)
        assertTrue("profile:Info" in refreshed && "ranking:Info" in refreshed)
        val saved = vm.state.value
        assertNull(saved.photoUrl)
        assertFalse(saved.removePhoto)
        assertFalse(saved.hasChanges)
    }

    @Test
    fun `sin foto no se puede eliminar`() = runTest(dispatcher) {
        users.info = Result.success(FIGMA.copy(profilePicUrl = null))
        val vm = loaded()

        vm.onAction(EditProfileAction.RemovePhoto)

        assertFalse(vm.state.value.removePhoto)
        assertFalse(vm.state.value.hasChanges)
    }

    @Test
    fun `eliminar foto va en el mismo PATCH que los demas cambios`() = runTest(dispatcher) {
        val vm = loaded()
        vm.onAction(EditProfileAction.GenderSelected(Gender.Female))
        vm.onAction(EditProfileAction.RemovePhoto)
        vm.onAction(EditProfileAction.Save)
        advanceUntilIdle()

        val (fields, photo) = users.patches.single()
        assertEquals(mapOf("gender" to "female", "removeProfilePic" to "true"), fields)
        assertNull(photo)
    }

    @Test
    fun `salir sin guardar conserva la foto`() = runTest(dispatcher) {
        val vm = loaded()
        vm.onAction(EditProfileAction.RemovePhoto)
        vm.onAction(EditProfileAction.Back)
        assertTrue(vm.state.value.leaveDialog)

        vm.events.test {
            vm.onAction(EditProfileAction.ConfirmLeave)
            assertEquals(EditProfileEvent.Leave, awaitItem())
        }
        advanceUntilIdle()
        assertTrue(users.patches.isEmpty())
    }

    @Test
    fun `eliminar una foto nueva sin guardar la descarta y tambien quita la guardada`() = runTest(dispatcher) {
        val vm = loaded()
        vm.onAction(EditProfileAction.PhotoPicked("content://media/1"))
        advanceUntilIdle()
        assertTrue(vm.state.value.newPhoto != null)

        vm.onAction(EditProfileAction.RemovePhoto)
        advanceUntilIdle()
        assertNull(vm.state.value.newPhoto)
        assertNull(vm.state.value.shownPhoto)
        assertEquals(1, photos.clears)

        vm.onAction(EditProfileAction.Save)
        advanceUntilIdle()
        val (fields, photo) = users.patches.single()
        assertEquals(mapOf("removeProfilePic" to "true"), fields)
        assertNull(photo)
    }

    @Test
    fun `sin foto guardada, eliminar la recien elegida no deja nada que guardar`() = runTest(dispatcher) {
        users.info = Result.success(FIGMA.copy(profilePicUrl = null))
        val vm = loaded()
        vm.onAction(EditProfileAction.PhotoPicked("content://media/1"))
        advanceUntilIdle()

        vm.onAction(EditProfileAction.RemovePhoto)
        advanceUntilIdle()

        assertFalse(vm.state.value.hasPhoto)
        assertFalse(vm.state.value.removePhoto)
        assertFalse(vm.state.value.hasChanges)
        assertEquals(1, photos.clears)
    }

    @Test
    fun `elegir otra foto tras eliminar la sube en vez de quitarla`() = runTest(dispatcher) {
        val vm = loaded()
        vm.onAction(EditProfileAction.RemovePhoto)
        vm.onAction(EditProfileAction.PhotoPicked("content://media/1"))
        advanceUntilIdle()
        val path = vm.state.value.newPhoto
        assertFalse(vm.state.value.removePhoto)
        assertEquals(path, vm.state.value.shownPhoto)

        vm.onAction(EditProfileAction.Save)
        advanceUntilIdle()
        // Fichero y `removeProfilePic` a la vez es un 400 del API: solo va el fichero.
        val (fields, photo) = users.patches.single()
        assertTrue(fields.isEmpty())
        assertEquals(path, photo?.absolutePath)
    }

    @Test
    fun `si falla el guardado la foto sigue quitada y Reintentar la vuelve a mandar`() = runTest(dispatcher) {
        val vm = loaded()
        vm.onAction(EditProfileAction.RemovePhoto)
        users.patchAnswer = Result.failure(IOException("sin red"))
        vm.events.test {
            vm.onAction(EditProfileAction.Save)
            advanceUntilIdle()
            assertEquals(EditProfileEvent.SaveFailed, awaitItem())

            assertTrue(vm.state.value.removePhoto)
            assertNull(vm.state.value.shownPhoto)
            assertEquals("https://cdn/profilePic.jpg", vm.state.value.photoUrl)

            users.patchAnswer = Result.success(Unit)
            vm.onAction(EditProfileAction.Save)
            advanceUntilIdle()
            assertEquals(EditProfileEvent.Saved, awaitItem())
        }
        assertEquals(2, users.patches.size)
        assertTrue(users.patches.all { (fields, photo) -> fields == mapOf("removeProfilePic" to "true") && photo == null })
    }

    // SET-01.7 (Figma nuevo, Ajustes · Flujo 01): sin permiso de cámara, «Necesitamos tu cámara» en vez del Toast.

    @Test
    fun `negar la camara muestra Necesitamos tu camara y Dar permiso la vuelve a pedir o abre Ajustes`() = runTest(dispatcher) {
        val vm = loaded()
        vm.events.test {
            vm.onAction(EditProfileAction.CameraDenied(canAskAgain = true))
            assertTrue(vm.state.value.cameraPermission)
            assertTrue(vm.state.value.interceptsBack)
            vm.onAction(EditProfileAction.GrantCameraPermission)
            assertEquals(EditProfileEvent.RequestCameraPermission, awaitItem())

            // Denegado para siempre: el sistema ya no pregunta, se abren los ajustes de la app.
            vm.onAction(EditProfileAction.CameraDenied(canAskAgain = false))
            vm.onAction(EditProfileAction.GrantCameraPermission)
            assertEquals(EditProfileEvent.OpenAppSettings, awaitItem())
            expectNoEvents()
        }
        // Sigue el aviso hasta volver con permiso o tocar «Ahora no».
        assertTrue(vm.state.value.cameraPermission)
    }

    @Test
    fun `Ahora no y atras cierran Necesitamos tu camara sin salir`() = runTest(dispatcher) {
        val vm = loaded()
        vm.events.test {
            vm.onAction(EditProfileAction.CameraDenied(canAskAgain = true))
            vm.onAction(EditProfileAction.DismissCameraPermission)
            assertFalse(vm.state.value.cameraPermission)

            vm.onAction(EditProfileAction.CameraDenied(canAskAgain = true))
            vm.onAction(EditProfileAction.Back)
            assertFalse(vm.state.value.cameraPermission)
            assertFalse(vm.state.value.leaveDialog)
            expectNoEvents()
        }
    }

    @Test
    fun `con el permiso concedido se cierra el aviso y se abre la camara`() = runTest(dispatcher) {
        val vm = loaded()
        vm.events.test {
            vm.onAction(EditProfileAction.CameraDenied(canAskAgain = true))
            vm.onAction(EditProfileAction.CameraPermissionGranted)
            assertEquals(EditProfileEvent.OpenCamera(CAMERA_TARGET), awaitItem())
        }
        assertFalse(vm.state.value.cameraPermission)
    }

    @Test
    fun `dar permiso y volver al frente abre la camara una sola vez`() = runTest(dispatcher) {
        val vm = loaded()
        vm.events.test {
            // Sin el aviso abierto, volver al frente con permiso no abre nada.
            vm.onAction(EditProfileAction.ResumedWithCameraPermission)
            expectNoEvents()

            // Diálogo del sistema: llega el permiso y justo después ON_RESUME.
            vm.onAction(EditProfileAction.CameraDenied(canAskAgain = true))
            vm.onAction(EditProfileAction.CameraPermissionGranted)
            vm.onAction(EditProfileAction.ResumedWithCameraPermission)
            assertEquals(EditProfileEvent.OpenCamera(CAMERA_TARGET), awaitItem())
            expectNoEvents()

            // Vuelta de Ajustes del sistema con el aviso abierto: la abre (una vez).
            vm.onAction(EditProfileAction.CameraDenied(canAskAgain = false))
            vm.onAction(EditProfileAction.ResumedWithCameraPermission)
            vm.onAction(EditProfileAction.ResumedWithCameraPermission)
            assertEquals(EditProfileEvent.OpenCamera(CAMERA_TARGET), awaitItem())
            expectNoEvents()
        }
        assertFalse(vm.state.value.cameraPermission)
    }

    @Test
    fun `si guardar falla sale el Toast, los datos siguen y reintentar guarda lo mismo`() = runTest(dispatcher) {
        users.patchAnswer = Result.failure(IOException("sin red"))
        val vm = loaded()
        vm.onAction(EditProfileAction.GenderSelected(Gender.Female))
        vm.events.test {
            vm.onAction(EditProfileAction.Save)
            advanceUntilIdle()
            assertEquals(EditProfileEvent.SaveFailed, awaitItem())

            users.patchAnswer = Result.success(Unit)
            vm.onAction(EditProfileAction.Save)
            advanceUntilIdle()
            assertEquals(EditProfileEvent.Saved, awaitItem())
        }
        assertEquals(Gender.Female, vm.state.value.form.gender)
        assertEquals(2, users.patches.size)
        assertEquals(users.patches[0].first, users.patches[1].first)
        assertTrue(refreshed.size == 2)
    }

    @Test
    fun `un error de redes al guardar avisa sin Reintentar y los datos siguen`() = runTest(dispatcher) {
        val vm = loaded()
        vm.onAction(EditProfileAction.AddSocial(SocialPlatform.YouTube))
        vm.onAction(EditProfileAction.SocialChanged(SocialPlatform.YouTube, "marcosvidal"))
        vm.events.test {
            users.patchAnswer = Result.failure(
                httpError(400, """{"error":"Invalid socialNetworks format","errorCode":"USER_SOCIALS_INVALID","code":7011}"""),
            )
            vm.onAction(EditProfileAction.Save)
            advanceUntilIdle()
            assertEquals(EditProfileEvent.ErrorToast(com.hitbosss.R.string.err_socials_invalid), awaitItem())

            users.patchAnswer = Result.failure(
                httpError(400, """{"error":"Maximum of 4 social networks","errorCode":"USER_SOCIALS_LIMIT","code":7016}"""),
            )
            vm.onAction(EditProfileAction.Save)
            advanceUntilIdle()
            assertEquals(EditProfileEvent.ErrorToast(com.hitbosss.R.string.err_socials_limit), awaitItem())
            expectNoEvents()
        }
        assertFalse(vm.state.value.saving)
        assertEquals(SocialPlatform.YouTube, vm.state.value.form.socials.last().platform)
    }

    @Test
    fun `un 409 USERNAME_TAKEN al guardar marca el nombre como cogido sin Toast`() = runTest(dispatcher) {
        users.patchAnswer = Result.failure(
            httpError(409, """{"error":"Username already exists","code":7002,"errorCode":"USERNAME_TAKEN"}"""),
        )
        val vm = loaded()
        vm.type("laser")
        advanceUntilIdle()
        vm.events.test {
            vm.onAction(EditProfileAction.Save)
            advanceUntilIdle()
            expectNoEvents()
        }
        assertEquals(UsernameStatus.Taken, vm.state.value.usernameStatus)
        assertFalse(vm.state.value.saving)
    }

    @Test
    fun `guardar antes de que acabe la espera comprueba el nombre y si esta cogido no envia`() = runTest(dispatcher) {
        usernames.answer = { Result.success(false) }
        val vm = loaded()
        vm.type("laser")
        vm.onAction(EditProfileAction.Save)
        advanceUntilIdle()

        assertEquals(listOf("laser"), usernames.asked)
        assertEquals(UsernameStatus.Taken, vm.state.value.usernameStatus)
        assertTrue(users.patches.isEmpty())

        // Con el error ya en el campo, guardar no hace nada.
        vm.onAction(EditProfileAction.Save)
        advanceUntilIdle()
        assertTrue(users.patches.isEmpty())
        assertEquals(1, usernames.asked.size)
    }

    @Test
    fun `guardando el formulario no cambia`() = runTest(dispatcher) {
        val vm = loaded()
        vm.onAction(EditProfileAction.GenderSelected(Gender.Female))
        vm.onAction(EditProfileAction.Save)
        assertTrue(vm.state.value.saving)
        vm.onAction(EditProfileAction.GenderSelected(Gender.Male))
        vm.onAction(EditProfileAction.Back)
        assertEquals(Gender.Female, vm.state.value.form.gender)
        assertFalse(vm.state.value.leaveDialog)
        advanceUntilIdle()
        assertEquals(1, users.patches.size)
    }

    @Test
    fun `la hoja de pais carga los paises y el buscador filtra`() = runTest(dispatcher) {
        val vm = loaded()
        vm.onAction(EditProfileAction.OpenCountrySheet)
        advanceUntilIdle()
        assertEquals(EditProfileSheet.Country, vm.state.value.sheet)
        assertTrue(vm.state.value.countries.any { it.code == "ES" && it.name == "España" })

        vm.onAction(EditProfileAction.CountryQueryChanged("espa"))
        assertEquals("ES", vm.state.value.countryResults.first().code)

        vm.onAction(EditProfileAction.CountrySelected("PT"))
        assertNull(vm.state.value.sheet)
        assertEquals("", vm.state.value.countryQuery)
        assertEquals("PT", vm.state.value.form.countryCode)
    }

    @Test
    fun `etiqueta del pais con el codigo en mayusculas y el nombre en el idioma de la app`() {
        assertEquals("ES (España)", CountryData.label("es", java.util.Locale.forLanguageTag("es")))
        assertEquals("ES (Spain)", CountryData.label("ES", java.util.Locale.ENGLISH))
        assertEquals("", CountryData.label("", java.util.Locale.ENGLISH))
        assertEquals("ZZZ", CountryData.label("zzz", java.util.Locale.ENGLISH))
    }

    private companion object {
        const val UID = "uid-1"
        const val CAMERA_TARGET = "content://com.hitbosss.fileprovider/profile_setup/camera.jpg"

        val FIGMA = PersonalInfo(
            gender = "male",
            weight = Measurement(82.0, "kg"),
            measurementSystem = "metric",
            username = "marcos_vidal",
            profilePicUrl = "https://cdn/profilePic.jpg",
            birthDate = Instant.parse("1999-03-14T00:00:00Z").epochSecond,
            countryCode = "es",
            socialNetworks = listOf(
                SocialNetwork("instagram", "https://www.instagram.com/marcos_vidal", "marcos_vidal"),
                SocialNetwork("tiktok", "https://www.tiktok.com/marcosvidal.lifts", "marcosvidal.lifts"),
            ),
        )
    }
}
