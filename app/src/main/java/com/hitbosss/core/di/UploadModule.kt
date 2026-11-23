package com.hitbosss.core.di

import android.content.Context
import androidx.work.WorkManager
import com.hitbosss.core.upload.Media3VideoExporter
import com.hitbosss.core.upload.VideoExporter
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent

/** Piezas de la subida (A10) que se cambian en los tests. */
@Module
@InstallIn(SingletonComponent::class)
abstract class UploadModule {

    @Binds
    abstract fun bindVideoExporter(impl: Media3VideoExporter): VideoExporter

    companion object {
        /** Se inicializa bajo demanda con la configuración de `HitbosssApp` (workers de Hilt). */
        @Provides
        fun provideWorkManager(@ApplicationContext context: Context): WorkManager = WorkManager.getInstance(context)
    }
}
