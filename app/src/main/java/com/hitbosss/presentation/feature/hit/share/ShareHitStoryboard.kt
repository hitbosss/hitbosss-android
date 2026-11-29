package com.hitbosss.presentation.feature.hit.share

import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.HitDetail
import com.hitbosss.domain.model.Sport
import com.hitbosss.domain.model.Weight
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Formatos de vídeo de la hoja «Compartir Hit» (SHR-15): **Épico** (ANI-SH: el levantamiento con la cabecera, flash,
 * tarjeta de datos y cierre), **Limpio A** (el levantamiento con el logo y el cierre) y **Limpio B** (además nombre,
 * ejercicio y peso fijos: la cabecera de la fase 1 de Épico, sin la tarjeta). [fileName] da un fichero por Hit y formato.
 */
enum class ShareHitVideoFormat(private val slug: String) {
    Epic("epic"),
    CleanA("clean-a"),
    CleanB("clean-b"),
    ;

    fun fileName(hitId: Int): String = "hitbosss-hit-$hitId-$slug.mp4"
}

/**
 * Capas del vídeo de Compartir Hit (profile.md ANI-SH, «Para desarrollo» punto 2). La fase 1 es el vídeo del Hit con la
 * cabecera; desde el flash (`F`) todo dura lo mismo en cada Hit (tabla «Línea de tiempo»). Los Limpios no tienen flash
 * ni tarjeta: al acabar el levantamiento entra el corte rojo y el mismo cierre.
 */
enum class ShareHitLayer {
    /** El vídeo del Hit, con su audio, recortado a 9:16 (fase 1). */
    Video,

    /** Avatar, usuario, logo, ejercicio y peso: fija en la fase 1, titular en la 2, hasta el corte rojo. */
    Header,

    /** Solo el logo arriba a la derecha, donde lo pone la cabecera (Limpio A), hasta el corte rojo. */
    Logo,

    /** Un fotograma de blanco. */
    Flash,

    /** El último fotograma congelado (Q32) pierde el color, bajo el flash. */
    Desaturate,

    /** Velo oscuro sobre el fotograma gris. */
    Veil,

    /** La cifra del peso crece hasta ser el titular. */
    WeightGrow,

    /** Fila HitPoints: entra y cuenta de 0 a su valor (Q31). */
    HitPoints,

    /** Fila Ranking global: entra y cuenta del total «de N» al puesto (Q31). */
    Ranking,

    /** Medalla del puesto (#1–#3). */
    Medal,

    /** Fila Nivel, el nombre en grande. */
    Level,

    /** Etiqueta de récord (si hay, B51) y fecha. */
    TagAndDate,

    /** Tajo rojo que barre desde la esquina superior izquierda. */
    RedCut,

    /** Cierre: fondo de podio con foco. */
    ClosingBackground,
    Isotype,

    /** Logotipo «HitBosss» y lema. */
    WordmarkAndMotto,

    /** Botones de App Store y Google Play, hasta el final. */
    Stores,
}

/** Una capa y su ventana en segundos del vídeo final (`start` incluido). */
data class ShareHitLayerTiming(val layer: ShareHitLayer, val start: Double, val end: Double)

/** Medalla del puesto: #1 oro, #2 plata, #3 bronce; del #4 en adelante, número sin medalla. */
enum class ShareHitMedal { Gold, Silver, Bronze }

/** Filas de la tarjeta de resultado, en su orden. Una fila sin dato no se pinta y las de debajo suben. */
sealed interface ShareHitRow {
    data class HitPoints(val value: Double) : ShareHitRow

    /** [total] «de N» (`/summary`, H10); `null` si no se pudo leer: sin «de N» y sin cuenta atrás. */
    data class Ranking(val position: Int, val total: Int?, val medal: ShareHitMedal?) : ShareHitRow

    data class Level(val level: com.hitbosss.domain.model.Level) : ShareHitRow
}

/** Etiqueta de récord (B51). */
sealed interface ShareHitTag {
    /** «SUPERAS TU RÉCORD · +5 KG». */
    data class Beaten(val improvement: Weight) : ShareHitTag

    /** «NUEVO RÉCORD»: no había marca. */
    data object NewRecord : ShareHitTag
}

/**
 * Lo que lleva el vídeo de un Hit y cuándo (ANI-SH): de dónde se recorta el vídeo, los datos de la tarjeta y la ventana
 * de cada capa en segundos del vídeo final. Los números son los del servidor (`HitDetail` y `/summary`).
 *
 * @property rows filas de la tarjeta (vacías en los Limpios, que no la llevan); [tag], igual.
 * @property clipStart segundo del vídeo del Hit en el que empieza la fase 1 (`segments.liftStart`, Q36).
 * @property flashAt `F`: duración de la fase 1 (= instante del flash en Épico; del corte rojo en los Limpios).
 * @property afterLift lo que dura todo desde el fin de la fase 1 (el fotograma congelado con sus capas).
 */
