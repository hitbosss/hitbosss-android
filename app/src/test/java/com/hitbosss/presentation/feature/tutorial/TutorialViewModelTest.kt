package com.hitbosss.presentation.feature.tutorial

import androidx.lifecycle.SavedStateHandle
import com.hitbosss.R
import com.hitbosss.domain.model.Tutorial
import com.hitbosss.domain.repository.TutorialRepository
import com.hitbosss.presentation.designsystem.components.HbCoachMarkGesture
import com.hitbosss.presentation.designsystem.components.HbCoachMarkPlacement
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * La lógica de «ya visto» (B16, login.md TUT): un recorrido sale si no se ha visto, avanza paso a paso y queda visto al
 * terminarlo o saltarlo (nunca a medias); el paso sobrevive a la recreación (rotación, proceso muerto).
 */
class TutorialViewModelTest {

    /** Lo guardado en el móvil: lo comparten los ViewModels de un mismo test. */
    private class FakeTutorials(vararg seen: Tutorial) : TutorialRepository {
        val seen = seen.toMutableSet()
        override fun hasSeen(tutorial: Tutorial) = tutorial in seen
        override fun markSeen(tutorial: Tutorial) {
            seen += tutorial
        }
    }

    private val repository = FakeTutorials()
    private val handle = SavedStateHandle()

    private fun viewModel(savedState: SavedStateHandle = handle) = TutorialViewModel(repository, savedState)

    @Test
    fun `sin verlo empieza en el primer paso`() {
        val vm = viewModel()
        assertNull(vm.state.value)

        vm.start(Tutorial.Ranking)

        assertEquals(TutorialUiState(Tutorial.Ranking, step = 0), vm.state.value)
        assertEquals(TutorialStep.Welcome, vm.state.value?.current)
    }

    @Test
    fun `ya visto no sale`() {
        repository.seen += Tutorial.Profile
        val vm = viewModel()

        vm.start(Tutorial.Profile)

        assertNull(vm.state.value)
    }

    @Test
    fun `siguiente avanza y entendido en el ultimo lo cierra y lo marca visto`() {
        val vm = viewModel()
        vm.start(Tutorial.Hit)

        vm.next()
        assertEquals(1, vm.state.value?.step)
        assertEquals(setOf<Tutorial>(), repository.seen)

        vm.next()
        assertNull(vm.state.value)
        assertEquals(setOf(Tutorial.Hit), repository.seen)
    }

    @Test
    fun `recorre todos los pasos del ranking antes de cerrarse`() {
        val vm = viewModel()
        vm.start(Tutorial.Ranking)

        repeat(Tutorial.Ranking.steps().size - 1) { vm.next() }
        assertEquals(Tutorial.Ranking.steps().last(), vm.state.value?.current)

        vm.next()
        assertNull(vm.state.value)
        assertEquals(setOf(Tutorial.Ranking), repository.seen)
    }

    @Test
    fun `saltar en cualquier paso lo cierra y lo marca visto`() {
        val vm = viewModel()
        vm.start(Tutorial.Ranking)
        vm.next()

        vm.skip()

        assertNull(vm.state.value)
        assertEquals(setOf(Tutorial.Ranking), repository.seen)
        vm.start(Tutorial.Ranking)
        assertNull(vm.state.value)
    }

    @Test
    fun `salir a medias no lo marca visto y vuelve a salir en otra visita`() {
        val first = viewModel()
        first.start(Tutorial.Profile)
        first.next()

        val otherVisit = viewModel(SavedStateHandle())
        otherVisit.start(Tutorial.Profile)

        assertEquals(TutorialUiState(Tutorial.Profile, step = 0), otherVisit.state.value)
        assertEquals(emptySet<Tutorial>(), repository.seen)
    }

    @Test
    fun `el paso se conserva al recrear el ViewModel`() {
        val vm = viewModel()
        vm.start(Tutorial.Ranking)
        vm.next()
        vm.next()

        val recreated = viewModel()
        assertEquals(TutorialUiState(Tutorial.Ranking, step = 2), recreated.state.value)
        recreated.start(Tutorial.Ranking)
        assertEquals(2, recreated.state.value?.step)
    }

    @Test
    fun `empezado no se reinicia al volver a pedirlo`() {
        val vm = viewModel()
        vm.start(Tutorial.Ranking)
        vm.next()

        vm.start(Tutorial.Ranking)

        assertEquals(1, vm.state.value?.step)
    }

    @Test
    fun `los puntos cuentan solo los pasos con tarjeta`() {
        val vm = viewModel()
        vm.start(Tutorial.Ranking)
        assertNull(vm.state.value?.dot)

        vm.next()
        assertEquals(0, vm.state.value?.dot)
        assertEquals(4, vm.state.value?.dotCount)
    }

    @Test
    fun `recorridos de la 4_0 sin lo que no entra`() {
        // TUT-01: bienvenida + 4 (B3: sin StreetHIT); TUT-02: sin «Ranking global» (B4); TUT-03 con un solo Hit: sin
        // deslizar (ni cambiar de usuario, B4).
        assertEquals(5, Tutorial.Ranking.steps().size)
        assertEquals(3, Tutorial.Profile.steps().size)
        assertEquals(2, Tutorial.Hit.steps().size)
        assertEquals(listOf(true), Tutorial.Profile.coachMarks().map { it.showsProfileCard }.filter { it })
    }

    @Test
    fun `ver hit con carrusel empieza por desliza entre hits con el gesto horizontal`() {
        val steps = Tutorial.Hit.steps(carousel = true)

        assertEquals(3, steps.size)
        val swipe = steps.first() as TutorialStep.CoachMark
        assertEquals(R.string.tutorial_hit_swipe_title, swipe.title)
        assertEquals(R.string.tutorial_hit_swipe_text, swipe.text)
        assertEquals(listOf(TutorialTarget.HitCard), swipe.highlights.map { it.target })
        assertEquals(HbCoachMarkGesture.Horizontal, swipe.gesture)
        assertEquals(HbCoachMarkPlacement.InsideBottom, swipe.placement)
        // Peso y Compartir siguen igual detrás.
        assertEquals(Tutorial.Hit.steps(), steps.drop(1))
    }

    @Test
    fun `ver hit sin carrusel no ensena a deslizar`() {
        val steps = Tutorial.Hit.coachMarks(carousel = false)

        assertEquals(listOf(R.string.tutorial_hit_weight_title, R.string.tutorial_hit_share_title), steps.map { it.title })
        assertTrue(steps.none { it.gesture != null })
    }

    @Test
    fun `con carrusel recorre los tres pasos con tres puntos`() {
        val vm = viewModel()
        vm.start(Tutorial.Hit, carousel = true)

        assertEquals(TutorialUiState(Tutorial.Hit, step = 0, carousel = true), vm.state.value)
        assertEquals(0, vm.state.value?.dot)
        assertEquals(3, vm.state.value?.dotCount)
        vm.next()
        vm.next()
        assertEquals(R.string.tutorial_hit_share_title, (vm.state.value?.current as TutorialStep.CoachMark).title)
        assertEquals(2, vm.state.value?.dot)

        vm.next()
        assertNull(vm.state.value)
        assertEquals(setOf(Tutorial.Hit), repository.seen)
    }

    @Test
    fun `el carrusel se conserva al recrear el ViewModel`() {
        val vm = viewModel()
        vm.start(Tutorial.Hit, carousel = true)
        vm.next()
        vm.next()

        val recreated = viewModel()
        assertEquals(TutorialUiState(Tutorial.Hit, step = 2, carousel = true), recreated.state.value)
    }
}
