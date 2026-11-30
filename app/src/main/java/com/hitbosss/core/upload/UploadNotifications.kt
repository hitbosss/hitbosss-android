package com.hitbosss.core.upload

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.content.res.Resources
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.annotation.ColorInt
import androidx.annotation.DrawableRes
import androidx.annotation.RequiresApi
import androidx.annotation.StringRes
import androidx.compose.ui.graphics.toArgb
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.ForegroundInfo
import com.hitbosss.MainActivity
import com.hitbosss.R
import com.hitbosss.core.deeplink.AppLink
import com.hitbosss.core.format.formatCount
import com.hitbosss.core.format.formatWeight
import com.hitbosss.data.mapper.toDomain
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.MeasureSystem
import com.hitbosss.domain.model.Weight
import com.hitbosss.domain.model.WeightUnit
import com.hitbosss.presentation.designsystem.theme.LightHbColors
import dagger.hilt.android.qualifiers.ApplicationContext
import java.text.NumberFormat
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Lo que enseña la notificación de la subida (upload.md UPL-NOT.1–5, ds-forms.md «Notificación de subida»; los 8
 * estados de la LIBRARY «11 · Notifications»).
 */
sealed interface UploadNotice {
    val clientHitId: String

    /** Preparando: la pasada aún no ha empezado el `PUT` (export, `POST /v2/hits`, URL firmada); 0 %. */
    data class Preparing(val hit: PendingHit) : UploadNotice {
        override val clientHitId get() = hit.clientHitId
    }

    /** UPL-NOT.1. [fraction] del `PUT` (0–1). */
    data class Uploading(val hit: PendingHit, val fraction: Float) : UploadNotice {
        override val clientHitId get() = hit.clientHitId
    }

    /** Varios Hits: sube [hit], el [index] de [total] (≥ 2) de la tanda, con el % de su `PUT`. */
    data class UploadingMany(val hit: PendingHit, val fraction: Float, val index: Int, val total: Int) : UploadNotice {
        override val clientHitId get() = hit.clientHitId
    }

    /** UPL-NOT.2: la subida espera a la red, con el último % congelado. */
    data class WaitingNetwork(val hit: PendingHit, val fraction: Float) : UploadNotice {
        override val clientHitId get() = hit.clientHitId
    }

    /**
     * Reintentando (F15.34, sin Figma): la pasada acabó en `Retry` con red (5xx, `RANK_VIDEO_NOT_RECEIVED`, 503
     * `MAINTENANCE`) y espera el reintento de WorkManager; [fraction] = último % del `PUT`.
     */
    data class Retrying(val hit: PendingHit, val fraction: Float) : UploadNotice {
        override val clientHitId get() = hit.clientHitId
    }

    /** UPL-NOT.3. Puesto y peso salen del `HitDetail` guardado (`hit.published`). */
    data class Published(val hit: PendingHit) : UploadNotice {
        override val clientHitId get() = hit.clientHitId
    }

    /** UPL-NOT.4. */
    data class Cancelled(override val clientHitId: String) : UploadNotice

    /** Detenida: el sistema paró la subida (cuota, tiempo, segundo plano); WorkManager la repite y la app la retoma. */
    data class Stopped(override val clientHitId: String) : UploadNotice

    /** UPL-NOT.5 (también para lo que pide corregir algo: el Hit queda en Hits pendientes). */
    data class Failed(override val clientHitId: String) : UploadNotice
}

/** Adónde lleva tocar la notificación o su acción. */
sealed interface UploadNoticeTarget {
    /** Abre la app tal como esté. */
    data object OpenApp : UploadNoticeTarget

    /** «Cancelar»: siempre por [UploadScheduler.cancel] (nunca parando el trabajo a pelo). */
    data object Cancel : UploadNoticeTarget

    /** «Ver Hit» del Hit publicado. */
    data class ViewHit(val hitId: Int) : UploadNoticeTarget

    /** «Ver»: Hits pendientes (UPL-14.2). */
    data object PendingHits : UploadNoticeTarget
}

/**
 * Canal de cada estado. El Figma pide sonar **solo** en Hit publicado y Error: esos van a [Alerts] y todo lo demás
 * (también Cancelada y Detenida) a [Progress]. Los canales no cambian: solo qué estado va a cuál.
 */