data class ShareHitPlan(
    val format: ShareHitVideoFormat,
    val hitId: Int,
    val username: String,
    val profilePic: String?,
    val sport: Sport,
    val exercise: ExerciseId,
    val total: Weight,
    val rows: List<ShareHitRow>,
    val tag: ShareHitTag?,
    val date: LocalDate,
    val clipStart: Double,
    val flashAt: Double,
    val afterLift: Double,
    val layers: List<ShareHitLayerTiming>,
) {
    /** Duración total: la del levantamiento más lo fijo de después (≈10,13 s en Épico, 3,45 s en los Limpios). */
    val duration: Double get() = flashAt + afterLift

    fun timing(layer: ShareHitLayer): ShareHitLayerTiming? = layers.firstOrNull { it.layer == layer }

    /**
     * Avance de [layer] en el instante [time] del vídeo final: 0 antes de empezar, 1 al acabar (y después), lineal en
     * medio. Sin esa capa, 0.
     */
    fun progress(layer: ShareHitLayer, time: Double): Float {
        val timing = timing(layer) ?: return 0f
        if (time <= timing.start) return 0f
        if (time >= timing.end) return 1f
        return ((time - timing.start) / (timing.end - timing.start)).toFloat()
    }

    /** La capa se ve en [time] (de su inicio al final de su ventana; las que «entran» se quedan hasta el corte). */
    fun isActive(layer: ShareHitLayer, time: Double): Boolean {
        val timing = timing(layer) ?: return false
        return time >= timing.start && time < timing.end
    }
}

/**
 * La composición del vídeo de Compartir Hit como función pura (ANI-SH): capas y tiempos para un [HitDetail]. Tiempos
 * relativos al flash, literales de la «Línea de tiempo» del vídeo de Marcos (F = 7,07 s); la fase 1 dura lo que dura el
 * levantamiento.
 */
object ShareHitStoryboard {

    // Relativos a F (segundos).
    const val FLASH_END = 0.16
    const val VEIL_END = 0.68
    const val WEIGHT_END = 1.18
    const val HITPOINTS_END = 1.93
    const val RANKING_END = 2.68
    const val MEDAL_END = 3.18
    const val TAG_END = 3.43
    const val CUT_START = 6.68
    const val CUT_END = 6.93
    const val ISOTYPE_END = 7.68
    const val WORDMARK_END = 8.18

    /** Lo que dura todo desde el flash: 17,20 − 7,07 s. */
    const val AFTER_FLASH = 10.13

    /** Los Limpios, desde el fin del levantamiento: el corte y el cierre de Épico con sus mismos tiempos. */
    const val CLEAN_CUT_END = CUT_END - CUT_START
    const val CLEAN_ISOTYPE_END = ISOTYPE_END - CUT_START
    const val CLEAN_WORDMARK_END = WORDMARK_END - CUT_START
    const val CLEAN_AFTER_LIFT = AFTER_FLASH - CUT_START

    /** Fase 1 mínima: un «Inicio» al final del vídeo (o un dato malo) no deja un tramo vacío que haría fallar el export. */
    const val MIN_LIFT = 0.5

    /**
     * @param videoDuration segundos del vídeo publicado.
     * @param rankingTotal competidores del ejercicio sin filtros (`/summary`, H10); `null` si no se pudo leer.
     * @param zone zona para la fecha del Hit (la del teléfono).
     * @param format Épico por defecto; los Limpios no usan [rankingTotal].
     */
    fun plan(
        hit: HitDetail,
        videoDuration: Double,
        rankingTotal: Int?,
        zone: ZoneId = ZoneId.systemDefault(),
        format: ShareHitVideoFormat = ShareHitVideoFormat.Epic,
    ): ShareHitPlan {
        val duration = videoDuration.coerceAtLeast(0.0)
        // Desde el inicio del levantamiento (Q36; los Hits viejos sin segundo traen 0).
        val clipStart = hit.segments.liftStart.coerceIn(0.0, (duration - MIN_LIFT).coerceAtLeast(0.0))
        val flashAt = (duration - clipStart).coerceAtLeast(MIN_LIFT)
        val epic = format == ShareHitVideoFormat.Epic
        return ShareHitPlan(
            format = format,
            hitId = hit.hitId,
            username = hit.user.ref.username,
            profilePic = hit.user.ref.profilePic,
            sport = hit.sport,
            exercise = hit.exercise,
            total = hit.total,
            rows = if (epic) rows(hit, rankingTotal) else emptyList(),
            tag = if (epic) tag(hit) else null,
            date = Instant.ofEpochSecond(hit.performedAt).atZone(zone).toLocalDate(),
            clipStart = clipStart,
            flashAt = flashAt,
            afterLift = if (epic) AFTER_FLASH else CLEAN_AFTER_LIFT,
            layers = if (epic) layers(flashAt, hit.position != null) else cleanLayers(format, flashAt),
        )
    }

