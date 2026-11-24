package com.hitbosss.core.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.time.Clock
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import javax.inject.Named
import javax.inject.Qualifier

/**
 * Dispatchers de corutinas inyectables, para que los tests pongan el suyo (reloj virtual). [DEFAULT_DISPATCHER] =
 * `Dispatchers.Default`: trabajo de CPU fuera del hilo principal (la lista de países de la ficha, F3.4b). [IoDispatcher] =
 * `Dispatchers.IO`: trabajo bloqueante (bajar y leer un vídeo, Editar inicio). [clock]: la hora del sistema, para que
 * los tests la lleven con el reloj virtual (la cuenta atrás del reintento de la subida, F5.fix-4).
 */
@Module
@InstallIn(SingletonComponent::class)
object DispatchersModule {

    const val DEFAULT_DISPATCHER = "default"

    @Provides
    @Named(DEFAULT_DISPATCHER)
    fun defaultDispatcher(): CoroutineDispatcher = Dispatchers.Default

    @Provides
    @IoDispatcher
    fun ioDispatcher(): CoroutineDispatcher = Dispatchers.IO

    @Provides
    fun clock(): Clock = Clock.systemUTC()
}

/** `Dispatchers.IO` inyectable ([DispatchersModule.ioDispatcher]); los tests ponen el suyo. */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class IoDispatcher