enum class UploadNoticeChannel {
    /** En curso, cancelada y detenida: sin sonido ni vibración, visible en la pantalla de bloqueo. */
    Progress,

    /** Hit publicado y error: importancia alta, con sonido y como aviso emergente. */
    Alerts,
}

data class UploadNoticeAction(val label: String, val target: UploadNoticeTarget)

/** Contenido de la notificación de un estado; lo pinta el sistema con su plantilla (sin `RemoteViews`, B30). */
data class UploadNoticeContent(
    val channel: UploadNoticeChannel,
    val title: String,
    val text: String,
    /** 0–100; `null` = sin barra. */
    val progress: Int?,
    val action: UploadNoticeAction?,
    val tap: UploadNoticeTarget,
    /** Fija mientras sube o espera la red; las finales se cierran al tocarlas. */
    val ongoing: Boolean,
    @DrawableRes val smallIcon: Int,
    @ColorInt val color: Int,
    /** Texto corto del chip de Android 16 («65 %»); `null` = chip solo con el icono (Preparando) o sin chip (finales). */
    val chipText: String? = null,
    /** Color de la barra en el `ProgressStyle` de Android 16: rojo de marca; gris en Sin conexión (UPL-NOT.2). */
    @ColorInt val progressColor: Int = color,
)

/**
 * ¿Se pide la Live Update de Android 16 (notificación promocionada con chip en la barra de estado)? Solo en API 36+ y
 * con la subida en curso (fija y con barra); antes de Android 16, y en los estados finales, la notificación normal.
 */
fun requestsLiveUpdate(content: UploadNoticeContent, sdkInt: Int = Build.VERSION.SDK_INT): Boolean =
    sdkInt >= Build.VERSION_CODES.BAKLAVA && content.ongoing && content.progress != null

/**
 * Título, texto, progreso y acciones de cada estado (función pura sobre los recursos; la prueba la cubre en es y en).
 * Formatos del Figma: `{Ejercicio} · {total} {unidad}`, `Subiendo tu Hit · 65 %` (porcentaje del idioma), `Hit
 * publicado · Puesto #9`. El idioma de las cifras es el de los recursos (`ds_language_tag`), como en la app.
 */
