package com.hitbosss.presentation.feature.tutorial

import androidx.annotation.StringRes
import com.hitbosss.R
import com.hitbosss.domain.model.Tutorial
import com.hitbosss.presentation.designsystem.components.HbCoachMarkGesture
import com.hitbosss.presentation.designsystem.components.HbCoachMarkPlacement
import com.hitbosss.presentation.designsystem.components.HbCoachMarkShape
import com.hitbosss.presentation.designsystem.theme.HbRadius
import com.hitbosss.presentation.feature.ranking.RankingCarousel

/**
 * Lo que se puede resaltar en los tutoriales: cada pantalla marca el suyo con
 * `Modifier.hbCoachMarkTarget(TutorialTarget.X)`.
 */
enum class TutorialTarget {
    /** Ranking: el carrusel de ejercicios (Hero). */
    RankingHero,

    /** Ranking: la fila de chips de los filtros. */
    RankingFilters,

    /** Ranking: las filas de la lista (o el vacío si no hay Hits). */
    RankingList,

    /** El FAB «Subir Hit» del shell. */
    UploadFab,

    /** Perfil: la cabecera y el total de la ficha de estadísticas. */
    ProfileTotal,

    /** Perfil: «Ejercicio estrella» de la ficha. */
    ProfileStar,

    /** Perfil: el icono Compartir de la cabecera. */
    ProfileShare,

    /** Perfil: el cromo dentro de la hoja «Compartir perfil». */
    ProfileCard,

    /** Ver Hit: la tarjeta del Hit (ancla de la tarjeta de ayuda; resaltada entera en TUT-03.1). */
    HitCard,

    /** Ver Hit: la acción «Peso». */
    HitWeight,

    /** Ver Hit: la acción «Compartir». */
    HitShare,
}

/** Un resaltado de un paso: qué, con qué forma y si el margen va relleno (`bg/surface`) o deja ver lo de alrededor. */
data class TutorialHighlight(
    val target: TutorialTarget,
    val shape: HbCoachMarkShape = HbCoachMarkShape.Rounded(),
    val filled: Boolean = true,
)

/** Un paso de un recorrido. */
sealed interface TutorialStep {
    /** TUT-01.1: la tarjeta de bienvenida («Demuestra tu fuerza»), sin recorte ni puntos. */
    data object Welcome : TutorialStep

    /**
     * Un coach-mark: [highlights] recortados y la tarjeta de ayuda con [title] y [text] según [placement] respecto a
     * [anchor] (o al primer resaltado). [text] es un `string`; con [textArg] (el número que lleva el texto) es un
     * `plurals` de ese número. Con [showsProfileCard] el paso enseña la hoja «Compartir perfil», que el tutorial abre
     * (TUT-02.4). Con [gesture], el gesto animado sobre el ancla (TUT-03.1). Con [needsCarousel], el paso solo está si
     * Ver Hit tiene más de un Hit para deslizar ([steps]).
     */
    data class CoachMark(
        @StringRes val title: Int,
        val text: Int,
        val highlights: List<TutorialHighlight>,
        val placement: HbCoachMarkPlacement,
        val anchor: TutorialTarget? = null,
        val textArg: Int? = null,
        val showsProfileCard: Boolean = false,
        val gesture: HbCoachMarkGesture? = null,
        val needsCarousel: Boolean = false,
    ) : TutorialStep
}

/**
 * Los pasos de cada recorrido (login.md TUT-01–03), sin lo que no está en la 4.0.0 (B3, B4): en TUT-01.2 el texto no
 * nombra StreetHIT y cuenta los rankings del carrusel; TUT-02.3 «Ranking global» y TUT-03.2 (cambiar de usuario) se
 * quitan. TUT-03.1 «Desliza entre Hits» (F15.51) solo sale con [carousel] (Ver Hit con más de un Hit): con uno solo no
 * hay nada que deslizar y el Figma no dibuja ese caso.
 */
fun Tutorial.steps(carousel: Boolean = false): List<TutorialStep> {
    val all = when (this) {
        Tutorial.Ranking -> RankingSteps
        Tutorial.Profile -> ProfileSteps
        Tutorial.Hit -> HitSteps
    }
    return if (carousel) all else all.filterNot { it is TutorialStep.CoachMark && it.needsCarousel }
}

