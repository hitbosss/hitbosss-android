package com.hitbosss.presentation.feature.hit.share

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.drawable.toBitmap
import com.hitbosss.R
import com.hitbosss.core.format.formatCount
import com.hitbosss.core.format.formatHitPointsTrimmed
import com.hitbosss.core.format.formatWeight
import com.hitbosss.core.format.formatWeightValue
import com.hitbosss.core.format.symbol
import com.hitbosss.presentation.designsystem.theme.HbPalette
import com.hitbosss.presentation.feature.ranking.heroTitleRes
import com.hitbosss.presentation.feature.ranking.nameRes
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** Textos del vídeo ya resueltos en el idioma de la app (ANI-SH «Datos variables»; las mayúsculas las pone el dibujo). */
data class ShareHitTexts(
    val exercise: String,
    val hitPointsLabel: String,
    val rankingLabel: String,
    val levelLabel: String,
    val levelName: String?,
    /** «de %1$s». */
    val ofTotalFormat: String,
    val tag: String?,
    val date: String,
    val motto: List<String>,
    val locale: Locale,
) {
    companion object {
        /** Los textos de [plan] con los recursos de [context] (el idioma de la app). */
        fun from(context: Context, plan: ShareHitPlan, locale: Locale): ShareHitTexts {
            val level = plan.rows.filterIsInstance<ShareHitRow.Level>().firstOrNull()?.level
            val tag = when (val tag = plan.tag) {
                is ShareHitTag.Beaten -> context.getString(R.string.hit_share_video_record_beaten, formatWeight(tag.improvement, locale))
                ShareHitTag.NewRecord -> context.getString(R.string.hit_share_video_new_record)
                null -> null
            }
            // «15 NOV 2026»: el mes abreviado del idioma sin el punto que le pone CLDR en español («nov.»).
            val month = plan.date.format(DateTimeFormatter.ofPattern("MMM", locale)).trimEnd('.')
            return ShareHitTexts(
                exercise = context.getString(heroTitleRes(plan.sport, plan.exercise)),
                hitPointsLabel = context.getString(R.string.hit_detail_hitpoints),
                rankingLabel = context.getString(R.string.hit_share_video_ranking),
                levelLabel = context.getString(R.string.hit_share_video_level),
                levelName = level?.let { context.getString(it.nameRes()) },
                ofTotalFormat = context.getString(R.string.hit_share_video_of_total),
                tag = tag,
                date = "${plan.date.dayOfMonth} $month ${plan.date.year}",
                motto = listOf(
                    context.getString(R.string.launch_slogan_prove),
                    context.getString(R.string.launch_slogan_compete),
                    context.getString(R.string.launch_slogan_improve),
                ),
                locale = locale,
            )
        }
    }
}

/** Fuentes e imágenes de marca del vídeo. */
class ShareHitArt(
    val sairaBold: Typeface,
    val sairaExtraBold: Typeface,
    val barlowMedium: Typeface,
    val barlowSemiBold: Typeface,
    val barlowBold: Typeface,
    /** Logo horizontal con la palabra en blanco (233 × 50). */
    val logo: Bitmap,
    val isotype: Bitmap,
    /** «HitBosss» en blanco. */
    val wordmark: Bitmap,
    val appStore: Bitmap,
    val googlePlay: Bitmap,
    /** Foto del podio del cierre (`splash-fondo`, 864 × 1536: el 9:16 del vídeo). */
    val podium: Bitmap,
) {
    companion object {
        fun load(context: Context): ShareHitArt {
            fun font(id: Int) = ResourcesCompat.getFont(context, id) ?: Typeface.DEFAULT_BOLD
            fun vector(id: Int, height: Int, tint: Int? = null): Bitmap {
                val drawable = checkNotNull(ContextCompat.getDrawable(context, id)).mutate()
                tint?.let { drawable.setTint(it) }
                val width = (height * drawable.intrinsicWidth.toFloat() / drawable.intrinsicHeight).roundToInt()
                return drawable.toBitmap(width, height, Bitmap.Config.ARGB_8888)
            }
            return ShareHitArt(
                sairaBold = font(R.font.saira_condensed_bold),
                sairaExtraBold = font(R.font.saira_condensed_extrabold),
                barlowMedium = font(R.font.barlow_medium),
                barlowSemiBold = font(R.font.barlow_semibold),
                barlowBold = font(R.font.barlow_bold),
                logo = vector(R.drawable.ic_brand_logo_horizontal_dark, ShareHitFrameRenderer.LOGO_HEIGHT.toInt()),
                isotype = vector(R.drawable.ic_brand_logo_isotipo, ShareHitFrameRenderer.ISOTYPE_HEIGHT.toInt()),
                wordmark = vector(R.drawable.ic_brand_wordmark, ShareHitFrameRenderer.WORDMARK_HEIGHT.toInt(), tint = android.graphics.Color.WHITE),
                appStore = BitmapFactory.decodeResource(context.resources, R.drawable.im_badge_app_store),
                googlePlay = BitmapFactory.decodeResource(context.resources, R.drawable.im_badge_google_play),
                podium = BitmapFactory.decodeResource(context.resources, R.drawable.im_splash_podium),
            )
        }
    }
}

