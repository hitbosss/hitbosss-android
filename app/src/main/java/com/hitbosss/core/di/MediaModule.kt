package com.hitbosss.core.di

import com.hitbosss.core.media.AndroidImageExporter
import com.hitbosss.core.media.AndroidShareApps
import com.hitbosss.core.media.ImageExporter
import com.hitbosss.core.media.ShareApps
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** Lo que sale de la app (el cromo del perfil, F6.5; Compartir Hit, F15.13) y a qué apps: se cambian en los tests. */
@Module
@InstallIn(SingletonComponent::class)
abstract class MediaModule {

    @Binds
    abstract fun bindImageExporter(impl: AndroidImageExporter): ImageExporter

    @Binds
    abstract fun bindShareApps(impl: AndroidShareApps): ShareApps
}