    /** HitPoints, Ranking global (solo si el Hit cuenta: `position`, Q33) y Nivel (`levelWeight`, Q34). */
    private fun rows(hit: HitDetail, rankingTotal: Int?): List<ShareHitRow> = buildList {
        hit.hitPoints?.let { add(ShareHitRow.HitPoints(it)) }
        hit.position?.let { position ->
            add(ShareHitRow.Ranking(position, rankingTotal?.takeIf { it >= position }, medal(position)))
        }
        hit.levelWeight?.let { add(ShareHitRow.Level(it)) }
    }

    fun medal(position: Int): ShareHitMedal? = when (position) {
        1 -> ShareHitMedal.Gold
        2 -> ShareHitMedal.Silver
        3 -> ShareHitMedal.Bronze
        else -> null
    }

    /** B51: mejora > 0 → «Superas tu récord · +X»; sin mejora (no había marca) → «Nuevo récord»; si no, nada. */
    fun tag(hit: HitDetail): ShareHitTag? {
        val improvement = hit.improvement ?: return ShareHitTag.NewRecord
        return if (improvement.value > 0) ShareHitTag.Beaten(improvement) else null
    }

    private fun layers(flashAt: Double, ranked: Boolean): List<ShareHitLayerTiming> {
        fun at(layer: ShareHitLayer, from: Double, to: Double) = ShareHitLayerTiming(layer, flashAt + from, flashAt + to)
        return buildList {
            add(ShareHitLayerTiming(ShareHitLayer.Video, 0.0, flashAt))
            add(ShareHitLayerTiming(ShareHitLayer.Header, 0.0, flashAt + CUT_END))
            add(at(ShareHitLayer.Flash, 0.0, FLASH_END))
            add(at(ShareHitLayer.Desaturate, 0.0, FLASH_END))
            add(at(ShareHitLayer.Veil, FLASH_END, VEIL_END))
            add(at(ShareHitLayer.WeightGrow, VEIL_END, WEIGHT_END))
            add(at(ShareHitLayer.HitPoints, WEIGHT_END, HITPOINTS_END))
            add(at(ShareHitLayer.Ranking, HITPOINTS_END, RANKING_END))
            if (ranked) add(at(ShareHitLayer.Medal, RANKING_END, MEDAL_END))
            add(at(ShareHitLayer.Level, RANKING_END, MEDAL_END))
            add(at(ShareHitLayer.TagAndDate, MEDAL_END, TAG_END))
            add(at(ShareHitLayer.RedCut, CUT_START, CUT_END))
            add(at(ShareHitLayer.ClosingBackground, CUT_START, AFTER_FLASH))
            add(at(ShareHitLayer.Isotype, CUT_END, ISOTYPE_END))
            add(at(ShareHitLayer.WordmarkAndMotto, ISOTYPE_END, WORDMARK_END))
            add(at(ShareHitLayer.Stores, WORDMARK_END, AFTER_FLASH))
        }
    }

    /** Limpio A/B: el vídeo con el logo (A) o la cabecera (B) y, al acabar, el corte y el cierre. */
    private fun cleanLayers(format: ShareHitVideoFormat, liftEnd: Double): List<ShareHitLayerTiming> {
        fun at(layer: ShareHitLayer, from: Double, to: Double) = ShareHitLayerTiming(layer, liftEnd + from, liftEnd + to)
        val overlay = if (format == ShareHitVideoFormat.CleanA) ShareHitLayer.Logo else ShareHitLayer.Header
        return listOf(
            ShareHitLayerTiming(ShareHitLayer.Video, 0.0, liftEnd),
            ShareHitLayerTiming(overlay, 0.0, liftEnd + CLEAN_CUT_END),
            at(ShareHitLayer.RedCut, 0.0, CLEAN_CUT_END),
            at(ShareHitLayer.ClosingBackground, 0.0, CLEAN_AFTER_LIFT),
            at(ShareHitLayer.Isotype, CLEAN_CUT_END, CLEAN_ISOTYPE_END),
            at(ShareHitLayer.WordmarkAndMotto, CLEAN_ISOTYPE_END, CLEAN_WORDMARK_END),
            at(ShareHitLayer.Stores, CLEAN_WORDMARK_END, CLEAN_AFTER_LIFT),
        )
    }
}
