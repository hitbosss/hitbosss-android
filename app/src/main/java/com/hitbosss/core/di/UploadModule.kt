package com.hitbosss.core.di

import com.hitbosss.core.upload.Media3VideoExporter
import com.hitbosss.core.upload.VideoExporter
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** Piezas de la subida (A10) que se cambian en los tests. */
@Module
@InstallIn(SingletonComponent::class)
abstract class UploadModule {

    @Binds
    abstract fun bindVideoExporter(impl: Media3VideoExporter): VideoExporter
}
