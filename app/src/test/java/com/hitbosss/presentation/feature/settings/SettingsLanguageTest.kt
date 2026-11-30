package com.hitbosss.presentation.feature.settings

import android.content.Context
import android.net.Uri
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.viewModelScope
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.WorkManager
import androidx.work.testing.WorkManagerTestInitHelper
import com.hitbosss.core.MeasureSystemStore
import com.hitbosss.core.RefreshCoordinator
import com.hitbosss.core.upload.PendingHitStore
import com.hitbosss.core.upload.UploadNotifications
import com.hitbosss.core.upload.UploadScheduler
import com.hitbosss.presentation.designsystem.components.LocalHbToastHostState
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.testing.UploadTestKit
import kotlinx.coroutines.cancel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * Idioma (SET-03.1, B24) de punta a punta con la `Route` y su ViewModel: fila «Idioma» → aviso «Cambia el idioma» →
 * «Continuar» abre la pantalla del sistema. En Android 8–12 (aquí la API 32: no hay emulador con esa versión) no existe
 * la de idioma de la app y se abre la de idioma del sistema; en Android 13+, la de la app con su paquete.
 */
@RunWith(AndroidJUnit4::class)
class SettingsLanguageTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private lateinit var viewModel: SettingsViewModel

    @Before
    fun setUp() {
        WorkManagerTestInitHelper.initializeTestWorkManager(context)
        val store = PendingHitStore(context)
        val scheduler = UploadScheduler(
            WorkManager.getInstance(context),
            UploadTestKit.pipeline(store, "http://localhost/api/"),
            store,
            UploadNotifications(ApplicationProvider.getApplicationContext()),
        )
        viewModel = SettingsViewModel(
            auth = SettingsFakeAuth(UploadTestKit.UID),
            users = SettingsFakeUsers(),
            terms = SettingsFakeTerms(),
            store = store,
            scheduler = scheduler,
            refresh = RefreshCoordinator(),
            measureSystems = MeasureSystemStore(RefreshCoordinator()),
            themes = SettingsFakeThemes(),
        )
    }

    @After
    fun tearDown() {
        viewModel.viewModelScope.cancel()
        WorkManagerTestInitHelper.closeWorkDatabase()
    }

    private fun chooseLanguage() {
        compose.setContent {
            HbTheme {
                CompositionLocalProvider(LocalHbToastHostState provides SnackbarHostState()) {
                    SettingsRoute(
                        onBack = {}, onEditProfile = {}, onPrivacy = {}, onPendingHits = {}, onArchivedHits = {},
                        onRules = {}, onRecordGuide = {}, onCalculator = {}, onLeaveToAccess = {},
                        viewModel = viewModel,
                    )
                }
            }
        }
        compose.onNodeWithTag(SETTINGS_LANGUAGE_TAG).performClick()
        compose.onNodeWithText("CAMBIA EL IDIOMA").assertExists()
        compose.onNodeWithText("CONTINUAR").performClick()
        compose.waitForIdle()
    }

    @Test
    @Config(sdk = [32], qualifiers = "es-rES-w390dp-h844dp")
    fun `en Android 12 Continuar abre el idioma del sistema`() {
        chooseLanguage()

        val started = shadowOf(compose.activity).nextStartedActivity
        assertEquals(Settings.ACTION_LOCALE_SETTINGS, started.action)
        assertNull(started.data)
        compose.onNodeWithText("CAMBIA EL IDIOMA").assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp")
    fun `en Android 13 o mas Continuar abre el idioma de la app`() {
        chooseLanguage()

        val started = shadowOf(compose.activity).nextStartedActivity
        assertEquals(Settings.ACTION_APP_LOCALE_SETTINGS, started.action)
        assertEquals(Uri.fromParts("package", context.packageName, null), started.data)
    }

    @Test
    fun `el aviso de cada version pide la pantalla que tiene`() {
        assertEquals(Settings.ACTION_LOCALE_SETTINGS, languageSettingsIntent(context, sdk = 26).action)
        assertEquals(Settings.ACTION_LOCALE_SETTINGS, languageSettingsIntent(context, sdk = 32).action)
        assertEquals(Settings.ACTION_APP_LOCALE_SETTINGS, languageSettingsIntent(context, sdk = 33).action)
    }
}
