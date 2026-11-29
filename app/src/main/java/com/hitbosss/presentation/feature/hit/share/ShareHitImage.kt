package com.hitbosss.presentation.feature.hit.share

import android.content.Context
import androidx.compose.runtime.Immutable
import com.hitbosss.R
import com.hitbosss.core.format.formatCount
import com.hitbosss.core.format.formatHitPointsTrimmed
import com.hitbosss.core.format.formatWeightValue
import com.hitbosss.core.format.symbol
import com.hitbosss.domain.model.HitDetail
import java.time.ZoneId
import java.util.Locale

/**
 * Formatos de imagen de la hoja «Compartir Hit» (SHR-15): **Tarjeta oscura**, **Tarjeta clara** y **Minimal** (PNG con
 * fondo transparente, para pegar como sticker). [width] × [height]: el PNG, 1080 de ancho con el alto del lienzo de cada
 * uno (tarjeta 480 × 472,5; Minimal 410 × 453: las vistas previas del Figma a 960 × 945 y 820 × 906, a 2×). [fileName]
 * da un fichero por Hit y formato.
 */
enum class ShareHitImageFormat(private val slug: String, val width: Int, val height: Int) {
    DarkCard("card-dark", 1080, 1063),
    LightCard("card-light", 1080, 1063),
    Minimal("minimal", 1080, 1193),
    ;

    fun fileName(hitId: Int): String = "hitbosss-hit-$hitId-$slug.png"
}

/**
 * Lo que enseña una imagen de Compartir Hit, ya en texto (las mayúsculas las pone el dibujo). Los mismos datos que la
 * tarjeta de Épico ([ShareHitStoryboard], [ShareHitTexts]): lo que falta no se pinta.
 *
 * @param photoUrl la foto del avatar; `null` sin foto (iniciales) y siempre en Minimal (sin avatar).
 * @param level el nivel por peso («Intermedio»); `null` sin nivel y siempre en Minimal.
 * @param weight la cifra del peso sin unidad («100», «1.102,3») y [unit] su unidad («kg», «lbs»).
 * @param tag la etiqueta de récord (B51); `null` sin récord y siempre en Minimal (no la dibuja).
 * @param position el puesto en el ranking del ejercicio sin filtros; `null` si el Hit no cuenta. [positionText] «#3».
 * @param ofTotal «de 10.482» y [totalNumber] la cifra dentro de él («10.482»); `null` sin el total (`/summary` falló).
 */
@Immutable
data class ShareHitImageContent(
    val username: String,
    val photoUrl: String?,
    val date: String,
    val level: String?,
    val exercise: String,
    val weight: String,
    val unit: String,
    val tag: String?,
    val hitPoints: String?,
    val position: Int?,
    val positionText: String?,
    val medal: ShareHitMedal?,
    val ofTotal: String?,
    val totalNumber: String?,
    val motto: List<String>,
) {
    companion object {
        /**
         * Los datos de [hit] para [format] con los recursos de [context] (el idioma de la app, [locale]).
         *
         * @param rankingTotal competidores del ejercicio sin filtros (`/summary`, H10); `null` si no se pudo leer.
         * @param zone zona para la fecha del Hit (la del teléfono).
         */
        fun from(
            context: Context,
            format: ShareHitImageFormat,
            hit: HitDetail,
            rankingTotal: Int?,
            locale: Locale,
            zone: ZoneId = ZoneId.systemDefault(),
        ): ShareHitImageContent {
            // Las filas, la etiqueta y la fecha, como la tarjeta de Épico (la duración no cuenta aquí).
            val plan = ShareHitStoryboard.plan(hit, hit.segments.liftStart + PLAN_LIFT, rankingTotal, zone)
            val texts = ShareHitTexts.from(context, plan, locale)
            val minimal = format == ShareHitImageFormat.Minimal
            val ranking = plan.rows.filterIsInstance<ShareHitRow.Ranking>().firstOrNull()
            val totalNumber = ranking?.total?.let { formatCount(it, locale) }
            return ShareHitImageContent(
                username = plan.username,
                photoUrl = plan.profilePic?.takeIf { it.isNotBlank() && !minimal },
                date = texts.date,
                level = texts.levelName.takeUnless { minimal },
                exercise = texts.exercise,
                weight = formatWeightValue(plan.total.value, locale),
                unit = plan.total.unit.symbol,
                tag = texts.tag.takeUnless { minimal },
                hitPoints = plan.rows.filterIsInstance<ShareHitRow.HitPoints>().firstOrNull()
                    ?.let { formatHitPointsTrimmed(it.value, locale) },
                position = ranking?.position,
                positionText = ranking?.let { "#" + formatCount(it.position, locale) },
                medal = ranking?.medal,
                ofTotal = totalNumber?.let { context.getString(R.string.hit_share_video_of_total, it) },
                totalNumber = totalNumber,
                motto = texts.motto,
            )
        }

        /** Segundos de levantamiento que se le suponen al Hit para el plan (solo mueve tiempos que aquí no se usan). */
        private const val PLAN_LIFT = 10.0
    }
}