/** Los pasos con tarjeta de ayuda (los que cuentan en los puntos). */
fun Tutorial.coachMarks(carousel: Boolean = false): List<TutorialStep.CoachMark> =
    steps(carousel).filterIsInstance<TutorialStep.CoachMark>()

private val RankingSteps = listOf(
    TutorialStep.Welcome,
    TutorialStep.CoachMark(
        title = R.string.tutorial_ranking_exercises_title,
        text = R.plurals.tutorial_ranking_exercises_text,
        highlights = listOf(TutorialHighlight(TutorialTarget.RankingHero)),
        placement = HbCoachMarkPlacement.Below,
        textArg = RankingCarousel.pages.size,
    ),
    TutorialStep.CoachMark(
        title = R.string.tutorial_ranking_upload_title,
        text = R.string.tutorial_ranking_upload_text,
        highlights = listOf(TutorialHighlight(TutorialTarget.UploadFab, HbCoachMarkShape.Circle)),
        placement = HbCoachMarkPlacement.Above,
    ),
    TutorialStep.CoachMark(
        title = R.string.tutorial_ranking_list_title,
        text = R.string.tutorial_ranking_list_text,
        highlights = listOf(TutorialHighlight(TutorialTarget.RankingList)),
        placement = HbCoachMarkPlacement.Above,
    ),
    TutorialStep.CoachMark(
        title = R.string.tutorial_ranking_filters_title,
        text = R.string.tutorial_ranking_filters_text,
        highlights = listOf(TutorialHighlight(TutorialTarget.RankingFilters)),
        placement = HbCoachMarkPlacement.Below,
    ),
)

private val ProfileSteps = listOf(
    TutorialStep.CoachMark(
        title = R.string.ds_stats_total_weight,
        text = R.string.tutorial_profile_total_text,
        highlights = listOf(TutorialHighlight(TutorialTarget.ProfileTotal)),
        placement = HbCoachMarkPlacement.Above,
    ),
    TutorialStep.CoachMark(
        title = R.string.ds_stats_star_exercise,
        text = R.string.tutorial_profile_star_text,
        highlights = listOf(TutorialHighlight(TutorialTarget.ProfileStar)),
        placement = HbCoachMarkPlacement.Above,
    ),
    TutorialStep.CoachMark(
        title = R.string.tutorial_profile_share_title,
        text = R.string.tutorial_profile_share_text,
        highlights = listOf(
            TutorialHighlight(TutorialTarget.ProfileCard),
            TutorialHighlight(TutorialTarget.ProfileShare, HbCoachMarkShape.Circle, filled = false),
        ),
        placement = HbCoachMarkPlacement.Below,
        showsProfileCard = true,
    ),
)

/** Radio del recorte de las acciones de Ver Hit (el Figma dibuja ≈ 12). */
private val HIT_ACTION_RADIUS = HbRadius.sm

private val HitSteps = listOf(
    // TUT-03.1: la tarjeta entera (anillo de radio 24 con el margen blanco) y ← mano → encima.
    TutorialStep.CoachMark(
        title = R.string.tutorial_hit_swipe_title,
        text = R.string.tutorial_hit_swipe_text,
        highlights = listOf(TutorialHighlight(TutorialTarget.HitCard, HbCoachMarkShape.Rounded(HbRadius.xl))),
        placement = HbCoachMarkPlacement.InsideBottom,
        gesture = HbCoachMarkGesture.Horizontal,
        needsCarousel = true,
    ),
    TutorialStep.CoachMark(
        title = R.string.tutorial_hit_weight_title,
        text = R.string.tutorial_hit_weight_text,
        highlights = listOf(TutorialHighlight(TutorialTarget.HitWeight, HbCoachMarkShape.Rounded(HIT_ACTION_RADIUS), filled = false)),
        placement = HbCoachMarkPlacement.InsideBottom,
        anchor = TutorialTarget.HitCard,
    ),
    TutorialStep.CoachMark(
        title = R.string.tutorial_hit_share_title,
        text = R.string.tutorial_hit_share_text,
        highlights = listOf(TutorialHighlight(TutorialTarget.HitShare, HbCoachMarkShape.Rounded(HIT_ACTION_RADIUS), filled = false)),
        placement = HbCoachMarkPlacement.InsideBottom,
        anchor = TutorialTarget.HitCard,
    ),
)
