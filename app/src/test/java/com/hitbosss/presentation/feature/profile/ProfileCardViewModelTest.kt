package com.hitbosss.presentation.feature.profile

import android.net.Uri
import androidx.lifecycle.viewModelScope
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import com.hitbosss.core.media.ImageExporter
import com.hitbosss.core.media.PngImage
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.job
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.IOException

/**
 * Hoja del cromo (PRF-03.1–03.8): guardar (guardando, guardado hasta cerrar, toques repetidos, error, permiso denegado),
 * nombre del PNG y enlace con las mayúsculas del usuario, Stories / WhatsApp, «Más» y «Copiar enlace».
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class ProfileCardViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val viewModels = mutableListOf<ProfileCardViewModel>()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() {
        runBlocking { viewModels.forEach { it.viewModelScope.coroutineContext.job.cancelAndJoin() } }
        Dispatchers.resetMain()
    }

    private class FakeImages : ImageExporter {
        val saved = mutableListOf<String>()
        val shared = mutableListOf<String>()
        var saveResult: Result<Uri?> = Result.success(null)
        var gate: CompletableDeferred<Unit>? = null

        override suspend fun saveToGallery(fileName: String, image: PngImage): Result<Uri?> {
            saved += fileName
            gate?.await()
            return saveResult
        }

        override suspend fun saveVideoToGallery(fileName: String, file: File): Result<Uri?> = error("no usado")

        override suspend fun pruneShared() = Unit

        override suspend fun shareableUri(fileName: String, image: PngImage): Result<Uri> {
            shared += fileName
            return Result.success(Uri.parse("content://com.hitbosss.fileprovider/shared/$fileName"))
        }
    }

    private val png = PngImage { }

    private fun viewModel(images: FakeImages = FakeImages()) = ProfileCardViewModel(images).also { viewModels += it }

    @Test
    fun `guardar pide el dibujo y guarda el PNG con el nombre del usuario tal cual`() = runTest(dispatcher) {
        val images = FakeImages().apply { gate = CompletableDeferred() }
        val vm = viewModel(images)
        vm.onAction(ProfileCardAction.Open("Marcos_Vidal", "uid-marcos"))

        vm.events.test {
            vm.onAction(ProfileCardAction.Save)
            assertEquals(CardSaveState.Saving, vm.state.value.save)
            assertEquals(ProfileCardEvent.Render(CardExport.Gallery), awaitItem())

            // PRF-03.2: mientras guarda, los toques se ignoran (ni otro dibujo ni otro guardado).
            vm.onAction(ProfileCardAction.Save)
            vm.onAction(ProfileCardAction.Rendered(CardExport.Gallery, png))
            vm.onAction(ProfileCardAction.Rendered(CardExport.Gallery, png))
            advanceUntilIdle()
            assertEquals(CardSaveState.Saving, vm.state.value.save)

            images.gate?.complete(Unit)
            advanceUntilIdle()
            assertEquals(ProfileCardEvent.Saved, awaitItem())
            expectNoEvents()
        }
        assertEquals(listOf("hitbosss-cromo-Marcos_Vidal.png"), images.saved)
        // PRF-03.3: «Guardado» se queda hasta cerrar la hoja; otro toque no hace nada.
        assertEquals(CardSaveState.Saved, vm.state.value.save)
        vm.onAction(ProfileCardAction.Save)
        assertEquals(CardSaveState.Saved, vm.state.value.save)

        vm.onAction(ProfileCardAction.Close)
        assertFalse(vm.state.value.isOpen)
        vm.onAction(ProfileCardAction.Open("Marcos_Vidal", "uid-marcos"))
        assertEquals(CardSaveState.Idle, vm.state.value.save)
    }

    @Test
    fun `si falla el guardado Guardar vuelve a su estado y avisa`() = runTest(dispatcher) {
        val images = FakeImages().apply { saveResult = Result.failure(IOException("sin espacio")) }
        val vm = viewModel(images)
        vm.onAction(ProfileCardAction.Open("marcos_vidal", "uid-marcos"))

        vm.events.test {
            vm.onAction(ProfileCardAction.Save)
            assertEquals(ProfileCardEvent.Render(CardExport.Gallery), awaitItem())
            vm.onAction(ProfileCardAction.Rendered(CardExport.Gallery, png))
            advanceUntilIdle()
            assertEquals(ProfileCardEvent.SaveFailed(permissionDenied = false), awaitItem())
            assertEquals(CardSaveState.Idle, vm.state.value.save)

            // El cromo no se pudo dibujar: el mismo aviso, sin llegar a guardar.
            vm.onAction(ProfileCardAction.Save)
            awaitItem()
            vm.onAction(ProfileCardAction.Rendered(CardExport.Gallery, null))
            assertEquals(ProfileCardEvent.SaveFailed(permissionDenied = false), awaitItem())
            assertEquals(CardSaveState.Idle, vm.state.value.save)

            // PRF-03.4: permiso denegado (Android 8–9) → aviso con «Ajustes».
            vm.onAction(ProfileCardAction.SavePermissionDenied)
            assertEquals(ProfileCardEvent.SaveFailed(permissionDenied = true), awaitItem())
        }
        assertEquals(1, images.saved.size)
    }

    @Test
    fun `cerrar la hoja mientras guarda no deja Guardado en la siguiente`() = runTest(dispatcher) {
        val images = FakeImages().apply { gate = CompletableDeferred() }
        val vm = viewModel(images)
        vm.onAction(ProfileCardAction.Open("marcos_vidal", "uid-marcos"))
        vm.onAction(ProfileCardAction.Save)
        vm.onAction(ProfileCardAction.Rendered(CardExport.Gallery, png))
        advanceUntilIdle()

        vm.onAction(ProfileCardAction.Close)
        vm.onAction(ProfileCardAction.Open("marcos_vidal", "uid-marcos"))
        images.gate?.complete(Unit)
        advanceUntilIdle()

        assertEquals(CardSaveState.Idle, vm.state.value.save)

        // En la hoja nueva se puede guardar otra vez.
        vm.onAction(ProfileCardAction.Save)
        vm.onAction(ProfileCardAction.Rendered(CardExport.Gallery, png))
        advanceUntilIdle()
        assertEquals(CardSaveState.Saved, vm.state.value.save)
        assertEquals(2, images.saved.size)
    }

    @Test
    fun `copiar enlace copia el enlace exacto y el boton pasa a Enlace copiado`() = runTest(dispatcher) {
        val vm = viewModel()
        vm.onAction(ProfileCardAction.Open("Marcos_Vidal", "uid-marcos"))

        vm.events.test {
            vm.onAction(ProfileCardAction.CopyLink)
            assertEquals(ProfileCardEvent.CopyLink("http://10.0.2.2:3001/api/deeplink/profile/uid-marcos"), awaitItem())
            assertTrue(vm.state.value.linkCopied)

            // «Más»: la hoja del sistema con el enlace, no el cromo (PRF-03.6).
            vm.onAction(ProfileCardAction.More)
            assertEquals(
                ProfileCardEvent.ShareLink("Marcos_Vidal", "http://10.0.2.2:3001/api/deeplink/profile/uid-marcos"),
                awaitItem(),
            )
        }
        vm.onAction(ProfileCardAction.Close)
        vm.onAction(ProfileCardAction.Open("Marcos_Vidal", "uid-marcos"))
        assertFalse(vm.state.value.linkCopied)
    }

    @Test
    fun `Stories manda solo el cromo y WhatsApp el cromo con el enlace`() = runTest(dispatcher) {
        val images = FakeImages()
        val vm = viewModel(images)
        vm.onAction(ProfileCardAction.Open("marcos_vidal", "uid-marcos"))

        vm.events.test {
            vm.onAction(ProfileCardAction.ShareTo(CardShareApp.Stories))
            assertEquals(ProfileCardEvent.Render(CardExport.App(CardShareApp.Stories)), awaitItem())
            // Un segundo toque mientras se prepara no repite.
            vm.onAction(ProfileCardAction.ShareTo(CardShareApp.WhatsApp))
            vm.onAction(ProfileCardAction.Rendered(CardExport.App(CardShareApp.Stories), png))
            advanceUntilIdle()
            val stories = awaitItem() as ProfileCardEvent.ShareImage
            assertEquals(CardShareApp.Stories, stories.app)
            assertEquals(null, stories.link)
            assertEquals("hitbosss-cromo-marcos_vidal.png", stories.uri.lastPathSegment)
            assertFalse(vm.state.value.sharing)

            vm.onAction(ProfileCardAction.ShareTo(CardShareApp.WhatsApp))
            awaitItem()
            vm.onAction(ProfileCardAction.Rendered(CardExport.App(CardShareApp.WhatsApp), png))
            advanceUntilIdle()
            val whatsapp = awaitItem() as ProfileCardEvent.ShareImage
            assertEquals(CardShareApp.WhatsApp, whatsapp.app)
            assertEquals("http://10.0.2.2:3001/api/deeplink/profile/uid-marcos", whatsapp.link)

            vm.onAction(ProfileCardAction.ShareTo(CardShareApp.WhatsApp))
            awaitItem()
            vm.onAction(ProfileCardAction.Rendered(CardExport.App(CardShareApp.WhatsApp), null))
            assertEquals(ProfileCardEvent.ShareFailed, awaitItem())
        }
        assertEquals(2, images.shared.size)
    }

    @Test
    fun `con la hoja cerrada no hace nada`() = runTest(dispatcher) {
        val vm = viewModel()
        vm.events.test {
            vm.onAction(ProfileCardAction.Save)
            vm.onAction(ProfileCardAction.CopyLink)
            vm.onAction(ProfileCardAction.More)
            vm.onAction(ProfileCardAction.ShareTo(CardShareApp.Stories))
            expectNoEvents()
        }
        assertEquals(ProfileCardUiState(), vm.state.value)
    }
}