fun uploadNoticeContent(notice: UploadNotice, res: Resources): UploadNoticeContent {
    val locale = Locale.forLanguageTag(res.getString(R.string.ds_language_tag))
    val brand = LightHbColors.bgBrand.toArgb()
    return when (notice) {
        is UploadNotice.Preparing ->
            inProgress(
                hitLabel(notice.hit, null, res, locale),
                res.getString(R.string.upload_notif_preparing),
                percent = 0,
                locale = locale,
                res = res,
                // Sin cifra en el chip (solo el icono): el porcentaje aún no está garantizado (nota del Figma).
                showChipPercent = false,
            )
        is UploadNotice.Uploading -> percentInProgress(notice.hit, notice.fraction, R.string.upload_notif_uploading, res, locale)
        is UploadNotice.UploadingMany -> {
            val percent = percentOf(notice.fraction)
            inProgress(
                title = res.getString(R.string.upload_notif_many_title, formatCount(notice.total, locale)),
                text = res.getString(
                    R.string.upload_notif_many_text,
                    formatCount(notice.index, locale),
                    formatCount(notice.total, locale),
                    percentText(percent, locale),
                ),
                percent = percent,
                locale = locale,
                res = res,
                // «Ver»: la app con la subida en curso (los Hits que se suben no salen en Hits pendientes).
                action = UploadNoticeAction(res.getString(R.string.upload_notif_view), UploadNoticeTarget.OpenApp),
            )
        }
        is UploadNotice.WaitingNetwork ->
            percentInProgress(notice.hit, notice.fraction, R.string.upload_notif_waiting_network, res, locale)
                .copy(progressColor = LightHbColors.contentTertiary.toArgb())
        // Como Sin conexión (barra gris en el último %), pero sin cifra en el chip: el intento siguiente puede repetir
        // el `PUT` desde 0. Sin cuenta atrás: la hora del reintento la decide WorkManager.
        is UploadNotice.Retrying -> {
            val percent = percentOf(notice.fraction)
            inProgress(
                hitLabel(notice.hit, null, res, locale),
                res.getString(R.string.upload_notif_retrying),
                percent = percent,
                locale = locale,
                res = res,
                showChipPercent = false,
            ).copy(progressColor = LightHbColors.contentTertiary.toArgb())
        }
        is UploadNotice.Published -> {
            val detail = notice.hit.published
            val position = detail?.position
            val hitId = detail?.hitId ?: notice.hit.hitId
            val target = hitId?.let { UploadNoticeTarget.ViewHit(it) } ?: UploadNoticeTarget.OpenApp
            UploadNoticeContent(
                channel = UploadNoticeChannel.Alerts,
                title = if (position != null) {
                    res.getString(R.string.upload_notif_published_position, formatCount(position, locale))
                } else {
                    res.getString(R.string.upload_notif_published)
                },
                text = hitLabel(notice.hit, detail?.total?.toDomain(), res, locale),
                progress = null,
                action = hitId?.let { UploadNoticeAction(res.getString(R.string.upload_notif_view_hit), target) },
                tap = target,
                ongoing = false,
                smallIcon = R.drawable.ic_stat_hitbosss,
                color = brand,
            )
        }
        is UploadNotice.Cancelled -> finished(
            UploadNoticeChannel.Progress,
            res.getString(R.string.upload_notif_cancelled_title),
            res.getString(R.string.upload_notif_cancelled_text),
            R.drawable.ic_stat_hitbosss,
            brand,
            res,
        )
        is UploadNotice.Stopped -> UploadNoticeContent(
            channel = UploadNoticeChannel.Progress,
            title = res.getString(R.string.upload_notif_stopped_title),
            text = res.getString(R.string.upload_notif_stopped_text),
            progress = null,
            action = UploadNoticeAction(res.getString(R.string.upload_notif_open), UploadNoticeTarget.OpenApp),
            tap = UploadNoticeTarget.OpenApp,
            ongoing = false,
            smallIcon = R.drawable.ic_stat_hitbosss,
            color = brand,
        )
        is UploadNotice.Failed -> finished(
            UploadNoticeChannel.Alerts,
            res.getString(R.string.upload_notif_failed_title),
            res.getString(R.string.upload_notif_failed_text),
            R.drawable.ic_ms_error_o48,
            LightHbColors.contentError.toArgb(),
            res,
        )
    }
}

/** «Sentadilla · 180 kg» con el texto [textRes] y el porcentaje del idioma («Subiendo tu Hit · 65 %»). */
private fun percentInProgress(
    hit: PendingHit,
    fraction: Float,
    @StringRes textRes: Int,
    res: Resources,
    locale: Locale,
): UploadNoticeContent {
    val percent = percentOf(fraction)
    return inProgress(
        hitLabel(hit, null, res, locale),
        res.getString(textRes, percentText(percent, locale)),
        percent,
        locale,
        res,
    )
}

/** En curso: fija, con barra, chip de Android 16 con el porcentaje y, salvo que se diga otra cosa, «Cancelar». */
private fun inProgress(
    title: String,
    text: String,
    percent: Int,
    locale: Locale,
    res: Resources,
    action: UploadNoticeAction = UploadNoticeAction(res.getString(R.string.common_cancel), UploadNoticeTarget.Cancel),
    showChipPercent: Boolean = true,
) = UploadNoticeContent(
    channel = UploadNoticeChannel.Progress,
    title = title,
    text = text,
    progress = percent,
    action = action,
    tap = UploadNoticeTarget.OpenApp,
    ongoing = true,
    smallIcon = R.drawable.ic_stat_hitbosss,
    color = LightHbColors.bgBrand.toArgb(),
    chipText = if (showChipPercent) percentText(percent, locale) else null,
)

private fun percentText(percent: Int, locale: Locale): String =
    NumberFormat.getPercentInstance(locale).format(percent / 100.0)

