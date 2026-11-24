package com.hitbosss.presentation.feature.profile

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.decode.VideoFrameDecoder
import coil.request.ImageRequest
import coil.request.videoFrameMillis
import com.hitbosss.R
import com.hitbosss.domain.model.Participation
import com.hitbosss.domain.model.RankingCategory
import com.hitbosss.presentation.designsystem.components.formatEpochDate
import com.hitbosss.presentation.designsystem.theme.Error500
import com.hitbosss.presentation.designsystem.theme.Gray800
import com.hitbosss.presentation.designsystem.theme.HitbosssType
import com.hitbosss.presentation.designsystem.theme.Secondary500
import com.hitbosss.presentation.feature.hit.HitVideoData
import com.hitbosss.presentation.feature.ranking.titleRes

// Piezas de la 3.x que solo usa Ajustes › HITs ocultos (HiddenHitsScreen), sacadas del perfil viejo al rehacerlo
// (F6.2a). Se van cuando se rehaga esa pantalla (F6.4 / F8.4, B5).

enum class SportFilter(@androidx.annotation.StringRes val label: Int) { Todos(R.string.common_all), Powerlifting(R.string.sport_powerlifting), Crossfit(R.string.sport_crosshit) }


@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HitThumb(hit: Participation, isBest: Boolean, onLongPress: (() -> Unit)? = null, onClick: () -> Unit) {
    val context = LocalContext.current
    val isPl = hit.sport.equals("powerlifting", true)
    val exTitleThumb = rememberExerciseTitleResolver()
    Box(
        Modifier.fillMaxWidth().aspectRatio(9f / 16f).clip(RoundedCornerShape(12.dp)).background(Gray800)
            .let { m ->
                if (onLongPress != null) {
                    m.combinedClickable(onClick = onClick, onLongClick = onLongPress)
                } else {
                    m.clickable { onClick() }
                }
            },
    ) {
        AsyncImage(
            model = ImageRequest.Builder(context).data(hit.videoUrl)
                .videoFrameMillis((hit.performedAt * 1000).toLong())
                .decoderFactory(VideoFrameDecoder.Factory()).crossfade(true).build(),
            contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize(),
        )
        // Degradado inferior para legibilidad
        Box(
            Modifier.fillMaxSize().background(
                androidx.compose.ui.graphics.Brush.verticalGradient(
                    0.5f to Color.Transparent, 1f to Gray800.copy(alpha = 0.85f),
                ),
            ),
        )
        // Icono de deporte (caja redondeada arriba-izq)
        Box(
            Modifier.align(Alignment.TopStart).padding(8.dp).size(28.dp).clip(RoundedCornerShape(8.dp))
                .background(if (isPl) Secondary500 else Error500),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                if (isPl) Icons.Filled.FitnessCenter else Icons.Filled.LocalFireDepartment,
                contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp),
            )
        }
        // Estrella "en ranking" (mejor hit) arriba-der
        if (isBest) {
            Box(
                Modifier.align(Alignment.TopEnd).padding(8.dp).size(28.dp).clip(RoundedCornerShape(8.dp))
                    .background(Secondary500),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.Leaderboard, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
            }
        }
        Column(Modifier.align(Alignment.BottomStart).padding(10.dp)) {
            Text(exTitleThumb(hit.exercise), style = HitbosssType.bodySmallRegular, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
            hit.maxLift?.let {
                Text("${formatWeight(it.value)} ${it.unit}", style = HitbosssType.bodyDefaultEmphasis, color = Color.White)
            }
        }
    }
}

/**
 * Resolver de nombre de ejercicio localizado por apiKey. Pre-resuelve los recursos (composable) en un
 * mapa para usarse después dentro de `.map {}` (no-composable) sin romper el matching del visor.
 */
@Composable
fun rememberExerciseTitleResolver(): (String) -> String {
    val map = RankingCategory.entries.associate { it.apiKey.lowercase() to stringResource(it.titleRes()) }
    return { raw -> map[raw.lowercase()] ?: raw.replaceFirstChar { c -> c.uppercase() } }
}

private fun formatWeight(value: Double): String =
    if (value % 1.0 == 0.0) value.toInt().toString() else "%.1f".format(value)

/** Participation -> HitVideoData (requiere videoUrl no vacío). */
fun Participation.toHitVideo(title: String) = HitVideoData(
    videoUrl = videoUrl.orEmpty(),
    seekSeconds = performedAt,
    exerciseTitle = title,
    dateText = formatEpochDate(createdAt, "dd/MM/yy"),
    weightText = maxLift?.let { "${formatWeight(it.value)} ${it.unit.uppercase()}" } ?: "",
    levelWeight = levelWeight,
    rankText = position?.let { "#$it" } ?: "",
    pointsText = com.hitbosss.presentation.feature.hit.formatPointsText(wilksScore),
    hitId = hitId,
)