/**
 * Dibuja los fotogramas del vídeo de Compartir Hit (ANI-SH «Capas y composición») en un lienzo de 1080 × 1920. Las
 * medidas son las del Storyboard medidas sobre el vídeo de Marcos (px del vídeo): la cabecera de la fase 1, la tarjeta de
 * resultado de la fase 2 (filas que entran y cuentan con la curva standard `.5, 0, .15, 1`) y el cierre de marca.
 *
 * @param avatar la foto del usuario ya bajada (o `null`: círculo con su inicial).
 */
class ShareHitFrameRenderer(
    private val plan: ShareHitPlan,
    private val texts: ShareHitTexts,
    private val art: ShareHitArt,
    private val avatar: Bitmap?,
) {
    private val locale = texts.locale
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val capRatios = HashMap<Typeface, Float>()
    private val bounds = Rect()

    /**
     * La fase 1: la capa fija sobre el vídeo, sobre transparente. Épico y Limpio B, la cabecera; Limpio A, solo el logo.
     */
    fun drawHeader(canvas: Canvas) {
        canvas.drawColor(0, PorterDuff.Mode.CLEAR)
        drawPhaseOneLayer(canvas)
    }

    /**
     * La vista previa del formato en el carrusel de la hoja (SHR-15) sobre [frame] (un fotograma del Hit en 9:16, del
     * tamaño que sea): Épico, la tarjeta de datos entera como en «Recursos · Vistas previas»; los Limpios, la capa de su
     * fase 1. El lienzo puede venir escalado: se dibuja en coordenadas del vídeo (1080 × 1920).
     */
    fun drawPreview(canvas: Canvas, frame: Bitmap?) {
        if (plan.format == ShareHitVideoFormat.Epic) {
            drawAfterFlash(canvas, plan.flashAt + ShareHitStoryboard.TAG_END, base = frame, gray = frame?.let(::grayscale))
            return
        }
        canvas.drawColor(0, PorterDuff.Mode.CLEAR)
        frame?.let { drawFull(canvas, it, 1f) }
        drawPhaseOneLayer(canvas)
    }

    private fun drawPhaseOneLayer(canvas: Canvas) {
        if (plan.format == ShareHitVideoFormat.CleanA) drawLogo(canvas) else drawHeaderLayer(canvas, grow = 0f)
    }

    /**
     * Un instante [time] (s del vídeo final) desde el flash. Sobre [base] (el último fotograma en color, o nada si ya
     * lo pone el vídeo de debajo) pinta el gris de [gray], el velo, la tarjeta, el flash, el corte y el cierre.
     */
    fun drawAfterFlash(canvas: Canvas, time: Double, base: Bitmap? = null, gray: Bitmap? = null) {
        if (plan.format != ShareHitVideoFormat.Epic) {
            drawAfterCleanLift(canvas, time, base)
            return
        }
        canvas.drawColor(0, PorterDuff.Mode.CLEAR)
        base?.let { drawFull(canvas, it, 1f) }
        val rel = time - plan.flashAt
        if (rel < ShareHitStoryboard.CUT_END) {
            gray?.let { drawFull(canvas, it, plan.progress(ShareHitLayer.Desaturate, time)) }
            fill(canvas, Color.Black.copy(alpha = VEIL_ALPHA * plan.progress(ShareHitLayer.Veil, time)).toArgb())
            drawHeaderLayer(canvas, grow = Standard.transform(plan.progress(ShareHitLayer.WeightGrow, time)))
            drawRows(canvas, time)
            // «Un fotograma de blanco» que se va en 0,16 s.
            val flash = 1f - plan.progress(ShareHitLayer.Flash, time)
            if (rel < ShareHitStoryboard.FLASH_END) fill(canvas, Color.White.copy(alpha = FLASH_ALPHA * flash).toArgb())
        }
        if (rel >= ShareHitStoryboard.CUT_START) drawCutAndClosing(canvas, time)
    }

    /**
     * Limpio A/B desde el fin del levantamiento: el último fotograma con su capa de la fase 1 hasta que el corte rojo
     * acaba de barrer, y el cierre.
     */
    private fun drawAfterCleanLift(canvas: Canvas, time: Double, base: Bitmap?) {
        canvas.drawColor(0, PorterDuff.Mode.CLEAR)
        base?.let { drawFull(canvas, it, 1f) }
        val cut = plan.timing(ShareHitLayer.RedCut) ?: return
        if (time < cut.end) drawPhaseOneLayer(canvas)
        if (time >= cut.start) drawCutAndClosing(canvas, time)
    }

    // --- Cabecera ---

    /** [grow] 0 = cabecera de la fase 1; 1 = la cifra del peso como titular. */
    private fun drawHeaderLayer(canvas: Canvas, grow: Float) {
        drawAvatar(canvas)
        val nameMax = LOGO_RIGHT - art.logo.width - NAME_LOGO_GAP - NAME_X
        drawText(canvas, plan.username.uppercase(locale), art.sairaBold, NAME_CAP, NAME_X, NAME_CY + NAME_CAP / 2, WHITE, maxWidth = nameMax)
        drawLogo(canvas)
        drawText(
            canvas, texts.exercise.uppercase(locale), art.barlowSemiBold, LABEL_CAP, MARGIN,
            EXERCISE_CY + LABEL_CAP / 2, WHITE, tracking = LABEL_TRACKING,
        )
        // La cifra crece desde su esquina superior izquierda; «tamaño de la cifra según los dígitos»: si no cabe, menor.
        val digits = formatWeightValue(plan.total.value, locale)
        val unit = plan.total.unit.symbol.uppercase(locale)
        var cap = lerp(WEIGHT_CAP_SMALL, WEIGHT_CAP_BIG, grow)
        var unitCap = lerp(WEIGHT_UNIT_CAP_SMALL, WEIGHT_UNIT_CAP_BIG, grow)
        var gap = lerp(WEIGHT_GAP_SMALL, WEIGHT_GAP_BIG, grow)
        val width = textWidth(digits, art.sairaExtraBold, cap) + gap + textWidth(unit, art.sairaExtraBold, unitCap)
        if (width > CONTENT_RIGHT - MARGIN) {
            val scale = (CONTENT_RIGHT - MARGIN) / width
            cap *= scale; unitCap *= scale; gap *= scale
        }
        val baseline = lerp(WEIGHT_TOP_SMALL, WEIGHT_TOP_BIG, grow) + cap
        val digitsRight = drawText(canvas, digits, art.sairaExtraBold, cap, MARGIN, baseline, WHITE)
        drawText(canvas, unit, art.sairaExtraBold, unitCap, digitsRight + gap, baseline, WHITE)
    }

    /** El logo horizontal arriba a la derecha, alineado con el avatar (el mismo sitio en los tres formatos). */
    private fun drawLogo(canvas: Canvas) {
        val logoTop = LOGO_CY - art.logo.height / 2f
        canvas.drawBitmap(art.logo, LOGO_RIGHT - art.logo.width, logoTop, paint.cleared())
    }

    private fun drawAvatar(canvas: Canvas) {
        val radius = AVATAR_SIZE / 2
        val p = paint.cleared()
        if (avatar != null) {
            val scale = max(AVATAR_SIZE / avatar.width, AVATAR_SIZE / avatar.height)
            val shader = BitmapShader(avatar, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
            shader.setLocalMatrix(
                android.graphics.Matrix().apply {
                    postScale(scale, scale)
                    postTranslate(AVATAR_CX - avatar.width * scale / 2, AVATAR_CY - avatar.height * scale / 2)
                },
            )
            p.shader = shader
            canvas.drawCircle(AVATAR_CX, AVATAR_CY, radius, p)
            p.shader = null
        } else {
            p.color = AVATAR_PLACEHOLDER
            canvas.drawCircle(AVATAR_CX, AVATAR_CY, radius, p)
            val initial = plan.username.firstOrNull()?.uppercase(locale) ?: ""
            val cap = AVATAR_SIZE * 0.4f
            val w = textWidth(initial, art.sairaBold, cap)
            drawText(canvas, initial, art.sairaBold, cap, AVATAR_CX - w / 2, AVATAR_CY + cap / 2, WHITE)
        }
        p.style = Paint.Style.STROKE
        p.strokeWidth = AVATAR_RING
        p.color = AVATAR_RING_COLOR
        canvas.drawCircle(AVATAR_CX, AVATAR_CY, radius - AVATAR_RING / 2, p)
        p.style = Paint.Style.FILL
    }

    // --- Tarjeta de resultado ---

    private fun drawRows(canvas: Canvas, time: Double) {
        var top = ROWS_TOP
        for (row in plan.rows) {
            val layer = when (row) {
                is ShareHitRow.HitPoints -> ShareHitLayer.HitPoints
                is ShareHitRow.Ranking -> ShareHitLayer.Ranking
                is ShareHitRow.Level -> ShareHitLayer.Level
            }
            val progress = plan.progress(layer, time)
            val alpha = if (layer == ShareHitLayer.Level) Standard.transform(progress) else min(1f, progress / ROW_FADE)
            if (progress > 0f) {
                val label = when (row) {
                    is ShareHitRow.HitPoints -> texts.hitPointsLabel
                    is ShareHitRow.Ranking -> texts.rankingLabel
                    is ShareHitRow.Level -> texts.levelLabel
                }
                paint.cleared().apply { color = DIVIDER; this.alpha = (DIVIDER_ALPHA * alpha * 255).roundToInt() }
                canvas.drawRect(MARGIN, top, CONTENT_RIGHT, top + DIVIDER_HEIGHT, paint)
                drawText(
                    canvas, label.uppercase(locale), art.barlowSemiBold, LABEL_CAP, MARGIN, top + ROW_HEIGHT / 2 + LABEL_CAP / 2,
                    withAlpha(WHITE, LABEL_ALPHA * alpha), tracking = LABEL_TRACKING,
                )
                val baseline = top + VALUE_BASELINE
                when (row) {
                    is ShareHitRow.HitPoints -> drawHitPoints(canvas, row, Standard.transform(progress), baseline, alpha)
                    is ShareHitRow.Ranking -> drawRanking(canvas, row, time, Standard.transform(progress), top, alpha)
                    is ShareHitRow.Level -> texts.levelName?.let { name ->
                        drawTextRight(canvas, name.uppercase(locale), art.sairaExtraBold, VALUE_CAP, CONTENT_RIGHT, baseline, withAlpha(WHITE, alpha), maxWidth = LEVEL_MAX_WIDTH)
                    }
                }
            }
            top += ROW_HEIGHT
        }
        drawTagAndDate(canvas, time, top + TAG_TOP_OFFSET)
    }

    /** Cuenta de 0 a su valor con los decimales del valor («74,2», «158,89»). */
    private fun drawHitPoints(canvas: Canvas, row: ShareHitRow.HitPoints, eased: Float, baseline: Float, alpha: Float) {
        val final = formatHitPointsTrimmed(row.value, locale)
        val decimals = BigDecimal.valueOf(row.value).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().scale().coerceAtLeast(0)
        val value = BigDecimal.valueOf(row.value * eased).setScale(decimals, RoundingMode.HALF_UP).toDouble()
        val text = if (eased >= 1f) final else formatHitPointsTrimmed(value, locale)
        val unitLeft = drawTextRight(canvas, UNIT_HP, art.sairaExtraBold, VALUE_UNIT_CAP, CONTENT_RIGHT, baseline, withAlpha(WHITE, alpha))
        drawTextRight(canvas, text, art.sairaExtraBold, VALUE_CAP, unitLeft - VALUE_UNIT_GAP, baseline, withAlpha(WHITE, alpha))
    }

    /** Cuenta del total «de N» hacia abajo hasta el puesto; la medalla (#1–#3) entra después. */
    private fun drawRanking(canvas: Canvas, row: ShareHitRow.Ranking, time: Double, eased: Float, top: Float, alpha: Float) {
        val baseline = top + VALUE_BASELINE
        var right = CONTENT_RIGHT
        row.total?.let { total ->
            val of = String.format(texts.ofTotalFormat, formatCount(total, locale))
            right = drawTextRight(canvas, of, art.barlowMedium, OF_TOTAL_CAP, right, top + OF_TOTAL_BASELINE, withAlpha(WHITE, OF_TOTAL_ALPHA * alpha)) - OF_TOTAL_GAP
        }
        val counted = row.total?.let { total -> (total - (total - row.position) * eased).roundToInt() } ?: row.position
        val text = "#" + formatCount(counted, locale)
        // La medalla salta enseguida (Storyboard 09: a los 0,1 s ya está entera).
        val medalIn = if (row.medal != null) Standard.transform(min(1f, plan.progress(ShareHitLayer.Medal, time) / MEDAL_POP)) else 0f
        if (medalIn > 0f && row.medal != null) {
            val (start, end, ink) = when (row.medal) {
                ShareHitMedal.Gold -> Triple(HbPalette.GoldStart, HbPalette.GoldEnd, HbPalette.GoldInk)
                ShareHitMedal.Silver -> Triple(HbPalette.SilverStart, HbPalette.SilverEnd, HbPalette.SilverInk)
                ShareHitMedal.Bronze -> Triple(HbPalette.BronzeStart, HbPalette.BronzeEnd, HbPalette.BronzeInk)
            }
            val medalText = "#" + formatCount(row.position, locale)
            val width = textWidth(medalText, art.sairaExtraBold, MEDAL_CAP) + MEDAL_PADDING * 2
            val medalTop = top + MEDAL_TOP
            val rect = RectF(right - width, medalTop, right, medalTop + MEDAL_HEIGHT)
            // Entra con un pequeño «pop» desde el 85 %.
            val scale = 0.85f + 0.15f * medalIn
            canvas.save()
            canvas.scale(scale, scale, rect.centerX(), rect.centerY())
            paint.cleared().apply {
                shader = LinearGradient(0f, rect.top, 0f, rect.bottom, start.toArgb(), end.toArgb(), Shader.TileMode.CLAMP)
                this.alpha = (255 * medalIn * alpha).roundToInt()
            }
            canvas.drawRoundRect(rect, MEDAL_RADIUS, MEDAL_RADIUS, paint)
            paint.shader = null
            drawText(
                canvas, medalText, art.sairaExtraBold, MEDAL_CAP, rect.left + MEDAL_PADDING,
                rect.centerY() + MEDAL_CAP / 2, withAlpha(ink.toArgb(), medalIn * alpha),
            )
            canvas.restore()
            // El número blanco de la cuenta se va mientras entra la medalla.
            if (medalIn < 1f) drawTextRight(canvas, text, art.sairaExtraBold, VALUE_CAP, right, baseline, withAlpha(WHITE, (1f - medalIn) * alpha))
        } else {
            drawTextRight(canvas, text, art.sairaExtraBold, VALUE_CAP, right, baseline, withAlpha(WHITE, alpha))
        }
    }

    /** Etiqueta roja a la izquierda y fecha a la derecha; sin etiqueta, la fecha a la izquierda (variante Fran). */
    private fun drawTagAndDate(canvas: Canvas, time: Double, top: Float) {
        val progress = plan.progress(ShareHitLayer.TagAndDate, time)
        if (progress <= 0f) return
        val alpha = Standard.transform(progress)
        val centerY = top + TAG_HEIGHT / 2
        val tag = texts.tag
        if (tag != null) {
            val text = tag.uppercase(locale)
            val width = textWidth(text, art.barlowBold, TAG_CAP, TAG_TRACKING) + TAG_PADDING * 2
            paint.cleared().apply { color = BRAND; this.alpha = (255 * alpha).roundToInt() }
            canvas.drawRect(MARGIN, top, MARGIN + width, top + TAG_HEIGHT, paint)
            drawText(canvas, text, art.barlowBold, TAG_CAP, MARGIN + TAG_PADDING, centerY + TAG_CAP / 2, withAlpha(WHITE, alpha), tracking = TAG_TRACKING)
            drawTextRight(canvas, texts.date.uppercase(locale), art.barlowSemiBold, LABEL_CAP, CONTENT_RIGHT, centerY + LABEL_CAP / 2, withAlpha(WHITE, DATE_ALPHA * alpha), tracking = LABEL_TRACKING)
        } else {
            drawText(canvas, texts.date.uppercase(locale), art.barlowSemiBold, LABEL_CAP, MARGIN, centerY + LABEL_CAP / 2, withAlpha(WHITE, DATE_ALPHA * alpha), tracking = LABEL_TRACKING)
        }
    }

    // --- Corte rojo y cierre ---

    /** El tajo entra por la esquina superior izquierda y barre en diagonal: detrás queda el cierre. */
    private fun drawCutAndClosing(canvas: Canvas, time: Double) {
        val cut = plan.progress(ShareHitLayer.RedCut, time)
        val diagonal = WIDTH + HEIGHT
        val edge = cut * (diagonal + CUT_BAND)
        if (cut >= 1f) {
            drawClosing(canvas, time)
            return
        }
        paint.cleared().color = BRAND
        canvas.drawPath(triangle(edge), paint)
        canvas.save()
        canvas.clipPath(triangle(edge - CUT_BAND))
        drawClosing(canvas, time)
        canvas.restore()
    }

    /** La zona `x + y < c` del lienzo. */
    private fun triangle(c: Float) = Path().apply {
        moveTo(0f, 0f)
        lineTo(max(c, 0f), 0f)
        lineTo(0f, max(c, 0f))
        close()
    }

    private fun drawClosing(canvas: Canvas, time: Double) {
        drawPodium(canvas)
        val isotype = plan.progress(ShareHitLayer.Isotype, time)
        if (isotype > 0f) {
            val scale = 0.9f + 0.1f * isotype
            canvas.save()
            canvas.scale(scale, scale, WIDTH / 2, ISOTYPE_CY)
            canvas.drawBitmap(art.isotype, (WIDTH - art.isotype.width) / 2, ISOTYPE_CY - art.isotype.height / 2, paint.cleared().apply { alpha = (255 * isotype).roundToInt() })
            canvas.restore()
        }
        val brand = plan.progress(ShareHitLayer.WordmarkAndMotto, time)
        if (brand > 0f) {
            val wordmark = min(1f, brand / WORDMARK_FADE)
            canvas.drawBitmap(art.wordmark, (WIDTH - art.wordmark.width) / 2, WORDMARK_CY - art.wordmark.height / 2, paint.cleared().apply { alpha = (255 * wordmark).roundToInt() })
            drawMotto(canvas, Standard.transform(brand))
        }
        val stores = min(1f, plan.progress(ShareHitLayer.Stores, time) / STORES_FADE)
        if (stores > 0f) drawStores(canvas, Standard.transform(stores))
    }

    /** «DEMUESTRA ■ COMPITE ■ MEJORA», centrado, cuadrados rojos como separadores. */
    private fun drawMotto(canvas: Canvas, alpha: Float) {
        val words = texts.motto.map { it.uppercase(locale) }
        val widths = words.map { textWidth(it, art.barlowBold, MOTTO_CAP, MOTTO_TRACKING) }
        val total = widths.sum() + (words.size - 1) * (MOTTO_GAP * 2 + MOTTO_SQUARE)
        var x = (WIDTH - total) / 2
        val baseline = MOTTO_CY + MOTTO_CAP / 2
        words.forEachIndexed { index, word ->
            drawText(canvas, word, art.barlowBold, MOTTO_CAP, x, baseline, withAlpha(WHITE, alpha), tracking = MOTTO_TRACKING)
            x += widths[index]
            if (index < words.lastIndex) {
                x += MOTTO_GAP
                paint.cleared().apply { color = BRAND; this.alpha = (255 * alpha).roundToInt() }
                canvas.drawRect(x, MOTTO_CY - MOTTO_SQUARE / 2, x + MOTTO_SQUARE, MOTTO_CY + MOTTO_SQUARE / 2, paint)
                x += MOTTO_SQUARE + MOTTO_GAP
            }
        }
    }

    private fun drawStores(canvas: Canvas, alpha: Float) {
        fun width(b: Bitmap) = STORE_HEIGHT * b.width / b.height
        val appWidth = width(art.appStore)
        val playWidth = width(art.googlePlay)
        var x = (WIDTH - appWidth - STORE_GAP - playWidth) / 2
        val p = paint.cleared().apply { this.alpha = (255 * alpha).roundToInt() }
        canvas.drawBitmap(art.appStore, null, RectF(x, STORE_TOP, x + appWidth, STORE_TOP + STORE_HEIGHT), p)
        x += appWidth + STORE_GAP
        canvas.drawBitmap(art.googlePlay, null, RectF(x, STORE_TOP, x + playWidth, STORE_TOP + STORE_HEIGHT), p)
    }

    /**
     * Fondo del cierre: la foto del podio del Figma (la del Splash, en el mismo 9:16 del vídeo), ampliada y subida como
     * en el cierre del Storyboard (`compartir-video-cierre`): el cajón central empieza bajo las insignias.
     */
    private fun drawPodium(canvas: Canvas) {
        canvas.drawColor(CLOSING_BG)
        val extra = (PODIUM_SCALE - 1f) * WIDTH / 2
        val dst = RectF(-extra, PODIUM_OFFSET_Y, WIDTH + extra, PODIUM_OFFSET_Y + PODIUM_SCALE * HEIGHT)
        canvas.drawBitmap(art.podium, null, dst, paint.cleared().apply { isFilterBitmap = true })
    }

    // --- Utilidades de dibujo ---

    private fun drawFull(canvas: Canvas, bitmap: Bitmap, alpha: Float) {
        if (alpha <= 0f) return
        canvas.drawBitmap(bitmap, null, RectF(0f, 0f, WIDTH, HEIGHT), paint.cleared().apply { this.alpha = (255 * alpha).roundToInt() })
    }

    private fun fill(canvas: Canvas, argb: Int) {
        if (android.graphics.Color.alpha(argb) == 0) return
        canvas.drawRect(0f, 0f, WIDTH, HEIGHT, paint.cleared().apply { color = argb })
    }

    /** Tamaño de letra para que la altura de las mayúsculas sea [cap] px (las medidas del Storyboard). */
    private fun sizeForCap(typeface: Typeface, cap: Float): Float {
        val ratio = capRatios.getOrPut(typeface) {
            val probe = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.typeface = typeface; textSize = PROBE_SIZE }
            probe.getTextBounds("H", 0, 1, bounds)
            (bounds.height() / PROBE_SIZE).takeIf { it > 0f } ?: DEFAULT_CAP_RATIO
        }
        return cap / ratio
    }

    private fun textPaint(typeface: Typeface, cap: Float, color: Int, tracking: Float = 0f): Paint = paint.cleared().apply {
        this.typeface = typeface
        textSize = sizeForCap(typeface, cap)
        letterSpacing = tracking
        this.color = color
    }

    private fun textWidth(text: String, typeface: Typeface, cap: Float, tracking: Float = 0f): Float =
        textPaint(typeface, cap, WHITE, tracking).measureText(text)

    /** Pinta [text] desde [x] en la línea base [baseline]; devuelve su borde derecho. */
    private fun drawText(
        canvas: Canvas,
        text: String,
        typeface: Typeface,
        cap: Float,
        x: Float,
        baseline: Float,
        color: Int,
        tracking: Float = 0f,
        maxWidth: Float = Float.MAX_VALUE,
    ): Float {
        var size = cap
        if (textWidth(text, typeface, size, tracking) > maxWidth) size *= maxWidth / textWidth(text, typeface, size, tracking)
        val p = textPaint(typeface, size, color, tracking)
        if (android.graphics.Color.alpha(color) > 0) canvas.drawText(text, x, baseline, p)
        return x + p.measureText(text)
    }

    /** Pinta [text] acabando en [right]; devuelve su borde izquierdo. */
    private fun drawTextRight(
        canvas: Canvas,
        text: String,
        typeface: Typeface,
        cap: Float,
        right: Float,
        baseline: Float,
        color: Int,
        tracking: Float = 0f,
        maxWidth: Float = Float.MAX_VALUE,
    ): Float {
        var size = cap
        if (textWidth(text, typeface, size, tracking) > maxWidth) size *= maxWidth / textWidth(text, typeface, size, tracking)
        val width = textWidth(text, typeface, size, tracking)
        drawText(canvas, text, typeface, size, right - width, baseline, color, tracking)
        return right - width
    }

    private fun Paint.cleared(): Paint = apply {
        reset()
        flags = Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG
    }

    companion object {
        const val WIDTH = 1080f
        const val HEIGHT = 1920f

        /** Curva standard de la app (`.5, 0, .15, 1`): los contadores «con curva de frenada larga». */
        val Standard = CubicBezierEasing(0.5f, 0f, 0.15f, 1f)

        /** El último fotograma en gris (la fase 2 parte del vídeo sin color). */
        fun grayscale(source: Bitmap): Bitmap {
            val out = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
            val paint = Paint(Paint.FILTER_BITMAP_FLAG).apply {
                colorFilter = ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(0f) })
            }
            Canvas(out).drawBitmap(source, 0f, 0f, paint)
            return out
        }

        /** [source] recortado para llenar [width] × [height] (la vista previa de la hoja, en 9:16 a su tamaño). */
        fun cover(source: Bitmap, width: Int, height: Int): Bitmap {
            val out = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val scale = max(width.toFloat() / source.width, height.toFloat() / source.height)
            val w = source.width * scale
            val h = source.height * scale
            Canvas(out).drawBitmap(
                source, null, RectF((width - w) / 2, (height - h) / 2, (width + w) / 2, (height + h) / 2),
                Paint(Paint.FILTER_BITMAP_FLAG),
            )
            return out
        }

        /** [source] recortado para llenar 1080 × 1920 (el vídeo «recortado a 9:16»). */
        fun cover(source: Bitmap): Bitmap {
            val out = Bitmap.createBitmap(WIDTH.toInt(), HEIGHT.toInt(), Bitmap.Config.ARGB_8888)
            val scale = max(WIDTH / source.width, HEIGHT / source.height)
            val w = source.width * scale
            val h = source.height * scale
            Canvas(out).drawBitmap(
                source, null, RectF((WIDTH - w) / 2, (HEIGHT - h) / 2, (WIDTH + w) / 2, (HEIGHT + h) / 2),
                Paint(Paint.FILTER_BITMAP_FLAG),
            )
            return out
        }

        private val WHITE = Color.White.toArgb()
        private val BRAND = HbPalette.Red500.toArgb()
        private val DIVIDER = Color.White.toArgb()
        private val AVATAR_PLACEHOLDER = HbPalette.Black.toArgb()
        private val AVATAR_RING_COLOR = HbPalette.Bronze200.toArgb()
        private val CLOSING_BG = Color.Black.toArgb()

        /** Escala y desplazamiento de la foto del podio, ajustados contra `compartir-video-cierre` del Figma. */
        private const val PODIUM_SCALE = 1.215f
        private const val PODIUM_OFFSET_Y = -204f

        private fun withAlpha(argb: Int, alpha: Float): Int =
            (argb and 0x00FFFFFF) or ((alpha.coerceIn(0f, 1f) * android.graphics.Color.alpha(argb)).roundToInt() shl 24)

        private fun lerp(a: Float, b: Float, t: Float) = a + (b - a) * t

        private const val PROBE_SIZE = 100f
        private const val DEFAULT_CAP_RATIO = 0.7f

        // Velo, flash y entradas.
        private const val VEIL_ALPHA = 0.72f
        private const val FLASH_ALPHA = 0.92f
        private const val ROW_FADE = 0.25f
        private const val WORDMARK_FADE = 0.2f
        private const val STORES_FADE = 0.15f
        private const val CUT_BAND = 320f

        // Cabecera (px del vídeo, Storyboard 01 y 10).
        private const val MARGIN = 65f
        private const val CONTENT_RIGHT = 890f
        private const val AVATAR_CX = 112f
        private const val AVATAR_CY = 295f
        private const val AVATAR_SIZE = 95f
        private const val AVATAR_RING = 4f
        private const val NAME_X = 180f
        private const val NAME_CY = 296f
        private const val NAME_CAP = 38f
        private const val NAME_LOGO_GAP = 30f
        private const val LOGO_RIGHT = 1015f
        private const val LOGO_CY = 278f
        const val LOGO_HEIGHT = 43f
        private const val EXERCISE_CY = 387f
        private const val LABEL_CAP = 17f
        private const val LABEL_TRACKING = 0.3f
        private const val LABEL_ALPHA = 0.78f
        private const val WEIGHT_TOP_SMALL = 415f
        private const val WEIGHT_TOP_BIG = 425f
        private const val WEIGHT_CAP_SMALL = 108f
        private const val WEIGHT_CAP_BIG = 237f
        private const val WEIGHT_UNIT_CAP_SMALL = 30f
        private const val WEIGHT_UNIT_CAP_BIG = 60f
        private const val WEIGHT_GAP_SMALL = 18f
        private const val WEIGHT_GAP_BIG = 25f

        // Filas (Storyboard 10): la primera línea a 720, cada fila 150.
        private const val ROWS_TOP = 720f
        private const val ROW_HEIGHT = 150f
        private const val DIVIDER_HEIGHT = 2f
        private const val DIVIDER_ALPHA = 0.25f
        private const val VALUE_BASELINE = 115f
        private const val VALUE_CAP = 75f
        private const val VALUE_UNIT_CAP = 22f
        private const val VALUE_UNIT_GAP = 14f
        private const val UNIT_HP = "HP"
        private const val LEVEL_MAX_WIDTH = 590f
        private const val OF_TOTAL_CAP = 21f
        private const val OF_TOTAL_BASELINE = 113f
        private const val OF_TOTAL_GAP = 17f
        private const val OF_TOTAL_ALPHA = 0.85f
        private const val MEDAL_TOP = 25f
        private const val MEDAL_HEIGHT = 100f
        private const val MEDAL_CAP = 64f
        private const val MEDAL_PADDING = 22f
        private const val MEDAL_RADIUS = 10f
        private const val MEDAL_POP = 0.3f
        private const val TAG_TOP_OFFSET = 33f
        private const val TAG_HEIGHT = 63f
        private const val TAG_CAP = 18f
        private const val TAG_TRACKING = 0.15f
        private const val TAG_PADDING = 22f
        private const val DATE_ALPHA = 0.7f

        // Cierre (Storyboard 12–14).
        private const val ISOTYPE_CY = 797f
        const val ISOTYPE_HEIGHT = 235f
        private const val WORDMARK_CY = 1072f
        const val WORDMARK_HEIGHT = 100f
        private const val MOTTO_CY = 1222f
        private const val MOTTO_CAP = 24f
        private const val MOTTO_TRACKING = 0.35f
        private const val MOTTO_GAP = 34f
        private const val MOTTO_SQUARE = 12f
        private const val STORE_TOP = 1335f
        private const val STORE_HEIGHT = 87f
        private const val STORE_GAP = 28f
    }
}