private fun finished(
    channel: UploadNoticeChannel,
    title: String,
    text: String,
    @DrawableRes icon: Int,
    @ColorInt color: Int,
    res: Resources,
) = UploadNoticeContent(
    channel = channel,
    title = title,
    text = text,
    progress = null,
    action = UploadNoticeAction(res.getString(R.string.upload_notif_view), UploadNoticeTarget.PendingHits),
    tap = UploadNoticeTarget.PendingHits,
    ongoing = false,
    smallIcon = icon,
    color = color,
)

/** Porcentaje entero hacia abajo (no enseña 100 % hasta que el `PUT` ha entregado todo). NaN → 0. */
private fun percentOf(fraction: Float): Int =
    if (fraction.isNaN()) 0 else (fraction.coerceIn(0f, 1f) * 100).toInt()

/** «Sentadilla · 180 kg»: el total del servidor si lo hay; si no, la suma del desglose en la unidad del Hit. */
private fun hitLabel(hit: PendingHit, serverTotal: Weight?, res: Resources, locale: Locale): String {
    val exercise = hit.exerciseId?.let(::exerciseNameRes)?.let { res.getString(it) } ?: hit.exercise
    val unit = if (hit.measureSystem == MeasureSystem.Imperial) WeightUnit.Lbs else WeightUnit.Kg
    val total = serverTotal ?: Weight(hit.load.sumOf { it.weight }, unit)
    return res.getString(R.string.upload_notif_hit_title, exercise, formatWeight(total, locale))
}

/** Nombre del ejercicio; `official` no se sube nunca (no tiene nombre propio aquí). */
@StringRes
private fun exerciseNameRes(exercise: ExerciseId): Int? = when (exercise) {
    ExerciseId.Squat -> R.string.exercise_squat
    ExerciseId.BenchPress -> R.string.exercise_bench
    ExerciseId.Deadlift -> R.string.exercise_deadlift
    ExerciseId.SumoDeadlift -> R.string.exercise_sumo
    ExerciseId.Snatch -> R.string.exercise_snatch
    ExerciseId.Clean -> R.string.exercise_clean
    ExerciseId.CleanAndJerk -> R.string.exercise_clean_jerk
    ExerciseId.Official -> null
}

/**
 * La notificación de la subida (B30): **una** por Hit que cambia de estado, con la plantilla del sistema (icono
 * pequeño monocromo + acento). En Android 16, mientras está en curso, es una Live Update (D6, [buildLiveUpdate]): pide
 * la promoción y el sistema añade el chip de la barra de estado con el porcentaje; si el usuario la quita o el sistema
 * no la concede, queda como notificación de progreso normal. Mientras sube es la del servicio en primer plano de WorkManager
 * ([foregroundInfo], id [FOREGROUND_ID]); WorkManager la quita al acabar el trabajo, así que los demás estados
 * (esperando red, reintentando, detenida, publicada, cancelada, error) van con su propio id y la etiqueta del Hit ([show]); al volver a subir se
 * quita ([dismiss]). Se ve una sola a la vez.
 *
 * Permiso `POST_NOTIFICATIONS` (B54): lo pide la app al publicar; sin él no se enseña nada y la subida sigue igual.
 */
@Singleton
class UploadNotifications @Inject constructor(@ApplicationContext private val context: Context) {

