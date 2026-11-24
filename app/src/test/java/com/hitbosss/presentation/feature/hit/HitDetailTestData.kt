package com.hitbosss.presentation.feature.hit

import com.hitbosss.presentation.feature.report.ReportFormState
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.hitbosss.R
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.HitDetail
import com.hitbosss.domain.model.HitStatus
import com.hitbosss.domain.model.HitUser
import com.hitbosss.domain.model.Level
import com.hitbosss.domain.model.LevelRange
import com.hitbosss.domain.model.LoadPart
import com.hitbosss.domain.model.LoadType
import com.hitbosss.domain.model.Segments
import com.hitbosss.domain.model.Sport
import com.hitbosss.domain.model.UserRef
import com.hitbosss.domain.model.Weight
import com.hitbosss.domain.model.WeightUnit
import com.hitbosss.presentation.designsystem.HbTestImages

/**
 * Vídeo de las capturas y los tests de interacción: un fotograma fijo (la foto de Sentadilla del Figma) sin reproductor,
 * con el estado que se le dé; cuenta los toques.
 */
internal class StillHitVideo(
    playing: Boolean = false,
    override val isLoading: Boolean = false,
    override val failed: Boolean = false,
    private val progress: Float = 0f,
) : HitVideo {
    override var isPlaying by mutableStateOf(playing)
        private set
    var toggles by mutableIntStateOf(0)
        private set
    var pauses by mutableIntStateOf(0)
        private set
    var retries by mutableIntStateOf(0)
        private set

    override fun progress(): Float = progress

    override fun toggle() {
        toggles++
        isPlaying = !isPlaying
    }

    override fun pause() {
        pauses++
        isPlaying = false
    }

    override fun retry() {
        retries++
    }

    @Composable
    override fun Frame(modifier: Modifier) {
        if (!isLoading) {
            Image(painterResource(R.drawable.im_hero_squat), contentDescription = null, modifier, contentScale = ContentScale.Crop)
        }
    }
}

/** El Hit del Figma (Ranking/Flujo 07): Sentadilla, #16, 152,5 kg (20 + 132,5), 90,2 HP, Avanzado; pesaje 0:02–0:08. */
internal fun figmaHit(
    isOwn: Boolean = false,
    segments: Segments = Segments(2.0, 8.0, 11.0),
    status: HitStatus = HitStatus.Published,
) = HitDetail(
    hitId = 812,
    status = status,
    user = HitUser(UserRef("u-marcos", "marcos_vidal", HbTestImages.PHOTO, "ES"), hitsCount = 4),
    sport = Sport.Powerlifting,
    exercise = ExerciseId.Squat,
    position = 16.takeIf { status == HitStatus.Published },
    previousPosition = null,
    improvement = null,
    total = Weight(152.5, WeightUnit.Kg),
    load = listOf(LoadPart(LoadType.Bar, Weight(20.0, WeightUnit.Kg)), LoadPart(LoadType.Plates, Weight(132.5, WeightUnit.Kg))),
    hitPoints = 90.2.takeIf { status == HitStatus.Published },
    levelWeight = Level.Advanced.takeIf { status == HitStatus.Published },
    levelHitPoints = Level.Advanced.takeIf { status == HitStatus.Published },
    videoUrl = "https://cdn.test/v.mp4".takeIf { status == HitStatus.Published },
    segments = segments,
    performedAt = 1_700_000_000,
    publishedAt = 1_700_000_400.takeIf { status == HitStatus.Published }?.toLong(),
    isOwn = isOwn,
    isHidden = false,
)

/** Avanzado en Sentadilla, hombre: 140–169 kg («Desde 140 kg»). */
internal val figmaLevelRange = LevelRange(Level.Advanced, 140, 169)

internal fun loaded(hit: HitDetail = figmaHit(), sheet: HitDetailSheet? = null, report: ReportFormState = ReportFormState()) =
    HitDetailUiState(
        content = HitDetailContent.Loaded(hit, figmaLevelRange.takeIf { hit.levelWeight != null }),
        sheet = sheet,
        report = report,
    )
