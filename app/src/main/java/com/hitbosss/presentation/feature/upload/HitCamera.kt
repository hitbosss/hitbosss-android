package com.hitbosss.presentation.feature.upload

import android.Manifest
import android.app.Application
import android.content.Context
import android.content.pm.PackageManager
import android.view.Surface
import androidx.annotation.OptIn
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.lifecycle.awaitInstance
import androidx.camera.video.ExperimentalPersistentRecording
import androidx.camera.video.FallbackStrategy
import androidx.camera.video.FileOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LifecycleOwner
import java.io.File

/**
 * La cámara de la grabación (CameraX, A11), la de la 3.x con los límites de B41: 720p (o lo más cercano que tenga el
 * móvil) con el bitrate fijado a ~6 Mbps, para que 2:30 quede en ~115 MB, y corte a 2:30 en la propia cámara además del
 * que hace el ViewModel. La grabación es **persistente**: cambiar de cámara a mitad (el icono del HUD, UPL-09.4) vuelve
 * a enlazar la captura con la otra lente sin cortar el vídeo.
 *
 * Vive lo que la entrada de navegación de la grabación ([HitCameraHolder]), no lo que la composición: un cambio de
 * configuración (multiventana, tema, fuente…) recrea la actividad y la vista previa, pero la grabación sigue y la
 * captura se vuelve a enlazar con la vista nueva. [context] es el de la aplicación (no retiene la actividad).
 */
internal class HitCamera(private val context: Context) {

    private val recorder = Recorder.Builder()
        .setQualitySelector(QualitySelector.from(Quality.HD, FallbackStrategy.lowerQualityOrHigherThan(Quality.HD)))
        .setTargetVideoEncodingBitRate(VIDEO_BITRATE)
        .build()
    private val videoCapture = VideoCapture.withOutput(recorder)
    private var provider: ProcessCameraProvider? = null
    private var recording: Recording? = null

    /**
     * Enlaza [previewView] y la captura con [lens]; si ya estaba enlazada (otra lente, o la vista de antes de recrear la
     * actividad), cambia sin cortar el vídeo.
     */
    suspend fun bind(owner: LifecycleOwner, lens: CameraLens, previewView: PreviewView) {
        val cameraProvider = provider ?: ProcessCameraProvider.awaitInstance(context).also { provider = it }
        val preview = Preview.Builder().build().also { it.setSurfaceProvider(previewView.surfaceProvider) }
        // La pantalla va bloqueada en vertical mientras se graba: el vídeo sale siempre en vertical.
        videoCapture.targetRotation = Surface.ROTATION_0
        val selector = when (lens) {
            CameraLens.Back -> CameraSelector.DEFAULT_BACK_CAMERA
            CameraLens.Front -> CameraSelector.DEFAULT_FRONT_CAMERA
        }
        cameraProvider.unbindAll()
        cameraProvider.bindToLifecycle(owner, selector, preview, videoCapture)
    }

    /** Empieza a grabar en [file]; [onEvent] recibe los eventos de CameraX en el hilo principal. */
    @OptIn(ExperimentalPersistentRecording::class)
    fun start(file: File, withAudio: Boolean, onEvent: (VideoRecordEvent) -> Unit) {
        val options = FileOutputOptions.Builder(file)
            .setDurationLimitMillis(RecordHitViewModel.MAX_SECONDS * 1000)
            .build()
        var pending = recorder.prepareRecording(context, options).asPersistentRecording()
        val micGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (withAudio && micGranted) pending = pending.withAudioEnabled()
        recording = pending.start(ContextCompat.getMainExecutor(context)) { onEvent(it) }
    }

    fun stop() {
        recording?.stop()
        recording = null
    }

    /** Al salir de la grabación (la entrada sale de la pila): para lo que se esté grabando y suelta la cámara. */
    fun release() {
        stop()
        provider?.unbindAll()
    }

    private companion object {
        /** ~6 Mbps (B41). */
        const val VIDEO_BITRATE = 6_000_000
    }
}

/** Guarda la [HitCamera] lo que dura la entrada de navegación de la grabación (sobrevive a recrear la actividad). */
internal class HitCameraHolder(application: Application) : AndroidViewModel(application) {
    val camera = HitCamera(application)

    /** Orientación de la actividad antes de bloquearla; se guarda aquí para que una recreación no la pise. */
    var orientationBeforeLock: Int? = null

    override fun onCleared() = camera.release()
}
