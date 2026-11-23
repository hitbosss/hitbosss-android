package com.hitbosss

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.decode.VideoFrameDecoder
import coil.disk.DiskCache
import coil.memory.MemoryCache
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class HitbosssApp : Application(), ImageLoaderFactory, Configuration.Provider {

    @javax.inject.Inject lateinit var savedHitStore: com.hitbosss.data.local.SavedHitStore
    @javax.inject.Inject lateinit var legacySavedHitMigration: com.hitbosss.core.upload.LegacySavedHitMigration
    @javax.inject.Inject lateinit var workerFactory: HiltWorkerFactory

    /**
     * WorkManager con los workers de Hilt (`UploadWorker`, A10). Se inicializa bajo demanda: el inicializador por
     * defecto está quitado en el manifest.
     */
    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setWorkerFactory(workerFactory).build()

    override fun onCreate() {
        super.onCreate()
        // iOS #649: si el proceso murió a mitad de una subida, el hit vuelve a "pendiente"
        // (el vídeo se persistió antes de tocar la red, así que no se pierde nada).
        savedHitStore.reconcile()
        // 4.0 (B38): los HITs guardados de la 3.x pasan a Hits pendientes como borrador. Una sola vez; el vídeo se
        // mueve con rename (mismo disco), así que no tarda.
        legacySavedHitMigration.runOnce()
    }

    /**
     * ImageLoader global con decoder de frames de vídeo y caché en disco propia, para que las
     * miniaturas de los hits (perfil/ranking) se decodifiquen una vez y persistan →
     * preview instantánea al reabrir.
     */
    override fun newImageLoader(): ImageLoader =
        ImageLoader.Builder(this)
            .components { add(VideoFrameDecoder.Factory()) }
            .memoryCache { MemoryCache.Builder(this).maxSizePercent(0.25).build() }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("image_cache"))
                    .maxSizeBytes(256L * 1024 * 1024)
                    .build()
            }
            // Ignora los cache-headers del servidor: avatares/portadas se sirven de la caché en disco
            // sin re-pedirlos (mismo URL = misma imagen). Ahorra requests; solo se piden los nuevos.
            .respectCacheHeaders(false)
            .crossfade(true)
            .build()
}
