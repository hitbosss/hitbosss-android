package com.hitbosss.core.di

import android.content.Context
import androidx.work.WorkManager
import com.hitbosss.core.upload.AndroidUploadNotificationPermission
import com.hitbosss.core.upload.UploadNotificationPermission
import com.hitbosss.core.upload.VideoExporter
import com.hitbosss.core.video.AndroidVideoInspector
import com.hitbosss.core.video.HttpPublishedVideoDownloader
import com.hitbosss.core.video.Media3VideoExporter
import com.hitbosss.core.video.PublishedVideoDownloader
import com.hitbosss.core.video.VideoInspector
import com.hitbosss.presentation.feature.hit.share.Media3ShareHitVideoGenerator
import com.hitbosss.presentation.feature.hit.share.ShareHitVideoGenerator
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

    @Binds
    abstract fun bindVideoInspector(impl: AndroidVideoInspector): VideoInspector

    /** Editar inicio de un HIT publicado (F6.4): su vídeo a la caché. */
    @Binds
    abstract fun bindPublishedVideoDownloader(impl: HttpPublishedVideoDownloader): PublishedVideoDownloader

    /** Compartir Hit (F6.6): el vídeo con las capas de ANI-SH. */
    @Binds
    abstract fun bindShareHitVideoGenerator(impl: Media3ShareHitVideoGenerator): ShareHitVideoGenerator

    @Binds
    abstract fun bindNotificationPermission(impl: AndroidUploadNotificationPermission): UploadNotificationPermission

    companion object {
        /** Se inicializa bajo demanda con la configuración de `HitbosssApp` (workers de Hilt). */
        @Provides
        fun provideWorkManager(@ApplicationContext context: Context): WorkManager = WorkManager.getInstance(context)
    }
}