    fun build(notice: UploadNotice): Notification {
        ensureChannels()
        val content = uploadNoticeContent(notice, context.resources)
        val channelId = when (content.channel) {
            UploadNoticeChannel.Progress -> PROGRESS_CHANNEL_ID
            UploadNoticeChannel.Alerts -> ALERTS_CHANNEL_ID
        }
        if (requestsLiveUpdate(content, sdkInt)) {
            // Si la Live Update falla al construirse, la notificación normal: la subida nunca pierde por esto el
            // primer plano (es la notificación de `foregroundInfo`).
            try {
                return liveUpdateBuilder(content, notice.clientHitId, channelId)
            } catch (e: Exception) {
                Log.w(TAG, "Live Update not built, falling back to the standard notification: ${e.javaClass.name}")
            } catch (e: LinkageError) { // NoSuchMethodError / NoClassDefFoundError en una ROM sin la API 36 completa
                Log.w(TAG, "Live Update not built, falling back to the standard notification: ${e.javaClass.name}")
            }
        }
        return NotificationCompat.Builder(context, channelId)
            .setSmallIcon(content.smallIcon)
            .setColor(content.color)
            .setContentTitle(content.title)
            .setContentText(content.text)
            .apply { content.progress?.let { setProgress(PROGRESS_MAX, it, false) } }
            .setContentIntent(pendingIntent(content.tap, notice.clientHitId))
            .apply {
                content.action?.let { addAction(0, it.label, pendingIntent(it.target, notice.clientHitId)) }
            }
            .setOngoing(content.ongoing)
            .setAutoCancel(!content.ongoing)
            // Publicado y error suenan aunque sustituyan a otra del mismo Hit (p. ej. «Subiendo» sin servicio).
            .setOnlyAlertOnce(content.channel != UploadNoticeChannel.Alerts)
            .setShowWhen(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setCategory(if (content.ongoing) NotificationCompat.CATEGORY_PROGRESS else NotificationCompat.CATEGORY_STATUS)
            .setPriority(
                if (content.channel == UploadNoticeChannel.Alerts) NotificationCompat.PRIORITY_HIGH
                else NotificationCompat.PRIORITY_DEFAULT,
            )
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build()
    }

    /** API del dispositivo; los tests la cambian para forzar el camino de Android 16. */
    internal var sdkInt: Int = Build.VERSION.SDK_INT

    /** Construye la Live Update; los tests lo cambian para simular un fallo. Fuera de API 36+ falla (y cae a la normal). */
    internal var liveUpdateBuilder: (UploadNoticeContent, String, String) -> Notification = { content, clientHitId, channelId ->
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA) {
            buildLiveUpdate(content, clientHitId, channelId)
        } else {
            throw IllegalStateException("Live Update needs API 36")
        }
    }

