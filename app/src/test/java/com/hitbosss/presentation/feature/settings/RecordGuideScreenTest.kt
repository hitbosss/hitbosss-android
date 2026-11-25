package com.hitbosss.presentation.feature.settings

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.Gender
import com.hitbosss.presentation.designsystem.theme.HbTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * Guía para grabar un Hit (SET-07.1/07.2): la lista por disciplina sin StreetHit, cada fila abre su ejercicio, y en la
 * guía el vídeo y el Segmented de género llegan al ViewModel.
 */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
class RecordGuideScreenTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `la lista tiene PowerHit y CrossHit con sus ejercicios y cada uno abre su guia`() {
        val opened = mutableListOf<ExerciseId>()
        compose.setContent { HbTheme { RecordGuideScreen(onBack = {}, onOpenExercise = { opened += it }) } }

        compose.onNodeWithText("POWERHIT").assertExists()
        compose.onNodeWithText("CROSSHIT").assertExists()
        compose.onNodeWithText("Dominada").assertDoesNotExist()
        val exercises = ExerciseId.entries.filter { it.sport != null }
        exercises.forEach { compose.onNodeWithTag(recordGuideRowTag(it)).performScrollTo().performClick() }

        assertEquals(exercises, opened)
    }

    @Test
    fun `en la guia, el video y el genero van al ViewModel`() {
        val actions = mutableListOf<ExerciseGuideAction>()
        compose.setContent {
            HbTheme {
                ExerciseGuideScreen(
                    state = ExerciseGuideUiState(guide = ExerciseGuide.of("squat")),
                    onAction = { actions += it },
                    onBack = {},
                )
            }
        }

        compose.onNodeWithText("La base de la fuerza del tren inferior.", substring = true).assertExists()
        compose.onNodeWithTag(EXERCISE_GUIDE_VIDEO_TAG).performClick()
        compose.onNodeWithText("FEMENINO").performScrollTo().performClick()
        compose.onNodeWithText("0 – 59").assertExists()

        assertEquals(
            listOf(ExerciseGuideAction.OpenVideo, ExerciseGuideAction.SelectGender(Gender.Female)),
            actions,
        )
    }
}
