package com.hitbosss.core.di

import com.hitbosss.core.media.AndroidImageExporter
import com.hitbosss.core.media.ImageExporter
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** Imágenes que salen de la app (el cromo del perfil, F6.5): se cambian en los tests. */
@Module
@InstallIn(SingletonComponent::class)
abstract class MediaModule {

    @Binds
    abstract fun bindImageExporter(impl: AndroidImageExporter): ImageExporter
}