    /**
     * Android 16, en curso: `Notification.Builder` nativo (core-ktx 1.15 no trae `setShortCriticalText` ni
     * `ProgressStyle`). Requisitos de la promoción: fija, con título, sin vistas personalizadas ni `setColorized`,
     * `ProgressStyle` y canal que no sea de importancia mínima (el de progreso es `DEFAULT`). Mismo contenido, toque y
     * acción que la normal; la barra va por segmento para poder ser gris en Sin conexión.
     */
    @RequiresApi(Build.VERSION_CODES.BAKLAVA)
    private fun buildLiveUpdate(content: UploadNoticeContent, clientHitId: String, channelId: String): Notification {
        val style = Notification.ProgressStyle()
            .setProgressSegments(listOf(Notification.ProgressStyle.Segment(PROGRESS_MAX).setColor(content.progressColor)))
            .setProgress(content.progress ?: 0)
        return Notification.Builder(context, channelId)
            .setSmallIcon(content.smallIcon)
            .setColor(content.color)
            .setContentTitle(content.title)
            .setContentText(content.text)
            .setStyle(style)
            .setShortCriticalText(content.chipText)
            .setContentIntent(pendingIntent(content.tap, clientHitId))
            .apply {
                content.action?.let {
                    addAction(Notification.Action.Builder(null as Icon?, it.label, pendingIntent(it.target, clientHitId)).build())
                }
            }
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(true)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setCategory(Notification.CATEGORY_PROGRESS)
            .setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE)
            .addExtras(Bundle().apply { putBoolean(EXTRA_REQUEST_PROMOTED_ONGOING, true) })
            .build()
    }

    /** La del servicio en primer plano (`dataSync`) con [notice] (Preparando, Subiendo o Varios Hits). */
    fun foregroundInfo(notice: UploadNotice): ForegroundInfo {
        val notification = build(notice)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ForegroundInfo(FOREGROUND_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            ForegroundInfo(FOREGROUND_ID, notification)
        }
    }

    /** Enseña (o actualiza) la notificación de estado del Hit. Sin permiso o con las notificaciones apagadas, nada. */
    fun show(notice: UploadNotice) {
        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return
        try {
            manager.notify(notice.clientHitId, STATUS_ID, build(notice))
        } catch (e: SecurityException) {
            // Permiso retirado entre la comprobación y el aviso: la subida sigue igual.
        }
    }

    /** Quita la notificación de estado del Hit (la de «esperando red» o una anterior al volver a subir). */
    fun dismiss(clientHitId: String) {
        NotificationManagerCompat.from(context).cancel(clientHitId, STATUS_ID)
    }

    private fun pendingIntent(target: UploadNoticeTarget, clientHitId: String): PendingIntent {
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val requestCode = 31 * clientHitId.hashCode() + target.javaClass.name.hashCode()
        return when (target) {
            UploadNoticeTarget.Cancel -> PendingIntent.getBroadcast(
                context,
                requestCode,
                UploadCancelReceiver.intent(context, clientHitId),
                flags,
            )
            UploadNoticeTarget.OpenApp -> PendingIntent.getActivity(context, requestCode, openApp(null), flags)
            is UploadNoticeTarget.ViewHit -> PendingIntent.getActivity(
                context,
                requestCode,
                openApp(null).apply {
                    putExtra(AppLink.EXTRA_PUBLISHED_HIT_ID, target.hitId)
                    putExtra(AppLink.EXTRA_PUBLISHED_CLIENT_HIT_ID, clientHitId)
                },
                flags,
            )
            UploadNoticeTarget.PendingHits ->
                PendingIntent.getActivity(context, requestCode, openApp(Uri.parse(PENDING_HITS_URI)), flags)
        }
    }

    /**
     * La app (la instancia abierta, `singleTop`) con [link] como enlace, que abre el shell ([AppLink]). «Ver Hit» va con
     * los extras de [AppLink.PublishedHit] (abre el modal «Hit publicado», UPL-09.9). «Ver» abre Hits pendientes
     * ([AppLink.PendingHits]).
     */
    private fun openApp(link: Uri?): Intent = Intent(context, MainActivity::class.java).apply {
        action = if (link != null) Intent.ACTION_VIEW else Intent.ACTION_MAIN
        data = link
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
    }

    /** Una vez por proceso (no en cada punto de progreso); si ya existen, solo se actualiza el nombre. */
    @Volatile private var channelsReady = false

    private fun ensureChannels() {
        if (channelsReady) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        manager.createNotificationChannel(
            NotificationChannel(
                PROGRESS_CHANNEL_ID,
                context.getString(R.string.upload_notif_channel_progress),
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                // Sin sonido ni vibración en cada %; con LOW algunos fabricantes no la enseñan en bloqueo.
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                setSound(null, null)
                enableVibration(false)
            },
        )
        manager.createNotificationChannel(
            NotificationChannel(
                ALERTS_CHANNEL_ID,
                context.getString(R.string.upload_notif_channel_alerts),
                NotificationManager.IMPORTANCE_HIGH,
            ).apply { lockscreenVisibility = Notification.VISIBILITY_PUBLIC },
        )
        channelsReady = true
    }

    companion object {
        /**
         * El mismo canal que la subida de la 3.x: el usuario conserva cómo lo tuviera configurado. Un canal ya creado
         * no cambia de importancia ni de sonido desde la app: para «sonar solo en publicado y error» no se toca ningún
         * canal, se cambia qué estado va a cuál ([UploadNoticeChannel]).
         */
        const val PROGRESS_CHANNEL_ID = "hit_upload_v3"
        const val ALERTS_CHANNEL_ID = "hit_upload_alerts"

        /** La del servicio en primer plano (sin etiqueta). */
        const val FOREGROUND_ID = 2001

        /** Las de estado, con la etiqueta = `clientHitId`. */
        const val STATUS_ID = 2002

        /**
         * Petición de promoción (Live Update). Es el valor de `Notification.EXTRA_REQUEST_PROMOTED_ONGOING` (API 36.1)
         * y de `NotificationCompat.setRequestPromotedOngoing` (core 1.17), que el `android.jar` de la API 36 y core-ktx
         * 1.15 aún no exponen.
         */
        const val EXTRA_REQUEST_PROMOTED_ONGOING = "android.requestPromotedOngoing"

        private const val PROGRESS_MAX = 100
        private const val TAG = "UploadNotifications"
        private const val PENDING_HITS_URI = "hitbosss://savedhits"
    }
}
