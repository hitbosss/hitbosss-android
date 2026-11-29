package com.hitbosss.core.media

import android.content.Context
import android.content.Intent
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/**
 * Apps a las que van directos los destinos de Compartir Hit (SHR-15/16) y el cromo (B26), con sus paquetes por orden
 * de preferencia (TikTok tiene dos: el global y el de Asia). Van en `<queries>` del manifiesto para poder verlas.
 */
enum class ShareApp(val packages: List<String>) {
    Instagram(listOf("com.instagram.android")),
    TikTok(listOf("com.zhiliaoapp.musically", "com.ss.android.ugc.trill")),
    WhatsApp(listOf("com.whatsapp")),
}

/** Qué apps de compartir hay en el teléfono. */
interface ShareApps {

    /** El paquete de [app] que abre un `ACTION_SEND` de [mimeType]; `null` si no está instalada (o no lo acepta). */
    fun packageFor(app: ShareApp, mimeType: String): String?

    /**
     * El «Facebook App ID» que pide Instagram para abrir su editor de Stories (`com.instagram.share.ADD_TO_STORY`);
     * `null` mientras no lo haya (B26): entonces Stories manda el archivo a Instagram como el cromo.
     */
    val instagramAppId: String?
}

class AndroidShareApps @Inject constructor(@ApplicationContext private val context: Context) : ShareApps {

    override fun packageFor(app: ShareApp, mimeType: String): String? = app.packages.firstOrNull { pkg ->
        Intent(Intent.ACTION_SEND).setType(mimeType).setPackage(pkg).resolveActivity(context.packageManager) != null
    }

    // Pendiente del App ID de Facebook (B26, F15.13): sin él Instagram no abre su editor de Stories.
    override val instagramAppId: String? = null
}
