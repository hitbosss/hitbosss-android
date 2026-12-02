package com.hitbosss.presentation.feature.tutorial

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.hitbosss.domain.model.Tutorial
import com.hitbosss.domain.repository.TutorialRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

/**
 * El recorrido que se enseña y en qué paso va. [carousel]: Ver Hit tiene más de un Hit para deslizar (TUT-03.1 entra en
 * el recorrido; [steps]).
 */
data class TutorialUiState(val tutorial: Tutorial, val step: Int, val carousel: Boolean = false) {
    val steps: List<TutorialStep> get() = tutorial.steps(carousel)

    val current: TutorialStep get() = steps[step]

    /** Punto activo entre los pasos con tarjeta; `null` en la bienvenida. */
    val dot: Int? get() = (current as? TutorialStep.CoachMark)?.let { tutorial.coachMarks(carousel).indexOf(it) }

    val dotCount: Int get() = tutorial.coachMarks(carousel).size
}

/**
 * Un recorrido de bienvenida en su pantalla (login.md TUT, B16): sale si no se ha visto en este móvil
 * ([TutorialRepository]) cuando la pantalla lo pide ([start]); «Siguiente» avanza ([next]) y, en el último paso,
 * «Entendido» lo cierra; «Saltar» o atrás lo cierran ([skip]). Las dos formas de cerrarlo lo dejan visto; salir de la
 * pantalla a medias, no (vuelve a salir otro día). El paso se guarda en el `SavedStateHandle`.
 */
@HiltViewModel
class TutorialViewModel @Inject constructor(
    private val repository: TutorialRepository,
    private val savedState: SavedStateHandle,
) : ViewModel() {

    private val _state = MutableStateFlow(restore())
    val state: StateFlow<TutorialUiState?> = _state.asStateFlow()

    /**
     * La pantalla está lista para enseñarlo (datos y elementos en su sitio). Si ya está empezado, sigue donde iba (con
     * los pasos con los que empezó). [carousel]: Ver Hit con más de un Hit (añade «Desliza entre Hits»).
     */
    fun start(tutorial: Tutorial, carousel: Boolean = false) {
        if (_state.value != null || repository.hasSeen(tutorial)) return
        set(TutorialUiState(tutorial, 0, carousel))
    }

    /** «Siguiente» (o «Empezar» en la bienvenida); en el último paso, «Entendido». */
    fun next() {
        val state = _state.value ?: return
        if (state.step >= state.steps.lastIndex) finish(state) else set(state.copy(step = state.step + 1))
    }

    /** «Saltar» o atrás: cierra todo el recorrido. */
    fun skip() {
        finish(_state.value ?: return)
    }

    private fun finish(state: TutorialUiState) {
        repository.markSeen(state.tutorial)
        set(null)
    }

    private fun set(state: TutorialUiState?) {
        savedState[KEY_TUTORIAL] = state?.tutorial?.name
        savedState[KEY_STEP] = state?.step
        savedState[KEY_CAROUSEL] = state?.carousel
        _state.value = state
    }

    private fun restore(): TutorialUiState? {
        val tutorial = savedState.get<String>(KEY_TUTORIAL)?.let { name -> Tutorial.entries.firstOrNull { it.name == name } }
        val step = savedState.get<Int>(KEY_STEP)
        val carousel = savedState.get<Boolean>(KEY_CAROUSEL) == true
        if (tutorial == null || step == null || step !in tutorial.steps(carousel).indices) return null
        return TutorialUiState(tutorial, step, carousel)
    }

    private companion object {
        const val KEY_TUTORIAL = "tutorial"
        const val KEY_STEP = "tutorialStep"
        const val KEY_CAROUSEL = "tutorialCarousel"
    }
}
