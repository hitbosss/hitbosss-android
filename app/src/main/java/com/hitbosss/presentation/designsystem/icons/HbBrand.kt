package com.hitbosss.presentation.designsystem.icons

import androidx.annotation.DrawableRes
import com.hitbosss.R

/**
 * Piezas de marca de un solo dibujo (foundations.md §5), sacadas de los PDFs de Brand con `pdf2vec.py`. Iguales en
 * claro y oscuro. El logo con palabra va con `HbLogo`, que elige la palabra según el tema.
 */
object HbBrand {
    /** Isotipo 24 × 24, rojo de marca. Se tiñe de blanco sobre fondos de color o fotos. */
    @DrawableRes val Isotipo = R.drawable.ic_brand_isotipo

    /** Icono de app · App: cuadrado redondeado rojo con el isotipo blanco (24 dp). No se tiñe. */
    @DrawableRes val AppIcon = R.drawable.ic_brand_app

    /** Icono de app · Notificación: círculo rojo con el isotipo blanco (24 dp). No se tiñe. */
    @DrawableRes val AppIconCircle = R.drawable.ic_brand_app_circle

    /** Ilustración «Levantamiento» (40 dp), en content/on-brand. Se tiñe si va sobre otro fondo. */
    @DrawableRes val Lift = R.drawable.ic_brand_lift

    /** Icono pequeño de las notificaciones (silueta blanca del isotipo), con `setColor(bg/brand)`. */
    @DrawableRes val NotificationIcon = R.drawable.ic_stat_hitbosss

    /**
     * Palabra «HitBosss» sola (255 × 38, la del logo vertical), para las composiciones que mueven el isotipo y la
     * palabra por separado (Splash). Se tiñe: en el Splash, `content/on-brand`.
     */
    @DrawableRes val Wordmark = R.drawable.ic_brand_wordmark
}
