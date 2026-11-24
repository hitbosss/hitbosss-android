package com.hitbosss.presentation.feature.upload

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.hitbosss.R
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.Sport
import com.hitbosss.domain.model.Weight
import com.hitbosss.domain.model.WeightUnit
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.feature.hit.HitVideo
import java.io.File

/** Los tres Hits del Figma (Ajustes/Flujo 05 r0c1): 185 kg Peso muerto, 97,5 kg Press de banca y 62,5 kg Snatch. */
internal fun figmaPendingHits(): List<PendingHitRow> = listOf(
    PendingHitRow("a", Sport.Powerlifting, ExerciseId.Deadlift, Weight(185.0, WeightUnit.Kg), 1_792_670_400L, null, File("a.mp4")),
    PendingHitRow("b", Sport.Powerlifting, ExerciseId.BenchPress, Weight(97.5, WeightUnit.Kg), 1_792_584_000L, null, File("b.mp4")),
    PendingHitRow("c", Sport.Crossfit, ExerciseId.Snatch, Weight(62.5, WeightUnit.Kg), 1_792_411_200L, null, File("c.mp4")),
)

/** Sin dibujo: los motivos (peso corporal, fallo y cancelada) sobre los Hits del Figma. */
internal fun pendingHitsWithIssues(): List<PendingHitRow> = figmaPendingHits().let { (a, b, c) ->
    listOf(
        a.copy(issue = PendingHitIssue.Error(R.string.err_bodyweight_required)),
        b.copy(issue = PendingHitIssue.Error(R.string.upload_notif_failed_title)),
        c.copy(issue = PendingHitIssue.Cancelled),
    )
}

/** Vídeo de las capturas y los tests: sin imagen (el Figma lo pinta negro); cuenta los toques. */
internal class BlankHitVideo(playing: Boolean = false) : HitVideo {
    override var isPlaying by mutableStateOf(playing)
        private set
    override val isLoading = false
    override val failed = false
    var toggles by mutableIntStateOf(0)
        private set

    override fun progress() = 0f
    override fun toggle() {
        toggles++
        isPlaying = !isPlaying
    }

    override fun pause() {
        isPlaying = false
    }

    override fun retry() = Unit

    @Composable
    override fun Frame(modifier: Modifier) {
        Box(modifier.background(HbTheme.colors.bgCanvas))
    }
}
